package com.arsiuniversity.fitness.admin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.FirebaseExercise;
import com.bumptech.glide.Glide;

import java.util.List;

public class ExerciseAdapter extends RecyclerView.Adapter<ExerciseAdapter.ExerciseViewHolder> {

    private final List<FirebaseExercise> exercises;
    private final ExerciseActionListener listener;

    public interface ExerciseActionListener {
        void onEditExercise(FirebaseExercise exercise);
        void onDeleteExercise(FirebaseExercise exercise);
    }

    public ExerciseAdapter(List<FirebaseExercise> exercises, ExerciseActionListener listener) {
        this.exercises = exercises;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ExerciseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_exercise_admin, parent, false);
        return new ExerciseViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ExerciseViewHolder holder, int position) {
        FirebaseExercise exercise = exercises.get(position);
        holder.bind(exercise);
    }

    @Override
    public int getItemCount() {
        return exercises.size();
    }

    class ExerciseViewHolder extends RecyclerView.ViewHolder {
        private final CardView cardView;
        private final ImageView exerciseImageView;
        private final TextView nameTextView;
        private final TextView descriptionTextView;
        private final TextView categoryTextView;
        private final TextView difficultyTextView;
        private final TextView durationTextView;
        private final ImageButton editButton;
        private final ImageButton deleteButton;
        private final ImageView hasVideoIndicator;

        public ExerciseViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.exerciseCardView);
            exerciseImageView = itemView.findViewById(R.id.exerciseImageView);
            nameTextView = itemView.findViewById(R.id.nameTextView);
            descriptionTextView = itemView.findViewById(R.id.descriptionTextView);
            categoryTextView = itemView.findViewById(R.id.categoryTextView);
            difficultyTextView = itemView.findViewById(R.id.difficultyTextView);
            durationTextView = itemView.findViewById(R.id.durationTextView);
            editButton = itemView.findViewById(R.id.editButton);
            deleteButton = itemView.findViewById(R.id.deleteButton);
            hasVideoIndicator = itemView.findViewById(R.id.hasVideoIndicator);
        }

        public void bind(FirebaseExercise exercise) {
            nameTextView.setText(exercise.getName());
            descriptionTextView.setText(exercise.getDescription());
            categoryTextView.setText(exercise.getCategoryName());
            difficultyTextView.setText(exercise.getDifficulty());
            durationTextView.setText(itemView.getContext().getString(
                    R.string.duration_minutes, exercise.getDurationMinutes()));

            // Load image with Glide
            if (exercise.getImageUrl() != null && !exercise.getImageUrl().isEmpty()) {
                Glide.with(itemView.getContext())
                        .load(exercise.getImageUrl())
                        .placeholder(R.drawable.ic_exercise)
                        .error(R.drawable.ic_exercise)
                        .into(exerciseImageView);
            } else {
                exerciseImageView.setImageResource(R.drawable.ic_exercise);
            }

            // Show video indicator if video is available
            hasVideoIndicator.setVisibility(
                    exercise.getVideoUrl() != null && !exercise.getVideoUrl().isEmpty()
                            ? View.VISIBLE : View.GONE);

            // Set click listeners
            editButton.setOnClickListener(v -> listener.onEditExercise(exercise));
            deleteButton.setOnClickListener(v -> listener.onDeleteExercise(exercise));
            
            // Optional: Add click listener to the whole card for viewing details
            cardView.setOnClickListener(v -> listener.onEditExercise(exercise));
        }
    }
} 