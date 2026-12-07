package io.github.jason840709.quickpic;

import android.media.AudioManager;
import android.view.View;
import android.widget.SeekBar;

/** Handles seek bar events. Tracks user seeks separately from progress updates. */
class am implements SeekBar.OnSeekBarChangeListener {
    private final PlayerActivity activity;

    am(PlayerActivity activity) {
        this.activity = activity;
    }

    @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
        if (!fromUser) return;
        if (bar == activity.timeline) {
            int position = (int) ((long) activity.video.getDuration() * progress / bar.getMax());
            activity.video.seekTo(position);
            activity.clock.setText(com.alensw.b.l.b.a((long) position));
        } else if (bar == activity.volumeBar) {
            activity.audio.setStreamVolume(AudioManager.STREAM_MUSIC, progress, 0);
            activity.updateVolumeIcon();
        }
    }

    @Override public void onStartTrackingTouch(SeekBar bar) {
        if (bar == activity.timeline) activity.beginScrub();
        else if (bar == activity.volumeBar) {
            activity.u();
            activity.volumePanel.setVisibility(View.VISIBLE);
            activity.updateVolumeIcon();
        }
    }

    @Override public void onStopTrackingTouch(SeekBar bar) {
        if (bar == activity.timeline) {
            activity.scrubbing = false;
            activity.updateProgress(true);
            activity.updatePlayButton();
            activity.f(1500);
            activity.tick();
        } else if (bar == activity.volumeBar) {
            activity.f(1500);
        }
    }
}
