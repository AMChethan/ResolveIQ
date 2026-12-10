package com.resolveiq.controller;

import java.util.Arrays;
import java.util.Map;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class EmbeddingTestController {

    private final EmbeddingModel embeddingModel;

    public EmbeddingTestController(EmbeddingModel embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    @GetMapping("/embedding-test")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> testEmbedding(
            @RequestParam(defaultValue = "Spring Boot database connection failure") String text) {

        try {
            float[] vector = embeddingModel.embed(text);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "dimension", vector.length,
                    "sample", Arrays.copyOf(vector, Math.min(5, vector.length))
            ));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                    "success", false,
                    "error", "Embedding service unavailable: " + ex.getMessage()
            ));
        }
    }
}
