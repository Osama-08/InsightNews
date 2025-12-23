package com.example.insightnews;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class BookmarksActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private NewsAdapter adapter;
    private TextView emptyView;
    private List<NewsArticle> bookmarkedArticles;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bookmarks);

        // Setup toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle("Bookmarks");

        // Initialize views
        recyclerView = findViewById(R.id.recyclerView);
        emptyView = findViewById(R.id.emptyView);
        bookmarkedArticles = new ArrayList<>();

        // Setup RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NewsAdapter(this, bookmarkedArticles);
        recyclerView.setAdapter(adapter);

        // Load bookmarked articles
        loadBookmarkedArticles();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadBookmarkedArticles();
    }

    private void loadBookmarkedArticles() {
        SharedPreferences prefs = getSharedPreferences("bookmarks", Context.MODE_PRIVATE);
        String bookmarksJson = prefs.getString("articles", null);

        if (bookmarksJson != null) {
            Gson gson = new Gson();
            Type type = new TypeToken<List<NewsArticle>>(){}.getType();
            List<NewsArticle> articles = gson.fromJson(bookmarksJson, type);
            
            bookmarkedArticles.clear();
            bookmarkedArticles.addAll(articles);
            adapter.notifyDataSetChanged();
        }

        // Show empty view if no bookmarks
        if (bookmarkedArticles.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            emptyView.setVisibility(View.VISIBLE);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            emptyView.setVisibility(View.GONE);
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
} 