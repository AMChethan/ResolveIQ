package com.resolveiq.dto;

import com.resolveiq.enums.TicketPriority;
import com.resolveiq.enums.TicketStatus;

public class SimilarTicketResponse {

    private Long ticketId;
    private String title;
    private TicketStatus status;
    private TicketPriority priority;
    private String category;
    private double similarityScore;
    private boolean potentialDuplicate;
    private String matchReason;

    public SimilarTicketResponse(
            Long ticketId,
            String title,
            TicketStatus status,
            TicketPriority priority,
            String category,
            double similarityScore,
            boolean potentialDuplicate,
            String matchReason) {
        this.ticketId = ticketId;
        this.title = title;
        this.status = status;
        this.priority = priority;
        this.category = category;
        this.similarityScore = similarityScore;
        this.potentialDuplicate = potentialDuplicate;
        this.matchReason = matchReason;
    }

    public Long getTicketId() { return ticketId; }
    public String getTitle() { return title; }
    public TicketStatus getStatus() { return status; }
    public TicketPriority getPriority() { return priority; }
    public String getCategory() { return category; }
    public double getSimilarityScore() { return similarityScore; }
    public boolean isPotentialDuplicate() { return potentialDuplicate; }
    public String getMatchReason() { return matchReason; }
}
