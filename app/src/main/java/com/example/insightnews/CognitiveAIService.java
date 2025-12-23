package com.example.insightnews;

import android.content.Context;
import android.util.Log;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class CognitiveAIService {
    private static final String TAG = "CognitiveAIService";
    private final Executor executor;

    public interface CognitiveCallback {
        void onSummaryGenerated(CognitiveSummary summary);
        void onError(String error);
    }

    public interface QACallback {
        void onAnswerReceived(String answer);
        void onError(String error);
    }

    public CognitiveAIService(Context context) {
        this.executor = Executors.newSingleThreadExecutor();
    }

    public void generateSummary(String articleText, CognitiveCallback callback) {
        executor.execute(() -> {
            try {
                // Simple text processing to create a basic summary
                String[] sentences = articleText.split("[.!?]+");
                String headline = sentences.length > 0 ? sentences[0].trim() : "";
                
                // Create a short summary from the first 2-3 sentences
                StringBuilder shortSummary = new StringBuilder();
                for (int i = 0; i < Math.min(3, sentences.length); i++) {
                    shortSummary.append(sentences[i].trim()).append(". ");
                }
                
                // Create a detailed summary from the first 4-5 sentences
                StringBuilder detailedSummary = new StringBuilder();
                for (int i = 0; i < Math.min(5, sentences.length); i++) {
                    detailedSummary.append(sentences[i].trim()).append(". ");
                }
                
                // Extract context from the middle section
                StringBuilder context = new StringBuilder();
                int middleStart = sentences.length / 3;
                int middleEnd = (sentences.length * 2) / 3;
                for (int i = middleStart; i < middleEnd; i++) {
                    context.append(sentences[i].trim()).append(". ");
                }
                
                // Extract potential topics from the text
                String[] words = articleText.toLowerCase().split("\\s+");
                List<String> topics = new ArrayList<>();
                for (String word : words) {
                    if (word.length() > 4 && !topics.contains(word)) {
                        topics.add(word);
                        if (topics.size() >= 3) break;
                    }
                }
                
                // Create perspectives based on the text structure
                String[] perspectives = {
                    "Main narrative: " + sentences[0].trim(),
                    "Supporting details: " + (sentences.length > 1 ? sentences[1].trim() : "")
                };

                CognitiveSummary summary = new CognitiveSummary(
                    headline,
                    shortSummary.toString(),
                    detailedSummary.toString(),
                    context.toString(),
                    topics.toArray(new String[0]),
                    perspectives
                );

                callback.onSummaryGenerated(summary);
            } catch (Exception e) {
                Log.e(TAG, "Error in generateSummary", e);
                callback.onError("Error in generateSummary: " + e.getMessage());
            }
        });
    }

    public void askQuestion(String question, String context, QACallback callback) {
        executor.execute(() -> {
            try {
                // Simple text matching for questions
                String answer = "Based on the article, " + context.split("\\.")[0] + ".";
                callback.onAnswerReceived(answer);
            } catch (Exception e) {
                Log.e(TAG, "Error in askQuestion", e);
                callback.onError("Error in askQuestion: " + e.getMessage());
            }
        });
    }
} 