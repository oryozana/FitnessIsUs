package com.example.fitnessisus;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.media.MediaPlayer;
import android.net.ConnectivityManager;
import android.os.Bundle;
import android.view.MenuItem;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;

public class LoginAndRegister extends AppCompatActivity {

    private NetworkConnectionReceiver networkConnectionReceiver;
    BottomNavigationView bottomNavigationView;

    int notificationsPermissionId = 152;

    private MediaPlayer mediaPlayer;
    private BackgroundVideoController bgVideo;

    RegisterFragment registerFragment = new RegisterFragment();
    LoginFragment loginFragment = new LoginFragment();

    Song activeSong;

    Intent me;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdgeHelper.setup(this);
        setContentView(R.layout.activity_login_and_register);
        EdgeToEdgeHelper.applyStatusBarColor(this);
        EdgeToEdgeHelper.applyTopAndSideInsets(this, findViewById(R.id.loginAndRegisterFragmentHolder));

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
            }
        });

        me = getIntent();
        if(me.hasExtra("activeSong"))
            activeSong = (Song) me.getSerializableExtra("activeSong");
        else {
            FileAndDatabaseHelper fileAndDatabaseHelper = new FileAndDatabaseHelper(LoginAndRegister.this);
            if(fileAndDatabaseHelper.hasCurrentActiveSong())
                activeSong = fileAndDatabaseHelper.getCurrentActiveSong();
            else{
                Song.initiateSongs();
                activeSong = Song.getActiveSong();
            }
        }

        bottomNavigationView = findViewById(R.id.bnvLoginAndRegister);
        if (savedInstanceState == null || getSupportFragmentManager().findFragmentById(R.id.loginAndRegisterFragmentHolder) == null) {
            getSupportFragmentManager().beginTransaction().replace(R.id.loginAndRegisterFragmentHolder, loginFragment).commit();
        }
        bottomNavigationView.setOnItemSelectedListener(new NavigationBarView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                int itemId = item.getItemId();

                if(itemId == R.id.sendToHome) {
                    getSupportFragmentManager().beginTransaction().replace(R.id.loginAndRegisterFragmentHolder, loginFragment).commit();
                    return true;
                }

                if(itemId == R.id.sendToFoodSelection) {
                    getSupportFragmentManager().beginTransaction().replace(R.id.loginAndRegisterFragmentHolder, registerFragment).commit();
                    return true;
                }

                return false;
            }
        });

        bgVideo = new BackgroundVideoController(
                this,
                findViewById(R.id.loginAndRegisterVideoView),
                findViewById(R.id.loginAndRegisterBackgroundImage)
        );
        networkConnectionReceiver = new NetworkConnectionReceiver();

        if(ActivityCompat.checkSelfPermission(LoginAndRegister.this, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            ActivityCompat.requestPermissions(LoginAndRegister.this, new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, notificationsPermissionId);

        bgVideo.init(me.getBooleanExtra("useVideos", true), R.drawable.login_and_register_background, R.raw.login_and_register_background_video);
        initiateMediaPlayer();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if(requestCode == notificationsPermissionId){
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                MealReminderScheduler.scheduleIfNeeded(this);
            }
            else {
                FileAndDatabaseHelper fileAndDatabaseHelper = new FileAndDatabaseHelper(LoginAndRegister.this);
                fileAndDatabaseHelper.setSendNotificationsStatus(false);
            }
        }
    }

    public void initiateMediaPlayer(){
        mediaPlayer = MediaPlayer.create(LoginAndRegister.this, activeSong.getId());
        mediaPlayer.setLooping(true);
        if(me.getBooleanExtra("playMusic", true)){
            mediaPlayer.start();
        }
    }

    @Override
    protected void onPostResume() {
        super.onPostResume();
        bgVideo.onPostResume(me.getBooleanExtra("useVideos", true), R.drawable.login_and_register_background, R.raw.login_and_register_background_video);
    }

    @Override
    protected void onResume() {
        super.onResume();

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

        try{
            unregisterReceiver(networkConnectionReceiver);
        }
        catch (IllegalArgumentException e){
            e.getStackTrace();
        }

        bgVideo.onPause(me.getBooleanExtra("useVideos", true));
        if (mediaPlayer != null && mediaPlayer.isPlaying())
            mediaPlayer.pause();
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
        super.onDestroy();
    }
}