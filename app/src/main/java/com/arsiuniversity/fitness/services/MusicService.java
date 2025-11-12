package com.arsiuniversity.fitness.services;

import android.app.Service;
import android.content.Intent;
import android.media.MediaPlayer;
import android.os.Binder;
import android.os.IBinder;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.arsiuniversity.fitness.model.Music;

import java.io.IOException;

public class MusicService extends Service implements 
        MediaPlayer.OnPreparedListener,
        MediaPlayer.OnErrorListener,
        MediaPlayer.OnCompletionListener {

    private static final String TAG = "MusicService";
    
    // Media Player
    private MediaPlayer mediaPlayer;
    private Music currentMusic;
    private boolean isPrepared = false;
    private int currentPosition = 0;
    
    // Binder
    private final IBinder musicBinder = new MusicBinder();
    
    public class MusicBinder extends Binder {
        public MusicService getService() {
            return MusicService.this;
        }
    }
    
    @Override
    public void onCreate() {
        super.onCreate();
        // Create MediaPlayer
        mediaPlayer = new MediaPlayer();
        mediaPlayer.setOnPreparedListener(this);
        mediaPlayer.setOnErrorListener(this);
        mediaPlayer.setOnCompletionListener(this);
    }
    
    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return musicBinder;
    }
    
    @Override
    public boolean onUnbind(Intent intent) {
        return super.onUnbind(intent);
    }
    
    @Override
    public void onPrepared(MediaPlayer mp) {
        isPrepared = true;
        mp.start();
    }
    
    @Override
    public boolean onError(MediaPlayer mp, int what, int extra) {
        Log.e(TAG, "Media Player error: " + what + ", " + extra);
        isPrepared = false;
        return false;
    }
    
    @Override
    public void onCompletion(MediaPlayer mp) {
        // Stop when playback completes
        stopMusic();
    }
    
    public void playMusic(Music music) {
        currentMusic = music;
        
        try {
            if (isPrepared) {
                mediaPlayer.stop();
                mediaPlayer.reset();
                isPrepared = false;
            }
            
            mediaPlayer.setDataSource(music.getUrl());
            mediaPlayer.prepareAsync(); // prepare asynchronously
        } catch (IOException e) {
            Log.e(TAG, "Error playing music: " + e.getMessage());
        }
    }
    
    public void pauseMusic() {
        if (mediaPlayer.isPlaying()) {
            currentPosition = mediaPlayer.getCurrentPosition();
            mediaPlayer.pause();
        }
    }
    
    public void resumeMusic() {
        if (isPrepared && !mediaPlayer.isPlaying()) {
            mediaPlayer.seekTo(currentPosition);
            mediaPlayer.start();
        }
    }
    
    public void stopMusic() {
        if (mediaPlayer.isPlaying()) {
            mediaPlayer.stop();
            isPrepared = false;
        }
    }
    
    public boolean isPlaying() {
        return mediaPlayer != null && mediaPlayer.isPlaying();
    }
    
    public Music getCurrentMusic() {
        return currentMusic;
    }
    
    @Override
    public void onDestroy() {
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        super.onDestroy();
    }
} 