package com.arsiuniversity.fitness.utils;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@SuppressWarnings("unchecked")
public class CloudinaryHelper {
    private static final String TAG = "CloudinaryHelper";
    private static final String CLOUD_NAME = "dvpchfblc";
    private static final String API_KEY = "576874278892625";
    private static final String API_SECRET = "xKCeyxOnXun-dg6X0K28M_Hl4Bs";
    
    private static boolean isInitialized = false;
    private static CloudinaryHelper instance;
    private Context appContext;
    
    public interface UploadListener {
        void onSuccess(String publicId, String url, Map<String, Object> metadata);
        void onFailure(String error);
        void onProgress(int progress);
    }
    
    public interface UploadCallback {
        void onSuccess(String url);
        void onFailure(String error);
        void onProgress(int progress);
    }
    
    // Constructor for singleton and direct usage
    public CloudinaryHelper(Context context) {
        this.appContext = context.getApplicationContext();
        init(appContext);
    }
    
    /**
     * Get the singleton instance
     */
    public static synchronized CloudinaryHelper getInstance() {
        if (instance == null) {
            throw new IllegalStateException("CloudinaryHelper not initialized. Call initialize() first.");
        }
        return instance;
    }
    
    /**
     * Initialize the CloudinaryHelper singleton
     */
    public static synchronized void initialize(Context context) {
        if (instance == null) {
            instance = new CloudinaryHelper(context);
        }
    }
    
    /**
     * Initialize Cloudinary with configuration
     */
    private static void init(Context context) {
        if (isInitialized) {
            return;
        }
        
        try {
            Map<String, String> config = new HashMap<>();
            config.put("cloud_name", CLOUD_NAME);
            config.put("api_key", API_KEY);
            config.put("api_secret", API_SECRET);
            config.put("secure", "true");
            
            MediaManager.init(context, config);
            isInitialized = true;
            Log.d(TAG, "Cloudinary initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize Cloudinary: " + e.getMessage());
        }
    }
    
    /**
     * Upload an image to Cloudinary from URI
     */
    public String uploadImage(Uri imageUri, String folder, final UploadListener listener) {
        if (!isInitialized) {
            listener.onFailure("CloudinaryHelper not initialized");
            return null;
        }
        
        // Create a request ID for tracking
        final String requestId = MediaManager.get().upload(imageUri)
            .option("folder", folder)
            .option("resource_type", "image")
            .callback(new com.cloudinary.android.callback.UploadCallback() {
                @Override
                public void onStart(String requestId) {
                    // Upload started
                    Log.d(TAG, "Image upload started");
                }

                @Override
                public void onProgress(String requestId, long bytes, long totalBytes) {
                    // Calculate upload progress
                    int progress = (int) ((bytes * 100) / totalBytes);
                    listener.onProgress(progress);
                }

                @Override
                public void onSuccess(String requestId, Map resultData) {
                    // Upload completed successfully
                    String publicId = (String) resultData.get("public_id");
                    String url = (String) resultData.get("secure_url");
                    
                    Log.d(TAG, "Image upload successful: " + url);
                    Map<String, Object> typedResultData = (Map<String, Object>) resultData;
                    listener.onSuccess(publicId, url, typedResultData);
                }

                @Override
                public void onError(String requestId, ErrorInfo error) {
                    // Handle error
                    Log.e(TAG, "Image upload error: " + error.getDescription());
                    listener.onFailure(error.getDescription());
                }

                @Override
                public void onReschedule(String requestId, ErrorInfo error) {
                    // Handle reschedule
                    Log.d(TAG, "Image upload rescheduled: " + error.getDescription());
                }
            })
            .dispatch();
            
        return requestId;
    }
    
    /**
     * Upload an image to Cloudinary from InputStream
     */
    public void uploadImage(InputStream inputStream, String publicId, final UploadCallback callback) {
        if (!isInitialized) {
            callback.onFailure("CloudinaryHelper not initialized");
            return;
        }
        
        // Create a temporary file from the input stream
        final File[] tempFileHolder = new File[1];
        try {
            tempFileHolder[0] = createTempFileFromInputStream(inputStream, "img_" + UUID.randomUUID().toString(), ".jpg");
            
            // Create a request ID for tracking
            MediaManager.get().upload(Uri.fromFile(tempFileHolder[0]))
                .option("folder", "fitness_app_images")
                .option("resource_type", "image")
                .option("public_id", publicId)
                .option("overwrite", true)
                .callback(new com.cloudinary.android.callback.UploadCallback() {
                    @Override
                    public void onStart(String requestId) {
                        Log.d(TAG, "Image upload started");
                    }

                    @Override
                    public void onProgress(String requestId, long bytes, long totalBytes) {
                        int progress = (int) ((bytes * 100) / totalBytes);
                        callback.onProgress(progress);
                    }

                    @Override
                    public void onSuccess(String requestId, Map resultData) {
                        String url = (String) resultData.get("secure_url");
                        Log.d(TAG, "Image upload successful: " + url);
                        callback.onSuccess(url);
                        
                        // Clean up the temp file
                        if (tempFileHolder[0] != null && tempFileHolder[0].exists()) {
                            tempFileHolder[0].delete();
                        }
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        Log.e(TAG, "Image upload error: " + error.getDescription());
                        callback.onFailure(error.getDescription());
                        
                        // Clean up the temp file
                        if (tempFileHolder[0] != null && tempFileHolder[0].exists()) {
                            tempFileHolder[0].delete();
                        }
                    }

                    @Override
                    public void onReschedule(String requestId, ErrorInfo error) {
                        Log.d(TAG, "Image upload rescheduled: " + error.getDescription());
                    }
                })
                .dispatch();
        } catch (IOException e) {
            Log.e(TAG, "Error creating temp file: " + e.getMessage());
            callback.onFailure("Error preparing file for upload: " + e.getMessage());
        }
    }
    
