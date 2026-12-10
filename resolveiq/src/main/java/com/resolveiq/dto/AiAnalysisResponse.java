package com.resolveiq.dto;

import java.time.LocalDateTime;

import com.resolveiq.enums.AiAnalysisStatus;

public class AiAnalysisResponse {

    private Long id;
    private Long ticketId;
    private AiAnalysisStatus status;
    private String category;
    private String priority;
    private String reason;
    private String recommendedTeam;
    private String suggestedAction;
    private String errorMessage;
    private Integer retryCount;
    private LocalDateTime analyzedAt;
    private LocalDateTime updatedAt;

    public AiAnalysisResponse(Long id, Long ticketId, String category,
            String priority, String reason, String recommendedTeam,
            String suggestedAction, LocalDateTime analyzedAt) {
        this(id, ticketId, AiAnalysisStatus.COMPLETED, category, priority, reason,
                recommendedTeam, suggestedAction, null, 0, analyzedAt, analyzedAt);
    }

    public AiAnalysisResponse(Long id, Long ticketId, AiAnalysisStatus status,
            String category, String priority, String reason, String recommendedTeam,
            String suggestedAction, String errorMessage, Integer retryCount,
            LocalDateTime analyzedAt, LocalDateTime updatedAt) {

        this.id = id;
        this.ticketId = ticketId;
        this.status = status;
        this.category = category;
        this.priority = priority;
        this.reason = reason;
        this.recommendedTeam = recommendedTeam;
        this.suggestedAction = suggestedAction;
        this.errorMessage = errorMessage;
        this.retryCount = retryCount;
        this.analyzedAt = analyzedAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() { return id; }
    public Long getTicketId() { return ticketId; }
    public AiAnalysisStatus getStatus() { return status; }
    public String getCategory() { return category; }
    public String getPriority() { return priority; }
    public String getReason() { return reason; }
    public String getRecommendedTeam() { return recommendedTeam; }
    public String getSuggestedAction() { return suggestedAction; }
    public String getErrorMessage() { return errorMessage; }
    public Integer getRetryCount() { return retryCount; }
    public LocalDateTime getAnalyzedAt() { return analyzedAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
