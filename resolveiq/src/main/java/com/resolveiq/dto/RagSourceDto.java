package com.resolveiq.dto;

public class RagSourceDto {

    private Long id;
    private String title;
    private String category;
    private String source;
    private double similarity;

    public RagSourceDto(Long id, String title, String category, String source, double similarity) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.source = source;
        this.similarity = similarity;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getCategory() { return category; }
    public String getSource() { return source; }
    public double getSimilarity() { return similarity; }
}
