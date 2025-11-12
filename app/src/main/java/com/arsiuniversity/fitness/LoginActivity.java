package com.arsiuniversity.fitness;

import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.widget.Toolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.arsiuniversity.fitness.base.BaseActivity;
import com.arsiuniversity.fitness.dialogs.LanguageSelectionDialog;
import com.arsiuniversity.fitness.model.User;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.arsiuniversity.fitness.utils.LocaleHelper;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import android.widget.PopupMenu;

import java.util.Locale;

public class LoginActivity extends BaseActivity {
    private static final String TAG = "LoginActivity";
    private static final int ADMIN_TRIGGER_CLICKS = 5;

    private TextInputLayout emailLayout, passwordLayout;
    private TextInputEditText emailInput, passwordInput;
    private MaterialButton loginButton, registerLinkButton, firebaseAdminButton, forgotPasswordButton;
    
    // Admin email constant - the email that should be directed to admin page
    private static final String ADMIN_EMAIL = "rajakumsa38@gmail.com";
    private static final String ADMIN_PASSWORD = "Raji@0954fan"; 

    private int adminTriggerCounter = 0;

    // Firebase helper
    private FirebaseHelper firebaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        
        // Initialize Firebase helper
        firebaseHelper = FirebaseHelper.getInstance();

        // Setup ActionBar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.login_title);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // Initialize views
        initializeViews();
        setupLoginButton();
        setupRegisterLinkButton();
        setupFirebaseAdminButton();
        setupForgotPasswordButton();
    }

    private void initializeViews() {
        emailLayout = findViewById(R.id.emailLayout);
        passwordLayout = findViewById(R.id.passwordLayout);
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        loginButton = findViewById(R.id.loginButton);
        registerLinkButton = findViewById(R.id.registerLinkButton);
        firebaseAdminButton = findViewById(R.id.firebaseAdminButton);
        forgotPasswordButton = findViewById(R.id.forgotPasswordButton);
        
        // Set initial visibility
        if (firebaseAdminButton != null) {
            firebaseAdminButton.setVisibility(View.GONE);
            
            // For security: Use a more complicated pattern to reveal admin button
            // Need to tap on email field, then password field, then loginButton in sequence 5 times
            final int[] triggerCounter = {0};
            final int[] patternStep = {0};
            
            View.OnClickListener patternListener = new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    // Reset pattern if wrong sequence
                    if ((patternStep[0] == 0 && v != emailInput) ||
                        (patternStep[0] == 1 && v != passwordInput) ||
                        (patternStep[0] == 2 && v != loginButton)) {
                        
                        patternStep[0] = 0;
                        return;
                    }
                    
                    // Advance pattern step
                    patternStep[0] = (patternStep[0] + 1) % 3;
                    
                    // If completed a full pattern sequence
                    if (patternStep[0] == 0) {
                        triggerCounter[0]++;
                        if (triggerCounter[0] >= ADMIN_TRIGGER_CLICKS) {
                            // Check if we already have an admin user before showing the button
                            firebaseHelper.checkForAdminUsers(new FirebaseHelper.OnAdminCheckListener() {
                                @Override
                                public void onAdminCheckComplete(boolean hasAdmin) {
                                    if (!hasAdmin) {
                                        firebaseAdminButton.setVisibility(View.VISIBLE);
                                    } else {
                                        // Don't show toast to prevent revealing admin exists
                                        Log.d(TAG, "Admin account already exists");
                                    }
                                }

                                @Override
                                public void onAdminCheckFailed(String errorMessage) {
                                    Log.e(TAG, "Admin check failed: " + errorMessage);
                                }
                            });
                        }
                    }
                }
            };
            
            // Set pattern listeners
            emailInput.setOnClickListener(patternListener);
            passwordInput.setOnClickListener(patternListener);
            
            // Original login button functionality should not be overridden
            // We'll detect the pattern in a separate way
            View loginButtonForPattern = findViewById(R.id.loginButton);
            loginButtonForPattern.setOnLongClickListener(v -> {
                patternListener.onClick(loginButton);
                return true;
            });
        }
    }

    private void setupLoginButton() {
        loginButton.setOnClickListener(v -> handleLogin());
    }

    private void setupRegisterLinkButton() {
        registerLinkButton.setOnClickListener(v -> {
            Intent registrationIntent = new Intent(LoginActivity.this, RegistrationActivity.class);
            // Use an animation for the transition
            startActivity(registrationIntent);
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
            // Don't finish this activity so back button works naturally
        });
    }
    
    private void setupFirebaseAdminButton() {
        if (firebaseAdminButton != null) {
            // Hide Firebase admin button by default
            firebaseAdminButton.setVisibility(View.GONE);
            firebaseAdminButton.setOnClickListener(v -> createFirebaseAdmin());
        }
    }
    
    private void createFirebaseAdmin() {
        // Use the same hardcoded admin credentials to ensure consistency
        String email = ADMIN_EMAIL;    // "rajakumsa38@gmail.com"
        String password = ADMIN_PASSWORD;  // "Raji@0954fan"
        String fullName = "Admin User";
        int age = 30;
        
        showProgressDialog("Creating admin account...");
        
        firebaseHelper.registerUser(email, password, fullName, age, 
            new FirebaseHelper.OnUserRegistrationListener() {
                @Override
                public void onSuccess(User user) {
                    // Update the user role to admin
                    user.setRole("admin");
                    FirebaseFirestore.getInstance().collection("users")
                        .document(user.getUserId())
                        .set(user)
                        .addOnSuccessListener(aVoid -> {
                            hideProgressDialog();
                            Toast.makeText(LoginActivity.this, 
                                "Admin account created. Email: " + email + " Password: " + password, 
                                Toast.LENGTH_LONG).show();
                            // Pre-fill the login form with admin credentials
                            emailInput.setText(email);
                            passwordInput.setText(password);
                            // Hide the admin button
                            firebaseAdminButton.setVisibility(View.GONE);
                        })
                        .addOnFailureListener(e -> {
                            hideProgressDialog();
                            Toast.makeText(LoginActivity.this, 
                                "Failed to update user role: " + e.getMessage(), 
                                Toast.LENGTH_SHORT).show();
                        });
                }

                @Override
                public void onFailure(String errorMessage) {
                    hideProgressDialog();
                    Toast.makeText(LoginActivity.this, 
                        "Failed to create admin: " + errorMessage, 
                        Toast.LENGTH_SHORT).show();
                }
        });
    }

    private void handleLogin() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString().trim();

        // Validate inputs and exit early if validation fails
        if (!validateInputs(email, password)) {
            return; // Stop execution if validation fails
        }

        // Show loading state
        loginButton.setEnabled(false);
        loginButton.setText(R.string.logging_in);

        // Check if this is the hardcoded admin
        if (email.equals(ADMIN_EMAIL) && password.equals(ADMIN_PASSWORD)) {
            // Instead of bypassing Firebase, we'll authenticate with Firebase first
            loginWithFirebase(ADMIN_EMAIL, ADMIN_PASSWORD);
        } else {
            // Regular login process with Firebase
            loginWithFirebase(email, password);
        }
    }
    
    private void loginWithFirebase(String email, String password) {
        showProgressDialog("Signing in...");
        
        // Attempt to sign in with Firebase
        firebaseHelper.loginUser(email, password, new FirebaseHelper.OnLoginListener() {
            @Override
            public void onSuccess(User user) {
                hideProgressDialog();
                
                // Email verification is now only required during registration
                // Determine if this is an admin, trainer, nutritionist or regular user
                if (user.getRole() != null && user.getRole().equals("admin")) {
                    handleSuccessfulAdminLogin();
                } else if (user.getRole() != null && user.getRole().equals("trainer")) {
                    handleSuccessfulTrainerLogin();
                } else if (user.getRole() != null && user.getRole().equals("nutritionist")) {
                    handleSuccessfulNutritionistLogin();
                } else {
                    // Regular user
                    handleSuccessfulUserLogin();
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                hideProgressDialog();
                // Show error message
                Toast.makeText(LoginActivity.this, 
                    "Login failed: " + errorMessage, Toast.LENGTH_SHORT).show();
                
                // Reset login button
                loginButton.setEnabled(true);
                loginButton.setText(R.string.login);
            }
        });
    }
    
    private void showEmailVerificationDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_email_verification, null);
        TextView emailAddressTextView = dialogView.findViewById(R.id.emailAddressTextView);
        
        // Get current user email
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            emailAddressTextView.setText(user.getEmail());
        }
        
        builder.setView(dialogView)
            .setTitle(R.string.verify_email)
            .setPositiveButton(R.string.understand, (dialog, which) -> {
                dialog.dismiss();
            })
            .setNeutralButton(R.string.resend_verification, (dialog, which) -> {
                // Resend verification email
                if (user != null) {
                    showProgressDialog("Sending verification email...");
                    user.sendEmailVerification()
                        .addOnCompleteListener(task -> {
                            hideProgressDialog();
                            if (task.isSuccessful()) {
                                Toast.makeText(LoginActivity.this,
                                    String.format(getString(R.string.verification_sent_to), user.getEmail()), 
                                    Toast.LENGTH_LONG).show();
                            } else {
                                Toast.makeText(LoginActivity.this,
                                    "Failed to send verification email: " + 
                                    (task.getException() != null ? task.getException().getMessage() : "Unknown error"), 
                                    Toast.LENGTH_LONG).show();
                            }
                        });
                }
            })
            .setCancelable(false)
            .show();
            
        // Sign out the user since they can't proceed without verification
        FirebaseAuth.getInstance().signOut();
    }
    
    private void handleSuccessfulAdminLogin() {
        Toast.makeText(this, "Admin login successful!", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(LoginActivity.this, AdminActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
    
    private void handleSuccessfulTrainerLogin() {
        Toast.makeText(this, "Trainer login successful!", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(LoginActivity.this, TrainerActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
    
    private void handleSuccessfulNutritionistLogin() {
        Toast.makeText(this, "Nutritionist login successful!", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(LoginActivity.this, NutritionistActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
    
    private void handleSuccessfulUserLogin() {
        Toast.makeText(this, "Login successful!", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private boolean validateInputs(String email, String password) {
        boolean isValid = true;

        // Validate email
        if (TextUtils.isEmpty(email)) {
            emailLayout.setError(getString(R.string.error_required));
            isValid = false;
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailLayout.setError(getString(R.string.error_invalid_email));
            isValid = false;
        } else {
            emailLayout.setError(null);
        }

        // Validate password
        if (TextUtils.isEmpty(password)) {
            passwordLayout.setError(getString(R.string.error_required));
            isValid = false;
        } else if (password.length() < 6) {
            passwordLayout.setError(getString(R.string.error_password_length));
            isValid = false;
        } else {
            passwordLayout.setError(null);
        }

        // Show toast message if validation fails
        if (!isValid) {
            Toast.makeText(this, "Please fill all required fields correctly", Toast.LENGTH_SHORT).show();
        }

        return isValid;
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        finish();
    }
    
    // Add progress dialog methods
    private android.app.ProgressDialog progressDialog;
    
    private void showProgressDialog(String message) {
        if (progressDialog == null) {
            progressDialog = new android.app.ProgressDialog(this);
            progressDialog.setMessage(message);
            progressDialog.setCancelable(false);
            progressDialog.setProgressStyle(android.app.ProgressDialog.STYLE_SPINNER);
        } else {
            progressDialog.setMessage(message);
        }
        progressDialog.show();
    }
    
    private void hideProgressDialog() {
        if (progressDialog != null && progressDialog.isShowing()) {
            progressDialog.dismiss();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.language_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_language) {
            showLanguagePopupMenu();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showLanguagePopupMenu() {
        // Create and setup the popup menu for language selection
        View menuItemView = findViewById(R.id.action_language);
        if (menuItemView == null) {
            // If we can't find the menu item view, use the toolbar
            menuItemView = findViewById(R.id.toolbar);
        }

        PopupMenu popup = new PopupMenu(this, menuItemView);
        popup.getMenuInflater().inflate(R.menu.language_popup_menu, popup.getMenu());

        popup.setOnMenuItemClickListener(item -> {
            String languageCode;
            if (item.getItemId() == R.id.action_english) {
                languageCode = LocaleHelper.ENGLISH;
            } else if (item.getItemId() == R.id.action_amharic) {
                languageCode = LocaleHelper.AMHARIC;
            } else if (item.getItemId() == R.id.action_oromifa) {
                languageCode = LocaleHelper.OROMIFA;
            } else {
                return false;
            }
            
            onLanguageSelected(languageCode);
            return true;
        });

        popup.show();
    }

    private void showLanguageSelectionDialog() {
        LanguageSelectionDialog dialog = new LanguageSelectionDialog();
        dialog.show(getSupportFragmentManager(), "LanguageSelectionDialog");
    }

    @Override
    public void onLanguageSelected(String languageCode) {
        LocaleHelper.setLocale(this, languageCode);
        // Force configuration update
        Configuration configuration = getResources().getConfiguration();
        configuration.setLocale(new Locale(languageCode));
        getResources().updateConfiguration(configuration, getResources().getDisplayMetrics());
        // Recreate the activity
        recreate();
    }

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.setLocale(newBase, 
            LocaleHelper.getLanguage(newBase)));
    }

    private void setupForgotPasswordButton() {
        forgotPasswordButton.setOnClickListener(v -> showForgotPasswordDialog());
    }
    
    private void showForgotPasswordDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_forgot_password, null);
        
        TextInputLayout resetEmailLayout = dialogView.findViewById(R.id.resetEmailLayout);
        TextInputEditText resetEmailInput = dialogView.findViewById(R.id.resetEmailInput);
        
        // Pre-fill email if available
        String currentEmail = emailInput.getText().toString().trim();
        if (!TextUtils.isEmpty(currentEmail) && android.util.Patterns.EMAIL_ADDRESS.matcher(currentEmail).matches()) {
            resetEmailInput.setText(currentEmail);
        }
        
        builder.setView(dialogView)
            .setPositiveButton(R.string.send, null) // Set null to prevent auto-dismiss
            .setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss())
            .setCancelable(true);
        
        android.app.AlertDialog dialog = builder.create();
        dialog.show();
        
        // Override positive button to validate before dismissing
        dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String email = resetEmailInput.getText().toString().trim();
            
            // Validate email
            if (TextUtils.isEmpty(email)) {
                resetEmailLayout.setError(getString(R.string.error_required));
                return;
            } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                resetEmailLayout.setError(getString(R.string.error_invalid_email));
                return;
            } else {
                resetEmailLayout.setError(null);
            }
            
            // Disable the button to prevent multiple clicks
            v.setEnabled(false);
            
            // Show loading immediately
            showProgressDialog(getString(R.string.password_reset));
            
            // Set a timeout handler to make sure we don't wait indefinitely
            android.os.Handler timeoutHandler = new android.os.Handler();
            Runnable timeoutRunnable = new Runnable() {
                @Override
                public void run() {
                    hideProgressDialog();
                    v.setEnabled(true);
                    Toast.makeText(LoginActivity.this, 
                        getString(R.string.password_reset_timeout), 
                        Toast.LENGTH_LONG).show();
                }
            };
            
            // Add a timeout of 15 seconds
            timeoutHandler.postDelayed(timeoutRunnable, 15000);
            
            // Send password reset email
            firebaseHelper.sendPasswordResetEmail(email, new FirebaseHelper.OnActionListener() {
                @Override
                public void onSuccess() {
                    // Remove the timeout handler since we got a response
                    timeoutHandler.removeCallbacks(timeoutRunnable);
                    
                    hideProgressDialog();
                    v.setEnabled(true);
                    dialog.dismiss();
                    showPasswordResetEmailSentDialog(email);
                }

                @Override
                public void onFailure(String errorMessage) {
                    // Remove the timeout handler since we got a response
                    timeoutHandler.removeCallbacks(timeoutRunnable);
                    
                    hideProgressDialog();
                    v.setEnabled(true);
                    Toast.makeText(LoginActivity.this, 
                        getString(R.string.password_reset_email_failed) + ": " + errorMessage, 
                        Toast.LENGTH_LONG).show();
                }
            });
        });
    }
    
    private void showPasswordResetEmailSentDialog(String email) {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle(R.string.password_reset_email_sent)
            .setMessage(getString(R.string.password_reset_email_sent_instructions) + "\n\nEmail: " + email)
            .setPositiveButton(R.string.understand, (dialog, which) -> dialog.dismiss())
            .setCancelable(false)
            .show();
    }
}