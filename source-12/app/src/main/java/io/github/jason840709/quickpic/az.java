package io.github.jason840709.quickpic;

import android.view.View;
import android.view.animation.Interpolator;

/** Player layout container. Sizes the surface and its original controls. */
class az extends com.alensw.ui.view.bt {
    private final PlayerView surface;
    private final float startScale;
    private final float scaleChange;
    private final float endScale;

    az(PlayerView surface, View video, Interpolator interpolator, float start, float delta, float end) {
        super(video, interpolator);
        this.surface = surface;
        startScale = start;
        scaleChange = delta;
        endScale = end;
    }

    @Override public void a(float fraction) {
        surface.setVideoScale(startScale + scaleChange * fraction);
    }

    @Override public void b() {
        surface.setVideoScale(endScale);
    }
}
