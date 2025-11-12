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
import com.arsiuniversity.fitness.model.FirebaseCategory;
import com.bumptech.glide.Glide;

import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder> {

    private final List<FirebaseCategory> categories;
    private final CategoryActionListener listener;

    public interface CategoryActionListener {
        void onEditCategory(FirebaseCategory category);
        void onDeleteCategory(FirebaseCategory category);
    }

    public CategoryAdapter(List<FirebaseCategory> categories, CategoryActionListener listener) {
        this.categories = categories;
        this.listener = listener;
    }

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_category_admin, parent, false);
        return new CategoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        FirebaseCategory category = categories.get(position);
        holder.bind(category);
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    class CategoryViewHolder extends RecyclerView.ViewHolder {
        private final CardView cardView;
        private final ImageView iconImageView;
        private final TextView nameTextView;
        private final TextView descriptionTextView;
        private final ImageButton editButton;
        private final ImageButton deleteButton;

        public CategoryViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.categoryCardView);
            iconImageView = itemView.findViewById(R.id.iconImageView);
            nameTextView = itemView.findViewById(R.id.nameTextView);
            descriptionTextView = itemView.findViewById(R.id.descriptionTextView);
            editButton = itemView.findViewById(R.id.editButton);
            deleteButton = itemView.findViewById(R.id.deleteButton);
        }

        public void bind(FirebaseCategory category) {
            nameTextView.setText(category.getName());
            descriptionTextView.setText(category.getDescription());

            // Load icon image with Glide if available
            if (category.getIconUrl() != null && !category.getIconUrl().isEmpty()) {
                Glide.with(itemView.getContext())
                        .load(category.getIconUrl())
                        .placeholder(R.drawable.ic_exercise)
                        .error(R.drawable.ic_exercise)
                        .into(iconImageView);
            } else {
                iconImageView.setImageResource(R.drawable.ic_exercise);
            }

            // Set click listeners
            editButton.setOnClickListener(v -> listener.onEditCategory(category));
            deleteButton.setOnClickListener(v -> listener.onDeleteCategory(category));
            
            // Optional: Add click listener to the whole card for viewing details
            cardView.setOnClickListener(v -> listener.onEditCategory(category));
        }
    }
} 