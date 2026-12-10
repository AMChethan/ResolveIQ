package com.resolveiq.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.resolveiq.dto.CreateTeamRequest;
import com.resolveiq.dto.TeamResponse;
import com.resolveiq.entity.Team;
import com.resolveiq.exception.ResourceNotFoundException;
import com.resolveiq.repository.TeamMembershipRepository;
import com.resolveiq.repository.TeamRepository;
import com.resolveiq.repository.TicketAssignmentRepository;

@Service
public class TeamService {

    private final TeamRepository teamRepository;
    private final TeamMembershipRepository membershipRepository;
    private final TicketAssignmentRepository assignmentRepository;

    public TeamService(
            TeamRepository teamRepository,
            TeamMembershipRepository membershipRepository,
            TicketAssignmentRepository assignmentRepository) {
        this.teamRepository = teamRepository;
        this.membershipRepository = membershipRepository;
        this.assignmentRepository = assignmentRepository;
    }

    @Transactional
    public TeamResponse createTeam(CreateTeamRequest request) {
        String name = request.getName().trim();
        if (teamRepository.existsByNameIgnoreCase(name)) {
            throw new IllegalArgumentException("Team name already exists");
        }

        Team team = new Team();
        team.setName(name);
        team.setDescription(request.getDescription() != null ? request.getDescription().trim() : null);

        Team savedTeam = teamRepository.save(team);
        return convertToResponse(savedTeam);
    }

    @Transactional
    public TeamResponse updateTeam(Long id, CreateTeamRequest request) {
        Team team = teamRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found with ID: " + id));

        String newName = request.getName().trim();
        if (!team.getName().equalsIgnoreCase(newName) && teamRepository.existsByNameIgnoreCase(newName)) {
            throw new IllegalArgumentException("Team name already exists");
        }

        team.setName(newName);
        team.setDescription(request.getDescription() != null ? request.getDescription().trim() : null);
        return convertToResponse(teamRepository.save(team));
    }

    @Transactional
    public void deleteTeam(Long id) {
        Team team = teamRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found with ID: " + id));

        if (!assignmentRepository.findByTeamId(id).isEmpty()) {
            throw new IllegalStateException("Cannot delete team with existing ticket assignments");
        }

        membershipRepository.deleteAll(membershipRepository.findByTeamId(id));
        teamRepository.delete(team);
    }

    @Transactional(readOnly = true)
    public List<TeamResponse> getAllTeams() {
        return teamRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    private TeamResponse convertToResponse(Team team) {
        return new TeamResponse(
                team.getId(),
                team.getName(),
                team.getDescription(),
                team.getCreatedAt()
        );
    }
}
