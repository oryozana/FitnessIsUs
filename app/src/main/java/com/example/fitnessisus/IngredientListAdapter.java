package com.example.fitnessisus;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Locale;

public class IngredientListAdapter extends ArrayAdapter<Ingredient> {

    public IngredientListAdapter(Context context, ArrayList<Ingredient> ingredients){
        super(context, R.layout.list_view_basic_ingredient, ingredients);
    }

    private String formatName(String raw) {
        if (raw == null || raw.isEmpty())
            return "";
        return raw.substring(0, 1).toUpperCase(Locale.getDefault()) + raw.substring(1);
    }

    private String formatOneDecimal(double val) {
        double rounded = Math.round(val * 10.0) / 10.0;
        if (rounded == (long) rounded)
            return String.valueOf((long) rounded);
        return String.valueOf(rounded);
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent){
        Ingredient ingredient = getItem(position);

        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.list_view_basic_ingredient, parent, false);
        }

        ImageView civIngredientImage = convertView.findViewById(R.id.civIngredientImage);
        TextView tvIngredientName = convertView.findViewById(R.id.tvListIngredientName);
        TextView tvIngredientDescription = convertView.findViewById(R.id.tvListIngredientDescription);

        civIngredientImage.setImageResource(ingredient.getImgId());
        tvIngredientName.setText(formatName(ingredient.getName()));
        tvIngredientDescription.setText(
                Math.round(ingredient.getGrams()) + "g • "
                        + Math.round(ingredient.getCalories()) + " kcal • P: "
                        + formatOneDecimal(ingredient.getProteins()) + "g • F: "
                        + formatOneDecimal(ingredient.getFats()) + "g"
        );

        return convertView;
    }
}
