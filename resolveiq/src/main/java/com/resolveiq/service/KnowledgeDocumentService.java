package com.resolveiq.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.resolveiq.dto.CreateKnowledgeDocumentRequest;
import com.resolveiq.dto.KnowledgeDocumentResponse;
import com.resolveiq.entity.KnowledgeDocument;
import com.resolveiq.exception.ResourceNotFoundException;
import com.resolveiq.repository.KnowledgeDocumentRepository;

@Service
public class KnowledgeDocumentService {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeDocumentService.class);

    private final KnowledgeDocumentRepository repository;
    private final KnowledgeEmbeddingService embeddingService;

    public KnowledgeDocumentService(
            KnowledgeDocumentRepository repository,
            KnowledgeEmbeddingService embeddingService) {
        this.repository = repository;
        this.embeddingService = embeddingService;
    }

    @Transactional
    public KnowledgeDocumentResponse create(CreateKnowledgeDocumentRequest request) {
        KnowledgeDocument document = new KnowledgeDocument();
        document.setTitle(request.getTitle().trim());
        document.setContent(request.getContent().trim());
        document.setCategory(request.getCategory() != null ? request.getCategory().trim() : null);
        document.setSource(request.getSource() != null ? request.getSource().trim() : null);

        KnowledgeDocument saved = repository.save(document);
        tryGenerateEmbedding(saved);
        return convert(saved);
    }

    @Transactional
    public KnowledgeDocumentResponse update(Long id, CreateKnowledgeDocumentRequest request) {
        KnowledgeDocument document = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Knowledge document not found with ID: " + id));

        document.setTitle(request.getTitle().trim());
        document.setContent(request.getContent().trim());
        document.setCategory(request.getCategory() != null ? request.getCategory().trim() : null);
        document.setSource(request.getSource() != null ? request.getSource().trim() : null);

        KnowledgeDocument saved = repository.save(document);
        tryGenerateEmbedding(saved);
        return convert(saved);
    }

    @Transactional(readOnly = true)
    public List<KnowledgeDocumentResponse> getAll() {
        return repository.findAll()
                .stream()
                .map(this::convert)
                .toList();
    }

    @Transactional(readOnly = true)
    public KnowledgeDocumentResponse getById(Long id) {
        KnowledgeDocument document = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Knowledge document not found with ID: " + id));
        return convert(document);
    }

    @Transactional(readOnly = true)
    public List<KnowledgeDocumentResponse> search(String keyword) {
        return repository
                .findByTitleContainingIgnoreCaseOrContentContainingIgnoreCase(keyword, keyword)
                .stream()
                .map(this::convert)
                .toList();
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Knowledge document not found with ID: " + id);
        }
        embeddingService.deleteByDocumentId(id);
        repository.deleteById(id);
    }

    @Transactional
    public int reindexAllEmbeddings() {
        List<KnowledgeDocument> docs = repository.findAll();
        int indexed = 0;
        for (KnowledgeDocument doc : docs) {
            try {
                embeddingService.generateAndSave(doc.getId(), doc.getTitle() + "\n" + doc.getContent());
                indexed++;
            } catch (Exception ex) {
                log.warn("Failed to reindex embedding for knowledge document {}: {}", doc.getId(), ex.getMessage());
            }
        }
        return indexed;
    }

    private void tryGenerateEmbedding(KnowledgeDocument document) {
        try {
            embeddingService.generateAndSave(
                    document.getId(),
                    document.getTitle() + "\n" + document.getContent()
            );
        } catch (Exception ex) {
            log.warn("Embedding generation skipped for knowledge document {} (AI service unavailable): {}",
                    document.getId(), ex.getMessage());
        }
    }

    public KnowledgeDocumentResponse convert(KnowledgeDocument document) {
        return new KnowledgeDocumentResponse(
                document.getId(),
                document.getTitle(),
                document.getContent(),
                document.getCategory(),
                document.getSource(),
                document.getCreatedAt()
        );
    }
}
