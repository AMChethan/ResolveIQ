
package com.resolveiq.dto;

import java.time.LocalDateTime;

public class TicketHistoryResponse {

    private Long id;
    private Long ticketId;
    private Long performedById;
    private String performedByName;
    private String action;
    private String oldValue;
    private String newValue;
    private String details;
    private LocalDateTime createdAt;

    public TicketHistoryResponse(
            Long id,
            Long ticketId,
            Long performedById,
            String performedByName,
            String action,
            String oldValue,
            String newValue,
            String details,
            LocalDateTime createdAt) {

        this.id = id;
        this.ticketId = ticketId;
        this.performedById = performedById;
        this.performedByName = performedByName;
        this.action = action;
        this.oldValue = oldValue;
        this.newValue = newValue;
        this.details = details;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Long getTicketId() { return ticketId; }
    public Long getPerformedById() { return performedById; }
    public String getPerformedByName() { return performedByName; }
    public String getAction() { return action; }
    public String getOldValue() { return oldValue; }
    public String getNewValue() { return newValue; }
    public String getDetails() { return details; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}

