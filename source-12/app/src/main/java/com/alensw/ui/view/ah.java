package com.alensw.ui.view;

import android.graphics.RectF;
import android.view.animation.Animation;

class ah implements Animation.AnimationListener {
    final boolean a;
    final com.alensw.ui.view.ImageGridView b;

    ah(com.alensw.ui.view.ImageGridView imageGridView, boolean z) {
        this.b = imageGridView;
        this.a = z;
    }

    @Override
    public void onAnimationEnd(Animation animation) {
        com.alensw.ui.view.ImageGridView.a(this.b, (RectF) null);
        if (this.a) {
            this.b.invalidate();
        } else {
            this.b.setVisibility(8);
        }
    }

    @Override
    public void onAnimationRepeat(Animation animation) {
    }

    @Override
    public void onAnimationStart(Animation animation) {
    }
}
