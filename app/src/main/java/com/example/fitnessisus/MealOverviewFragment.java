package com.example.fitnessisus;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Calendar;

public class MealOverviewFragment extends Fragment implements View.OnClickListener {

    UploadInfoTask uploadInfoTask;

    private String fromWhere;
    private Meal originalMeal;
    private Meal tmpMeal;

    LinearLayout mealOverviewMealSelectorLinearLayout;

    HomeFragment homeFragment = new HomeFragment();
    FoodSelectionFragment foodSelectionFragment = new FoodSelectionFragment();
    CustomMealsFragment customMealsFragment = new CustomMealsFragment();

    TextView tvMealOverviewMealName, tvMealOverviewMealGrams;
    TextView tvMealOverviewMealCalories, tvMealOverviewMealProteins, tvMealOverviewMealFats;

    Button btMealOverviewConfirmMeal, btMealOverviewCancelMeal;

    ListView lvMealOverviewIngredients;
    IngredientListAdapter ingredientsAdapter;

    Spinner sMealOverviewSelectMeal;

    String mealType;
    boolean actNormal = true;

    public MealOverviewFragment() {
        this.fromWhere = "HomeFragment";
    }

    public MealOverviewFragment(String fromWhere, Meal meal){
        this.fromWhere = fromWhere;
        this.tmpMeal = new Meal(meal.getName(), meal.getNeededIngredientsForMeal2());
    }

    public MealOverviewFragment(Meal meal, String mealType){
        fromWhere = "HomeFragment";
        this.mealType = mealType;
        this.originalMeal = meal;
        this.tmpMeal = new Meal(meal.getName(), meal.getNeededIngredientsForMeal2());
    }

