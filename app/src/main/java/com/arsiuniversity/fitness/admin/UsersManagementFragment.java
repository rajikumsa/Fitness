package com.arsiuniversity.fitness.admin;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.User;
import com.arsiuniversity.fitness.utils.CloudinaryHelper;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.arsiuniversity.fitness.utils.MediaUploadHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class UsersManagementFragment extends Fragment implements UserAdapter.UserActionListener {

    private static final String TAG = "UsersManagementFragment";
    private static final int REQUEST_PICK_DOCUMENT = 101;

    private RecyclerView usersRecyclerView;
    private FloatingActionButton addUserFab;
    private EditText searchEditText;
    private UserAdapter userAdapter;
    private CircularProgressIndicator progressIndicator;

    // Firebase helper
    private FirebaseHelper firebaseHelper;
    private MediaUploadHelper mediaUploadHelper;
    private CloudinaryHelper cloudinaryHelper;

    private List<User> users;
    private List<User> filteredUsers;
    
    // Document upload related variables
    private Uri selectedDocumentUri;
    private AlertDialog currentDialog;
    private String selectedUserRole = "user";
    private View dialogView;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_users_management, container, false);
        
        // Initialize Firebase helper
        firebaseHelper = FirebaseHelper.getInstance();
        mediaUploadHelper = new MediaUploadHelper(requireContext());
        cloudinaryHelper = new CloudinaryHelper(requireContext());
        
        // Initialize views
        initializeViews(view);
        
        // Setup recycler view
        setupRecyclerView();
        
        // Load users from Firebase
        loadUsers();
        
        // Setup search functionality
        setupSearch();
        
        // Setup add user FAB
        setupAddUserFab();
        
        return view;
    }

    private void initializeViews(View view) {
        usersRecyclerView = view.findViewById(R.id.usersRecyclerView);
        addUserFab = view.findViewById(R.id.addUserFab);
        searchEditText = view.findViewById(R.id.searchEditText);
        progressIndicator = view.findViewById(R.id.usersProgressIndicator);
        
        if (progressIndicator == null) {
            // If the layout doesn't have a progress indicator, we'll need to handle that
            // This is just a fallback in case the layout file needs updating
        }
    }

    private void setupRecyclerView() {
        users = new ArrayList<>();
        filteredUsers = new ArrayList<>();
        userAdapter = new UserAdapter(filteredUsers, this);
        usersRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        usersRecyclerView.setAdapter(userAdapter);
    }

    private void loadUsers() {
        // Show loading state
        if (progressIndicator != null) {
            progressIndicator.setVisibility(View.VISIBLE);
        }
        
        // Clear existing data
        users.clear();
        filteredUsers.clear();
        userAdapter.notifyDataSetChanged();
        
        // Load users from Firebase
        firebaseHelper.getAllUsers(new FirebaseHelper.OnUsersLoadedListener() {
            @Override
            public void onUsersLoaded(List<User> userList) {
                if (isAdded() && getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        // Update the lists
                        users.addAll(userList);
                        filteredUsers.addAll(userList);
                        userAdapter.notifyDataSetChanged();
                        
                        // Hide loading indicator
                        if (progressIndicator != null) {
                            progressIndicator.setVisibility(View.GONE);
                        }
                        
                        // Show empty state if no users found
                        if (users.isEmpty()) {
                            Toast.makeText(getContext(), 
                                "No users found. Add some users to get started.", 
                                Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                if (isAdded() && getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        // Hide loading indicator
                        if (progressIndicator != null) {
                            progressIndicator.setVisibility(View.GONE);
                        }
                        
                        // Show error message
                        Toast.makeText(getContext(), 
                            "Failed to load users: " + errorMessage, 
                            Toast.LENGTH_LONG).show();
                    });
                }
            }
        });
    }

    private void setupSearch() {
        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterUsers(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void filterUsers(String query) {
        filteredUsers.clear();
        
        if (query.isEmpty()) {
            filteredUsers.addAll(users);
        } else {
            String lowercaseQuery = query.toLowerCase();
            
            for (User user : users) {
                if (user.getFullName().toLowerCase().contains(lowercaseQuery) || 
                    user.getEmail().toLowerCase().contains(lowercaseQuery)) {
                    filteredUsers.add(user);
                }
            }
        }
        
        userAdapter.notifyDataSetChanged();
    }

    private void setupAddUserFab() {
        addUserFab.setOnClickListener(v -> showUserDialog(null));
    }

    private void showUserDialog(User user) {
        // Create dialog
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        LayoutInflater inflater = requireActivity().getLayoutInflater();
        
        // Inflate and set the layout for the dialog
        dialogView = inflater.inflate(R.layout.dialog_user, null);
        builder.setView(dialogView);
        
        // Find views in dialog
        TextInputLayout nameLayout = dialogView.findViewById(R.id.nameLayout);
        TextInputLayout emailLayout = dialogView.findViewById(R.id.emailLayout);
        TextInputLayout passwordLayout = dialogView.findViewById(R.id.passwordLayout);
        RadioGroup roleRadioGroup = dialogView.findViewById(R.id.roleRadioGroup);
        MaterialButton saveButton = dialogView.findViewById(R.id.saveButton);
        MaterialButton cancelButton = dialogView.findViewById(R.id.cancelButton);
        
        // Educational documents section
        LinearLayout educationalDocsLayout = dialogView.findViewById(R.id.educationalDocsLayout);
        MaterialButton selectFileButton = dialogView.findViewById(R.id.selectFileButton);
        TextView selectedFileNameText = dialogView.findViewById(R.id.selectedFileNameText);
        ProgressBar fileUploadProgressBar = dialogView.findViewById(R.id.fileUploadProgressBar);
        
        // Reset document selection
        selectedDocumentUri = null;
        selectedFileNameText.setText("No file selected");
        
        // Role selection listener
        roleRadioGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.roleTrainer) {
                selectedUserRole = "trainer";
                educationalDocsLayout.setVisibility(View.VISIBLE);
            } else if (checkedId == R.id.roleNutritionist) {
                selectedUserRole = "nutritionist";
                educationalDocsLayout.setVisibility(View.VISIBLE);
            } else if (checkedId == R.id.roleAdmin) {
                selectedUserRole = "admin";
                educationalDocsLayout.setVisibility(View.GONE);
            } else {
                selectedUserRole = "user";
                educationalDocsLayout.setVisibility(View.GONE);
            }
        });
        
        // Setup document selection
        selectFileButton.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("*/*"); // All file types
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(Intent.createChooser(intent, "Select Document"), REQUEST_PICK_DOCUMENT);
        });
        
        // Set dialog title based on action
        if (user == null) {
            // Adding a new user
            builder.setTitle("Add New User");
            // Show password field for new users
            passwordLayout.setVisibility(View.VISIBLE);
        } else {
            // Editing an existing user
            builder.setTitle("Edit User");
            // Pre-fill fields with user data
            nameLayout.getEditText().setText(user.getFullName());
            emailLayout.getEditText().setText(user.getEmail());
            
            // Set the correct radio button based on role
            String userRole = user.getRole();
            if ("admin".equals(userRole)) {
                roleRadioGroup.check(R.id.roleAdmin);
                selectedUserRole = "admin";
            } else if ("trainer".equals(userRole)) {
                roleRadioGroup.check(R.id.roleTrainer);
                selectedUserRole = "trainer";
                educationalDocsLayout.setVisibility(View.VISIBLE);
                
                // Show existing document URL if any
                String docUrl = user.getEducationalDocUrl();
                if (docUrl != null && !docUrl.isEmpty()) {
                    selectedFileNameText.setText("Document already uploaded");
                }
            } else if ("nutritionist".equals(userRole)) {
                roleRadioGroup.check(R.id.roleNutritionist);
                selectedUserRole = "nutritionist";
                educationalDocsLayout.setVisibility(View.VISIBLE);
                
                // Show existing document URL if any
                String docUrl = user.getEducationalDocUrl();
                if (docUrl != null && !docUrl.isEmpty()) {
                    selectedFileNameText.setText("Document already uploaded");
                }
            } else {
                roleRadioGroup.check(R.id.roleUser);
                selectedUserRole = "user";
            }
            
            // Hide password field for existing users
            passwordLayout.setVisibility(View.GONE);
        }
        
        // Create and show the dialog
        currentDialog = builder.create();
        currentDialog.show();
        
        // Set up button click listeners
        saveButton.setOnClickListener(v -> {
            // Validate input
            boolean isValid = true;
            String name = nameLayout.getEditText().getText().toString().trim();
            String email = emailLayout.getEditText().getText().toString().trim();
            String password = user == null ? passwordLayout.getEditText().getText().toString().trim() : "";
            
            if (TextUtils.isEmpty(name)) {
                nameLayout.setError("Name is required");
                isValid = false;
            } else {
                nameLayout.setError(null);
            }
            
            if (TextUtils.isEmpty(email)) {
                emailLayout.setError("Email is required");
                isValid = false;
            } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                emailLayout.setError("Invalid email address");
                isValid = false;
            } else {
                emailLayout.setError(null);
            }
            
            if (user == null && TextUtils.isEmpty(password)) {
                passwordLayout.setError("Password is required for new users");
                isValid = false;
            } else if (user == null && password.length() < 6) {
                passwordLayout.setError("Password must be at least 6 characters");
                isValid = false;
            } else if (user == null) {
                passwordLayout.setError(null);
            }
            
            // Check if document is required but not selected for new trainer/nutritionist
            if (user == null && 
                (selectedUserRole.equals("trainer") || selectedUserRole.equals("nutritionist")) && 
                selectedDocumentUri == null) {
                Toast.makeText(getContext(), 
                    "Please select an educational document for verification", 
                    Toast.LENGTH_LONG).show();
                isValid = false;
            }
            
            if (isValid) {
                // Show loading indicator
                if (progressIndicator != null) {
                    progressIndicator.setVisibility(View.VISIBLE);
                }
                
                // For trainer/nutritionist with document, upload the document first
                if ((selectedUserRole.equals("trainer") || selectedUserRole.equals("nutritionist")) && 
                    selectedDocumentUri != null) {
                    
                    // Show upload progress
                    fileUploadProgressBar.setVisibility(View.VISIBLE);
                    
                    // Upload document
                    String folder = "educational_documents";
                    cloudinaryHelper.uploadImage(selectedDocumentUri, folder, new CloudinaryHelper.UploadListener() {
                        @Override
                        public void onSuccess(String publicId, String url, Map<String, Object> metadata) {
                            // Document uploaded successfully, now create or update user
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() -> {
                                    fileUploadProgressBar.setVisibility(View.GONE);
                                    
                                    if (user == null) {
                                        // Create new user with document URL
                                        createNewUser(name, email, password, selectedUserRole, url, currentDialog);
                                    } else {
                                        // Update existing user with document URL
                                        updateUser(user, name, email, selectedUserRole, url, currentDialog);
                                    }
                                });
                            }
                        }

                        @Override
                        public void onFailure(String error) {
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() -> {
                                    // Hide loading indicators
                                    fileUploadProgressBar.setVisibility(View.GONE);
                                    if (progressIndicator != null) {
                                        progressIndicator.setVisibility(View.GONE);
                                    }
                                    
                                    // Show error message
                                    Toast.makeText(getContext(), 
                                        "Failed to upload document: " + error, 
                                        Toast.LENGTH_LONG).show();
                                });
                            }
                        }

                        @Override
                        public void onProgress(int progress) {
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() -> {
                                    fileUploadProgressBar.setProgress(progress);
                                });
                            }
                        }
                    });
                } else {
                    // No document to upload or no document required
                    if (user == null) {
                        // Create new user without document URL
                        createNewUser(name, email, password, selectedUserRole, null, currentDialog);
                    } else {
                        // Determine if we should keep the existing document URL
                        String existingDocUrl = null;
                        if ((selectedUserRole.equals("trainer") || selectedUserRole.equals("nutritionist")) &&
                            user.getEducationalDocUrl() != null && !user.getEducationalDocUrl().isEmpty()) {
                            existingDocUrl = user.getEducationalDocUrl();
                        }
                        
                        // Update existing user
                        updateUser(user, name, email, selectedUserRole, existingDocUrl, currentDialog);
                    }
                }
            }
        });
        
        cancelButton.setOnClickListener(v -> currentDialog.dismiss());
    }
    
    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        
        if (requestCode == REQUEST_PICK_DOCUMENT && resultCode == Activity.RESULT_OK && data != null) {
            selectedDocumentUri = data.getData();
            
            // Update UI to show selected file
            if (dialogView != null) {
                TextView selectedFileNameText = dialogView.findViewById(R.id.selectedFileNameText);
                
                // Get file name from uri
                String fileName = "Selected file";
                try {
                    String[] filePathColumn = {MediaStore.MediaColumns.DISPLAY_NAME};
                    if (getContext() != null && selectedDocumentUri != null) {
                        getContext().getContentResolver().query(
                            selectedDocumentUri, filePathColumn, null, null, null);
                        fileName = selectedDocumentUri.getLastPathSegment();
                        if (fileName.contains("/")) {
                            fileName = fileName.substring(fileName.lastIndexOf('/') + 1);
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error getting file name: " + e.getMessage());
                }
                
                selectedFileNameText.setText("Selected: " + fileName);
            }
        }
    }
    
    private void createNewUser(String name, String email, String password, String role, String educationalDocUrl, AlertDialog dialog) {
        // Create a temporary user with a random ID (Firebase will assign real ID)
        String temporaryId = UUID.randomUUID().toString();
        
        // Create user with role and educational document URL
        User newUser = new User(temporaryId, name, email, 0, role, true);
        if (educationalDocUrl != null && !educationalDocUrl.isEmpty()) {
            newUser.setEducationalDocUrl(educationalDocUrl);
        }
        
        // Create user in Firebase Auth and Firestore
        firebaseHelper.createUser(email, password, newUser, new FirebaseHelper.OnUserActionListener() {
            @Override
            public void onSuccess() {
                if (isAdded() && getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        // Hide loading indicator
                        if (progressIndicator != null) {
                            progressIndicator.setVisibility(View.GONE);
                        }
                        
                        // Dismiss dialog
                        dialog.dismiss();
                        
                        // Show success message
                        Toast.makeText(getContext(), "User created successfully", Toast.LENGTH_SHORT).show();
                        
                        // Reload users to get the new one with its assigned ID
                        loadUsers();
                    });
                }
            }
            
            @Override
            public void onFailure(String errorMessage) {
                if (isAdded() && getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        // Hide loading indicator
                        if (progressIndicator != null) {
                            progressIndicator.setVisibility(View.GONE);
                        }
                        
                        // Show error message
                        Toast.makeText(getContext(), "Failed to create user: " + errorMessage, Toast.LENGTH_LONG).show();
                    });
                }
            }
        });
    }
    
    private void updateUser(User user, String name, String email, String role, String educationalDocUrl, AlertDialog dialog) {
        // Create updated user data
        Map<String, Object> updates = new HashMap<>();
        updates.put("fullName", name);
        updates.put("email", email);
        updates.put("role", role);
        
        // Add educational document URL if provided
        if (educationalDocUrl != null && !educationalDocUrl.isEmpty()) {
            updates.put("educationalDocUrl", educationalDocUrl);
        }
        
        // Update user in Firestore
        firebaseHelper.updateUser(user.getUserId(), updates, new FirebaseHelper.OnUserActionListener() {
            @Override
            public void onSuccess() {
                if (isAdded() && getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        // Hide loading indicator
                        if (progressIndicator != null) {
                            progressIndicator.setVisibility(View.GONE);
                        }
                        
                        // Dismiss dialog
                        dialog.dismiss();
                        
                        // Update local user object
                        user.setFullName(name);
                        user.setEmail(email);
                        user.setRole(role);
                        if (educationalDocUrl != null && !educationalDocUrl.isEmpty()) {
                            user.setEducationalDocUrl(educationalDocUrl);
                        }
                        
                        // Update adapter
                        userAdapter.notifyDataSetChanged();
                        
                        // Show success message
                        Toast.makeText(getContext(), "User updated successfully", Toast.LENGTH_SHORT).show();
                    });
                }
            }
            
            @Override
            public void onFailure(String errorMessage) {
                if (isAdded() && getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        // Hide loading indicator
                        if (progressIndicator != null) {
                            progressIndicator.setVisibility(View.GONE);
                        }
                        
                        // Show error message
                        Toast.makeText(getContext(), "Failed to update user: " + errorMessage, Toast.LENGTH_LONG).show();
                    });
                }
            }
        });
    }

    @Override
    public void onEditUser(User user) {
        showUserDialog(user);
    }

    @Override
    public void onDeleteUser(User user) {
        new AlertDialog.Builder(getContext())
                .setTitle(R.string.confirm_delete)
                .setMessage(R.string.confirm_delete_message)
                .setPositiveButton(android.R.string.yes, (dialog, which) -> {
                    // Show loading indicator
                    if (progressIndicator != null) {
                        progressIndicator.setVisibility(View.VISIBLE);
                    }
                    
                    // Delete user from Firebase
                    firebaseHelper.deleteUser(user.getUserId(), new FirebaseHelper.OnUserActionListener() {
                        @Override
                        public void onSuccess() {
                            if (isAdded() && getActivity() != null) {
                                getActivity().runOnUiThread(() -> {
                    // Remove user from the lists
                    users.remove(user);
                    filteredUsers.remove(user);
                    userAdapter.notifyDataSetChanged();
                                    
                                    // Hide loading indicator
                                    if (progressIndicator != null) {
                                        progressIndicator.setVisibility(View.GONE);
                                    }
                                    
                                    Toast.makeText(getContext(), "User deleted successfully", 
                                        Toast.LENGTH_SHORT).show();
                                });
                            }
                        }

                        @Override
                        public void onFailure(String errorMessage) {
                            if (isAdded() && getActivity() != null) {
                                getActivity().runOnUiThread(() -> {
                                    // Hide loading indicator
                                    if (progressIndicator != null) {
                                        progressIndicator.setVisibility(View.GONE);
                                    }
                                    
                                    Toast.makeText(getContext(), 
                                        "Failed to delete user: " + errorMessage, 
                                        Toast.LENGTH_LONG).show();
                                });
                            }
                        }
                    });
                })
                .setNegativeButton(android.R.string.no, null)
                .setIcon(android.R.drawable.ic_dialog_alert)
                .show();
    }
} 