package com.example.insightnews;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.NoConnectionError;
import com.android.volley.TimeoutError;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.FirebaseNetworkException;

public class LoginActivity extends AppCompatActivity {
    private EditText emailInput, passwordInput;
    private Button loginButton;
    private TextView signUpText;
    private ProgressBar progressBar;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Initialize Firebase Auth
        mAuth = FirebaseAuth.getInstance();

        // Initialize views
        initializeViews();
        setupClickListeners();
    }

    private void initializeViews() {
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        loginButton = findViewById(R.id.loginButton);
        signUpText = findViewById(R.id.signUpText);
        progressBar = findViewById(R.id.progressBar);
    }

    private void setupClickListeners() {
        loginButton.setOnClickListener(v -> loginUser());
        signUpText.setOnClickListener(v -> startActivity(new Intent(LoginActivity.this, SignUpActivity.class)));
    }

    private void loginUser() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        mAuth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this, task -> {
                if (task.isSuccessful()) {
                    // Set user as logged in
                    OnboardingActivity.setUserLoggedIn(this, true);
                    
                    // Sign in success, go to news feed for category selection
                    startActivity(new Intent(LoginActivity.this, NewsFeedActivity.class));
                    finish();
                } else {
                    // Handle specific error cases
                    String errorMessage;
                    Exception exception = task.getException();

                    if (exception instanceof FirebaseNetworkException) {
                        errorMessage = "Network error. Please check your internet connection and try again.";
                    } else if (exception instanceof FirebaseAuthInvalidUserException) {
                        errorMessage = "No account found with this email. Please sign up first.";
                    } else if (exception instanceof FirebaseAuthInvalidCredentialsException) {
                        errorMessage = "Invalid email or password. Please try again.";
                    } else if (exception instanceof TimeoutError || exception instanceof NoConnectionError) {
                        errorMessage = "Connection timeout. Please check your internet connection and try again.";
                    } else {
                        errorMessage = exception != null ? exception.getMessage() : "Authentication failed";
                        if (errorMessage != null && errorMessage.toLowerCase().contains("network")) {
                            errorMessage = "Network error. Please check your internet connection and try again.";
                        }
                    }

                    Toast.makeText(LoginActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                    setLoading(false);
                }
            });
    }

    private void setLoading(boolean isLoading) {
        if (isLoading) {
            loginButton.setEnabled(false);
            loginButton.setText("Logging in...");
            progressBar.setVisibility(View.VISIBLE);
        } else {
            loginButton.setEnabled(true);
            loginButton.setText("Login");
            progressBar.setVisibility(View.GONE);
        }
    }
}