package com.example.insightnews;

import android.content.Context;
import android.util.Log;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class SentimentAnalysisService {
    private static final String TAG = "SentimentAnalysisService";
    private static final String GOOGLE_CLOUD_API_URL = "https://language.googleapis.com/v1/documents:analyzeSentiment?key=";

    private final RequestQueue requestQueue;
    private final String apiKey;

    public interface SentimentCallback {
        void onAnalysisComplete(SentimentAnalysisResult result);
        void onError(String error);
    }

    public static class SentimentAnalysisResult {
        private final String sentiment;
        private final double confidence;
        private final String credibility;
        private final String[] opposingViews;
        private final String[] flags;

        public SentimentAnalysisResult(String sentiment, double confidence, String credibility, 
                                     String[] opposingViews, String[] flags) {
            this.sentiment = sentiment;
            this.confidence = confidence;
            this.credibility = credibility;
            this.opposingViews = opposingViews;
            this.flags = flags;
        }

        public String getSentiment() { return sentiment; }
        public double getConfidence() { return confidence; }
        public String getCredibility() { return credibility; }
        public String[] getOpposingViews() { return opposingViews; }
        public String[] getFlags() { return flags; }
    }

    public SentimentAnalysisService(Context context, String apiKey) {
        this.requestQueue = Volley.newRequestQueue(context);
        this.apiKey = apiKey;
    }

    public void analyzeSentiment(String text, SentimentCallback callback) {
        try {
            // Prepare the request body for Google Cloud Natural Language API
            JSONObject document = new JSONObject();
            document.put("type", "PLAIN_TEXT");
            document.put("content", text);

            JSONObject requestBody = new JSONObject();
            requestBody.put("document", document);
            requestBody.put("encodingType", "UTF8");

            // Create the API request
            JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.POST,
                GOOGLE_CLOUD_API_URL + apiKey,
                requestBody,
                response -> {
                    try {
                        // Parse the sentiment analysis response
                        JSONObject documentSentiment = response.getJSONObject("documentSentiment");
                        double score = documentSentiment.getDouble("score");
                        double magnitude = documentSentiment.getDouble("magnitude");

                        // Convert score to sentiment label
                        String sentiment;
                        if (score > 0.25) {
                            sentiment = "POSITIVE";
                        } else if (score < -0.25) {
                            sentiment = "NEGATIVE";
                        } else {
                            sentiment = "NEUTRAL";
                        }

                        // Calculate confidence based on magnitude
                        double confidence = Math.min(Math.abs(score) + (magnitude * 0.2), 1.0);

                        // Generate flags based on sentiment and magnitude
                        List<String> flags = new ArrayList<>();
                        if (magnitude > 2.0) {
                            flags.add("Article uses emotionally charged language");
                        }
                        if (Math.abs(score) > 0.7) {
                            flags.add("Article shows strong " + sentiment.toLowerCase() + " bias");
                        }

                        // Determine credibility
                        String credibility = determineCredibility(score, magnitude);

                        // Generate opposing views
                        List<String> opposingViews = new ArrayList<>();
                        generateOpposingViews(sentiment, opposingViews);

                        // Create the result object
                        SentimentAnalysisResult result = new SentimentAnalysisResult(
                            sentiment,
                            confidence,
                            credibility,
                            opposingViews.toArray(new String[0]),
                            flags.toArray(new String[0])
                        );

                        callback.onAnalysisComplete(result);
                    } catch (JSONException e) {
                        Log.e(TAG, "Error parsing sentiment response: " + e.getMessage());
                        callback.onError("Error parsing sentiment analysis: " + e.getMessage());
                    }
                },
                error -> {
                    Log.e(TAG, "Error in sentiment analysis: " + error.getMessage());
                    callback.onError("Error analyzing sentiment: " + error.getMessage());
                }
            );

            // Add the request to the queue
            requestQueue.add(request);
        } catch (JSONException e) {
            Log.e(TAG, "Error creating request: " + e.getMessage());
            callback.onError("Error creating request: " + e.getMessage());
        }
    }

    private String determineCredibility(double score, double magnitude) {
        // Higher credibility for moderate sentiment and lower emotional intensity
        if (Math.abs(score) < 0.3 && magnitude < 1.5) {
            return "High";
        } else if (Math.abs(score) < 0.5 && magnitude < 2.5) {
            return "Medium";
        } else {
            return "Low";
        }
    }

    private void generateOpposingViews(String sentiment, List<String> opposingViews) {
        if (sentiment.equals("POSITIVE")) {
            opposingViews.add("Alternative perspective: Consider potential negative impacts or challenges.");
            opposingViews.add("Counterpoint: Some experts may have concerns about implementation or scalability.");
        } else if (sentiment.equals("NEGATIVE")) {
            opposingViews.add("Alternative perspective: There may be positive aspects or benefits not fully covered.");
            opposingViews.add("Counterpoint: Consider potential solutions or mitigating factors.");
        } else {
            opposingViews.add("Consider both positive and negative aspects of the topic.");
            opposingViews.add("Look for additional sources to get a balanced view.");
        }
    }
} 