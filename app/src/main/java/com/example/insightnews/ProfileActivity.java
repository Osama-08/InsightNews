package com.example.insightnews;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.bumptech.glide.Glide;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class ProfileActivity extends AppCompatActivity {
    private static final String PREF_NAME = "InsightNewsPrefs";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_PROFILE_IMAGE = "profile_image";
    private static final String KEY_LIKED_COUNT = "liked_count";
    private static final String KEY_BOOKMARKED_COUNT = "bookmarked_count";
    private static final String KEY_SHARED_COUNT = "shared_count";
    private static final String KEY_CATEGORIES = "categories";

    private ShapeableImageView profileImage;
    private EditText usernameInput;
    private TextView emailText;
    private TextView likedCountText, bookmarkedCountText, sharedCountText;
    private ChipGroup categoriesChipGroup;
    private FloatingActionButton changePhotoButton;
    private FirebaseAuth mAuth;
    private ActivityResultLauncher<Intent> imagePickerLauncher;
    private SharedPreferences sharedPreferences;
    private Button saveButton;
    private Button editButton;
    private boolean isEditing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        // Initialize Firebase Auth
        mAuth = FirebaseAuth.getInstance();
        sharedPreferences = getSharedPreferences(PREF_NAME, MODE_PRIVATE);

        // Initialize views
        initializeViews();
        setupToolbar();
        setupImagePicker();
        loadUserProfile();
        loadUserStats();
        loadUserCategories();
        
        // Update navigation drawer profile image on activity start
        updateNavigationDrawerProfileImage(sharedPreferences.getString(KEY_PROFILE_IMAGE, ""));
    }

    private void initializeViews() {
        profileImage = findViewById(R.id.profileImage);
        usernameInput = findViewById(R.id.usernameInput);
        emailText = findViewById(R.id.emailText);
        likedCountText = findViewById(R.id.likedCountText);
        bookmarkedCountText = findViewById(R.id.bookmarkedCountText);
        sharedCountText = findViewById(R.id.sharedCountText);
        categoriesChipGroup = findViewById(R.id.categoriesChipGroup);
        changePhotoButton = findViewById(R.id.changePhotoButton);
        saveButton = findViewById(R.id.saveButton);
        editButton = findViewById(R.id.editButton);

        // Initially disable username editing
        usernameInput.setEnabled(false);
        saveButton.setVisibility(View.GONE);

        // Add edit button click listener
        editButton.setOnClickListener(v -> toggleEditMode());

        // Add save button click listener
        saveButton.setOnClickListener(v -> saveUsername());

        changePhotoButton.setOnClickListener(v -> openImagePicker());
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Profile");
        }
    }

    private void setupImagePicker() {
        imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri imageUri = result.getData().getData();
                    if (imageUri != null) {
                        // Show loading state
                        changePhotoButton.setEnabled(false);
                        Toast.makeText(this, "Updating profile picture...", Toast.LENGTH_SHORT).show();
                        
                        // Save and update the image
                        saveProfileImage(imageUri);
                        
                        // Re-enable the button
                        changePhotoButton.setEnabled(true);
                    }
                }
            }
        );
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        imagePickerLauncher.launch(intent);
    }

    private void saveProfileImage(Uri imageUri) {
        try {
            // Get the input stream from the URI
            InputStream inputStream = getContentResolver().openInputStream(imageUri);
            if (inputStream == null) {
                Toast.makeText(this, "Failed to read image", Toast.LENGTH_SHORT).show();
                return;
            }

            // Create a bitmap from the input stream
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            inputStream.close();

            // Create a file in the app's private storage
            File imageFile = new File(getFilesDir(), "profile_image.jpg");
            FileOutputStream outputStream = new FileOutputStream(imageFile);
            
            // Compress and save the bitmap
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, outputStream);
            outputStream.close();

            // Save the file path in SharedPreferences
            String imagePath = imageFile.getAbsolutePath();
            sharedPreferences.edit()
                .putString(KEY_PROFILE_IMAGE, imagePath)
                .apply();

            // Update both profile images
            updateProfileImages(imagePath);

            // Force update navigation drawer
            if (OnboardingActivity.navigationView != null) {
                OnboardingActivity.navigationView.invalidate();
            }

            Toast.makeText(this, "Profile picture updated", Toast.LENGTH_SHORT).show();
        } catch (IOException e) {
            Toast.makeText(this, "Failed to save image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void updateProfileImages(String imagePath) {
        // Update profile page image
        loadProfileImage(imagePath);
        
        // Update navigation drawer image
        updateNavigationDrawerProfileImage(imagePath);
    }

    private void loadProfileImage(String imagePath) {
        File imageFile = new File(imagePath);
        if (imageFile.exists()) {
            Glide.with(this)
                .load(imageFile)
                .placeholder(R.drawable.default_profile)
                .error(R.drawable.default_profile)
                .circleCrop()
                .into(profileImage);
        } else {
            profileImage.setImageResource(R.drawable.default_profile);
        }
    }

    private void updateNavigationDrawerProfileImage(String imagePath) {
        try {
            if (OnboardingActivity.navigationView != null) {
                // Get the header view
                View headerView = OnboardingActivity.navigationView.getHeaderView(0);
                if (headerView != null) {
                    // Find the profile image view
                    ImageView navProfileImage = headerView.findViewById(R.id.profileImage);
                    if (navProfileImage != null) {
                        // Load the image
                        File imageFile = new File(imagePath);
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
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadUserProfile() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        emailText.setText(user.getEmail());
        String username = sharedPreferences.getString(KEY_USERNAME, "");
        usernameInput.setText(username);
        
        String profileImagePath = sharedPreferences.getString(KEY_PROFILE_IMAGE, "");
        if (!profileImagePath.isEmpty()) {
            updateProfileImages(profileImagePath);
            // Force update navigation drawer
            if (OnboardingActivity.navigationView != null) {
                OnboardingActivity.navigationView.invalidate();
            }
        }
    }

    private void loadUserStats() {
        // Load bookmarked articles
        SharedPreferences bookmarksPrefs = getSharedPreferences("bookmarks", MODE_PRIVATE);
        String bookmarksJson = bookmarksPrefs.getString("articles", "[]");
        Type bookmarksType = new TypeToken<List<NewsArticle>>(){}.getType();
        List<NewsArticle> bookmarkedArticles = new Gson().fromJson(bookmarksJson, bookmarksType);
        int bookmarkedCount = bookmarkedArticles.size();

        // Load liked articles
        SharedPreferences likesPrefs = getSharedPreferences("BookmarksPrefs", MODE_PRIVATE);
        String likesJson = likesPrefs.getString("liked_articles", "[]");
        Type likesType = new TypeToken<List<String>>(){}.getType();
        List<String> likedArticles = new Gson().fromJson(likesJson, likesType);
        int likedCount = likedArticles.size();

        // Load shared count from preferences
        int sharedCount = sharedPreferences.getInt(KEY_SHARED_COUNT, 0);

        // Update UI
        likedCountText.setText(String.valueOf(likedCount));
        bookmarkedCountText.setText(String.valueOf(bookmarkedCount));
        sharedCountText.setText(String.valueOf(sharedCount));

        // Save counts to preferences for quick access
        sharedPreferences.edit()
            .putInt(KEY_LIKED_COUNT, likedCount)
            .putInt(KEY_BOOKMARKED_COUNT, bookmarkedCount)
            .putInt(KEY_SHARED_COUNT, sharedCount)
            .apply();
    }

    private void loadUserCategories() {
        // Load categories from NewsFeedActivity preferences
        SharedPreferences prefs = getSharedPreferences(NewsFeedActivity.PREF_NAME, MODE_PRIVATE);
        String categoriesJson = prefs.getString(NewsFeedActivity.KEY_SELECTED_CATEGORIES, "[]");
        Type listType = new TypeToken<ArrayList<String>>(){}.getType();
        List<String> categories = new Gson().fromJson(categoriesJson, listType);

        categoriesChipGroup.removeAllViews();
        for (String category : categories) {
            addCategoryChip(category);
        }
    }

    private void addCategoryChip(String category) {
        Chip chip = new Chip(this);
        chip.setText(category);
        chip.setClickable(false);
        chip.setCheckable(false);
        categoriesChipGroup.addView(chip);
    }

    private void toggleEditMode() {
        isEditing = !isEditing;
        usernameInput.setEnabled(isEditing);
        saveButton.setVisibility(isEditing ? View.VISIBLE : View.GONE);
        editButton.setText(isEditing ? "Cancel" : "Edit");
        
        if (!isEditing) {
            // Reset to saved username if canceling edit
            String savedUsername = sharedPreferences.getString(KEY_USERNAME, "");
            usernameInput.setText(savedUsername);
        }
    }

    private void saveUsername() {
        String username = usernameInput.getText().toString().trim();
        if (!username.isEmpty()) {
            sharedPreferences.edit()
                .putString(KEY_USERNAME, username)
                .apply();
            
            // Update navigation drawer username
            updateNavigationDrawerUsername(username);
            
            // Exit edit mode
            isEditing = false;
            usernameInput.setEnabled(false);
            saveButton.setVisibility(View.GONE);
            editButton.setText("Edit");
            
            Toast.makeText(this, "Username saved", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Username cannot be empty", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateNavigationDrawerUsername(String username) {
        if (OnboardingActivity.navigationView != null) {
            View headerView = OnboardingActivity.navigationView.getHeaderView(0);
            TextView navUserName = headerView.findViewById(R.id.userName);
            if (navUserName != null) {
                navUserName.setText(username);
            }
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Update navigation drawer profile image when activity resumes
        String profileImagePath = sharedPreferences.getString(KEY_PROFILE_IMAGE, "");
        if (!profileImagePath.isEmpty()) {
            updateNavigationDrawerProfileImage(profileImagePath);
            // Force update navigation drawer
            if (OnboardingActivity.navigationView != null) {
                OnboardingActivity.navigationView.invalidate();
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Save the current state
        String profileImagePath = sharedPreferences.getString(KEY_PROFILE_IMAGE, "");
        if (!profileImagePath.isEmpty()) {
            updateNavigationDrawerProfileImage(profileImagePath);
            // Force update navigation drawer
            if (OnboardingActivity.navigationView != null) {
                OnboardingActivity.navigationView.invalidate();
            }
        }
    }
} 