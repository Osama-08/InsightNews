package com.example.insightnews;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.SslErrorHandler;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.bumptech.glide.Glide;
import com.google.android.material.bottomappbar.BottomAppBar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer;
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener;
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.jsoup.Connection;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ArticleDetailActivity extends AppCompatActivity {
    private static final String TAG = "ArticleDetailActivity";
    private static final String PREF_NAME = "BookmarksPrefs";
    private static final String KEY_BOOKMARKS = "bookmarked_articles";
    private static final String KEY_LIKES = "liked_articles";
    private static final String YOUTUBE_API_KEY = "AIzaSyDLgaMUwFa-cwu57CAiyEO4xZfOSYUC5zs";

    public static void start(android.content.Context context, NewsArticle article) {
        Intent intent = new Intent(context, ArticleDetailActivity.class);
        intent.putExtra("article", article);
        context.startActivity(intent);
    }

    private ImageView articleImage;
    private TextView articleTitle;
    private TextView articleSource;
    private TextView articleContent;
    private ImageButton likeButton;
    private ImageButton bookmarkButton;
    private ImageButton summaryButton;
    private ImageButton analyzeButton;
    private NewsArticle currentArticle;
    private List<NewsArticle> bookmarkedArticles;
    private List<String> likedArticles;
    private YouTubePlayerView youtubePlayerView;
    private BottomAppBar bottomAppBar;
    private boolean isLiked = false;
    private boolean isBookmarked = false;
    private View webViewPanel;
    private WebView articleWebView;
    private Toolbar webViewToolbar;
    private MaterialButton readMoreButton;
    private FloatingActionButton cognitiveAIFab;
    private MaterialButton generateSummaryMaterialButton;
    private CognitiveAI cognitiveAI;
    private String currentArticleText;
    private T5Summarizer t5Summarizer;
    private TextView summaryTextView;
    private View summaryContainer;
    private String extractedArticleText;
    private MaterialButton webViewSummaryButton;
    private String extractedText;
    private MaterialButton backButton;
    private View articleContainer;
    private EmotionAnalyzer emotionAnalyzer;
    private boolean isSummaryGenerated = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_article_detail);

        // Initialize views
        initializeViews();

        // Initialize T5 Summarizer
        try {
            t5Summarizer = new T5Summarizer(this);
        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize T5 Summarizer: " + e.getMessage());
            Toast.makeText(this, "Text summarization is  available", Toast.LENGTH_SHORT).show();
        }

        // Initialize EmotionAnalyzer
        emotionAnalyzer = new EmotionAnalyzer(this);

        // Initialize CognitiveAI
        cognitiveAI = new CognitiveAI(this);

        // Setup toolbar
        setupToolbar();

        // Get article data from intent
        currentArticle = getIntent().getParcelableExtra("article");
        if (currentArticle == null) {
            Toast.makeText(this, "Error loading article", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Load bookmarked and liked articles
        loadBookmarkedArticles();
        loadLikedArticles();

        // Display article
        displayArticle();

        // Setup buttons
        setupButtons();

        // Setup YouTube player
        setupYouTubePlayer();

        // Setup cognitive AI FAB
        cognitiveAIFab.setOnClickListener(v -> {
            String articleText = currentArticle.getTitle() + "\n\n" + currentArticle.getDescription();
            cognitiveAI.showChatInterface(articleText);
        });
    }

    private void initializeViews() {
        articleImage = findViewById(R.id.articleImage);
        articleTitle = findViewById(R.id.titleTextView);
        articleSource = findViewById(R.id.sourceTextView);
        articleContent = findViewById(R.id.contentTextView);
        summaryTextView = findViewById(R.id.summaryTextView);
        summaryContainer = findViewById(R.id.summaryContainer);
        likeButton = findViewById(R.id.likeButton);
        bookmarkButton = findViewById(R.id.bookmarkButton);
        summaryButton = findViewById(R.id.summaryButton);
        analyzeButton = findViewById(R.id.analyzeButton);
        youtubePlayerView = findViewById(R.id.youtubePlayerView);
        bottomAppBar = findViewById(R.id.bottomAppBar);
        webViewPanel = findViewById(R.id.webViewPanel);
        articleWebView = findViewById(R.id.articleWebView);
        webViewToolbar = findViewById(R.id.webViewToolbar);
        readMoreButton = findViewById(R.id.readMoreButton);
        cognitiveAIFab = findViewById(R.id.cognitiveAIFab);
        generateSummaryMaterialButton = findViewById(R.id.generateSummaryButton);
        webViewSummaryButton = findViewById(R.id.webViewSummaryButton);
        webViewSummaryButton.setOnClickListener(v -> extractAndGenerateSummary());
        backButton = findViewById(R.id.backButton);
        backButton.setOnClickListener(v -> hideWebView());
        articleContainer = findViewById(R.id.articleContainer);

        // Setup button click listeners
        setupButtons();
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
    }

    private void loadBookmarkedArticles() {
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        String json = prefs.getString(KEY_BOOKMARKS, null);
        if (json != null) {
            Gson gson = new Gson();
            Type type = new TypeToken<List<NewsArticle>>() {}.getType();
            bookmarkedArticles = gson.fromJson(json, type);
        } else {
            bookmarkedArticles = new ArrayList<>();
        }
        updateBookmarkButtonState();
    }

    private void loadLikedArticles() {
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        String json = prefs.getString(KEY_LIKES, null);
        if (json != null) {
            Gson gson = new Gson();
            Type type = new TypeToken<List<String>>() {}.getType();
            likedArticles = gson.fromJson(json, type);
        } else {
            likedArticles = new ArrayList<>();
        }
        updateLikeButtonState();
    }

    private void displayArticle() {
        articleTitle.setText(currentArticle.getTitle());
        articleSource.setText(currentArticle.getSource());
        articleContent.setText(currentArticle.getDescription());

        // Load image
        if (currentArticle.getUrlToImage() != null && !currentArticle.getUrlToImage().isEmpty()) {
            Glide.with(this)
                    .load(currentArticle.getUrlToImage())
                    .centerCrop()
                    .into(articleImage);
        }
    }

    private void setupButtons() {
        likeButton.setOnClickListener(v -> toggleLike());
        bookmarkButton.setOnClickListener(v -> toggleBookmark());
        summaryButton.setOnClickListener(v -> shareArticle());
        generateSummaryMaterialButton.setOnClickListener(v -> generateSummary());
        analyzeButton.setOnClickListener(v -> analyzeArticleEmotion());
        readMoreButton.setOnClickListener(v -> showWebView());
        webViewToolbar.setNavigationOnClickListener(v -> hideWebView());
    }

    private void toggleLike() {
        if (isArticleLiked()) {
            likedArticles.remove(currentArticle.getUrl());
            Toast.makeText(this, "Article unliked", Toast.LENGTH_SHORT).show();
        } else {
            likedArticles.add(currentArticle.getUrl());
            Toast.makeText(this, "Article liked", Toast.LENGTH_SHORT).show();
        }
        saveLikedArticles();
        updateLikeButtonState();
    }

    private boolean isArticleLiked() {
        return likedArticles.contains(currentArticle.getUrl());
    }

    private void updateLikeButtonState() {
        isLiked = isArticleLiked();
        likeButton.setImageResource(isLiked ? R.drawable.ic_like_filled : R.drawable.ic_like);
    }

    private void saveLikedArticles() {
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        Gson gson = new Gson();
        String json = gson.toJson(likedArticles);
        prefs.edit().putString(KEY_LIKES, json).apply();
    }

    private void toggleBookmark() {
        if (isArticleBookmarked()) {
            bookmarkedArticles.remove(currentArticle);
            Toast.makeText(this, "Article removed from bookmarks", Toast.LENGTH_SHORT).show();
        } else {
            bookmarkedArticles.add(currentArticle);
            Toast.makeText(this, "Article bookmarked", Toast.LENGTH_SHORT).show();
        }
        saveBookmarks();
        updateBookmarkButtonState();
    }

    private boolean isArticleBookmarked() {
        for (NewsArticle article : bookmarkedArticles) {
            if (article.getUrl().equals(currentArticle.getUrl())) {
                return true;
            }
        }
        return false;
    }

    private void updateBookmarkButtonState() {
        isBookmarked = isArticleBookmarked();
        bookmarkButton.setImageResource(isBookmarked ? R.drawable.ic_bookmark_filled : R.drawable.ic_bookmark);
    }

    private void saveBookmarks() {
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        Gson gson = new Gson();
        String json = gson.toJson(bookmarkedArticles);
        prefs.edit().putString(KEY_BOOKMARKS, json).apply();
    }

    private void shareArticle() {
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, currentArticle.getTitle());
        shareIntent.putExtra(Intent.EXTRA_TEXT, currentArticle.getUrl());
        startActivity(Intent.createChooser(shareIntent, "Share Article"));
    }

    private void setupYouTubePlayer() {
        getLifecycle().addObserver(youtubePlayerView);
        searchYouTubeVideo(currentArticle.getTitle());
    }

    private void searchYouTubeVideo(String query) {
        String searchUrl = "https://www.googleapis.com/youtube/v3/search?" +
                "part=snippet" +
                "&q=" + Uri.encode(query) +
                "&type=video" +
                "&maxResults=1" +
                "&key=" + YOUTUBE_API_KEY;

        RequestQueue queue = Volley.newRequestQueue(this);
        StringRequest stringRequest = new StringRequest(
                com.android.volley.Request.Method.GET,
                searchUrl,
                response -> {
                    try {
                        JSONObject jsonResponse = new JSONObject(response);
                        JSONArray items = jsonResponse.getJSONArray("items");
                        
                        if (items.length() > 0) {
                            JSONObject firstVideo = items.getJSONObject(0);
                            String videoId = firstVideo.getJSONObject("id").getString("videoId");
                            
                            // Show the YouTube player and load the video
                            youtubePlayerView.setVisibility(View.VISIBLE);
                            youtubePlayerView.addYouTubePlayerListener(new AbstractYouTubePlayerListener() {
                                @Override
                                public void onReady(YouTubePlayer youTubePlayer) {
                                    youTubePlayer.loadVideo(videoId, 0);
                                }
                            });
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                    }
                },
                error -> {
                    // Handle error
                    youtubePlayerView.setVisibility(View.GONE);
                }
        );
        queue.add(stringRequest);
    }

    private void showWebView() {
        articleContainer.setVisibility(View.GONE);
        webViewPanel.setVisibility(View.VISIBLE);
        summaryContainer.setVisibility(View.GONE);
        
        WebSettings webSettings = articleWebView.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webSettings.setDomStorageEnabled(true);
        webSettings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        
        // Start JSoup extraction in background
        new Thread(() -> {
            try {
                Connection connection = org.jsoup.Jsoup.connect(currentArticle.getUrl())
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36")
                    .timeout(10000);
                org.jsoup.nodes.Document doc = connection.get();
                
                // Try multiple selectors to find the main content
                String articleText = "";
                String[] selectors = {
                    "article", ".article-content", ".post-content", ".entry-content",
                    "main", ".content", "#content", ".story-body", ".story-content",
                    ".article-body", ".main-content", ".post-body"
                };
                
                for (String selector : selectors) {
                    org.jsoup.select.Elements elements = doc.select(selector);
                    if (!elements.isEmpty()) {
                        // Get all paragraphs within the content container
                        org.jsoup.select.Elements paragraphs = elements.select("p");
                        for (org.jsoup.nodes.Element p : paragraphs) {
                            String text = p.text().trim();
                            if (text.length() > 30) { // Filter out short snippets
                                articleText += text + "\n\n";
                            }
                        }
                        if (articleText.length() > 100) break;
                    }
                }
                
                // Fallback: if no content found, try getting all paragraphs
                if (articleText.isEmpty()) {
                    org.jsoup.select.Elements allParagraphs = doc.select("p");
                    for (org.jsoup.nodes.Element p : allParagraphs) {
                        String text = p.text().trim();
                        if (text.length() > 30) {
                            articleText += text + "\n\n";
                        }
                    }
                }
                
                final String extractedContent = articleText;
                runOnUiThread(() -> {
                    if (!extractedContent.isEmpty()) {
                        // Clean and prepare the text
                        String cleaned = extractedContent.trim()
                            .replaceAll("\\s+", " ")
                            .replaceAll("\\n+", "\n")
                            .trim();

                        // Prepare input for T5 model
                        String inputForModel = "summarize: " + cleaned;
                        
                        // Truncate if too long
                        if (inputForModel.length() > 3000) {
                            int lastPeriod = inputForModel.substring(0, 3000).lastIndexOf('.');
                            if (lastPeriod > 0) {
                                inputForModel = inputForModel.substring(0, lastPeriod + 1);
                            } else {
                                inputForModel = inputForModel.substring(0, 3000) + "...";
                            }
                        }

                        extractedText = inputForModel;
                        webViewSummaryButton.setEnabled(true);
                        webViewSummaryButton.setText("Generate Summary");
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
                // Continue with WebView loading as fallback
            }
        }).start();
        
        // Load the WebView as fallback
        articleWebView.addJavascriptInterface(new WebAppInterface(this), "Android");
        articleWebView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                
                // Only try JavaScript extraction if JSoup failed
                if (extractedText == null || extractedText.isEmpty()) {
                    // Show loading state
                    webViewSummaryButton.setEnabled(false);
                    webViewSummaryButton.setText("Extracting Text...");
                    
                    // Inject JavaScript to extract article text
                    String js = "javascript:(function() {" +
                        "function extractText() {" +
                        "    var articleText = '';" +
                        "    var selectors = [" +
                        "        'article'," +
                        "        '.article-content'," +
                        "        '.post-content'," +
                        "        '.entry-content'," +
                        "        'main'," +
                        "        '.content'," +
                        "        '#content'," +
                        "        '.story-body'," +
                        "        '.story-content'," +
                        "        '.article-body'" +
                        "    ];" +
                        "    for(var i = 0; i < selectors.length; i++) {" +
                        "        var element = document.querySelector(selectors[i]);" +
                        "        if(element) {" +
                        "            var paragraphs = element.querySelectorAll('p');" +
                        "            for(var j = 0; j < paragraphs.length; j++) {" +
                        "                var text = paragraphs[j].innerText.trim();" +
                        "                if(text.length > 30) {" +
                        "                    articleText += text + '\\n\\n';" +
                        "                }" +
                        "            }" +
                        "            if(articleText.length > 100) {" +
                        "                return articleText;" +
                        "            }" +
                        "        }" +
                        "    }" +
                        "    // Fallback: try to get all paragraphs if no article container found" +
                        "    var allParagraphs = document.getElementsByTagName('p');" +
                        "    for(var i = 0; i < allParagraphs.length; i++) {" +
                        "        var text = allParagraphs[i].innerText.trim();" +
                        "        if(text.length > 30) {" +
                        "            articleText += text + '\\n\\n';" +
                        "        }" +
                        "    }" +
                        "    return articleText;" +
                        "}" +
                        "var text = extractText();" +
                        "Android.onArticleTextExtracted(text);" +
                        "})()";
                    view.evaluateJavascript(js, null);
                }
            }

            @Override
            public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
                handler.proceed(); // Proceed despite SSL errors
            }
        });
        
        articleWebView.loadUrl(currentArticle.getUrl());
    }

    private class WebAppInterface {
        private Context mContext;

        WebAppInterface(Context c) {
            mContext = c;
        }

        @JavascriptInterface
        public void onArticleTextExtracted(String text) {
            runOnUiThread(() -> {
                if (text != null && !text.trim().isEmpty()) {
                    // Clean and prepare the text
                    String cleaned = text.trim()
                        .replace("\\n", "\n")
                        .replaceAll("\\s+", " ")
                        .replaceAll("\\n+", "\n")
                        .trim();

                    // Prepare input for T5 model
                    String inputForModel = "summarize: " + cleaned;
                    
                    // Log the extracted text for debugging
                    Log.d("ExtractedText", "Length: " + inputForModel.length());
                    Log.d("ExtractedText", "Preview: " + inputForModel.substring(0, Math.min(100, inputForModel.length())));

                    // Truncate if too long (T5 typically works best with 512-768 tokens)
                    if (inputForModel.length() > 3000) {
                        int lastPeriod = inputForModel.substring(0, 3000).lastIndexOf('.');
                        if (lastPeriod > 0) {
                            inputForModel = inputForModel.substring(0, lastPeriod + 1);
                        } else {
                            inputForModel = inputForModel.substring(0, 3000) + "...";
                        }
                    }

                    // Store the processed text
                    extractedText = inputForModel;
                    
                    // Update UI
                    webViewSummaryButton.setEnabled(true);
                    webViewSummaryButton.setText("Generate Summary");
                } else {
                    webViewSummaryButton.setEnabled(false);
                    webViewSummaryButton.setText("No Text Found");
                    Toast.makeText(mContext, 
                        "Could not extract article text. Please try again.", 
                        Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void extractAndGenerateSummary() {
        if (extractedText == null || extractedText.isEmpty()) {
            Toast.makeText(this, "Please wait for the article to load completely", 
                Toast.LENGTH_SHORT).show();
            return;
        }

        // Show loading state
        webViewSummaryButton.setEnabled(false);
        webViewSummaryButton.setText("Generating Summary...");

        // Generate summary
        if (t5Summarizer != null) {
            t5Summarizer.generateSummary(extractedText, new T5Summarizer.SummarizationCallback() {
                @Override
                public void onSummaryGenerated(String summary) {
                    runOnUiThread(() -> {
                        webViewSummaryButton.setEnabled(true);
                        webViewSummaryButton.setText("Generate Summary");
                        if (summary != null && !summary.isEmpty()) {
                            showSummary(summary);
                            Toast.makeText(ArticleDetailActivity.this, "Summary is Generated", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(ArticleDetailActivity.this, 
                                "Failed to generate summary. Please try again.", 
                                Toast.LENGTH_SHORT).show();
                        }
                    });
                }

                @Override
                public void onError(String error) {
                    runOnUiThread(() -> {
                        webViewSummaryButton.setEnabled(true);
                        webViewSummaryButton.setText("Generate Summary");
                        Toast.makeText(ArticleDetailActivity.this, 
                            "Error: " + error, 
                            Toast.LENGTH_SHORT).show();
                    });
                }
            });
        } else {
            webViewSummaryButton.setEnabled(true);
            webViewSummaryButton.setText("Generate Summary");
            Toast.makeText(this, "Summarizer not initialized", Toast.LENGTH_SHORT).show();
        }
    }

    private void showSummary(String summary) {
        articleContainer.setVisibility(View.GONE);
        webViewPanel.setVisibility(View.GONE);
        summaryContainer.setVisibility(View.VISIBLE);
        
        // Update summary text
        summaryTextView.setText(summary);
        isSummaryGenerated = true;
    }

    private void hideWebView() {
        articleContainer.setVisibility(View.VISIBLE);
        webViewPanel.setVisibility(View.GONE);
        summaryContainer.setVisibility(View.GONE);
        isSummaryGenerated = false;
    }

    private void generateSummary() {
        Log.d(TAG, "generateSummary() called.");
        if (isSummaryGenerated) {
            Toast.makeText(ArticleDetailActivity.this, "Summary is already generated", Toast.LENGTH_SHORT).show();
            return;
        }

        if (currentArticle != null) {
            if (t5Summarizer == null) {
                Toast.makeText(ArticleDetailActivity.this, "Summarizer is available", Toast.LENGTH_SHORT).show();
                return;
            }
            generateSummaryMaterialButton.setEnabled(false);
            generateSummaryMaterialButton.setAlpha(0.5f);
            
            String articleText = currentArticle.getTitle() + "\n\n" + currentArticle.getDescription();
            t5Summarizer.generateSummary(articleText, new T5Summarizer.SummarizationCallback() {
                @Override
                public void onSummaryGenerated(String summary) {
                    runOnUiThread(() -> {
                        generateSummaryMaterialButton.setEnabled(true);
                        generateSummaryMaterialButton.setAlpha(1.0f);
                        showSummary(summary);
                        Toast.makeText(ArticleDetailActivity.this, "Summary is Generated", Toast.LENGTH_SHORT).show();
                    });
                }

                @Override
                public void onError(String error) {
                    runOnUiThread(() -> {
                        generateSummaryMaterialButton.setEnabled(true);
                        generateSummaryMaterialButton.setAlpha(1.0f);
                        Toast.makeText(ArticleDetailActivity.this, "Summary has been Generated : " + error, Toast.LENGTH_SHORT).show();
                    });
                }
            });
        }
    }

    private void analyzeArticleEmotion() {
        if (currentArticle != null && currentArticle.getUrl() != null) {
            analyzeButton.setEnabled(false);
            analyzeButton.setAlpha(0.5f);
            
            emotionAnalyzer.analyzeArticle(currentArticle.getUrl(), new EmotionAnalyzer.EmotionAnalysisCallback() {
                @Override
                public void onAnalysisComplete(Map<String, Float> emotions, String credibility) {
                    runOnUiThread(() -> {
                        analyzeButton.setEnabled(true);
                        analyzeButton.setAlpha(1.0f);
                        showEmotionAnalysisResults(emotions, credibility);
                    });
                }

                @Override
                public void onError(String error) {
                    runOnUiThread(() -> {
                        analyzeButton.setEnabled(true);
                        analyzeButton.setAlpha(1.0f);
                        Toast.makeText(ArticleDetailActivity.this, "Error analyzing article: " + error, Toast.LENGTH_SHORT).show();
                    });
                }
            });
        }
    }

    private void showEmotionAnalysisResults(Map<String, Float> emotions, String credibility) {
        StringBuilder message = new StringBuilder();
        message.append("📘 Article Analysis\n\n");
        message.append("📡 Source: ").append(currentArticle.getSource()).append("\n");
        message.append("✅ Credibility: ").append(credibility).append("\n\n");
        message.append("📊 Emotion & Sentiment Analysis (%):\n");
        
        for (Map.Entry<String, Float> entry : emotions.entrySet()) {
            message.append("   ").append(entry.getKey()).append(": ")
                   .append(String.format("%.2f", entry.getValue())).append("%\n");
        }

        new androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Article Analysis")
            .setMessage(message.toString())
            .setPositiveButton("OK", null)
            .setNeutralButton("Provide Feedback", (dialog, which) -> {
                // TODO: Implement feedback collection
                Toast.makeText(this, "Feedback feature coming soon!", Toast.LENGTH_SHORT).show();
            })
            .show();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (t5Summarizer != null) {
            t5Summarizer.close();
        }
        if (emotionAnalyzer != null) {
            emotionAnalyzer.close();
        }
        youtubePlayerView.release();
    }

    @Override
    public void onBackPressed() {
        if (webViewPanel.getVisibility() == View.VISIBLE) {
            hideWebView();
        } else {
            super.onBackPressed();
        }
    }
}