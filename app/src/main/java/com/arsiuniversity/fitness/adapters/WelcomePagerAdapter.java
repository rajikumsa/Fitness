package com.arsiuniversity.fitness.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.arsiuniversity.fitness.R;

public class WelcomePagerAdapter extends RecyclerView.Adapter<WelcomePagerAdapter.WelcomeViewHolder> {
    private final Context context;
    private final int[] images = {
        R.drawable.welcome_workout,
        R.drawable.welcome_nutrition,
        R.drawable.welcome_progress
    };
    
    private final int[] titles = {
        R.string.welcome_title,
        R.string.nutrition_title,
        R.string.progress_title
    };
    
    private final int[] descriptions = {
        R.string.welcome_desc,
        R.string.nutrition_desc,
        R.string.progress_desc
    };

    public WelcomePagerAdapter(Context context) {
        this.context = context;
    }

    @NonNull
    @Override
    public WelcomeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_welcome_page, parent, false);
        return new WelcomeViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull WelcomeViewHolder holder, int position) {
        holder.imageView.setImageResource(images[position]);
        holder.titleView.setText(titles[position]);
        holder.descriptionView.setText(descriptions[position]);
    }

    @Override
    public int getItemCount() {
        return images.length;
    }

    static class WelcomeViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;
        TextView titleView;
        TextView descriptionView;

        WelcomeViewHolder(@NonNull View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.welcomeImage);
            titleView = itemView.findViewById(R.id.welcomeTitle);
            descriptionView = itemView.findViewById(R.id.welcomeDescription);
        }
    }
}
