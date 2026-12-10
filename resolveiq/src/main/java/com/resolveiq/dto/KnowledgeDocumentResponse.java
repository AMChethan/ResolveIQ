
package com.resolveiq.dto;

import java.time.LocalDateTime;

public class KnowledgeDocumentResponse {

    private Long id;
    private String title;
    private String content;
    private String category;
    private String source;
    private LocalDateTime createdAt;

    public KnowledgeDocumentResponse(
            Long id,
            String title,
            String content,
            String category,
            String source,
            LocalDateTime createdAt) {

        this.id = id;
        this.title = title;
        this.content = content;
        this.category = category;
        this.source = source;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public String getCategory() {
        return category;
    }

    public String getSource() {
        return source;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
