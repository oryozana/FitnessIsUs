package com.example.fitnessisus;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;

public class RegisterFragment extends Fragment implements View.OnClickListener {

    EditText etGetUsername, etGetPassword, etGetEmail, etGetStartingWeight;
    EditText etGetTargetCalories, etGetTargetProteins, etGetTargetFats;
    LinearLayout linearLayout, registerLoadingLinearLayout;
    CheckBox cbRememberRegisteredUserInLocalDatabase;
    Button btRegister, btGetHelpCreatingAPlan;

    FileAndDatabaseHelper fileAndDatabaseHelper;

    Plan currentGeneratedPlan;
    String chosenGoal = "Custom";

    ArrayList<String> usernamesList = new ArrayList<String>();
    int userPicturesAmount = 10;

    FirebaseDatabase usersDb;
    DatabaseReference databaseReference;

    String pattern = "^[a-zA-Z0-9 ]+$";

    Intent me;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_register, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        me = getActivity().getIntent();

        registerLoadingLinearLayout = (LinearLayout) view.findViewById(R.id.registerLoadingLinearLayout);
        linearLayout = (LinearLayout) view.findViewById(R.id.registerLinearLayout);

        etGetUsername = (EditText) view.findViewById(R.id.etGetUsername);
        etGetPassword = (EditText) view.findViewById(R.id.etGetPassword);
        etGetEmail = (EditText) view.findViewById(R.id.etGetEmail);
        etGetStartingWeight = (EditText) view.findViewById(R.id.etGetStartingWeight);

        etGetTargetCalories = (EditText) view.findViewById(R.id.etGetTargetCalories);
        etGetTargetProteins = (EditText) view.findViewById(R.id.etGetTargetProteins);
        etGetTargetFats = (EditText) view.findViewById(R.id.etGetTargetFats);

        btGetHelpCreatingAPlan = (Button) view.findViewById(R.id.btGetHelpCreatingAPlan);
        btGetHelpCreatingAPlan.setOnClickListener(this);
        btRegister = (Button) view.findViewById(R.id.btRegister);
        btRegister.setOnClickListener(this);

        cbRememberRegisteredUserInLocalDatabase = (CheckBox) view.findViewById(R.id.cbRememberRegisteredUserInLocalDatabase);

        fileAndDatabaseHelper = new FileAndDatabaseHelper(getActivity(), me);

