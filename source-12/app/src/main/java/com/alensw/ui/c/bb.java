package com.alensw.ui.c;

import io.github.jason840709.quickpic.QuickApp;
import java.util.HashSet;

/** Finish a move or copy and refresh the viewer after a successful move. */
class bb implements n {
    final as a;

    bb(as viewer) {
        this.a = viewer;
    }

    @Override
    public void onTransferStarted(boolean copy) {
        if (copy) {
            return;
        }
        as.c(this.a);
    }

    @Override
    public void onTransferCompleted(boolean copy, HashSet moved) {
        if (copy || moved.size() <= 0) {
            return;
        }
        QuickApp.u.invalidatePicture(as.d(this.a).i(), true);
        as.e(this.a);
    }
}
