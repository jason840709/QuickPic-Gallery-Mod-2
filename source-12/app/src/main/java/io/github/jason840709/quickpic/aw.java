package io.github.jason840709.quickpic;

import android.view.MenuItem;

/** Handles a player menu item selection. */
class aw implements MenuItem.OnMenuItemClickListener {
    private final PlayerActivity activity;
    private final int index;

    aw(av menu, int index) {
        activity = menu.activity;
        this.index = index;
    }

    @Override public boolean onMenuItemClick(MenuItem item) {
        if (activity.media != null) {
            try {
                activity.media.selectTrack(index);
            } catch (Throwable failure) {
                com.alensw.b.l.b.a(activity, failure);
            }
        }
        return true;
    }
}
