package com.arsiuniversity.fitness.admin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.User;

import java.util.List;

public class UserAdapter extends RecyclerView.Adapter<UserAdapter.UserViewHolder> {

    private final List<User> users;
    private final UserActionListener listener;

    public interface UserActionListener {
        void onEditUser(User user);
        void onDeleteUser(User user);
    }

    public UserAdapter(List<User> users, UserActionListener listener) {
        this.users = users;
        this.listener = listener;
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_admin_user, parent, false);
        return new UserViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        User user = users.get(position);
        holder.bind(user);
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    class UserViewHolder extends RecyclerView.ViewHolder {
        private final TextView nameTextView;
        private final TextView emailTextView;
        private final TextView roleTextView;
        private final TextView documentStatusTextView;
        private final ImageButton editButton;
        private final ImageButton deleteButton;

        public UserViewHolder(@NonNull View itemView) {
            super(itemView);
            nameTextView = itemView.findViewById(R.id.nameTextView);
            emailTextView = itemView.findViewById(R.id.emailTextView);
            roleTextView = itemView.findViewById(R.id.roleTextView);
            documentStatusTextView = itemView.findViewById(R.id.documentStatusTextView);
            editButton = itemView.findViewById(R.id.editButton);
            deleteButton = itemView.findViewById(R.id.deleteButton);
            
            // Set up click listeners
            editButton.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    listener.onEditUser(users.get(position));
                }
            });
            
            deleteButton.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    listener.onDeleteUser(users.get(position));
                }
            });
        }

        public void bind(User user) {
            nameTextView.setText(user.getFullName());
            emailTextView.setText(user.getEmail());
            
            // Set role text based on user role
            String role = "User";
            if (user.isAdmin()) {
                role = "Admin";
            } else if (user.isTrainer()) {
                role = "Trainer";
            } else if (user.isNutritionist()) {
                role = "Nutritionist";
            }
            roleTextView.setText(role);

            // Handle document verification status
            if ((user.isTrainer() || user.isNutritionist()) && 
                user.getEducationalDocUrl() != null && !user.getEducationalDocUrl().isEmpty()) {
                documentStatusTextView.setVisibility(View.VISIBLE);
                documentStatusTextView.setText("Verified");
                documentStatusTextView.setBackgroundColor(0xFF4CAF50); // Green color
            } else if (user.isTrainer() || user.isNutritionist()) {
                documentStatusTextView.setVisibility(View.VISIBLE);
                documentStatusTextView.setText("Not Verified");
                documentStatusTextView.setBackgroundColor(0xFFFF5722); // Orange color
            } else {
                documentStatusTextView.setVisibility(View.GONE);
            }
        }
    }
} 