package io.github.jason840709.quickpic;

import android.content.Intent;
import android.graphics.Point;
import android.view.View;
import android.widget.AdapterView;
import java.util.ArrayList;

/** Sends the chosen wallpaper dimensions to the existing crop Intent. */
final class bf implements AdapterView.OnItemClickListener {
    private final WallpaperActivity owner;
    private final ArrayList<Point> sizes;
    private final Intent crop;

    bf(WallpaperActivity owner, ArrayList<Point> sizes, Intent crop) {
        this.owner=owner;
        this.sizes=sizes;
        this.crop=crop;
    }

    @Override public void onItemClick(AdapterView<?> parent,View row,int position,long id) {
        Point size=sizes.get(position);
        owner.a(crop,size.x,size.y);
    }
}
