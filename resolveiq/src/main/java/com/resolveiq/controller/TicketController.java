package com.resolveiq.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import com.resolveiq.dto.CreateTicketRequest;
import com.resolveiq.dto.UpdateTicketRequest;
import com.resolveiq.dto.UpdateTicketStatusRequest;
import com.resolveiq.dto.TicketResponse;
import com.resolveiq.entity.Ticket;
import com.resolveiq.entity.User;
import com.resolveiq.enums.TicketPriority;
import com.resolveiq.enums.TicketStatus;
import com.resolveiq.service.TicketService;
import com.resolveiq.service.UserService;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;
    private final UserService userService;

    public TicketController(
            TicketService ticketService,
            UserService userService) {

        this.ticketService = ticketService;
        this.userService = userService;
    }

    // CREATE TICKET
    @PostMapping
    public ResponseEntity<TicketResponse> createTicket(
            @Valid @RequestBody CreateTicketRequest request,
            Authentication authentication) {

        User loggedInUser = userService.getUserByEmailOrThrow(authentication.getName());

        Ticket ticket = new Ticket();
        ticket.setTitle(request.getTitle().trim());
        ticket.setDescription(request.getDescription().trim());
        if (request.getPriority() != null) {
            ticket.setPriority(request.getPriority());
        }
        if (request.getCategory() != null && !request.getCategory().isBlank()) {
            ticket.setCategory(request.getCategory().trim());
        }

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ticketService.createTicket(ticket, loggedInUser.getId()));
    }

    // ROLE-BASED TICKET LIST (WITH OPTIONAL FILTERS)
    @GetMapping
    public Page<TicketResponse> getAllTickets(
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(required = false) TicketPriority priority,
            @RequestParam(required = false) String keyword,
            Pageable pageable,
            Authentication authentication) {

        User loggedInUser = userService.getUserByEmailOrThrow(authentication.getName());
        return ticketService.getTicketsForUser(loggedInUser, status, priority, keyword, pageable);
    }

    // GET TICKET BY ID
    @GetMapping("/{id}")
    public TicketResponse getTicketById(
            @PathVariable Long id,
            Authentication authentication) {

        User loggedInUser = userService.getUserByEmailOrThrow(authentication.getName());
        return ticketService.getTicketById(id, loggedInUser);
    }

    // UPDATE TICKET
    @PutMapping("/{id}")
    public TicketResponse updateTicket(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTicketRequest request,
            Authentication authentication) {

        User loggedInUser = userService.getUserByEmailOrThrow(authentication.getName());

        Ticket ticket = new Ticket();
        ticket.setTitle(request.getTitle());
        ticket.setDescription(request.getDescription());
        ticket.setPriority(request.getPriority());
        ticket.setCategory(request.getCategory());

        return ticketService.updateTicket(id, ticket, loggedInUser);
    }

    // DELETE TICKET - ADMIN ONLY
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteTicket(
            @PathVariable Long id,
            Authentication authentication) {

        User loggedInUser = userService.getUserByEmailOrThrow(authentication.getName());
        ticketService.deleteTicket(id, loggedInUser);
        return ResponseEntity.noContent().build();
    }

    // ROLE-BASED SEARCH
    @GetMapping("/search")
    public Page<TicketResponse> searchTickets(
            @RequestParam String keyword,
            Pageable pageable,
            Authentication authentication) {

        User loggedInUser = userService.getUserByEmailOrThrow(authentication.getName());
        return ticketService.searchTickets(keyword, pageable, loggedInUser);
    }

    // UPDATE TICKET STATUS
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT_ENGINEER')")
    public TicketResponse updateTicketStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTicketStatusRequest request,
            Authentication authentication) {

        User loggedInUser = userService.getUserByEmailOrThrow(authentication.getName());

        return ticketService.updateTicketStatus(
                id,
                request.getStatus(),
                request.getResolutionNotes(),
                loggedInUser
        );
    }
}
