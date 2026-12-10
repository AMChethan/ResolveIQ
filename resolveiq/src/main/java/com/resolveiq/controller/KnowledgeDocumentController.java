package com.resolveiq.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import com.resolveiq.dto.CreateKnowledgeDocumentRequest;
import com.resolveiq.dto.KnowledgeDocumentResponse;
import com.resolveiq.service.KnowledgeDocumentService;

@RestController
@RequestMapping("/api/knowledge")
public class KnowledgeDocumentController {

    private final KnowledgeDocumentService service;

    public KnowledgeDocumentController(KnowledgeDocumentService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public KnowledgeDocumentResponse create(
            @Valid @RequestBody CreateKnowledgeDocumentRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public KnowledgeDocumentResponse update(
            @PathVariable Long id,
            @Valid @RequestBody CreateKnowledgeDocumentRequest request) {
        return service.update(id, request);
    }

    @GetMapping
    public List<KnowledgeDocumentResponse> getAll() {
        return service.getAll();
    }

    @GetMapping("/{id}")
    public KnowledgeDocumentResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @GetMapping("/search")
    public List<KnowledgeDocumentResponse> search(@RequestParam String keyword) {
        return service.search(keyword);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PostMapping("/reindex")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> reindex() {
        int indexed = service.reindexAllEmbeddings();
        return Map.of("indexedDocuments", indexed);
    }
}
