package com.alensw.ui.c;

import android.os.Process;
import android.view.animation.Animation;
import android.view.animation.Animation.AnimationListener;

/** Finish a slideshow transition and restore the notification thread priority. */
class SlideshowAnimationListener implements AnimationListener {
    final PictureViewerController viewer;
    private int previousThreadPriority;

    SlideshowAnimationListener(PictureViewerController viewer) {
        this.viewer = viewer;
    }

    @Override
    public void onAnimationEnd(Animation animation) {
        Process.setThreadPriority(this.previousThreadPriority);
        this.viewer.retainOutgoingFrame(false);
        this.viewer.requestNextSlideshowFrame(true);
        if (this.viewer.slideshowPanAndZoom) {
            int width = this.viewer.pictureView.getWidth();
            int height = this.viewer.pictureView.getHeight();
            this.viewer.pictureView.b(this.viewer.pictureView.getTransScale() * 2.0f, com.alensw.b.l.b.a(width), com.alensw.b.l.b.a(height), 45000);
        }
    }

    @Override
    public void onAnimationRepeat(Animation animation) {
    }

    @Override
    public void onAnimationStart(Animation animation) {
        this.previousThreadPriority = Process.getThreadPriority(Process.myTid());
        Process.setThreadPriority(-4);
    }
}
