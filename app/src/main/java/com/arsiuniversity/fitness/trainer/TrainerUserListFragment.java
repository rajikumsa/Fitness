package com.arsiuniversity.fitness.trainer;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.User;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.CircularProgressIndicator;

import java.util.ArrayList;
import java.util.List;

/**
 * Fragment for trainers to view and interact with a list of users
 */
public class TrainerUserListFragment extends Fragment {

    private RecyclerView usersRecyclerView;
    private CircularProgressIndicator progressIndicator;
    private TextView emptyStateTextView;
    private FirebaseHelper firebaseHelper;
    private UserAdapter userAdapter;
    private List<User> usersList = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_trainer_user_list, container, false);
        
        // Initialize Firebase helper
        firebaseHelper = FirebaseHelper.getInstance();
        
        // Initialize views
        initializeViews(view);
        
        // Setup RecyclerView
        setupRecyclerView();
        
        // Load users
        loadUsers();
        
        return view;
    }

    private void initializeViews(View view) {
        usersRecyclerView = view.findViewById(R.id.usersRecyclerView);
        progressIndicator = view.findViewById(R.id.progressIndicator);
        emptyStateTextView = view.findViewById(R.id.emptyStateTextView);
        
        // Update activity title if possible
        if (getActivity() instanceof AppCompatActivity) {
            AppCompatActivity activity = (AppCompatActivity) getActivity();
            if (activity.getSupportActionBar() != null) {
                activity.getSupportActionBar().setTitle("My Clients");
            }
        }
    }
    
    private void setupRecyclerView() {
        userAdapter = new UserAdapter(usersList);
        usersRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        usersRecyclerView.setAdapter(userAdapter);
    }
    
    private void loadUsers() {
        showLoading(true);
        
        // Get all users (we'll filter for regular users only)
        firebaseHelper.getAllUsers(new FirebaseHelper.OnUsersLoadedListener() {
            @Override
            public void onUsersLoaded(List<User> users) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        showLoading(false);
                        
                        // Filter out admins, trainers, and nutritionists - only show regular users
                        List<User> regularUsers = new ArrayList<>();
                        for (User user : users) {
                            if ("user".equals(user.getRole())) {
                                regularUsers.add(user);
                            }
                        }
                        
                        usersList.clear();
                        usersList.addAll(regularUsers);
                        userAdapter.notifyDataSetChanged();
                        
                        if (usersList.isEmpty()) {
                            showEmptyState("No clients found");
                        } else {
                            hideEmptyState();
                        }
                    });
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        showLoading(false);
                        showEmptyState("Failed to load users: " + errorMessage);
                    });
                }
            }
        });
    }
    
    private void showLoading(boolean isLoading) {
        if (progressIndicator != null) {
            progressIndicator.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        }
        
        if (usersRecyclerView != null) {
            usersRecyclerView.setVisibility(isLoading ? View.GONE : View.VISIBLE);
        }
    }
    
    private void showEmptyState(String message) {
        if (emptyStateTextView != null) {
            emptyStateTextView.setText(message);
            emptyStateTextView.setVisibility(View.VISIBLE);
        }
    }
    
    private void hideEmptyState() {
        if (emptyStateTextView != null) {
            emptyStateTextView.setVisibility(View.GONE);
        }
    }
    
    /**
     * Adapter for the users list
     */
    private class UserAdapter extends RecyclerView.Adapter<UserAdapter.UserViewHolder> {
        
        private List<User> users;
        
        public UserAdapter(List<User> users) {
            this.users = users;
        }
        
        @NonNull
        @Override
        public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_user, parent, false);
            return new UserViewHolder(view);
        }
        
        @Override
        public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
            User user = users.get(position);
            
            holder.nameTextView.setText(user.getFullName());
            holder.emailTextView.setText(user.getEmail());
            
            // Set up click listener to navigate to workout plan creation for this user
            holder.userCard.setOnClickListener(v -> navigateToWorkoutPlanCreation(user));
        }
        
        @Override
        public int getItemCount() {
            return users.size();
        }
        
        class UserViewHolder extends RecyclerView.ViewHolder {
            MaterialCardView userCard;
            TextView nameTextView;
            TextView emailTextView;
            
            public UserViewHolder(@NonNull View itemView) {
                super(itemView);
                userCard = (MaterialCardView) itemView;
                nameTextView = itemView.findViewById(R.id.userNameTextView);
                emailTextView = itemView.findViewById(R.id.userEmailTextView);
            }
        }
    }
    
    /**
     * Navigate to 30-day workout plan creation for the selected user
     */
    private void navigateToWorkoutPlanCreation(User user) {
        if (getActivity() != null) {
            // Create bundle with user data
            Bundle args = new Bundle();
            args.putString("userId", user.getUserId());
            args.putString("userName", user.getFullName());
            
            // Create new ThirtyDayWorkoutPlanFragment and pass the arguments
            ThirtyDayWorkoutPlanFragment fragment = new ThirtyDayWorkoutPlanFragment();
            fragment.setArguments(args);
            
            // Navigate to the fragment
            getActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.trainerFragmentContainer, fragment)
                    .addToBackStack(null)
                    .commit();
            
            // Update action bar title
            if (getActivity() instanceof AppCompatActivity) {
                AppCompatActivity activity = (AppCompatActivity) getActivity();
                if (activity.getSupportActionBar() != null) {
                    activity.getSupportActionBar().setTitle("Create Plan for " + user.getFullName());
                }
            }
            
            // Show a toast to confirm
            Toast.makeText(getContext(), "Creating workout plan for " + user.getFullName(), Toast.LENGTH_SHORT).show();
        }
    }
} 