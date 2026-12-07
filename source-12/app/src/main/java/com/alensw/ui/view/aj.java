package com.alensw.ui.view;

import android.graphics.Canvas;
import android.graphics.RectF;

public interface aj {
    int getCount();

    String getSectionLabel(int i);

    void onViewportChanged(int i, int i2, int i3);

    void setRangeSelected(int i, int i2, boolean z);

    void drawTileOverlay(int i, Canvas canvas, RectF rectF);

    void bindTile(int i, com.alensw.ui.view.ak akVar);

    void onItemClick(int i);

    void onItemLongClick(int i);
}
