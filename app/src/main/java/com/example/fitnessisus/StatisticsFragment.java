package com.example.fitnessisus;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Build;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import org.eazegraph.lib.charts.PieChart;
import org.eazegraph.lib.models.PieModel;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

public class StatisticsFragment extends Fragment {

    NetworkConnectionReceiver networkConnectionReceiver;

    TextView tvTargetCaloriesAtPlan, tvTargetCaloriesAtDailyMenu, tvCaloriesLeft, tvCaloriesMultiplication;
    TextView tvTargetProteinsAtPlan, tvTargetProteinsAtDailyMenu, tvProteinsLeft, tvProteinsMultiplication;
    TextView tvTargetFatsAtPlan, tvTargetFatsAtDailyMenu, tvFatsLeft, tvFatsMultiplication;
    PieChart pcCalories, pcProteins, pcFats;

    int gray, green, red;
    TextView tvShowGoal;

    TextView tvInternetMessage, tvNoInternetMessage;

    DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd_MM_yyyy");
    LocalDateTime today = LocalDateTime.now();
    String currentDate = dtf.format(today);

    Plan plan;
    DailyMenu dailyMenu;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_statistics, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvShowGoal = (TextView) view.findViewById(R.id.tvShowGoal);

        dailyMenu = DailyMenu.getTodayMenu();

        if(User.getCurrentUser() != null && dailyMenu.getDate().equals(currentDate)){
            plan = User.getCurrentUser().getCurrentPlan();
        }

        gray = ContextCompat.getColor(getActivity(), R.color.gray);
        green = ContextCompat.getColor(getActivity(), R.color.green);
        red = ContextCompat.getColor(getActivity(), R.color.red);

        tvTargetCaloriesAtPlan = (TextView) view.findViewById(R.id.tvTargetCaloriesAtPlan);
        tvTargetCaloriesAtDailyMenu = (TextView) view.findViewById(R.id.tvTargetCaloriesAtDailyMenu);
        tvCaloriesLeft = (TextView) view.findViewById(R.id.tvCaloriesLeft);
        tvCaloriesMultiplication = (TextView) view.findViewById(R.id.tvCaloriesMultiplication);
        pcCalories = (PieChart) view.findViewById(R.id.pcCalories);

        tvTargetProteinsAtPlan = (TextView) view.findViewById(R.id.tvTargetProteinsAtPlan);
        tvTargetProteinsAtDailyMenu = (TextView) view.findViewById(R.id.tvTargetProteinsAtDailyMenu);
        tvProteinsLeft = (TextView) view.findViewById(R.id.tvProteinsLeft);
        tvProteinsMultiplication = (TextView) view.findViewById(R.id.tvProteinsMultiplication);
        pcProteins = (PieChart) view.findViewById(R.id.pcProteins);

        tvTargetFatsAtPlan = (TextView) view.findViewById(R.id.tvTargetFatsAtPlan);
        tvTargetFatsAtDailyMenu = (TextView) view.findViewById(R.id.tvTargetFatsAtDailyMenu);
        tvFatsLeft = (TextView) view.findViewById(R.id.tvFatsLeft);
        tvFatsMultiplication = (TextView) view.findViewById(R.id.tvFatsMultiplication);
        pcFats = (PieChart) view.findViewById(R.id.pcFats);

        tvInternetMessage = (TextView) view.findViewById(R.id.tvInternetMessage);
        tvNoInternetMessage = (TextView) view.findViewById(R.id.tvNoInternetMessage);

        handleNetworkConnection();

        updatePieCharts();
        pcCalories.startAnimation();
        pcProteins.startAnimation();
        pcFats.startAnimation();

