package io.github.jason840709.quickpic;

import android.view.MenuItem;
import io.quickpic.eink.R;
import java.util.ArrayList;

/** Applies a crop ratio or resolution selected from the preset menu. */
final class n implements MenuItem.OnMenuItemClickListener {
    final CropActivity owner;
    final ArrayList<Long> ratios, sizes;
    n(CropActivity owner, ArrayList<Long> ratios, ArrayList<Long> sizes) {
        this.owner = owner;
        this.ratios = ratios;
        this.sizes = sizes;
    }
    @Override public boolean onMenuItemClick(MenuItem item) {
        int id = item.getItemId();
        if (id < CropActivity.RATIO) owner.setSelection(id != 999, 0, 0, 0, 0, true);
        else {
            boolean ratio = id < CropActivity.RESOLUTION;
            ArrayList<Long> presets = ratio ? ratios : sizes;
            int index = id - (ratio ? CropActivity.RATIO : CropActivity.RESOLUTION);
            if (index < presets.size()) {
                long pair = presets.get(index);
                int x = (int) pair, y = (int) (pair >>> 32);
                if (ratio) owner.setSelection(true, 0, 0, x, y, true);
                else owner.setSelection(true, x, y, 0, 0, true);
            } else if (ratio) {
                com.alensw.ui.a.f.a(owner, R.string.ratio, " : ", owner.ratioX, owner.ratioY, new o(this));
            } else {
                com.alensw.ui.a.f.a(owner, R.string.pic_resolution, " x ", owner.outputWidth, owner.outputHeight, new p(this));
            }
        }
        return true;
    }
}
