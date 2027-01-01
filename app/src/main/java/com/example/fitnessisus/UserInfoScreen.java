package com.example.fitnessisus;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Resources;
import android.media.MediaPlayer;
import android.net.ConnectivityManager;
import android.os.Bundle;
import android.text.InputType;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;


public class UserInfoScreen extends AppCompatActivity implements View.OnClickListener {
    private NetworkConnectionReceiver networkConnectionReceiver;

    private MediaPlayer mediaPlayer;
    private BackgroundVideoController bgVideo;

    EditText etGetNewTargetCalories, etGetNewTargetProteins, etGetNewTargetFats;
    Button btSetPrimaryUser, btRemovePrimaryUser, btLogoutUser, btDeleteUser;
    Button btSendToProfilePictureSelection, btChangePassword;
    Button btGetHelpCreatingANewPlan, btUpdatePlan;
    EditText etGetOldPassword, etGetNewPassword;
    TextView tvUsernameDisplay, tvCurrentPlanSummary;
    ImageView ivProfilePicture;
    LinearLayout linearLayout;

    Plan currentGeneratedPlan;
    String chosenGoal = "Custom";

    TextView tvPictureNumberOutOf, tvNoInternetConnectionToChangePictureMessage;
    Button btChoseProfilePicture, btCancelProfilePictureSelection;
    LinearLayout profilePictureSelectionLinearLayout;
    ImageButton ibtPreviousPicture, ibtNextPicture;
    ImageView ivProfilePictureSelector;

    int currentPictureIndex = 0, maxPictureAmount = 10;

    boolean internetConnection = true, isChoosingProfilePicture = false;
    FileAndDatabaseHelper fileAndDatabaseHelper;
    Song activeSong;
    User user = User.getCurrentUser();

    FirebaseDatabase usersDb;
    DatabaseReference databaseReference;

