package io.github.jason840709.quickpic;

/** Refreshes the play button after the deferred player state transition. */
class ap implements Runnable {
    private final PlayerActivity activity;

    ap(ao prepared) {
        activity = prepared.activity;
    }

    @Override public void run() {
        activity.updatePlayButton();
    }
}
