package com.example.fitnessisus;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import java.util.function.Consumer;

public final class PlanGeneratorDialog {

    private PlanGeneratorDialog() {
    }

    public static void show(Context context, String initialWeight, Consumer<Plan> onPlanSelected) {
        View dialogView = LayoutInflater.from(context).inflate(R.layout.alert_dialog_generate_plan, null);

        LinearLayout formLayout = dialogView.findViewById(R.id.generatePlansLinearLayout);
        EditText etAge = dialogView.findViewById(R.id.etGetAge);
        EditText etHeight = dialogView.findViewById(R.id.etGetHeight);
        EditText etWeight = dialogView.findViewById(R.id.etGetWeight);
        if (initialWeight != null && !initialWeight.trim().isEmpty())
            etWeight.setText(initialWeight.trim());

        Spinner sActivity = dialogView.findViewById(R.id.sHowActiveAreYou);
        RadioGroup rgGender = dialogView.findViewById(R.id.rgChooseGender);
        Button btGenerate = dialogView.findViewById(R.id.btGeneratePlans);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                context, android.R.layout.simple_spinner_dropdown_item, Plan.activeLevelOptions);
        sActivity.setAdapter(adapter);

        LinearLayout previewLayout = dialogView.findViewById(R.id.showPlansLinearLayout);
        TextView tvName = dialogView.findViewById(R.id.tvPlanName);
        TextView tvCalories = dialogView.findViewById(R.id.tvPlanCalories);
        TextView tvProteins = dialogView.findViewById(R.id.tvPlanProteins);
        TextView tvFats = dialogView.findViewById(R.id.tvPlanFats);
        ImageButton ibtPrevious = dialogView.findViewById(R.id.ibtPreviousPlan);
        TextView tvCounter = dialogView.findViewById(R.id.tvPlanNumberOutOf);
        ImageButton ibtNext = dialogView.findViewById(R.id.ibtNextPlan);
        Button btChoose = dialogView.findViewById(R.id.btChoosePlan);
        Button btCancel = dialogView.findViewById(R.id.btCancelPlan);

        AlertDialog dialog = new AlertDialog.Builder(context).setView(dialogView).create();

        final Plan[] plans = new Plan[3];
        final int[] index = {0};

        Runnable renderCurrent = () -> {
            Plan plan = plans[index[0]];
            tvName.setText("Plan: " + plan.getGoal());
            tvCalories.setText("Calories: " + Math.round(plan.getTargetCalories()) + " kcal");
            tvProteins.setText("Protein: " + Math.round(plan.getTargetProteins()) + " g");
            tvFats.setText("Fats: " + Math.round(plan.getTargetFats()) + " g");
            tvCounter.setText("Plan " + (index[0] + 1) + " of " + plans.length);
            ibtPrevious.setVisibility(index[0] > 0 ? View.VISIBLE : View.INVISIBLE);
            ibtNext.setVisibility(index[0] < plans.length - 1 ? View.VISIBLE : View.INVISIBLE);
        };

        btGenerate.setOnClickListener(v -> {
            String weightText = etWeight.getText().toString().trim();
            String heightText = etHeight.getText().toString().trim();
            String ageText = etAge.getText().toString().trim();
            Object selected = sActivity.getSelectedItem();
            String activeLevel = selected != null ? selected.toString() : null;

            if (!validateInputs(context, weightText, heightText, ageText, activeLevel))
                return;

            double weight = FormatUtils.parseDouble(weightText, -1);
            double height = FormatUtils.parseDouble(heightText, -1);
            int age = FormatUtils.parseInt(ageText, -1);
            String gender = rgGender.getCheckedRadioButtonId() == R.id.rbChooseMale ? "Male" : "Female";

            plans[0] = new Plan("Lose weight", gender, weight, height, age, activeLevel);
            plans[1] = new Plan("Maintain weight", gender, weight, height, age, activeLevel);
            plans[2] = new Plan("Gain weight", gender, weight, height, age, activeLevel);
            index[0] = 0;

            formLayout.setVisibility(View.GONE);
            previewLayout.setVisibility(View.VISIBLE);

            InputMethodManager imm = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null)
                imm.hideSoftInputFromWindow(v.getWindowToken(), 0);

            renderCurrent.run();
        });

        ibtPrevious.setOnClickListener(v -> {
            if (index[0] > 0) {
                index[0]--;
                renderCurrent.run();
            }
        });

        ibtNext.setOnClickListener(v -> {
            if (index[0] < plans.length - 1) {
                index[0]++;
                renderCurrent.run();
            }
        });

        btChoose.setOnClickListener(v -> {
            Plan chosen = plans[index[0]];
            Toast.makeText(context, chosen.getGoal() + " plan selected!", Toast.LENGTH_SHORT).show();
            if (onPlanSelected != null)
                onPlanSelected.accept(chosen);
            dialog.dismiss();
        });

        btCancel.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private static boolean validateInputs(Context context, String weightText, String heightText, String ageText, String activeLevel) {
        if (weightText.isEmpty() || heightText.isEmpty() || ageText.isEmpty()) {
            Toast.makeText(context, "One or more of the fields is empty.", Toast.LENGTH_SHORT).show();
            return false;
        }

        double weight = FormatUtils.parseDouble(weightText, -1);
        if (weight <= 0 || weight >= 500) {
            Toast.makeText(context, "Starting weight should be between 0 to 500 kg.", Toast.LENGTH_SHORT).show();
            return false;
        }

        double height = FormatUtils.parseDouble(heightText, -1);
        if (height <= 50 || height >= 250) {
            Toast.makeText(context, "Height should be between 50 to 250 cm.", Toast.LENGTH_SHORT).show();
            return false;
        }

        int age = FormatUtils.parseInt(ageText, -1);
        if (age <= 0 || age >= 120) {
            Toast.makeText(context, "Age should be between 0 to 120 years.", Toast.LENGTH_SHORT).show();
            return false;
        }

        if (activeLevel == null) {
            Toast.makeText(context, "Choose an active level first.", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }
}
