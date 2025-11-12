package com.arsiuniversity.fitness.fragments.admin;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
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
import com.arsiuniversity.fitness.adapters.AdminMusicAdapter;
import com.arsiuniversity.fitness.model.Music;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class AdminMusicManagementFragment extends Fragment implements AdminMusicAdapter.OnMusicActionListener {

    private RecyclerView recyclerView;
    private TextView emptyStateText;
    private EditText searchEditText;
    private FloatingActionButton addMusicFab;
    
    private AdminMusicAdapter adapter;
    private List<Music> musicList = new ArrayList<>();
    private FirebaseFirestore db;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, 
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_admin_music_management, container, false);
        
        // Set up the action bar
        if (getActivity() instanceof AppCompatActivity) {
            ActionBar actionBar = ((AppCompatActivity) getActivity()).getSupportActionBar();
            if (actionBar != null) {
                actionBar.setTitle(R.string.music_management);
                actionBar.setDisplayHomeAsUpEnabled(true);
            }
        }
        
        // Initialize Firebase
        db = FirebaseFirestore.getInstance();
        
        // Initialize views
        recyclerView = view.findViewById(R.id.musicRecyclerView);
        emptyStateText = view.findViewById(R.id.emptyStateText);
        searchEditText = view.findViewById(R.id.searchEditText);
        addMusicFab = view.findViewById(R.id.addMusicFab);
        
        // Set up RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new AdminMusicAdapter(getContext(), musicList, this);
        recyclerView.setAdapter(adapter);
        
        // Set up search functionality
        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // Not needed
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s.toString());
                updateEmptyState();
            }

            @Override
            public void afterTextChanged(Editable s) {
                // Not needed
            }
        });
        
        // Set up FAB click listener
        addMusicFab.setOnClickListener(v -> navigateToAddMusic());
        
        // Enable options menu
        setHasOptionsMenu(true);
        
        // Load music data
        loadMusicData();
        
        return view;
    }
    
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            // Handle back button
            if (getActivity() != null) {
                getActivity().getSupportFragmentManager().popBackStack();
                return true;
            }
        }
        return super.onOptionsItemSelected(item);
    }
    
    private void loadMusicData() {
        // Show loading state
        showLoading(true);
        
        // In a real app, this would be a Firestore query
        db.collection("music")
            .get()
            .addOnCompleteListener(task -> {
                showLoading(false);
                
                if (task.isSuccessful()) {
                    musicList.clear();
                    
                    for (QueryDocumentSnapshot document : task.getResult()) {
                        Music music = document.toObject(Music.class);
                        music.setId(document.getId());
                        musicList.add(music);
                    }
                    
                    // Update adapter with new data
                    adapter.updateData(musicList);
                    updateEmptyState();
                } else {
                    Toast.makeText(getContext(), "Error loading music data: " + 
                                  task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
            
        // For development/testing, add sample data if we don't have Firestore set up
        if (musicList.isEmpty()) {
            addSampleData();
        }
    }
    
    private void addSampleData() {
        // Add sample music data for testing UI
        musicList.add(new Music("1", "Energize", "Fitness Beats", "https://example.com/music1.mp3", 
                "https://example.com/cover1.jpg", Music.EnergyLevel.HIGH));
        musicList.add(new Music("2", "Calm Flow", "Yoga Tunes", "https://example.com/music2.mp3", 
                "https://example.com/cover2.jpg", Music.EnergyLevel.LOW));
        musicList.add(new Music("3", "Power Up", "Workout Mix", "https://example.com/music3.mp3", 
                "https://example.com/cover3.jpg", Music.EnergyLevel.HIGH));
        musicList.add(new Music("4", "Focus Zone", "Concentration", "https://example.com/music4.mp3", 
                "https://example.com/cover4.jpg", Music.EnergyLevel.MEDIUM));
        
        // Update adapter with sample data
        adapter.updateData(musicList);
        updateEmptyState();
    }
    
    private void updateEmptyState() {
        if (adapter.getItemCount() == 0) {
            recyclerView.setVisibility(View.GONE);
            emptyStateText.setVisibility(View.VISIBLE);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            emptyStateText.setVisibility(View.GONE);
        }
    }
    
    private void showLoading(boolean isLoading) {
        // In a real app, you would show a loading indicator
    }
    
    private void navigateToAddMusic() {
        // Navigate to add music fragment
        if (getActivity() != null) {
            getActivity().getSupportFragmentManager().beginTransaction()
                .replace(R.id.adminFragmentContainer, new AdminAddEditMusicFragment())
                .addToBackStack(null)
                .commit();
        }
    }
    
    @Override
    public void onEditMusic(Music music) {
        // Navigate to edit music fragment
        if (getActivity() != null) {
            Bundle args = new Bundle();
            args.putSerializable("music", music);
            
            AdminAddEditMusicFragment fragment = new AdminAddEditMusicFragment();
            fragment.setArguments(args);
            
            getActivity().getSupportFragmentManager().beginTransaction()
                .replace(R.id.adminFragmentContainer, fragment)
                .addToBackStack(null)
                .commit();
        }
    }
    
    @Override
    public void onDeleteMusic(Music music) {
        // Show confirmation dialog
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle(R.string.delete_music)
               .setMessage(R.string.confirm_delete_music)
               .setPositiveButton(R.string.delete_music, (dialog, which) -> {
                   deleteMusicFromDatabase(music);
               })
               .setNegativeButton(R.string.cancel, (dialog, which) -> {
                   dialog.dismiss();
               })
               .show();
    }
    
    private void deleteMusicFromDatabase(Music music) {
        // In a real app, this would delete from Firestore
        db.collection("music").document(music.getId())
            .delete()
            .addOnSuccessListener(aVoid -> {
                Toast.makeText(getContext(), "Music deleted successfully", Toast.LENGTH_SHORT).show();
                musicList.remove(music);
                adapter.updateData(musicList);
                updateEmptyState();
            })
            .addOnFailureListener(e -> {
                Toast.makeText(getContext(), "Error deleting music: " + e.getMessage(), 
                               Toast.LENGTH_SHORT).show();
            });
            
        // For testing without Firestore
        musicList.remove(music);
        adapter.updateData(musicList);
        updateEmptyState();
    }
} 