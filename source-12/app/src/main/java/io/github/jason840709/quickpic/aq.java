package io.github.jason840709.quickpic;

/** Hides the replay overlay after the deferred player state transition. */
class aq implements Runnable {
    private final PlayerActivity activity;

    aq(ao prepared) {
        activity = prepared.activity;
    }

    @Override public void run() {
        activity.a(false);
        activity.hideReplay();
    }
}