        getAllExistingUsernames();
    }

    public void createUserAndUserPlan(){
        if(passUserInfoTests()){  // Not to be included in the User(dataSnapshot) builder.
            String targetCalories = etGetTargetCalories.getText().toString();
            String targetProteins = etGetTargetProteins.getText().toString();
            String targetFats = etGetTargetFats.getText().toString();
            Plan userPlan = new Plan(targetCalories, targetProteins, targetFats);

            if(Plan.isTheSamePlan(userPlan, currentGeneratedPlan))
                userPlan.setGoal(chosenGoal);

            String username = etGetUsername.getText().toString();
            String password = etGetPassword.getText().toString();
            String email = etGetEmail.getText().toString();
            double startingWeight = Double.parseDouble(etGetStartingWeight.getText().toString());

            int profilePictureId = getResources().getIdentifier("user_picture_" + (((int)(Math.random() * userPicturesAmount)) + 1), "drawable", getActivity().getPackageName());
            User user = new User(username, password, email, startingWeight, userPlan, profilePictureId, DailyMenu.generateEmptyDailyMenuDescriptionForFiles());

            linearLayout.setVisibility(View.GONE);
            registerLoadingLinearLayout.setVisibility(View.VISIBLE);

            saveUserInFirebaseAndAsPrimaryUserIfNeeded(user);
        }
    }

    public void saveUserInFirebaseAndAsPrimaryUserIfNeeded(User user){
        usersDb = FirebaseDatabase.getInstance();
        databaseReference = usersDb.getReference("users");
        databaseReference.child(user.getUsername()).setValue(user).addOnCompleteListener(new OnCompleteListener<Void>() {
            @Override
            public void onComplete(@NonNull Task<Void> task) {
                if(isAdded() && isVisible() && getUserVisibleHint()) {
                    if (task.isSuccessful()) {
                        Toast.makeText(getActivity(), "User successfully created.", Toast.LENGTH_SHORT).show();

                        fileAndDatabaseHelper.removePrimaryUser();
                        if (cbRememberRegisteredUserInLocalDatabase.isChecked())
                            fileAndDatabaseHelper.setPrimaryUser(user);

                        User.setCurrentUser(user);
                        DailyMenu.restartDailyMenusFile(getActivity());
                        DailyMenu.setTodayMenu(null);
                        DailyMenu.setDailyMenus(getActivity());
                        DailyMenu.saveDailyMenuIntoFile(DailyMenu.generateDailyMenuObjectFromFile(DailyMenu.generateEmptyDailyMenuDescriptionForFiles()), getActivity());

                        me.setClass(getActivity(), MainActivity.class);
                        startActivity(me);
                    } else
                        Toast.makeText(getActivity(), "Failed to create user, please try again.", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    public boolean passUserInfoTests(){
        boolean passTests = true;

        if(etGetUsername.getText().toString().replaceAll(" ", "").equals("")){
            Toast.makeText(getActivity(), "One or more of the fields is empty.", Toast.LENGTH_SHORT).show();
            passTests = false;
        }
        else{
            if(isUserAlreadyExistsInFirebase(etGetUsername.getText().toString())){
                Toast.makeText(getActivity(), "Username already exists.", Toast.LENGTH_SHORT).show();
                passTests = false;
            }

            if(!etGetUsername.getText().toString().matches(pattern) && passTests){
                Toast.makeText(getActivity(), "Username can contain letters and numbers only.", Toast.LENGTH_SHORT).show();
                passTests = false;
            }
        }

        if(etGetPassword.getText().toString().replaceAll(" ", "").equals("") && passTests) {
            Toast.makeText(getActivity(), "One or more of the fields is empty.", Toast.LENGTH_SHORT).show();
            passTests = false;
        }
        else{
            if(etGetPassword.getText().toString().length() < 4 && passTests){
                Toast.makeText(getActivity(), "Password should be at least 4 characters wide.", Toast.LENGTH_SHORT).show();
                passTests = false;
            }

            if(etGetPassword.getText().toString().length() > 16 && passTests){
                Toast.makeText(getActivity(), "Password should be at most 16 characters wide.", Toast.LENGTH_SHORT).show();
                passTests = false;
            }
        }

        if(etGetEmail.getText().toString().replaceAll(" ", "").equals("") && passTests) {
            Toast.makeText(getActivity(), "One or more of the fields is empty.", Toast.LENGTH_SHORT).show();
            passTests = false;
        }
        else if (passTests) {
            String email = etGetEmail.getText().toString().trim();
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(getActivity(), "Email address not valid.", Toast.LENGTH_SHORT).show();
                passTests = false;
            }
        }

        if (passTests) {
            String weightText = etGetStartingWeight.getText().toString().trim();
            if (weightText.isEmpty() || weightText.equals(".")) {
                Toast.makeText(getActivity(), "One or more of the fields is empty.", Toast.LENGTH_SHORT).show();
                passTests = false;
            } else {
                double weight = FormatUtils.parseDouble(weightText, -1);
                if (weight <= 0 || weight >= 500) {
                    Toast.makeText(getActivity(), "Starting weight should be between 0 to 500 kg.", Toast.LENGTH_SHORT).show();
                    passTests = false;
                }
            }
        }

        if (passTests)
            passTests = validateTargetValue(etGetTargetCalories.getText().toString().trim(), 5000, "Target calories");
        if (passTests)
            passTests = validateTargetValue(etGetTargetProteins.getText().toString().trim(), 1000, "Target proteins");
        if (passTests)
            passTests = validateTargetValue(etGetTargetFats.getText().toString().trim(), 1000, "Target fats");

        return passTests;
    }

    private boolean validateTargetValue(String raw, double maxExclusive, String label) {
        if (raw.isEmpty() || raw.equals(".")) {
            Toast.makeText(getActivity(), "One or more of the fields is empty.", Toast.LENGTH_SHORT).show();
            return false;
        }
        String[] parts = raw.split("\\.");
        if (parts.length > 1 && parts[1].length() > 3) {
            Toast.makeText(getActivity(), label + " shouldn't be that specific.", Toast.LENGTH_SHORT).show();
            return false;
        }
        double value = FormatUtils.parseDouble(raw, -1);
        if (value <= 0 || value >= maxExclusive) {
            Toast.makeText(getActivity(), label + " should be between 0 to " + (int) maxExclusive + ".", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    public boolean isUserAlreadyExistsInFirebase(String username){
        for(int i = 0; i < usernamesList.size(); i++){
            if(usernamesList.get(i).equals(username))
                return true;
        }
        return false;
    }

    public void getAllExistingUsernames(){
        databaseReference = FirebaseDatabase.getInstance().getReference("users");
        databaseReference.get().addOnCompleteListener(new OnCompleteListener<DataSnapshot>() {
            @Override
            public void onComplete(@NonNull Task<DataSnapshot> task) {
                if(isAdded() && isVisible() && getUserVisibleHint()) {
                    if (task.isSuccessful()) {
                        if (task.getResult().exists()) {
                            DataSnapshot dataSnapshot = task.getResult();
                            for (DataSnapshot user : dataSnapshot.getChildren())
                                usernamesList.add(user.getKey());
                        }
                    } else
                        Toast.makeText(getActivity(), "Failed to load users.", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    public void generatePlanAlertDialog(){
        String initialWeight = etGetStartingWeight.getText().toString().trim();
        PlanGeneratorDialog.show(requireContext(), initialWeight, selected -> {
            currentGeneratedPlan = selected;
            chosenGoal = selected.getGoal();
            etGetTargetCalories.setText(String.valueOf(Math.round(selected.getTargetCalories())));
            etGetTargetProteins.setText(String.valueOf(Math.round(selected.getTargetProteins())));
            etGetTargetFats.setText(String.valueOf(Math.round(selected.getTargetFats())));
        });
    }

    @Override
    public void onClick(View v) {
        int viewId = v.getId();

        if(viewId == btGetHelpCreatingAPlan.getId())
            generatePlanAlertDialog();

        if(viewId == btRegister.getId())
            createUserAndUserPlan();
    }
}