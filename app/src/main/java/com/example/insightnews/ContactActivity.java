package com.example.insightnews;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class ContactActivity extends AppCompatActivity {
    private TextInputLayout nameLayout, emailLayout, messageLayout;
    private TextInputEditText nameInput, emailInput, messageInput;
    private MaterialButton sendButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_contact);

        // Initialize views
        initializeViews();
        setupClickListeners();
    }

    private void initializeViews() {
        nameLayout = findViewById(R.id.nameLayout);
        emailLayout = findViewById(R.id.emailLayout);
        messageLayout = findViewById(R.id.messageLayout);
        nameInput = findViewById(R.id.nameInput);
        emailInput = findViewById(R.id.emailInput);
        messageInput = findViewById(R.id.messageInput);
        sendButton = findViewById(R.id.sendButton);
    }

    private void setupClickListeners() {
        // Send button click listener
        sendButton.setOnClickListener(v -> validateAndSendMessage());

        // Social media buttons click listeners
        findViewById(R.id.facebookButton).setOnClickListener(v -> openSocialMediaLink("https://facebook.com/insightnews"));
        findViewById(R.id.twitterButton).setOnClickListener(v -> openSocialMediaLink("https://twitter.com/insightnews"));
        findViewById(R.id.instagramButton).setOnClickListener(v -> openSocialMediaLink("https://instagram.com/insightnews"));
        findViewById(R.id.linkedinButton).setOnClickListener(v -> openSocialMediaLink("https://linkedin.com/company/insightnews"));
    }

    private void validateAndSendMessage() {
        // Reset errors
        nameLayout.setError(null);
        emailLayout.setError(null);
        messageLayout.setError(null);

        // Get input values
        String name = nameInput.getText().toString().trim();
        String email = emailInput.getText().toString().trim();
        String message = messageInput.getText().toString().trim();

        // Validate inputs
        boolean isValid = true;

        if (TextUtils.isEmpty(name)) {
            nameLayout.setError("Please enter your name");
            isValid = false;
        }

        if (TextUtils.isEmpty(email)) {
            emailLayout.setError("Please enter your email");
            isValid = false;
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailLayout.setError("Please enter a valid email address");
            isValid = false;
        }

        if (TextUtils.isEmpty(message)) {
            messageLayout.setError("Please enter your message");
            isValid = false;
        }

        if (isValid) {
            sendEmail(name, email, message);
        }
    }

    private void sendEmail(String name, String email, String message) {
        Intent intent = new Intent(Intent.ACTION_SENDTO);
        intent.setData(Uri.parse("mailto:contact@insightnews.com"));
        intent.putExtra(Intent.EXTRA_SUBJECT, "Contact Form Submission from " + name);
        intent.putExtra(Intent.EXTRA_TEXT, "Name: " + name + "\nEmail: " + email + "\n\nMessage:\n" + message);

        try {
            startActivity(Intent.createChooser(intent, "Send Email"));
            clearForm();
        } catch (android.content.ActivityNotFoundException ex) {
            Toast.makeText(this, "There are no email clients installed.", Toast.LENGTH_SHORT).show();
        }
    }

    private void clearForm() {
        nameInput.setText("");
        emailInput.setText("");
        messageInput.setText("");
    }

    private void openSocialMediaLink(String url) {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        try {
            startActivity(intent);
        } catch (android.content.ActivityNotFoundException ex) {
            Toast.makeText(this, "Could not open the link", Toast.LENGTH_SHORT).show();
        }
    }
} 