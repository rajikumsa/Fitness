package com.arsiuniversity.fitness.trainer;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.utils.FirebaseHelper;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.CircularProgressIndicator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class TrainerClientsFragment extends Fragment {

    private RecyclerView clientsRecyclerView;
    private CircularProgressIndicator progressIndicator;
    private TextView emptyStateTextView;
    private ClientAdapter clientAdapter;
    private FirebaseHelper firebaseHelper;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_trainer_clients, container, false);
        
        // Initialize Firebase helper
        firebaseHelper = FirebaseHelper.getInstance();
        
        // Initialize views
        initializeViews(view);
        
        // Setup RecyclerView
        setupRecyclerView();
        
        // Load clients
        loadClients();
        
        return view;
    }

    private void initializeViews(View view) {
        clientsRecyclerView = view.findViewById(R.id.clientsRecyclerView);
        progressIndicator = view.findViewById(R.id.clientsProgressIndicator);
        emptyStateTextView = view.findViewById(R.id.emptyStateTextView);
    }
    
    private void setupRecyclerView() {
        clientsRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        clientAdapter = new ClientAdapter(new ArrayList<>());
        clientsRecyclerView.setAdapter(clientAdapter);
    }
    
    private void loadClients() {
        // Show loading state
        progressIndicator.setVisibility(View.VISIBLE);
        clientsRecyclerView.setVisibility(View.GONE);
        emptyStateTextView.setVisibility(View.GONE);
        
        // Check if Firebase is authenticated
        if (!firebaseHelper.isUserAuthenticated()) {
            showEmptyState("Authentication required to view clients");
            progressIndicator.setVisibility(View.GONE);
            return;
        }
        
        // For this demo, we'll use mock data
        // In a real app, you would retrieve clients from Firestore
        List<ClientModel> mockClients = Arrays.asList(
            new ClientModel("1", "John Doe", "Weight Loss", "3 weeks", "Active"),
            new ClientModel("2", "Jane Smith", "Muscle Building", "2 months", "Active"),
            new ClientModel("3", "Robert Johnson", "Cardio Fitness", "1 week", "New"),
            new ClientModel("4", "Lisa Brown", "Flexibility", "5 months", "Active"),
            new ClientModel("5", "Michael Wilson", "General Fitness", "2 weeks", "Inactive")
        );
        
        // Update UI with the mock clients
        progressIndicator.setVisibility(View.GONE);
        
        if (mockClients.isEmpty()) {
            showEmptyState("No clients found");
        } else {
            emptyStateTextView.setVisibility(View.GONE);
            clientsRecyclerView.setVisibility(View.VISIBLE);
            clientAdapter.updateClients(mockClients);
        }
    }
    
    private void showEmptyState(String message) {
        clientsRecyclerView.setVisibility(View.GONE);
        emptyStateTextView.setVisibility(View.VISIBLE);
        emptyStateTextView.setText(message);
    }
    
    /**
     * Model class for client data
     */
    private static class ClientModel {
        private String id;
        private String name;
        private String goal;
        private String duration;
        private String status;
        
        public ClientModel(String id, String name, String goal, String duration, String status) {
            this.id = id;
            this.name = name;
            this.goal = goal;
            this.duration = duration;
            this.status = status;
        }
        
        public String getId() { return id; }
        public String getName() { return name; }
        public String getGoal() { return goal; }
        public String getDuration() { return duration; }
        public String getStatus() { return status; }
    }
    
    /**
     * Adapter for clients RecyclerView
     */
    private class ClientAdapter extends RecyclerView.Adapter<ClientAdapter.ClientViewHolder> {
        
        private List<ClientModel> clients;
        
        public ClientAdapter(List<ClientModel> clients) {
            this.clients = clients;
        }
        
        public void updateClients(List<ClientModel> newClients) {
            this.clients = newClients;
            notifyDataSetChanged();
        }
        
        @NonNull
        @Override
        public ClientViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_client, parent, false);
            return new ClientViewHolder(view);
        }
        
        @Override
        public void onBindViewHolder(@NonNull ClientViewHolder holder, int position) {
            ClientModel client = clients.get(position);
            
            holder.nameTextView.setText(client.getName());
            holder.goalTextView.setText("Goal: " + client.getGoal());
            holder.durationTextView.setText("Duration: " + client.getDuration());
            holder.statusTextView.setText("Status: " + client.getStatus());
            
            // Set status text color based on status
            if ("Active".equals(client.getStatus())) {
                holder.statusTextView.setTextColor(getResources().getColor(R.color.colorPrimary));
            } else if ("New".equals(client.getStatus())) {
                holder.statusTextView.setTextColor(getResources().getColor(R.color.energy_medium));
            } else {
                holder.statusTextView.setTextColor(getResources().getColor(R.color.grey));
            }
            
            // Set up click listener for the card
            holder.clientCard.setOnClickListener(v -> {
                if (getContext() != null) {
                    Toast.makeText(getContext(), "Client details coming soon!", Toast.LENGTH_SHORT).show();
                    
                    // TODO: Navigate to client detail view or show client detail dialog
                }
            });
        }
        
        @Override
        public int getItemCount() {
            return clients.size();
        }
        
        class ClientViewHolder extends RecyclerView.ViewHolder {
            MaterialCardView clientCard;
            TextView nameTextView;
            TextView goalTextView;
            TextView durationTextView;
            TextView statusTextView;
            
            public ClientViewHolder(@NonNull View itemView) {
                super(itemView);
                clientCard = (MaterialCardView) itemView;
                nameTextView = itemView.findViewById(R.id.clientNameTextView);
                goalTextView = itemView.findViewById(R.id.clientGoalTextView);
                durationTextView = itemView.findViewById(R.id.clientDurationTextView);
                statusTextView = itemView.findViewById(R.id.clientStatusTextView);
            }
        }
    }
} 