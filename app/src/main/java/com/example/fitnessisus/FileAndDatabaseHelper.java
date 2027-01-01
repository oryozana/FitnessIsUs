package com.example.fitnessisus;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;

public class FileAndDatabaseHelper {
    private static SQLiteDatabase sqdb;
    private static DBHelper my_db;
    private final Context context;
    private final Intent me;

    public FileAndDatabaseHelper(Context context, Intent me){
        FileAndDatabaseHelper.my_db = new DBHelper(context);
        this.context = context;
        this.me = me;
    }

    public FileAndDatabaseHelper(Context context){
        FileAndDatabaseHelper.my_db = new DBHelper(context);
        this.context = context;
        this.me = null;
    }

    public String getFileData(String fileName){
        String currentLine = "", allData = "";
        try{
            FileInputStream is = context.openFileInput(fileName);
            InputStreamReader isr = new InputStreamReader(is);
            BufferedReader br = new BufferedReader(isr);

            currentLine = br.readLine();
            while(currentLine != null){
                allData += currentLine + "\n";
                currentLine = br.readLine();
            }
            br.close();
        }
        catch (IOException e) {
            e.printStackTrace();
        }
        return allData;
    }

    public Song implementSettingsData(){
        if(isSettingsExist() && me != null){
            me.putExtra("playMusic", getPlayMusicStatus());
            me.putExtra("useVideos", getUseVideosStatus());
            me.putExtra("sendNotifications", getSendNotificationsStatus());
            me.putExtra("showDigitalClock", getShowDigitalClockStatus());
            me.putExtra("activeSong", getCurrentActiveSong());
            me.putExtra("shuffle", getShuffleStatus());

            return getCurrentActiveSong();
        }
        return Song.getActiveSong();
    }

    public void firstInitiateSettings(){
        SharedPreferences sharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE);

