package com.resolveiq.dto;

import java.util.Collections;
import java.util.List;

public class RagAskResponse {

    private String question;
    private String answer;
    private List<RagSourceDto> sources;
    private boolean aiAvailable;
    private String fallbackReason;

    public RagAskResponse(String question, String answer) {
        this(question, answer, Collections.emptyList(), true, null);
    }

    public RagAskResponse(
            String question,
            String answer,
            List<RagSourceDto> sources,
            boolean aiAvailable,
            String fallbackReason) {
        this.question = question;
        this.answer = answer;
        this.sources = sources == null ? Collections.emptyList() : sources;
        this.aiAvailable = aiAvailable;
        this.fallbackReason = fallbackReason;
    }

    public String getQuestion() {
        return question;
    }

    public String getAnswer() {
        return answer;
    }

    public List<RagSourceDto> getSources() {
        return sources;
    }

    public boolean isAiAvailable() {
        return aiAvailable;
    }

    public String getFallbackReason() {
        return fallbackReason;
    }
}
