package com.resolveiq.service;

import java.util.*;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.resolveiq.dto.SmartAssignmentResponse;
import com.resolveiq.entity.*;
import com.resolveiq.enums.AiAnalysisStatus;
import com.resolveiq.enums.TicketStatus;
import com.resolveiq.exception.TicketNotFoundException;
import com.resolveiq.repository.*;

@Service
public class SmartAssignmentService {

    private final TicketRepository ticketRepository;
    private final TeamMembershipRepository membershipRepository;
    private final TicketAssignmentRepository assignmentRepository;
    private final AiAnalysisRepository aiAnalysisRepository;

    public SmartAssignmentService(
            TicketRepository ticketRepository,
            TeamMembershipRepository membershipRepository,
            TicketAssignmentRepository assignmentRepository,
            AiAnalysisRepository aiAnalysisRepository) {

        this.ticketRepository = ticketRepository;
        this.membershipRepository = membershipRepository;
        this.assignmentRepository = assignmentRepository;
        this.aiAnalysisRepository = aiAnalysisRepository;
    }

    @Transactional(readOnly = true)
    public List<SmartAssignmentResponse> recommendAssignments(Long ticketId) {

        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new TicketNotFoundException("Ticket not found with ID: " + ticketId));

        AiAnalysis analysis = aiAnalysisRepository.findByTicketId(ticketId).orElse(null);

        boolean hasCompletedAi = analysis != null && analysis.getStatus() == AiAnalysisStatus.COMPLETED;
        String category = hasCompletedAi ? safe(analysis.getCategory()) : safe(ticket.getCategory());
        String recommendedTeam = hasCompletedAi ? safe(analysis.getRecommendedTeam()) : "";

        String ticketText = (
                safe(ticket.getTitle()) + " "
                + safe(ticket.getDescription()) + " "
                + category
        ).toLowerCase();

        List<TeamMembership> memberships = membershipRepository.findAll();
        List<TicketAssignment> allAssignments = assignmentRepository.findAll();

        Map<Long, TicketAssignment> latestAssignments = new HashMap<>();

        for (TicketAssignment assignment : allAssignments) {
            Long assignedTicketId = assignment.getTicket().getId();
            TicketAssignment existing = latestAssignments.get(assignedTicketId);

            if (existing == null
                    || assignment.getAssignedAt().isAfter(existing.getAssignedAt())
                    || (assignment.getAssignedAt().equals(existing.getAssignedAt())
                        && assignment.getId() > existing.getId())) {
                latestAssignments.put(assignedTicketId, assignment);
            }
        }

        List<SmartAssignmentResponse> recommendations = new ArrayList<>();

        for (TeamMembership membership : memberships) {
            Team team = membership.getTeam();
            User employee = membership.getUser();

            if (!"SUPPORT_ENGINEER".equals(employee.getRole()) || !employee.isActive()) {
                continue;
            }

            int currentWorkload = 0;

            for (TicketAssignment assignment : latestAssignments.values()) {
                Ticket assignedTicket = assignment.getTicket();
                boolean assignedToEmployee = assignment.getAssignedTo().getId().equals(employee.getId());
                boolean activeTicket = assignedTicket.getStatus() != TicketStatus.RESOLVED
                        && assignedTicket.getStatus() != TicketStatus.CLOSED;

                if (assignedToEmployee && activeTicket) {
                    currentWorkload++;
                }
            }

            int maxWorkload = membership.getMaxWorkload() == null || membership.getMaxWorkload() <= 0
                    ? 10
                    : membership.getMaxWorkload();

            double workloadScore = Math.max(
                    0,
                    ((double) (maxWorkload - currentWorkload) / maxWorkload) * 100
            );

            double teamScore = calculateTeamMatch(team, category, recommendedTeam, ticketText);
            double skillScore = calculateSkillMatch(membership.getSkills(), ticketText);

            double totalScore = (teamScore * 0.40) + (skillScore * 0.35) + (workloadScore * 0.25);

            String reason = String.format(
                    "Team relevance: %.1f%%, skill match: %.1f%%, workload capacity: %.1f%%%s",
                    teamScore,
                    skillScore,
                    workloadScore,
                    hasCompletedAi ? "" : " (heuristic mode)"
            );

            recommendations.add(
                    new SmartAssignmentResponse(
                            team.getId(),
                            team.getName(),
                            employee.getId(),
                            employee.getFullName(),
                            round(totalScore),
                            round(skillScore),
                            round(workloadScore),
                            currentWorkload,
                            maxWorkload,
                            reason
                    )
            );
        }

        return recommendations.stream()
                .sorted(Comparator.comparingDouble(SmartAssignmentResponse::getScore).reversed())
                .toList();
    }

    private double calculateTeamMatch(
            Team team,
            String category,
            String recommendedTeam,
            String ticketText) {

        String teamText = (safe(team.getName()) + " " + safe(team.getDescription())).toLowerCase();

        double categoryMatch = containsKeyword(teamText, category.toLowerCase()) ? 100 : 0;
        if (categoryMatch == 0 && !ticketText.isBlank()) {
            categoryMatch = tokenSimilarity(teamText, ticketText);
        }

        double recommendedMatch = 0;
        if (!recommendedTeam.isBlank() && !team.getName().isBlank()) {
            String teamName = team.getName().toLowerCase();
            if (recommendedTeam.equalsIgnoreCase(teamName)
                    || recommendedTeam.toLowerCase().contains(teamName)
                    || teamName.contains(recommendedTeam.toLowerCase())) {
                recommendedMatch = 100;
            } else {
                recommendedMatch = tokenSimilarity(recommendedTeam, teamName);
            }
        }

        return recommendedTeam.isBlank()
                ? categoryMatch
                : (categoryMatch * 0.50) + (recommendedMatch * 0.50);
    }

    private double calculateSkillMatch(String skills, String ticketText) {
        if (skills == null || skills.isBlank()) {
            return 0;
        }
        Set<String> skillTokens = tokenize(skills);
        Set<String> ticketTokens = tokenize(ticketText);
        if (skillTokens.isEmpty()) {
            return 0;
        }
        long matched = skillTokens.stream().filter(ticketTokens::contains).count();
        return ((double) matched / skillTokens.size()) * 100;
    }

    private double tokenSimilarity(String first, String second) {
        Set<String> firstTokens = tokenize(first);
        Set<String> secondTokens = tokenize(second);
        if (firstTokens.isEmpty() || secondTokens.isEmpty()) {
            return 0;
        }
        long matches = firstTokens.stream().filter(secondTokens::contains).count();
        return ((double) matches / firstTokens.size()) * 100;
    }

    private boolean containsKeyword(String text, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return false;
        }
        return text.contains(keyword.toLowerCase());
    }

    private Set<String> tokenize(String text) {
        if (text == null || text.isBlank()) {
            return Collections.emptySet();
        }
        return Arrays.stream(text.toLowerCase().split("[^a-z0-9]+"))
                .filter(word -> word.length() > 2)
                .collect(Collectors.toSet());
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
