package com.alensw.ui.view;

import android.os.Build;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.view.animation.Interpolator;

/** Drives either frame callbacks or draw-driven updates for a timed transition. */
public class bt implements Runnable {
    private final View view;
    private final Interpolator interpolator;
    private boolean scheduled;
    private long startTime;
    private long duration;

    public bt(View view, Interpolator interpolator) {
        this.view = view;
        this.interpolator = interpolator;
    }

    public static void a(View view, Runnable callback) {
        if (Build.VERSION.SDK_INT >= 16) view.postOnAnimation(callback);
        else view.postDelayed(callback, 16L);
    }

    public void a(long duration, boolean schedule) {
        scheduled = schedule || Build.VERSION.SDK_INT >= 16;
        startTime = AnimationUtils.currentAnimationTimeMillis();
        this.duration = duration;
        a();
        if (scheduled) a(view, this);
        else view.invalidate();
    }

    private void tick() {
        float progress = -1f;
        if (duration > 0) {
            float elapsed = Math.min(duration, AnimationUtils.currentAnimationTimeMillis() - startTime);
            if (elapsed >= duration) {
                a(1f);
                c();
                b();
                return;
            }
            progress = elapsed / duration;
            if (interpolator != null) progress = interpolator.getInterpolation(progress);
        }
        if (scheduled) a(view, this);
        a(progress);
    }

    public void a() {}
    public void a(float progress) {}
    public void b() {}
    public void c() { if (scheduled) view.removeCallbacks(this); }
    public void d() { if (!scheduled) tick(); }
    @Override public void run() { if (scheduled) tick(); }
}