    Intent me;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdgeHelper.setup(this, true);
        setContentView(R.layout.activity_user_info_screen);
        EdgeToEdgeHelper.applyStatusBarColor(this);
        EdgeToEdgeHelper.applyAllInsets(this, findViewById(R.id.userInfoScrollView));
        EdgeToEdgeHelper.applyAllInsets(this, findViewById(R.id.profilePictureSelectionLinearLayout));

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (isChoosingProfilePicture)
                    switchBetweenProfilePictureSelectionAndUserInfoScreen();
                else {
                    me.setClass(UserInfoScreen.this, MainActivity.class);
                    startActivity(me);
                }
            }
        });

        me = getIntent();
        fileAndDatabaseHelper = new FileAndDatabaseHelper(this, me);
        if(me.hasExtra("activeSong"))
            activeSong = (Song) me.getSerializableExtra("activeSong");
        else {
            if(fileAndDatabaseHelper.hasCurrentActiveSong())
                activeSong = fileAndDatabaseHelper.getCurrentActiveSong();
        }

        if(User.getCurrentUser() == null){
            logoutUser();
            finish();
            return;
        }

        profilePictureSelectionLinearLayout = (LinearLayout) findViewById(R.id.profilePictureSelectionLinearLayout);
        linearLayout = (LinearLayout) findViewById(R.id.userInfoScreenLinearLayout);
        bgVideo = new BackgroundVideoController(
                this,
                findViewById(R.id.userInfoScreenVideoView),
                findViewById(R.id.userInfoScreenBackgroundImage)
        );

        ivProfilePicture = (ImageView) findViewById(R.id.ivProfilePicture);
        try {
            ivProfilePicture.setImageResource(user.getProfilePictureId());
        } catch (Resources.NotFoundException e) {
            ivProfilePicture.setImageResource(R.drawable.user_picture_1);
        }

        btSendToProfilePictureSelection = (Button) findViewById(R.id.btSendToProfilePictureSelection);
        btSendToProfilePictureSelection.setOnClickListener(this);
        btGetHelpCreatingANewPlan = (Button) findViewById(R.id.btGetHelpCreatingANewPlan);
        btGetHelpCreatingANewPlan.setOnClickListener(this);
        btChangePassword = (Button) findViewById(R.id.btChangePassword);
        btChangePassword.setOnClickListener(this);
        btRemovePrimaryUser = (Button) findViewById(R.id.btRemovePrimaryUser);
        btRemovePrimaryUser.setOnClickListener(this);
        btSetPrimaryUser = (Button) findViewById(R.id.btSetPrimaryUser);
        btSetPrimaryUser.setOnClickListener(this);
        btLogoutUser = (Button) findViewById(R.id.btLogoutUser);
        btLogoutUser.setOnClickListener(this);
        btDeleteUser = (Button) findViewById(R.id.btDeleteUser);
        btDeleteUser.setOnClickListener(this);
        btUpdatePlan = (Button) findViewById(R.id.btUpdatePlan);
        btUpdatePlan.setOnClickListener(this);

        etGetOldPassword = (EditText) findViewById(R.id.etGetOldPassword);
        etGetNewPassword = (EditText) findViewById(R.id.etGetNewPassword);

        etGetNewTargetCalories = (EditText) findViewById(R.id.etGetNewTargetCalories);
        etGetNewTargetProteins = (EditText) findViewById(R.id.etGetNewTargetProteins);
        etGetNewTargetFats = (EditText) findViewById(R.id.etGetNewTargetFats);

        tvUsernameDisplay = (TextView) findViewById(R.id.tvUsernameDisplay);
        tvUsernameDisplay.setText(User.getCurrentUser().getUsername());

        tvCurrentPlanSummary = (TextView) findViewById(R.id.tvCurrentPlanSummary);
        refreshPlanSummaryAndFields();

        // ProfilePictureSelection:
        ivProfilePictureSelector = (ImageView) findViewById(R.id.ivProfilePictureSelector);
        tvPictureNumberOutOf = (TextView) findViewById(R.id.tvPictureNumberOutOf);

        btCancelProfilePictureSelection = (Button) findViewById(R.id.btCancelProfilePictureSelection);
        btCancelProfilePictureSelection.setOnClickListener(this);
        btChoseProfilePicture = (Button) findViewById(R.id.btChoseProfilePicture);
        btChoseProfilePicture.setOnClickListener(this);

        ibtPreviousPicture = (ImageButton) findViewById(R.id.ibtPreviousPicture);
        ibtPreviousPicture.setOnClickListener(this);
        ibtNextPicture = (ImageButton) findViewById(R.id.ibtNextPicture);
        ibtNextPicture.setOnClickListener(this);

        tvNoInternetConnectionToChangePictureMessage = (TextView) findViewById(R.id.tvNoInternetConnectionToChangePictureMessage);
        tvNoInternetConnectionToChangePictureMessage.setText("You don't have Internet connection." + "\n" + "Reconnect in order to change picture.");

        fileAndDatabaseHelper = new FileAndDatabaseHelper(this, me);
        activeSong = fileAndDatabaseHelper.implementSettingsData();

        if(fileAndDatabaseHelper.checkIfPrimaryUserExist()) {
            if(fileAndDatabaseHelper.getPrimaryUserUid().equals(user.getUid())){
                btRemovePrimaryUser.setVisibility(View.VISIBLE);
                btSetPrimaryUser.setVisibility(View.GONE);
            }
            else {
                btRemovePrimaryUser.setVisibility(View.GONE);
                btSetPrimaryUser.setVisibility(View.VISIBLE);
            }
        }
        else {
            btRemovePrimaryUser.setVisibility(View.GONE);
            btSetPrimaryUser.setVisibility(View.VISIBLE);
        }

        nextPicture();
        setCustomNetworkConnectionReceiver();
        initiateVideoPlayer();
        initiateMediaPlayer();
    }

    public void switchBetweenProfilePictureSelectionAndUserInfoScreen(){
        if(isChoosingProfilePicture){
            profilePictureSelectionLinearLayout.setVisibility(View.GONE);
            linearLayout.setVisibility(View.VISIBLE);
            isChoosingProfilePicture = false;
        }
        else{
            linearLayout.setVisibility(View.GONE);
            profilePictureSelectionLinearLayout.setVisibility(View.VISIBLE);
            currentPictureIndex = 0;
            ibtPreviousPicture.setVisibility(View.INVISIBLE);
            ibtNextPicture.setVisibility(View.VISIBLE);
            nextPicture();
            isChoosingProfilePicture = true;
        }
    }

    public void setImageBasedOnIndex(){
        ivProfilePictureSelector.setImageResource(getResources().getIdentifier("user_picture_" + (currentPictureIndex), "drawable", getPackageName()));
    }

    public void previousPicture(){
        if(0 < currentPictureIndex && currentPictureIndex <= maxPictureAmount){
            currentPictureIndex--;
            tvPictureNumberOutOf.setText("  Picture number " + currentPictureIndex + " out of " + maxPictureAmount + "  ");
            setImageBasedOnIndex();

            ibtNextPicture.setVisibility(View.VISIBLE);
            if(currentPictureIndex == 1)
                ibtPreviousPicture.setVisibility(View.INVISIBLE);
        }
    }

    public void nextPicture(){
        if(0 <= currentPictureIndex && currentPictureIndex < maxPictureAmount){
            currentPictureIndex++;
            tvPictureNumberOutOf.setText("   Picture number " + currentPictureIndex + " out of " + maxPictureAmount + "   ");
            setImageBasedOnIndex();

            if(1 < currentPictureIndex)
                ibtPreviousPicture.setVisibility(View.VISIBLE);
            if(currentPictureIndex == maxPictureAmount)
                ibtNextPicture.setVisibility(View.INVISIBLE);
        }
    }

    public void profilePictureSelected(){
        User.getCurrentUser().setProfilePictureId(getResources().getIdentifier("user_picture_" + (currentPictureIndex), "drawable", getPackageName()));
        updateUserProfilePictureIdInFirebaseAndPrimaryUser(User.getCurrentUser());
    }

    public void updateUserProfilePictureIdInFirebaseAndPrimaryUser(User user){
        AuthSessionHelper.verifySession(this, () -> {
            usersDb = FirebaseDatabase.getInstance();
            databaseReference = usersDb.getReference("users");
            databaseReference.child(user.getUid()).child("profilePictureId").setValue(user.getProfilePictureId()).addOnCompleteListener(new OnCompleteListener<Void>() {
                @Override
                public void onComplete(@NonNull Task<Void> task) {
                    if(fileAndDatabaseHelper.getPrimaryUserUid().equals(user.getUid()))
                        fileAndDatabaseHelper.updatePrimaryUserProfilePictureId(user.getProfilePictureId());

                    Toast.makeText(UserInfoScreen.this, "User profile picture successfully changed.", Toast.LENGTH_SHORT).show();

                    me.setClass(UserInfoScreen.this, UserInfoScreen.class);
                    startActivity(me);
                }
            });
        }, () -> Toast.makeText(UserInfoScreen.this, "No internet connection, can't change picture.", Toast.LENGTH_SHORT).show());
    }

    public void changePassword(){
        if (!passChangePasswordTests())
            return;

        FirebaseUser fbUser = FirebaseAuth.getInstance().getCurrentUser();
        if (!internetConnection || User.getCurrentUser() == null || fbUser == null) {
            Toast.makeText(this, "No internet connection, can't change password.", Toast.LENGTH_SHORT).show();
            return;
        }

        String oldPassword = etGetOldPassword.getText().toString();
        String newPassword = etGetNewPassword.getText().toString();
        AuthCredential credential = EmailAuthProvider.getCredential(user.getEmail(), oldPassword);

        fbUser.reauthenticate(credential).addOnCompleteListener(reauthTask -> {
            if (!reauthTask.isSuccessful()) {
                Toast.makeText(UserInfoScreen.this, "Current password is incorrect.", Toast.LENGTH_SHORT).show();
                return;
            }
            fbUser.updatePassword(newPassword).addOnCompleteListener(updateTask -> {
                if (updateTask.isSuccessful()) {
                    Toast.makeText(UserInfoScreen.this, "Password successfully changed.", Toast.LENGTH_SHORT).show();
                    etGetOldPassword.setText("");
                    etGetNewPassword.setText("");
                } else {
                    Toast.makeText(UserInfoScreen.this, "Failed to change password.", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    public boolean passChangePasswordTests(){
        String oldPassword = etGetOldPassword.getText().toString();
        String newPassword = etGetNewPassword.getText().toString();

        if (oldPassword.trim().isEmpty()) {
            Toast.makeText(this, "Enter your current password.", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (newPassword.trim().isEmpty()) {
            Toast.makeText(this, "Enter a new password.", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (newPassword.length() < 6 || newPassword.length() > 32) {
            Toast.makeText(this, "Password should be 6 to 32 characters long.", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    public void updatePlan(){
        boolean passTests = passUpdatePlanTests();

        if(passTests){
            if(internetConnection && User.getCurrentUser() != null){
                String targetCalories = etGetNewTargetCalories.getText().toString();
                String targetProteins = etGetNewTargetProteins.getText().toString();
                String targetFats = etGetNewTargetFats.getText().toString();
                Plan tmpPlan = new Plan(targetCalories, targetProteins, targetFats);

                if(Plan.isTheSamePlan(tmpPlan, currentGeneratedPlan))
                    tmpPlan.setGoal(chosenGoal);
                else{
                    if(Plan.isTheSamePlan(tmpPlan, user.getCurrentPlan()))
                        tmpPlan.setGoal(user.getCurrentPlan().getGoal());
                }

                Plan oldPlan = user.getCurrentPlan();
                oldPlan.setUntilDateAsToday();
                updateUserPlanInFirebaseAndInPrimaryUser(user.getUid(), oldPlan, tmpPlan);
            }
            else
                Toast.makeText(this, "No internet connection, can't change plan.", Toast.LENGTH_SHORT).show();
        }
    }

    public boolean passUpdatePlanTests(){
        String targetCalories = etGetNewTargetCalories.getText().toString().trim();
        String targetProteins = etGetNewTargetProteins.getText().toString().trim();
        String targetFats = etGetNewTargetFats.getText().toString().trim();

        if (!validateTargetValue(targetCalories, 5000, "Target calories"))
            return false;
        if (!validateTargetValue(targetProteins, 1000, "Target proteins"))
            return false;
        return validateTargetValue(targetFats, 1000, "Target fats");
    }

    private boolean validateTargetValue(String raw, double maxExclusive, String label) {
        if (raw.isEmpty() || raw.equals(".")) {
            Toast.makeText(UserInfoScreen.this, "One or more of the fields is empty.", Toast.LENGTH_SHORT).show();
            return false;
        }
        String[] parts = raw.split("\\.");
        if (parts.length > 1 && parts[1].length() > 3) {
            Toast.makeText(UserInfoScreen.this, label + " shouldn't be that specific.", Toast.LENGTH_SHORT).show();
            return false;
        }
        double value = FormatUtils.parseDouble(raw, -1);
        if (value <= 0 || value >= maxExclusive) {
            Toast.makeText(UserInfoScreen.this, label + " should be between 0 to " + (int) maxExclusive + ".", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    public void updateUserPlanInFirebaseAndInPrimaryUser(String uid, Plan oldPlan, Plan newPlan) {
        AuthSessionHelper.verifySession(this, () -> {
            usersDb = FirebaseDatabase.getInstance();
            databaseReference = usersDb.getReference("users").child(uid);

            databaseReference.get().addOnSuccessListener(new OnSuccessListener<DataSnapshot>() {
                @Override
                public void onSuccess(DataSnapshot dataSnapshot) {
                    if(User.getCurrentUser() == null)
                        return;

                    User loadedUser = new User(dataSnapshot);
                    ArrayList<Plan> previousPlans = loadedUser.receivePreviousPlans();

                    if (previousPlans.size() == 0)
                        previousPlans.add(oldPlan);
                    else {
                        int length = Math.toIntExact(dataSnapshot.child("previousPlans").getChildrenCount());
                        Plan oldestPlan = previousPlans.get(length - 1);

                        if (oldestPlan.getFromDate().equals(newPlan.getUntilDate()))
                            previousPlans.set((length - 1), oldPlan);
                        else
                            previousPlans.add(oldPlan);
                    }

                    databaseReference.child("currentPlan").setValue(newPlan).addOnSuccessListener(new OnSuccessListener<Void>() {
                        @Override
                        public void onSuccess(Void unused) {

                            databaseReference.child("previousPlans").setValue(previousPlans).addOnSuccessListener(new OnSuccessListener<Void>() {
                                @Override
                                public void onSuccess(Void unused) {
                                    Toast.makeText(UserInfoScreen.this, "Plan successfully updated.", Toast.LENGTH_SHORT).show();

                                    User.getCurrentUser().setCurrentPlan(newPlan);
                                    User.getCurrentUser().setPreviousPlans(previousPlans);

                                    if (fileAndDatabaseHelper.getPrimaryUserUid().equals(uid))
                                        fileAndDatabaseHelper.updatePrimaryUserPlan(User.getCurrentUser().getCurrentPlan());

                                    refreshPlanSummaryAndFields();
                                }
                            });

                        }
                    });
                }
            }).addOnFailureListener(new OnFailureListener() {
                @Override
                public void onFailure(@NonNull Exception e) {
                    Toast.makeText(UserInfoScreen.this, "Failed to update plan.", Toast.LENGTH_SHORT).show();
                }
            });
        }, () -> Toast.makeText(UserInfoScreen.this, "No internet connection, can't change plan.", Toast.LENGTH_SHORT).show());
    }

    public void generatePlanAlertDialog(){
        String currentWeight = user != null && user.getWeight() > 0 ? FormatUtils.formatDecimal(user.getWeight()) : "";
        PlanGeneratorDialog.show(this, currentWeight, selected -> {
            currentGeneratedPlan = selected;
            chosenGoal = selected.getGoal();
            etGetNewTargetCalories.setText(String.valueOf(Math.round(selected.getTargetCalories())));
            etGetNewTargetProteins.setText(String.valueOf(Math.round(selected.getTargetProteins())));
            etGetNewTargetFats.setText(String.valueOf(Math.round(selected.getTargetFats())));
        });
    }

    public void deleteUserAlertDialog(){
        AlertDialog.Builder adb = new AlertDialog.Builder(this);
        adb.setTitle("Delete account?");
        adb.setIcon(R.drawable.ic_delete_icon);
        adb.setMessage("Enter your password to permanently delete \"" + user.getUsername() + "\":");

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);

        final EditText etConfirmPassword = new EditText(this);
        etConfirmPassword.setHint("Current password");
        etConfirmPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        container.addView(etConfirmPassword);
        adb.setView(container);

        adb.setPositiveButton("Yes, delete", (dialogInterface, i) -> {
            String password = etConfirmPassword.getText().toString();
            if (password.trim().isEmpty()) {
                Toast.makeText(UserInfoScreen.this, "Please enter your password to confirm.", Toast.LENGTH_SHORT).show();
                return;
            }
            deleteUser(password);
        });

        adb.setNegativeButton("No, cancel", null);
        adb.show();
    }

    public void setPrimaryUser(){
        Toast.makeText(this, "Primary user selected.", Toast.LENGTH_SHORT).show();
        btRemovePrimaryUser.setVisibility(View.VISIBLE);
        btSetPrimaryUser.setVisibility(View.GONE);
        fileAndDatabaseHelper.setPrimaryUser(user);
    }

    public void removePrimaryUser(){
        Toast.makeText(this, "Primary user deselected.", Toast.LENGTH_SHORT).show();
        fileAndDatabaseHelper.removePrimaryUser();

        btRemovePrimaryUser.setVisibility(View.GONE);
        btSetPrimaryUser.setVisibility(View.VISIBLE);
    }

    public void deleteUser(String currentPassword){
        FirebaseUser fbUser = FirebaseAuth.getInstance().getCurrentUser();
        if (!internetConnection || fbUser == null) {
            Toast.makeText(this, "No internet connection, can't delete user.", Toast.LENGTH_SHORT).show();
            return;
        }

        AuthCredential credential = EmailAuthProvider.getCredential(user.getEmail(), currentPassword);
        fbUser.reauthenticate(credential).addOnCompleteListener(reauthTask -> {
            if (!reauthTask.isSuccessful()) {
                Toast.makeText(UserInfoScreen.this, "Incorrect password.", Toast.LENGTH_SHORT).show();
                return;
            }

            Map<String, Object> removals = new HashMap<>();
            removals.put("users/" + user.getUid(), null);
            removals.put("usernames/" + User.normalizeUsernameKey(user.getUsername()), null);

            FirebaseDatabase.getInstance().getReference().updateChildren(removals).addOnCompleteListener(dbTask -> {
                if (!dbTask.isSuccessful()) {
                    Toast.makeText(UserInfoScreen.this, "Failed to delete user data.", Toast.LENGTH_SHORT).show();
                    return;
                }

                fbUser.delete().addOnCompleteListener(delTask -> {
                    if (delTask.isSuccessful()) {
                        Toast.makeText(UserInfoScreen.this, "User deleted successfully.", Toast.LENGTH_SHORT).show();
                        logoutUser();
                    } else {
                        Toast.makeText(UserInfoScreen.this, "Failed to delete auth account.", Toast.LENGTH_SHORT).show();
                    }
                });
            });
        });
    }

    public void logoutUser(){
        FirebaseAuth.getInstance().signOut();
        User.setCurrentUser(null);
        me.setClass(UserInfoScreen.this, LoginAndRegister.class);
        DailyMenu.restartDailyMenusFile(UserInfoScreen.this);
        DailyMenu.setTodayMenu(null);

        if(fileAndDatabaseHelper != null && user != null && fileAndDatabaseHelper.checkIfPrimaryUserExist()){
            if(fileAndDatabaseHelper.getPrimaryUserUid().equals(user.getUid()))
                fileAndDatabaseHelper.removePrimaryUser();
        }

        me.putExtra("cameFromLogout", true);
        startActivity(me);
    }

    public void setCustomNetworkConnectionReceiver(){
        try{
            unregisterReceiver(networkConnectionReceiver);
        }
        catch (IllegalArgumentException e){
            e.getStackTrace();
        }

        networkConnectionReceiver = null;
        networkConnectionReceiver = new NetworkConnectionReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                try {
                    internetConnection = isOnline(context);

                    if(internetConnection) {
                        btChoseProfilePicture.setVisibility(View.VISIBLE);
                        tvNoInternetConnectionToChangePictureMessage.setVisibility(View.INVISIBLE);
                    }
                    else {
                        btChoseProfilePicture.setVisibility(View.INVISIBLE);
                        tvNoInternetConnectionToChangePictureMessage.setVisibility(View.VISIBLE);
                    }

                }
                catch (Exception e) {
                    e.printStackTrace();
                }
            }
        };
    }

    private void refreshPlanSummaryAndFields() {
        User current = User.getCurrentUser();
        if (current == null || current.getCurrentPlan() == null)
            return;
        Plan plan = current.getCurrentPlan();
        long cal = Math.round(plan.getTargetCalories());
        long pro = Math.round(plan.getTargetProteins());
        long fat = Math.round(plan.getTargetFats());
        if (tvCurrentPlanSummary != null) {
            tvCurrentPlanSummary.setText(plan.getGoal() + " • " + cal + " kcal • " + pro + "g P • " + fat + "g F");
        }
        etGetNewTargetCalories.setText(String.valueOf(cal));
        etGetNewTargetProteins.setText(String.valueOf(pro));
        etGetNewTargetFats.setText(String.valueOf(fat));
    }

    public void initiateVideoPlayer(){
        bgVideo.init(me.getBooleanExtra("useVideos", true), R.drawable.user_info_screen_background, R.raw.user_selection_screen_background_video);
    }

    public void initiateMediaPlayer(){
        mediaPlayer = MediaPlayer.create(UserInfoScreen.this, activeSong.getId());
        mediaPlayer.setLooping(true);
        if(me.getBooleanExtra("playMusic", true)){
            mediaPlayer.start();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(@NonNull Menu menu) {
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.user_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int itemID = item.getItemId();
        if(itemID == R.id.sendToMusicMaster){
            me.setClass(UserInfoScreen.this, MusicMaster.class);
            me.putExtra("cameToMusicMasterFrom", getLocalClassName());
            startActivity(me);
        }

        if(itemID == R.id.sendToSettings){
            me.setClass(UserInfoScreen.this, SettingsSetter.class);
            me.putExtra("cameToSettingsFrom", getLocalClassName());
            startActivity(me);
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onPostResume() {
        super.onPostResume();
        if (bgVideo != null)
            bgVideo.onPostResume(me.getBooleanExtra("useVideos", true), R.drawable.user_info_screen_background, R.raw.user_selection_screen_background_video);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (networkConnectionReceiver != null) {
            IntentFilter networkConnectionFilter = new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION);
            ContextCompat.registerReceiver(this, networkConnectionReceiver, networkConnectionFilter, ContextCompat.RECEIVER_NOT_EXPORTED);
        }
        if (mediaPlayer != null) {
            if (me.getBooleanExtra("playMusic", true)) {
                if (!mediaPlayer.isPlaying())
                    mediaPlayer.start();
            } else if (mediaPlayer.isPlaying()) {
                mediaPlayer.pause();
            }
        }
    }

    @Override
    protected void onPause() {
        if (networkConnectionReceiver != null) {
            try{
                unregisterReceiver(networkConnectionReceiver);
            }
            catch (IllegalArgumentException e){
                e.getStackTrace();
            }
        }

        if (bgVideo != null)
            bgVideo.onPause(me.getBooleanExtra("useVideos", true));
        if (mediaPlayer != null && mediaPlayer.isPlaying())
            mediaPlayer.pause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (bgVideo != null)
            bgVideo.onDestroy();
        if (mediaPlayer != null) {
            if (mediaPlayer.isPlaying())
                mediaPlayer.stop();
            mediaPlayer.release();
            mediaPlayer = null;
        }
        super.onDestroy();
    }

    @Override
    public void onClick(View v) {
        int viewId = v.getId();

        if(viewId == btSendToProfilePictureSelection.getId())
            switchBetweenProfilePictureSelectionAndUserInfoScreen();

        if(viewId == btChangePassword.getId())
            changePassword();

        if(viewId == btLogoutUser.getId())
            logoutUser();

        if(viewId == btDeleteUser.getId())
            deleteUserAlertDialog();

        if(viewId == ibtNextPicture.getId())
            nextPicture();

        if(viewId == ibtPreviousPicture.getId())
            previousPicture();

        if(viewId == btChoseProfilePicture.getId())
            profilePictureSelected();

        if(viewId == btCancelProfilePictureSelection.getId())
            switchBetweenProfilePictureSelectionAndUserInfoScreen();

        if(viewId == btGetHelpCreatingANewPlan.getId())
            generatePlanAlertDialog();

        if(viewId == btUpdatePlan.getId())
            updatePlan();

        if(viewId == btRemovePrimaryUser.getId())
            removePrimaryUser();

        if(viewId == btSetPrimaryUser.getId())
            setPrimaryUser();
    }
}