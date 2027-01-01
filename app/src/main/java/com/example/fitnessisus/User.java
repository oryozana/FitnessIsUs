package com.example.fitnessisus;

import android.content.Context;

import com.google.firebase.database.DataSnapshot;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;

public class User {
    private static User currentUser;
    private final String uid;
    private final String username;
    private final String email;
    private final double startingWeight;
    private double weight;
    private Plan currentPlan;
    private ArrayList<Plan> previousPlans;
    private String userDailyMenus;
    private int profilePictureId;

    public User(DataSnapshot dataSnapshot) {
        String keyUid = dataSnapshot.getKey();
        Object uidVal = dataSnapshot.child("uid").getValue();
        this.uid = uidVal != null ? String.valueOf(uidVal) : (keyUid != null ? keyUid : "");

        Object nameVal = dataSnapshot.child("username").getValue();
        this.username = nameVal != null ? String.valueOf(nameVal) : "";

        this.currentPlan = new Plan(dataSnapshot.child("currentPlan"), Plan.CURRENT_PLAN);

        this.previousPlans = new ArrayList<>();
        for (DataSnapshot planInfo : dataSnapshot.child("previousPlans").getChildren())
            this.previousPlans.add(new Plan(planInfo, Plan.PREVIOUS_PLANS));

        Object emailVal = dataSnapshot.child("email").getValue();
        this.email = emailVal != null ? String.valueOf(emailVal) : "";
        this.startingWeight = FormatUtils.parseDouble(String.valueOf(dataSnapshot.child("startingWeight").getValue()), 0);
        this.weight = FormatUtils.parseDouble(String.valueOf(dataSnapshot.child("weight").getValue()), this.startingWeight);
        this.profilePictureId = FormatUtils.parseInt(String.valueOf(dataSnapshot.child("profilePictureId").getValue()), R.drawable.user_picture_1);

        Object menusVal = dataSnapshot.child("userDailyMenus").getValue();
        this.userDailyMenus = menusVal != null ? String.valueOf(menusVal) : "";
    }

    public User(String uid, String username, String email, double startingWeight, Plan currentPlan, int profilePictureId, String dailyMenus) {
        this.uid = uid;
        this.username = username;
        this.email = email;
        this.startingWeight = startingWeight;
        this.weight = startingWeight;
        this.currentPlan = currentPlan;
        this.profilePictureId = profilePictureId;
        this.userDailyMenus = dailyMenus;
    }

    public User(String uid, String username, String email, String startingWeight, String weight,
                String planFromDate, String planUntilDate, String targetCalories, String targetProteins,
                String targetFats, String goal, String profilePictureId, String dailyMenus) {
        this.uid = uid;
        this.username = username;
        this.email = email;
        this.startingWeight = FormatUtils.parseDouble(startingWeight, 0);
        this.weight = FormatUtils.parseDouble(weight, this.startingWeight);
        this.currentPlan = new Plan(planFromDate, planUntilDate, targetCalories, targetProteins, targetFats, goal);
        this.profilePictureId = FormatUtils.parseInt(profilePictureId, R.drawable.user_picture_1);
        this.userDailyMenus = dailyMenus != null ? dailyMenus : "";
    }

    public void generatePreviousPlans(DataSnapshot dataSnapshot) {
        this.previousPlans = new ArrayList<>();
        for (DataSnapshot planInfo : dataSnapshot.getChildren())
            this.previousPlans.add(new Plan(planInfo, Plan.PREVIOUS_PLANS));
    }

    public ArrayList<Plan> receivePreviousPlans() {
        return this.previousPlans;
    }

    public String getUid() {
        return uid;
    }

    public String getUsername() {
        return username;
    }

    public static String normalizeUsernameKey(String rawUsername) {
        if (rawUsername == null)
            return "";
        return rawUsername.trim().toLowerCase(Locale.ROOT);
    }

    public String getEmail() {
        return email;
    }

    public double getStartingWeight() {
        return startingWeight;
    }

    public double getWeight() {
        return weight;
    }

    public void setWeight(double weight) {
        this.weight = weight;
    }

    public Plan getCurrentPlan() {
        this.currentPlan.setUntilDateAsToday();
        return currentPlan;
    }

    public void setCurrentPlan(Plan currentPlan) {
        this.currentPlan = currentPlan;
    }

    public void setPreviousPlans(ArrayList<Plan> previousPlans) {
        this.previousPlans = previousPlans;
    }

    public boolean hasPreviousPlans() {
        return previousPlans != null;
    }

    public int getProfilePictureId() {
        return profilePictureId;
    }

    public void setProfilePictureId(int profilePictureId) {
        this.profilePictureId = profilePictureId;
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static void setCurrentUser(User currentUser) {
        User.currentUser = currentUser;
    }

    public String getUserDailyMenus() {
        return userDailyMenus;
    }

    public void downloadUserDailyMenusFromTemporaryFile(Context context) {
        DailyMenu.fillMissingDailyMenusDates(context);
        this.userDailyMenus = DailyMenu.getTodayMenu().generateDailyMenuDescriptionForFiles();

        for (DailyMenu dailyMenu : DailyMenu.getDailyMenusFromFile(context)) {
            if (!dailyMenu.getDate().equals(DailyMenu.getTodayMenu().getDate()))
                this.userDailyMenus += dailyMenu.generateDailyMenuDescriptionForFiles();
        }
    }

    public void uploadUserDailyMenusIntoTemporaryFile(Context context) {
        if (this.userDailyMenus == null || this.userDailyMenus.isEmpty())
            return;

        String[] dataParts = this.userDailyMenus.split("DailyMenu ");
        DailyMenu.restartDailyMenusFile(context);

        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd_MM_yyyy");
        String currentDate = dtf.format(LocalDateTime.now());

        for (int i = 0; i < dataParts.length; i++) {
            if (!dataParts[i].replaceAll(" ", "").isEmpty()) {
                dataParts[i] = "       DailyMenu " + dataParts[i];
                if (dataParts[i].split(" date: ")[1].split(" \\}")[0].equals(currentDate))
                    DailyMenu.setTodayMenu(DailyMenu.generateDailyMenuObjectFromFile(dataParts[i]));
                DailyMenu.saveDailyMenuIntoFile(DailyMenu.generateDailyMenuObjectFromFile(dataParts[i]), context);
            }
        }
    }

    @Override
    public String toString() {
        return this.username + " , " + this.email + " , " + this.startingWeight + " , " + this.weight + " , " + this.currentPlan.toString();
    }
}
