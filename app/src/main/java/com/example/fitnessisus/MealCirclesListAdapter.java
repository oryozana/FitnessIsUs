package com.example.fitnessisus;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Locale;

public class MealCirclesListAdapter extends ArrayAdapter<Meal> {
    public MealCirclesListAdapter(Context context, ArrayList<Meal> meals){
        super(context, R.layout.list_view_circles_meal, meals);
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
        Meal meal = getItem(position);

        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.list_view_circles_meal, parent, false);
        }

        TextView tvMealName = convertView.findViewById(R.id.tvCircleListMealName);
        TextView tvMealDescription = convertView.findViewById(R.id.tvCircleListMealDescription);

        tvMealName.setText(formatName(meal.getName()));
        tvMealDescription.setText(
                Math.round(meal.getGrams()) + "g • "
                        + Math.round(meal.getCalories()) + " kcal • P: "
                        + formatOneDecimal(meal.getProteins()) + "g • F: "
                        + formatOneDecimal(meal.getFats()) + "g"
        );

        return convertView;
    }
}
