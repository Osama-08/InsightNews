package com.example.insightnews;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.android.volley.AuthFailureError;
import com.android.volley.NetworkError;
import com.android.volley.NoConnectionError;
import com.android.volley.ParseError;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.ServerError;
import com.android.volley.TimeoutError;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.bumptech.glide.Glide;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.example.insightnews.api.GNewsAPI;
import com.example.insightnews.api.MediaStackAPI;
import com.example.insightnews.api.CurrentsAPI;
import com.example.insightnews.api.NewsAPI;
import com.example.insightnews.firebase.NewsDatabaseHelper;
import java.util.concurrent.TimeUnit;

public class OnboardingActivity extends AppCompatActivity {
    private static final String TAG = "OnboardingActivity";
    private static final String GNEWS_API_KEY = "004922d31d1375dfb40cf5ed8aebd1e5";
    private static final String MEDIASTACK_API_KEY = "3607be82d09c164f8577b726d0d6ef50";
    private static final String CURRENTS_API_KEY = "FbwpN1ezxgTvNmzQClmFeyvJ9dyED53mIEUo09i7vHHvGUCc";

    private RecyclerView categoriesRecyclerView;
    private CategoryNewsAdapter categoryAdapter;
    private List<CategoryNews> categories;
    private Map<String, List<NewsAPI>> categoryApis;
    private ProgressBar progressBar;
    private SwipeRefreshLayout swipeRefreshLayout;
    private boolean isSearchInProgress = false;
    private RecyclerView newsRecyclerView;
    private NewsAdapter newsAdapter;
    private List<NewsArticle> newsArticles;
    private EditText searchEditText;
    private ImageButton searchButton;
    private ImageButton darkModeButton;
    private ImageButton menuButton;
    private DrawerLayout drawerLayout;
    public static NavigationView navigationView;
    private String currentSearchQuery = "";
    private Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable searchRunnable;
    private boolean isSearching = false;
    private long lastRequestTime = 0;
    private boolean isActivityActive = false;
    private static final long MIN_REQUEST_INTERVAL = 1000; // 1 second
    
    // Update API key and base URL for GNews
    private static final String API_KEY = "004922d31d1375dfb40cf5ed8aebd1e5";
    private static final String BASE_URL = "https://gnews.io/api/v4/search";
    private static final String DEFAULT_LANGUAGE = "en";
    private static final String DEFAULT_COUNTRY = "us";
    private static final int MAX_ARTICLES = 10;
    private static final String PREF_NAME = "InsightNewsPrefs";
    private static final String KEY_DARK_MODE = "dark_mode";
    private static final String KEY_IS_LOGGED_IN = "isLoggedIn";
    private static final int SEARCH_DELAY = 1000; // 1 second delay

    private SharedPreferences sharedPreferences;
    private RequestQueue requestQueue;
    private JsonObjectRequest currentRequest = null;
    private static final long CACHE_DURATION = TimeUnit.HOURS.toMillis(1); // Cache duration: 1 hour
    
