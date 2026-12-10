package com.resolveiq.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.resolveiq.entity.Ticket;
import com.resolveiq.entity.TicketAssignment;
import com.resolveiq.entity.User;
import com.resolveiq.exception.TicketNotFoundException;
import com.resolveiq.repository.TicketAssignmentRepository;
import com.resolveiq.repository.TicketRepository;

@Service
public class TicketAccessService {

    private final TicketRepository ticketRepository;
    private final TicketAssignmentRepository assignmentRepository;

    public TicketAccessService(
            TicketRepository ticketRepository,
            TicketAssignmentRepository assignmentRepository) {
        this.ticketRepository = ticketRepository;
        this.assignmentRepository = assignmentRepository;
    }

    public boolean isAdmin(User user) {
        return user != null && "ADMIN".equals(user.getRole());
    }

    public boolean isEmployee(User user) {
        return user != null && "EMPLOYEE".equals(user.getRole());
    }

    public boolean isSupportEngineer(User user) {
        return user != null && "SUPPORT_ENGINEER".equals(user.getRole());
    }

    public Ticket getTicketOrThrow(Long ticketId) {
        return ticketRepository.findById(ticketId)
                .orElseThrow(() -> new TicketNotFoundException("Ticket not found with ID: " + ticketId));
    }

    public TicketAssignment getLatestAssignment(Long ticketId) {
        List<TicketAssignment> assignments =
                assignmentRepository.findByTicketIdOrderByAssignedAtDesc(ticketId);
        return assignments.isEmpty() ? null : assignments.get(0);
    }

    public boolean isCurrentlyAssigned(Long ticketId, Long userId) {
        TicketAssignment latest = getLatestAssignment(ticketId);
        return latest != null && latest.getAssignedTo().getId().equals(userId);
    }

    public boolean canViewTicket(Ticket ticket, User user) {
        if (isAdmin(user)) {
            return true;
        }
        if (isEmployee(user)) {
            return ticket.getCreatedBy().getId().equals(user.getId());
        }
        if (isSupportEngineer(user)) {
            return isCurrentlyAssigned(ticket.getId(), user.getId());
        }
        return false;
    }

    public Ticket requireViewAccess(Long ticketId, User user) {
        Ticket ticket = getTicketOrThrow(ticketId);
        if (!canViewTicket(ticket, user)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to access this ticket"
            );
        }
        return ticket;
    }
}
