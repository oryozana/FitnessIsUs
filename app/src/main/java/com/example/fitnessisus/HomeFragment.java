package com.example.fitnessisus;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Calendar;

public class HomeFragment extends Fragment implements View.OnClickListener {

    private TextView tvTotalProteinsMain, tvTotalFatsMain, tvTotalCaloriesMain;
    private ListView lvBreakfastMeals, lvLunchMeals, lvDinnerMeals;
    private Button btSelectDailyMenuDate;
    private TextView tvDailyMenusDates;

    private DailyMenu todayMenu = DailyMenu.getTodayMenu();

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvTotalCaloriesMain = view.findViewById(R.id.tvTotalCaloriesMain);
        tvTotalProteinsMain = view.findViewById(R.id.tvTotalProteinsMain);
        tvTotalFatsMain = view.findViewById(R.id.tvTotalFatsMain);

        lvBreakfastMeals = view.findViewById(R.id.lvBreakfastMeals);
        lvLunchMeals = view.findViewById(R.id.lvLunchMeals);
        lvDinnerMeals = view.findViewById(R.id.lvDinnerMeals);

        tvDailyMenusDates = view.findViewById(R.id.tvDailyMenusDates);
        btSelectDailyMenuDate = view.findViewById(R.id.btSelectDailyMenuDate);
        btSelectDailyMenuDate.setOnClickListener(this);

