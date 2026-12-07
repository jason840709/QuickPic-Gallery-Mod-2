package io.github.jason840709.quickpic;

import android.view.Menu;
import android.view.View;

/** Builds the shrink menu from the currently loaded image. */
final class j implements com.alensw.b.g.k {
    private final CropActivity owner;
    j(CropActivity owner) { this.owner = owner; }
    @Override public boolean populateMenu(Menu menu, View anchor) {
        owner.shrinkMenu(menu);
        return menu.size() > 0;
    }
}
