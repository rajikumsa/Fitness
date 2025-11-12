package com.arsiuniversity.fitness.fragments;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.Rating;
import com.arsiuniversity.fitness.model.User;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class RatingFragment extends Fragment {

    private RecyclerView ratingsRecyclerView;
    private FloatingActionButton addRatingFab;
    private CircularProgressIndicator progressIndicator;
    private TextView emptyStateTextView;
    private TextView averageRatingTextView;
    private RatingBar averageRatingBar;

    private FirebaseHelper firebaseHelper;
    private RatingAdapter adapter;
    private List<Rating> ratingsList = new ArrayList<>();
    private SimpleDateFormat dateFormat;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_rating, container, false);
        
        // Set title in action bar
        if (getActivity() instanceof AppCompatActivity) {
            ActionBar actionBar = ((AppCompatActivity) getActivity()).getSupportActionBar();
            if (actionBar != null) {
                actionBar.setTitle(R.string.ratings);
                actionBar.setDisplayHomeAsUpEnabled(true);
            }
        }
        
        // Initialize Firebase helper
        firebaseHelper = FirebaseHelper.getInstance();
        
        // Initialize date format for displaying dates
        dateFormat = new SimpleDateFormat("MMM d, yyyy", Locale.getDefault());
        
        // Initialize views
        ratingsRecyclerView = view.findViewById(R.id.ratingsRecyclerView);
        addRatingFab = view.findViewById(R.id.addRatingFab);
        progressIndicator = view.findViewById(R.id.progressIndicator);
        emptyStateTextView = view.findViewById(R.id.emptyStateTextView);
        averageRatingTextView = view.findViewById(R.id.averageRatingTextView);
        averageRatingBar = view.findViewById(R.id.averageRatingBar);
        
        // Setup RecyclerView
        setupRecyclerView();
        
        // Setup add rating button
        addRatingFab.setOnClickListener(v -> checkUserRatingAndShow());
        
        // Load ratings data
        loadRatings();
        
        return view;
    }
    
    private void setupRecyclerView() {
        adapter = new RatingAdapter(ratingsList);
        ratingsRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        ratingsRecyclerView.setAdapter(adapter);
    }
    
    private void loadRatings() {
        progressIndicator.setVisibility(View.VISIBLE);
        
        firebaseHelper.getAllRatings(new FirebaseHelper.OnRatingsLoadedListener() {
            @Override
            public void onRatingsLoaded(List<Rating> ratings) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        progressIndicator.setVisibility(View.GONE);
                        
                        ratingsList.clear();
                        if (ratings != null && !ratings.isEmpty()) {
                            ratingsList.addAll(ratings);
                            adapter.notifyDataSetChanged();
                            hideEmptyState();
                        } else {
                            showEmptyState(getString(R.string.no_ratings_yet));
                        }
                    });
                }
            }
            
            @Override
            public void onAverageRatingCalculated(float averageRating) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        String avgText = getString(R.string.average_rating, averageRating);
                        averageRatingTextView.setText(avgText);
                        averageRatingBar.setRating(averageRating);
                    });
                }
            }
            
            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        progressIndicator.setVisibility(View.GONE);
                        showEmptyState(getString(R.string.failed_to_load_ratings));
                        Toast.makeText(getContext(), getString(R.string.failed_to_load_ratings) + ": " + errorMessage, Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }
    
    private void checkUserRatingAndShow() {
        progressIndicator.setVisibility(View.VISIBLE);
        
        // Get current user ID
        String userId = firebaseHelper.getCurrentUser().getUid();
        
        // Check if user already has a rating
        firebaseHelper.checkUserHasRating(userId, new FirebaseHelper.OnRatingCheckListener() {
            @Override
            public void onCheckComplete(boolean hasRating, Rating rating) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        progressIndicator.setVisibility(View.GONE);
                        
                        if (hasRating) {
                            // User already has a rating, show edit dialog
                            showAddEditRatingDialog(rating);
                        } else {
                            // User doesn't have a rating yet, show add dialog
                            showAddEditRatingDialog(null);
                        }
                    });
                }
            }
            
            @Override
            public void onCheckFailed(String errorMessage) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        progressIndicator.setVisibility(View.GONE);
                        Toast.makeText(getContext(), getString(R.string.error_checking_rating) + ": " + errorMessage, Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }
    
    private void showAddEditRatingDialog(Rating rating) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_edit_rating, null);
        builder.setView(dialogView);
        
        // Get dialog views
        RatingBar ratingBar = dialogView.findViewById(R.id.ratingBar);
        EditText commentInput = dialogView.findViewById(R.id.commentInput);
        
        // Set values if editing an existing rating
        if (rating != null) {
            ratingBar.setRating(rating.getRating());
            commentInput.setText(rating.getComment());
        }
        
        // Create and show dialog
        AlertDialog dialog = builder.create();
        dialog.setTitle(rating == null ? getString(R.string.add_rating) : getString(R.string.edit_rating));
        
        // Set dialog buttons
        dialogView.findViewById(R.id.cancelButton).setOnClickListener(v -> dialog.dismiss());
        
        dialogView.findViewById(R.id.saveButton).setOnClickListener(v -> {
            // Get values from dialog
            float newRating = ratingBar.getRating();
            String comment = commentInput.getText().toString().trim();
            
            // Validate input
            if (newRating == 0) {
                Toast.makeText(getContext(), getString(R.string.please_select_rating), Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Get current user
            String userId = firebaseHelper.getCurrentUser().getUid();
            
            // Get user name from Firestore
            firebaseHelper.getUserData(userId, new FirebaseHelper.OnLoginListener() {
                @Override
                public void onSuccess(User user) {
                    String userName = user.getFullName();
                    
                    if (rating == null) {
                        // Create new rating
                        Rating newRatingObj = new Rating(userId, userName, newRating, comment);
                        saveRating(dialog, newRatingObj);
                    } else {
                        // Update existing rating
                        rating.setRating(newRating);
                        rating.setComment(comment);
                        saveRating(dialog, rating);
                    }
                }
                
                @Override
                public void onFailure(String errorMessage) {
                    Toast.makeText(getContext(), getString(R.string.failed_to_get_user_data) + ": " + errorMessage, Toast.LENGTH_SHORT).show();
                }
            });
        });
        
        dialog.show();
    }
    
    private void saveRating(AlertDialog dialog, Rating rating) {
        progressIndicator.setVisibility(View.VISIBLE);
        
        if (rating.getRatingId() == null) {
            // Add new rating
            firebaseHelper.addRating(rating, new FirebaseHelper.OnRatingActionListener() {
                @Override
                public void onSuccess(Rating addedRating) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            dialog.dismiss();
                            progressIndicator.setVisibility(View.GONE);
                            Toast.makeText(getContext(), getString(R.string.rating_added_successfully), Toast.LENGTH_SHORT).show();
                            loadRatings(); // Reload ratings to show the new one
                        });
                    }
                }
                
                @Override
                public void onFailure(String errorMessage) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            progressIndicator.setVisibility(View.GONE);
                            Toast.makeText(getContext(), getString(R.string.failed_to_add_rating) + ": " + errorMessage, Toast.LENGTH_SHORT).show();
                        });
                    }
                }
            });
        } else {
            // Update existing rating
            firebaseHelper.updateRating(rating, new FirebaseHelper.OnRatingActionListener() {
                @Override
                public void onSuccess(Rating updatedRating) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            dialog.dismiss();
                            progressIndicator.setVisibility(View.GONE);
                            Toast.makeText(getContext(), getString(R.string.rating_updated_successfully), Toast.LENGTH_SHORT).show();
                            loadRatings(); // Reload ratings to show the updated one
                        });
                    }
                }
                
                @Override
                public void onFailure(String errorMessage) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            progressIndicator.setVisibility(View.GONE);
                            Toast.makeText(getContext(), getString(R.string.failed_to_update_rating) + ": " + errorMessage, Toast.LENGTH_SHORT).show();
                        });
                    }
                }
            });
        }
    }
    
    private void showEmptyState(String message) {
        emptyStateTextView.setText(message);
        emptyStateTextView.setVisibility(View.VISIBLE);
        ratingsRecyclerView.setVisibility(View.GONE);
    }
    
    private void hideEmptyState() {
        emptyStateTextView.setVisibility(View.GONE);
        ratingsRecyclerView.setVisibility(View.VISIBLE);
    }
    
    private class RatingAdapter extends RecyclerView.Adapter<RatingAdapter.RatingViewHolder> {
        
        private List<Rating> ratings;
        
        public RatingAdapter(List<Rating> ratings) {
            this.ratings = ratings;
        }
        
        @NonNull
        @Override
        public RatingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_rating, parent, false);
            return new RatingViewHolder(view);
        }
        
        @Override
        public void onBindViewHolder(@NonNull RatingViewHolder holder, int position) {
            Rating rating = ratings.get(position);
            
            holder.userNameTextView.setText(rating.getUserName());
            holder.dateTextView.setText(dateFormat.format(rating.getCreatedAt()));
            holder.ratingBar.setRating(rating.getRating());
            
            if (rating.getComment() != null && !rating.getComment().isEmpty()) {
                holder.commentTextView.setText(rating.getComment());
                holder.commentTextView.setVisibility(View.VISIBLE);
            } else {
                holder.commentTextView.setVisibility(View.GONE);
            }
            
            // Show edit button if this is the current user's rating
            String currentUserId = firebaseHelper.getCurrentUser().getUid();
            if (rating.getUserId().equals(currentUserId)) {
                holder.editButton.setVisibility(View.VISIBLE);
                holder.editButton.setOnClickListener(v -> showAddEditRatingDialog(rating));
            } else {
                holder.editButton.setVisibility(View.GONE);
            }
        }
        
        @Override
        public int getItemCount() {
            return ratings.size();
        }
        
        class RatingViewHolder extends RecyclerView.ViewHolder {
            TextView userNameTextView;
            TextView dateTextView;
            RatingBar ratingBar;
            TextView commentTextView;
            Button editButton;
            
            public RatingViewHolder(@NonNull View itemView) {
                super(itemView);
                
                userNameTextView = itemView.findViewById(R.id.userNameTextView);
                dateTextView = itemView.findViewById(R.id.dateTextView);
                ratingBar = itemView.findViewById(R.id.ratingBar);
                commentTextView = itemView.findViewById(R.id.commentTextView);
                editButton = itemView.findViewById(R.id.editButton);
            }
        }
    }
} 