    public MealOverviewFragment(Meal customMeal){
        fromWhere = "CustomMealsFragment";
        this.tmpMeal = new Meal(customMeal.getName(), customMeal.getNeededIngredientsForMeal2());
        actNormal = false;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_meal_overview, container, false);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getActivity() instanceof MainActivity)
            ((MainActivity) getActivity()).updateHomeHeaderVisibility(false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (tmpMeal == null) {
            exitMealOverview();
            return;
        }

        if (getActivity() instanceof MainActivity)
            ((MainActivity) getActivity()).updateHomeHeaderVisibility(false);

        tvMealOverviewMealName = (TextView) view.findViewById(R.id.tvMealOverviewMealName);
        tvMealOverviewMealName.setText(FormatUtils.capitalize(tmpMeal.getName()));

        tvMealOverviewMealGrams = (TextView) view.findViewById(R.id.tvMealOverviewMealGrams);
        tvMealOverviewMealGrams.setText("Grams: " + Math.round(tmpMeal.getGrams()) + " g");

        tvMealOverviewMealCalories = (TextView) view.findViewById(R.id.tvMealOverviewMealCalories);
        tvMealOverviewMealCalories.setText("Calories: " + Math.round(tmpMeal.getCalories()) + " kcal");

        tvMealOverviewMealProteins = (TextView) view.findViewById(R.id.tvMealOverviewMealProteins);
        tvMealOverviewMealProteins.setText("Protein: " + Math.round(tmpMeal.getProteins()) + " g");

        tvMealOverviewMealFats = (TextView) view.findViewById(R.id.tvMealOverviewMealFats);
        tvMealOverviewMealFats.setText("Fats: " + Math.round(tmpMeal.getFats()) + " g");

        btMealOverviewConfirmMeal = (Button) view.findViewById(R.id.btMealOverviewConfirmMeal);
        btMealOverviewConfirmMeal.setOnClickListener(this);
        btMealOverviewCancelMeal = (Button) view.findViewById(R.id.btMealOverviewCancelMeal);
        btMealOverviewCancelMeal.setOnClickListener(this);

        lvMealOverviewIngredients = (ListView) view.findViewById(R.id.lvMealOverviewIngredients);

        mealOverviewMealSelectorLinearLayout = (LinearLayout) view.findViewById(R.id.mealOverviewMealSelectorLinearLayout);
        if(fromWhere.equals("CustomMealsFragment") && actNormal)
            mealOverviewMealSelectorLinearLayout.setVisibility(View.GONE);
        if(fromWhere.equals("HomeFragment"))
            mealOverviewMealSelectorLinearLayout.setVisibility(View.GONE);

        sMealOverviewSelectMeal = (Spinner) view.findViewById(R.id.sMealOverviewSelectMeal);
        String[] selectMealOptions = new String[]{"Breakfast", "Lunch", "Dinner"};
        ArrayAdapter<String> alertDialogSelectedMealAdapter = new ArrayAdapter<String>(getActivity(), android.R.layout.simple_spinner_dropdown_item, selectMealOptions);
        sMealOverviewSelectMeal.setAdapter(alertDialogSelectedMealAdapter);
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour >= 18)
            sMealOverviewSelectMeal.setSelection(2);
        else if (hour >= 12)
            sMealOverviewSelectMeal.setSelection(1);
        else
            sMealOverviewSelectMeal.setSelection(0);

        setIngredientListViewAdapters();
    }

    public void setIngredientListViewAdapters() {
        ingredientsAdapter = new IngredientListAdapter(getActivity(), tmpMeal.getNeededIngredientsForMeal());
        lvMealOverviewIngredients.setAdapter(ingredientsAdapter);
        lvMealOverviewIngredients.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Ingredient selectedItem = (Ingredient) parent.getItemAtPosition(position);

                ingredientOverviewAlertDialog(selectedItem);
            }
        });
    }

    public void ingredientOverviewAlertDialog(Ingredient ingredient){
        AlertDialog ad;
        AlertDialog.Builder adb;
        adb = new AlertDialog.Builder(getActivity());

        Ingredient tmpIngredient = new Ingredient(ingredient);

        View customAlertDialog = LayoutInflater.from(getActivity()).inflate(R.layout.alert_dialog_ingredient_overview, null);
        TextView tvAlertDialogIngredientName = (TextView) customAlertDialog.findViewById(R.id.tvAlertDialogIngredientName);
        tvAlertDialogIngredientName.setText(FormatUtils.capitalize(ingredient.getName()));
        TextView tvAlertDialogIngredientCalories = (TextView) customAlertDialog.findViewById(R.id.tvAlertDialogIngredientCalories);
        tvAlertDialogIngredientCalories.setText("Calories: " + Math.round(ingredient.getCalories()) + " kcal");
        TextView tvAlertDialogIngredientProteins = (TextView) customAlertDialog.findViewById(R.id.tvAlertDialogIngredientProteins);
        tvAlertDialogIngredientProteins.setText("Protein: " + FormatUtils.formatDecimal(ingredient.getProteins()) + " g");
        TextView tvAlertDialogIngredientFats = (TextView) customAlertDialog.findViewById(R.id.tvAlertDialogIngredientFats);
        tvAlertDialogIngredientFats.setText("Fats: " + FormatUtils.formatDecimal(ingredient.getFats()) + " g");

        ImageView ivAlertDialogIngredientImage = (ImageView) customAlertDialog.findViewById(R.id.ivAlertDialogIngredientImage);
        ivAlertDialogIngredientImage.setImageResource(ingredient.getImgId());

        LinearLayout alertDialogMealSelectionLinearLayout = (LinearLayout) customAlertDialog.findViewById(R.id.alertDialogMealSelectionLinearLayout);
        alertDialogMealSelectionLinearLayout.setVisibility(View.GONE);

        EditText etAlertDialogIngredientGrams = customAlertDialog.findViewById(R.id.etAlertDialogIngredientGrams);
        etAlertDialogIngredientGrams.setText((int) ingredient.getGrams() + "");
        etAlertDialogIngredientGrams.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                int grams = FormatUtils.parseInt(etAlertDialogIngredientGrams.getText().toString(), 0);
                if (grams > 0) {
                    tmpIngredient.setGrams(grams);
                    tvAlertDialogIngredientCalories.setText("Calories: " + Math.round(tmpIngredient.getCalories()) + " kcal");
                    tvAlertDialogIngredientProteins.setText("Protein: " + FormatUtils.formatDecimal(tmpIngredient.getProteins()) + " g");
                    tvAlertDialogIngredientFats.setText("Fats: " + FormatUtils.formatDecimal(tmpIngredient.getFats()) + " g");
                } else {
                    tvAlertDialogIngredientCalories.setText("Calories: 0 kcal");
                    tvAlertDialogIngredientProteins.setText("Protein: 0 g");
                    tvAlertDialogIngredientFats.setText("Fats: 0 g");
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        adb.setView(customAlertDialog);
        ad = adb.create();

        Button btAlertDialogConfirmIngredient = (Button) customAlertDialog.findViewById(R.id.btAlertDialogConfirmIngredient);
        btAlertDialogConfirmIngredient.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int grams = FormatUtils.parseInt(etAlertDialogIngredientGrams.getText().toString(), -1);
                if (grams < 0) {
                    Toast.makeText(getActivity(), "Must enter grams value first.", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (grams == 0) {
                    Toast.makeText(getActivity(), "Must be more than 0 grams.", Toast.LENGTH_SHORT).show();
                    return;
                }

                Meal tmpMealForCheck = new Meal(tmpMeal.getName(), tmpMeal.getNeededIngredientsForMeal2());
                tmpMealForCheck.removeNeededIngredientForMeal(ingredient);

                if (tmpMealForCheck.canAddIngredient(getActivity(), tmpIngredient)) {
                    ingredient.setGrams(grams);
                    Ingredient updated = new Ingredient(Ingredient.getIngredientByName(ingredient.getName()), grams);

                    tmpMeal.removeNeededIngredientForMeal(ingredient);
                    tmpMeal.addNeededIngredientForMeal(getActivity(), updated, "Ingredient successfully changed.");
                }

                tvMealOverviewMealGrams.setText("Grams: " + Math.round(tmpMeal.getGrams()) + " g");
                tvMealOverviewMealCalories.setText("Calories: " + Math.round(tmpMeal.getCalories()) + " kcal");
                tvMealOverviewMealProteins.setText("Protein: " + Math.round(tmpMeal.getProteins()) + " g");
                tvMealOverviewMealFats.setText("Fats: " + Math.round(tmpMeal.getFats()) + " g");
                ingredientsAdapter.notifyDataSetChanged();

                ad.cancel();
            }
        });

        Button btAlertDialogCancelIngredient = (Button) customAlertDialog.findViewById(R.id.btAlertDialogCancelIngredient);
        btAlertDialogCancelIngredient.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ad.cancel();
            }
        });

        ad.show();
    }

    public void addMealIntoTodayMenu(){
        boolean passTests = true;

        if(sMealOverviewSelectMeal.getSelectedItem() == null) {
            Toast.makeText(getActivity(), "Choose breakfast, lunch or dinner.", Toast.LENGTH_SHORT).show();
            passTests = false;
        }

        if(passTests){
            String selectedMeal = sMealOverviewSelectMeal.getSelectedItem().toString();
            DailyMenu.getTodayMenu().addMealByMealName(getActivity(), selectedMeal, tmpMeal);
            DailyMenu.saveDailyMenuIntoFile(DailyMenu.getTodayMenu(), getActivity());

            uploadInfoTask = new UploadInfoTask(getActivity());
            uploadInfoTask.execute();
        }
    }

    public void updateMeal(){
        Toast.makeText(getActivity(), "Meal successfully changed.", Toast.LENGTH_SHORT).show();
        DailyMenu.getTodayMenu().replaceMeal(originalMeal != null ? originalMeal : tmpMeal, tmpMeal, mealType);
        DailyMenu.saveDailyMenuIntoFile(DailyMenu.getTodayMenu(), getActivity());

        uploadInfoTask = new UploadInfoTask(getActivity());
        uploadInfoTask.execute();
    }

    public void updateCustomMeal(){
        Toast.makeText(getActivity(), "Meal successfully changed.", Toast.LENGTH_SHORT).show();
        DailyMenu.saveCustomMeal(tmpMeal);
        DailyMenu.saveDailyMenuIntoFile(DailyMenu.getTodayMenu(), getActivity());
    }

    public void exitMealOverview(){
        if(fromWhere.equals("HomeFragment"))
            getActivity().getSupportFragmentManager().beginTransaction().replace(R.id.mainActivityFrameLayout, homeFragment).commit();
        if(fromWhere.equals("FoodSelectionFragment"))
            getActivity().getSupportFragmentManager().beginTransaction().replace(R.id.mainActivityFrameLayout, foodSelectionFragment).commit();
        if(fromWhere.equals("CustomMealsFragment"))
            getActivity().getSupportFragmentManager().beginTransaction().replace(R.id.mainActivityFrameLayout, customMealsFragment).commit();
    }

    @Override
    public void onClick(View v) {
        int viewId = v.getId();

        if(viewId == btMealOverviewCancelMeal.getId())
            exitMealOverview();

        if(viewId == btMealOverviewConfirmMeal.getId()){
            if(fromWhere.equals("HomeFragment"))
                updateMeal();

            if(fromWhere.equals("FoodSelectionFragment"))
                addMealIntoTodayMenu();

            if(fromWhere.equals("CustomMealsFragment")){
                if(actNormal)
                    updateCustomMeal();
                else
                    addMealIntoTodayMenu();
            }
            exitMealOverview();
        }
    }
}