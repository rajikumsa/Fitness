package com.arsiuniversity.fitness.fragments;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.IBinder;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.View;
import android.view.ViewGroup;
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
import com.arsiuniversity.fitness.adapters.MusicAdapter;
import com.arsiuniversity.fitness.model.Music;
import com.arsiuniversity.fitness.services.MusicService;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class MusicFragment extends Fragment implements MusicAdapter.OnMusicItemClickListener {

    private RecyclerView recyclerView;
    private TabLayout tabLayout;
    private TextView emptyStateText;
    private MusicAdapter musicAdapter;
    private int currentPlayingPosition = -1;
    
    // Music service
    private MusicService musicService;
    private boolean serviceBound = false;
    private Intent playIntent;
    
    // Music data
    private List<Music> allMusic = new ArrayList<>();
    private List<Music> filteredMusic = new ArrayList<>();
    private boolean showingUserHomeOnly = false;
    private FirebaseFirestore db;
    private FirebaseAuth firebaseAuth;
    
    // Service connection
    private ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            MusicService.MusicBinder binder = (MusicService.MusicBinder) service;
            musicService = binder.getService();
            serviceBound = true;
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            serviceBound = false;
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_music, container, false);
        
        // Set up the action bar
        if (getActivity() != null && getActivity() instanceof AppCompatActivity) {
            ActionBar actionBar = ((AppCompatActivity) getActivity()).getSupportActionBar();
            if (actionBar != null) {
                actionBar.setTitle(R.string.music);
                actionBar.setDisplayHomeAsUpEnabled(true);
            }
        }
        
        // Initialize Firebase
        db = FirebaseFirestore.getInstance();
        firebaseAuth = FirebaseAuth.getInstance();
        
        // Initialize views
        recyclerView = view.findViewById(R.id.musicRecyclerView);
        tabLayout = view.findViewById(R.id.energyTabLayout);
        emptyStateText = view.findViewById(R.id.emptyStateText);
        
        // Set up RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        musicAdapter = new MusicAdapter(getContext(), filteredMusic, this);
        recyclerView.setAdapter(musicAdapter);
        
        // Set up tabs for energy levels
        setupTabs();
        
        // Load music data from Firestore
        loadMusicData();
        
        // Check if MainActivity has the service already bound
        if (getActivity() instanceof com.arsiuniversity.fitness.MainActivity) {
            com.arsiuniversity.fitness.MainActivity mainActivity = (com.arsiuniversity.fitness.MainActivity) getActivity();
            if (mainActivity.isMusicServiceBound()) {
                // Use the existing service
                musicService = mainActivity.getMusicService();
                serviceBound = true;
            } else {
                // Start and bind to the music service
                if (playIntent == null) {
                    playIntent = new Intent(getActivity(), MusicService.class);
                    getActivity().bindService(playIntent, serviceConnection, Context.BIND_AUTO_CREATE);
                    getActivity().startService(playIntent);
                }
            }
        } else {
            // Start and bind to the music service
            if (playIntent == null) {
                playIntent = new Intent(getActivity(), MusicService.class);
                getActivity().bindService(playIntent, serviceConnection, Context.BIND_AUTO_CREATE);
                getActivity().startService(playIntent);
            }
        }
        
        // Set options menu
        setHasOptionsMenu(true);
        
        return view;
    }
    
    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
        inflater.inflate(R.menu.music_menu, menu);
        
        // Set the correct title for the toggle action based on current state
        MenuItem toggleItem = menu.findItem(R.id.action_toggle_home);
        if (toggleItem != null) {
            toggleItem.setTitle(showingUserHomeOnly ? 
                    R.string.show_all_music : R.string.show_home_music);
        }
        
        super.onCreateOptionsMenu(menu, inflater);
    }
    
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int itemId = item.getItemId();
        
        if (itemId == android.R.id.home) {
            // Handle back button
            if (getActivity() != null) {
                getActivity().getSupportFragmentManager().popBackStack();
                return true;
            }
        } else if (itemId == R.id.action_toggle_home) {
            // Toggle between all music and user's home music
            showingUserHomeOnly = !showingUserHomeOnly;
            // Update menu item title
            item.setTitle(showingUserHomeOnly ? 
                    R.string.show_all_music : R.string.show_home_music);
            // Reapply filters
            filterMusic(getCurrentEnergyLevel());
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
    
    private void setupTabs() {
        // Add tabs for All, Low, Medium, High energy levels
        tabLayout.addTab(tabLayout.newTab().setText(R.string.all));
        tabLayout.addTab(tabLayout.newTab().setText(R.string.low_energy));
        tabLayout.addTab(tabLayout.newTab().setText(R.string.medium_energy));
        tabLayout.addTab(tabLayout.newTab().setText(R.string.high_energy));
        
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                // Filter music based on selected tab
                Music.EnergyLevel energyLevel = null;
                
                switch (tab.getPosition()) {
                    case 0: // All
                        break;
                    case 1: // Low
                        energyLevel = Music.EnergyLevel.LOW;
                        break;
                    case 2: // Medium
                        energyLevel = Music.EnergyLevel.MEDIUM;
                        break;
                    case 3: // High
                        energyLevel = Music.EnergyLevel.HIGH;
                        break;
                }
                
                filterMusic(energyLevel);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
                // Not needed
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
                // Same as onTabSelected
                onTabSelected(tab);
            }
        });
    }
    
    private Music.EnergyLevel getCurrentEnergyLevel() {
        int position = tabLayout.getSelectedTabPosition();
        switch (position) {
            case 1:
                return Music.EnergyLevel.LOW;
            case 2:
                return Music.EnergyLevel.MEDIUM;
            case 3:
                return Music.EnergyLevel.HIGH;
            default:
                return null;
        }
    }
    
    private void loadMusicData() {
        // Show loading state
        showLoading(true);
        
        // Clear existing data
        allMusic.clear();
        
        // Query Firestore for music data
        db.collection("music")
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                if (queryDocumentSnapshots != null && !queryDocumentSnapshots.isEmpty()) {
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        // Convert document to Music object
                        String id = document.getId();
                        String title = document.getString("title");
                        String artist = document.getString("artist");
                        String url = document.getString("url");
                        String imageUrl = document.getString("imageUrl");
                        String energyLevelStr = document.getString("energyLevel");
                        long duration = document.getLong("duration") != null ? 
                                document.getLong("duration") : 0;
                        boolean isFavorite = document.getBoolean("favorite") != null ? 
                                document.getBoolean("favorite") : false;
                        boolean inUserHome = document.getBoolean("inUserHome") != null ? 
                                document.getBoolean("inUserHome") : false;
                        String cloudinaryPublicId = document.getString("cloudinaryPublicId");
                        
                        Music.EnergyLevel energyLevel;
                        try {
                            energyLevel = Music.EnergyLevel.valueOf(energyLevelStr);
                        } catch (Exception e) {
                            // Default to MEDIUM if parsing fails
                            energyLevel = Music.EnergyLevel.MEDIUM;
                        }
                        
                        Music music = new Music(id, title, artist, url, imageUrl, energyLevel);
                        music.setDuration(duration);
                        music.setFavorite(isFavorite);
                        music.setInUserHome(inUserHome);
                        music.setCloudinaryPublicId(cloudinaryPublicId != null ? cloudinaryPublicId : "");
                        
                        allMusic.add(music);
                    }
                    
                    // Apply initial filter
                    filterMusic(null);
                    
                    // Hide loading
                    showLoading(false);
                } else {
                    // No music found
                    showEmptyState(true);
                }
            })
            .addOnFailureListener(e -> {
                // Handle error
                Toast.makeText(getContext(), "Error loading music: " + e.getMessage(), 
                               Toast.LENGTH_SHORT).show();
                showEmptyState(true);
            });
    }
    
    private void filterMusic(Music.EnergyLevel energyLevel) {
        // Clear filtered list
        filteredMusic.clear();
        
        // Apply energy level filter
            for (Music music : allMusic) {
            boolean energyMatches = energyLevel == null || music.getEnergyLevel() == energyLevel;
            boolean homeMatches = !showingUserHomeOnly || music.isInUserHome();
            
            if (energyMatches && homeMatches) {
                    filteredMusic.add(music);
            }
        }
        
        // Update adapter and empty state
        musicAdapter.notifyDataSetChanged();
        showEmptyState(filteredMusic.isEmpty());
    }
    
    private void showLoading(boolean isLoading) {
        // TODO: Implement loading indicator
    }
    
    private void showEmptyState(boolean isEmpty) {
        if (isEmpty) {
            emptyStateText.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
            
            // Set appropriate message based on filters
            if (showingUserHomeOnly) {
                emptyStateText.setText(R.string.no_home_music_found);
            } else {
                emptyStateText.setText(R.string.no_music_found);
            }
        } else {
            emptyStateText.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }
    
    @Override
    public void onMusicItemClick(int position, Music music) {
        // Play the selected music using our service
        if (serviceBound) {
            // If same track is clicked again, toggle play/pause
            if (position == currentPlayingPosition) {
                if (musicService.isPlaying()) {
                    musicService.pauseMusic();
                    musicAdapter.setPlayingPosition(-1);
                } else {
                    musicService.resumeMusic();
                    musicAdapter.setPlayingPosition(position);
                }
            } else {
                // New track selected
                musicService.playMusic(music);
                
                // Update playing position
                currentPlayingPosition = position;
                musicAdapter.setPlayingPosition(position);
                
                Toast.makeText(getContext(), "Playing: " + music.getTitle(), Toast.LENGTH_SHORT).show();
            }
        }
    }
    
    @Override
    public void onFavoriteClick(int position, Music music) {
        // Toggle favorite status
        music.setFavorite(!music.isFavorite());
        
        // Update in Firestore
        if (music.getId() != null) {
            db.collection("music")
                .document(music.getId())
                .update("favorite", music.isFavorite())
                .addOnSuccessListener(aVoid -> {
                    // Update adapter
        musicAdapter.notifyItemChanged(position);
        
        String message = music.isFavorite() ? 
                "Added to favorites: " + music.getTitle() :
                "Removed from favorites: " + music.getTitle();
        Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    // Revert on failure
                    music.setFavorite(!music.isFavorite());
                    Toast.makeText(getContext(), "Error updating favorite status: " + e.getMessage(), 
                                   Toast.LENGTH_SHORT).show();
                });
        }
    }
    
    @Override
    public void onStart() {
        super.onStart();
        // Check if we can get service from MainActivity
        if (getActivity() instanceof com.arsiuniversity.fitness.MainActivity) {
            com.arsiuniversity.fitness.MainActivity mainActivity = (com.arsiuniversity.fitness.MainActivity) getActivity();
            if (mainActivity.isMusicServiceBound()) {
                musicService = mainActivity.getMusicService();
                serviceBound = true;
                
                // Update UI based on current playing status
                if (musicService.isPlaying() && musicService.getCurrentMusic() != null) {
                    updatePlayingUI(musicService.getCurrentMusic());
                }
                return;
            }
        }
        
        // Otherwise, connect to the service when fragment starts
        if (playIntent == null) {
            playIntent = new Intent(getActivity(), MusicService.class);
            getActivity().bindService(playIntent, serviceConnection, Context.BIND_AUTO_CREATE);
            getActivity().startService(playIntent);
        }
    }
    
    // Helper method to update UI when a song is playing
    private void updatePlayingUI(Music currentMusic) {
        if (currentMusic != null) {
            for (int i = 0; i < filteredMusic.size(); i++) {
                if (filteredMusic.get(i).getId().equals(currentMusic.getId())) {
                    currentPlayingPosition = i;
                    musicAdapter.setPlayingPosition(i);
                    break;
                }
            }
        }
    }
    
    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        
        // Set title in action bar
        if (context instanceof AppCompatActivity) {
            ActionBar actionBar = ((AppCompatActivity) context).getSupportActionBar();
            if (actionBar != null) {
                actionBar.setTitle(R.string.music);
            }
        }
    }
    
    @Override
    public void onResume() {
        super.onResume();
        // Update UI if we are bound to the service
        if (serviceBound && musicService.isPlaying()) {
            updatePlayingUI(musicService.getCurrentMusic());
        }
    }
    
    @Override
    public void onPause() {
        super.onPause();
        // We don't stop music anymore when pausing the fragment
    }
    
    @Override
    public void onDestroy() {
        super.onDestroy();
        // Unbind from the service, but don't stop it
        if (serviceBound && playIntent != null) {
            getActivity().unbindService(serviceConnection);
            serviceBound = false;
        }
    }
} 