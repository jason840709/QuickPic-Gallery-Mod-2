package com.alensw.ui.c;

import android.content.Intent;
import android.content.pm.ResolveInfo;

/** Prepares a legacy share target launch. */
class GridShareTargetCallback implements com.alensw.ui.activity.o {
    final ThumbnailGridController controller;

    GridShareTargetCallback(ThumbnailGridController grid) {
        this.controller = grid;
    }

    @Override
    public void onShareTargetSelected(Intent intent, ResolveInfo resolveInfo) {
        if (Intent.ACTION_SEND_MULTIPLE.equals(intent.getAction())) {
            this.controller.C.a(intent);
            intent.removeExtra("multiple_files");
        } else {
            intent.setType(null);
            intent.setFlags(0);
            intent.removeExtra(Intent.EXTRA_STREAM);
        }
        com.alensw.ui.activity.a.a(this.controller.C, intent, resolveInfo);
    }
}
