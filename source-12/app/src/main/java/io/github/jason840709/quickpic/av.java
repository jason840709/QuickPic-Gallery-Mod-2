package io.github.jason840709.quickpic;

import android.media.MediaPlayer;
import android.view.Menu;
import android.view.View;

/** Builds the audio-track chooser from MediaPlayer track metadata. */
class av implements com.alensw.b.g.k {
    final PlayerActivity activity;

    av(PlayerActivity activity) {
        this.activity = activity;
    }

    @Override public boolean populateMenu(Menu menu, View anchor) {
        for (int index = 0; index < activity.tracks.length; index++) {
            MediaPlayer.TrackInfo track = activity.tracks[index];
            if (track.getTrackType() != MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_AUDIO) continue;
            String language = track.getLanguage();
            String title = language == null || "und".equals(language) ? "Audio #" + index : language;
            menu.add(title).setOnMenuItemClickListener(new aw(this, index));
        }
        return true;
    }
}