    private NewsDatabaseHelper newsDatabaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);

        // Initialize SharedPreferences
        sharedPreferences = getSharedPreferences(PREF_NAME, MODE_PRIVATE);

        // Check if user is logged in
        if (!isUserLoggedIn()) {
            Log.d(TAG, "User not logged in, redirecting to login");
            // Start LoginActivity
            Intent loginIntent = new Intent(this, LoginActivity.class);
            startActivity(loginIntent);
            finish();
            return;
        }

        // Initialize RequestQueue using Volley.newRequestQueue
        requestQueue = Volley.newRequestQueue(this);

        // Set initial theme based on saved preference
        boolean isDarkMode = sharedPreferences.getBoolean(KEY_DARK_MODE, false);
        setDarkMode(isDarkMode);

        // Initialize views
        initializeViews();
        
        // Verify RecyclerView initialization
        if (categoriesRecyclerView == null) {
            Log.e(TAG, "categoriesRecyclerView is null after initialization");
            Toast.makeText(this, "Error initializing news feed", Toast.LENGTH_LONG).show();
            return;
        }

        // Initialize Firebase Database Helper
        newsDatabaseHelper = new NewsDatabaseHelper();

        // Setup UI components
        setupRecyclerView();
        setupSwipeRefresh();
        setupSearchFunctionality();
        setupDarkModeToggle();
        setupNavigationDrawer();

        // Initialize APIs for each category
        initializeApis();

        // Load initial news
        loadNews();
    }

    private boolean isUserLoggedIn() {
        boolean isLoggedIn = sharedPreferences.getBoolean(KEY_IS_LOGGED_IN, false);
        Log.d(TAG, "Checking login status: " + isLoggedIn);
        return isLoggedIn;
    }

    public static void setUserLoggedIn(Context context, boolean isLoggedIn) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putBoolean(KEY_IS_LOGGED_IN, isLoggedIn).apply();
        Log.d(TAG, "Login status set to: " + isLoggedIn);
    }

    private void initializeViews() {
        try {
            categoriesRecyclerView = findViewById(R.id.categoriesRecyclerView);
            progressBar = findViewById(R.id.progressBar);
            swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout);
            searchEditText = findViewById(R.id.searchEditText);
            searchButton = findViewById(R.id.searchButton);
            darkModeButton = findViewById(R.id.darkModeButton);
            menuButton = findViewById(R.id.menuButton);
            drawerLayout = findViewById(R.id.drawerLayout);
            navigationView = findViewById(R.id.navigationView);

            // Log view initialization
            Log.d(TAG, "Views initialized - RecyclerView: " + (categoriesRecyclerView != null));
        } catch (Exception e) {
            Log.e(TAG, "Error initializing views: " + e.getMessage());
            Toast.makeText(this, "Error initializing views", Toast.LENGTH_LONG).show();
        }
    }

    private void setupRecyclerView() {
        try {
            if (categoriesRecyclerView == null) {
                Log.e(TAG, "categoriesRecyclerView is null in setupRecyclerView");
                return;
            }

            categories = new ArrayList<>();
            categoryAdapter = new CategoryNewsAdapter(this, categories);
            categoriesRecyclerView.setLayoutManager(new LinearLayoutManager(this));
            categoriesRecyclerView.setAdapter(categoryAdapter);
            
            Log.d(TAG, "RecyclerView setup completed");
        } catch (Exception e) {
            Log.e(TAG, "Error setting up RecyclerView: " + e.getMessage());
            Toast.makeText(this, "Error setting up news feed", Toast.LENGTH_LONG).show();
        }
    }

    private void setupSwipeRefresh() {
        swipeRefreshLayout.setOnRefreshListener(this::refreshNews);
    }

    private void setupSearchFunctionality() {
        searchEditText.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch();
                return true;
            }
            return false;
        });

        searchButton.setOnClickListener(v -> performSearch());
    }

    private void setupDarkModeToggle() {
        darkModeButton.setOnClickListener(v -> toggleDarkMode());
    }

    private void setupNavigationDrawer() {
        // Set up the menu button click listener
        menuButton.setOnClickListener(v -> drawerLayout.openDrawer(navigationView));

        // Update navigation header with user info
        updateNavigationHeader();

        // Invalidate the menu to ensure it's properly inflated
        navigationView.invalidate();

        // Set up navigation item click listener
        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
            } else if (id == R.id.nav_bookmarks) {
                startActivity(new Intent(this, BookmarksActivity.class));
            } else if (id == R.id.nav_categories) {
                startActivity(new Intent(this, NewsFeedActivity.class));
            } else if (id == R.id.nav_discover) {
                startActivity(new Intent(this, DiscoverActivity.class));
            } else if (id == R.id.nav_contact) {
                startActivity(new Intent(this, ContactActivity.class));
            } else if (id == R.id.nav_signout) {
                // Sign out from Firebase
                FirebaseAuth.getInstance().signOut();
                
                // Clear login state
                setUserLoggedIn(this, false);
                
                // Clear any stored user data
                SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
                prefs.edit().clear().apply();
                
                // Redirect to login screen
                Intent loginIntent = new Intent(this, LoginActivity.class);
                loginIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(loginIntent);
                finish();
            }
            
            drawerLayout.closeDrawer(navigationView);
            return true;
        });
    }

    private void updateNavigationHeader() {
        if (navigationView != null) {
            View headerView = navigationView.getHeaderView(0);
            if (headerView != null) {
                ImageView navProfileImage = headerView.findViewById(R.id.profileImage);
                TextView navUserName = headerView.findViewById(R.id.userName);
                TextView navUserEmail = headerView.findViewById(R.id.userEmail);

                // Get current user
                FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
                if (user != null) {
                    navUserEmail.setText(user.getEmail());
                    
                    // Load user data from SharedPreferences
                    SharedPreferences prefs = getSharedPreferences("InsightNewsPrefs", MODE_PRIVATE);
                    String username = prefs.getString("username", "");
                    String profileImagePath = prefs.getString("profile_image", "");
                    
                    if (!username.isEmpty()) {
                        navUserName.setText(username);
                    }
                    
                    if (!profileImagePath.isEmpty()) {
                        File imageFile = new File(profileImagePath);
                        if (imageFile.exists()) {
                            Glide.with(this)
                                .load(imageFile)
                                .placeholder(R.drawable.default_profile)
                                .error(R.drawable.default_profile)
                                .circleCrop()
                                .into(navProfileImage);
                        } else {
                            navProfileImage.setImageResource(R.drawable.default_profile);
                        }
                    }
                }
            }
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        isActivityActive = true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            isActivityActive = true;
            // Update navigation header when activity resumes
            updateNavigationHeader();
            if (isUserLoggedIn() && !isSearchInProgress && !isFinishing() && !isDestroyed()) {
                new Handler(Looper.getMainLooper()).postDelayed(this::loadNews, 500);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in onResume: " + e.getMessage(), e);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        isActivityActive = false;
        if (requestQueue != null) {
            requestQueue.cancelAll(TAG);
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        isActivityActive = false;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        isActivityActive = false;
        if (requestQueue != null) {
            requestQueue.cancelAll(TAG);
            requestQueue.stop();
        }
        if (searchHandler != null) {
            searchHandler.removeCallbacksAndMessages(null);
        }
    }

    private void performSearch() {
        if (!isActivityActive) return;
        
        if (isSearchInProgress) {
            Toast.makeText(this, "Please wait for the current search to complete", Toast.LENGTH_SHORT).show();
            return;
        }

        String query = searchEditText.getText().toString().trim();
        if (query.equals(currentSearchQuery)) {
            return; // Don't search if the query hasn't changed
        }

        currentSearchQuery = query;
        loadNews();
    }

    private void toggleDarkMode() {
        if (!isActivityActive) return;
        
        boolean isDarkMode = AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_YES;
        setDarkMode(!isDarkMode);
    }

    private void setDarkMode(boolean isDarkMode) {
        if (!isActivityActive) return;
        
        // Save preference
        sharedPreferences.edit().putBoolean(KEY_DARK_MODE, isDarkMode).apply();

        // Set the theme
        AppCompatDelegate.setDefaultNightMode(
            isDarkMode ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO
        );

        // Update UI
        recreate();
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
                isSearchInProgress = false;
            });
        }
    }

    private void initializeApis() {
        categoryApis = new HashMap<>();
        
        // Initialize APIs
        GNewsAPI gnewsApi = new GNewsAPI(this, GNEWS_API_KEY);
        MediaStackAPI mediaStackApi = new MediaStackAPI(this, MEDIASTACK_API_KEY);
        CurrentsAPI currentsApi = new CurrentsAPI(this, CURRENTS_API_KEY);

        // Get selected categories from SharedPreferences
        List<String> selectedCategories = getSelectedCategories();
        
        // If no categories are selected, use default categories
        if (selectedCategories.isEmpty()) {
            selectedCategories = Arrays.asList("general", "entertainment", "science", "technology", "sports", "business", "health");
        }

        // Add APIs for each selected category
        for (String category : selectedCategories) {
            List<NewsAPI> apis = new ArrayList<>();
            apis.add(gnewsApi);
            apis.add(mediaStackApi);
            apis.add(currentsApi);
            categoryApis.put(category.toLowerCase(), apis);
        }
    }

    private List<String> getSelectedCategories() {
        SharedPreferences prefs = getSharedPreferences(NewsFeedActivity.PREF_NAME, MODE_PRIVATE);
        return NewsFeedActivity.getSelectedCategories(prefs);
    }

    private void loadNews() {
        if (isSearchInProgress) return;
        isSearchInProgress = true;
        progressBar.setVisibility(View.VISIBLE);

        // First, try to load from Firebase
        newsDatabaseHelper.getNews(new NewsDatabaseHelper.NewsCallback() {
            @Override
            public void onNewsLoaded(Map<String, List<NewsArticle>> cachedNews) {
                if (!cachedNews.isEmpty()) {
                    // Display cached news
                    displayNews(cachedNews);
                    
                    // Check if we need to update the cache
                    checkAndUpdateCache();
                } else {
                    // No cached news, fetch from APIs
                    fetchNewsFromApis();
                }
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "Error loading cached news: " + error);
                // If there's an error loading from cache, fetch from APIs
                fetchNewsFromApis();
            }
        });
    }

    private void checkAndUpdateCache() {
        final boolean[] shouldUpdateCache = {false};
        int[] checkedCategories = {0};
        int totalCategories = categoryApis.size();

        for (String category : categoryApis.keySet()) {
            newsDatabaseHelper.getLastUpdatedTime(category, new NewsDatabaseHelper.LastUpdatedCallback() {
                @Override
                public void onLastUpdatedTimeReceived(long timestamp) {
                    long currentTime = System.currentTimeMillis();
                    if (currentTime - timestamp > CACHE_DURATION) {
                        shouldUpdateCache[0] = true;
                    }
                    
                    checkedCategories[0]++;
                    if (checkedCategories[0] == totalCategories && shouldUpdateCache[0]) {
                        // All categories checked and cache needs update
                        fetchNewsFromApis();
                    }
                }

                @Override
                public void onError(String error) {
                    Log.e(TAG, "Error checking cache time: " + error);
                    checkedCategories[0]++;
                    if (checkedCategories[0] == totalCategories && shouldUpdateCache[0]) {
                        fetchNewsFromApis();
                    }
                }
            });
        }
    }

    private void fetchNewsFromApis() {
        // Create a new list for categories
        List<CategoryNews> newCategories = new ArrayList<>();
        Map<String, List<NewsArticle>> categoryArticlesMap = new HashMap<>();
        
        // Initialize the map with empty lists for each category
        for (String category : categoryApis.keySet()) {
            categoryArticlesMap.put(category, new ArrayList<>());
        }

        int[] completedRequests = {0};
        int totalRequests = categoryApis.size() * 3; // 3 APIs per category

        for (Map.Entry<String, List<NewsAPI>> entry : categoryApis.entrySet()) {
            String category = entry.getKey();
            List<NewsAPI> apis = entry.getValue();

            for (NewsAPI api : apis) {
                api.fetchNews(category, new NewsAPI.NewsCallback() {
                    @Override
                    public void onSuccess(List<NewsArticle> fetchedArticles) {
                        synchronized (categoryArticlesMap) {
                            List<NewsArticle> categoryArticles = categoryArticlesMap.get(category);
                            if (categoryArticles != null) {
                                categoryArticles.addAll(fetchedArticles);
                                Log.d(TAG, "Fetched " + fetchedArticles.size() + " articles for category: " + category);
                            }
                        }
                        completedRequests[0]++;
                        if (completedRequests[0] == totalRequests) {
                            // Save to Firebase
                            for (Map.Entry<String, List<NewsArticle>> categoryEntry : categoryArticlesMap.entrySet()) {
                                String cat = categoryEntry.getKey();
                                List<NewsArticle> articles = categoryEntry.getValue();
                                if (!articles.isEmpty()) {
                                    Log.d(TAG, "Saving " + articles.size() + " articles to Firebase for category: " + cat);
                                    newsDatabaseHelper.saveNews(cat, articles);
                                }
                            }
                            
                            // Display the news
                            displayNews(categoryArticlesMap);
                        }
                    }

                    @Override
                    public void onError(String error) {
                        Log.e(TAG, "Error fetching news for " + category + ": " + error);
                        completedRequests[0]++;
                        if (completedRequests[0] == totalRequests) {
                            // Even if some requests failed, try to save what we have
                            for (Map.Entry<String, List<NewsArticle>> categoryEntry : categoryArticlesMap.entrySet()) {
                                String cat = categoryEntry.getKey();
                                List<NewsArticle> articles = categoryEntry.getValue();
                                if (!articles.isEmpty()) {
                                    Log.d(TAG, "Saving " + articles.size() + " articles to Firebase for category: " + cat);
                                    newsDatabaseHelper.saveNews(cat, articles);
                                }
                            }
                            displayNews(categoryArticlesMap);
                        }
                    }
                });
            }
        }
    }

    private void displayNews(Map<String, List<NewsArticle>> categoryNews) {
        runOnUiThread(() -> {
            List<CategoryNews> newCategories = new ArrayList<>();
            
            for (Map.Entry<String, List<NewsArticle>> entry : categoryNews.entrySet()) {
                String category = entry.getKey();
                List<NewsArticle> articles = entry.getValue();
                if (!articles.isEmpty()) {
                    // Capitalize first letter of category name
                    String displayCategory = category.substring(0, 1).toUpperCase() + category.substring(1);
                    newCategories.add(new CategoryNews(displayCategory, articles));
                }
            }
            
            categoryAdapter.updateCategories(newCategories);
            progressBar.setVisibility(View.GONE);
            swipeRefreshLayout.setRefreshing(false);
            isSearchInProgress = false;
        });
    }

    private void refreshNews() {
        loadNews();
    }
} 