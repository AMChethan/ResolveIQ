package com.resolveiq.dto;

import java.time.LocalDateTime;

import com.resolveiq.enums.TicketPriority;
import com.resolveiq.enums.TicketStatus;

public class TicketResponse {

    private Long id;
    private String title;
    private String description;
    private TicketStatus status;
    private TicketPriority priority;
    private String category;
    private String resolutionNotes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime resolvedAt;
    private Long createdById;
    private String createdByName;
    private String createdByEmail;
    private Long assignedToId;
    private String assignedToName;
    private Long assignedTeamId;
    private String assignedTeamName;

    public TicketResponse(Long id, String title,
            String description, TicketStatus status,
            LocalDateTime createdAt) {
        this(id, title, description, status, TicketPriority.MEDIUM, null, null,
                createdAt, null, null, null, null, null, null, null, null, null);
    }

    public TicketResponse(
            Long id,
            String title,
            String description,
            TicketStatus status,
            TicketPriority priority,
            String category,
            String resolutionNotes,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            LocalDateTime resolvedAt,
            Long createdById,
            String createdByName,
            String createdByEmail,
            Long assignedToId,
            String assignedToName,
            Long assignedTeamId,
            String assignedTeamName) {

        this.id = id;
        this.title = title;
        this.description = description;
        this.status = status;
        this.priority = priority;
        this.category = category;
        this.resolutionNotes = resolutionNotes;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.resolvedAt = resolvedAt;
        this.createdById = createdById;
        this.createdByName = createdByName;
        this.createdByEmail = createdByEmail;
        this.assignedToId = assignedToId;
        this.assignedToName = assignedToName;
        this.assignedTeamId = assignedTeamId;
        this.assignedTeamName = assignedTeamName;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public TicketPriority getPriority() {
        return priority;
    }

    public String getCategory() {
        return category;
    }

    public String getResolutionNotes() {
        return resolutionNotes;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public Long getCreatedById() {
        return createdById;
    }

    public String getCreatedByName() {
        return createdByName;
    }

    public String getCreatedByEmail() {
        return createdByEmail;
    }

    public Long getAssignedToId() {
        return assignedToId;
    }

    public String getAssignedToName() {
        return assignedToName;
    }

    public Long getAssignedTeamId() {
        return assignedTeamId;
    }

    public String getAssignedTeamName() {
        return assignedTeamName;
    }
}