        updateMealsIfNeeded();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getActivity() instanceof MainActivity)
            ((MainActivity) getActivity()).updateHomeHeaderVisibility(true);
        updateMealsIfNeeded();
    }

    public void showDatePickerForChoosingTodayMenu() {
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(getActivity(),
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd_MM_yyyy");
                    LocalDateTime tmp = LocalDateTime.of(selectedYear, selectedMonth + 1, selectedDay, 0, 0);
                    String targetDate = tmp.format(dtf);

                    DailyMenu.setTodayMenu(DailyMenu.getTodayMenuFromAllDailyMenus(targetDate));
                    updateMealsIfNeeded();
                }, year, month, dayOfMonth);

        datePickerDialog.getDatePicker().setMaxDate(calendar.getTimeInMillis());

        String[] oldestDailyMenu = DailyMenu.getTheOldestDailyMenuDate().split("_");
        int oldestDay = FormatUtils.parseInt(oldestDailyMenu[0], dayOfMonth);
        int oldestMonth = FormatUtils.parseInt(oldestDailyMenu[1], month + 1);
        int oldestYear = FormatUtils.parseInt(oldestDailyMenu[2], year);

        calendar.set(oldestYear, oldestMonth - 1, oldestDay);
        datePickerDialog.getDatePicker().setMinDate(calendar.getTimeInMillis());
        datePickerDialog.show();
    }

    public void removeMealFromDailyMenuAlertDialog(Meal meal, String mealType) {
        new AlertDialog.Builder(requireActivity())
                .setTitle("Delete meal?")
                .setMessage("Remove \"" + FormatUtils.capitalize(meal.getName()) + "\" from " + mealType + "?")
                .setIcon(R.drawable.ic_delete_icon)
                .setCancelable(true)
                .setPositiveButton("Delete", (dialog, which) -> {
                    Toast.makeText(getActivity(), FormatUtils.capitalize(meal.getName()) + " deleted.", Toast.LENGTH_SHORT).show();
                    todayMenu.removeMeal(meal, mealType);
                    updateMealsIfNeeded();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    public void updateMealsIfNeeded() {
        todayMenu = DailyMenu.getTodayMenu();
        if (todayMenu == null)
            return;

        todayMenu.correctNutritiousValues();
        DailyMenu.saveDailyMenuIntoFile(todayMenu, getActivity());

        String currentDate = DateTimeFormatter.ofPattern("dd_MM_yyyy").format(LocalDateTime.now());
        if (todayMenu.getDate().equals(currentDate))
            tvDailyMenusDates.setText("Today's Meals");
        else
            tvDailyMenusDates.setText("Meals: " + todayMenu.getDate().replace("_", "/"));

        new UploadInfoTask(getActivity()).execute();

        bindMealSection(lvBreakfastMeals, todayMenu.hasBreakfast() ? todayMenu.getBreakfastAsMealsTypeOnly() : null, "Breakfast");
        bindMealSection(lvLunchMeals, todayMenu.hasLunch() ? todayMenu.getLunchAsMealsTypeOnly() : null, "Lunch");
        bindMealSection(lvDinnerMeals, todayMenu.hasDinner() ? todayMenu.getDinnerAsMealsTypeOnly() : null, "Dinner");

        updateDailyTotals();
    }

    private void bindMealSection(ListView listView, ArrayList<Meal> meals, String mealType) {
        if (meals == null || meals.isEmpty()) {
            listView.setVisibility(View.GONE);
            return;
        }

        listView.setVisibility(View.VISIBLE);
        MealCirclesListAdapter adapter = new MealCirclesListAdapter(getActivity(), meals);
        listView.setAdapter(adapter);

        listView.setOnItemClickListener((parent, view, position, id) -> {
            Meal selectedItem = (Meal) parent.getItemAtPosition(position);
            MealOverviewFragment overview = new MealOverviewFragment(selectedItem, mealType);
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.mainActivityFrameLayout, overview)
                    .commit();
        });

        listView.setOnItemLongClickListener((parent, view, position, id) -> {
            Meal selectedItem = (Meal) parent.getItemAtPosition(position);
            removeMealFromDailyMenuAlertDialog(selectedItem, mealType);
            return true;
        });

        int visibleRows = Math.min(meals.size(), 3);
        int totalHeight = 0;
        for (int i = 0; i < visibleRows; i++) {
            View listItem = adapter.getView(i, null, listView);
            listItem.measure(0, 0);
            totalHeight += listItem.getMeasuredHeight();
        }
        ViewGroup.LayoutParams params = listView.getLayoutParams();
        params.height = totalHeight + (listView.getDividerHeight() * visibleRows);
        listView.setLayoutParams(params);
    }

    private void updateDailyTotals() {
        long ateCal = Math.round(todayMenu.getTotalCalories());
        long atePro = Math.round(todayMenu.getTotalProteins());
        long ateFat = Math.round(todayMenu.getTotalFats());

        Plan plan = User.getCurrentUser() != null ? Plan.receivePlanFromDate(todayMenu.getDate()) : null;
        if (plan != null && plan.getTargetCalories() > 0) {
            long targetCal = Math.round(plan.getTargetCalories());
            long targetPro = Math.round(plan.getTargetProteins());
            long targetFat = Math.round(plan.getTargetFats());
            boolean isBulk = "Gain weight".equalsIgnoreCase(plan.getGoal());

            tvTotalCaloriesMain.setText(formatMacroLine("Calories", ateCal, targetCal, "kcal", isBulk));
            tvTotalProteinsMain.setText(formatMacroLine("Protein", atePro, targetPro, "g", true));
            tvTotalFatsMain.setText(formatMacroLine("Fats", ateFat, targetFat, "g", isBulk));
        } else {
            tvTotalCaloriesMain.setText("Calories: " + ateCal + " kcal");
            tvTotalProteinsMain.setText("Protein: " + atePro + " g");
            tvTotalFatsMain.setText("Fats: " + ateFat + " g");
        }
    }

    private String formatMacroLine(String label, long ate, long target, String unit, boolean positiveOnHit) {
        long diff = target - ate;
        if (diff >= 0) {
            return label + ": " + ate + " / " + target + " " + unit + " (" + diff + " left)";
        }
        long extra = -diff;
        if (positiveOnHit) {
            return label + ": " + ate + " / " + target + " " + unit + " (Goal hit! +" + extra + ")";
        }
        return label + ": " + ate + " / " + target + " " + unit + " (+" + extra + " over)";
    }

    @Override
    public void onClick(View v) {
        if (v.getId() == btSelectDailyMenuDate.getId())
            showDatePickerForChoosingTodayMenu();
    }
}
