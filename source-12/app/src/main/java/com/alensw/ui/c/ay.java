package com.alensw.ui.c;

import android.view.animation.Animation;

/** Hide the picture when the exit animation finishes. */
class ay implements Animation.AnimationListener {
    final as a;

    ay(as viewer) {
        this.a = viewer;
    }

    @Override
    public void onAnimationEnd(Animation animation) {
        as.a(this.a).setVisibility(android.view.View.GONE);
    }

    @Override
    public void onAnimationRepeat(Animation animation) {
    }

    @Override
    public void onAnimationStart(Animation animation) {
    }
}
