package com.example.fitnessisus;

import android.content.Context;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.view.View;
import android.widget.ImageView;
import android.widget.VideoView;

public class BackgroundVideoController {

    private final Context context;
    private final VideoView videoView;
    private final ImageView posterView;
    private int loadedVideoRes = 0;
    private boolean suspended = false;

    public BackgroundVideoController(Context context, VideoView videoView, ImageView posterView) {
        this.context = context;
        this.videoView = videoView;
        this.posterView = posterView;
    }

    public void init(boolean useVideos, int posterResId, int videoResId) {
        if (posterView != null) {
            posterView.setImageResource(posterResId);
            posterView.setVisibility(View.VISIBLE);
        }

        if (videoView == null)
            return;

        videoView.setAudioFocusRequest(AudioManager.AUDIOFOCUS_NONE);
        videoView.setOnPreparedListener(mp -> {
            mp.setLooping(true);
            mp.setVolume(0f, 0f);
            mp.setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING);
            mp.setOnInfoListener((player, what, extra) -> {
                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START && posterView != null) {
                    posterView.setVisibility(View.GONE);
                }
                return false;
            });
        });
        videoView.setOnErrorListener((mp, what, extra) -> {
            if (posterView != null)
                posterView.setVisibility(View.VISIBLE);
            return true;
        });

        if (useVideos) {
            loadedVideoRes = videoResId;
            videoView.setVideoURI(buildRawUri(videoResId));
        }
    }

    public void onPostResume(boolean useVideos, int posterResId, int videoResId) {
        if (posterView != null)
            posterView.setImageResource(posterResId);

        if (videoView == null)
            return;

        if (!useVideos) {
            videoView.stopPlayback();
            videoView.setVisibility(View.GONE);
            if (posterView != null)
                posterView.setVisibility(View.VISIBLE);
            loadedVideoRes = 0;
            suspended = false;
            return;
        }

        videoView.setVisibility(View.VISIBLE);
        if (loadedVideoRes != videoResId) {
            if (posterView != null)
                posterView.setVisibility(View.VISIBLE);
            loadedVideoRes = videoResId;
            videoView.setVideoURI(buildRawUri(videoResId));
            suspended = false;
        } else if (suspended) {
            videoView.resume();
            suspended = false;
        }

        if (!videoView.isPlaying())
            videoView.start();
    }

    public void onPause(boolean useVideos) {
        if (videoView != null && useVideos) {
            videoView.suspend();
            suspended = true;
            if (posterView != null)
                posterView.setVisibility(View.VISIBLE);
        }
    }

    public void onDestroy() {
        if (videoView != null)
            videoView.stopPlayback();
    }

    private Uri buildRawUri(int rawResId) {
        return Uri.parse("android.resource://" + context.getPackageName() + "/" + rawResId);
    }
}
