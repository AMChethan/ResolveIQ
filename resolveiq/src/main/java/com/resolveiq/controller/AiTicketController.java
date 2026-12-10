package com.resolveiq.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.resolveiq.dto.AiAnalysisResponse;
import com.resolveiq.dto.SimilarTicketResponse;
import com.resolveiq.entity.User;
import com.resolveiq.service.AiTicketAnalysisService;
import com.resolveiq.service.UserService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

@RestController
@RequestMapping("/api/ai")
public class AiTicketController {

    private final AiTicketAnalysisService aiTicketAnalysisService;
    private final UserService userService;

    public AiTicketController(
            AiTicketAnalysisService aiTicketAnalysisService,
            UserService userService) {
        this.aiTicketAnalysisService = aiTicketAnalysisService;
        this.userService = userService;
    }

    @PostMapping("/analyze")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT_ENGINEER')")
    public ResponseEntity<String> analyzeTicket(
            @Valid @RequestBody AiAnalysisRequest request) {

        String analysis = aiTicketAnalysisService.analyzeTicket(
                request.getTitle(),
                request.getDescription()
        );
        return ResponseEntity.ok(analysis);
    }

    @PostMapping("/tickets/{ticketId}/analyze")
    public ResponseEntity<AiAnalysisResponse> analyzeAndSave(
            @PathVariable Long ticketId,
            Authentication authentication) {

        User actor = userService.getUserByEmailOrThrow(authentication.getName());
        return ResponseEntity.ok(
                aiTicketAnalysisService.analyzeAndSaveAuthorized(ticketId, actor)
        );
    }

    @PostMapping("/tickets/{ticketId}/retry")
    public ResponseEntity<AiAnalysisResponse> retryAnalysis(
            @PathVariable Long ticketId,
            Authentication authentication) {

        User actor = userService.getUserByEmailOrThrow(authentication.getName());
        return ResponseEntity.ok(
                aiTicketAnalysisService.retryAnalysis(ticketId, actor)
        );
    }

    @GetMapping("/tickets/{ticketId}/analysis")
    public ResponseEntity<AiAnalysisResponse> getAnalysis(
            @PathVariable Long ticketId,
            Authentication authentication) {

        User actor = userService.getUserByEmailOrThrow(authentication.getName());
        return ResponseEntity.ok(
                aiTicketAnalysisService.getAnalysis(ticketId, actor)
        );
    }

    @GetMapping("/tickets/{ticketId}/similar")
    public ResponseEntity<List<SimilarTicketResponse>> getSimilarTickets(
            @PathVariable Long ticketId,
            Authentication authentication) {

        User actor = userService.getUserByEmailOrThrow(authentication.getName());
        return ResponseEntity.ok(
                aiTicketAnalysisService.findSimilarTickets(ticketId, actor)
        );
    }

    public static class AiAnalysisRequest {

        @NotBlank(message = "Ticket title is required")
        private String title;

        @NotBlank(message = "Ticket description is required")
        private String description;

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }
    }
}
