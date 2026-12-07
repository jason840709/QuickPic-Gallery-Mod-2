package com.alensw.ui.view;

import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.drawable.PaintDrawable;

/** PaintDrawable with an anchor pointer on the active edge. */
class bo extends PaintDrawable {
    private final bn anchor;
    private final Path pointer = new Path();

    bo(bn anchor) { this.anchor=anchor; }

    @Override public void draw(Canvas canvas) {
        super.draw(canvas);
        Rect bounds=getBounds();
        float tip=Math.min(bounds.width(),bounds.height()) / 6f;
        pointer.reset();
        switch (bn.a(anchor)) {
            case 1:
                float x=bounds.exactCenterX();
                pointer.moveTo(x-tip,bounds.bottom);
                pointer.lineTo(x,bounds.bottom+tip);
                pointer.lineTo(x+tip,bounds.bottom);
                break;
            case 2:
                float y=bounds.exactCenterY();
                pointer.moveTo(bounds.right,y-tip);
                pointer.lineTo(bounds.right+tip,y);
                pointer.lineTo(bounds.right,y+tip);
                break;
            default:
                break;
        }
        canvas.drawPath(pointer,getPaint());
    }
}
