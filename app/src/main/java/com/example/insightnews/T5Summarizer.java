package com.example.insightnews;

import android.content.Context;
import android.util.Log;
import org.tensorflow.lite.Interpreter;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.List;

public class T5Summarizer {
    private static final String TAG = "T5Summarizer";
    private static final int MODEL_RESOURCE_ID = R.raw.t5_small_lite;
    private static final int MAX_INPUT_LENGTH = 512;
    private static final int MAX_OUTPUT_LENGTH = 128;
    
    private final Interpreter tflite;
    private final Context context;

    public interface SummarizationCallback {
        void onSummaryGenerated(String summary);
        void onError(String error);
    }

    public T5Summarizer(Context context) {
        this.context = context;
        ByteBuffer modelBuffer = loadModelFile();
        if (modelBuffer == null) {
            throw new RuntimeException("Failed to load T5 model");
        }
        Interpreter.Options options = new Interpreter.Options();
        options.setNumThreads(4); // Use 4 threads for inference
        this.tflite = new Interpreter(modelBuffer, options);
    }

    private ByteBuffer loadModelFile() {
        try {
            InputStream inputStream = context.getResources().openRawResource(MODEL_RESOURCE_ID);
            int modelSize = inputStream.available();
            
            // Create a direct ByteBuffer with native byte order
            ByteBuffer buffer = ByteBuffer.allocateDirect(modelSize);
            buffer.order(ByteOrder.nativeOrder());
            
            // Read the model file into the buffer
            byte[] modelBytes = new byte[modelSize];
            inputStream.read(modelBytes);
            buffer.put(modelBytes);
            buffer.rewind();
            
            inputStream.close();
            return buffer;
        } catch (IOException e) {
            Log.e(TAG, "Error loading model file: " + e.getMessage());
            return null;
        }
    }

    public void generateSummary(String text, SummarizationCallback callback) {
        try {
            // Preprocess input text
            String[] tokens = preprocessText(text);
            
            // Prepare input buffer
            ByteBuffer inputBuffer = ByteBuffer.allocateDirect(MAX_INPUT_LENGTH * 4);
            inputBuffer.order(ByteOrder.nativeOrder());
            
            // Convert tokens to input buffer
            for (int i = 0; i < tokens.length && i < MAX_INPUT_LENGTH; i++) {
                inputBuffer.putFloat(tokenToId(tokens[i]));
            }
            
            // Prepare output buffer
            ByteBuffer outputBuffer = ByteBuffer.allocateDirect(MAX_OUTPUT_LENGTH * 4);
            outputBuffer.order(ByteOrder.nativeOrder());
            
            // Run inference
            tflite.run(inputBuffer, outputBuffer);
            
            // Process output
            String summary = processOutput(outputBuffer);
            callback.onSummaryGenerated(summary);
            
        } catch (Exception e) {
            Log.e(TAG, "Error generating summary: " + e.getMessage());
            callback.onError("Error generating summary: " + e.getMessage());
        }
    }

    private String[] preprocessText(String text) {
        // Basic preprocessing: split into words and clean
        return text.toLowerCase()
                  .replaceAll("[^a-zA-Z0-9\\s]", "")
                  .split("\\s+");
    }

    private float tokenToId(String token) {
        // Simple hash-based token to ID conversion
        // In a real implementation, you would use a proper tokenizer
        return Math.abs(token.hashCode() % 32000) / 32000.0f;
    }

    private String processOutput(ByteBuffer outputBuffer) {
        // Convert output buffer to tokens
        List<String> tokens = new ArrayList<>();
        outputBuffer.rewind();
        
        for (int i = 0; i < MAX_OUTPUT_LENGTH; i++) {
            float id = outputBuffer.getFloat();
            if (id == 0) break; // End of sequence
            tokens.add(idToToken(id));
        }
        
        // Join tokens into summary
        return String.join(" ", tokens);
    }

    private String idToToken(float id) {
        // Simple ID to token conversion
        // In a real implementation, you would use a proper vocabulary
        return String.valueOf((int)(id * 32000));
    }

    public void close() {
        if (tflite != null) {
            tflite.close();
        }
    }
} 