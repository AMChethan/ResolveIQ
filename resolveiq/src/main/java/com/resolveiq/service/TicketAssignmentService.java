package com.resolveiq.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.resolveiq.dto.AssignTicketRequest;
import com.resolveiq.dto.TicketAssignmentResponse;
import com.resolveiq.entity.*;
import com.resolveiq.enums.TicketStatus;
import com.resolveiq.exception.ResourceNotFoundException;
import com.resolveiq.exception.TicketNotFoundException;
import com.resolveiq.repository.*;

@Service
public class TicketAssignmentService {

    private final TicketAssignmentRepository assignmentRepository;
    private final TicketRepository ticketRepository;
    private final TeamRepository teamRepository;
    private final UserRepository userRepository;
    private final TeamMembershipRepository membershipRepository;
    private final TicketHistoryService historyService;
    private final TicketAccessService ticketAccessService;

    public TicketAssignmentService(
            TicketAssignmentRepository assignmentRepository,
            TicketRepository ticketRepository,
            TeamRepository teamRepository,
            UserRepository userRepository,
            TeamMembershipRepository membershipRepository,
            TicketHistoryService historyService,
            TicketAccessService ticketAccessService) {

        this.assignmentRepository = assignmentRepository;
        this.ticketRepository = ticketRepository;
        this.teamRepository = teamRepository;
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.historyService = historyService;
        this.ticketAccessService = ticketAccessService;
    }

    private void requireAdmin(User user) {
        if (!ticketAccessService.isAdmin(user)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only administrators can assign tickets");
        }
    }

    @Transactional
    public TicketAssignmentResponse assignTicket(
            AssignTicketRequest request,
            User authenticatedUser) {

        requireAdmin(authenticatedUser);

        Ticket ticket = ticketRepository.findById(request.getTicketId())
                .orElseThrow(() -> new TicketNotFoundException("Ticket not found with ID: " + request.getTicketId()));

        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Closed tickets cannot be reassigned");
        }

        Team team = teamRepository.findById(request.getTeamId())
                .orElseThrow(() -> new ResourceNotFoundException("Team not found with ID: " + request.getTeamId()));

        User assignedTo = userRepository.findById(request.getAssignedToId())
                .orElseThrow(() -> new ResourceNotFoundException("Assigned user not found with ID: " + request.getAssignedToId()));

        if (!"SUPPORT_ENGINEER".equals(assignedTo.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Tickets can only be assigned to Support Engineers");
        }

        if (!assignedTo.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot assign ticket to a deactivated Support Engineer");
        }

        boolean isMember = membershipRepository.existsByUserIdAndTeamId(
                assignedTo.getId(), team.getId());

        if (!isMember) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Support Engineer does not belong to the selected team");
        }

        List<TicketAssignment> previousAssignments =
                assignmentRepository.findByTicketIdOrderByAssignedAtDesc(ticket.getId());

        TicketAssignment previousAssignment =
                previousAssignments.isEmpty() ? null : previousAssignments.get(0);

        String oldAssignment = previousAssignment == null
                ? "UNASSIGNED"
                : "Team: " + previousAssignment.getTeam().getName()
                    + ", Assignee: " + previousAssignment.getAssignedTo().getFullName();

        String newAssignment =
                "Team: " + team.getName() + ", Assignee: " + assignedTo.getFullName();

        TicketAssignment assignment = new TicketAssignment();
        assignment.setTicket(ticket);
        assignment.setTeam(team);
        assignment.setAssignedTo(assignedTo);
        assignment.setAssignedBy(authenticatedUser);
        assignment.setAssignmentNote(request.getAssignmentNote());

        TicketAssignment saved = assignmentRepository.save(assignment);

        String action = previousAssignment == null ? "TICKET_ASSIGNED" : "TICKET_REASSIGNED";

        historyService.recordHistory(
                ticket,
                authenticatedUser,
                action,
                oldAssignment,
                newAssignment,
                request.getAssignmentNote()
        );

        if (ticket.getStatus() == TicketStatus.NEW) {
            ticket.setStatus(TicketStatus.ASSIGNED);
            ticketRepository.save(ticket);

            historyService.recordHistory(
                    ticket,
                    authenticatedUser,
                    "STATUS_CHANGED",
                    TicketStatus.NEW.name(),
                    TicketStatus.ASSIGNED.name(),
                    "Ticket assigned to " + assignedTo.getFullName()
            );
        }

        return convertToResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<TicketAssignmentResponse> getAssignmentHistory(
            Long ticketId,
            User authenticatedUser) {

        ticketAccessService.requireViewAccess(ticketId, authenticatedUser);

        return assignmentRepository
                .findByTicketIdOrderByAssignedAtDesc(ticketId)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    private TicketAssignmentResponse convertToResponse(TicketAssignment assignment) {
        return new TicketAssignmentResponse(
                assignment.getId(),
                assignment.getTicket().getId(),
                assignment.getTicket().getTitle(),
                assignment.getTeam().getId(),
                assignment.getTeam().getName(),
                assignment.getAssignedTo().getId(),
                assignment.getAssignedTo().getFullName(),
                assignment.getAssignedBy().getId(),
                assignment.getAssignedBy().getFullName(),
                assignment.getAssignedAt(),
                assignment.getAssignmentNote()
        );
    }
}
