package com.example.insightnews;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class CognitiveAI {
    private static final String GEMINI_API_KEY = "AIzaSyBOmQG0WNw2qFcYxodgLkKaWnLv8Qc4FJw";
    private static final String GEMINI_API_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent";
    private final Context context;
    private final ExecutorService executor;
    private final Handler mainHandler;
    private final OkHttpClient client;
    private final Gson gson;
    private String currentArticleText;

    public CognitiveAI(Context context) {
        this.context = context;
        this.executor = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.client = new OkHttpClient();
        this.gson = new Gson();
    }

    public void showChatInterface(String articleText) {
        this.currentArticleText = articleText;
        
        View view = LayoutInflater.from(context).inflate(R.layout.cognitive_ai_layout, null);
        BottomSheetDialog dialog = new BottomSheetDialog(context);
        dialog.setContentView(view);

        RecyclerView chatRecyclerView = view.findViewById(R.id.chatRecyclerView);
        EditText messageInput = view.findViewById(R.id.messageInput);
        ImageButton sendButton = view.findViewById(R.id.sendButton);

        List<ChatMessage> messages = new ArrayList<>();
        ChatAdapter chatAdapter = new ChatAdapter(messages);
        chatRecyclerView.setLayoutManager(new LinearLayoutManager(context));
        chatRecyclerView.setAdapter(chatAdapter);

        // Add initial greeting
        messages.add(new ChatMessage("Hello! I can help you understand this article better. What would you like to know?", false));
        chatAdapter.notifyDataSetChanged();

        sendButton.setOnClickListener(v -> {
            String userMessage = messageInput.getText().toString().trim();
            if (!userMessage.isEmpty()) {
                // Add user message to chat
                messages.add(new ChatMessage(userMessage, true));
                chatAdapter.notifyDataSetChanged();
                messageInput.setText("");

                // Get AI response
                getAIResponse(userMessage, response -> {
                    messages.add(new ChatMessage(response, false));
                    chatAdapter.notifyDataSetChanged();
                    chatRecyclerView.smoothScrollToPosition(messages.size() - 1);
                });
            }
        });

        dialog.show();
    }

    private void getAIResponse(String userMessage, Callback<String> callback) {
        executor.execute(() -> {
            try {
                String prompt = "Article: " + currentArticleText + "\n\nQuestion: " + userMessage;
                
                JsonObject requestBody = new JsonObject();
                JsonObject contentObject = new JsonObject();
                JsonObject partsObject = new JsonObject();
                partsObject.addProperty("text", prompt);
                
                com.google.gson.JsonArray partsArray = new com.google.gson.JsonArray();
                partsArray.add(partsObject);
                contentObject.add("parts", partsArray);
                
                com.google.gson.JsonArray contentsArray = new com.google.gson.JsonArray();
                contentsArray.add(contentObject);
                requestBody.add("contents", contentsArray);

                Request request = new Request.Builder()
                    .url(GEMINI_API_URL + "?key=" + GEMINI_API_KEY)
                    .post(RequestBody.create(
                        MediaType.parse("application/json"),
                        gson.toJson(requestBody)
                    ))
                    .build();

                try (Response response = client.newCall(request).execute()) {
                    if (!response.isSuccessful()) {
                        throw new IOException("Unexpected response " + response);
                    }

                    String responseBody = response.body().string();
                    JsonObject jsonResponse = gson.fromJson(responseBody, JsonObject.class);
                    String aiResponse = jsonResponse.getAsJsonArray("candidates")
                        .get(0)
                        .getAsJsonObject()
                        .getAsJsonObject("content")
                        .getAsJsonArray("parts")
                        .get(0)
                        .getAsJsonObject()
                        .get("text")
                        .getAsString();

                    mainHandler.post(() -> callback.onResult(aiResponse));
                }
            } catch (Exception e) {
                mainHandler.post(() -> {
                    Toast.makeText(context, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    callback.onResult("I apologize, but I encountered an error. Please try again.");
                });
            }
        });
    }

    private interface Callback<T> {
        void onResult(T result);
    }

    private static class ChatMessage {
        String message;
        boolean isUser;

        ChatMessage(String message, boolean isUser) {
            this.message = message;
            this.isUser = isUser;
        }
    }

    private class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.ChatViewHolder> {
        private final List<ChatMessage> messages;

        ChatAdapter(List<ChatMessage> messages) {
            this.messages = messages;
        }

        @NonNull
        @Override
        public ChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.chat_message_item, parent, false);
            return new ChatViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ChatViewHolder holder, int position) {
            ChatMessage message = messages.get(position);
            holder.messageText.setText(message.message);
            holder.messageText.setBackgroundResource(
                message.isUser ? R.drawable.user_message_background : R.drawable.ai_message_background
            );
        }

        @Override
        public int getItemCount() {
            return messages.size();
        }

        class ChatViewHolder extends RecyclerView.ViewHolder {
            TextView messageText;

            ChatViewHolder(View itemView) {
                super(itemView);
                messageText = itemView.findViewById(R.id.messageText);
            }
        }
    }

    public void setCurrentArticleText(String text) {
        this.currentArticleText = text;
    }
} 