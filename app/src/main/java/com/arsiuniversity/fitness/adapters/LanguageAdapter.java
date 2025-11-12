package com.arsiuniversity.fitness.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.arsiuniversity.fitness.R;
import java.util.List;

public class LanguageAdapter extends ArrayAdapter<LanguageAdapter.Language> {
    private final LayoutInflater inflater;

    public LanguageAdapter(@NonNull Context context, @NonNull List<Language> languages) {
        super(context, 0, languages);
        this.inflater = LayoutInflater.from(context);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_language, parent, false);
            holder = new ViewHolder();
            holder.languageName = convertView.findViewById(R.id.languageName);
            holder.languageCode = convertView.findViewById(R.id.languageCode);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Language language = getItem(position);
        if (language != null) {
            holder.languageName.setText(language.getName());
            holder.languageCode.setText(language.getCode());
        }

        return convertView;
    }

    private static class ViewHolder {
        TextView languageName;
        TextView languageCode;
    }

    public static class Language {
        private final String name;
        private final String code;
        private final int flagResourceId;

        public Language(String name, String code, int flagResourceId) {
            this.name = name;
            this.code = code;
            this.flagResourceId = flagResourceId;
        }

        public String getName() {
            return name;
        }

        public String getCode() {
            return code;
        }

        public int getFlagResourceId() {
            return flagResourceId;
        }
    }
}
