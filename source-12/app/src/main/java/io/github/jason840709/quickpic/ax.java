package io.github.jason840709.quickpic;

import android.view.GestureDetector;
import android.view.MotionEvent;
import android.widget.SeekBar;

/** Translates gestures for the Android player controls. */
class ax extends GestureDetector.SimpleOnGestureListener {
    private final PlayerView player;
    private int initialProgress;

    ax(PlayerView player) {
        this.player = player;
    }

    @Override public boolean onDown(MotionEvent event) {
        return event.getY() > player.edgeInset && event.getY() < player.getHeight() - player.edgeInset;
    }

    @Override public boolean onSingleTapConfirmed(MotionEvent event) {
        ((PlayerActivity) player.getContext()).v();
        return true;
    }

    @Override public boolean onDoubleTap(MotionEvent event) {
        player.cycleSizeMode();
        return true;
    }

    @Override public boolean onScroll(MotionEvent down, MotionEvent current, float distanceX, float distanceY) {
        if (player.controls == null) return false;
        float dx = current.getX() - down.getX();
        float dy = down.getY() - current.getY();
        int mode = player.dragMode;
        if (mode == PlayerView.NO_DRAG) {
            if (Math.abs(dx) >= 3f * Math.abs(dy)) mode = PlayerView.SCRUB;
            else if (Math.abs(dy) >= 3f * Math.abs(dx)) mode = PlayerView.VOLUME;
        }
        if (mode == PlayerView.SCRUB && player.timeline != null) {
            SeekBar bar = player.timeline;
            int width = bar.getWidth() - bar.getPaddingLeft() - bar.getPaddingRight();
            int duration = player.video.getDuration();
            if (width <= 0 || duration <= 0) return false;
            float span = (float) bar.getMax() * Math.min(duration, 120000) / duration;
            track(mode, bar, span * (dx / width));
        } else if (mode == PlayerView.VOLUME && player.volume != null) {
            SeekBar bar = player.volume;
            int height = bar.getHeight() - bar.getPaddingTop() - bar.getPaddingBottom();
            if (height <= 0) return false;
            track(mode, bar, (dy / height) * bar.getMax());
        }
        return true;
    }

    private void track(int mode, SeekBar bar, float delta) {
        if (player.dragMode == PlayerView.NO_DRAG) {
            player.dragMode = mode;
            initialProgress = bar.getProgress();
            player.controls.onStartTrackingTouch(bar);
            return;
        }
        int progress = Math.max(0, Math.min(initialProgress + Math.round(delta), bar.getMax()));
        bar.setProgress(progress);
        player.controls.onProgressChanged(bar, progress, true);
    }
}
