package com.alensw.b.g;

import android.widget.PopupWindow;

final class i implements Runnable {
    final PopupWindow a;
    final int b;
    i(PopupWindow popup, int width) { a = popup; b = width; }
    @Override public void run() {
        try { a.update(b, -1); } catch (Throwable windowGone) {}
    }
}
