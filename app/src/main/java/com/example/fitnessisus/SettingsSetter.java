package com.example.fitnessisus;

import static com.example.fitnessisus.SendNotificationReceiver.CHANNEL_1_ID;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import android.app.AlarmManager;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ImageView;
import android.widget.VideoView;

import java.util.ArrayList;
import java.util.Calendar;

public class SettingsSetter extends AppCompatActivity implements View.OnClickListener {

    private VideoView videoView;
    private ImageView bgImageView;
    private MediaPlayer mediaPlayer;
    private boolean videoSuspended = false;

    RadioGroup rgPlayMusic, rgUseVideos, rgSendNotifications, rgChooseClockOrWeather;
    RadioButton rbWeatherInfo, rbEnableNotifications;
    Button btReturnToRecentActivity, btChangeMusic;

    boolean playMusic, useVideos, sendNotifications, showDigitalClock;
    boolean wantToSave = false, chooseIfWantToSave = false, needSave = true;
    boolean playMusicAtStart, useVideosAtStart, sendNotificationsAtStart, showDigitalClockAtStart;
    LinearLayout settingsSetterLinearLayout;
    Song activeSong;
    TextView tvCurrentSongName;

    Calendar calendar;

    static int[] requestsCodes = {17, 18, 19};

    FileAndDatabaseHelper fileAndDatabaseHelper;
    Intent me;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdgeHelper.setup(this, true);
        setContentView(R.layout.activity_settings_setter);
        EdgeToEdgeHelper.applyStatusBarColor(this);
        EdgeToEdgeHelper.applyAllInsets(this, findViewById(R.id.settingsSetterScrollView));

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                returnToRecentActivity();
            }
        });

        if (Song.getSongs() == null)
            Song.initiateSongs();
        activeSong = Song.getSongs().get(0);

        me = getIntent();
        if(me.hasExtra("activeSong"))
            activeSong = (Song) me.getSerializableExtra("activeSong");
        else {
            FileAndDatabaseHelper fileAndDatabaseHelper = new FileAndDatabaseHelper(SettingsSetter.this);
            if(fileAndDatabaseHelper.hasCurrentActiveSong())
                activeSong = fileAndDatabaseHelper.getCurrentActiveSong();
        }

        fileAndDatabaseHelper = new FileAndDatabaseHelper(SettingsSetter.this, me);

        calendar = Calendar.getInstance();

        rgPlayMusic = (RadioGroup) findViewById(R.id.rgPlayMusic);
        rgUseVideos = (RadioGroup) findViewById(R.id.rgUseVideos);
        rgSendNotifications = (RadioGroup) findViewById(R.id.rgSendNotifications);
        rgChooseClockOrWeather = (RadioGroup) findViewById(R.id.rgChooseClockOrWeather);

        rbWeatherInfo = (RadioButton) findViewById(R.id.rbWeatherInfo);
        rbWeatherInfo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                getCapitalAlertDialog();
            }
        });

        rbEnableNotifications = (RadioButton) findViewById(R.id.rbEnableNotifications);
        rbEnableNotifications.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (ActivityCompat.checkSelfPermission(SettingsSetter.this, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    rgSendNotifications.check(R.id.rbDisableNotifications);
                    notificationPermissionNotGranted();
                }
            }
        });

        btReturnToRecentActivity = (Button) findViewById(R.id.btReturnToRecentActivity);
        btReturnToRecentActivity.setOnClickListener(this);
        btChangeMusic = (Button) findViewById(R.id.btChangeMusic);
        btChangeMusic.setOnClickListener(this);

        settingsSetterLinearLayout = (LinearLayout) findViewById(R.id.settingsSetterLinearLayout);
        videoView = (VideoView) findViewById(R.id.settingsSetterVideoView);
        bgImageView = (ImageView) findViewById(R.id.settingsSetterBackgroundImage);

        tvCurrentSongName = (TextView) findViewById(R.id.tvCurrentSongName);

        fileAndDatabaseHelper.implementSettingsData();
        setInitialChoices();
        initiateVideoPlayer();
        initiateMediaPlayer();

        rgPlayMusic.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                if(checkedId == R.id.rbPlayMusic) {
                    if (mediaPlayer == null) {
                        mediaPlayer = MediaPlayer.create(SettingsSetter.this, activeSong.getId());
                        mediaPlayer.setLooping(true);
                    }
                    if (!mediaPlayer.isPlaying())
                        mediaPlayer.start();
                }

                if(checkedId == R.id.rbMuteMusic && mediaPlayer != null && mediaPlayer.isPlaying())
                    mediaPlayer.pause();
            }
        });

        rgUseVideos.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                View rootView = findViewById(R.id.settingsSetterRoot);
                if(checkedId == R.id.rbUseVideos) {
                    rootView.setBackground(null);
                    videoView.setVisibility(View.VISIBLE);
                    videoView.resume();
                    videoView.start();
                }

                if(checkedId == R.id.rbUseImages) {
                    rootView.setBackground(getDrawable(R.drawable.settings_setter_background));
                    videoView.stopPlayback();
                    videoView.setVisibility(View.GONE);
                }
            }
        });
    }

    public void notificationPermissionNotGranted(){
        AlertDialog ad;
        AlertDialog.Builder adb;
        adb = new AlertDialog.Builder(this);
        adb.setTitle("Permission to send notifications");
        adb.setMessage("If you want to get notifications please grant us permission to do so from settings...");

        adb.setNegativeButton("Exit", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {

            }
        });

        adb.setNeutralButton("Settings", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                Intent intent = new Intent();
                intent.setAction(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                Uri uri = Uri.fromParts("package", getPackageName(), null);
                intent.setData(uri);
                startActivity(intent);
            }
        });

        ad = adb.create();
        ad.show();
    }

    private void createNotificationChannels() {
        android.app.NotificationChannel channel1 = new android.app.NotificationChannel(CHANNEL_1_ID, "Channel 1", NotificationManager.IMPORTANCE_DEFAULT);
        channel1.setDescription("This is Channel for the FitnessIsUs app");
        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.createNotificationChannel(channel1);
    }

    public void initiateAlarms(){
        if(!(isAlarmSet(requestsCodes[0]) && isAlarmSet(requestsCodes[1]) && isAlarmSet(requestsCodes[2]))){
            createNotificationChannels();

            Intent after = new Intent(SettingsSetter.this, SendNotificationReceiver.class);
            AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);

            PendingIntent pendingIntent1 = PendingIntent.getBroadcast(SettingsSetter.this, requestsCodes[0], after, PendingIntent.FLAG_IMMUTABLE);
            calendar.set(Calendar.HOUR_OF_DAY, 9);
            calendar.set(Calendar.MINUTE, 30);
            calendar.set(Calendar.SECOND,0);
            alarmManager.setRepeating(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), AlarmManager.INTERVAL_DAY, pendingIntent1);

            PendingIntent pendingIntent2 = PendingIntent.getBroadcast(SettingsSetter.this, requestsCodes[1], after, PendingIntent.FLAG_IMMUTABLE);
            calendar.set(Calendar.HOUR_OF_DAY, 14);
            calendar.set(Calendar.MINUTE, 0);
            calendar.set(Calendar.SECOND,0);
            alarmManager.setRepeating(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), AlarmManager.INTERVAL_DAY, pendingIntent2);

            PendingIntent pendingIntent3 = PendingIntent.getBroadcast(SettingsSetter.this, requestsCodes[2], after, PendingIntent.FLAG_IMMUTABLE);
            calendar.set(Calendar.HOUR_OF_DAY, 20);
            calendar.set(Calendar.MINUTE, 0);
            calendar.set(Calendar.SECOND,0);
            alarmManager.setRepeating(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), AlarmManager.INTERVAL_DAY, pendingIntent3);
        }
    }

    public boolean isAlarmSet(int requestCode) {
        Intent intent = new Intent(SettingsSetter.this, SendNotificationReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(SettingsSetter.this, requestCode, intent, PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        return pendingIntent != null;
    }

    public void cancelAlarms(){
        Intent after = new Intent(SettingsSetter.this, SendNotificationReceiver.class);
        PendingIntent pendingIntent1 = PendingIntent.getBroadcast(SettingsSetter.this, requestsCodes[0], after, PendingIntent.FLAG_IMMUTABLE);
        PendingIntent pendingIntent2 = PendingIntent.getBroadcast(SettingsSetter.this, requestsCodes[1], after, PendingIntent.FLAG_IMMUTABLE);
        PendingIntent pendingIntent3 = PendingIntent.getBroadcast(SettingsSetter.this, requestsCodes[2], after, PendingIntent.FLAG_IMMUTABLE);

        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        alarmManager.cancel(pendingIntent1);
        alarmManager.cancel(pendingIntent2);
        alarmManager.cancel(pendingIntent3);
    }

    public void setInitialChoices(){
        playMusicAtStart = me.getBooleanExtra("playMusic", true);
        if(!playMusicAtStart)
            rgPlayMusic.check(R.id.rbMuteMusic);

        useVideosAtStart = me.getBooleanExtra("useVideos", true);
        if(!useVideosAtStart)
            rgUseVideos.check(R.id.rbUseImages);

        sendNotificationsAtStart = me.getBooleanExtra("sendNotifications", true);
        if (ActivityCompat.checkSelfPermission(SettingsSetter.this, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            fileAndDatabaseHelper.setSendNotificationsStatus(false);
            rgSendNotifications.check(R.id.rbDisableNotifications);
            me.putExtra("sendNotifications", false);
            sendNotificationsAtStart = false;
        }
        else{
            if(!sendNotificationsAtStart)
                rgSendNotifications.check(R.id.rbDisableNotifications);
        }

        if(sendNotificationsAtStart)
            initiateAlarms();

        showDigitalClockAtStart = me.getBooleanExtra("showDigitalClock", true);
        if(!showDigitalClockAtStart)
            rgChooseClockOrWeather.check(R.id.rbWeatherInfo);

        String songDisplay = fileAndDatabaseHelper.getCurrentActiveSong().getName().replace("_", " ");
        tvCurrentSongName.setText("Current song: " + songDisplay);
    }

    public void saveSettings(){
        getRadioGroupsOptionsSelected();

        boolean[] settings = {playMusic, useVideos, sendNotifications, showDigitalClock};
        fileAndDatabaseHelper.updateAppSettings(settings);
    }

    public void getRadioGroupsOptionsSelected(){
        int radioID;

        radioID = rgPlayMusic.getCheckedRadioButtonId();
        playMusic = radioID == R.id.rbPlayMusic;

        radioID = rgUseVideos.getCheckedRadioButtonId();
        useVideos = radioID == R.id.rbUseVideos;

        radioID = rgSendNotifications.getCheckedRadioButtonId();
        sendNotifications = radioID == R.id.rbEnableNotifications;

        radioID = rgChooseClockOrWeather.getCheckedRadioButtonId();
        showDigitalClock = radioID == R.id.rbDigitalClock;
    }

    public void goToMusicMaster(){
        me.setClass(SettingsSetter.this, MusicMaster.class);
        me.putExtra("cameToMusicMasterFrom", getLocalClassName());
        startActivity(me);
    }

    public void returnToRecentActivity(){
        getRadioGroupsOptionsSelected();
        if(!chooseIfWantToSave || needSave){
            if(((playMusicAtStart != playMusic) || (useVideosAtStart != useVideos) || (sendNotificationsAtStart != sendNotifications) || (showDigitalClockAtStart != showDigitalClock)) && !chooseIfWantToSave)
                checkIfWantToSave();
            else {
                needSave = false;
                chooseIfWantToSave = true; // Don't need to save because nothing changed.
                returnToRecentActivity();
            }
        }
        else{
            if(wantToSave)
                saveSettings();

            String cameToSettingsFrom = me.getStringExtra("cameToSettingsFrom");
            if("MainActivity".equals(cameToSettingsFrom))
                me.setClass(SettingsSetter.this, MainActivity.class);
            else if("MusicMaster".equalsIgnoreCase(cameToSettingsFrom))
                me.setClass(SettingsSetter.this, MusicMaster.class);
            else if("UserInfoScreen".equals(cameToSettingsFrom))
                me.setClass(SettingsSetter.this, UserInfoScreen.class);
            else
                me.setClass(SettingsSetter.this, MainActivity.class);

            startActivity(me);
        }
    }

    public void checkIfWantToSave(){
        AlertDialog ad;
        AlertDialog.Builder adb;
        adb = new AlertDialog.Builder(this);
        adb.setTitle("Save settings?");
        adb.setMessage(
                "Music: " + (playMusic ? "On" : "Off") + "\n"
                        + "Background: " + (useVideos ? "Videos" : "Images") + "\n"
                        + "Notifications: " + (sendNotifications ? "On" : "Off") + "\n"
                        + "Top display: " + (showDigitalClock ? "Digital clock" : "Weather")
        );
        adb.setNegativeButton("Keep editing", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {

            }
        });

        adb.setNeutralButton("Discard", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                chooseIfWantToSave = true;
                wantToSave = false;
                returnToRecentActivity();
            }
        });

        adb.setPositiveButton("Save", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                chooseIfWantToSave = true;
                wantToSave = true;

                if(sendNotifications)
                    initiateAlarms();
                else
                    cancelAlarms();

                returnToRecentActivity();
            }
        });

        ad = adb.create();
        ad.show();
    }

    public void resetToPreviousSettings(){
        rgPlayMusic.check(R.id.rbPlayMusic);
        if(!playMusicAtStart)
            rgPlayMusic.check(R.id.rbMuteMusic);

        rgUseVideos.check(R.id.rbUseVideos);
        if(!useVideosAtStart)
            rgUseVideos.check(R.id.rbUseImages);

        rgSendNotifications.check(R.id.rbEnableNotifications);
        if(!sendNotificationsAtStart)
            rgSendNotifications.check(R.id.rbDisableNotifications);

        rgChooseClockOrWeather.check(R.id.rbDigitalClock);
        if(!showDigitalClockAtStart)
            rgChooseClockOrWeather.check(R.id.rbWeatherInfo);
    }

    public void getCapitalAlertDialog(){
        AlertDialog ad;
        AlertDialog.Builder adb;
        adb = new AlertDialog.Builder(SettingsSetter.this);
        adb.setCancelable(false);

        View customAlertDialog = LayoutInflater.from(SettingsSetter.this).inflate(R.layout.alert_dialog_find_capital, null);

        EditText etEnterCountryOrCapitalName = (EditText) customAlertDialog.findViewById(R.id.etEnterCountryOrCapitalName);
        ListView lvCountiesAndCapitalsNames = (ListView) customAlertDialog.findViewById(R.id.lvCountiesAndCapitalsNames);

        Button btStayWithCurrentCapitalSearch = (Button) customAlertDialog.findViewById(R.id.btStayWithCurrentCapitalSearch);
        Button btCancelCapitalSearch = (Button) customAlertDialog.findViewById(R.id.btCancelCapitalSearch);

        TextView tvCurrentCityName = (TextView) customAlertDialog.findViewById(R.id.tvCurrentCityName);

        if(!fileAndDatabaseHelper.hasCityName()) {
            btStayWithCurrentCapitalSearch.setVisibility(View.GONE);
            tvCurrentCityName.setVisibility(View.GONE);
        }
        else
            tvCurrentCityName.setText("Current city: " + fileAndDatabaseHelper.getCityName());

        ArrayList<String[]> countryCapitalList = new ArrayList<>();
        countryCapitalList.add(new String[]{"Afghanistan", "Kabul"});
        countryCapitalList.add(new String[]{"Albania", "Tirana"});
        countryCapitalList.add(new String[]{"Algeria", "Algiers"});
        countryCapitalList.add(new String[]{"Angola", "Luanda"});
        countryCapitalList.add(new String[]{"Argentina", "Buenos Aires"});
        countryCapitalList.add(new String[]{"Australia", "Canberra"});
        countryCapitalList.add(new String[]{"Austria", "Vienna"});
        countryCapitalList.add(new String[]{"Bahamas", "Nassau"});
        countryCapitalList.add(new String[]{"Bahrain", "Manama"});
        countryCapitalList.add(new String[]{"Barbados", "Bridgetown"});
        countryCapitalList.add(new String[]{"Belarus", "Minsk"});
        countryCapitalList.add(new String[]{"Belgium", "Brussels"});
        countryCapitalList.add(new String[]{"Bermuda", "Hamilton"});
        countryCapitalList.add(new String[]{"Bhutan", "Thimphu"});
        countryCapitalList.add(new String[]{"Bolivia", "Sucre"});
        countryCapitalList.add(new String[]{"Brazil", "Brasilia"});
        countryCapitalList.add(new String[]{"Bulgaria", "Sofia"});
        countryCapitalList.add(new String[]{"Cambodia", "Phnom Penh"});
        countryCapitalList.add(new String[]{"Cameroon", "Yaoundé"});
        countryCapitalList.add(new String[]{"Canada", "Ottawa"});
        countryCapitalList.add(new String[]{"Chile", "Santiago"});
        countryCapitalList.add(new String[]{"China", "Beijing"});
        countryCapitalList.add(new String[]{"Colombia", "Bogota"});
        countryCapitalList.add(new String[]{"Croatia", "Zagreb"});
        countryCapitalList.add(new String[]{"Cuba", "Havana"});
        countryCapitalList.add(new String[]{"Cyprus", "Nicosia"});
        countryCapitalList.add(new String[]{"Czech Republic", "Prague"});
        countryCapitalList.add(new String[]{"Denmark", "Copenhagen"});
        countryCapitalList.add(new String[]{"Egypt", "Cairo"});
        countryCapitalList.add(new String[]{"Ethiopia", "Addis Ababa"});
        countryCapitalList.add(new String[]{"Fiji", "Suva"});
        countryCapitalList.add(new String[]{"Finland", "Helsinki"});
        countryCapitalList.add(new String[]{"France", "Paris"});
        countryCapitalList.add(new String[]{"Gambia", "Banjul"});
        countryCapitalList.add(new String[]{"Georgia", "Tbilisi"});
        countryCapitalList.add(new String[]{"Germany", "Berlin"});
        countryCapitalList.add(new String[]{"Ghana", "Accra"});
        countryCapitalList.add(new String[]{"Greece", "Athens"});
        countryCapitalList.add(new String[]{"Hungary", "Budapest"});
        countryCapitalList.add(new String[]{"Iceland", "Reykjavik"});
        countryCapitalList.add(new String[]{"Indonesia", "Jakarta"});
        countryCapitalList.add(new String[]{"Iran", "Tehran"});
        countryCapitalList.add(new String[]{"Iraq", "Baghdad"});
        countryCapitalList.add(new String[]{"Ireland", "Dublin"});
        countryCapitalList.add(new String[]{"Israel", "Jerusalem"});
        countryCapitalList.add(new String[]{"Italy", "Rome"});
        countryCapitalList.add(new String[]{"Jamaica", "Kingston"});
        countryCapitalList.add(new String[]{"Japan", "Tokyo"});
        countryCapitalList.add(new String[]{"Kazakhstan", "Astana"});
        countryCapitalList.add(new String[]{"Kenya", "Nairobi"});
        countryCapitalList.add(new String[]{"Kyrgyzstan", "Bishkek"});
        countryCapitalList.add(new String[]{"Laos", "Vientiane"});
        countryCapitalList.add(new String[]{"Latvia", "Riga"});
        countryCapitalList.add(new String[]{"Lebanon", "Beirut"});
        countryCapitalList.add(new String[]{"Liberia", "Monrovia"});
        countryCapitalList.add(new String[]{"Libya", "Tripoli"});
        countryCapitalList.add(new String[]{"Lithuania", "Vilnius"});
        countryCapitalList.add(new String[]{"Luxembourg", "Luxembourg"});
        countryCapitalList.add(new String[]{"Madagascar", "Antananarivo"});
        countryCapitalList.add(new String[]{"Malaysia", "Kuala Lumpur"});
        countryCapitalList.add(new String[]{"Maldives", "Male"});
        countryCapitalList.add(new String[]{"Mali", "Bamako"});
        countryCapitalList.add(new String[]{"Malta", "Valletta"});
        countryCapitalList.add(new String[]{"Mauritius", "Port Louis"});
        countryCapitalList.add(new String[]{"Mexico", "Mexico"});
        countryCapitalList.add(new String[]{"Monaco", "Monaco"});
        countryCapitalList.add(new String[]{"Mongolia", "Ulaanbaatar"});
        countryCapitalList.add(new String[]{"Morocco", "Rabat"});
        countryCapitalList.add(new String[]{"Mozambique", "Maputo"});
        countryCapitalList.add(new String[]{"Myanmar", "Naypyidaw"});
        countryCapitalList.add(new String[]{"Namibia", "Windhoek"});
        countryCapitalList.add(new String[]{"Nepal", "Kathmandu"});
        countryCapitalList.add(new String[]{"Netherlands", "Amsterdam"});
        countryCapitalList.add(new String[]{"Nigeria", "Abuja"});
        countryCapitalList.add(new String[]{"New Zealand", "Wellington"});
        countryCapitalList.add(new String[]{"North Korea", "Pyongyang"});
        countryCapitalList.add(new String[]{"Norway", "Oslo"});
        countryCapitalList.add(new String[]{"Oman", "Muscat"});
        countryCapitalList.add(new String[]{"Pakistan", "Islamabad"});
        countryCapitalList.add(new String[]{"Philippines", "Manila"});
        countryCapitalList.add(new String[]{"Poland", "Warsaw"});
        countryCapitalList.add(new String[]{"Portugal", "Lisbon"});
        countryCapitalList.add(new String[]{"Qatar", "Doha"});
        countryCapitalList.add(new String[]{"Romania", "Bucharest"});
        countryCapitalList.add(new String[]{"Russia", "Moscow"});
        countryCapitalList.add(new String[]{"Rwanda", "Kigali"});
        countryCapitalList.add(new String[]{"Saudi Arabia", "Riyadh"});
        countryCapitalList.add(new String[]{"Serbia", "Belgrade"});
        countryCapitalList.add(new String[]{"Seychelles", "Victoria"});
        countryCapitalList.add(new String[]{"Sierra Leone", "Freetown"});
        countryCapitalList.add(new String[]{"Somalia", "Mogadishu"});
        countryCapitalList.add(new String[]{"South Africa", "Cape town"});
        countryCapitalList.add(new String[]{"South Korea", "Seoul"});
        countryCapitalList.add(new String[]{"South Sudan", "Juba"});
        countryCapitalList.add(new String[]{"Spain", "Madrid"});
        countryCapitalList.add(new String[]{"Sri Lanka", "Sri Jayawardenepura Kotte"});
        countryCapitalList.add(new String[]{"Sudan", "Khartoum"});
        countryCapitalList.add(new String[]{"Sweden", "Stockholm"});
        countryCapitalList.add(new String[]{"Switzerland", "Bern"});
        countryCapitalList.add(new String[]{"Syria", "Damascus"});
        countryCapitalList.add(new String[]{"Taiwan", "Taipei"});
        countryCapitalList.add(new String[]{"Tajikistan", "Dushanbe"});
        countryCapitalList.add(new String[]{"Tanzania", "Dodoma"});
        countryCapitalList.add(new String[]{"Thailand", "Bangkok"});
        countryCapitalList.add(new String[]{"Tunisia", "Tunis"});
        countryCapitalList.add(new String[]{"Turkey", "Ankara"});
        countryCapitalList.add(new String[]{"Turkmenistan", "Ashgabat"});
        countryCapitalList.add(new String[]{"Uganda", "Kampala"});
        countryCapitalList.add(new String[]{"United Arab Emirates", "Abu Dhabi"});
        countryCapitalList.add(new String[]{"United States of America", "Washington D.C."});
        countryCapitalList.add(new String[]{"Uruguay", "Montevideo"});
        countryCapitalList.add(new String[]{"Uzbekistan", "Tashkent"});
        countryCapitalList.add(new String[]{"Zambia", "Lusaka"});
        countryCapitalList.add(new String[]{"Zimbabwe", "Harare"});

        ArrayList<String> tmp = new ArrayList<>();
        for(String[] countryAndCapital : countryCapitalList)
            tmp.add(countryAndCapital[0] + ", " + countryAndCapital[1]);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(SettingsSetter.this, android.R.layout.simple_list_item_1, tmp);
        lvCountiesAndCapitalsNames.setAdapter(adapter);

        adb.setView(customAlertDialog);
        ad = adb.create();

        etEnterCountryOrCapitalName.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.getFilter().filter(s);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        lvCountiesAndCapitalsNames.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                String countryAndCapital = (String) parent.getItemAtPosition(position);
                fileAndDatabaseHelper.updateCityName(countryAndCapital);
                Toast.makeText(SettingsSetter.this, countryAndCapital + " chosen successfully.", Toast.LENGTH_SHORT).show();
                ad.cancel();
            }
        });

        btStayWithCurrentCapitalSearch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ad.cancel();
            }
        });

        btCancelCapitalSearch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                rgChooseClockOrWeather.check(R.id.rbDigitalClock);
                ad.cancel();
            }
        });

        ad.show();
    }

    @Override
    public boolean onCreateOptionsMenu(@NonNull Menu menu) {
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.settings_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int itemID = item.getItemId();
        if(itemID == R.id.resetToPreviousSettings)
            resetToPreviousSettings();
        return super.onOptionsItemSelected(item);
    }

    public void initiateVideoPlayer(){
        bgImageView.setImageResource(R.drawable.settings_setter_background);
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
            Uri uri = Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.settings_setter_video_background);
            videoView.setVideoURI(uri);
        }
    }

    public void initiateMediaPlayer(){
        mediaPlayer = MediaPlayer.create(SettingsSetter.this, activeSong.getId());
        mediaPlayer.setLooping(true);
        if(me.getBooleanExtra("playMusic", true)){
            mediaPlayer.start();
        }
    }

    @Override
    protected void onPostResume() {
        super.onPostResume();
        if (!me.getBooleanExtra("useVideos", true)) {
            videoView.stopPlayback();
            videoView.setVisibility(View.GONE);
            bgImageView.setVisibility(View.VISIBLE);
            videoSuspended = false;
        } else {
            videoView.setVisibility(View.VISIBLE);
            if (videoSuspended) {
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
        if (videoView != null && me.getBooleanExtra("useVideos", true)) {
            videoView.suspend();
            videoSuspended = true;
            if (bgImageView != null)
                bgImageView.setVisibility(View.VISIBLE);
        }
        if (mediaPlayer != null && mediaPlayer.isPlaying())
            mediaPlayer.pause();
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
        super.onDestroy();
    }

    @Override
    public void onClick(View v) {
        int viewId = v.getId();

        if(viewId == btChangeMusic.getId())
            goToMusicMaster();

        if(viewId == btReturnToRecentActivity.getId())
            returnToRecentActivity();
    }
}