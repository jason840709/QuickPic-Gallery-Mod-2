package com.alensw.ui.c;

import android.view.animation.Animation;
import android.view.animation.Animation.AnimationListener;

/** Release the outgoing frame after the delete transition. */
class ViewerDeleteAnimationListener implements AnimationListener {
    final PictureViewerController viewer;

    ViewerDeleteAnimationListener(PictureViewerController viewer) {
        this.viewer = viewer;
    }

    @Override
    public void onAnimationEnd(Animation animation) {
        this.viewer.outgoingFrameOverlay.setVisibility(4);
        this.viewer.retainOutgoingFrame(false);
    }

    @Override
    public void onAnimationRepeat(Animation animation) {
    }

    @Override
    public void onAnimationStart(Animation animation) {
    }
}