    /**
     * Upload a video to Cloudinary from URI
     */
    public String uploadVideo(Uri videoUri, String folder, final UploadListener listener) {
        if (!isInitialized) {
            listener.onFailure("CloudinaryHelper not initialized");
            return null;
        }
        
        // Create a request ID for tracking
        final String requestId = MediaManager.get().upload(videoUri)
            .option("folder", folder)
            .option("resource_type", "video")
            .callback(new com.cloudinary.android.callback.UploadCallback() {
                @Override
                public void onStart(String requestId) {
                    // Upload started
                    Log.d(TAG, "Video upload started");
                }

                @Override
                public void onProgress(String requestId, long bytes, long totalBytes) {
                    // Calculate upload progress
                    int progress = (int) ((bytes * 100) / totalBytes);
                    listener.onProgress(progress);
                }

                @Override
                public void onSuccess(String requestId, Map resultData) {
                    // Upload completed successfully
                    String publicId = (String) resultData.get("public_id");
                    String url = (String) resultData.get("secure_url");
                    
                    Log.d(TAG, "Video upload successful: " + url);
                    Map<String, Object> typedResultData = (Map<String, Object>) resultData;
                    listener.onSuccess(publicId, url, typedResultData);
                }

                @Override
                public void onError(String requestId, ErrorInfo error) {
                    // Handle error
                    Log.e(TAG, "Video upload error: " + error.getDescription());
                    listener.onFailure(error.getDescription());
                }

                @Override
                public void onReschedule(String requestId, ErrorInfo error) {
                    // Handle reschedule
                    Log.d(TAG, "Video upload rescheduled: " + error.getDescription());
                }
            })
            .dispatch();
            
        return requestId;
    }
    
    /**
     * Upload a video to Cloudinary from InputStream
     */
    public void uploadVideo(InputStream inputStream, String publicId, final UploadCallback callback) {
        if (!isInitialized) {
            callback.onFailure("CloudinaryHelper not initialized");
            return;
        }
        
        // Create a temporary file from the input stream
        final File[] tempFileHolder = new File[1];
        try {
            tempFileHolder[0] = createTempFileFromInputStream(inputStream, "vid_" + UUID.randomUUID().toString(), ".mp4");
            
            // Create a request ID for tracking
            MediaManager.get().upload(Uri.fromFile(tempFileHolder[0]))
                .option("folder", "fitness_app_videos")
                .option("resource_type", "video")
                .option("public_id", publicId)
                .option("overwrite", true)
                .callback(new com.cloudinary.android.callback.UploadCallback() {
                    @Override
                    public void onStart(String requestId) {
                        Log.d(TAG, "Video upload started");
                    }

                    @Override
                    public void onProgress(String requestId, long bytes, long totalBytes) {
                        int progress = (int) ((bytes * 100) / totalBytes);
                        callback.onProgress(progress);
                    }

                    @Override
                    public void onSuccess(String requestId, Map resultData) {
                        String url = (String) resultData.get("secure_url");
                        Log.d(TAG, "Video upload successful: " + url);
                        callback.onSuccess(url);
                        
                        // Clean up the temp file
                        if (tempFileHolder[0] != null && tempFileHolder[0].exists()) {
                            tempFileHolder[0].delete();
                        }
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        Log.e(TAG, "Video upload error: " + error.getDescription());
                        callback.onFailure(error.getDescription());
                        
                        // Clean up the temp file
                        if (tempFileHolder[0] != null && tempFileHolder[0].exists()) {
                            tempFileHolder[0].delete();
                        }
                    }

                    @Override
                    public void onReschedule(String requestId, ErrorInfo error) {
                        Log.d(TAG, "Video upload rescheduled: " + error.getDescription());
                    }
                })
                .dispatch();
        } catch (IOException e) {
            Log.e(TAG, "Error creating temp file: " + e.getMessage());
            callback.onFailure("Error preparing file for upload: " + e.getMessage());
        }
    }
    
