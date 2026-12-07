package com.alensw.ui.c;

import android.view.View;
import android.view.View.OnFocusChangeListener;

/** Synchronize viewer focus and toolbar visibility. */
class ViewerFocusListener implements OnFocusChangeListener {
    final PictureViewerController viewer;

    ViewerFocusListener(PictureViewerController viewer) {
        this.viewer = viewer;
    }

    @Override
    public void onFocusChange(View view, boolean hasFocus) {
        this.viewer.C.u();
        if (this.viewer.H == 2) {
            this.viewer.C.a(!hasFocus);
        }
    }
}
