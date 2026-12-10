package com.resolveiq.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.resolveiq.dto.SmartAssignmentResponse;
import com.resolveiq.service.SmartAssignmentService;

@RestController
@RequestMapping("/api/assignments")
public class SmartAssignmentController {

    private final SmartAssignmentService smartAssignmentService;

    public SmartAssignmentController(
            SmartAssignmentService smartAssignmentService) {
        this.smartAssignmentService = smartAssignmentService;
    }

    @GetMapping("/smart-recommendations/{ticketId}")
    @PreAuthorize("hasRole('ADMIN')")
    public List<SmartAssignmentResponse> getRecommendations(
            @PathVariable Long ticketId) {

        return smartAssignmentService.recommendAssignments(ticketId);
    }
}
