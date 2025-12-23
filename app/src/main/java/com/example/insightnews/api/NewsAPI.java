package com.example.insightnews.api;

import com.example.insightnews.NewsArticle;
import java.util.List;

public interface NewsAPI {
    void fetchNews(String category, NewsCallback callback);
    
    interface NewsCallback {
        void onSuccess(List<NewsArticle> articles);
        void onError(String error);
    }
} 