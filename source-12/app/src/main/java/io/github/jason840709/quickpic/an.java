package io.github.jason840709.quickpic;

import android.view.View;

/** Routes a player control click. */
class an implements View.OnClickListener {
    private final PlayerActivity activity;

    an(PlayerActivity activity) {
        this.activity = activity;
    }

    @Override public void onClick(View view) {
        activity.showRemaining = !activity.showRemaining;
        activity.updateProgress(true);
    }
}
