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
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.FirebaseNetworkException;

public class SignUpActivity extends AppCompatActivity {
    private EditText emailInput, passwordInput;
    private Button signUpButton;
    private TextView loginText;
    private ProgressBar progressBar;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_up);

        // Initialize Firebase Auth
        mAuth = FirebaseAuth.getInstance();

        // Initialize views
        initializeViews();
        setupClickListeners();
    }

    private void initializeViews() {
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        signUpButton = findViewById(R.id.signUpButton);
        loginText = findViewById(R.id.loginText);
        progressBar = findViewById(R.id.progressBar);
    }

    private void setupClickListeners() {
        signUpButton.setOnClickListener(v -> signUpUser());
        loginText.setOnClickListener(v -> finish());
    }

    private void signUpUser() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        if (password.length() < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        mAuth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this, task -> {
                if (task.isSuccessful()) {
                    Toast.makeText(SignUpActivity.this, 
                        "Registration successful! Please login.", 
                        Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(SignUpActivity.this, LoginActivity.class));
                    finish();
                } else {
                    String errorMessage;
                    Exception exception = task.getException();

                    if (exception instanceof FirebaseNetworkException) {
                        errorMessage = "Network error. Please check your internet connection and try again.";
                    } else if (exception instanceof FirebaseAuthUserCollisionException) {
                        errorMessage = "This email is already registered. Please login instead.";
                    } else if (exception instanceof FirebaseAuthInvalidCredentialsException) {
                        errorMessage = "Invalid email format.";
                    } else if (exception instanceof TimeoutError || exception instanceof NoConnectionError) {
                        errorMessage = "Connection timeout. Please check your internet connection and try again.";
                    } else {
                        errorMessage = exception != null ? exception.getMessage() : "Registration failed";
                        if (errorMessage != null && errorMessage.toLowerCase().contains("network")) {
                            errorMessage = "Network error. Please check your internet connection and try again.";
                        }
                    }
                    
                    Toast.makeText(SignUpActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                    setLoading(false);
                }
            });
    }

    private void setLoading(boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        signUpButton.setEnabled(!isLoading);
        if (isLoading) {
            signUpButton.setText("Signing up...");
        } else {
            signUpButton.setText("Sign Up");
        }
    }
}