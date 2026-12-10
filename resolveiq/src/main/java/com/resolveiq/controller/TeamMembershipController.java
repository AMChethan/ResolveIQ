package com.resolveiq.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.resolveiq.dto.AddTeamMemberRequest;
import com.resolveiq.dto.TeamMembershipResponse;
import com.resolveiq.dto.UpdateTeamMembershipRequest;
import com.resolveiq.entity.User;
import com.resolveiq.service.TeamMembershipService;
import com.resolveiq.service.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/team-memberships")
public class TeamMembershipController {

    private final TeamMembershipService membershipService;
    private final UserService userService;

    public TeamMembershipController(
            TeamMembershipService membershipService,
            UserService userService) {
        this.membershipService = membershipService;
        this.userService = userService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TeamMembershipResponse> addMember(
            @Valid @RequestBody AddTeamMemberRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(membershipService.addMember(request));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TeamMembershipResponse> updateMembership(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTeamMembershipRequest request) {
        return ResponseEntity.ok(membershipService.updateMembership(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> removeMember(@PathVariable Long id) {
        membershipService.removeMember(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/team/{teamId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT_ENGINEER')")
    public ResponseEntity<List<TeamMembershipResponse>> getTeamMembers(
            @PathVariable Long teamId) {

        return ResponseEntity.ok(
                membershipService.getTeamMembers(teamId));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<TeamMembershipResponse>> getUserTeams(
            @PathVariable Long userId,
            Authentication authentication) {

        User actor = userService.getUserByEmailOrThrow(authentication.getName());
        if (!"ADMIN".equals(actor.getRole()) && !actor.getId().equals(userId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You can only view your own team memberships");
        }

        return ResponseEntity.ok(
                membershipService.getUserTeams(userId));
    }
}
