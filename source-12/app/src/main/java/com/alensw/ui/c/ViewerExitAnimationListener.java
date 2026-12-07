package com.alensw.ui.c;

import android.view.animation.Animation;
import android.view.animation.Animation.AnimationListener;

/** Hide the picture after the exit transition. */
class ViewerExitAnimationListener implements AnimationListener {
    final PictureViewerController viewer;

    ViewerExitAnimationListener(PictureViewerController viewer) {
        this.viewer = viewer;
    }

    @Override
    public void onAnimationEnd(Animation animation) {
        this.viewer.pictureView.setVisibility(8);
    }

    @Override
    public void onAnimationRepeat(Animation animation) {
    }

    @Override
    public void onAnimationStart(Animation animation) {
    }
}
