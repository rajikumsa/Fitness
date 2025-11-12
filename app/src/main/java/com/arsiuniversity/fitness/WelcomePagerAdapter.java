package com.arsiuniversity.fitness;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

public class WelcomePagerAdapter extends RecyclerView.Adapter<WelcomePagerAdapter.WelcomeViewHolder> {
    private Context context;
    private final int[] images = {
        R.drawable.welcome_workout,
        R.drawable.welcome_nutrition
    };
    private final int[] titles = {
        R.string.welcome_title,
        R.string.nutrition_title
    };
    private final int[] descriptions = {
        R.string.welcome_desc,
        R.string.nutrition_desc
    };

    public WelcomePagerAdapter(Context context) {
        this.context = context;
    }

    @NonNull
    @Override
    public WelcomeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.welcome_page_item, parent, false);
        return new WelcomeViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull WelcomeViewHolder holder, int position) {
        holder.imageView.setImageResource(images[position]);
        holder.titleText.setText(titles[position]);
        holder.descriptionText.setText(descriptions[position]);
    }

    @Override
    public int getItemCount() {
        return titles.length;
    }

    static class WelcomeViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;
        TextView titleText;
        TextView descriptionText;

        WelcomeViewHolder(@NonNull View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.welcomeImage);
            titleText = itemView.findViewById(R.id.welcomeTitle);
            descriptionText = itemView.findViewById(R.id.welcomeDescription);
        }
    }
}
