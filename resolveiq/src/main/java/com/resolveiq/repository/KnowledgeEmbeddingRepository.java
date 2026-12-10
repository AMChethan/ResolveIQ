package com.resolveiq.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.resolveiq.entity.KnowledgeEmbedding;

public interface KnowledgeEmbeddingRepository
        extends JpaRepository<KnowledgeEmbedding, Long> {

    List<KnowledgeEmbedding> findByKnowledgeDocumentId(Long knowledgeDocumentId);

    boolean existsByKnowledgeDocumentId(Long knowledgeDocumentId);

    void deleteByKnowledgeDocumentId(Long knowledgeDocumentId);
}
