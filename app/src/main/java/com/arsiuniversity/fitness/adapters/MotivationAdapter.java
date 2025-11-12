package com.arsiuniversity.fitness.adapters;

import android.animation.ObjectAnimator;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.Motivation;

import java.util.List;

public class MotivationAdapter extends RecyclerView.Adapter<MotivationAdapter.MotivationViewHolder> {

    private List<Motivation> motivationList;
    private int[] backgroundResources = {
            R.drawable.gradient_background,
            R.drawable.gradient_background_green,
            R.drawable.gradient_background_purple,
            R.drawable.gradient_background_orange,
            R.drawable.gradient_background_red
    };

    public MotivationAdapter(List<Motivation> motivationList) {
        this.motivationList = motivationList;
    }

    @NonNull
    @Override
    public MotivationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_motivation_card, parent, false);
        return new MotivationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MotivationViewHolder holder, int position) {
        Motivation motivation = motivationList.get(position);
        
        // Set text content
        holder.englishText.setText(motivation.getEnglish());
        holder.oromoText.setText(motivation.getOromo());
        holder.amharicText.setText(motivation.getAmharic());
        
        // Set background color based on colorIndex
        int colorIndex = motivation.getColorIndex() % backgroundResources.length;
        holder.background.setBackgroundResource(backgroundResources[colorIndex]);
        
        // Apply animation
        animateCard(holder.itemView, position);
    }

    @Override
    public int getItemCount() {
        return motivationList.size();
    }
    
    private void animateCard(View view, int position) {
        // Fade in animation
        view.setAlpha(0f);
        ObjectAnimator fadeIn = ObjectAnimator.ofFloat(view, "alpha", 0f, 1f);
        fadeIn.setDuration(800);
        fadeIn.setStartDelay(position * 100); // Stagger the animations
        fadeIn.setInterpolator(new AccelerateDecelerateInterpolator());
        fadeIn.start();
        
        // Slight scale animation
        view.setScaleX(0.9f);
        view.setScaleY(0.9f);
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(view, "scaleX", 0.9f, 1.0f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(view, "scaleY", 0.9f, 1.0f);
        scaleX.setDuration(800);
        scaleY.setDuration(800);
        scaleX.setStartDelay(position * 100);
        scaleY.setStartDelay(position * 100);
        scaleX.setInterpolator(new AccelerateDecelerateInterpolator());
        scaleY.setInterpolator(new AccelerateDecelerateInterpolator());
        scaleX.start();
        scaleY.start();
    }

    static class MotivationViewHolder extends RecyclerView.ViewHolder {
        TextView englishText;
        TextView oromoText;
        TextView amharicText;
        ConstraintLayout background;

        public MotivationViewHolder(@NonNull View itemView) {
            super(itemView);
            englishText = itemView.findViewById(R.id.motivation_english);
            oromoText = itemView.findViewById(R.id.motivation_oromo);
            amharicText = itemView.findViewById(R.id.motivation_amharic);
            background = itemView.findViewById(R.id.motivation_background);
        }
    }
} 