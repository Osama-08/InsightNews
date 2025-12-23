package com.example.insightnews.firebase;

import android.util.Log;
import com.example.insightnews.NewsArticle;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NewsDatabaseHelper {
    private static final String TAG = "NewsDatabaseHelper";
    private static final String NEWS_NODE = "news";
    private static final String LAST_UPDATED_NODE = "lastUpdated";
    private static final String DATABASE_URL = "https://newsapp-fdeb5-default-rtdb.asia-southeast1.firebasedatabase.app";
    
    private final DatabaseReference databaseRef;
    private final Gson gson;
    private final FirebaseAuth auth;

    public NewsDatabaseHelper() {
        databaseRef = FirebaseDatabase.getInstance(DATABASE_URL).getReference();
        gson = new Gson();
        auth = FirebaseAuth.getInstance();
    }

    public interface NewsCallback {
        void onNewsLoaded(Map<String, List<NewsArticle>> categoryNews);
        void onError(String error);
    }

    public void saveNews(String category, List<NewsArticle> articles) {
        if (auth.getCurrentUser() == null) {
            Log.e(TAG, "User not authenticated");
            return;
        }

        try {
            Log.d(TAG, "Starting to save news for category: " + category + " with " + articles.size() + " articles");
            String articlesJson = gson.toJson(articles);
            Log.d(TAG, "Converted articles to JSON, length: " + articlesJson.length());
            
            Map<String, Object> updates = new HashMap<>();
            updates.put(NEWS_NODE + "/" + category, articlesJson);
            updates.put(LAST_UPDATED_NODE + "/" + category, System.currentTimeMillis());
            
            Log.d(TAG, "Attempting to update Firebase with data for category: " + category);
            databaseRef.updateChildren(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Successfully saved news for category: " + category);
                    Log.d(TAG, "Current user ID: " + auth.getCurrentUser().getUid());
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error saving news: " + e.getMessage());
                    Log.e(TAG, "Error details - Category: " + category + ", Articles count: " + articles.size());
                    if (e.getMessage().contains("Permission denied")) {
                        Log.e(TAG, "Database permission denied. Please check Firebase rules and authentication status.");
                        Log.e(TAG, "Current user: " + (auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : "null"));
                    }
                });
        } catch (Exception e) {
            Log.e(TAG, "Exception while saving news: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void getNews(NewsCallback callback) {
        if (auth.getCurrentUser() == null) {
            callback.onError("User not authenticated");
            return;
        }

        databaseRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                try {
                    Map<String, List<NewsArticle>> categoryNews = new HashMap<>();
                    
                    // Get news for each category
                    DataSnapshot newsSnapshot = dataSnapshot.child(NEWS_NODE);
                    for (DataSnapshot categorySnapshot : newsSnapshot.getChildren()) {
                        String category = categorySnapshot.getKey();
                        String articlesJson = categorySnapshot.getValue(String.class);
                        
                        if (articlesJson != null) {
                            Type listType = new TypeToken<List<NewsArticle>>(){}.getType();
                            List<NewsArticle> articles = gson.fromJson(articlesJson, listType);
                            categoryNews.put(category, articles);
                        }
                    }
                    
                    callback.onNewsLoaded(categoryNews);
                } catch (Exception e) {
                    Log.e(TAG, "Error loading news: " + e.getMessage());
                    callback.onError("Error loading news: " + e.getMessage());
                }
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                Log.e(TAG, "Database error: " + databaseError.getMessage());
                callback.onError("Database error: " + databaseError.getMessage());
            }
        });
    }

    public void getLastUpdatedTime(String category, LastUpdatedCallback callback) {
        if (auth.getCurrentUser() == null) {
            callback.onError("User not authenticated");
            return;
        }

        databaseRef.child(LAST_UPDATED_NODE)
            .child(category)
            .addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot dataSnapshot) {
                    Long lastUpdated = dataSnapshot.getValue(Long.class);
                    callback.onLastUpdatedTimeReceived(lastUpdated != null ? lastUpdated : 0L);
                }

                @Override
                public void onCancelled(DatabaseError databaseError) {
                    Log.e(TAG, "Error getting last updated time: " + databaseError.getMessage());
                    callback.onError("Error getting last updated time: " + databaseError.getMessage());
                }
            });
    }

    public interface LastUpdatedCallback {
        void onLastUpdatedTimeReceived(long timestamp);
        void onError(String error);
    }
} 