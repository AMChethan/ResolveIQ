package com.resolveiq.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.resolveiq.dto.CreateCommentRequest;
import com.resolveiq.dto.TicketCommentResponse;
import com.resolveiq.entity.User;
import com.resolveiq.service.TicketCommentService;
import com.resolveiq.service.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/ticket-comments")
public class TicketCommentController {

    private final TicketCommentService commentService;
    private final UserService userService;

    public TicketCommentController(
            TicketCommentService commentService,
            UserService userService) {
        this.commentService = commentService;
        this.userService = userService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketCommentResponse addComment(
            @Valid @RequestBody CreateCommentRequest request,
            Authentication authentication) {

        User actor = userService.getUserByEmailOrThrow(authentication.getName());
        return commentService.addComment(request, actor);
    }

    @GetMapping("/ticket/{ticketId}")
    public List<TicketCommentResponse> getCommentsByTicket(
            @PathVariable Long ticketId,
            Authentication authentication) {

        User actor = userService.getUserByEmailOrThrow(authentication.getName());
        return commentService.getCommentsByTicket(ticketId, actor);
    }
}
