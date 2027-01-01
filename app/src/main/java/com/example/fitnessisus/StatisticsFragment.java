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

            tvInternetMessage.setText("Stats for: Today");
            tvNoInternetMessage.setVisibility(View.VISIBLE);
        }
        else{
            dailyMenu = DailyMenu.getTodayMenu();
            if (dailyMenu == null)
                return;
            plan = Plan.receivePlanFromDate(dailyMenu.getDate());

            if(dailyMenu.getDate().equals(currentDate))
                tvInternetMessage.setText("Stats for: Today");
            else
                tvInternetMessage.setText("Stats for: " + dailyMenu.getDate().replace("_", "/"));

            tvInternetMessage.setVisibility(View.VISIBLE);
            tvNoInternetMessage.setVisibility(View.INVISIBLE);
        }

        if (plan == null || dailyMenu == null)
            return;

        tvShowGoal.setText("Goal: " + plan.getGoal());

        boolean isBulk = "Gain weight".equalsIgnoreCase(plan.getGoal());

        updateMacroChart(
                pcCalories, tvTargetCaloriesAtPlan, tvTargetCaloriesAtDailyMenu, tvCaloriesLeft, tvCaloriesMultiplication,
                dailyMenu.getTotalCalories(), plan.getTargetCalories(), "kcal", isBulk
        );
        updateMacroChart(
                pcProteins, tvTargetProteinsAtPlan, tvTargetProteinsAtDailyMenu, tvProteinsLeft, tvProteinsMultiplication,
                dailyMenu.getTotalProteins(), plan.getTargetProteins(), "g", true
        );
        updateMacroChart(
                pcFats, tvTargetFatsAtPlan, tvTargetFatsAtDailyMenu, tvFatsLeft, tvFatsMultiplication,
                dailyMenu.getTotalFats(), plan.getTargetFats(), "g", isBulk
        );
    }

    private void updateMacroChart(PieChart chart, TextView tvTarget, TextView tvAte, TextView tvLeft, TextView tvPct,
                                  double ate, double target, String unit, boolean positiveWhenHit) {
        chart.clearChart();

        long ateRounded = Math.round(ate);
        long targetRounded = Math.round(target);

        tvTarget.setText("Target: " + targetRounded + " " + unit);
        tvAte.setText("You ate: " + ateRounded + " " + unit);

        int pct = target > 0 ? (int) Math.round((ate / target) * 100.0) : 0;
        tvPct.setText(pct + "%");

        long diff = targetRounded - ateRounded;
        int fillColor;
        if (diff >= 0) {
            tvLeft.setText("Remaining: " + diff + " " + unit);
            fillColor = green;
        } else {
            long extra = -diff;
            if (positiveWhenHit) {
                tvLeft.setText("Goal hit! (+" + extra + " " + unit + ")");
                fillColor = green;
            } else {
                tvLeft.setText("Over by: " + extra + " " + unit);
                fillColor = red;
            }
        }

        int filledSlice = Math.min(Math.max(pct, 0), 100);
        int emptySlice = 100 - filledSlice;

        if (filledSlice > 0)
            chart.addPieSlice(new PieModel("Ate", filledSlice, fillColor));
        if (emptySlice > 0 || filledSlice == 0)
            chart.addPieSlice(new PieModel("Left", emptySlice == 0 ? 100 : emptySlice, gray));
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