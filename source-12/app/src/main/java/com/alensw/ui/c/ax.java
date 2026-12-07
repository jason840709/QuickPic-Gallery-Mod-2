package com.alensw.ui.c;

import android.view.View;

/** Restore controls and system chrome when the picture focus changes. */
class ax implements View.OnFocusChangeListener {
    final as a;

    ax(as viewer) {
        this.a = viewer;
    }

    @Override
    public void onFocusChange(View view, boolean hasFocus) {
        this.a.C.u();
        if (this.a.H == 2) {
            this.a.C.a(!hasFocus);
        }
    }
}
