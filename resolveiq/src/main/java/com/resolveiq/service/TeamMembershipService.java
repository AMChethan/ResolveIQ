package com.resolveiq.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.resolveiq.dto.AddTeamMemberRequest;
import com.resolveiq.dto.TeamMembershipResponse;
import com.resolveiq.dto.UpdateTeamMembershipRequest;
import com.resolveiq.entity.Team;
import com.resolveiq.entity.TeamMembership;
import com.resolveiq.entity.User;
import com.resolveiq.exception.ResourceNotFoundException;
import com.resolveiq.repository.TeamMembershipRepository;
import com.resolveiq.repository.TeamRepository;
import com.resolveiq.repository.UserRepository;

@Service
public class TeamMembershipService {

    private final TeamMembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final TeamRepository teamRepository;

    public TeamMembershipService(
            TeamMembershipRepository membershipRepository,
            UserRepository userRepository,
            TeamRepository teamRepository) {

        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
        this.teamRepository = teamRepository;
    }

    @Transactional
    public TeamMembershipResponse addMember(AddTeamMemberRequest request) {

        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + request.getUserId()));

        if (!"SUPPORT_ENGINEER".equals(user.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only users with SUPPORT_ENGINEER role can be added to support teams");
        }

        Team team = teamRepository.findById(request.getTeamId())
                .orElseThrow(() -> new ResourceNotFoundException("Team not found with ID: " + request.getTeamId()));

        if (membershipRepository.existsByUserIdAndTeamId(
                request.getUserId(), request.getTeamId())) {
            throw new IllegalArgumentException(
                    "User is already a member of this team");
        }

        TeamMembership membership = new TeamMembership();
        membership.setUser(user);
        membership.setTeam(team);
        membership.setSkills(request.getSkills() != null ? request.getSkills().trim() : null);
        membership.setMaxWorkload(request.getMaxWorkload() != null ? request.getMaxWorkload() : 10);

        TeamMembership saved = membershipRepository.save(membership);
        return convertToResponse(saved);
    }

    @Transactional
    public TeamMembershipResponse updateMembership(Long membershipId, UpdateTeamMembershipRequest request) {
        TeamMembership membership = membershipRepository.findById(membershipId)
                .orElseThrow(() -> new ResourceNotFoundException("Team membership not found with ID: " + membershipId));

        if (request.getSkills() != null) {
            membership.setSkills(request.getSkills().trim());
        }
        if (request.getMaxWorkload() != null) {
            membership.setMaxWorkload(request.getMaxWorkload());
        }

        return convertToResponse(membershipRepository.save(membership));
    }

    @Transactional
    public void removeMember(Long membershipId) {
        if (!membershipRepository.existsById(membershipId)) {
            throw new ResourceNotFoundException("Team membership not found with ID: " + membershipId);
        }
        membershipRepository.deleteById(membershipId);
    }

    @Transactional(readOnly = true)
    public List<TeamMembershipResponse> getTeamMembers(Long teamId) {
        if (!teamRepository.existsById(teamId)) {
            throw new ResourceNotFoundException("Team not found with ID: " + teamId);
        }

        return membershipRepository.findByTeamId(teamId)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TeamMembershipResponse> getUserTeams(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User not found with ID: " + userId);
        }

        return membershipRepository.findByUserId(userId)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    private TeamMembershipResponse convertToResponse(TeamMembership membership) {
        return new TeamMembershipResponse(
                membership.getId(),
                membership.getUser().getId(),
                membership.getUser().getFullName(),
                membership.getTeam().getId(),
                membership.getTeam().getName(),
                membership.getSkills(),
                membership.getMaxWorkload(),
                membership.getJoinedAt()
        );
    }
}
