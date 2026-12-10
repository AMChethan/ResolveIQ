package com.resolveiq.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.resolveiq.dto.AssignTicketRequest;
import com.resolveiq.dto.TicketAssignmentResponse;
import com.resolveiq.entity.User;
import com.resolveiq.service.TicketAssignmentService;
import com.resolveiq.service.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/ticket-assignments")
public class TicketAssignmentController {

    private final TicketAssignmentService assignmentService;
    private final UserService userService;

    public TicketAssignmentController(
            TicketAssignmentService assignmentService,
            UserService userService) {
        this.assignmentService = assignmentService;
        this.userService = userService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TicketAssignmentResponse> assignTicket(
            @Valid @RequestBody AssignTicketRequest request,
            Authentication authentication) {

        User loggedInUser = userService.getUserByEmailOrThrow(authentication.getName());
        TicketAssignmentResponse response = assignmentService.assignTicket(request, loggedInUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/ticket/{ticketId}")
    public ResponseEntity<List<TicketAssignmentResponse>> getAssignmentHistory(
            @PathVariable Long ticketId,
            Authentication authentication) {

        User loggedInUser = userService.getUserByEmailOrThrow(authentication.getName());
        return ResponseEntity.ok(
                assignmentService.getAssignmentHistory(ticketId, loggedInUser));
    }
}
