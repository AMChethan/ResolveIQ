
package com.resolveiq.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.resolveiq.entity.KnowledgeDocument;

public interface KnowledgeDocumentRepository
        extends JpaRepository<KnowledgeDocument, Long> {

    List<KnowledgeDocument> findByCategoryIgnoreCase(String category);

    List<KnowledgeDocument> findByTitleContainingIgnoreCaseOrContentContainingIgnoreCase(
            String title,
            String content
    );
}
