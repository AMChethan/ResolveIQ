package com.resolveiq.dto;

import java.time.LocalDateTime;

public class TicketAssignmentResponse {

    private Long id;
    private Long ticketId;
    private String ticketTitle;
    private Long teamId;
    private String teamName;
    private Long assignedToId;
    private String assignedToName;
    private Long assignedById;
    private String assignedByName;
    private LocalDateTime assignedAt;
    private String assignmentNote;

    public TicketAssignmentResponse(
            Long id,
            Long ticketId,
            String ticketTitle,
            Long teamId,
            String teamName,
            Long assignedToId,
            String assignedToName,
            Long assignedById,
            String assignedByName,
            LocalDateTime assignedAt,
            String assignmentNote) {

        this.id = id;
        this.ticketId = ticketId;
        this.ticketTitle = ticketTitle;
        this.teamId = teamId;
        this.teamName = teamName;
        this.assignedToId = assignedToId;
        this.assignedToName = assignedToName;
        this.assignedById = assignedById;
        this.assignedByName = assignedByName;
        this.assignedAt = assignedAt;
        this.assignmentNote = assignmentNote;
    }

    public Long getId() { return id; }
    public Long getTicketId() { return ticketId; }
    public String getTicketTitle() { return ticketTitle; }
    public Long getTeamId() { return teamId; }
    public String getTeamName() { return teamName; }
    public Long getAssignedToId() { return assignedToId; }
    public String getAssignedToName() { return assignedToName; }
    public Long getAssignedById() { return assignedById; }
    public String getAssignedByName() { return assignedByName; }
    public LocalDateTime getAssignedAt() { return assignedAt; }
    public String getAssignmentNote() { return assignmentNote; }
}