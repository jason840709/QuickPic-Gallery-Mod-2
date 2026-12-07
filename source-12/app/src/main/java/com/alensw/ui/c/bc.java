package com.alensw.ui.c;

import android.view.animation.Animation;

/** Release the outgoing image after the delete transition. */
class bc implements Animation.AnimationListener {
    final as a;

    bc(as viewer) {
        this.a = viewer;
    }

    @Override
    public void onAnimationEnd(Animation animation) {
        as.f(this.a).setVisibility(android.view.View.INVISIBLE);
        as.a(this.a, false);
    }

    @Override
    public void onAnimationRepeat(Animation animation) {
    }

    @Override
    public void onAnimationStart(Animation animation) {
    }
}
