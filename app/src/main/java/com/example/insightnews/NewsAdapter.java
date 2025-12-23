package com.example.insightnews;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class NewsAdapter extends RecyclerView.Adapter<NewsAdapter.NewsViewHolder> {
    private Context context;
    private List<NewsArticle> articles;
    private List<NewsArticle> bookmarkedArticles;

    public NewsAdapter(Context context, List<NewsArticle> articles) {
        this.context = context;
        this.articles = articles;
        this.bookmarkedArticles = loadBookmarkedArticles();
    }

    @NonNull
    @Override
    public NewsViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_news, parent, false);
        return new NewsViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NewsViewHolder holder, int position) {
        NewsArticle article = articles.get(position);
        
        holder.titleTextView.setText(article.getTitle());
        holder.descriptionTextView.setText(article.getDescription());
        holder.sourceTextView.setText(article.getSource());
        
        // Load image using Glide
        if (article.getUrlToImage() != null && !article.getUrlToImage().isEmpty()) {
            Glide.with(context)
                .load(article.getUrlToImage())
                .centerCrop()
                .into(holder.newsImageView);
        }

        // Set bookmark state
        updateBookmarkButton(holder.bookmarkButton, article);

        // Set click listeners
        holder.cardView.setOnClickListener(v -> {
            ArticleDetailActivity.start(context, article);
        });

        holder.bookmarkButton.setOnClickListener(v -> {
            toggleBookmark(article);
            updateBookmarkButton(holder.bookmarkButton, article);
        });
    }

    @Override
    public int getItemCount() {
        return articles.size();
    }

    public void updateNews(List<NewsArticle> newArticles) {
        this.articles = newArticles;
        notifyDataSetChanged();
    }

    private void toggleBookmark(NewsArticle article) {
        if (isBookmarked(article)) {
            bookmarkedArticles.remove(article);
            Toast.makeText(context, "Article removed from bookmarks", Toast.LENGTH_SHORT).show();
        } else {
            bookmarkedArticles.add(article);
            Toast.makeText(context, "Article added to bookmarks", Toast.LENGTH_SHORT).show();
        }
        saveBookmarkedArticles();
    }

    private boolean isBookmarked(NewsArticle article) {
        for (NewsArticle bookmarked : bookmarkedArticles) {
            if (bookmarked.getUrl().equals(article.getUrl())) {
                return true;
            }
        }
        return false;
    }

    private void updateBookmarkButton(ImageButton button, NewsArticle article) {
        button.setImageResource(isBookmarked(article) ? 
            R.drawable.ic_bookmark : R.drawable.ic_bookmark_border);
    }

    private List<NewsArticle> loadBookmarkedArticles() {
        SharedPreferences prefs = context.getSharedPreferences("bookmarks", Context.MODE_PRIVATE);
        String bookmarksJson = prefs.getString("articles", null);
        
        if (bookmarksJson != null) {
            Gson gson = new Gson();
            Type type = new TypeToken<List<NewsArticle>>(){}.getType();
            return gson.fromJson(bookmarksJson, type);
        }
        return new ArrayList<>();
    }

    private void saveBookmarkedArticles() {
        SharedPreferences prefs = context.getSharedPreferences("bookmarks", Context.MODE_PRIVATE);
        Gson gson = new Gson();
        String bookmarksJson = gson.toJson(bookmarkedArticles);
        prefs.edit().putString("articles", bookmarksJson).apply();
    }

    static class NewsViewHolder extends RecyclerView.ViewHolder {
        CardView cardView;
        ImageView newsImageView;
        TextView titleTextView;
        TextView descriptionTextView;
        TextView sourceTextView;
        ImageButton bookmarkButton;

        NewsViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.cardView);
            newsImageView = itemView.findViewById(R.id.newsImageView);
            titleTextView = itemView.findViewById(R.id.titleTextView);
            descriptionTextView = itemView.findViewById(R.id.descriptionTextView);
            sourceTextView = itemView.findViewById(R.id.sourceTextView);
            bookmarkButton = itemView.findViewById(R.id.bookmarkButton);
        }
    }
} 