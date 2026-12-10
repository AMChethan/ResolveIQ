package com.resolveiq.controller;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.resolveiq.dto.TicketHistoryResponse;
import com.resolveiq.entity.User;
import com.resolveiq.service.TicketHistoryService;
import com.resolveiq.service.UserService;

@RestController
@RequestMapping("/api/ticket-history")
public class TicketHistoryController {

    private final TicketHistoryService historyService;
    private final UserService userService;

    public TicketHistoryController(
            TicketHistoryService historyService,
            UserService userService) {
        this.historyService = historyService;
        this.userService = userService;
    }

    @GetMapping("/ticket/{ticketId}")
    public List<TicketHistoryResponse> getTicketHistory(
            @PathVariable Long ticketId,
            Authentication authentication) {

        User actor = userService.getUserByEmailOrThrow(authentication.getName());
        return historyService.getTicketHistory(ticketId, actor);
    }
}
