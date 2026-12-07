package io.github.jason840709.quickpic;

import android.media.MediaPlayer;
import android.net.Uri;
import io.quickpic.eink.R;

/** Handles Android media errors without changing decoder ownership. */
class as implements MediaPlayer.OnErrorListener {
    private final PlayerActivity activity;
    private final Uri uri;

    as(PlayerActivity activity, Uri uri) {
        this.activity = activity;
        this.uri = uri;
    }

    @Override public boolean onError(MediaPlayer player, int what, int extra) {
        activity.bookmarks.c(uri.toString());
        activity.setTitle(R.string.load_failed);
        activity.i(false);
        return false; // Let VideoView present its decoder error dialog.
    }
}
