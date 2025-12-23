package com.example.insightnews;

import java.util.List;

public class CategoryNews {
    private String categoryName;
    private List<NewsArticle> articles;

    public CategoryNews(String categoryName, List<NewsArticle> articles) {
        this.categoryName = categoryName;
        this.articles = articles;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public List<NewsArticle> getArticles() {
        return articles;
    }

    public void setArticles(List<NewsArticle> articles) {
        this.articles = articles;
    }
} 