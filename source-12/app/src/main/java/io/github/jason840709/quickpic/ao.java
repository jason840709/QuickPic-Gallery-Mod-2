package io.github.jason840709.quickpic;

import android.content.pm.ActivityInfo;
import android.media.MediaPlayer;
import android.net.Uri;

/** MediaPlayer prepared callback. Applies pending playback state after preparation. */
class ao implements MediaPlayer.OnPreparedListener {
    final PlayerActivity activity;
    private final Uri source;

    ao(PlayerActivity activity, Uri source) {
        this.activity = activity;
        this.source = source;
    }

    @Override public void onPrepared(MediaPlayer player) {
        activity.media = player;
        if (activity.orientation == PlayerActivity.FOLLOW_VIDEO) {
            activity.setRequestedOrientation(player.getVideoWidth() > player.getVideoHeight()
                    ? ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE : ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        }
        String path = null;
        if ("file".equals(source.getScheme())) path = source.getPath();
        else if ("media".equals(source.getAuthority())) path = QuickApp.s.b(source);
        if (path == null) path = source.getLastPathSegment();
        if (path != null) activity.setTitle(com.alensw.b.l.b.c(path));
        activity.i(false);
        try {
            activity.tracks = player.getTrackInfo();
            if (activity.tracks != null) {
                for (MediaPlayer.TrackInfo track : activity.tracks) {
                    if (track.getTrackType() == MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_AUDIO) {
                        activity.audioTracks++;
                    }
                }
                if (activity.audioTracks > 1) activity.invalidateOptionsMenu();
            }
        } catch (Throwable unavailable) {
            // Some platform players do not expose track metadata.
        }
        activity.postPreparedControls(this);
    }
}
