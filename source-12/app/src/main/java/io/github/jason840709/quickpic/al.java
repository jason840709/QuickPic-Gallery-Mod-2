package io.github.jason840709.quickpic;

import android.graphics.Rect;
import android.view.View;
import android.view.ViewTreeObserver;

/** Waits for the player layout before calculating surface-dependent state. */
class al implements ViewTreeObserver.OnGlobalLayoutListener {
    private final PlayerActivity activity;
    private final Rect previous = new Rect();

    al(PlayerActivity activity) {
        this.activity = activity;
    }

    @Override public void onGlobalLayout() {
        View root = activity.contentRoot();
        if (previous.left == root.getLeft() && previous.right == root.getRight()
                && previous.top == root.getTop() && previous.bottom == root.getBottom()) return;
        previous.set(root.getLeft(), root.getTop(), root.getRight(), root.getBottom());
        activity.applyInsets();
    }
}
