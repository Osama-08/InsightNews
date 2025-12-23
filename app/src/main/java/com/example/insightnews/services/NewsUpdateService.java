package com.example.insightnews.services;

import android.app.Service;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.Nullable;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.example.insightnews.utils.NotificationHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class NewsUpdateService extends Service {
    private static final String TAG = "NewsUpdateService";
    private static final long CHECK_INTERVAL = 15 * 60 * 1000; // 15 minutes
    private static final String PREF_NAME = "NewsUpdatePrefs";
    private static final String KEY_LAST_ARTICLE_IDS = "last_article_ids";

    private Handler handler;
    private RequestQueue requestQueue;
    private NotificationHelper notificationHelper;
    private Set<String> lastArticleIds;
    private Gson gson;

    private final Runnable checkNewsRunnable = new Runnable() {
        @Override
        public void run() {
            checkForNewNews();
            handler.postDelayed(this, CHECK_INTERVAL);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        handler = new Handler(Looper.getMainLooper());
        requestQueue = Volley.newRequestQueue(this);
        notificationHelper = new NotificationHelper(this);
        gson = new Gson();
        loadLastArticleIds();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        handler.post(checkNewsRunnable);
        return START_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(checkNewsRunnable);
    }

    private void loadLastArticleIds() {
        lastArticleIds = getSharedPreferences(PREF_NAME, MODE_PRIVATE)
            .getStringSet(KEY_LAST_ARTICLE_IDS, new HashSet<>());
    }

    private void saveLastArticleIds() {
        getSharedPreferences(PREF_NAME, MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_LAST_ARTICLE_IDS, lastArticleIds)
            .apply();
    }

    private void checkForNewNews() {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            return;
        }

        // Check GNews API
        String gnewsUrl = "https://gnews.io/api/v4/top-headlines?token=004922d31d1375dfb40cf5ed8aebd1e5&lang=en";
        JsonObjectRequest gnewsRequest = new JsonObjectRequest(
            Request.Method.GET,
            gnewsUrl,
            null,
            response -> processGNewsResponse(response),
            error -> Log.e(TAG, "GNews API error: " + error.getMessage())
        );
        requestQueue.add(gnewsRequest);

        // Check Mediastack API
        String mediastackUrl = "http://api.mediastack.com/v1/news?access_key=3607be82d09c164f8577b726d0d6ef50&languages=en";
        JsonObjectRequest mediastackRequest = new JsonObjectRequest(
            Request.Method.GET,
            mediastackUrl,
            null,
            response -> processMediastackResponse(response),
            error -> Log.e(TAG, "Mediastack API error: " + error.getMessage())
        );
        requestQueue.add(mediastackRequest);

        // Check Current News API
        String currentNewsUrl = "https://api.currentsapi.services/v1/latest-news?apiKey=FbwpN1ezxgTvNmzQClmFeyvJ9dyED53mIEUo09i7vHHvGUCc&language=en";
        JsonObjectRequest currentNewsRequest = new JsonObjectRequest(
            Request.Method.GET,
            currentNewsUrl,
            null,
            response -> processCurrentNewsResponse(response),
            error -> Log.e(TAG, "Current News API error: " + error.getMessage())
        );
        requestQueue.add(currentNewsRequest);
    }

    private void processGNewsResponse(JSONObject response) {
        try {
            JsonObject jsonResponse = gson.fromJson(response.toString(), JsonObject.class);
            JsonArray articles = jsonResponse.getAsJsonArray("articles");
            
            for (int i = 0; i < articles.size(); i++) {
                JsonObject article = articles.get(i).getAsJsonObject();
                String articleId = article.get("url").getAsString();
                
                if (!lastArticleIds.contains(articleId)) {
                    String title = article.get("title").getAsString();
                    String description = article.get("description").getAsString();
                    
                    notificationHelper.showNewsNotification(
                        "New News Alert",
                        title + "\n" + description
                    );
                    
                    lastArticleIds.add(articleId);
                }
            }
            
            saveLastArticleIds();
        } catch (Exception e) {
            Log.e(TAG, "Error processing GNews response: " + e.getMessage());
        }
    }

    private void processMediastackResponse(JSONObject response) {
        try {
            JsonObject jsonResponse = gson.fromJson(response.toString(), JsonObject.class);
            JsonArray articles = jsonResponse.getAsJsonArray("data");
            
            for (int i = 0; i < articles.size(); i++) {
                JsonObject article = articles.get(i).getAsJsonObject();
                String articleId = article.get("url").getAsString();
                
                if (!lastArticleIds.contains(articleId)) {
                    String title = article.get("title").getAsString();
                    String description = article.get("description").getAsString();
                    
                    notificationHelper.showNewsNotification(
                        "New News Alert",
                        title + "\n" + description
                    );
                    
                    lastArticleIds.add(articleId);
                }
            }
            
            saveLastArticleIds();
        } catch (Exception e) {
            Log.e(TAG, "Error processing Mediastack response: " + e.getMessage());
        }
    }

    private void processCurrentNewsResponse(JSONObject response) {
        try {
            JsonObject jsonResponse = gson.fromJson(response.toString(), JsonObject.class);
            JsonArray articles = jsonResponse.getAsJsonArray("news");
            
            for (int i = 0; i < articles.size(); i++) {
                JsonObject article = articles.get(i).getAsJsonObject();
                String articleId = article.get("url").getAsString();
                
                if (!lastArticleIds.contains(articleId)) {
                    String title = article.get("title").getAsString();
                    String description = article.get("description").getAsString();
                    
                    notificationHelper.showNewsNotification(
                        "New News Alert",
                        title + "\n" + description
                    );
                    
                    lastArticleIds.add(articleId);
                }
            }
            
            saveLastArticleIds();
        } catch (Exception e) {
            Log.e(TAG, "Error processing Current News response: " + e.getMessage());
        }
    }
} 