    /**
     * Upload an audio file to Cloudinary
     */
    public String uploadAudio(Uri audioUri, String folder, final UploadListener listener) {
        if (!isInitialized) {
            listener.onFailure("CloudinaryHelper not initialized");
            return null;
        }
        
        // Create a request ID for tracking
        final String requestId = MediaManager.get().upload(audioUri)
            .option("folder", folder)
            .option("resource_type", "auto") // auto will detect audio files
            .option("audio_codec", "aac") // use AAC for better compatibility
            .callback(new com.cloudinary.android.callback.UploadCallback() {
                @Override
                public void onStart(String requestId) {
                    // Upload started
                    Log.d(TAG, "Audio upload started");
                }

                @Override
                public void onProgress(String requestId, long bytes, long totalBytes) {
                    // Calculate upload progress
                    int progress = (int) ((bytes * 100) / totalBytes);
                    listener.onProgress(progress);
                }

                @Override
                public void onSuccess(String requestId, Map resultData) {
                    // Upload completed successfully
                    String publicId = (String) resultData.get("public_id");
                    String url = (String) resultData.get("secure_url");
                    
                    Log.d(TAG, "Audio upload successful: " + url);
                    Map<String, Object> typedResultData = (Map<String, Object>) resultData;
                    listener.onSuccess(publicId, url, typedResultData);
                }

                @Override
                public void onError(String requestId, ErrorInfo error) {
                    // Handle error
                    Log.e(TAG, "Audio upload error: " + error.getDescription());
                    listener.onFailure(error.getDescription());
                }

                @Override
                public void onReschedule(String requestId, ErrorInfo error) {
                    // Handle reschedule
                    Log.d(TAG, "Audio upload rescheduled: " + error.getDescription());
                }
            })
            .dispatch();
            
        return requestId;
    }
    
    /**
     * Cancel an ongoing upload
     */
    public void cancelUpload(String requestId) {
        MediaManager.get().cancelRequest(requestId);
        Log.d(TAG, "Upload canceled: " + requestId);
    }
    
    /**
     * Create a temporary file from an input stream
     */
    private File createTempFileFromInputStream(InputStream inputStream, String fileName, String suffix) throws IOException {
        File tempFile = File.createTempFile(fileName, suffix, appContext.getCacheDir());
        tempFile.deleteOnExit();
        
        FileOutputStream out = new FileOutputStream(tempFile);
        byte[] buffer = new byte[4096];
        int bytesRead;
        
        try {
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }
        } finally {
            try {
                out.close();
                inputStream.close();
            } catch (IOException e) {
                Log.e(TAG, "Error closing streams: " + e.getMessage());
            }
        }
        
        return tempFile;
    }

    /**
     * Upload an image to Cloudinary specifically for nutrition images
     * This simplified method is used by the nutrition management fragment
     */
    public void uploadImage(Uri imageUri, final OnImageUploadListener listener) {
        if (!isInitialized) {
            listener.onFailure("CloudinaryHelper not initialized");
            return;
        }
        
        // Generate a unique public ID
        String publicId = "nutrition_" + UUID.randomUUID().toString();
        
        // Create a request ID for tracking
        MediaManager.get().upload(imageUri)
            .option("folder", "fitness_app_nutrition")
            .option("resource_type", "image")
            .option("public_id", publicId)
            .callback(new com.cloudinary.android.callback.UploadCallback() {
                @Override
                public void onStart(String requestId) {
                    Log.d(TAG, "Nutrition image upload started");
                }

                @Override
                public void onProgress(String requestId, long bytes, long totalBytes) {
                    // Calculate upload progress
                    int progress = (int) ((bytes * 100) / totalBytes);
                    listener.onProgress(progress);
                }

                @Override
                public void onSuccess(String requestId, Map resultData) {
                    // Upload completed successfully
                    String url = (String) resultData.get("secure_url");
                    Log.d(TAG, "Nutrition image upload successful: " + url);
                    listener.onSuccess(url);
                }

                @Override
                public void onError(String requestId, ErrorInfo error) {
                    // Handle error
                    Log.e(TAG, "Nutrition image upload error: " + error.getDescription());
                    listener.onFailure(error.getDescription());
                }

                @Override
                public void onReschedule(String requestId, ErrorInfo error) {
                    // Handle reschedule
                    Log.d(TAG, "Nutrition image upload rescheduled: " + error.getDescription());
                }
            })
            .dispatch();
    }
    
    /**
     * Listener interface for nutrition image uploads
     */
    public interface OnImageUploadListener {
        void onSuccess(String imageUrl);
        void onFailure(String errorMessage);
        void onProgress(int progress);
    }
} 