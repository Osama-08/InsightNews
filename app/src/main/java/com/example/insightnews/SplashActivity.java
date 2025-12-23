package com.example.insightnews;

import android.animation.Animator;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {
    private static final long SPLASH_DURATION = 2000; // 2 seconds
    private ImageView logoImage;
    private TextView appNameText;
    private TextView taglineText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Initialize views
        logoImage = findViewById(R.id.logoImage);
        appNameText = findViewById(R.id.appNameText);
        taglineText = findViewById(R.id.taglineText);

        // Start animations
        startAnimations();

        // Navigate to main activity after delay
        new Handler().postDelayed(this::navigateToMainActivity, SPLASH_DURATION);
    }

    private void startAnimations() {
        // Logo animation - fade in and scale up
        ObjectAnimator logoFadeIn = ObjectAnimator.ofFloat(logoImage, View.ALPHA, 0f, 1f);
        ObjectAnimator logoScaleX = ObjectAnimator.ofFloat(logoImage, View.SCALE_X, 0.5f, 1f);
        ObjectAnimator logoScaleY = ObjectAnimator.ofFloat(logoImage, View.SCALE_Y, 0.5f, 1f);

        // App name animation - slide up and fade in
        ObjectAnimator nameSlideUp = ObjectAnimator.ofFloat(appNameText, View.TRANSLATION_Y, 100f, 0f);
        ObjectAnimator nameFadeIn = ObjectAnimator.ofFloat(appNameText, View.ALPHA, 0f, 1f);

        // Tagline animation - slide up and fade in
        ObjectAnimator taglineSlideUp = ObjectAnimator.ofFloat(taglineText, View.TRANSLATION_Y, 100f, 0f);
        ObjectAnimator taglineFadeIn = ObjectAnimator.ofFloat(taglineText, View.ALPHA, 0f, 1f);

        // Set initial states
        logoImage.setAlpha(0f);
        logoImage.setScaleX(0.5f);
        logoImage.setScaleY(0.5f);
        appNameText.setAlpha(0f);
        appNameText.setTranslationY(100f);
        taglineText.setAlpha(0f);
        taglineText.setTranslationY(100f);

        // Create animation sets
        AnimatorSet logoAnimatorSet = new AnimatorSet();
        logoAnimatorSet.playTogether(logoFadeIn, logoScaleX, logoScaleY);
        logoAnimatorSet.setDuration(1000);
        logoAnimatorSet.setInterpolator(new AccelerateDecelerateInterpolator());

        AnimatorSet textAnimatorSet = new AnimatorSet();
        textAnimatorSet.playTogether(nameSlideUp, nameFadeIn, taglineSlideUp, taglineFadeIn);
        textAnimatorSet.setDuration(1000);
        textAnimatorSet.setStartDelay(500); // Start after logo animation
        textAnimatorSet.setInterpolator(new AccelerateDecelerateInterpolator());

        // Start animations
        logoAnimatorSet.start();
        textAnimatorSet.start();
    }

    private void navigateToMainActivity() {
        Intent intent = new Intent(this, OnboardingActivity.class);
        startActivity(intent);
        finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }
} 