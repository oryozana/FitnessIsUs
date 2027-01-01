package com.example.fitnessisus;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.AsyncTask;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.content.Context;
import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseException;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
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

    String response = "";

    BottomNavigationView bottomNavigationView;
    HomeFragment homeFragment = new HomeFragment();
    FoodSelectionFragment foodSelectionFragment = new FoodSelectionFragment();
    CustomMealsFragment customMealsFragment = new CustomMealsFragment();
    StatisticsFragment statisticsFragment = new StatisticsFragment();

    private VideoView videoView;
    private ImageView bgImageView;
    private MediaPlayer mediaPlayer;
    private boolean videoSuspended = false;
    private int loadedVideoRes = 0;

    FileAndDatabaseHelper fADHelper = new FileAndDatabaseHelper(MainActivity.this);
    DailyMenu todayMenu;
    Song activeSong;  // In this activity he get a initial value at "createTheFirstIntent".

    FileOutputStream fos;
    OutputStreamWriter osw;
    BufferedWriter bw;
    String currentDate;
    int currentHour;

    SQLiteDatabase sqdb;
    DBHelper my_db;

    private static boolean isInActivity = true;

    Intent me;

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

        videoView = (VideoView) findViewById(R.id.mainActivityVideoView);
        bgImageView = (ImageView) findViewById(R.id.mainActivityBackgroundImage);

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

        androidx.fragment.app.Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.mainActivityFrameLayout);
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

            if (fileAndDatabaseHelper.checkIfPrimaryUserExist()) {
                User primary = fileAndDatabaseHelper.getPrimaryUser();
                Toast.makeText(this, "Welcome back " + primary.getUsername() + "!", Toast.LENGTH_SHORT).show();
                User.setCurrentUser(primary);

                me.setClass(this, MainActivity.class);
                startActivity(me);
            }
            else {
                me.setClass(this, LoginAndRegister.class);
                startActivity(me);
            }
        }
        else {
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
                        WeatherTask weatherTask = new WeatherTask();
                        weatherTask.execute();
                    }
                    else
                        setAvailableWeatherInfo();
                }
                else{
                    WeatherTask weatherTask = new WeatherTask();
                    weatherTask.execute();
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
        bgImageView.setImageResource(getTimeOfDayBackgroundRes());
        bgImageView.setVisibility(View.VISIBLE);

        videoView.setAudioFocusRequest(AudioManager.AUDIOFOCUS_NONE);
        videoView.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
            @Override
            public void onPrepared(MediaPlayer mp) {
                mp.setLooping(true);
                mp.setVolume(0f, 0f);
                mp.setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING);
                mp.setOnInfoListener((player, what, extra) -> {
                    if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START && bgImageView != null) {
                        bgImageView.setVisibility(View.GONE);
                    }
                    return false;
                });
            }
        });
        videoView.setOnErrorListener((mp, what, extra) -> {
            if (bgImageView != null)
                bgImageView.setVisibility(View.VISIBLE);
            return true;
        });

        if (me.getBooleanExtra("useVideos", true)) {
            loadedVideoRes = getTimeOfDayVideoRes();
            videoView.setVideoURI(Uri.parse("android.resource://" + getPackageName() + "/" + loadedVideoRes));
        }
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
                                WeatherTask weatherTask = new WeatherTask();
                                weatherTask.execute();
                            }
                            else
                                setAvailableWeatherInfo();
                        }
                        else{
                            WeatherTask weatherTask = new WeatherTask();
                            weatherTask.execute();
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

        bgImageView.setImageResource(getTimeOfDayBackgroundRes());
        if (!me.getBooleanExtra("useVideos", true)) {
            videoView.stopPlayback();
            videoView.setVisibility(View.GONE);
            bgImageView.setVisibility(View.VISIBLE);
            loadedVideoRes = 0;
            videoSuspended = false;
        } else {
            videoView.setVisibility(View.VISIBLE);
            int targetVideoRes = getTimeOfDayVideoRes();
            if (loadedVideoRes != targetVideoRes) {
                bgImageView.setVisibility(View.VISIBLE);
                loadedVideoRes = targetVideoRes;
                videoView.setVideoURI(Uri.parse("android.resource://" + getPackageName() + "/" + loadedVideoRes));
                videoSuspended = false;
            } else if (videoSuspended) {
                videoView.resume();
                videoSuspended = false;
            }
            if (!videoView.isPlaying())
                videoView.start();
        }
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

        if (videoView != null && me.getBooleanExtra("useVideos", true)) {
            videoView.suspend();
            videoSuspended = true;
            if (bgImageView != null)
                bgImageView.setVisibility(View.VISIBLE);
        }
        if (mediaPlayer != null && mediaPlayer.isPlaying())
            mediaPlayer.pause();

        isInActivity = false;
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (videoView != null)
            videoView.stopPlayback();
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
        try {
            fos = openFileOutput("customMealsNames", Context.MODE_PRIVATE);
            osw = new OutputStreamWriter(fos);
            bw = new BufferedWriter(osw);

            bw.write("Custom meals names: " + "\n");

            bw.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void firstInitiateDailyMenusFile() {
        try {
            fos = openFileOutput("dailyMenusFile", Context.MODE_PRIVATE);
            osw = new OutputStreamWriter(fos);
            bw = new BufferedWriter(osw);

            bw.write("Daily menus: " + "\n");

            bw.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void firstInitiatePrimaryUser() {
        SharedPreferences sharedPreferences = getSharedPreferences("primary_user", Context.MODE_PRIVATE);
        sharedPreferences.edit().putString("Username: ", "").apply();
        sharedPreferences.edit().putString("Password: ", "").apply();
        sharedPreferences.edit().putString("Email: ", "").apply();
        sharedPreferences.edit().putString("StartingWeight: ", "").apply();
        sharedPreferences.edit().putString("Weight: ", "").apply();
        sharedPreferences.edit().putString("FromDate: ", "").apply();
        sharedPreferences.edit().putString("UntilDate: ", "").apply();
        sharedPreferences.edit().putString("TargetCalories: ", "").apply();
        sharedPreferences.edit().putString("TargetProteins: ", "").apply();
        sharedPreferences.edit().putString("TargetFats: ", "").apply();
        sharedPreferences.edit().putString("Goal: ", "").apply();
        sharedPreferences.edit().putString("ProfilePictureId: ", "").apply();
        sharedPreferences.edit().putString("DailyMenus: ", "").apply();
    }

    public void firstInitiateWeather(){
        SharedPreferences sharedPreferences = getSharedPreferences("weather", Context.MODE_PRIVATE);

        sharedPreferences.edit().putString("CityName: ", "").apply();
        sharedPreferences.edit().putString("Forecast: ", "").apply();
        sharedPreferences.edit().putString("Temperature: ", "").apply();
        sharedPreferences.edit().putString("UpdatedAt: ", "").apply();
        sharedPreferences.edit().putString("DateOfUpdate: ", "").apply();
    }

    public void firstInitiateIngredientsDatabase() {
        my_db = new DBHelper(this);
        sqdb = my_db.getWritableDatabase();
        sqdb.close();
    }

    public static class UploadInfoTask extends AsyncTask<Void, Void, Void> {
        FirebaseDatabase usersDb;
        DatabaseReference userReference;
        Context context;
        boolean isAlreadyRunning = false;
        DailyMenu todayMenu;

        public UploadInfoTask(Context context) {
            this.context = context;
        }

        @Override
        protected Void doInBackground(Void... voids) {  // "..." - means that every amount of parameters will do.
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

        @Override
        protected void onPreExecute() {
            todayMenu = DailyMenu.getTodayMenu();
            super.onPreExecute();
        }

        public void startUpdateDailyMenusPreparations(int counter) {
            User user = User.getCurrentUser();
            if(user == null)
                return;

            isAlreadyRunning = true;

            usersDb = FirebaseDatabase.getInstance();
            userReference = usersDb.getReference("users");

            userReference.child(user.getUsername()).get().addOnCompleteListener(new OnCompleteListener<DataSnapshot>() {
                @Override
                public void onComplete(@NonNull Task<DataSnapshot> task) {
                    if (task.isSuccessful()) {
                        if (task.getResult().exists() && isInActivity && todayMenu != null) {
                            DataSnapshot dataSnapshot = task.getResult();
                            if(!user.getPassword().equals(dataSnapshot.child("password").getValue())){
                                Toast.makeText(context, "Password has changed from another device.", Toast.LENGTH_SHORT).show();

                                FileAndDatabaseHelper fileAndDatabaseHelper = new FileAndDatabaseHelper(context);
                                if(fileAndDatabaseHelper.getPrimaryUsername().equals(user.getUsername()))
                                    fileAndDatabaseHelper.removePrimaryUser();

                                Intent intent = new Intent(context, LoginAndRegister.class);
                                DailyMenu.restartDailyMenusFile(context);
                                DailyMenu.setTodayMenu(null);
                                User.setCurrentUser(null);
                                context.startActivity(intent);
                            }
                            else{
                                String[] fbDailyMenus = String.valueOf(dataSnapshot.child("userDailyMenus").getValue()).split(" {7}");

                                ArrayList<String> dailyMenus = new ArrayList<String>();
                                for (String dailyMenu : fbDailyMenus) {
                                    if (dailyMenu.contains(" { ") && dailyMenu.contains(" }"))
                                        dailyMenus.add(dailyMenu);
                                }

                                int firebaseTodayMenuIndex = 0;
                                boolean found = false;
                                for (int i = 0; i < dailyMenus.size() && !found; i++) {
                                    DailyMenu tmp = DailyMenu.generateDailyMenuObjectFromFile(dailyMenus.get(i));
                                    if (tmp.getDate().equals(todayMenu.getDate())) {
                                        firebaseTodayMenuIndex = i;
                                        found = true;
                                    }
                                }

                                String info = DailyMenu.getTodayMenu().generateDailyMenuDescriptionForFiles();
                                if (found)
                                    dailyMenus.remove(firebaseTodayMenuIndex);
                                dailyMenus.add(info);

                                StringBuilder userDailyMenus = new StringBuilder();
                                for (String dailyMenu : dailyMenus)
                                    userDailyMenus.append(dailyMenu);

                                updateDailyMenusInFirebase(userDailyMenus.toString(), 0);
                            }
                        }
                        else
                            isAlreadyRunning = false;
                    }
                    else {
                        if (counter < 2)
                            startUpdateDailyMenusPreparations(counter + 1);
                        else
                            isAlreadyRunning = false;
                    }
                }
            });
        }

        public void updateDailyMenusInFirebase(String userDailyMenus, int counter) {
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
                            if(isInActivity && User.getCurrentUser() != null && todayMenu != null) {
                                FileAndDatabaseHelper fileAndDatabaseHelper = new FileAndDatabaseHelper(context);
                                if(fileAndDatabaseHelper.hasPrimaryUser()) {
                                    if (fileAndDatabaseHelper.getPrimaryUsername().equals(username))
                                        fileAndDatabaseHelper.updatePrimaryUserDailyMenus(userDailyMenus);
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

    public class WeatherTask extends AsyncTask<Void, Void, Void>{
        String weatherAPI = "7fd9239e91743947217f48e81e11c139";
        String cityName = "";

        public WeatherTask(){
            int length = fADHelper.getCityName().split(", ").length;  // There, might be some ", " inside the country name
            cityName = fADHelper.getCityName().split(", ")[length - 1];
        }

        @Override
        protected Void doInBackground(Void... voids) {
            try {
                if(!fADHelper.getShowDigitalClockStatus() && fADHelper.hasWeatherConditions()){  // Set info inorder to avoid blank while loading...
                    Handler handler = new Handler(Looper.getMainLooper());
                    handler.post(new Runnable() {
                        @Override
                        public void run() {
                            if(isInActivity)
                                setAvailableWeatherInfo();
                        }
                    });
                }

                if(isInternetConnectionAvailable && !fADHelper.getShowDigitalClockStatus() && !cityName.equals(""))
                    getWeatherData();
            }
            catch (IOException e) {
                e.printStackTrace();
            }

            return null;
        }

        private String getApiUrl() {
            String encodedCity = URLEncoder.encode(cityName, StandardCharsets.UTF_8);
            return "https://api.openweathermap.org/data/2.5/weather?q=" + encodedCity + "&units=metric&appid=" + weatherAPI;
        }

        public void getWeatherData() throws IOException {
            String url = this.getApiUrl();

            URL obj = new URL(url);
            HttpURLConnection con = (HttpURLConnection) obj.openConnection();

            con.setRequestMethod("GET");

            int responseCode = con.getResponseCode();
            if (responseCode != 200) {
                return;
            }

            BufferedReader in = new BufferedReader(new InputStreamReader(con.getInputStream()));
            String inputLine;
            StringBuilder responseFromApi = new StringBuilder();

            while ((inputLine = in.readLine()) != null) {
                responseFromApi.append(inputLine);
            }
            in.close();

            response = responseFromApi.toString();

            Handler handler = new Handler(Looper.getMainLooper());
            handler.post(new Runnable() {
                @Override
                public void run() {
                    if(isInActivity)
                        updateWeatherInfo();
                }
            });
        }
    }

    public void updateWeatherInfo(){
        if(!response.isEmpty()){
            try {
                JSONObject jsonObj = new JSONObject(response);
                JSONObject main = jsonObj.getJSONObject("main");
                JSONObject weather = jsonObj.getJSONArray("weather").getJSONObject(0);
                JSONObject sys = jsonObj.getJSONObject("sys");

                // CALL VALUE IN API :
                String cityName = sys.getString("country") + ", " + jsonObj.getString("name");
                String temperature = main.getString("temp") + "°C";
                String forecast = weather.getString("description");

                long updatedAt = jsonObj.getLong("dt");
                String updatedAtText = "Last Updated at: " + new SimpleDateFormat("HH:mm", Locale.ENGLISH).format(new Date(updatedAt * 1000));

                LocalDateTime currentTime = LocalDateTime.now(ZoneId.of("Asia/Jerusalem"));
                fADHelper.updateWeatherConditions(cityName, forecast, temperature, updatedAtText, currentTime.toString());

                // SET ALL VALUES IN TextViews :
                tvCityName.setText(cityName);
                tvCurrentTemperature.setText(temperature);
                tvUpdatedAt.setText(updatedAtText);
                tvForecast.setText(forecast);

            }
            catch (Exception e){
                e.printStackTrace();
            }
        }
    }
}