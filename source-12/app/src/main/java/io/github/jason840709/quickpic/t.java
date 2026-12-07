package io.github.jason840709.quickpic;

import android.graphics.Bitmap;
import com.alensw.b.h.j;
import io.quickpic.eink.R;

/** Takes a viewport snapshot and schedules face detection on the picture worker. */
final class t implements Runnable {
    private final q view;
    t(q view) { this.view = view; }
    @Override public void run() {
        j snapshot = view.a(Bitmap.Config.RGB_565);
        if (snapshot != null) {
            view.detectFace = false;
            view.progress(R.string.running_wait);
            snapshot.c();
            QuickApp.u.executeDecode(new r(view, snapshot));
            snapshot.m();
        }
    }
}
