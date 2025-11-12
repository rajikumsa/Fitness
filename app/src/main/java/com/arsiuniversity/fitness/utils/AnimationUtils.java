package com.arsiuniversity.fitness.utils;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.Animation;
import android.widget.ImageView;

import com.arsiuniversity.fitness.R;

/**
 * Utility class for animations used in the app
 */
public class AnimationUtils {

    /**
     * Apply a rotating gradient animation to a view with circle background
     * @param view The view to animate
     */
    public static void applyCircleAnimation(View view) {
        // Create a rotation animation
        Animation rotateAnimation = android.view.animation.AnimationUtils.loadAnimation(
                view.getContext(), R.anim.rotate_gradient);
        
        // Apply the animation to the view
        view.startAnimation(rotateAnimation);
    }
    
    /**
     * Apply shimmer animation to a view
     * @param view The view to animate
     */
    public static void applyShimmerAnimation(View view) {
        Animation shimmerAnimation = android.view.animation.AnimationUtils.loadAnimation(
                view.getContext(), R.anim.shimmer_animation);
        view.startAnimation(shimmerAnimation);
    }
    
    /**
     * Apply button press animation to a view
     * @param view The view to animate
     */
    public static void applyButtonPressAnimation(View view) {
        Animation buttonPressAnimation = android.view.animation.AnimationUtils.loadAnimation(
                view.getContext(), R.anim.button_press);
        view.startAnimation(buttonPressAnimation);
    }
    
    /**
     * Set the gradient circle background to a view and animate it
     * @param view The view to set background and animate
     */
    public static void setCircleBackgroundAndAnimate(View view) {
        // Set the layered gradient background
        view.setBackgroundResource(R.drawable.circle_layered_background);
        
        // Apply rotation animation
        applyCircleAnimation(view);
    }
    
    /**
     * Set glowing circle background and animate it
     * @param view The view to set glowing background and animate
     */
    public static void setGlowingCircleBackgroundAndAnimate(View view) {
        // Set the glowing gradient background
        view.setBackgroundResource(R.drawable.glowing_circle_background);
        
        // Apply rotation animation
        applyCircleAnimation(view);
    }
    
    /**
     * Apply a combination of animations for a more engaging effect
     * @param view The view to animate
     */
    public static void applyMultipleAnimations(View view) {
        // Use the glowing background for enhanced visual effect
        view.setBackgroundResource(R.drawable.glowing_circle_background);
        
        // Apply rotation animation
        applyCircleAnimation(view);
        
        // Then apply shimmer effect with a slight delay
        view.postDelayed(() -> {
            applyShimmerAnimation(view);
        }, 500);
    }
    
    /**
     * Apply a pulse animation to a view
     * @param view The view to animate
     */
    public static void applyPulseAnimation(View view) {
        // Scale animation
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(view, "scaleX", 0.9f, 1.1f);
        scaleX.setDuration(1000);
        scaleX.setRepeatCount(ObjectAnimator.INFINITE);
        scaleX.setRepeatMode(ObjectAnimator.REVERSE);
        scaleX.setInterpolator(new AccelerateDecelerateInterpolator());
        
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(view, "scaleY", 0.9f, 1.1f);
        scaleY.setDuration(1000);
        scaleY.setRepeatCount(ObjectAnimator.INFINITE);
        scaleY.setRepeatMode(ObjectAnimator.REVERSE);
        scaleY.setInterpolator(new AccelerateDecelerateInterpolator());
        
        // Start the animations
        scaleX.start();
        scaleY.start();
    }
    
    /**
     * Set the square background to a view without animation
     * @param view The view to set background
     */
    public static void setSquareBackground(View view) {
        // Set the square gradient background
        view.setBackgroundResource(R.drawable.square_static_background);
        
        // Clear any running animations
        view.clearAnimation();
    }
    
    /**
     * Set the active square background for selected items
     * @param view The view to set active background
     */
    public static void setActiveSquareBackground(View view) {
        // Set the active square gradient background
        view.setBackgroundResource(R.drawable.square_gradient_background);
        
        // Clear any running animations
        view.clearAnimation();
    }
} 