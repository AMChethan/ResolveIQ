package com.resolveiq.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class AiTicketAnalysisAsyncService {

    private static final Logger log = LoggerFactory.getLogger(AiTicketAnalysisAsyncService.class);

    private final AiTicketAnalysisService aiTicketAnalysisService;

    public AiTicketAnalysisAsyncService(AiTicketAnalysisService aiTicketAnalysisService) {
        this.aiTicketAnalysisService = aiTicketAnalysisService;
    }

    @Async("aiTaskExecutor")
    public void analyzeTicketAsync(Long ticketId) {
        try {
            aiTicketAnalysisService.analyzeAndSave(ticketId);
        } catch (Exception ex) {
            log.warn("Async AI analysis failed for ticket {}: {}", ticketId, ex.getMessage());
        }
    }
}
