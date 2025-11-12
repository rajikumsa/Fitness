package com.arsiuniversity.fitness.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.FirebaseNutrition;
import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.google.android.material.chip.Chip;

import java.util.List;

public class NutritionAdapter extends RecyclerView.Adapter<NutritionAdapter.NutritionViewHolder> {
    private List<FirebaseNutrition> nutritionList;

    public NutritionAdapter(List<FirebaseNutrition> nutritionList) {
        this.nutritionList = nutritionList;
    }

    public void setNutritionList(List<FirebaseNutrition> nutritionList) {
        this.nutritionList = nutritionList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NutritionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_nutrition, parent, false);
        return new NutritionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NutritionViewHolder holder, int position) {
        FirebaseNutrition nutrition = nutritionList.get(position);
        
        // Set basic information
        holder.nameTextView.setText(nutrition.getName());
        
        // Set category chip
        if (nutrition.getCategory() != null) {
            holder.categoryChip.setText(nutrition.getCategory());
            holder.categoryChip.setVisibility(View.VISIBLE);
            
            // Color the chip based on category
            int chipColor;
            switch (nutrition.getCategory().toLowerCase()) {
                case "breakfast":
                    chipColor = 0xFFFF9800; // Orange
                    break;
                case "lunch":
                    chipColor = 0xFF4CAF50; // Green
                    break;
                case "dinner":
                    chipColor = 0xFF2196F3; // Blue
                    break;
                case "snack":
                    chipColor = 0xFFE91E63; // Pink
                    break;
                case "supplement":
                    chipColor = 0xFF9C27B0; // Purple
                    break;
                default:
                    chipColor = 0xFF757575; // Gray
                    break;
            }
            holder.categoryChip.setChipBackgroundColorResource(android.R.color.transparent);
            holder.categoryChip.setChipBackgroundColor(android.content.res.ColorStateList.valueOf(chipColor));
        } else {
            holder.categoryChip.setVisibility(View.GONE);
        }
        
        // Set exercise category chip
        if (nutrition.getExerciseCategory() != null && !nutrition.getExerciseCategory().isEmpty() 
                && !nutrition.getExerciseCategory().equals("All")) {
            holder.exerciseCategoryChip.setText(nutrition.getExerciseCategory());
            holder.exerciseCategoryChip.setVisibility(View.VISIBLE);
            
            // Color the exercise chip based on category
            int chipColor;
            switch (nutrition.getExerciseCategory()) {
                case "Strength":
                    chipColor = 0xFFF44336; // Red
                    break;
                case "Heart":
                    chipColor = 0xFF2196F3; // Blue
                    break;
                case "Obesity":
                    chipColor = 0xFF9C27B0; // Purple
                    break;
                case "Yoga":
                    chipColor = 0xFF4CAF50; // Green
                    break;
                default:
                    chipColor = 0xFF757575; // Gray
                    break;
            }
            holder.exerciseCategoryChip.setChipBackgroundColorResource(android.R.color.transparent);
            holder.exerciseCategoryChip.setChipBackgroundColor(android.content.res.ColorStateList.valueOf(chipColor));
        } else {
            holder.exerciseCategoryChip.setVisibility(View.GONE);
        }
        
        holder.descriptionTextView.setText(nutrition.getDescription());
        
        // Set macronutrients
        String caloriesText = nutrition.getCalories() + " kcal";
        if (nutrition.getProtein() > 0 || nutrition.getCarbs() > 0 || nutrition.getFat() > 0) {
            caloriesText += " • P:" + nutrition.getProtein() + "g • C:" + 
                         nutrition.getCarbs() + "g • F:" + nutrition.getFat() + "g";
        }
        holder.caloriesTextView.setText(caloriesText);
        
        // Set details for expandable content
        holder.ingredientsTextView.setText(nutrition.getIngredients());
        holder.preparationTextView.setText(nutrition.getPreparation());
        holder.healthBenefitsTextView.setText(nutrition.getHealthBenefits());
        
        // Set up the expand/collapse button
        holder.expandCollapseButton.setOnClickListener(v -> {
            boolean isExpanded = holder.expandableContent.getVisibility() == View.VISIBLE;
            holder.expandableContent.setVisibility(isExpanded ? View.GONE : View.VISIBLE);
            holder.expandCollapseButton.setText(isExpanded ? "Show More" : "Show Less");
        });
        
        // Load image if available
        if (nutrition.getImageUrl() != null && !nutrition.getImageUrl().isEmpty()) {
            Glide.with(holder.itemView.getContext())
                .load(nutrition.getImageUrl())
                .apply(RequestOptions.centerCropTransform())
                .placeholder(R.drawable.ic_nutrition)
                .into(holder.imageView);
        } else {
            holder.imageView.setImageResource(R.drawable.ic_nutrition);
        }
    }

    @Override
    public int getItemCount() {
        return nutritionList.size();
    }

    static class NutritionViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;
        TextView nameTextView;
        Chip categoryChip;
        Chip exerciseCategoryChip;
        TextView caloriesTextView;
        TextView descriptionTextView;
        CheckBox favoriteCheckBox;
        Button expandCollapseButton;
        LinearLayout expandableContent;
        TextView ingredientsTextView;
        TextView preparationTextView;
        TextView healthBenefitsTextView;

        public NutritionViewHolder(@NonNull View itemView) {
            super(itemView);
            
            imageView = itemView.findViewById(R.id.nutritionImageView);
            nameTextView = itemView.findViewById(R.id.nutritionNameTextView);
            categoryChip = itemView.findViewById(R.id.nutritionCategoryChip);
            exerciseCategoryChip = itemView.findViewById(R.id.nutritionExerciseCategoryChip);
            caloriesTextView = itemView.findViewById(R.id.nutritionCaloriesTextView);
            descriptionTextView = itemView.findViewById(R.id.nutritionDescriptionTextView);
            favoriteCheckBox = itemView.findViewById(R.id.favoriteCheckBox);
            expandCollapseButton = itemView.findViewById(R.id.expandCollapseButton);
            expandableContent = itemView.findViewById(R.id.expandableContent);
            ingredientsTextView = itemView.findViewById(R.id.ingredientsTextView);
            preparationTextView = itemView.findViewById(R.id.preparationTextView);
            healthBenefitsTextView = itemView.findViewById(R.id.healthBenefitsTextView);
        }
    }
} 