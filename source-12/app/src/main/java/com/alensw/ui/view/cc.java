package com.alensw.ui.view;

import android.view.animation.Interpolator;

/** Original normalized viscous-fluid interpolation curve. */
public class cc implements Interpolator {
    private final float strength;
    private final float normalization;

    public cc() { this(6f); }

    public cc(float strength) {
        this.strength = strength;
        normalization = 1f / curve(strength);
    }

    private static float curve(float position) {
        final float onset = 0.36787945f;
        if (position < 1f) {
            return position - (1f - (float) Math.exp(-position));
        }
        return (1f - (float) Math.exp(1f - position)) * (1f - onset) + onset;
    }

    @Override public float getInterpolation(float fraction) {
        return curve(strength * fraction) * normalization;
    }
}
