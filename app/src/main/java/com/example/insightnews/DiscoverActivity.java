package com.example.insightnews;

import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class DiscoverActivity extends AppCompatActivity {
    private static final String TAG = "DiscoverActivity";
    private static final String API_KEY = "004922d31d1375dfb40cf5ed8aebd1e5";
    private static final String BASE_URL = "https://gnews.io/api/v4/top-headlines";
    private static final String DEFAULT_LANGUAGE = "en";
    private static final int MAX_ARTICLES = 20;

    private RecyclerView newsRecyclerView;
    private ProgressBar progressBar;
    private SwipeRefreshLayout swipeRefreshLayout;
    private NewsAdapter newsAdapter;
    private List<NewsArticle> newsArticles;
    private RequestQueue requestQueue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_discover);

        // Setup toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle("Discover");

        // Initialize views
        initializeViews();
        setupRecyclerView();
        setupSwipeRefresh();

        // Initialize RequestQueue
        requestQueue = Volley.newRequestQueue(this);

        // Fetch trending news
        fetchTrendingNews();
    }

    private void initializeViews() {
        newsRecyclerView = findViewById(R.id.newsRecyclerView);
        progressBar = findViewById(R.id.progressBar);
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout);
    }

    private void setupRecyclerView() {
        newsArticles = new ArrayList<>();
        newsAdapter = new NewsAdapter(this, newsArticles);
        newsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        newsRecyclerView.setAdapter(newsAdapter);
    }

    private void setupSwipeRefresh() {
        swipeRefreshLayout.setOnRefreshListener(this::fetchTrendingNews);
    }

    private void fetchTrendingNews() {
        if (!isNetworkAvailable()) {
            showError("No internet connection");
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        swipeRefreshLayout.setRefreshing(true);

        String url = BASE_URL + "?lang=" + DEFAULT_LANGUAGE + "&max=" + MAX_ARTICLES + "&apikey=" + API_KEY;

        JsonObjectRequest request = new JsonObjectRequest(Request.Method.GET, url, null,
                response -> {
                    try {
                        if (!response.has("articles")) {
                            Log.e(TAG, "No articles in response");
                            showError("No articles found");
                            return;
                        }

                        JSONArray articlesArray = response.getJSONArray("articles");
                        if (articlesArray.length() == 0) {
                            Log.e(TAG, "Empty articles array");
                            showError("No articles found");
                            return;
                        }

                        List<NewsArticle> articles = new ArrayList<>();
                        for (int i = 0; i < articlesArray.length(); i++) {
                            JSONObject article = articlesArray.getJSONObject(i);
                            NewsArticle newsArticle = new NewsArticle(
                                    article.getString("title"),
                                    article.getString("description"),
                                    article.getString("url"),
                                    article.getString("image"),
                                    article.getString("publishedAt"),
                                    article.getString("source").equals("null") ? "Unknown" : article.getString("source")
                            );
                            articles.add(newsArticle);
                        }

                        // Update UI on main thread
                        runOnUiThread(() -> {
                            if (!isFinishing() && !isDestroyed()) {
                                newsAdapter.updateNews(articles);
                                progressBar.setVisibility(View.GONE);
                                swipeRefreshLayout.setRefreshing(false);
                            }
                        });

                    } catch (JSONException e) {
                        Log.e(TAG, "Error parsing JSON: " + e.getMessage());
                        showError("Error loading articles");
                    }
                },
                error -> {
                    Log.e(TAG, "Error fetching news: " + error.getMessage());
                    showError("Error loading articles");
                });

        requestQueue.add(request);
    }

    private boolean isNetworkAvailable() {
        android.net.ConnectivityManager connectivityManager = (android.net.ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivityManager != null) {
            android.net.NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
            return activeNetworkInfo != null && activeNetworkInfo.isConnected();
        }
        return false;
    }

    private void showError(String message) {
        if (!isFinishing() && !isDestroyed()) {
            runOnUiThread(() -> {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                progressBar.setVisibility(View.GONE);
                swipeRefreshLayout.setRefreshing(false);
            });
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (requestQueue != null) {
            requestQueue.cancelAll(TAG);
        }
    }
} 