package io.github.jason840709.quickpic;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.ColorDrawable;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.widget.SeekBar;

class VolumeBar extends SeekBar {
    public VolumeBar(Context context) { this(context, null); }
    public VolumeBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        setClickable(false);
        setFocusable(false);
        ColorDrawable thumb = new ColorDrawable(0);
        int size = Math.round(context.getResources().getDisplayMetrics().density * 48f);
        thumb.setBounds(0, 0, size, size);
        setThumb(thumb);
    }

    @Override public void onDraw(Canvas canvas) {
        canvas.save();
        canvas.rotate(270f);
        canvas.translate(-getHeight(), 0f);
        super.onDraw(canvas);
        canvas.restore();
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(h, w, oldH, oldW);
    }

    @Override public boolean onTouchEvent(MotionEvent input) { return false; }
    @Override public void setProgress(int progress) { super.setProgress(progress); invalidate(); }
}
