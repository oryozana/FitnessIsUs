package com.example.fitnessisus;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.sqlite.SQLiteDatabase;
import android.media.MediaPlayer;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.RelativeLayout;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;

import org.json.JSONObject;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    NetworkConnectionReceiver networkConnectionReceiver;
    boolean isInternetConnectionAvailable = true;

    UploadInfoTask uploadInfoTask;

    private TextClock textClock;

    RelativeLayout weatherLayout;
    TextView tvCityName, tvForecast, tvCurrentTemperature, tvUpdatedAt;

    BottomNavigationView bottomNavigationView;
    HomeFragment homeFragment = new HomeFragment();
    FoodSelectionFragment foodSelectionFragment = new FoodSelectionFragment();
    CustomMealsFragment customMealsFragment = new CustomMealsFragment();
    StatisticsFragment statisticsFragment = new StatisticsFragment();

    private BackgroundVideoController bgVideo;
    private MediaPlayer mediaPlayer;

    FileAndDatabaseHelper fADHelper = new FileAndDatabaseHelper(MainActivity.this);
    DailyMenu todayMenu;
    Song activeSong;

    String currentDate;
    int currentHour;

    private static boolean isInActivity = true;

    Intent me;

    public static boolean isActivityActive() {
        return isInActivity;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdgeHelper.setup(this);
        setContentView(R.layout.activity_main);
        EdgeToEdgeHelper.applyStatusBarColor(this);
        EdgeToEdgeHelper.applyTopAndSideInsets(this, findViewById(R.id.mainActivityContent));

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
            }
        });

        me = getIntent();
        if (me.hasExtra("cameFromLogin")) {
            Toast.makeText(this, "Welcome back " + User.getCurrentUser().getUsername() + "!", Toast.LENGTH_SHORT).show();
            me.removeExtra("cameFromLogin");
        }

        isInActivity = true;

        ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);  // Set initial value.
        NetworkInfo networkInfo = connectivityManager.getActiveNetworkInfo();
        isInternetConnectionAvailable = (networkInfo != null && networkInfo.isConnected());

        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd_MM_yyyy");
        LocalDateTime today = LocalDateTime.now();
        currentDate = dtf.format(today);

        Calendar calendar = Calendar.getInstance();
        currentHour = calendar.get(Calendar.HOUR_OF_DAY);

        textClock = (TextClock) findViewById(R.id.mainActivityTextClock);

        bgVideo = new BackgroundVideoController(
                this,
                findViewById(R.id.mainActivityVideoView),
                findViewById(R.id.mainActivityBackgroundImage)
        );

        weatherLayout = (RelativeLayout) findViewById(R.id.weatherLayout);
        tvCityName = (TextView) findViewById(R.id.tvCityName);
        tvForecast = (TextView) findViewById(R.id.tvForecast);
        tvCurrentTemperature = (TextView) findViewById(R.id.tvCurrentTemperature);
        tvUpdatedAt = (TextView) findViewById(R.id.tvUpdatedAt);

        bottomNavigationView = findViewById(R.id.bnvMain);
        bottomNavigationView.setOnItemSelectedListener(new NavigationBarView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                int itemId = item.getItemId();

                weatherLayout.setVisibility(View.INVISIBLE);
                textClock.setVisibility(View.INVISIBLE);

                if (itemId == R.id.sendToHome) {
                    getSupportFragmentManager().beginTransaction().replace(R.id.mainActivityFrameLayout, homeFragment).commit();

                    FileAndDatabaseHelper fileAndDatabaseHelper = new FileAndDatabaseHelper(MainActivity.this, me);
                    if(fileAndDatabaseHelper.getShowDigitalClockStatus())
                        textClock.setVisibility(View.VISIBLE);
                    else
                        weatherLayout.setVisibility(View.VISIBLE);

                    fileAndDatabaseHelper.implementSettingsData();
                    return true;
                }

                if (itemId == R.id.sendToFoodSelection) {
                    getSupportFragmentManager().beginTransaction().replace(R.id.mainActivityFrameLayout, foodSelectionFragment).commit();
                    return true;
                }

                if (itemId == R.id.sendToCustomMeals) {
                    getSupportFragmentManager().beginTransaction().replace(R.id.mainActivityFrameLayout, customMealsFragment).commit();
                    return true;
                }

                if (itemId == R.id.sendToStatistics) {
                    getSupportFragmentManager().beginTransaction().replace(R.id.mainActivityFrameLayout, statisticsFragment).commit();
                    return true;
                }

                return false;
            }
        });

        setCustomNetworkConnectionReceiver();

        me = createTheFirstIntent(me, savedInstanceState);
        if (me.hasExtra("activeSong"))
            activeSong = (Song) me.getSerializableExtra("activeSong");

        FileAndDatabaseHelper fileAndDatabaseHelper = new FileAndDatabaseHelper(this, me);
        activeSong = fileAndDatabaseHelper.implementSettingsData();

        Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.mainActivityFrameLayout);
        boolean onHomeTab = (savedInstanceState == null) || (currentFragment instanceof HomeFragment);
        if (onHomeTab) {
            if (fileAndDatabaseHelper.getShowDigitalClockStatus())
                textClock.setVisibility(View.VISIBLE);
            else
                weatherLayout.setVisibility(View.VISIBLE);
        } else {
            textClock.setVisibility(View.INVISIBLE);
            weatherLayout.setVisibility(View.INVISIBLE);
        }

        if(todayMenu != null)
            DailyMenu.saveDailyMenuIntoFile(todayMenu, MainActivity.this);

        DailyMenu.setDailyMenus(MainActivity.this);
        DailyMenu.setTodayMenu(DailyMenu.getTodayMenu());

        initiateMediaPlayer();
        initiateVideoPlayer();
    }

    public Intent createTheFirstIntent(Intent me, Bundle savedInstanceState) {
        if (!me.hasExtra("exists")) {
            me = new Intent(this, UserInfoScreen.class);
            me.putExtra("exists", true);
            me.putExtra("currentDate", currentDate);

            Song.initiateSongs();

            FileAndDatabaseHelper fileAndDatabaseHelper = new FileAndDatabaseHelper(MainActivity.this, me);
            if (!fileAndDatabaseHelper.isSettingsExist()) {
                fileAndDatabaseHelper.firstInitiateSettings();
                fileAndDatabaseHelper.implementSettingsData();
                firstInitiateCustomMealsNamesFile();
                firstInitiateIngredientsDatabase();
                firstInitiateDailyMenusFile();
                firstInitiatePrimaryUser();
                firstInitiateWeather();
            }

            activeSong = fileAndDatabaseHelper.getActiveSongAndShuffleIfNeedTo();

            if (fileAndDatabaseHelper.isDatabaseEmpty())
                Ingredient.initiateIngredientsDatabase(this);
            Ingredient.initiateIngredientList(this);

            DailyMenu.setDailyMenus(MainActivity.this);
            if (DailyMenu.hasTodayMenuInsideAllDailyMenus(currentDate))
                todayMenu = DailyMenu.getTodayMenuFromAllDailyMenus(currentDate);
            else
                todayMenu = new DailyMenu(currentDate);
            DailyMenu.setTodayMenu(todayMenu);

            FirebaseUser fbUser = FirebaseAuth.getInstance().getCurrentUser();
            if (fileAndDatabaseHelper.checkIfPrimaryUserExist() && fbUser != null) {
                User primary = fileAndDatabaseHelper.getPrimaryUser();
                if (primary != null && fbUser.getUid().equals(primary.getUid())) {
                    Toast.makeText(this, "Welcome back " + primary.getUsername() + "!", Toast.LENGTH_SHORT).show();
                    User.setCurrentUser(primary);

                    me.setClass(this, MainActivity.class);
                    startActivity(me);
                } else {
                    FirebaseAuth.getInstance().signOut();
                    fileAndDatabaseHelper.removePrimaryUser();
                    me.setClass(this, LoginAndRegister.class);
                    startActivity(me);
                }
            }
            else {
                if (!fileAndDatabaseHelper.checkIfPrimaryUserExist() && fbUser != null)
                    FirebaseAuth.getInstance().signOut();
                me.setClass(this, LoginAndRegister.class);
                startActivity(me);
            }
        }
        else {
            FirebaseUser fbUser = FirebaseAuth.getInstance().getCurrentUser();
            if (User.getCurrentUser() == null || fbUser == null) {
                FirebaseAuth.getInstance().signOut();
                me.setClass(this, LoginAndRegister.class);
                startActivity(me);
                return me;
            }

            if (isInternetConnectionAvailable) {
                fbUser.reload().addOnFailureListener(e -> {
                    if (e instanceof FirebaseAuthInvalidUserException && isInActivity) {
                        Toast.makeText(MainActivity.this, "Session expired. Please log in again.", Toast.LENGTH_SHORT).show();
                        FirebaseAuth.getInstance().signOut();
                        fADHelper.removePrimaryUser();
                        DailyMenu.restartDailyMenusFile(MainActivity.this);
                        DailyMenu.setTodayMenu(null);
                        User.setCurrentUser(null);
                        Intent loginIntent = new Intent(MainActivity.this, LoginAndRegister.class);
                        startActivity(loginIntent);
                    }
                });
            }

            todayMenu = DailyMenu.getTodayMenu();
            DailyMenu.saveDailyMenuIntoFile(todayMenu, MainActivity.this);
            if (savedInstanceState == null || getSupportFragmentManager().findFragmentById(R.id.mainActivityFrameLayout) == null) {
                getSupportFragmentManager().beginTransaction().replace(R.id.mainActivityFrameLayout, homeFragment).commit();
            }

            Song.initiateSongs();

            if (ActivityCompat.checkSelfPermission(MainActivity.this, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                me.putExtra("sendNotifications", false);
                fADHelper.setSendNotificationsStatus(false);
            }

            if(!fADHelper.getShowDigitalClockStatus()){
                if(fADHelper.hasWeatherConditions()){
                    if(fADHelper.isNeedToUpdateWeather() && isInternetConnectionAvailable){
                        new WeatherTask(this, fADHelper, isInternetConnectionAvailable).execute();
                    }
                    else
                        setAvailableWeatherInfo();
                }
                else{
                    new WeatherTask(this, fADHelper, isInternetConnectionAvailable).execute();
                }
            }
        }
        return me;
    }

    public void setAvailableWeatherInfo(){
        tvCityName.setText(fADHelper.getCityName());
        tvForecast.setText(fADHelper.getForecast());
        tvCurrentTemperature.setText(fADHelper.getTemperature());
        tvUpdatedAt.setText(fADHelper.getUpdatedAt());
    }

    public void updateHomeHeaderVisibility(boolean show) {
        if (textClock == null || weatherLayout == null)
            return;
        if (!show) {
            textClock.setVisibility(View.INVISIBLE);
            weatherLayout.setVisibility(View.INVISIBLE);
            return;
        }
        FileAndDatabaseHelper helper = new FileAndDatabaseHelper(this, me);
        if (helper.getShowDigitalClockStatus()) {
            textClock.setVisibility(View.VISIBLE);
            weatherLayout.setVisibility(View.INVISIBLE);
        } else {
            textClock.setVisibility(View.INVISIBLE);
            weatherLayout.setVisibility(View.VISIBLE);
        }
    }

    private int getTimeOfDayBackgroundRes() {
        currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (6 <= currentHour && currentHour < 12)
            return R.drawable.main_activity_morning_background;
        else if (12 <= currentHour && currentHour < 18)
            return R.drawable.main_activity_noon_background;
        else
            return R.drawable.main_activity_night_background;
    }

    private int getTimeOfDayVideoRes() {
        currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (6 <= currentHour && currentHour < 12)
            return R.raw.main_activity_morning_background_video;
        else if (12 <= currentHour && currentHour < 18)
            return R.raw.main_activity_noon_background_video;
        else
            return R.raw.main_activity_night_background_video;
    }

    public void initiateVideoPlayer() {
        bgVideo.init(me.getBooleanExtra("useVideos", true), getTimeOfDayBackgroundRes(), getTimeOfDayVideoRes());
    }

    public void initiateMediaPlayer() {
        mediaPlayer = MediaPlayer.create(MainActivity.this, activeSong.getId());
        mediaPlayer.setLooping(true);
        if (me.getBooleanExtra("playMusic", true)) {
            mediaPlayer.start();
        }
    }

    public void setCustomNetworkConnectionReceiver() {
        networkConnectionReceiver = new NetworkConnectionReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (!isOnline(context)) {
                    isInternetConnectionAvailable = false;

                    Toast.makeText(context, "Internet connection lost, data won't be saved.", Toast.LENGTH_SHORT).show();
                }
                else {
                    isInternetConnectionAvailable = true;

                    if(!fADHelper.getShowDigitalClockStatus()){
                        if(fADHelper.hasWeatherConditions()){
                            if(fADHelper.isNeedToUpdateWeather()){
                                new WeatherTask(MainActivity.this, fADHelper, true).execute();
                            }
                            else
                                setAvailableWeatherInfo();
                        }
                        else{
                            new WeatherTask(MainActivity.this, fADHelper, true).execute();
                        }
                    }

                    uploadInfoTask = new UploadInfoTask(MainActivity.this);
                    uploadInfoTask.execute();
                }
            }
        };
    }

    @Override
    protected void onPostResume() {
        super.onPostResume();
        isInActivity = true;
        bgVideo.onPostResume(me.getBooleanExtra("useVideos", true), getTimeOfDayBackgroundRes(), getTimeOfDayVideoRes());
    }

    @Override
    protected void onResume() {
        super.onResume();
        isInActivity = true;

        IntentFilter networkConnectionFilter = new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION);
        ContextCompat.registerReceiver(this, networkConnectionReceiver, networkConnectionFilter, ContextCompat.RECEIVER_NOT_EXPORTED);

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

        try {
            unregisterReceiver(networkConnectionReceiver);
        }
        catch (IllegalArgumentException e) {
            e.getStackTrace();
        }

        bgVideo.onPause(me.getBooleanExtra("useVideos", true));
        if (mediaPlayer != null && mediaPlayer.isPlaying())
            mediaPlayer.pause();

        isInActivity = false;
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        bgVideo.onDestroy();
        if (mediaPlayer != null) {
            if (mediaPlayer.isPlaying())
                mediaPlayer.stop();
            mediaPlayer.release();
            mediaPlayer = null;
        }

        isInActivity = false;
        super.onDestroy();
    }

    @Override
    public boolean onCreateOptionsMenu(@NonNull Menu menu) {
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int itemID = item.getItemId();
        if (itemID == R.id.sendToMusicMaster) {
            me.setClass(MainActivity.this, MusicMaster.class);
            me.putExtra("cameToMusicMasterFrom", getLocalClassName());
            startActivity(me);
        }

        if (itemID == R.id.sendToSettings) {
            me.setClass(MainActivity.this, SettingsSetter.class);
            me.putExtra("cameToSettingsFrom", getLocalClassName());
            startActivity(me);
        }

        if (itemID == R.id.sendToUserScreen) {
            me.setClass(MainActivity.this, UserInfoScreen.class);
            me.putExtra("cameToUserScreenFrom", getLocalClassName());
            startActivity(me);
        }
        return super.onOptionsItemSelected(item);
    }

    public void firstInitiateCustomMealsNamesFile() {
        writeInitialFile("customMealsNames", "Custom meals names: \n");
    }

    public void firstInitiateDailyMenusFile() {
        writeInitialFile("dailyMenusFile", "Daily menus: \n");
    }

    private void writeInitialFile(String fileName, String header) {
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(openFileOutput(fileName, Context.MODE_PRIVATE)))) {
            writer.write(header);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void firstInitiatePrimaryUser() {
        SharedPreferences sharedPreferences = getSharedPreferences("primary_user", Context.MODE_PRIVATE);
        sharedPreferences.edit()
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

    public void firstInitiateWeather(){
        SharedPreferences sharedPreferences = getSharedPreferences("weather", Context.MODE_PRIVATE);
        sharedPreferences.edit()
                .putString("CityName: ", "")
                .putString("Forecast: ", "")
                .putString("Temperature: ", "")
                .putString("UpdatedAt: ", "")
                .putString("DateOfUpdate: ", "")
                .apply();
    }

    public void firstInitiateIngredientsDatabase() {
        DBHelper dbHelper = new DBHelper(this);
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.close();
    }

    public void updateWeatherInfo(String weatherJson){
        if (weatherJson == null || weatherJson.isEmpty())
            return;

        try {
            JSONObject jsonObj = new JSONObject(weatherJson);
            JSONObject main = jsonObj.getJSONObject("main");
            JSONObject weather = jsonObj.getJSONArray("weather").getJSONObject(0);
            JSONObject sys = jsonObj.getJSONObject("sys");

            String cityName = sys.getString("country") + ", " + jsonObj.getString("name");
            String temperature = main.getString("temp") + "°C";
            String forecast = weather.getString("description");

            long updatedAt = jsonObj.getLong("dt");
            String updatedAtText = "Last Updated at: " + new SimpleDateFormat("HH:mm", Locale.ENGLISH).format(new Date(updatedAt * 1000));

            LocalDateTime currentTime = LocalDateTime.now(ZoneId.of("Asia/Jerusalem"));
            fADHelper.updateWeatherConditions(cityName, forecast, temperature, updatedAtText, currentTime.toString());

            tvCityName.setText(cityName);
            tvCurrentTemperature.setText(temperature);
            tvUpdatedAt.setText(updatedAtText);
            tvForecast.setText(forecast);
        } catch (Exception e){
            e.printStackTrace();
        }
    }
}