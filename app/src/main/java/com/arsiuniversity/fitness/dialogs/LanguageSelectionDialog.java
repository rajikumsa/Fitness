package com.arsiuniversity.fitness.dialogs;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ListView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import com.arsiuniversity.fitness.R;
import com.arsiuniversity.fitness.adapters.LanguageAdapter;
import com.arsiuniversity.fitness.utils.LocaleHelper;
import java.util.ArrayList;
import java.util.List;

public class LanguageSelectionDialog extends DialogFragment {
    private OnLanguageSelectedListener listener;

    public interface OnLanguageSelectedListener {
        void onLanguageSelected(String languageCode);
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        try {
            listener = (OnLanguageSelectedListener) context;
        } catch (ClassCastException e) {
            throw new ClassCastException(context + " must implement OnLanguageSelectedListener");
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        LayoutInflater inflater = requireActivity().getLayoutInflater();
        View view = inflater.inflate(R.layout.dialog_language_selection, null);

        List<LanguageAdapter.Language> languages = new ArrayList<>();
        languages.add(new LanguageAdapter.Language(
            getString(R.string.language_english),
            LocaleHelper.ENGLISH,
            R.drawable.ic_flag_english
        ));
        languages.add(new LanguageAdapter.Language(
            getString(R.string.language_amharic),
            LocaleHelper.AMHARIC,
            R.drawable.ic_flag_ethiopia
        ));
        languages.add(new LanguageAdapter.Language(
            getString(R.string.language_oromifa),
            LocaleHelper.OROMIFA,
            R.drawable.ic_flag_oromia
        ));

        LanguageAdapter adapter = new LanguageAdapter(requireContext(), languages);
        ListView listView = view.findViewById(R.id.languageList);
        listView.setAdapter(adapter);

        listView.setOnItemClickListener((parent, view1, position, id) -> {
            LanguageAdapter.Language language = adapter.getItem(position);
            if (language != null && listener != null) {
                listener.onLanguageSelected(language.getCode());
            }
            dismiss();
        });

        builder.setView(view)
               .setTitle(R.string.change_language)
               .setNegativeButton(android.R.string.cancel, (dialog, id) -> dismiss());

        return builder.create();
    }
}
