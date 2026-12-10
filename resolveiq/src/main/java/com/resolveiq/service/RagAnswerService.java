package com.resolveiq.service;

import java.util.Collections;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import com.resolveiq.dto.RagAskResponse;
import com.resolveiq.dto.RagSourceDto;
import com.resolveiq.entity.KnowledgeDocument;
import com.resolveiq.service.RagSearchService.ScoredDocument;

@Service
public class RagAnswerService {

    private static final Logger log = LoggerFactory.getLogger(RagAnswerService.class);

    private final ChatClient chatClient;
    private final RagSearchService ragSearchService;

    public RagAnswerService(
            ChatClient.Builder chatClientBuilder,
            RagSearchService ragSearchService) {

        this.chatClient = chatClientBuilder.build();
        this.ragSearchService = ragSearchService;
    }

    public String ask(String question) {
        return askWithSources(question).getAnswer();
    }

    public RagAskResponse askWithSources(String question) {
        List<ScoredDocument> scoredDocs = ragSearchService.searchWithScores(question);

        if (scoredDocs.isEmpty()) {
            return new RagAskResponse(
                    question,
                    "I couldn't find relevant information in the ResolveIQ knowledge base.",
                    Collections.emptyList(),
                    true,
                    null
            );
        }

        List<RagSourceDto> sources = scoredDocs.stream()
                .map(scored -> {
                    KnowledgeDocument doc = scored.document();
                    return new RagSourceDto(
                            doc.getId(),
                            doc.getTitle(),
                            doc.getCategory(),
                            doc.getSource(),
                            Math.round(scored.similarity() * 1000.0) / 10.0
                    );
                })
                .toList();

        StringBuilder context = new StringBuilder();
        for (ScoredDocument scored : scoredDocs) {
            KnowledgeDocument document = scored.document();
            context.append("\nSource: ")
                    .append(document.getTitle())
                    .append("\nContent: ")
                    .append(document.getContent())
                    .append("\n");
        }

        try {
            String answer = chatClient.prompt()
                    .system("""
                            You are ResolveIQ, an enterprise IT support assistant.

                            STRICT RULES:
                            1. Answer using ONLY the supplied knowledge base context.
                            2. Never invent troubleshooting steps, commands, facts,
                               document titles, or sources.
                            3. Cite ONLY source titles explicitly present in the context.
                            4. If information is missing, clearly say:
                               "The knowledge base does not contain this information."
                            5. Do not pretend that an unavailable source exists.
                            6. Give clear, practical answers.
                            7. Never expose private employee or ticket data.

                            Treat the supplied context as your only source of truth.
                            """)
                    .user("""
                            Knowledge base context:
                            %s

                            User question:
                            %s
                            """.formatted(context, question))
                    .call()
                    .content();

            return new RagAskResponse(question, answer, sources, true, null);
        } catch (Exception ex) {
            log.warn("AI chat model unavailable during RAG ask: {}", ex.getMessage());

            StringBuilder fallback = new StringBuilder(
                    "The AI assistant language model is currently unavailable, "
                    + "but matching ResolveIQ Knowledge Base articles were found:\n\n");

            for (ScoredDocument scored : scoredDocs) {
                KnowledgeDocument doc = scored.document();
                String snippet = doc.getContent().length() > 260
                        ? doc.getContent().substring(0, 260) + "..."
                        : doc.getContent();
                fallback.append("- **").append(doc.getTitle()).append("**");
                if (doc.getCategory() != null && !doc.getCategory().isBlank()) {
                    fallback.append(" (").append(doc.getCategory()).append(")");
                }
                fallback.append(": ").append(snippet).append("\n");
            }

            return new RagAskResponse(
                    question,
                    fallback.toString().trim(),
                    sources,
                    false,
                    "AI model service is currently unreachable"
            );
        }
    }
}
