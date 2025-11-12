package com.arsiuniversity.fitness.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.model.Music;
import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;

import java.util.List;

public class MusicAdapter extends RecyclerView.Adapter<MusicAdapter.MusicViewHolder> {

    private Context context;
    private List<Music> musicList;
    private OnMusicItemClickListener listener;
    private int playingPosition = -1;

    public MusicAdapter(Context context, List<Music> musicList, OnMusicItemClickListener listener) {
        this.context = context;
        this.musicList = musicList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public MusicViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_music, parent, false);
        return new MusicViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MusicViewHolder holder, int position) {
        Music music = musicList.get(position);
        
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
        
        // Set play/pause icon
        if (position == playingPosition) {
            holder.playPauseImageView.setImageResource(R.drawable.ic_pause);
        } else {
            holder.playPauseImageView.setImageResource(R.drawable.ic_play);
        }
        
        // Set favorite icon
        if (music.isFavorite()) {
            holder.favoriteImageView.setImageResource(R.drawable.ic_favorite);
        } else {
            holder.favoriteImageView.setImageResource(R.drawable.ic_favorite_border);
        }
        
        // Load music cover image with Glide
        Glide.with(context)
            .load(music.getImageUrl())
            .placeholder(R.drawable.ic_music)
            .error(R.drawable.ic_music)
            .apply(RequestOptions.circleCropTransform())
            .into(holder.coverImageView);
    }
    @Override
    public int getItemCount() {
        return musicList.size();
    }
    
    public void setPlayingPosition(int position) {
        int previousPosition = playingPosition;
        playingPosition = position;
        
        // Update previous playing item
        if (previousPosition >= 0) {
            notifyItemChanged(previousPosition);
        }
        
        // Update current playing item
        if (position >= 0) {
            notifyItemChanged(position);
        }
    }

    public class MusicViewHolder extends RecyclerView.ViewHolder {
        ImageView coverImageView;
        TextView titleTextView;
        TextView artistTextView;
        TextView energyLevelTextView;
        ImageView playPauseImageView;
        ImageView favoriteImageView;

        public MusicViewHolder(@NonNull View itemView) {
            super(itemView);
            
            coverImageView = itemView.findViewById(R.id.coverImageView);
            titleTextView = itemView.findViewById(R.id.titleTextView);
            artistTextView = itemView.findViewById(R.id.artistTextView);
            energyLevelTextView = itemView.findViewById(R.id.energyLevelTextView);
            playPauseImageView = itemView.findViewById(R.id.playPauseImageView);
            favoriteImageView = itemView.findViewById(R.id.favoriteImageView);
            
            // Set click listeners
            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && listener != null) {
                    listener.onMusicItemClick(position, musicList.get(position));
                }
            });
            
            favoriteImageView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && listener != null) {
                    listener.onFavoriteClick(position, musicList.get(position));
                }
            });
        }
    }

    public interface OnMusicItemClickListener {
        void onMusicItemClick(int position, Music music);
        void onFavoriteClick(int position, Music music);
    }
} 