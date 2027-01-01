package com.example.fitnessisus;

import android.content.Context;
import android.content.Intent;
import android.os.AsyncTask;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseException;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;

public class UploadInfoTask extends AsyncTask<Void, Void, Void> {

    private final Context context;
    private DatabaseReference userReference;
    private boolean isAlreadyRunning = false;
    private DailyMenu todayMenu;

    public UploadInfoTask(Context context) {
        this.context = context;
    }

    @Override
    protected void onPreExecute() {
        todayMenu = DailyMenu.getTodayMenu();
        super.onPreExecute();
    }

    @Override
    protected Void doInBackground(Void... voids) {
        try {
            User user = User.getCurrentUser();
            if (!isAlreadyRunning && todayMenu != null && todayMenu.isNeedToBeSaved() && user != null) {
                user.downloadUserDailyMenusFromTemporaryFile(context);
                User.setCurrentUser(user);
                startUpdateDailyMenusPreparations(0);
            }
        } catch (DatabaseException e) {
            new Handler(Looper.getMainLooper()).post(() ->
                    Toast.makeText(context, "Failed to save info.", Toast.LENGTH_SHORT).show());
            isAlreadyRunning = false;
            e.printStackTrace();
        }
        return null;
    }

    private void startUpdateDailyMenusPreparations(int counter) {
        User user = User.getCurrentUser();
        if (user == null)
            return;

        isAlreadyRunning = true;
        userReference = FirebaseDatabase.getInstance().getReference("users");

        userReference.child(user.getUsername()).get().addOnCompleteListener(new OnCompleteListener<DataSnapshot>() {
            @Override
            public void onComplete(@NonNull Task<DataSnapshot> task) {
                if (task.isSuccessful()) {
                    if (task.getResult().exists() && MainActivity.isActivityActive() && todayMenu != null) {
                        DataSnapshot dataSnapshot = task.getResult();
                        if (!user.getPassword().equals(dataSnapshot.child("password").getValue())) {
                            Toast.makeText(context, "Password has changed from another device.", Toast.LENGTH_SHORT).show();

                            FileAndDatabaseHelper helper = new FileAndDatabaseHelper(context);
                            if (helper.getPrimaryUsername().equals(user.getUsername()))
                                helper.removePrimaryUser();

                            Intent intent = new Intent(context, LoginAndRegister.class);
                            DailyMenu.restartDailyMenusFile(context);
                            DailyMenu.setTodayMenu(null);
                            User.setCurrentUser(null);
                            context.startActivity(intent);
                        } else {
                            String[] fbDailyMenus = String.valueOf(dataSnapshot.child("userDailyMenus").getValue()).split(" {7}");

                            ArrayList<String> dailyMenus = new ArrayList<>();
                            for (String dailyMenu : fbDailyMenus) {
                                if (dailyMenu.contains(" { ") && dailyMenu.contains(" }"))
                                    dailyMenus.add(dailyMenu);
                            }

                            int existingIndex = -1;
                            for (int i = 0; i < dailyMenus.size(); i++) {
                                DailyMenu tmp = DailyMenu.generateDailyMenuObjectFromFile(dailyMenus.get(i));
                                if (tmp.getDate().equals(todayMenu.getDate())) {
                                    existingIndex = i;
                                    break;
                                }
                            }

                            String info = DailyMenu.getTodayMenu().generateDailyMenuDescriptionForFiles();
                            if (existingIndex >= 0)
                                dailyMenus.remove(existingIndex);
                            dailyMenus.add(info);

                            StringBuilder userDailyMenus = new StringBuilder();
                            for (String dailyMenu : dailyMenus)
                                userDailyMenus.append(dailyMenu);

                            updateDailyMenusInFirebase(userDailyMenus.toString(), 0);
                        }
                    } else {
                        isAlreadyRunning = false;
                    }
                } else if (counter < 2) {
                    startUpdateDailyMenusPreparations(counter + 1);
                } else {
                    isAlreadyRunning = false;
                }
            }
        });
    }

    private void updateDailyMenusInFirebase(String userDailyMenus, int counter) {
        User currentUser = User.getCurrentUser();
        if (currentUser == null) {
            isAlreadyRunning = false;
            return;
        }
        String username = currentUser.getUsername();

        userReference.child(username).child("userDailyMenus").setValue(userDailyMenus)
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void unused) {
                        if (MainActivity.isActivityActive() && User.getCurrentUser() != null && todayMenu != null) {
                            FileAndDatabaseHelper helper = new FileAndDatabaseHelper(context);
                            if (helper.hasPrimaryUser() && helper.getPrimaryUsername().equals(username)) {
                                helper.updatePrimaryUserDailyMenus(userDailyMenus);
                            }
                            todayMenu.setIsNeedToBeSaved(false);
                        }
                        isAlreadyRunning = false;
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        if (counter < 2)
                            updateDailyMenusInFirebase(userDailyMenus, counter + 1);
                        else
                            isAlreadyRunning = false;
                    }
                });
    }
}
