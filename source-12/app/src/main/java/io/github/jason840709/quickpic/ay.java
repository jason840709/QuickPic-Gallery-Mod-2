package io.github.jason840709.quickpic;

import android.media.MediaPlayer;

/** MediaPlayer prepared callback for PlayerView. */
class ay implements MediaPlayer.OnPreparedListener {
    private final PlayerView surface;
    private final MediaPlayer.OnPreparedListener listener;

    ay(PlayerView surface, MediaPlayer.OnPreparedListener listener) {
        this.surface = surface;
        this.listener = listener;
    }

    @Override public void onPrepared(MediaPlayer player) {
        surface.setVideoDimensions(player.getVideoWidth(), player.getVideoHeight());
        listener.onPrepared(player);
    }
}
