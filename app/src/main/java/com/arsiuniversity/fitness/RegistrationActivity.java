package com.arsiuniversity.fitness;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;
import android.widget.PopupMenu;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.arsiuniversity.fitness.base.BaseActivity;
import com.arsiuniversity.fitness.dialogs.LanguageSelectionDialog;
import com.arsiuniversity.fitness.model.User;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.arsiuniversity.fitness.utils.LocaleHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.Calendar;
import java.util.Locale;

public class RegistrationActivity extends BaseActivity {
    private TextInputLayout nameLayout, emailLayout, passwordLayout, ageLayout;
    private TextInputEditText nameInput, emailInput, passwordInput, ageInput;
    private MaterialButton registerButton, loginLinkButton;
    private Calendar calendar;
    private static final int MIN_AGE = 18;
    
    // Firebase helper
    private FirebaseHelper firebaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registration);
        
        // Initialize Firebase helper
        firebaseHelper = FirebaseHelper.getInstance();

        // Setup ActionBar
        setSupportActionBar(findViewById(R.id.toolbar));
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.registration_title);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // Initialize views
        initializeViews();
        setupAgeSelector();
        setupRegisterButton();
        setupLoginLinkButton();
    }

    private void initializeViews() {
        nameLayout = findViewById(R.id.nameLayout);
        emailLayout = findViewById(R.id.emailLayout);
        passwordLayout = findViewById(R.id.passwordLayout);
        ageLayout = findViewById(R.id.ageLayout);

        nameInput = findViewById(R.id.nameInput);
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        ageInput = findViewById(R.id.ageInput);

        registerButton = findViewById(R.id.registerButton);
        loginLinkButton = findViewById(R.id.loginLinkButton);
        
        calendar = Calendar.getInstance();
    }

    private void setupAgeSelector() {
        ageInput.setFocusable(false);
        ageInput.setOnClickListener(v -> showDatePicker());
    }

    private void showDatePicker() {
        Calendar maxDate = Calendar.getInstance();
        maxDate.add(Calendar.YEAR, -MIN_AGE);

        DatePickerDialog datePickerDialog = new DatePickerDialog(
            this,
            (view, year, month, day) -> {
                calendar.set(year, month, day);
                int age = calculateAge(calendar);
                if (age >= MIN_AGE) {
                    ageInput.setText(String.format(Locale.getDefault(), "%d", age));
                    ageLayout.setError(null);
                } else {
                    ageLayout.setError(getString(R.string.error_age_requirement));
                    ageInput.setText("");
                }
            },
            maxDate.get(Calendar.YEAR),
            maxDate.get(Calendar.MONTH),
            maxDate.get(Calendar.DAY_OF_MONTH)
        );

        // Set max date to ensure minimum age
        datePickerDialog.getDatePicker().setMaxDate(maxDate.getTimeInMillis());
        datePickerDialog.show();
    }

    private int calculateAge(Calendar birthDate) {
        Calendar today = Calendar.getInstance();
        int age = today.get(Calendar.YEAR) - birthDate.get(Calendar.YEAR);
        if (today.get(Calendar.DAY_OF_YEAR) < birthDate.get(Calendar.DAY_OF_YEAR)) {
            age--;
        }
        return age;
    }

    private void setupRegisterButton() {
        registerButton.setOnClickListener(v -> handleRegistration());
    }
    
    private void setupLoginLinkButton() {
        loginLinkButton.setOnClickListener(v -> {
            Intent loginIntent = new Intent(RegistrationActivity.this, LoginActivity.class);
            startActivity(loginIntent);
            overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
            finish();
        });
    }

    private void handleRegistration() {
        String name = nameInput.getText().toString().trim();
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString().trim();
        String ageStr = ageInput.getText().toString().trim();

        // Validate inputs
        if (!validateInputs(name, email, password, ageStr)) {
            return;
        }

        // Show loading state
        registerButton.setEnabled(false);
        registerButton.setText(R.string.registering);

        // Convert age string to int
        int age = Integer.parseInt(ageStr);

        // Register user with Firebase
        firebaseHelper.registerUser(email, password, name, age, new FirebaseHelper.OnUserRegistrationListener() {
            @Override
            public void onSuccess(User user) {
                // Get the current FirebaseUser
                FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
                
                if (firebaseUser != null) {
                    // Check if verification email was already sent during registration
                    if (!firebaseUser.isEmailVerified()) {
                        // Send verification email explicitly
                        firebaseUser.sendEmailVerification()
                            .addOnCompleteListener(task -> {
                                if (task.isSuccessful()) {
                                    // Show success message with verification instructions
                                    showVerificationSuccessDialog(email);
                                } else {
                                    // Show error with verification email
                                    Toast.makeText(RegistrationActivity.this, 
                                        "Registration successful but couldn't send verification email. Please try logging in and request verification again.", 
                                        Toast.LENGTH_LONG).show();
                                    
                                    // Navigate to the login screen
                                    goToLoginScreen();
                                }
                            });
                    } else {
                        // In case email is already verified (unlikely)
                        Toast.makeText(RegistrationActivity.this, 
                            "Registration successful!", 
                            Toast.LENGTH_LONG).show();
                        goToLoginScreen();
                    }
                } else {
                    // User created but not signed in for some reason
                    Toast.makeText(RegistrationActivity.this, 
                        "Registration successful! Please check your email to verify your account.", 
                        Toast.LENGTH_LONG).show();
                    goToLoginScreen();
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                // Re-enable register button
                registerButton.setEnabled(true);
                registerButton.setText(R.string.register);
                
                // Show error message
                Toast.makeText(RegistrationActivity.this, 
                    "Registration failed: " + errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private boolean validateInputs(String name, String email, String password, String age) {
        boolean isValid = true;

        // Validate name
        if (TextUtils.isEmpty(name)) {
            nameLayout.setError(getString(R.string.error_required));
            isValid = false;
        } else {
            nameLayout.setError(null);
        }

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

        // Validate age
        if (TextUtils.isEmpty(age)) {
            ageLayout.setError(getString(R.string.error_required));
            isValid = false;
        }

        return isValid;
    }

    @Override
    public boolean onSupportNavigateUp() {
        // Navigate back to welcome activity instead of finishing
        navigateToWelcomeScreen();
        return true;
    }

    @Override
    public void onBackPressed() {
        // Navigate back to welcome activity instead of default behavior
        navigateToWelcomeScreen();
    }
    
    private void navigateToWelcomeScreen() {
        Intent welcomeIntent = new Intent(RegistrationActivity.this, WelcomeActivity.class);
        startActivity(welcomeIntent);
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
        finish();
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

    private void showVerificationSuccessDialog(String email) {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle(R.string.verify_email)
            .setMessage(getString(R.string.email_verification_required) + "\n\nA verification email has been sent to: " + email)
            .setPositiveButton("Go to Login", (dialog, which) -> {
                goToLoginScreen();
            })
            .setCancelable(false)
            .show();
    }
    
    private void goToLoginScreen() {
        // Navigate to the login screen
        Intent intent = new Intent(RegistrationActivity.this, LoginActivity.class);
        startActivity(intent);
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
        finish();
    }
}