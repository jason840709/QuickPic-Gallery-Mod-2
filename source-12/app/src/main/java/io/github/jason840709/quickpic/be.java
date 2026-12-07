package io.github.jason840709.quickpic;

import android.graphics.Point;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import java.util.ArrayList;

/** Renders the original wallpaper-size tiles in WallpaperActivity. */
final class be extends BaseAdapter {
    private final WallpaperActivity owner;
    private final ArrayList<Point> sizes;

    be(WallpaperActivity owner, ArrayList<Point> sizes) {
        this.owner=owner;
        this.sizes=sizes;
    }

    @Override public int getCount() { return sizes.size(); }
    @Override public Point getItem(int position) { return sizes.get(position); }
    @Override public long getItemId(int position) { return 0L; }
    @Override public View getView(int position,View recycled,ViewGroup parent) {
        ImageView tile=recycled==null ? new ImageView(owner) : (ImageView)recycled;
        tile.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        tile.setImageDrawable(owner.a(getItem(position)));
        return tile;
    }
}
