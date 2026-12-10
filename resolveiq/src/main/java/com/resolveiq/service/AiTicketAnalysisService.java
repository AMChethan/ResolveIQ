package com.resolveiq.service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.resolveiq.dto.AiAnalysisResponse;
import com.resolveiq.dto.SimilarTicketResponse;
import com.resolveiq.entity.AiAnalysis;
import com.resolveiq.entity.Ticket;
import com.resolveiq.entity.User;
import com.resolveiq.enums.AiAnalysisStatus;
import com.resolveiq.exception.ResourceNotFoundException;
import com.resolveiq.exception.TicketNotFoundException;
import com.resolveiq.repository.AiAnalysisRepository;
import com.resolveiq.repository.TicketRepository;

@Service
public class AiTicketAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(AiTicketAnalysisService.class);

    private final ChatClient chatClient;
    private final TicketRepository ticketRepository;
    private final AiAnalysisRepository aiAnalysisRepository;
    private final TicketAccessService ticketAccessService;

    public AiTicketAnalysisService(
            ChatClient.Builder builder,
            TicketRepository ticketRepository,
            AiAnalysisRepository aiAnalysisRepository,
            TicketAccessService ticketAccessService) {

        this.chatClient = builder.build();
        this.ticketRepository = ticketRepository;
        this.aiAnalysisRepository = aiAnalysisRepository;
        this.ticketAccessService = ticketAccessService;
    }

    public String analyzeTicket(String title, String description) {
        String prompt = """
                You are an experienced IT support ticket analyst.

                Analyze the following support ticket.

                Ticket title: %s
                Ticket description: %s

                Return your analysis in this exact format:

                Category: Software, Hardware, Network, Security, Database, or Other
                Priority: LOW, MEDIUM, HIGH, or CRITICAL
                Reason: Brief explanation
                Recommended Team: Team name
                Suggested Action: One practical next step

                Do not invent facts that are not present in the ticket.
                Return only these five fields.
                """.formatted(title, description);

        try {
            return chatClient.prompt()
                    .user(prompt)
                    .call()
                    .content();
        } catch (Exception ex) {
            log.warn("AI analyzeTicket call failed: {}", ex.getMessage());
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI service is currently unavailable. Please try again later."
            );
        }
    }

    @Transactional
    public void markPending(Long ticketId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new TicketNotFoundException("Ticket not found with ID: " + ticketId));

        AiAnalysis analysis = aiAnalysisRepository.findByTicketId(ticketId)
                .orElseGet(AiAnalysis::new);
        analysis.setTicket(ticket);
        analysis.setStatus(AiAnalysisStatus.PENDING);
        analysis.setErrorMessage(null);
        aiAnalysisRepository.save(analysis);
    }

    @Transactional
    public AiAnalysisResponse analyzeAndSave(Long ticketId) {
        return executeAnalysis(ticketId, false);
    }

    @Transactional
    public AiAnalysisResponse retryAnalysis(Long ticketId, User actor) {
        ticketAccessService.requireViewAccess(ticketId, actor);
        return executeAnalysis(ticketId, true);
    }

    @Transactional
    public AiAnalysisResponse analyzeAndSaveAuthorized(Long ticketId, User actor) {
        ticketAccessService.requireViewAccess(ticketId, actor);
        return executeAnalysis(ticketId, false);
    }

    private AiAnalysisResponse executeAnalysis(Long ticketId, boolean isRetry) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new TicketNotFoundException("Ticket not found with ID: " + ticketId));

        AiAnalysis analysis = aiAnalysisRepository.findByTicketId(ticketId)
                .orElseGet(AiAnalysis::new);

        analysis.setTicket(ticket);
        if (isRetry) {
            int currentRetries = analysis.getRetryCount() == null ? 0 : analysis.getRetryCount();
            analysis.setRetryCount(currentRetries + 1);
        }

        try {
            String rawResponse = callLlmForTicket(ticket.getTitle(), ticket.getDescription());

            analysis.setStatus(AiAnalysisStatus.COMPLETED);
            analysis.setErrorMessage(null);
            analysis.setRawResponse(rawResponse);
            analysis.setCategory(extractField(rawResponse, "Category"));
            analysis.setPriority(extractField(rawResponse, "Priority"));
            analysis.setReason(extractField(rawResponse, "Reason"));
            analysis.setRecommendedTeam(extractField(rawResponse, "Recommended Team"));
            analysis.setSuggestedAction(extractField(rawResponse, "Suggested Action"));
            analysis.setAnalyzedAt(LocalDateTime.now());
        } catch (Exception ex) {
            log.warn("AI analysis failed for ticket {}: {}", ticketId, ex.getMessage());
            analysis.setStatus(AiAnalysisStatus.FAILED);
            analysis.setErrorMessage(truncate(ex.getMessage(), 950));
            if (analysis.getCategory() == null) {
                analysis.setCategory("Unavailable");
            }
            if (analysis.getPriority() == null) {
                analysis.setPriority(ticket.getPriority() != null ? ticket.getPriority().name() : "MEDIUM");
            }
            if (analysis.getReason() == null) {
                analysis.setReason("AI analysis could not be completed while the AI service was unavailable.");
            }
            if (analysis.getRecommendedTeam() == null) {
                analysis.setRecommendedTeam("Manual Triage");
            }
            if (analysis.getSuggestedAction() == null) {
                analysis.setSuggestedAction("Review ticket manually or retry AI analysis once the AI service recovers.");
            }
            analysis.setAnalyzedAt(LocalDateTime.now());
        }

        AiAnalysis saved = aiAnalysisRepository.save(analysis);
        return toResponse(saved);
    }

    protected String callLlmForTicket(String title, String description) {
        String prompt = """
                You are an experienced IT support ticket analyst.

                Analyze the following support ticket.

                Ticket title: %s
                Ticket description: %s

                Return your analysis in this exact format:

                Category: Software, Hardware, Network, Security, Database, or Other
                Priority: LOW, MEDIUM, HIGH, or CRITICAL
                Reason: Brief explanation
                Recommended Team: Team name
                Suggested Action: One practical next step

                Do not invent facts that are not present in the ticket.
                Return only these five fields.
                """.formatted(title, description);

        return chatClient.prompt()
                .user(prompt)
                .call()
                .content();
    }

    @Transactional(readOnly = true)
    public AiAnalysisResponse getAnalysis(Long ticketId, User actor) {
        ticketAccessService.requireViewAccess(ticketId, actor);

        AiAnalysis analysis = aiAnalysisRepository.findByTicketId(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "AI analysis not found for ticket: " + ticketId));

        return toResponse(analysis);
    }

    @Transactional(readOnly = true)
    public List<SimilarTicketResponse> findSimilarTickets(Long ticketId, User actor) {
        Ticket target = ticketAccessService.requireViewAccess(ticketId, actor);

        List<Ticket> candidates = ticketRepository.findRecentOtherTickets(
                ticketId, PageRequest.of(0, 100));

        // Employees must never see other employees' private tickets.
        if (ticketAccessService.isEmployee(actor)) {
            candidates = candidates.stream()
                    .filter(candidate -> candidate.getCreatedBy().getId().equals(actor.getId()))
                    .toList();
        }

        Set<String> targetTokens = tokenize(
                safe(target.getTitle()) + " " + safe(target.getDescription()));

        if (targetTokens.isEmpty()) {
            return Collections.emptyList();
        }

        List<SimilarTicketResponse> matches = new ArrayList<>();

        for (Ticket candidate : candidates) {
            Set<String> candidateTokens = tokenize(
                    safe(candidate.getTitle()) + " " + safe(candidate.getDescription()));

            if (candidateTokens.isEmpty()) {
                continue;
            }

            double jaccard = jaccardSimilarity(targetTokens, candidateTokens);
            double titleBoost = jaccardSimilarity(
                    tokenize(safe(target.getTitle())),
                    tokenize(safe(candidate.getTitle()))
            );
            double combined = Math.min(1.0, (jaccard * 0.65) + (titleBoost * 0.35));

            if (combined >= 0.18) {
                boolean potentialDuplicate = combined >= 0.55;
                String reason = potentialDuplicate
                        ? "High lexical overlap in title and issue description (advisory duplicate warning — human review required)"
                        : "Related technical keywords and issue pattern";

                matches.add(new SimilarTicketResponse(
                        candidate.getId(),
                        candidate.getTitle(),
                        candidate.getStatus(),
                        candidate.getPriority(),
                        candidate.getCategory(),
                        Math.round(combined * 1000.0) / 10.0,
                        potentialDuplicate,
                        reason
                ));
            }
        }

        return matches.stream()
                .sorted(Comparator.comparingDouble(SimilarTicketResponse::getSimilarityScore).reversed())
                .limit(5)
                .toList();
    }

    private AiAnalysisResponse toResponse(AiAnalysis analysis) {
        return new AiAnalysisResponse(
                analysis.getId(),
                analysis.getTicket().getId(),
                analysis.getStatus(),
                analysis.getCategory(),
                analysis.getPriority(),
                analysis.getReason(),
                analysis.getRecommendedTeam(),
                analysis.getSuggestedAction(),
                analysis.getErrorMessage(),
                analysis.getRetryCount(),
                analysis.getAnalyzedAt(),
                analysis.getUpdatedAt()
        );
    }

    private String extractField(String response, String fieldName) {
        if (response == null || response.isBlank()) {
            return "Not provided";
        }
        Pattern pattern = Pattern.compile(
                "(?im)^\\s*(?:\\*\\*)?" + Pattern.quote(fieldName)
                        + "(?:\\*\\*)?\\s*:\\s*(?:\\*\\*)?(.*?)(?:\\*\\*)?\\s*$"
        );
        Matcher matcher = pattern.matcher(response);
        return matcher.find() ? matcher.group(1).trim() : "Not provided";
    }

    private double jaccardSimilarity(Set<String> first, Set<String> second) {
        if (first.isEmpty() || second.isEmpty()) {
            return 0.0;
        }
        long intersection = first.stream().filter(second::contains).count();
        long union = first.size() + second.size() - intersection;
        return union == 0 ? 0.0 : (double) intersection / union;
    }

    private Set<String> tokenize(String text) {
        if (text == null || text.isBlank()) {
            return Collections.emptySet();
        }
        return Arrays.stream(text.toLowerCase().split("[^a-z0-9]+"))
                .filter(word -> word.length() > 2)
                .collect(Collectors.toSet());
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private String truncate(String text, int maxLength) {
        if (text == null) {
            return "AI provider error";
        }
        return text.length() <= maxLength ? text : text.substring(0, maxLength);
    }
}
