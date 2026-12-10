
package com.resolveiq.dto;

import java.time.LocalDateTime;

public class TicketCommentResponse {

    private Long id;
    private Long ticketId;
    private Long userId;
    private String userName;
    private String comment;
    private LocalDateTime createdAt;

    public TicketCommentResponse(
            Long id,
            Long ticketId,
            Long userId,
            String userName,
            String comment,
            LocalDateTime createdAt) {

        this.id = id;
        this.ticketId = ticketId;
        this.userId = userId;
        this.userName = userName;
        this.comment = comment;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getTicketId() {
        return ticketId;
    }

    public Long getUserId() {
        return userId;
    }

    public String getUserName() {
        return userName;
    }

    public String getComment() {
        return comment;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
