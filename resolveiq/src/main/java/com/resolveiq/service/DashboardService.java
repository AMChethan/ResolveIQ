package com.resolveiq.service;

import java.util.*;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.resolveiq.dto.DashboardMetricsResponse;
import com.resolveiq.dto.DashboardMetricsResponse.TeamWorkloadDto;
import com.resolveiq.entity.Team;
import com.resolveiq.entity.Ticket;
import com.resolveiq.entity.TicketAssignment;
import com.resolveiq.entity.User;
import com.resolveiq.enums.AiAnalysisStatus;
import com.resolveiq.enums.TicketPriority;
import com.resolveiq.enums.TicketStatus;
import com.resolveiq.repository.*;

@Service
public class DashboardService {

    private final TicketRepository ticketRepository;
    private final TicketAssignmentRepository assignmentRepository;
    private final UserRepository userRepository;
    private final TeamRepository teamRepository;
    private final TeamMembershipRepository membershipRepository;
    private final KnowledgeDocumentRepository knowledgeRepository;
    private final AiAnalysisRepository aiAnalysisRepository;
    private final TicketService ticketService;

    public DashboardService(
            TicketRepository ticketRepository,
            TicketAssignmentRepository assignmentRepository,
            UserRepository userRepository,
            TeamRepository teamRepository,
            TeamMembershipRepository membershipRepository,
            KnowledgeDocumentRepository knowledgeRepository,
            AiAnalysisRepository aiAnalysisRepository,
            TicketService ticketService) {

        this.ticketRepository = ticketRepository;
        this.assignmentRepository = assignmentRepository;
        this.userRepository = userRepository;
        this.teamRepository = teamRepository;
        this.membershipRepository = membershipRepository;
        this.knowledgeRepository = knowledgeRepository;
        this.aiAnalysisRepository = aiAnalysisRepository;
        this.ticketService = ticketService;
    }

    @Transactional(readOnly = true)
    public DashboardMetricsResponse getDashboardForUser(User user) {
        return switch (user.getRole()) {
            case "ADMIN" -> getAdminDashboard();
            case "SUPPORT_ENGINEER" -> getEngineerDashboard(user);
            default -> getEmployeeDashboard(user);
        };
    }

