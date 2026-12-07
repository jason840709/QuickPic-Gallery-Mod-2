package io.github.jason840709.quickpic;

import android.media.MediaPlayer;

/** Handles end-of-media completion. */
class ar implements MediaPlayer.OnCompletionListener {
    private final PlayerActivity activity;

    ar(PlayerActivity activity) {
        this.activity = activity;
    }

    @Override public void onCompletion(MediaPlayer player) {
        activity.completed = true;
        if (activity.finishOnCompletion) activity.finish();
    }
}
