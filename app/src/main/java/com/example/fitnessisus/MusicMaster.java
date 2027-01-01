package com.example.fitnessisus;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ImageView;
import android.widget.Toast;
import android.widget.VideoView;

import java.util.ArrayList;

public class MusicMaster extends AppCompatActivity implements View.OnClickListener {

    private MediaPlayer mediaPlayer;
    private VideoView videoView;
    private ImageView bgImageView;
    private boolean videoSuspended = false;

    Button btFinishMusicMaster, btShuffleMusicMaster;
    LinearLayout musicMasterLinearLayout;
    RadioGroup rgMusicChose;

    FileAndDatabaseHelper fileAndDatabaseHelper;
    ArrayList<Song> songs;

    Song activeSong;

    Intent me;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdgeHelper.setup(this, true);
        setContentView(R.layout.activity_music_master);
        EdgeToEdgeHelper.applyStatusBarColor(this);
        EdgeToEdgeHelper.applyAllInsets(this, findViewById(R.id.musicMasterScrollView));

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                Toast.makeText(MusicMaster.this, "Press finish to exit!", Toast.LENGTH_SHORT).show();
            }
        });

        if (Song.getSongs() == null)
            Song.initiateSongs();
        songs = Song.getSongs();

        me = getIntent();
        if(me.hasExtra("activeSong"))
            activeSong = (Song) me.getSerializableExtra("activeSong");
        else {
            FileAndDatabaseHelper helper = new FileAndDatabaseHelper(MusicMaster.this);
            if(helper.hasCurrentActiveSong())
                activeSong = helper.getCurrentActiveSong();
        }
        if (activeSong == null)
            activeSong = Song.getActiveSong();

        videoView = (VideoView) findViewById(R.id.musicMasterVideoView);
        bgImageView = (ImageView) findViewById(R.id.musicMasterBackgroundImage);
        musicMasterLinearLayout = (LinearLayout) findViewById(R.id.musicMasterLinearLayout);

        initiateMediaPlayer();

        btShuffleMusicMaster = (Button) findViewById(R.id.btShuffleMusicMaster);
        btShuffleMusicMaster.setOnClickListener(this);
        btFinishMusicMaster = (Button) findViewById(R.id.btFinishMusicMaster);
        btFinishMusicMaster.setOnClickListener(this);

        rgMusicChose = (RadioGroup) findViewById(R.id.rgMusicChose);
        rgMusicChose.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                getRadioGroupOptionSelected();
            }
        });

        fileAndDatabaseHelper = new FileAndDatabaseHelper(this, me);
        activeSong = fileAndDatabaseHelper.implementSettingsData();

        if(fileAndDatabaseHelper.getShuffleStatus())
            btShuffleMusicMaster.setText("Disable shuffle");

        initiateRadioButtons();
        initiateVideoPlayer();
    }

    public void getRadioGroupOptionSelected(){
        int radioID = rgMusicChose.getCheckedRadioButtonId();

        activeSong = Song.getSongByName((String)(((RadioButton) findViewById(radioID)).getText()));
        changeMediaPlayerSong();
    }

    public void initiateRadioButtons(){
        for(int i = 0; i < rgMusicChose.getChildCount(); i++){
            RadioButton rbCurrent = (RadioButton) rgMusicChose.getChildAt(i);
            rbCurrent.setText(songs.get(i).getName().replaceAll("_", " "));
        }

        RadioButton rbSelected = (RadioButton) rgMusicChose.getChildAt(Song.getActiveSongIndex());
        rgMusicChose.check(rbSelected.getId());
    }

    public void shuffleStatusChange() {
        if(btShuffleMusicMaster.getText().toString().equals("Enable shuffle")){
            btShuffleMusicMaster.setText("Disable shuffle");

            Song.getSongs().get(((int)(Math.random() * Song.getSongs().size()))).playSong();
            activeSong = Song.getActiveSong();

            RadioButton rbSelected = (RadioButton) rgMusicChose.getChildAt(Song.getActiveSongIndex());
            rgMusicChose.check(rbSelected.getId());

            changeMediaPlayerSong();
        }
        else
            btShuffleMusicMaster.setText("Enable shuffle");
    }

    public void finishMusicMaster(){
        String cameToMusicMasterFrom = me.getStringExtra("cameToMusicMasterFrom");
        if("MainActivity".equals(cameToMusicMasterFrom))
            me.setClass(MusicMaster.this, MainActivity.class);
        else if("SettingsSetter".equals(cameToMusicMasterFrom))
            me.setClass(MusicMaster.this, SettingsSetter.class);
        else if("UserInfoScreen".equals(cameToMusicMasterFrom))
            me.setClass(MusicMaster.this, UserInfoScreen.class);
        else
            me.setClass(MusicMaster.this, MainActivity.class);

        me.putExtra("activeSong", activeSong);

        boolean shuffle = btShuffleMusicMaster.getText().toString().equals("Disable shuffle");
        fileAndDatabaseHelper.updateSongSettings(activeSong.getName(), shuffle);
        startActivity(me);
    }

    public void initiateVideoPlayer(){
        bgImageView.setImageResource(R.drawable.music_master_background);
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
            Uri uri = Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.music_master_video_background);
            videoView.setVideoURI(uri);
        }
    }

    public void initiateMediaPlayer(){
        mediaPlayer = MediaPlayer.create(MusicMaster.this, activeSong.getId());
        mediaPlayer.setLooping(true);
        mediaPlayer.start();
    }

    public void changeMediaPlayerSong(){
        if(mediaPlayer != null) {
            if (mediaPlayer.isPlaying())
                mediaPlayer.stop();
            mediaPlayer.release();
            mediaPlayer = null;
        }
        initiateMediaPlayer();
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
        if (itemID == R.id.resetToPreviousSettings) {
            resetToPreviousMusic();
        }
        return super.onOptionsItemSelected(item);
    }

    private void resetToPreviousMusic() {
        if(Song.getActiveSongIndex() != 0)
            songs.get(0).playSong();
        activeSong = Song.getActiveSong();
        rgMusicChose.check(R.id.rbMusicTrack1);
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
        if (mediaPlayer != null && !mediaPlayer.isPlaying())
            mediaPlayer.start();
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

        if(viewId == btShuffleMusicMaster.getId())
            shuffleStatusChange();

        if(viewId == btFinishMusicMaster.getId())
            finishMusicMaster();
    }
}