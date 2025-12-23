package com.example.insightnews;

public class CognitiveSummary {
    private String headline;
    private String shortSummary;
    private String detailedSummary;
    private String context;
    private String[] relatedTopics;
    private String[] sourcePerspectives;

    public CognitiveSummary(String headline, String shortSummary, String detailedSummary,
                          String context, String[] relatedTopics, String[] sourcePerspectives) {
        this.headline = headline;
        this.shortSummary = shortSummary;
        this.detailedSummary = detailedSummary;
        this.context = context;
        this.relatedTopics = relatedTopics;
        this.sourcePerspectives = sourcePerspectives;
    }

    // Getters
    public String getHeadline() { return headline; }
    public String getShortSummary() { return shortSummary; }
    public String getDetailedSummary() { return detailedSummary; }
    public String getContext() { return context; }
    public String[] getRelatedTopics() { return relatedTopics; }
    public String[] getSourcePerspectives() { return sourcePerspectives; }
} 