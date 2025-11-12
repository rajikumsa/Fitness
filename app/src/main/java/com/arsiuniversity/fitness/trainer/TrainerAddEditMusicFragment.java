package com.arsiuniversity.fitness.trainer;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.Music;
import com.arsiuniversity.fitness.utils.CloudinaryHelper;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class TrainerAddEditMusicFragment extends Fragment {

    private static final int PICK_AUDIO_REQUEST = 1001;
    private static final int PICK_IMAGE_REQUEST = 1002;

    private TextView titleTextView;
    private TextInputEditText titleEditText, artistEditText, durationEditText;
    private RadioGroup energyLevelRadioGroup;
    private RadioButton lowEnergyRadioButton, mediumEnergyRadioButton, highEnergyRadioButton;
    private Button uploadAudioButton, uploadImageButton, saveButton, cancelButton;
    private ProgressBar uploadProgressBar;
    private CheckBox saveToUserHomeCheckBox;
    private TextView audioFileNameTextView, imageFileNameTextView;
    
    private FirebaseFirestore db;
    private Music existingMusic;
    private boolean isEditMode = false;
    
    private Uri selectedAudioUri = null;
    private Uri selectedImageUri = null;
    private String audioUrl = "";
    private String imageUrl = "";
    private String audioPublicId = "";
    private String imagePublicId = "";
    private boolean isAudioUploaded = false;
    private boolean isImageUploaded = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, 
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_admin_add_edit_music, container, false);
        
        // Set up the action bar
        if (getActivity() instanceof AppCompatActivity) {
            ActionBar actionBar = ((AppCompatActivity) getActivity()).getSupportActionBar();
            if (actionBar != null) {
                actionBar.setDisplayHomeAsUpEnabled(true);
            }
        }
        
        // Initialize Firebase
        db = FirebaseFirestore.getInstance();
        
        // Initialize views
        titleTextView = view.findViewById(R.id.titleTextView);
        titleEditText = view.findViewById(R.id.musicTitleEditText);
        artistEditText = view.findViewById(R.id.musicArtistEditText);
        durationEditText = view.findViewById(R.id.musicDurationEditText);
        
        // Set hint for duration to indicate minutes
        if (durationEditText != null) {
            durationEditText.setHint("Duration (minutes)");
        }
        
        energyLevelRadioGroup = view.findViewById(R.id.energyLevelRadioGroup);
        lowEnergyRadioButton = view.findViewById(R.id.lowEnergyRadioButton);
        mediumEnergyRadioButton = view.findViewById(R.id.mediumEnergyRadioButton);
        highEnergyRadioButton = view.findViewById(R.id.highEnergyRadioButton);
        uploadAudioButton = view.findViewById(R.id.uploadAudioButton);
        uploadImageButton = view.findViewById(R.id.uploadImageButton);
        saveButton = view.findViewById(R.id.saveButton);
        cancelButton = view.findViewById(R.id.cancelButton);
        uploadProgressBar = view.findViewById(R.id.uploadProgressBar);
        saveToUserHomeCheckBox = view.findViewById(R.id.saveToUserHomeCheckBox);
        audioFileNameTextView = view.findViewById(R.id.audioFileNameTextView);
        imageFileNameTextView = view.findViewById(R.id.imageFileNameTextView);
        
        // Set up upload buttons
        uploadAudioButton.setOnClickListener(v -> selectAudioFile());
        uploadImageButton.setOnClickListener(v -> selectImageFile());
        
        // Check if we're in edit mode
        if (getArguments() != null && getArguments().containsKey("music")) {
            isEditMode = true;
            existingMusic = (Music) getArguments().getSerializable("music");
            setupEditMode();
        }
        
        // Set up action bar title based on mode
        updateActionBarTitle();
        
        // Set up button click listeners
        saveButton.setOnClickListener(v -> saveMusic());
        cancelButton.setOnClickListener(v -> navigateBack());
        
        // Enable options menu
        setHasOptionsMenu(true);
        
        return view;
    }
    
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            navigateBack();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
    
    private void selectAudioFile() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("audio/*");
        startActivityForResult(Intent.createChooser(intent, "Select Audio File"), PICK_AUDIO_REQUEST);
    }
    
    private void selectImageFile() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(Intent.createChooser(intent, "Select Cover Image"), PICK_IMAGE_REQUEST);
    }
    
    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        
        if (resultCode == Activity.RESULT_OK && data != null) {
            if (requestCode == PICK_AUDIO_REQUEST) {
                selectedAudioUri = data.getData();
                if (selectedAudioUri != null) {
                    String fileName = getFileNameFromUri(selectedAudioUri);
                    audioFileNameTextView.setText(fileName);
                    audioFileNameTextView.setVisibility(View.VISIBLE);
                    isAudioUploaded = false;
                    uploadAudio();
                }
            } else if (requestCode == PICK_IMAGE_REQUEST) {
                selectedImageUri = data.getData();
                if (selectedImageUri != null) {
                    String fileName = getFileNameFromUri(selectedImageUri);
                    imageFileNameTextView.setText(fileName);
                    imageFileNameTextView.setVisibility(View.VISIBLE);
                    isImageUploaded = false;
                    uploadImage();
                }
            }
        }
    }
    
    private String getFileNameFromUri(Uri uri) {
        String result = null;
        if (uri.getScheme().equals("content")) {
            try {
                String[] projection = {MediaStore.MediaColumns.DISPLAY_NAME};
                if (getContext() != null && getContext().getContentResolver() != null) {
                    android.database.Cursor cursor = getContext().getContentResolver().query(uri, projection, null, null, null);
                    if (cursor != null) {
                        if (cursor.moveToFirst()) {
                            int columnIndex = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME);
                            if (columnIndex != -1) {
                                result = cursor.getString(columnIndex);
                            }
                        }
                        cursor.close();
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        if (result == null) {
            result = uri.getLastPathSegment();
        }
        return result != null ? result : "Selected File";
    }
    
    private void uploadAudio() {
        if (selectedAudioUri == null || getContext() == null) return;
        
        uploadProgressBar.setVisibility(View.VISIBLE);
        uploadAudioButton.setEnabled(false);
        
        try {
            // Make sure CloudinaryHelper is initialized
            CloudinaryHelper.initialize(requireContext());
            
            // Use the singleton instance and the new method signature
            CloudinaryHelper.getInstance().uploadAudio(selectedAudioUri, "music", new CloudinaryHelper.UploadListener() {
                @Override
                public void onSuccess(String publicId, String url, Map<String, Object> metadata) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            audioUrl = url;
                            audioPublicId = publicId;
                            isAudioUploaded = true;
                            uploadProgressBar.setVisibility(View.GONE);
                            uploadAudioButton.setEnabled(true);
                            uploadAudioButton.setText(R.string.audio_uploaded);
                            Toast.makeText(getContext(), "Audio uploaded successfully", Toast.LENGTH_SHORT).show();
                        });
                    }
                }
                
                @Override
                public void onFailure(String error) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            uploadProgressBar.setVisibility(View.GONE);
                            uploadAudioButton.setEnabled(true);
                            Toast.makeText(getContext(), "Audio upload failed: " + error, Toast.LENGTH_SHORT).show();
                        });
                    }
                }
                
                @Override
                public void onProgress(int progress) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            uploadProgressBar.setProgress(progress);
                        });
                    }
                }
            });
        } catch (Exception e) {
            Log.e("TrainerAddEditMusic", "Error uploading audio: " + e.getMessage());
            Toast.makeText(getContext(), "Error uploading audio: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            uploadProgressBar.setVisibility(View.GONE);
            uploadAudioButton.setEnabled(true);
        }
    }
    
    private void uploadImage() {
        if (selectedImageUri == null || getContext() == null) return;
        
        uploadProgressBar.setVisibility(View.VISIBLE);
        uploadImageButton.setEnabled(false);
        
        try {
            // Make sure CloudinaryHelper is initialized
            CloudinaryHelper.initialize(requireContext());
            
            // Use the singleton instance and the new method signature
            CloudinaryHelper.getInstance().uploadImage(selectedImageUri, "music_covers", new CloudinaryHelper.UploadListener() {
                @Override
                public void onSuccess(String publicId, String url, Map<String, Object> metadata) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            imageUrl = url;
                            imagePublicId = publicId;
                            isImageUploaded = true;
                            uploadProgressBar.setVisibility(View.GONE);
                            uploadImageButton.setEnabled(true);
                            uploadImageButton.setText(R.string.image_uploaded);
                            Toast.makeText(getContext(), "Image uploaded successfully", Toast.LENGTH_SHORT).show();
                        });
                    }
                }
                
                @Override
                public void onFailure(String error) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            uploadProgressBar.setVisibility(View.GONE);
                            uploadImageButton.setEnabled(true);
                            Toast.makeText(getContext(), "Image upload failed: " + error, Toast.LENGTH_SHORT).show();
                        });
                    }
                }
                
                @Override
                public void onProgress(int progress) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            uploadProgressBar.setProgress(progress);
                        });
                    }
                }
            });
        } catch (Exception e) {
            Log.e("TrainerAddEditMusic", "Error uploading image: " + e.getMessage());
            Toast.makeText(getContext(), "Error uploading image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            uploadProgressBar.setVisibility(View.GONE);
            uploadImageButton.setEnabled(true);
        }
    }
    
    private void setupEditMode() {
        if (existingMusic == null) return;
        
        // Fill in existing data
        titleEditText.setText(existingMusic.getTitle());
        artistEditText.setText(existingMusic.getArtist());
        
        // Convert duration from seconds to minutes for display
        long durationInMinutes = existingMusic.getDuration() / 60;
        durationEditText.setText(String.valueOf(durationInMinutes));
        
        // Set energy level
        switch (existingMusic.getEnergyLevel()) {
            case LOW:
                lowEnergyRadioButton.setChecked(true);
                break;
            case MEDIUM:
                mediumEnergyRadioButton.setChecked(true);
                break;
            case HIGH:
                highEnergyRadioButton.setChecked(true);
                break;
        }
        
        // Set URLs
        audioUrl = existingMusic.getUrl();
        imageUrl = existingMusic.getImageUrl();
        
        // Set public IDs if available
        audioPublicId = existingMusic.getCloudinaryPublicId() != null ? 
                existingMusic.getCloudinaryPublicId() : "";
        
        // Mark as uploaded if we have URLs
        isAudioUploaded = audioUrl != null && !audioUrl.isEmpty();
        isImageUploaded = imageUrl != null && !imageUrl.isEmpty();
        
        // Update button text
        if (isAudioUploaded) {
            uploadAudioButton.setText(R.string.audio_uploaded);
            audioFileNameTextView.setText("Current audio file");
            audioFileNameTextView.setVisibility(View.VISIBLE);
        }
        
        if (isImageUploaded) {
            uploadImageButton.setText(R.string.image_uploaded);
            imageFileNameTextView.setText("Current cover image");
            imageFileNameTextView.setVisibility(View.VISIBLE);
        }
        
        // Set checkbox
        saveToUserHomeCheckBox.setChecked(existingMusic.isInUserHome());
    }
    
    private void updateActionBarTitle() {
        if (getActivity() instanceof AppCompatActivity) {
            ActionBar actionBar = ((AppCompatActivity) getActivity()).getSupportActionBar();
            if (actionBar != null) {
                actionBar.setTitle(isEditMode ? "Edit Music" : "Add New Music");
            }
        }
    }
    
    private void saveMusic() {
        // Validate inputs
        if (!validateFields()) {
            return;
        }
        
        // Get values
        String title = titleEditText.getText().toString().trim();
        String artist = artistEditText.getText().toString().trim();
        
        // Get duration in minutes and convert to seconds for storage
        long durationMinutes;
        try {
            durationMinutes = Long.parseLong(durationEditText.getText().toString().trim());
        } catch (NumberFormatException e) {
            durationMinutes = 0;
        }
        // Convert minutes to seconds
        long durationSeconds = durationMinutes * 60;
        
        // Get selected energy level
        Music.EnergyLevel energyLevel;
        int selectedId = energyLevelRadioGroup.getCheckedRadioButtonId();
        if (selectedId == R.id.lowEnergyRadioButton) {
            energyLevel = Music.EnergyLevel.LOW;
        } else if (selectedId == R.id.mediumEnergyRadioButton) {
            energyLevel = Music.EnergyLevel.MEDIUM;
        } else {
            energyLevel = Music.EnergyLevel.HIGH;
        }
        
        // Check if audio is uploaded
        if (!isAudioUploaded) {
            Toast.makeText(getContext(), "Please upload an audio file", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Prepare data for Firestore
        Map<String, Object> musicData = new HashMap<>();
        musicData.put("title", title);
        musicData.put("artist", artist);
        musicData.put("url", audioUrl);
        musicData.put("imageUrl", imageUrl);
        musicData.put("energyLevel", energyLevel.name());
        musicData.put("duration", durationSeconds);
        musicData.put("inUserHome", saveToUserHomeCheckBox.isChecked());
        musicData.put("cloudinaryPublicId", audioPublicId);
        
        // Save to Firestore
        if (isEditMode) {
            updateMusicInDatabase(musicData);
        } else {
            addMusicToDatabase(musicData);
        }
    }
    
    private boolean validateFields() {
        boolean isValid = true;
        
        if (titleEditText.getText().toString().trim().isEmpty()) {
            titleEditText.setError("Title is required");
            isValid = false;
        }
        
        if (artistEditText.getText().toString().trim().isEmpty()) {
            artistEditText.setError("Artist is required");
            isValid = false;
        }
        
        String durationStr = durationEditText.getText().toString().trim();
        if (durationStr.isEmpty()) {
            durationEditText.setError("Duration in minutes is required");
            isValid = false;
        } else {
            try {
                int duration = Integer.parseInt(durationStr);
                if (duration <= 0) {
                    durationEditText.setError("Duration must be greater than 0");
                    isValid = false;
                }
            } catch (NumberFormatException e) {
                durationEditText.setError("Please enter a valid number");
                isValid = false;
            }
        }
        
        if (energyLevelRadioGroup.getCheckedRadioButtonId() == -1) {
            Toast.makeText(getContext(), "Please select an energy level", Toast.LENGTH_SHORT).show();
            isValid = false;
        }
        
        return isValid;
    }
    
    private void addMusicToDatabase(Map<String, Object> musicData) {
        db.collection("music")
            .add(musicData)
            .addOnSuccessListener(documentReference -> {
                Toast.makeText(getContext(), "Music added successfully", Toast.LENGTH_SHORT).show();
                navigateBack();
            })
            .addOnFailureListener(e -> {
                Toast.makeText(getContext(), "Error adding music: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
    }
    
    private void updateMusicInDatabase(Map<String, Object> musicData) {
        db.collection("music")
            .document(existingMusic.getId())
            .update(musicData)
            .addOnSuccessListener(aVoid -> {
                Toast.makeText(getContext(), "Music updated successfully", Toast.LENGTH_SHORT).show();
                navigateBack();
            })
            .addOnFailureListener(e -> {
                Toast.makeText(getContext(), "Error updating music: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
    }
    
    private void navigateBack() {
        if (getActivity() != null) {
            getActivity().getSupportFragmentManager().popBackStack();
        }
    }
} 