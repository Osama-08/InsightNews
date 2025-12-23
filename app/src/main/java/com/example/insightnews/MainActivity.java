package com.example.insightnews;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.insightnews.services.NewsUpdateService;
import com.google.firebase.auth.FirebaseAuth;

public class MainActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize Firebase Auth
        mAuth = FirebaseAuth.getInstance();

        // Start the news update service
        startService(new Intent(this, NewsUpdateService.class));

        // Check if user is logged in
        if (mAuth.getCurrentUser() != null) {
            // User is logged in, check if they have selected categories
            SharedPreferences prefs = getSharedPreferences(NewsFeedActivity.PREF_NAME, MODE_PRIVATE);
            if (NewsFeedActivity.isFirstTimeUser(prefs)) {
                // First time user, show onboarding for category selection
                startActivity(new Intent(this, OnboardingActivity.class));
            } else {
                // Returning user, show news feed
                startActivity(new Intent(this, NewsFeedActivity.class));
            }
            finish();
        } else {
            // User is not logged in, redirect to LoginActivity
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        }
    }
}