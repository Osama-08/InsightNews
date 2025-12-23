package com.example.insightnews;

import android.content.Context;
import android.util.Log;
import org.tensorflow.lite.Interpreter;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.HashMap;
import java.util.Map;

public class EmotionAnalyzer {
    private static final String TAG = "EmotionAnalyzer";
    private static final String MODEL_FILE = "emotion_model.tflite";
    private Interpreter tflite;
    private Context context;

    public interface EmotionAnalysisCallback {
        void onAnalysisComplete(Map<String, Float> emotions, String credibility);
        void onError(String error);
    }

    public EmotionAnalyzer(Context context) {
        this.context = context;
        try {
            tflite = new Interpreter(loadModelFile());
        } catch (IOException e) {
            Log.e(TAG, "Error loading model: " + e.getMessage());
        }
    }

    private MappedByteBuffer loadModelFile() throws IOException {
        FileInputStream inputStream = new FileInputStream(context.getAssets().openFd(MODEL_FILE).getFileDescriptor());
        FileChannel fileChannel = inputStream.getChannel();
        long startOffset = context.getAssets().openFd(MODEL_FILE).getStartOffset();
        long declaredLength = context.getAssets().openFd(MODEL_FILE).getDeclaredLength();
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength);
    }

    public void analyzeArticle(String articleUrl, EmotionAnalysisCallback callback) {
        // In a real implementation, you would:
        // 1. Fetch the article content from the URL
        // 2. Preprocess the text
        // 3. Run inference with the TFLite model
        // 4. Process the results
        
        // For now, we'll simulate the analysis with dummy data
        Map<String, Float> emotions = new HashMap<>();
        emotions.put("anger", 1.79f);
        emotions.put("disgust", 9.06f);
        emotions.put("fear", 79.61f);
        emotions.put("joy", 0.45f);
        emotions.put("neutral", 2.07f);
        emotions.put("sadness", 6.04f);
        emotions.put("surprise", 0.97f);
        
        String credibility = "High";
        
        callback.onAnalysisComplete(emotions, credibility);
    }

    public void close() {
        if (tflite != null) {
            tflite.close();
            tflite = null;
        }
    }
} 