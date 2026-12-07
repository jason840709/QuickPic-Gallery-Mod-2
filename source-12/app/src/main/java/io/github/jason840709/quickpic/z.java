package io.github.jason840709.quickpic;

/** Adapts gestures to the crop viewport. No native work belongs in this listener. */
final class z implements com.alensw.ui.view.y {
    private final q view;
    z(q view) { this.view = view; }

    @Override public void a(float x, float y) {
        if (view.m()) view.h();
        view.overlay.hitTest(x, y);
    }
    @Override public void a() {
        if (view.overlay.resizing()) view.fitSelection();
        else if (view.overlay.moving()) view.clampSelection();
        else view.b(view.gestureThreshold());
        view.overlay.handle = 0;
    }
    @Override public boolean a(float factor, float x, float y) {
        if (view.overlay.active() || Float.isNaN(factor) || Float.isInfinite(factor)) return false;
        if (factor < 1f && (view.imageBounds().width() * factor < Math.min(view.getPictureWidth(), 16)
                || view.imageBounds().height() * factor < Math.min(view.getPictureHeight(), 16))) return false;
        view.a(factor, x, y);
        return true;
    }
    @Override public void b(float x, float y) {
        if (view.overlay.active()) {
            view.clampSelection();
            view.overlay.handle = 0;
        }
    }
    @Override public boolean b(float degrees, float x, float y) {
        if (view.overlay.active()) return false;
        view.c(degrees, x, y);
        return true;
    }
    @Override public void c(float x, float y) { view.a(x, y); }
    @Override public void d(float dx, float dy) {
        if (view.overlay.resizing()) {
            view.overlay.resize(dx, dy);
            view.clampSelection();
        } else if (view.overlay.moving()) {
            view.selection.offset(dx, dy);
            view.keepSelectionOnScreen();
            view.clampSelection();
        } else view.c(dx, dy);
    }
    @Override public void e(float x, float y) {
        if (view.overlay.active()) a(); else view.d(x, y);
    }
    @Override public void f(float x, float y) {
        if (!view.overlay.active()) view.e(x, y);
    }
}
