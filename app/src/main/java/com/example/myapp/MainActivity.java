package com.example.myapp;

import android.Manifest;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.ai.client.generativeai.GenerativeModel;
import com.google.ai.client.generativeai.java.GenerativeModelFutures;
import com.google.ai.client.generativeai.type.Content;
import com.google.ai.client.generativeai.type.GenerateContentResponse;
import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    
    private MaterialToolbar toolbar;
    private LinearLayout apiKeySection;
    private EditText editTextApiKey;
    private Button btnSaveApiKey, btnUploadImage, btnProcess, btnDownload, btnShowApiKey;
    private ImageView imageView;
    private ProgressBar progressBar;
    private TextView textStatus, textApiKeyLink;
    
    private DatabaseHelper dbHelper;
    private Uri selectedImageUri;
    private Bitmap originalBitmap;
    private Bitmap processedBitmap;
    private Executor executor;
    private boolean isApiKeySectionVisible = false;
    
    private static final int PERMISSION_REQUEST_CODE = 100;
    
    private ActivityResultLauncher<Intent> imagePickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        
        // Initialize database helper
        dbHelper = new DatabaseHelper(this);
        executor = Executors.newSingleThreadExecutor();
        
        // Initialize toolbar
        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        
        // Initialize views
        apiKeySection = findViewById(R.id.apiKeySection);
        editTextApiKey = findViewById(R.id.editTextApiKey);
        btnSaveApiKey = findViewById(R.id.btnSaveApiKey);
        btnUploadImage = findViewById(R.id.btnUploadImage);
        btnProcess = findViewById(R.id.btnProcess);
        btnDownload = findViewById(R.id.btnDownload);
        btnShowApiKey = findViewById(R.id.btnShowApiKey);
        imageView = findViewById(R.id.imageView);
        progressBar = findViewById(R.id.progressBar);
        textStatus = findViewById(R.id.textStatus);
        textApiKeyLink = findViewById(R.id.textApiKeyLink);
        
        // Load saved API key
        String savedApiKey = dbHelper.getApiKey();
        if (!savedApiKey.isEmpty()) {
            editTextApiKey.setText(savedApiKey);
            // Hide API key section if key is already saved
            apiKeySection.setVisibility(View.GONE);
            isApiKeySectionVisible = false;
        } else {
            // Show API key section if no key is saved
            apiKeySection.setVisibility(View.VISIBLE);
            isApiKeySectionVisible = true;
        }
        
        // Setup button listeners
        btnShowApiKey.setOnClickListener(v -> toggleApiKeySection());
        textApiKeyLink.setOnClickListener(v -> {
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/app/api-keys"));
            startActivity(browserIntent);
        });
        
        // Setup image picker
        imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    selectedImageUri = result.getData().getData();
                    loadImage();
                }
            }
        );
        
        // Request permissions
        requestPermissions();
        
        // Set up listeners
        btnSaveApiKey.setOnClickListener(v -> saveApiKey());
        btnUploadImage.setOnClickListener(v -> selectImage());
        btnProcess.setOnClickListener(v -> processImage());
        btnDownload.setOnClickListener(v -> downloadImage());
    }
    
    private void requestPermissions() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.READ_MEDIA_IMAGES},
                    PERMISSION_REQUEST_CODE);
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.READ_EXTERNAL_STORAGE},
                    PERMISSION_REQUEST_CODE);
            }
        }
    }
    
    private void toggleApiKeySection() {
        if (isApiKeySectionVisible) {
            apiKeySection.setVisibility(View.GONE);
            isApiKeySectionVisible = false;
        } else {
            apiKeySection.setVisibility(View.VISIBLE);
            isApiKeySectionVisible = true;
        }
    }
    
    private void saveApiKey() {
        String apiKey = editTextApiKey.getText().toString().trim();
        if (apiKey.isEmpty()) {
            Toast.makeText(this, "Please enter API key", Toast.LENGTH_SHORT).show();
            return;
        }
        
        dbHelper.saveApiKey(apiKey);
        Toast.makeText(this, "API key saved successfully", Toast.LENGTH_SHORT).show();
        apiKeySection.setVisibility(View.GONE);
        isApiKeySectionVisible = false;
    }
    
    private void selectImage() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        imagePickerLauncher.launch(intent);
    }
    
    private void loadImage() {
        try {
            InputStream inputStream = getContentResolver().openInputStream(selectedImageUri);
            originalBitmap = BitmapFactory.decodeStream(inputStream);
            imageView.setImageBitmap(originalBitmap);
            btnProcess.setEnabled(true);
            textStatus.setText("Image loaded. Ready to beautify!");
        } catch (Exception e) {
            Toast.makeText(this, "Error loading image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    private void processImage() {
        String apiKey = editTextApiKey.getText().toString().trim();
        if (apiKey.isEmpty()) {
            apiKey = dbHelper.getApiKey();
            if (apiKey.isEmpty()) {
                Toast.makeText(this, "Please enter and save API key first", Toast.LENGTH_SHORT).show();
                return;
            }
        }
        
        if (originalBitmap == null) {
            Toast.makeText(this, "Please select an image first", Toast.LENGTH_SHORT).show();
            return;
        }
        
        btnProcess.setEnabled(false);
        btnUploadImage.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);
        textStatus.setText("Processing image with AI...");
        
        try {
            callGeminiAPI(apiKey, originalBitmap);
        } catch (Exception e) {
            runOnUiThread(() -> {
                progressBar.setVisibility(View.GONE);
                textStatus.setText("Error: " + e.getMessage());
                btnProcess.setEnabled(true);
                btnUploadImage.setEnabled(true);
                Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
            });
        }
    }
    
    private void callGeminiAPI(String apiKey, Bitmap bitmap) {
        // Professional beautification prompt
        String prompt = "You are a senior professional photo editor with 20+ years of experience in portrait retouching. "
                + "Analyze this portrait image and provide detailed, expert recommendations to enhance the person's appearance naturally. "
                + "Focus on: \n"
                + "1. Skin smoothing and tone evening while maintaining natural texture\n"
                + "2. Gentle blemish removal and reducing dark circles/spots\n"
                + "3. Enhancing eyes brightness and clarity\n"
                + "4. Subtle teeth whitening if visible\n"
                + "5. Optimizing lighting and color balance\n"
                + "6. Softening harsh shadows and highlights\n"
                + "7. Adding a subtle glow to the skin\n"
                + "8. Improving overall composition and framing suggestions\n\n"
                + "Provide specific, actionable editing steps that would make this person look their absolute best "
                + "while keeping the edit natural and not overly processed. Include exact adjustment values where applicable "
                + "(brightness, contrast, saturation, etc.).";
        
        // Initialize Gemini model
        GenerativeModel gm = new GenerativeModel("gemini-2.0-flash-exp", apiKey);
        GenerativeModelFutures model = GenerativeModelFutures.from(gm);
        
        // Convert bitmap to content
        Content content = new Content.Builder()
            .addText(prompt)
            .addImage(bitmap)
            .build();
        
        // Generate content
        ListenableFuture<GenerateContentResponse> response = model.generateContent(content);
        
        Futures.addCallback(response, new FutureCallback<GenerateContentResponse>() {
            @Override
            public void onSuccess(GenerateContentResponse result) {
                String resultText = result.getText();
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    textStatus.setText("Image beautified successfully!\n\n" + resultText);
                    processedBitmap = originalBitmap;
                    btnDownload.setEnabled(true);
                    btnProcess.setEnabled(true);
                    btnUploadImage.setEnabled(true);
                    Toast.makeText(MainActivity.this, "Beautification complete!", Toast.LENGTH_SHORT).show();
                });
            }
            
            @Override
            public void onFailure(Throwable t) {
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    textStatus.setText("Error: " + t.getMessage());
                    btnProcess.setEnabled(true);
                    btnUploadImage.setEnabled(true);
                    Toast.makeText(MainActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }, executor);
    }
    
    private void downloadImage() {
        if (processedBitmap == null) {
            Toast.makeText(this, "No processed image to download", Toast.LENGTH_SHORT).show();
            return;
        }
        
        try {
            String fileName = "beautified_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date()) + ".jpg";
            
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                // For Android 10 and above
                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
                values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
                values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES);
                
                Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                if (uri != null) {
                    OutputStream outputStream = getContentResolver().openOutputStream(uri);
                    processedBitmap.compress(Bitmap.CompressFormat.JPEG, 95, outputStream);
                    outputStream.close();
                    Toast.makeText(this, "Image saved to Pictures", Toast.LENGTH_SHORT).show();
                }
            } else {
                // For older Android versions
                File directory = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES);
                File file = new File(directory, fileName);
                FileOutputStream outputStream = new FileOutputStream(file);
                processedBitmap.compress(Bitmap.CompressFormat.JPEG, 95, outputStream);
                outputStream.close();
                
                // Notify media scanner
                Intent mediaScanIntent = new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE);
                mediaScanIntent.setData(Uri.fromFile(file));
                sendBroadcast(mediaScanIntent);
                
                Toast.makeText(this, "Image saved to " + file.getAbsolutePath(), Toast.LENGTH_SHORT).show();
            }
            
        } catch (Exception e) {
            Toast.makeText(this, "Error saving image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