        sharedPreferences.edit().putBoolean("PlayMusic ?: ", false).apply();
        sharedPreferences.edit().putBoolean("UseVideos ?: ", true).apply();
        sharedPreferences.edit().putBoolean("SendNotifications ?: ", true).apply();
        sharedPreferences.edit().putBoolean("ShowDigitalClock ?: ", true).apply();
        sharedPreferences.edit().putString("ActiveSongName: ", Song.getSongs().get(0).getName()).apply();
        sharedPreferences.edit().putBoolean("Shuffle ?: ", false).apply();
    }

    public void updateAppSettings(boolean[] newSettings){
        SharedPreferences sharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE);

        sharedPreferences.edit().putBoolean("PlayMusic ?: ", newSettings[0]).apply();
        sharedPreferences.edit().putBoolean("UseVideos ?: ", newSettings[1]).apply();
        sharedPreferences.edit().putBoolean("SendNotifications ?: ", newSettings[2]).apply();
        sharedPreferences.edit().putBoolean("ShowDigitalClock ?: ", newSettings[3]).apply();
    }

    public void updateSongSettings(String activeSongName, boolean shuffle){
        SharedPreferences sharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE);

        sharedPreferences.edit().putString("ActiveSongName: ", activeSongName).apply();
        sharedPreferences.edit().putBoolean("Shuffle ?: ", shuffle).apply();
    }

    public boolean isSettingsExist(){
        SharedPreferences sharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE);
        return sharedPreferences.contains("PlayMusic ?: ");
    }

    public void saveRandomizeSongName(){
        SharedPreferences sharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE);
        sharedPreferences.edit().putString("ActiveSongName: ", Song.getSongs().get(((int)(Math.random() * Song.getSongs().size()))).getName()).apply();
    }

    public boolean getPlayMusicStatus(){
        SharedPreferences sharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE);
        return sharedPreferences.getBoolean("PlayMusic ?: ", false);
    }

    public boolean getUseVideosStatus(){
        SharedPreferences sharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE);
        return sharedPreferences.getBoolean("UseVideos ?: ", true);
    }

    public void setSendNotificationsStatus(boolean status){
        SharedPreferences sharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE);
        sharedPreferences.edit().putBoolean("SendNotifications ?: ", status).apply();
    }

    public boolean getSendNotificationsStatus(){
        SharedPreferences sharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE);
        return sharedPreferences.getBoolean("SendNotifications ?: ", true);
    }

    public boolean getShowDigitalClockStatus(){
        SharedPreferences sharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE);
        return sharedPreferences.getBoolean("ShowDigitalClock ?: ", true);
    }

    public Song getActiveSongAndShuffleIfNeedTo(){
        SharedPreferences sharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE);

        if(getShuffleStatus())
            saveRandomizeSongName();

        String songName = sharedPreferences.getString("ActiveSongName: ", Song.getSongs().get(0).getName());
        Song tmp = Song.getSongByName(songName);

        if(tmp != null)
            tmp.playSong();
        else
            return Song.getSongs().get(0);

        return tmp;
    }

    public boolean hasCurrentActiveSong(){
        SharedPreferences sharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE);
        return !sharedPreferences.getString("ActiveSongName: ", "").equals("");
    }

    public Song getCurrentActiveSong(){
        SharedPreferences sharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE);

        if(Song.getSongs() == null)
            Song.initiateSongs();

        String songName = sharedPreferences.getString("ActiveSongName: ", Song.getSongs().get(0).getName());
        Song tmp = Song.getSongByName(songName);

        if(tmp != null)
            tmp.playSong();
        else
            return Song.getSongs().get(0);

        return tmp;
    }

    public boolean getShuffleStatus(){
        SharedPreferences sharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE);
        return sharedPreferences.getBoolean("Shuffle ?: ", false);
    }

    public void updateWeatherConditions(String cityName, String forecast, String temperature, String updatedAt, String dateOfUpdate){
        SharedPreferences sharedPreferences = context.getSharedPreferences("weather", Context.MODE_PRIVATE);

        sharedPreferences.edit().putString("CityName: ", cityName).apply();
        sharedPreferences.edit().putString("Forecast: ", forecast).apply();
        sharedPreferences.edit().putString("Temperature: ", temperature).apply();
        sharedPreferences.edit().putString("UpdatedAt: ", updatedAt).apply();
        sharedPreferences.edit().putString("DateOfUpdate: ", dateOfUpdate).apply();
    }

    public void updateCityName(String cityName){
        SharedPreferences sharedPreferences = context.getSharedPreferences("weather", Context.MODE_PRIVATE);

        sharedPreferences.edit().putString("CityName: ", cityName).apply();
        sharedPreferences.edit().putString("Forecast: ", "").apply();
        sharedPreferences.edit().putString("Temperature: ", "").apply();
        sharedPreferences.edit().putString("UpdatedAt: ", "").apply();
        sharedPreferences.edit().putString("DateOfUpdate: ", "").apply();
    }

    public boolean isNeedToUpdateWeather(){
        String dateStr = getDateOfUpdate();
        if (dateStr == null || dateStr.isEmpty())
            return true;
        try {
            LocalDateTime updatedAt = LocalDateTime.parse(dateStr).plusHours(1);
            return LocalDateTime.now(ZoneId.of("Asia/Jerusalem")).isAfter(updatedAt);
        } catch (Exception e) {
            return true;
        }
    }

    public boolean hasWeatherConditions(){
        SharedPreferences sharedPreferences = context.getSharedPreferences("weather", Context.MODE_PRIVATE);
        return !sharedPreferences.getString("Forecast: ", "").equals("");
    }

    public boolean hasCityName(){
        SharedPreferences sharedPreferences = context.getSharedPreferences("weather", Context.MODE_PRIVATE);
        return !sharedPreferences.getString("CityName: ", "").equals("");
    }

    public String getCityName() {
        SharedPreferences sharedPreferences = context.getSharedPreferences("weather", Context.MODE_PRIVATE);
        return sharedPreferences.getString("CityName: ", "");
    }

    public String getForecast(){
        SharedPreferences sharedPreferences = context.getSharedPreferences("weather", Context.MODE_PRIVATE);
        return sharedPreferences.getString("Forecast: ", "");
    }

    public String getTemperature(){
        SharedPreferences sharedPreferences = context.getSharedPreferences("weather", Context.MODE_PRIVATE);
        return sharedPreferences.getString("Temperature: ", "");
    }

    public String getUpdatedAt(){
        SharedPreferences sharedPreferences = context.getSharedPreferences("weather", Context.MODE_PRIVATE);
        return sharedPreferences.getString("UpdatedAt: ", "");
    }

    public String getDateOfUpdate(){
        SharedPreferences sharedPreferences = context.getSharedPreferences("weather", Context.MODE_PRIVATE);
        return sharedPreferences.getString("DateOfUpdate: ", "");
    }

    public void setPrimaryUser(User user){
        if(user != null){
            SharedPreferences sharedPreferences = context.getSharedPreferences("primary_user", Context.MODE_PRIVATE);
            sharedPreferences.edit()
                    .clear()
                    .putString("Uid: ", user.getUid())
                    .putString("Username: ", user.getUsername())
                    .putString("Email: ", user.getEmail())
                    .putString("StartingWeight: ", String.valueOf(user.getStartingWeight()))
                    .putString("Weight: ", String.valueOf(user.getWeight()))
                    .putString("FromDate: ", user.getCurrentPlan().getFromDate())
                    .putString("UntilDate: ", user.getCurrentPlan().getUntilDate())
                    .putString("TargetCalories: ", String.valueOf(user.getCurrentPlan().getTargetCalories()))
                    .putString("TargetProteins: ", String.valueOf(user.getCurrentPlan().getTargetProteins()))
                    .putString("TargetFats: ", String.valueOf(user.getCurrentPlan().getTargetFats()))
                    .putString("Goal: ", user.getCurrentPlan().getGoal())
                    .putString("ProfilePictureId: ", String.valueOf(user.getProfilePictureId()))
                    .putString("DailyMenus: ", user.getUserDailyMenus())
                    .apply();
        }
    }

    public boolean hasPrimaryUser(){
        return checkIfPrimaryUserExist();
    }

    public void updatePrimaryUserPlan(Plan plan){
        SharedPreferences sharedPreferences = context.getSharedPreferences("primary_user", Context.MODE_PRIVATE);
        sharedPreferences.edit()
                .putString("FromDate: ", plan.getFromDate())
                .putString("UntilDate: ", plan.getUntilDate())
                .putString("TargetCalories: ", String.valueOf(plan.getTargetCalories()))
                .putString("TargetProteins: ", String.valueOf(plan.getTargetProteins()))
                .putString("TargetFats: ", String.valueOf(plan.getTargetFats()))
                .putString("Goal: ", plan.getGoal())
                .apply();
    }

    public void updatePrimaryUserDailyMenus(String dailyMenus){
        SharedPreferences sharedPreferences = context.getSharedPreferences("primary_user", Context.MODE_PRIVATE);
        sharedPreferences.edit().putString("DailyMenus: ", dailyMenus).apply();
    }

    public void updatePrimaryUserProfilePictureId(int profilePictureId){
        SharedPreferences sharedPreferences = context.getSharedPreferences("primary_user", Context.MODE_PRIVATE);
        sharedPreferences.edit().putString("ProfilePictureId: ", String.valueOf(profilePictureId)).apply();
    }

    public User getPrimaryUser(){
        if (!checkIfPrimaryUserExist())
            return null;

        SharedPreferences sharedPreferences = context.getSharedPreferences("primary_user", Context.MODE_PRIVATE);
        String uid = sharedPreferences.getString("Uid: ", "");
        String username = sharedPreferences.getString("Username: ", "");
        String email = sharedPreferences.getString("Email: ", "");
        String startingWeight = sharedPreferences.getString("StartingWeight: ", "0");
        String weight = sharedPreferences.getString("Weight: ", "0");
        String fromDate = sharedPreferences.getString("FromDate: ", "");
        String untilDate = sharedPreferences.getString("UntilDate: ", "");
        String targetCalories = sharedPreferences.getString("TargetCalories: ", "0");
        String targetProteins = sharedPreferences.getString("TargetProteins: ", "0");
        String targetFats = sharedPreferences.getString("TargetFats: ", "0");
        String goal = sharedPreferences.getString("Goal: ", "Custom");
        String profilePictureId = sharedPreferences.getString("ProfilePictureId: ", "");
        String dailyMenus = sharedPreferences.getString("DailyMenus: ", "");

        return new User(uid, username, email, startingWeight, weight, fromDate, untilDate,
                targetCalories, targetProteins, targetFats, goal, profilePictureId, dailyMenus);
    }

    public String getPrimaryUserUid(){
        if (checkIfPrimaryUserExist()) {
            SharedPreferences sharedPreferences = context.getSharedPreferences("primary_user", Context.MODE_PRIVATE);
            return sharedPreferences.getString("Uid: ", "");
        }
        return "";
    }

    public String getPrimaryUsername(){
        if(checkIfPrimaryUserExist()){
            SharedPreferences sharedPreferences = context.getSharedPreferences("primary_user", Context.MODE_PRIVATE);
            return sharedPreferences.getString("Username: ", "");
        }
        return "";
    }

    public boolean checkIfPrimaryUserExist(){
        SharedPreferences sharedPreferences = context.getSharedPreferences("primary_user", Context.MODE_PRIVATE);
        if (sharedPreferences.contains("Password: "))
            sharedPreferences.edit().remove("Password: ").apply();
        String uid = sharedPreferences.getString("Uid: ", "");
        String username = sharedPreferences.getString("Username: ", "");
        return !uid.isEmpty() && !username.isEmpty();
    }

    public void removePrimaryUser() {
        SharedPreferences sharedPreferences = context.getSharedPreferences("primary_user", Context.MODE_PRIVATE);
        sharedPreferences.edit()
                .remove("Password: ")
                .putString("Uid: ", "")
                .putString("Username: ", "")
                .putString("Email: ", "")
                .putString("StartingWeight: ", "")
                .putString("Weight: ", "")
                .putString("FromDate: ", "")
                .putString("UntilDate: ", "")
                .putString("TargetCalories: ", "")
                .putString("TargetProteins: ", "")
                .putString("TargetFats: ", "")
                .putString("Goal: ", "")
                .putString("ProfilePictureId: ", "")
                .putString("DailyMenus: ", "")
                .apply();
    }

    public void addIngredientIntoLocalDatabase(Ingredient ingredient){
        ContentValues cv = new ContentValues();

        cv.put(DBHelper.INGREDIENT_NAME, ingredient.getName());
        cv.put(DBHelper.PROTEINS, ingredient.getProteins());
        cv.put(DBHelper.FATS, ingredient.getFats());
        cv.put(DBHelper.CALORIES, ingredient.getCalories());
        cv.put(DBHelper.INGREDIENT_PICTURE_ID, ingredient.getImgId());

        sqdb = my_db.getWritableDatabase();
        sqdb.insert(DBHelper.TABLE_NAME, null, cv);
        sqdb.close();
    }

    public ArrayList<Ingredient> getAllOfTheIngredients() {
        sqdb = my_db.getWritableDatabase();

        Cursor c = sqdb.query(DBHelper.TABLE_NAME, new String[] {DBHelper.INGREDIENT_NAME, DBHelper.PROTEINS, DBHelper.FATS, DBHelper.CALORIES, DBHelper.INGREDIENT_PICTURE_ID},null, null, null, null, null);

        int col1 = c.getColumnIndex(DBHelper.INGREDIENT_NAME);
        int col2 = c.getColumnIndex(DBHelper.PROTEINS);
        int col3 = c.getColumnIndex(DBHelper.FATS);
        int col4 = c.getColumnIndex(DBHelper.CALORIES);
        int col5 = c.getColumnIndex(DBHelper.INGREDIENT_PICTURE_ID);

        c.moveToFirst();

        ArrayList<Ingredient> ingredients = new ArrayList<Ingredient>();
        while(!c.isAfterLast()) {
            String t1 = c.getString(col1);
            double t2 = c.getDouble(col2);
            double t3 = c.getDouble(col3);
            double t4 = c.getDouble(col4);
            int t5 = c.getInt(col5);

            ingredients.add(new Ingredient(t1, 100, t2, t3, t4, t5));
            c.moveToNext();
        }

        c.close();
        sqdb.close();
        return ingredients;
    }

    public boolean isDatabaseEmpty() {
        sqdb = my_db.getWritableDatabase();
        boolean flag = true;

        Cursor c = sqdb.query(DBHelper.TABLE_NAME,null, null, null, null, null, null);
        c.moveToFirst();

        if(!c.isAfterLast())
            flag = false;

        c.close();
        sqdb.close();

        return flag;
    }
}
