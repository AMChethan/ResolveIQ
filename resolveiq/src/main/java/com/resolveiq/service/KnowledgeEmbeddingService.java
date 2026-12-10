package com.resolveiq.service;

import java.util.List;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.resolveiq.entity.KnowledgeEmbedding;
import com.resolveiq.repository.KnowledgeEmbeddingRepository;

@Service
public class KnowledgeEmbeddingService {

    private final EmbeddingModel embeddingModel;
    private final KnowledgeEmbeddingRepository repository;

    public KnowledgeEmbeddingService(
            EmbeddingModel embeddingModel,
            KnowledgeEmbeddingRepository repository) {
        this.embeddingModel = embeddingModel;
        this.repository = repository;
    }

    @Transactional
    public void generateAndSave(Long documentId, String content) {

        float[] vector = embeddingModel.embed(content);

        StringBuilder storedVector = new StringBuilder();

        for (int i = 0; i < vector.length; i++) {
            if (i > 0) {
                storedVector.append(",");
            }
            storedVector.append(vector[i]);
        }

        repository.deleteByKnowledgeDocumentId(documentId);

        KnowledgeEmbedding embedding = new KnowledgeEmbedding();
        embedding.setKnowledgeDocumentId(documentId);
        embedding.setEmbedding(storedVector.toString());

        repository.save(embedding);
    }

    @Transactional
    public void deleteByDocumentId(Long documentId) {
        repository.deleteByKnowledgeDocumentId(documentId);
    }

    public float[] generateQueryEmbedding(String query) {
        return embeddingModel.embed(query);
    }

    public List<KnowledgeEmbedding> getAllEmbeddings() {
        return repository.findAll();
    }
}
