package com.arsiuniversity.fitness.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.Music;
import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;

import java.util.ArrayList;
import java.util.List;

public class AdminMusicAdapter extends RecyclerView.Adapter<AdminMusicAdapter.MusicViewHolder> {

    private Context context;
    private List<Music> musicList;
    private List<Music> filteredList;
    private OnMusicActionListener listener;

    public AdminMusicAdapter(Context context, List<Music> musicList, OnMusicActionListener listener) {
        this.context = context;
        this.musicList = musicList;
        this.filteredList = new ArrayList<>(musicList);
        this.listener = listener;
    }

    @NonNull
    @Override
    public MusicViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_admin_music, parent, false);
        return new MusicViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MusicViewHolder holder, int position) {
        Music music = filteredList.get(position);
        
        // Set music details
        holder.titleTextView.setText(music.getTitle());
        holder.artistTextView.setText(music.getArtist());
        
        // Set energy level badge
        String energyText = music.getEnergyLevel().getDisplayName();
        holder.energyLevelTextView.setText(energyText);
        
        // Set energy level badge color
        int colorRes;
        switch (music.getEnergyLevel()) {
            case LOW:
                colorRes = R.color.energy_low;
                break;
            case MEDIUM:
                colorRes = R.color.energy_medium;
                break;
            case HIGH:
                colorRes = R.color.energy_high;
                break;
            default:
                colorRes = R.color.energy_medium;
        }
        holder.energyLevelTextView.setBackgroundColor(ContextCompat.getColor(context, colorRes));
        
        // Load music cover image with Glide
        Glide.with(context)
            .load(music.getImageUrl())
            .placeholder(R.drawable.ic_music)
            .error(R.drawable.ic_music)
            .apply(RequestOptions.circleCropTransform())
            .into(holder.coverImageView);
            
        // Set click listeners
        holder.editButton.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEditMusic(music);
            }
        });
        
        holder.deleteButton.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDeleteMusic(music);
            }
        });
    }

    @Override
    public int getItemCount() {
        return filteredList.size();
    }
    
    public void updateData(List<Music> newMusicList) {
        this.musicList = newMusicList;
        this.filteredList = new ArrayList<>(newMusicList);
        notifyDataSetChanged();
    }
    
    public void filter(String query) {
        filteredList.clear();
        if (query.isEmpty()) {
            filteredList.addAll(musicList);
        } else {
            String lowerCaseQuery = query.toLowerCase().trim();
            for (Music music : musicList) {
                if (music.getTitle().toLowerCase().contains(lowerCaseQuery) ||
                    music.getArtist().toLowerCase().contains(lowerCaseQuery)) {
                    filteredList.add(music);
                }
            }
        }
        notifyDataSetChanged();
    }

    public class MusicViewHolder extends RecyclerView.ViewHolder {
        ImageView coverImageView;
        TextView titleTextView;
        TextView artistTextView;
        TextView energyLevelTextView;
        ImageButton editButton;
        ImageButton deleteButton;

        public MusicViewHolder(@NonNull View itemView) {
            super(itemView);
            
            coverImageView = itemView.findViewById(R.id.musicCoverImageView);
            titleTextView = itemView.findViewById(R.id.musicTitleTextView);
            artistTextView = itemView.findViewById(R.id.musicArtistTextView);
            energyLevelTextView = itemView.findViewById(R.id.musicEnergyLevelTextView);
            editButton = itemView.findViewById(R.id.editMusicButton);
            deleteButton = itemView.findViewById(R.id.deleteMusicButton);
        }
    }

    public interface OnMusicActionListener {
        void onEditMusic(Music music);
        void onDeleteMusic(Music music);
    }
} 