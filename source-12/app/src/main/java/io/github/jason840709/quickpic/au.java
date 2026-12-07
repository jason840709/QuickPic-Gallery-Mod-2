package io.github.jason840709.quickpic;

import android.view.View;

/** Handles a player toolbar action. */
class au implements View.OnClickListener {
    private final PlayerActivity activity;

    au(PlayerActivity activity) {
        this.activity = activity;
    }

    @Override public void onClick(View view) {
        activity.video.seekTo(0);
        activity.updateProgress(true);
        activity.hideReplay();
    }
}
