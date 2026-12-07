package com.alensw.ui.c;

import android.os.Process;
import android.view.animation.Animation;

/** Finish a slideshow transition and optionally start pan-and-zoom. */
class au implements Animation.AnimationListener {
    final as a;
    private int b;

    au(as viewer) {
        this.a = viewer;
    }

    @Override
    public void onAnimationEnd(Animation animation) {
        Process.setThreadPriority(this.b);
        as.a(this.a, false);
        as.e(this.a, true);
        if (as.m(this.a)) {
            int width = as.a(this.a).getWidth();
            int height = as.a(this.a).getHeight();
            as.a(this.a).b(as.a(this.a).getTransScale() * 2.0f, com.alensw.b.l.b.a(width), com.alensw.b.l.b.a(height), 45000);
        }
    }

    @Override
    public void onAnimationRepeat(Animation animation) {
    }

    @Override
    public void onAnimationStart(Animation animation) {
        this.b = Process.getThreadPriority(Process.myTid());
        Process.setThreadPriority(Process.THREAD_PRIORITY_DISPLAY);
    }
}
