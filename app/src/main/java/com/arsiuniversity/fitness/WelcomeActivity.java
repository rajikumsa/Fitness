package com.arsiuniversity.fitness;

import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.PopupMenu;
import androidx.annotation.NonNull;
import androidx.viewpager2.widget.ViewPager2;
import com.arsiuniversity.fitness.adapters.WelcomePagerAdapter;
import com.arsiuniversity.fitness.base.BaseActivity;
import com.arsiuniversity.fitness.dialogs.LanguageSelectionDialog;
import com.arsiuniversity.fitness.utils.LocaleHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import java.util.Locale;

public class WelcomeActivity extends BaseActivity {
    private ViewPager2 viewPager;
    private MaterialButton getStartedButton;
    private static final int TOTAL_PAGES = 3;
    private ViewPager2.OnPageChangeCallback pageChangeCallback;
    private Animation buttonAnimation;
    private Handler autoScrollHandler;
    private static final long AUTO_SCROLL_DELAY = 2000; // 2 seconds
    private final Runnable autoScrollRunnable = new Runnable() {
        @Override
        public void run() {
            if (viewPager != null) {
                int currentItem = viewPager.getCurrentItem();
                if (currentItem < TOTAL_PAGES - 1) {
                    viewPager.setCurrentItem(currentItem + 1, true);
                } else {
                    // When we reach the last page, stop auto-scrolling
                    stopAutoScroll();
                }
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_welcome);

        // Setup ActionBar
        setSupportActionBar(findViewById(R.id.toolbar));

        viewPager = findViewById(R.id.welcomePager);
        getStartedButton = findViewById(R.id.getStartedButton);
        TabLayout tabLayout = findViewById(R.id.tabLayout);
        
        // Load button animation
        buttonAnimation = AnimationUtils.loadAnimation(this, R.anim.button_scale);
        
        // Hide the tab indicators completely
        tabLayout.setVisibility(View.GONE);
        
        // Set up the welcome pager adapter
        WelcomePagerAdapter pagerAdapter = new WelcomePagerAdapter(this);
        viewPager.setAdapter(pagerAdapter);
        viewPager.setUserInputEnabled(true); // Enable swipe navigation
        
        // Disable ViewPager2's default page limit to ensure proper state management
        viewPager.setOffscreenPageLimit(ViewPager2.OFFSCREEN_PAGE_LIMIT_DEFAULT);

        // Connect TabLayout with ViewPager2
        new TabLayoutMediator(tabLayout, viewPager,
            (tab, position) -> {/* Tab text is not needed */}
        ).attach();

        // Update button text based on page
        pageChangeCallback = new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateButtonText(position);
                // Reset auto-scroll timer when page changes
                resetAutoScroll();
            }
        };
        viewPager.registerOnPageChangeCallback(pageChangeCallback);

        // Handle button clicks
        getStartedButton.setOnClickListener(v -> {
            // Play animation when button is clicked
            v.startAnimation(buttonAnimation);
            
            // Stop auto-scrolling when button is clicked
            stopAutoScroll();
            
            if (viewPager.getCurrentItem() == TOTAL_PAGES - 1) {
                // Start registration activity
                navigateToRegistration();
            } else {
                // Go to next page
                viewPager.setCurrentItem(viewPager.getCurrentItem() + 1, true);
            }
        });

        // Set initial button text
        updateButtonText(0);
        
        // Initialize auto-scroll handler
        autoScrollHandler = new Handler(Looper.getMainLooper());
        
        // Start auto-scrolling
        startAutoScroll();
    }

    private void startAutoScroll() {
        autoScrollHandler.postDelayed(autoScrollRunnable, AUTO_SCROLL_DELAY);
    }

    private void stopAutoScroll() {
        autoScrollHandler.removeCallbacks(autoScrollRunnable);
    }

    private void resetAutoScroll() {
        stopAutoScroll();
        startAutoScroll();
    }

    private void updateButtonText(int position) {
        if (position == TOTAL_PAGES - 1) {
            getStartedButton.setText(R.string.btn_get_started);
        } else {
            getStartedButton.setText(R.string.btn_next);
        }
    }

    @Override
    protected void onDestroy() {
        if (pageChangeCallback != null) {
            viewPager.unregisterOnPageChangeCallback(pageChangeCallback);
        }
        stopAutoScroll();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        int currentItem = viewPager.getCurrentItem();
        if (currentItem > 0) {
            // If we're not on the first page, go back to previous page
            viewPager.setCurrentItem(currentItem - 1, true);
        } else {
            // If we're on the first page, handle normal back button behavior
            super.onBackPressed();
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
            // Instead of showing dialog, show a popup menu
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
        android.content.res.Configuration configuration = getResources().getConfiguration();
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

    private void navigateToRegistration() {
        Intent intent = new Intent(WelcomeActivity.this, RegistrationActivity.class);
        startActivity(intent);
        overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
    }
}
