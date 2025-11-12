package com.arsiuniversity.fitness.fragments;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.dialogs.LanguageSelectionDialog;
import com.arsiuniversity.fitness.utils.LocaleHelper;

public class MoreFragment extends Fragment implements LanguageSelectionDialog.OnLanguageSelectedListener {

    private LinearLayout profileLayout, settingsLayout, languageLayout, helpSupportLayout, ratingLayout;
    private TextView versionTextView;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_more, container, false);
        
        initViews(view);
        setupClickListeners();
        
        return view;
    }
    
    private void initViews(View view) {
        profileLayout = view.findViewById(R.id.profile_layout);
        settingsLayout = view.findViewById(R.id.settings_layout);
        languageLayout = view.findViewById(R.id.language_layout);
        helpSupportLayout = view.findViewById(R.id.helpSupportLayout);
        ratingLayout = view.findViewById(R.id.ratingLayout);
        versionTextView = view.findViewById(R.id.versionTextView);
        
        // Set app version
        try {
            String appVersion = getActivity().getPackageManager().getPackageInfo(getActivity().getPackageName(), 0).versionName;
            versionTextView.setText(getString(R.string.version, appVersion));
        } catch (Exception e) {
            versionTextView.setText(getString(R.string.version, "1.0.0"));
        }
    }
    
    private void setupClickListeners() {
        profileLayout.setOnClickListener(v -> {
            // Navigate to profile screen
            navigateToFragment(new ProfileFragment());
        });
        
        settingsLayout.setOnClickListener(v -> {
            // Navigate to settings screen
            navigateToFragment(new SettingsFragment());
        });
        
        languageLayout.setOnClickListener(v -> {
            // Show language selection dialog
            showLanguageSelectionDialog();
        });
        
        helpSupportLayout.setOnClickListener(v -> {
            // Navigate to help & support screen
            navigateToFragment(new HelpSupportFragment());
        });
        
        ratingLayout.setOnClickListener(v -> {
            // Navigate to rating screen
            navigateToFragment(new RatingFragment());
        });
    }
    
    private void navigateToFragment(Fragment fragment) {
        if (getActivity() != null) {
            getActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                    .replace(R.id.fragment_container, fragment)
                    .addToBackStack(null)
                    .commit();
        }
    }
    
    private void showLanguageSelectionDialog() {
        if (getActivity() != null) {
            LanguageSelectionDialog dialog = new LanguageSelectionDialog();
            // We want to use the activity as the listener, not this fragment
            if (getActivity() instanceof LanguageSelectionDialog.OnLanguageSelectedListener) {
                dialog.show(getActivity().getSupportFragmentManager(), "LanguageSelectionDialog");
            } else {
                // If activity doesn't implement the interface, use the fragment as a fallback
                dialog.setTargetFragment(this, 100);
                dialog.show(getFragmentManager(), "LanguageSelectionDialog");
            }
        }
    }
    
    @Override
    public void onLanguageSelected(String languageCode) {
        // Update the app's locale
        Context context = getContext();
        if (context != null) {
            LocaleHelper.setLocale(context, languageCode);
            // Recreate activity to apply language change
            if (getActivity() != null) {
                getActivity().recreate();
            }
        }
    }
    
    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        
        // Set title in action bar
        if (context instanceof AppCompatActivity) {
            ActionBar actionBar = ((AppCompatActivity) context).getSupportActionBar();
            if (actionBar != null) {
                actionBar.setTitle(R.string.more);
                actionBar.setDisplayHomeAsUpEnabled(false);
            }
        }
    }
} 