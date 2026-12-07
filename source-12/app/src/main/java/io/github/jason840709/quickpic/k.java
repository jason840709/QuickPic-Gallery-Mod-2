package io.github.jason840709.quickpic;

import android.view.Menu;
import android.view.View;

/** Builds the crop-ratio and resolution submenu only when a picture is ready. */
final class k implements com.alensw.b.g.k {
    private final CropActivity owner;
    k(CropActivity owner) { this.owner = owner; }
    @Override public boolean populateMenu(Menu menu, View anchor) {
        owner.cropMenu(menu);
        return menu.size() > 0;
    }
}
