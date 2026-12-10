package com.resolveiq.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

import com.resolveiq.dto.KnowledgeDocumentResponse;
import com.resolveiq.dto.RagAskRequest;
import com.resolveiq.dto.RagAskResponse;
import com.resolveiq.service.KnowledgeDocumentService;
import com.resolveiq.service.RagAnswerService;
import com.resolveiq.service.RagSearchService;

@RestController
@RequestMapping("/api/rag")
public class RagController {

    private final RagSearchService ragSearchService;
    private final RagAnswerService ragAnswerService;
    private final KnowledgeDocumentService knowledgeDocumentService;

    public RagController(
            RagSearchService ragSearchService,
            RagAnswerService ragAnswerService,
            KnowledgeDocumentService knowledgeDocumentService) {
        this.ragSearchService = ragSearchService;
        this.ragAnswerService = ragAnswerService;
        this.knowledgeDocumentService = knowledgeDocumentService;
    }

    @GetMapping("/search")
    public List<KnowledgeDocumentResponse> search(@RequestParam String query) {
        return ragSearchService.search(query).stream()
                .map(knowledgeDocumentService::convert)
                .toList();
    }

    @PostMapping("/ask")
    public RagAskResponse ask(@Valid @RequestBody RagAskRequest request) {
        return ragAnswerService.askWithSources(request.getQuestion().trim());
    }
}
