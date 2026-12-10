package com.resolveiq.service;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.resolveiq.entity.KnowledgeDocument;
import com.resolveiq.entity.KnowledgeEmbedding;
import com.resolveiq.repository.KnowledgeDocumentRepository;

@Service
public class RagSearchService {

    private static final Logger log = LoggerFactory.getLogger(RagSearchService.class);

    private final KnowledgeEmbeddingService embeddingService;
    private final KnowledgeDocumentRepository documentRepository;
    private final double similarityThreshold;

    public RagSearchService(
            KnowledgeEmbeddingService embeddingService,
            KnowledgeDocumentRepository documentRepository,
            @Value("${resolveiq.rag.similarity-threshold:0.25}") double similarityThreshold) {
        this.embeddingService = embeddingService;
        this.documentRepository = documentRepository;
        this.similarityThreshold = similarityThreshold;
    }

    public List<KnowledgeDocument> search(String query) {
        return searchWithScores(query).stream()
                .map(ScoredDocument::document)
                .toList();
    }

    public List<ScoredDocument> searchWithScores(String query) {
        if (query == null || query.isBlank()) {
            return Collections.emptyList();
        }

        List<KnowledgeEmbedding> embeddings = embeddingService.getAllEmbeddings();

        if (!embeddings.isEmpty()) {
            try {
                float[] queryVector = embeddingService.generateQueryEmbedding(query);

                Set<Long> docIds = embeddings.stream()
                        .map(KnowledgeEmbedding::getKnowledgeDocumentId)
                        .collect(Collectors.toSet());

                Map<Long, KnowledgeDocument> docsById = documentRepository.findAllById(docIds)
                        .stream()
                        .collect(Collectors.toMap(KnowledgeDocument::getId, Function.identity()));

                List<ScoredDocument> vectorResults = new ArrayList<>();
                for (KnowledgeEmbedding stored : embeddings) {
                    KnowledgeDocument doc = docsById.get(stored.getKnowledgeDocumentId());
                    if (doc == null) {
                        continue;
                    }
                    float[] storedVector = parseEmbedding(stored.getEmbedding());
                    double similarity = cosineSimilarity(queryVector, storedVector);
                    if (similarity >= similarityThreshold) {
                        vectorResults.add(new ScoredDocument(doc, similarity));
                    }
                }

                if (!vectorResults.isEmpty()) {
                    return vectorResults.stream()
                            .sorted(Comparator.comparingDouble(ScoredDocument::similarity).reversed())
                            .limit(5)
                            .toList();
                }
            } catch (Exception ex) {
                log.warn("Vector search unavailable, falling back to keyword retrieval: {}", ex.getMessage());
            }
        }

        return keywordFallbackSearch(query);
    }

    private List<ScoredDocument> keywordFallbackSearch(String query) {
        Set<String> queryTokens = Arrays.stream(query.toLowerCase().split("[^a-z0-9]+"))
                .filter(token -> token.length() > 2)
                .collect(Collectors.toSet());

        List<KnowledgeDocument> allDocs = documentRepository.findAll();
        List<ScoredDocument> scored = new ArrayList<>();

        for (KnowledgeDocument doc : allDocs) {
            String fullText = ((doc.getTitle() == null ? "" : doc.getTitle()) + " "
                    + (doc.getCategory() == null ? "" : doc.getCategory()) + " "
                    + (doc.getContent() == null ? "" : doc.getContent())).toLowerCase();

            if (queryTokens.isEmpty()) {
                if (fullText.contains(query.trim().toLowerCase())) {
                    scored.add(new ScoredDocument(doc, 0.5));
                }
                continue;
            }

            long matched = queryTokens.stream().filter(fullText::contains).count();
            if (matched > 0) {
                double score = (double) matched / queryTokens.size();
                scored.add(new ScoredDocument(doc, score));
            }
        }

        return scored.stream()
                .sorted(Comparator.comparingDouble(ScoredDocument::similarity).reversed())
                .limit(5)
                .toList();
    }

    private float[] parseEmbedding(String stored) {
        String[] values = stored.split(",");
        float[] vector = new float[values.length];
        for (int i = 0; i < values.length; i++) {
            vector[i] = Float.parseFloat(values[i]);
        }
        return vector;
    }

    private double cosineSimilarity(float[] a, float[] b) {
        if (a.length != b.length) {
            return 0;
        }
        double dotProduct = 0;
        double normA = 0;
        double normB = 0;
        for (int i = 0; i < a.length; i++) {
            dotProduct += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        if (normA == 0 || normB == 0) {
            return 0;
        }
        return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    public record ScoredDocument(KnowledgeDocument document, double similarity) {}
}
