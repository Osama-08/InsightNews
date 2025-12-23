package com.example.insightnews.api;

import android.content.Context;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.Volley;
import com.android.volley.toolbox.StringRequest;
import com.example.insightnews.NewsArticle;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class MediaStackAPI implements NewsAPI {
    private static final String BASE_URL = "http://api.mediastack.com/v1/";
    private final String apiKey;
    private final RequestQueue requestQueue;

    public MediaStackAPI(Context context, String apiKey) {
        this.apiKey = apiKey;
        this.requestQueue = Volley.newRequestQueue(context);
    }

    @Override
    public void fetchNews(String category, NewsCallback callback) {
        String url = BASE_URL + "news?access_key=" + apiKey + 
                    "&keywords=" + category + 
                    "&languages=en" +
                    "&limit=10";
        
        StringRequest request = new StringRequest(Request.Method.GET, url,
            response -> {
                try {
                    List<NewsArticle> articles = parseResponse(response);
                    callback.onSuccess(articles);
                } catch (JSONException e) {
                    callback.onError("Error parsing MediaStack response: " + e.getMessage());
                }
            },
            error -> callback.onError("MediaStack API error: " + error.getMessage())
        );
        
        requestQueue.add(request);
    }

    private List<NewsArticle> parseResponse(String response) throws JSONException {
        List<NewsArticle> articles = new ArrayList<>();
        JSONObject jsonResponse = new JSONObject(response);
        JSONArray articlesArray = jsonResponse.getJSONArray("data");

        for (int i = 0; i < articlesArray.length(); i++) {
            JSONObject article = articlesArray.getJSONObject(i);
            NewsArticle newsArticle = new NewsArticle(
                article.getString("title"),
                article.getString("description"),
                article.getString("url"),
                article.getString("image"),
                article.getString("published_at"),
                article.getString("source")
            );
            articles.add(newsArticle);
        }

        return articles;
    }
} 