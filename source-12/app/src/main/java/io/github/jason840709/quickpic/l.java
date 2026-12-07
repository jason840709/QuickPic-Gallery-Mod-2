package io.github.jason840709.quickpic;

import android.content.Intent;
import android.content.pm.ResolveInfo;

/** Receives the chosen output component and hands the explicit share Intent to CropActivity. */
final class l implements com.alensw.ui.activity.o {
    private final CropActivity owner;
    l(CropActivity owner) { this.owner = owner; }
    @Override public void onShareTargetSelected(Intent intent, ResolveInfo target) {
        owner.a(com.alensw.ui.activity.a.a(intent, target));
    }
}
