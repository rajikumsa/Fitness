package com.arsiuniversity.fitness.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.ThirtyDayWorkoutPlan;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class UserThirtyDayPlanAdapter extends RecyclerView.Adapter<UserThirtyDayPlanAdapter.PlanViewHolder> {

    private List<ThirtyDayWorkoutPlan> plans;
    private final OnPlanClickListener clickListener;
    
    public interface OnPlanClickListener {
        void onPlanClicked(ThirtyDayWorkoutPlan plan);
    }
    
    public UserThirtyDayPlanAdapter(List<ThirtyDayWorkoutPlan> plans, OnPlanClickListener clickListener) {
        this.plans = plans;
        this.clickListener = clickListener;
    }
    
    public void updatePlans(List<ThirtyDayWorkoutPlan> plans) {
        this.plans = plans;
        notifyDataSetChanged();
    }
    
    @NonNull
    @Override
    public PlanViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_user_workout_plan, parent, false);
        return new PlanViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull PlanViewHolder holder, int position) {
        ThirtyDayWorkoutPlan plan = plans.get(position);
        holder.bind(plan);
    }
    
    @Override
    public int getItemCount() {
        return plans.size();
    }
    
    class PlanViewHolder extends RecyclerView.ViewHolder {
        private final TextView planNameTextView;
        private final TextView planDescriptionTextView;
        private final TextView trainerNameTextView;
        private final TextView creationDateTextView;
        private final ProgressBar progressBar;
        private final TextView progressTextView;
        private final Button startButton;
        
        public PlanViewHolder(@NonNull View itemView) {
            super(itemView);
            
            planNameTextView = itemView.findViewById(R.id.planNameTextView);
            planDescriptionTextView = itemView.findViewById(R.id.planDescriptionTextView);
            trainerNameTextView = itemView.findViewById(R.id.trainerNameTextView);
            creationDateTextView = itemView.findViewById(R.id.creationDateTextView);
            progressBar = itemView.findViewById(R.id.progressBar);
            progressTextView = itemView.findViewById(R.id.progressTextView);
            startButton = itemView.findViewById(R.id.startButton);
        }
        
        public void bind(ThirtyDayWorkoutPlan plan) {
            planNameTextView.setText(plan.getPlanName());
            planDescriptionTextView.setText(plan.getDescription());
            
            String trainerPrefix = "Created by: ";
            if (plan.getTrainerName() != null && !plan.getTrainerName().isEmpty()) {
                trainerNameTextView.setText(trainerPrefix + plan.getTrainerName());
            } else {
                trainerNameTextView.setText(trainerPrefix + "Your Trainer");
            }
            
            // Format and display creation date
            if (plan.getCreatedAt() > 0) {
                SimpleDateFormat dateFormat = new SimpleDateFormat("MMM d, yyyy", Locale.getDefault());
                creationDateTextView.setText("Created on: " + dateFormat.format(new Date(plan.getCreatedAt())));
            } else {
                creationDateTextView.setVisibility(View.GONE);
            }
            
            // Calculate and display progress
            int totalDays = 0;
            int completedDays = 0;
            
            for (int i = 1; i <= 30; i++) {
                ThirtyDayWorkoutPlan.WorkoutDay day = plan.getWorkoutDay(i);
                if (day.hasWorkout()) {
                    totalDays++;
                    if (day.isCompleted()) {
                        completedDays++;
                    }
                }
            }
            
            // Set progress
            if (totalDays > 0) {
                int progress = (completedDays * 100) / totalDays;
                progressBar.setProgress(progress);
                progressTextView.setText(progress + "% Complete");
            } else {
                progressBar.setProgress(0);
                progressTextView.setText("No workouts defined yet");
            }
            
            // Set up start button
            startButton.setOnClickListener(v -> {
                if (clickListener != null) {
                    clickListener.onPlanClicked(plan);
                }
            });
            
            // Handle click on the whole item as well
            itemView.setOnClickListener(v -> {
                if (clickListener != null) {
                    clickListener.onPlanClicked(plan);
                }
            });
        }
    }
} 