package com.example.fitnessisus;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class RegisterFragment extends Fragment implements View.OnClickListener {

    private EditText etGetUsername, etGetPassword, etGetEmail, etGetStartingWeight;
    private EditText etGetTargetCalories, etGetTargetProteins, etGetTargetFats;
    private LinearLayout linearLayout, registerLoadingLinearLayout;
    private CheckBox cbRememberRegisteredUserInLocalDatabase;
    private Button btRegister, btGetHelpCreatingAPlan;

    private FileAndDatabaseHelper fileAndDatabaseHelper;
    private FirebaseAuth firebaseAuth;

    private Plan currentGeneratedPlan;
    private String chosenGoal = "Custom";
    private final int userPicturesAmount = 10;
    private final String pattern = "^[a-zA-Z0-9 ]+$";

    private Intent me;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_register, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        me = requireActivity().getIntent();
        firebaseAuth = FirebaseAuth.getInstance();
        fileAndDatabaseHelper = new FileAndDatabaseHelper(getActivity(), me);

        registerLoadingLinearLayout = view.findViewById(R.id.registerLoadingLinearLayout);
        linearLayout = view.findViewById(R.id.registerLinearLayout);

        etGetUsername = view.findViewById(R.id.etGetUsername);
        etGetPassword = view.findViewById(R.id.etGetPassword);
        etGetEmail = view.findViewById(R.id.etGetEmail);
        etGetStartingWeight = view.findViewById(R.id.etGetStartingWeight);

        etGetTargetCalories = view.findViewById(R.id.etGetTargetCalories);
        etGetTargetProteins = view.findViewById(R.id.etGetTargetProteins);
        etGetTargetFats = view.findViewById(R.id.etGetTargetFats);

        btGetHelpCreatingAPlan = view.findViewById(R.id.btGetHelpCreatingAPlan);
        btGetHelpCreatingAPlan.setOnClickListener(this);
        btRegister = view.findViewById(R.id.btRegister);
        btRegister.setOnClickListener(this);

        cbRememberRegisteredUserInLocalDatabase = view.findViewById(R.id.cbRememberRegisteredUserInLocalDatabase);
    }

    private void setLoading(boolean loading) {
        if (registerLoadingLinearLayout == null || linearLayout == null)
            return;
        registerLoadingLinearLayout.setVisibility(loading ? View.VISIBLE : View.GONE);
        linearLayout.setVisibility(loading ? View.GONE : View.VISIBLE);
    }

    public void createUserAndUserPlan() {
        if (!passUserInfoTests())
            return;

        String username = etGetUsername.getText().toString().trim();
        String usernameKey = User.normalizeUsernameKey(username);
        String password = etGetPassword.getText().toString();
        String email = etGetEmail.getText().toString().trim().toLowerCase(Locale.ROOT);
        double startingWeight = FormatUtils.parseDouble(etGetStartingWeight.getText().toString(), 0);

        String targetCalories = etGetTargetCalories.getText().toString().trim();
        String targetProteins = etGetTargetProteins.getText().toString().trim();
        String targetFats = etGetTargetFats.getText().toString().trim();

        Plan userPlan = new Plan(targetCalories, targetProteins, targetFats);
        if (Plan.isTheSamePlan(userPlan, currentGeneratedPlan))
            userPlan.setGoal(chosenGoal);

        int profilePictureId = getResources().getIdentifier(
                "user_picture_" + (((int) (Math.random() * userPicturesAmount)) + 1),
                "drawable",
                requireActivity().getPackageName()
        );

        setLoading(true);

        DatabaseReference usernameRef = FirebaseDatabase.getInstance().getReference("usernames").child(usernameKey);
        usernameRef.get().addOnCompleteListener(checkTask -> {
            if (!isAdded())
                return;

            if (!checkTask.isSuccessful()) {
                setLoading(false);
                Toast.makeText(getActivity(), "Failed to check username, please try again.", Toast.LENGTH_SHORT).show();
                return;
            }

            if (checkTask.getResult().exists()) {
                setLoading(false);
                Toast.makeText(getActivity(), "Username already exists.", Toast.LENGTH_SHORT).show();
                return;
            }

            firebaseAuth.createUserWithEmailAndPassword(email, password).addOnCompleteListener(authTask -> {
                if (!isAdded())
                    return;

                if (!authTask.isSuccessful() || firebaseAuth.getCurrentUser() == null) {
                    setLoading(false);
                    Exception e = authTask.getException();
                    if (e instanceof FirebaseAuthUserCollisionException) {
                        Toast.makeText(getActivity(), "An account with this email already exists.", Toast.LENGTH_SHORT).show();
                    } else if (e instanceof FirebaseAuthWeakPasswordException) {
                        Toast.makeText(getActivity(), "Password should be at least 6 characters.", Toast.LENGTH_SHORT).show();
                    } else if (e instanceof FirebaseNetworkException) {
                        Toast.makeText(getActivity(), "No internet connection.", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(getActivity(), "Failed to create account: " + (e != null ? e.getMessage() : "unknown error"), Toast.LENGTH_LONG).show();
                    }
                    return;
                }

                FirebaseUser fbUser = firebaseAuth.getCurrentUser();
                String uid = fbUser.getUid();
                User user = new User(uid, username, email, startingWeight, userPlan, profilePictureId,
                        DailyMenu.generateEmptyDailyMenuDescriptionForFiles());

                saveUserProfileInFirebase(fbUser, user, usernameKey);
            });
        });
    }

    private void saveUserProfileInFirebase(FirebaseUser fbUser, User user, String usernameKey) {
        DatabaseReference rootRef = FirebaseDatabase.getInstance().getReference();

        Map<String, Object> usernameEntry = new HashMap<>();
        usernameEntry.put("uid", user.getUid());
        usernameEntry.put("email", user.getEmail());

        Map<String, Object> updates = new HashMap<>();
        updates.put("users/" + user.getUid(), user);
        updates.put("usernames/" + usernameKey, usernameEntry);

        rootRef.updateChildren(updates).addOnCompleteListener(task -> {
            if (!isAdded())
                return;

            if (task.isSuccessful()) {
                Toast.makeText(getActivity(), "User successfully created.", Toast.LENGTH_SHORT).show();

                fileAndDatabaseHelper.removePrimaryUser();
                if (cbRememberRegisteredUserInLocalDatabase.isChecked())
                    fileAndDatabaseHelper.setPrimaryUser(user);

                User.setCurrentUser(user);
                DailyMenu.restartDailyMenusFile(getActivity());
                DailyMenu.setTodayMenu(null);
                DailyMenu.setDailyMenus(getActivity());
                DailyMenu.saveDailyMenuIntoFile(
                        DailyMenu.generateDailyMenuObjectFromFile(DailyMenu.generateEmptyDailyMenuDescriptionForFiles()),
                        getActivity()
                );

                me.setClass(requireActivity(), MainActivity.class);
                startActivity(me);
            } else {
                // Roll back newly created Auth user if database write failed
                fbUser.delete().addOnCompleteListener(delTask -> firebaseAuth.signOut());
                setLoading(false);
                Toast.makeText(getActivity(), "Failed to save profile, please try again.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    public boolean passUserInfoTests() {
        String username = etGetUsername.getText().toString().trim();
        if (username.isEmpty()) {
            Toast.makeText(getActivity(), "One or more of the fields is empty.", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (username.length() < 3 || username.length() > 20) {
            Toast.makeText(getActivity(), "Username should be 3 to 20 characters long.", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (!username.matches(pattern)) {
            Toast.makeText(getActivity(), "Username can only contain letters, numbers, and spaces.", Toast.LENGTH_SHORT).show();
            return false;
        }

        String password = etGetPassword.getText().toString();
        if (password.trim().isEmpty()) {
            Toast.makeText(getActivity(), "One or more of the fields is empty.", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (password.length() < 6 || password.length() > 32) {
            Toast.makeText(getActivity(), "Password should be 6 to 32 characters long.", Toast.LENGTH_SHORT).show();
            return false;
        }

        String email = etGetEmail.getText().toString().trim();
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(getActivity(), "Email address not valid.", Toast.LENGTH_SHORT).show();
            return false;
        }

        String weightText = etGetStartingWeight.getText().toString().trim();
        if (weightText.isEmpty() || weightText.equals(".")) {
            Toast.makeText(getActivity(), "One or more of the fields is empty.", Toast.LENGTH_SHORT).show();
            return false;
        }
        double weight = FormatUtils.parseDouble(weightText, -1);
        if (weight <= 0 || weight >= 500) {
            Toast.makeText(getActivity(), "Starting weight should be between 0 to 500 kg.", Toast.LENGTH_SHORT).show();
            return false;
        }

        if (!validateTargetValue(etGetTargetCalories.getText().toString().trim(), 5000, "Target calories"))
            return false;
        if (!validateTargetValue(etGetTargetProteins.getText().toString().trim(), 1000, "Target proteins"))
            return false;
        return validateTargetValue(etGetTargetFats.getText().toString().trim(), 1000, "Target fats");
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

    public void generatePlanAlertDialog() {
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

        if (viewId == btGetHelpCreatingAPlan.getId())
            generatePlanAlertDialog();

        if (viewId == btRegister.getId())
            createUserAndUserPlan();
    }
}