    @Transactional(readOnly = true)
    public DashboardMetricsResponse getEmployeeDashboard(User user) {
        DashboardMetricsResponse dto = new DashboardMetricsResponse();
        dto.setRole("EMPLOYEE");

        long newCount = ticketRepository.countByCreatedByIdAndStatus(user.getId(), TicketStatus.NEW);
        long assignedCount = ticketRepository.countByCreatedByIdAndStatus(user.getId(), TicketStatus.ASSIGNED);
        long inProgressCount = ticketRepository.countByCreatedByIdAndStatus(user.getId(), TicketStatus.IN_PROGRESS);
        long resolvedCount = ticketRepository.countByCreatedByIdAndStatus(user.getId(), TicketStatus.RESOLVED);
        long closedCount = ticketRepository.countByCreatedByIdAndStatus(user.getId(), TicketStatus.CLOSED);

        dto.setTotalTickets(ticketRepository.countByCreatedById(user.getId()));
        dto.setNewTickets(newCount);
        dto.setAssignedTickets(assignedCount);
        dto.setInProgressTickets(inProgressCount);
        dto.setResolvedTickets(resolvedCount);
        dto.setClosedTickets(closedCount);
        dto.setKnowledgeArticlesCount(knowledgeRepository.count());

        Map<String, Long> byStatus = new LinkedHashMap<>();
        byStatus.put("NEW", newCount);
        byStatus.put("ASSIGNED", assignedCount);
        byStatus.put("IN_PROGRESS", inProgressCount);
        byStatus.put("RESOLVED", resolvedCount);
        byStatus.put("CLOSED", closedCount);
        dto.setTicketsByStatus(byStatus);

        List<Ticket> recent = ticketRepository.findByCreatedById(
                user.getId(),
                PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "createdAt"))
        ).getContent();
        dto.setRecentTickets(ticketService.convertList(recent));

        return dto;
    }

    @Transactional(readOnly = true)
    public DashboardMetricsResponse getEngineerDashboard(User user) {
        DashboardMetricsResponse dto = new DashboardMetricsResponse();
        dto.setRole("SUPPORT_ENGINEER");

        List<Ticket> assigned = ticketRepository.findLatestAssignedTickets(
                user.getId(),
                PageRequest.of(0, 200, Sort.by(Sort.Direction.DESC, "createdAt"))
        ).getContent();

        long newCount = 0;
        long assignedCount = 0;
        long inProgressCount = 0;
        long resolvedCount = 0;
        long closedCount = 0;
        long highOrCritical = 0;

        for (Ticket ticket : assigned) {
            switch (ticket.getStatus()) {
                case NEW -> newCount++;
                case ASSIGNED -> assignedCount++;
                case IN_PROGRESS -> inProgressCount++;
                case RESOLVED -> resolvedCount++;
                case CLOSED -> closedCount++;
            }
            if ((ticket.getPriority() == TicketPriority.HIGH || ticket.getPriority() == TicketPriority.CRITICAL)
                    && ticket.getStatus() != TicketStatus.RESOLVED
                    && ticket.getStatus() != TicketStatus.CLOSED) {
                highOrCritical++;
            }
        }

        dto.setTotalTickets(assigned.size());
        dto.setNewTickets(newCount);
        dto.setAssignedTickets(assignedCount);
        dto.setInProgressTickets(inProgressCount);
        dto.setResolvedTickets(resolvedCount);
        dto.setClosedTickets(closedCount);
        dto.setHighOrCriticalTickets(highOrCritical);
        dto.setKnowledgeArticlesCount(knowledgeRepository.count());

        Map<String, Long> byStatus = new LinkedHashMap<>();
        byStatus.put("ASSIGNED", assignedCount);
        byStatus.put("IN_PROGRESS", inProgressCount);
        byStatus.put("RESOLVED", resolvedCount);
        byStatus.put("CLOSED", closedCount);
        dto.setTicketsByStatus(byStatus);

        dto.setRecentTickets(ticketService.convertList(assigned.stream().limit(5).toList()));
        return dto;
    }

    @Transactional(readOnly = true)
    public DashboardMetricsResponse getAdminDashboard() {
        DashboardMetricsResponse dto = new DashboardMetricsResponse();
        dto.setRole("ADMIN");

        long newCount = ticketRepository.countByStatus(TicketStatus.NEW);
        long assignedCount = ticketRepository.countByStatus(TicketStatus.ASSIGNED);
        long inProgressCount = ticketRepository.countByStatus(TicketStatus.IN_PROGRESS);
        long resolvedCount = ticketRepository.countByStatus(TicketStatus.RESOLVED);
        long closedCount = ticketRepository.countByStatus(TicketStatus.CLOSED);

        long lowPriority = ticketRepository.countByPriority(TicketPriority.LOW);
        long mediumPriority = ticketRepository.countByPriority(TicketPriority.MEDIUM);
        long highPriority = ticketRepository.countByPriority(TicketPriority.HIGH);
        long criticalPriority = ticketRepository.countByPriority(TicketPriority.CRITICAL);

        dto.setTotalTickets(ticketRepository.count());
        dto.setNewTickets(newCount);
        dto.setAssignedTickets(assignedCount);
        dto.setInProgressTickets(inProgressCount);
        dto.setResolvedTickets(resolvedCount);
        dto.setClosedTickets(closedCount);
        dto.setUnassignedTickets(ticketRepository.countUnassignedTickets());
        dto.setHighOrCriticalTickets(highPriority + criticalPriority);
        dto.setTotalUsers(userRepository.count());
        dto.setSupportEngineersCount(userRepository.countByRole("SUPPORT_ENGINEER"));
        dto.setTotalTeams(teamRepository.count());
        dto.setKnowledgeArticlesCount(knowledgeRepository.count());
        dto.setAiCompletedCount(aiAnalysisRepository.countByStatus(AiAnalysisStatus.COMPLETED));
        dto.setAiFailedCount(aiAnalysisRepository.countByStatus(AiAnalysisStatus.FAILED));

        Map<String, Long> byStatus = new LinkedHashMap<>();
        byStatus.put("NEW", newCount);
        byStatus.put("ASSIGNED", assignedCount);
        byStatus.put("IN_PROGRESS", inProgressCount);
        byStatus.put("RESOLVED", resolvedCount);
        byStatus.put("CLOSED", closedCount);
        dto.setTicketsByStatus(byStatus);

        Map<String, Long> byPriority = new LinkedHashMap<>();
        byPriority.put("LOW", lowPriority);
        byPriority.put("MEDIUM", mediumPriority);
        byPriority.put("HIGH", highPriority);
        byPriority.put("CRITICAL", criticalPriority);
        dto.setTicketsByPriority(byPriority);

        dto.setTeamWorkloads(computeTeamWorkloads());

        List<Ticket> recent = ticketRepository.findAll(
                PageRequest.of(0, 6, Sort.by(Sort.Direction.DESC, "createdAt"))
        ).getContent();
        dto.setRecentTickets(ticketService.convertList(recent));

        return dto;
    }

    private List<TeamWorkloadDto> computeTeamWorkloads() {
        List<Team> teams = teamRepository.findAll();
        List<TicketAssignment> allAssignments = assignmentRepository.findAll();
        Map<Long, TicketAssignment> latestByTicket = new HashMap<>();

        for (TicketAssignment assignment : allAssignments) {
            Long ticketId = assignment.getTicket().getId();
            TicketAssignment existing = latestByTicket.get(ticketId);
            if (existing == null
                    || assignment.getAssignedAt().isAfter(existing.getAssignedAt())
                    || (assignment.getAssignedAt().equals(existing.getAssignedAt())
                        && assignment.getId() > existing.getId())) {
                latestByTicket.put(ticketId, assignment);
            }
        }

        List<TeamWorkloadDto> workloads = new ArrayList<>();
        for (Team team : teams) {
            long members = membershipRepository.findByTeamId(team.getId()).size();
            long activeTickets = latestByTicket.values().stream()
                    .filter(ta -> ta.getTeam().getId().equals(team.getId()))
                    .filter(ta -> ta.getTicket().getStatus() != TicketStatus.RESOLVED
                            && ta.getTicket().getStatus() != TicketStatus.CLOSED)
                    .count();
            workloads.add(new TeamWorkloadDto(team.getId(), team.getName(), members, activeTickets));
        }
        return workloads;
    }
}