        setCustomNetworkConnectionReceiver();
    }

    public void handleNetworkConnection(){
        if (User.getCurrentUser() == null || getActivity() == null)
            return;

        ConnectivityManager connectivityManager = (ConnectivityManager) getActivity().getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo networkInfo = connectivityManager.getActiveNetworkInfo();
        if(networkInfo != null && networkInfo.isConnected()){
            FirebaseDatabase firebaseDatabase = FirebaseDatabase.getInstance();
            DatabaseReference databaseReference = firebaseDatabase.getReference("users");

            if(!User.getCurrentUser().hasPreviousPlans()){
                databaseReference.child(User.getCurrentUser().getUsername()).child("previousPlans").get().addOnSuccessListener(new OnSuccessListener<DataSnapshot>() {
                    @Override
                    public void onSuccess(DataSnapshot dataSnapshot) {
                        if(isAdded() && isVisible() && getUserVisibleHint()) {
                            User.getCurrentUser().generatePreviousPlans(dataSnapshot);
                            updatePieCharts();

                            tvInternetMessage.setVisibility(View.VISIBLE);
                            tvNoInternetMessage.setVisibility(View.GONE);
                        }
                    }
                }).addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        if(isAdded() && isVisible() && getUserVisibleHint())
                            tvNoInternetMessage.setVisibility(View.VISIBLE);
                    }
                });
            }
        }
        else {
            if(!User.getCurrentUser().hasPreviousPlans())
                tvNoInternetMessage.setVisibility(View.VISIBLE);
        }
    }

    public void updatePieCharts(){
        if (User.getCurrentUser() == null)
            return;

        if(!User.getCurrentUser().hasPreviousPlans()){
            plan = User.getCurrentUser().getCurrentPlan();
            dailyMenu = DailyMenu.getTodayMenuFromAllDailyMenus(currentDate);

            tvInternetMessage.setText("Menu and Plan are about: Today");
            tvNoInternetMessage.setVisibility(View.VISIBLE);
        }
        else{
            dailyMenu = DailyMenu.getTodayMenu();
            if (dailyMenu == null)
                return;
            plan = Plan.receivePlanFromDate(dailyMenu.getDate());

            if(dailyMenu.getDate().equals(currentDate))
                tvInternetMessage.setText("Menu and Plan are about: Today");
            else
                tvInternetMessage.setText("Menu and Plan are about: " + dailyMenu.getDate());

            tvInternetMessage.setVisibility(View.VISIBLE);
            tvNoInternetMessage.setVisibility(View.INVISIBLE);
        }

        if (plan == null || dailyMenu == null)
            return;

        tvShowGoal.setText("Your goal is: " + plan.getGoal());

        pcCalories.clearChart();
        pcProteins.clearChart();
        pcFats.clearChart();

        // Calories:
        tvTargetCaloriesAtPlan.setText("Target: " + plan.getTargetCalories());
        tvTargetCaloriesAtDailyMenu.setText("You ate: " + dailyMenu.getTotalCalories());

        int caloriesLeftPercentage;
        if(dailyMenu.getTotalCalories() <= plan.getTargetCalories() * 100)
            caloriesLeftPercentage = Math.toIntExact(Math.round((dailyMenu.getTotalCalories() / plan.getTargetCalories()) * 100));
        else
            caloriesLeftPercentage = 100 * 10 + 1;

        int overCaloriesPie = 1;
        while(caloriesLeftPercentage > 100){
            if(overCaloriesPie < 10)
                overCaloriesPie++;

            caloriesLeftPercentage -= 100;
        }

        if(overCaloriesPie < 10)
            tvCaloriesMultiplication.setText("X" + overCaloriesPie);
        else
            tvCaloriesMultiplication.setText("XXX");


        double caloriesHaveLeft = Math.round((plan.getTargetCalories() - dailyMenu.getTotalCalories()) * 1000) / 1000;
        int caloriesColorProgress, caloriesColorHaveLeft = gray;

        if(caloriesHaveLeft >= 0) {
            tvCaloriesLeft.setText("Have left: " + caloriesHaveLeft);
            caloriesColorProgress = green;
        }
        else {
            tvCaloriesLeft.setText("Exceeded by: " + (caloriesHaveLeft * (-1)));
            caloriesColorProgress = red;

            if(overCaloriesPie > 2)
                caloriesColorHaveLeft = red;
            else
                caloriesColorHaveLeft = green;
        }

        pcCalories.addPieSlice(new PieModel("Calories ate", caloriesLeftPercentage, caloriesColorProgress));
        pcCalories.addPieSlice(new PieModel("Calories left", 100 - caloriesLeftPercentage, caloriesColorHaveLeft));


        // Proteins:
        tvTargetProteinsAtPlan.setText("Target: " + plan.getTargetProteins());
        tvTargetProteinsAtDailyMenu.setText("You ate: " + dailyMenu.getTotalProteins());

        int proteinsLeftPercentage;
        if(dailyMenu.getTotalProteins() <= plan.getTargetProteins() * 100)
            proteinsLeftPercentage = Math.toIntExact(Math.round((dailyMenu.getTotalProteins() / plan.getTargetProteins()) * 100));
        else
            proteinsLeftPercentage = 100 * 10 + 1;

        int overProteinsPie = 1;
        while(proteinsLeftPercentage > 100){
            if(overProteinsPie < 10)
                overProteinsPie++;

            proteinsLeftPercentage -= 100;
        }

        if(overProteinsPie < 10)
            tvProteinsMultiplication.setText("X" + overProteinsPie);
        else
            tvProteinsMultiplication.setText("XXX");


        double proteinsHaveLeft = Math.round((plan.getTargetProteins() - dailyMenu.getTotalProteins()) * 1000) / 1000;
        int proteinsColorProgress, proteinsColorHaveLeft = gray;

        if(proteinsHaveLeft >= 0) {
            tvProteinsLeft.setText("Have left: " + proteinsHaveLeft);
            proteinsColorProgress = green;
        }
        else {
            tvProteinsLeft.setText("Exceeded by: " + (proteinsHaveLeft * (-1)));
            proteinsColorProgress = red;

            if(overProteinsPie > 2)
                proteinsColorHaveLeft = red;
            else
                proteinsColorHaveLeft = green;
        }

        pcProteins.addPieSlice(new PieModel("Proteins ate", proteinsLeftPercentage, proteinsColorProgress));
        pcProteins.addPieSlice(new PieModel("Proteins left", 100 - proteinsLeftPercentage, proteinsColorHaveLeft));


        // Fats:
        tvTargetFatsAtPlan.setText("Target: " + plan.getTargetFats());
        tvTargetFatsAtDailyMenu.setText("You ate: " + dailyMenu.getTotalFats());

        int fatsLeftPercentage;
        if(dailyMenu.getTotalFats() <= plan.getTargetFats() * 100)
            fatsLeftPercentage = Math.toIntExact(Math.round((dailyMenu.getTotalFats() / plan.getTargetFats()) * 100));
        else
            fatsLeftPercentage = 100 * 10 + 1;

        int overFatsPie = 1;
        while(fatsLeftPercentage > 100){
            if(overFatsPie < 10)
                overFatsPie++;

            fatsLeftPercentage -= 100;
        }

        if(overFatsPie < 10)
            tvFatsMultiplication.setText("X" + overFatsPie);
        else
            tvFatsMultiplication.setText("XXX");


        double fatsHaveLeft = Math.round((plan.getTargetFats() - dailyMenu.getTotalFats()) * 1000) / 1000;
        int fatsColorProgress, fatsColorHaveLeft = gray;

        if(fatsHaveLeft >= 0) {
            tvFatsLeft.setText("Have left: " + fatsHaveLeft);
            fatsColorProgress = green;
        }
        else {
            tvFatsLeft.setText("Exceeded by: " + (fatsHaveLeft * (-1)));
            fatsColorProgress = red;

            if(overFatsPie > 2)
                fatsColorHaveLeft = red;
            else
                fatsColorHaveLeft = green;
        }

        pcFats.addPieSlice(new PieModel("Fats ate", fatsLeftPercentage, fatsColorProgress));
        pcFats.addPieSlice(new PieModel("Fats left", 100 - fatsLeftPercentage, fatsColorHaveLeft));
    }

    public void setCustomNetworkConnectionReceiver() {
        networkConnectionReceiver = new NetworkConnectionReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (isOnline(context))
                    handleNetworkConnection();
            }
        };
    }

    @Override
    public void onResume() {
        super.onResume();

        IntentFilter networkConnectionFilter = new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION);
        ContextCompat.registerReceiver(requireContext(), networkConnectionReceiver, networkConnectionFilter, ContextCompat.RECEIVER_NOT_EXPORTED);

        FileAndDatabaseHelper fileAndDatabaseHelper = new FileAndDatabaseHelper(getActivity());
        if(User.getCurrentUser() != null && fileAndDatabaseHelper.hasPrimaryUser()) {
            if(fileAndDatabaseHelper.getPrimaryUsername().equals(User.getCurrentUser().getUsername()))
                User.getCurrentUser().setCurrentPlan(fileAndDatabaseHelper.getPrimaryUser().getCurrentPlan());
        }

        updatePieCharts();
    }

    @Override
    public void onPause() {
        super.onPause();

        try {
            getActivity().unregisterReceiver(networkConnectionReceiver);
        }
        catch (IllegalArgumentException e) {
            e.getStackTrace();
        }
    }
}