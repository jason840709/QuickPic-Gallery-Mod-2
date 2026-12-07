package io.github.jason840709.quickpic;

import android.view.MenuItem;
import java.util.ArrayList;

/** Applies an output downscale selected in the crop menu. */
final class m implements MenuItem.OnMenuItemClickListener {
    private final CropActivity owner;
    private final ArrayList<Float> scales;
    m(CropActivity owner, ArrayList<Float> scales) { this.owner = owner; this.scales = scales; }
    @Override public boolean onMenuItemClick(MenuItem item) {
        int index = item.getItemId();
        owner.viewport.outputScale = index >= 0 && index < scales.size() ? scales.get(index) : 1f;
        return true;
    }
}
