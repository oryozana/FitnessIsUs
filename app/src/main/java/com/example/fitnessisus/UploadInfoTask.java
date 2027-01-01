package com.example.fitnessisus;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseException;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public class UploadInfoTask {

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static final AtomicBoolean isUploading = new AtomicBoolean(false);

    private final Context context;
    private DatabaseReference userReference;
    private DailyMenu todayMenu;

    public UploadInfoTask(Context context) {
        this.context = context.getApplicationContext();
    }

    public void execute() {
        todayMenu = DailyMenu.getTodayMenu();
        EXECUTOR.execute(() -> {
            User user = User.getCurrentUser();
            FirebaseUser fbUser = FirebaseAuth.getInstance().getCurrentUser();
            if (todayMenu == null || !todayMenu.isNeedToBeSaved() || user == null || fbUser == null)
                return;
            if (!isUploading.compareAndSet(false, true))
                return;

            try {
                user.downloadUserDailyMenusFromTemporaryFile(context);
                User.setCurrentUser(user);
                startUpdateDailyMenusPreparations(0);
            } catch (DatabaseException e) {
                MAIN_HANDLER.post(() ->
                        Toast.makeText(context, "Failed to save info.", Toast.LENGTH_SHORT).show());
                isUploading.set(false);
                e.printStackTrace();
            }
        });
    }

    private void startUpdateDailyMenusPreparations(int counter) {
        User user = User.getCurrentUser();
        FirebaseUser fbUser = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || fbUser == null) {
            isUploading.set(false);
            return;
        }

        AuthSessionHelper.verifySession(
                context,
                () -> fetchAndSaveDailyMenus(user, counter),
                () -> isUploading.set(false)
        );
    }

    private void fetchAndSaveDailyMenus(User user, int counter) {
        userReference = FirebaseDatabase.getInstance().getReference("users");

        userReference.child(user.getUid()).get().addOnCompleteListener(new OnCompleteListener<DataSnapshot>() {
            @Override
            public void onComplete(@NonNull Task<DataSnapshot> task) {
                if (task.isSuccessful()) {
                    if (task.getResult().exists() && MainActivity.isActivityActive() && todayMenu != null) {
                        DataSnapshot dataSnapshot = task.getResult();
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
                    } else {
                        isUploading.set(false);
                    }
                } else if (counter < 2) {
                    fetchAndSaveDailyMenus(user, counter + 1);
                } else {
                    isUploading.set(false);
                }
            }
        });
    }

    private void updateDailyMenusInFirebase(String userDailyMenus, int counter) {
        User currentUser = User.getCurrentUser();
        if (currentUser == null || FirebaseAuth.getInstance().getCurrentUser() == null) {
            isUploading.set(false);
            return;
        }
        String uid = currentUser.getUid();

        userReference.child(uid).child("userDailyMenus").setValue(userDailyMenus)
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void unused) {
                        if (MainActivity.isActivityActive() && User.getCurrentUser() != null && todayMenu != null) {
                            FileAndDatabaseHelper helper = new FileAndDatabaseHelper(context);
                            if (helper.hasPrimaryUser() && helper.getPrimaryUserUid().equals(uid)) {
                                helper.updatePrimaryUserDailyMenus(userDailyMenus);
                            }
                            todayMenu.setIsNeedToBeSaved(false);
                        }
                        isUploading.set(false);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        if (counter < 2)
                            updateDailyMenusInFirebase(userDailyMenus, counter + 1);
                        else
                            isUploading.set(false);
                    }
                });
    }
}
