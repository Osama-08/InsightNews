package com.example.insightnews;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class NewsFeedActivity extends AppCompatActivity {
    private static final String TAG = "NewsFeedActivity";
    public static final String PREF_NAME = "NewsFeedPrefs";
    public static final String KEY_SELECTED_CATEGORIES = "selected_categories";
    private RecyclerView categoriesRecyclerView;
    private Button submitButton;
    private CategoryAdapter categoryAdapter;
    private List<String> selectedCategories;
    private static final String KEY_FIRST_TIME = "is_first_time";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_news_feed);

        // Initialize views
        categoriesRecyclerView = findViewById(R.id.categoriesRecyclerView);
        submitButton = findViewById(R.id.submitButton);

        // Setup RecyclerView
        categoriesRecyclerView.setLayoutManager(new GridLayoutManager(this, 2));
        selectedCategories = new ArrayList<>();

        // Initialize categories
        List<String> categories = new ArrayList<>();
        categories.add("Business");
        categories.add("Entertainment");
        categories.add("General");
        categories.add("Health");
        categories.add("Science");
        categories.add("Sports");
        categories.add("Technology");

        categoryAdapter = new CategoryAdapter(categories, selectedCategories);
        categoriesRecyclerView.setAdapter(categoryAdapter);

        // Submit button click listener
        submitButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (selectedCategories.isEmpty()) {
                    Toast.makeText(NewsFeedActivity.this, 
                        "Please select at least one category", 
                        Toast.LENGTH_SHORT).show();
                    return;
                }

                // Save selected categories
                saveSelectedCategories();

                // Mark as not first time
                SharedPreferences.Editor editor = getSharedPreferences(PREF_NAME, MODE_PRIVATE).edit();
                editor.putBoolean(KEY_FIRST_TIME, false);
                editor.apply();

                // Start OnboardingActivity
                Intent intent = new Intent(NewsFeedActivity.this, OnboardingActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }
        });
    }

    private void saveSelectedCategories() {
        SharedPreferences.Editor editor = getSharedPreferences(PREF_NAME, MODE_PRIVATE).edit();
        Gson gson = new Gson();
        String json = gson.toJson(selectedCategories);
        editor.putString(KEY_SELECTED_CATEGORIES, json);
        editor.apply();
    }

    public static boolean isFirstTimeUser(SharedPreferences prefs) {
        return prefs.getBoolean(KEY_FIRST_TIME, true);
    }

    public static List<String> getSelectedCategories(SharedPreferences prefs) {
        String json = prefs.getString(KEY_SELECTED_CATEGORIES, null);
        if (json == null) {
            return new ArrayList<>();
        }
        Gson gson = new Gson();
        Type type = new TypeToken<List<String>>() {}.getType();
        return gson.fromJson(json, type);
    }
} 