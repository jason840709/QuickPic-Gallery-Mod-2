package com.alensw.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.view.ViewGroup;
import android.widget.TextView;

public class TitleView extends TextView {
    private boolean triangle;
    private int side;
    private Path indicator;

    public TitleView(Context context) { this(context, null); }
    public TitleView(Context context, AttributeSet attrs) { super(context, attrs); }

    public void a(boolean show) {
        triangle = show;
        if (show) side = (int) (getResources().getDisplayMetrics().density * 12f);
        requestLayout();
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!triangle) return;
        if (indicator == null) indicator = new Path(); else indicator.rewind();
        int x = getWidth() - getPaddingRight(), y = getHeight() - getPaddingBottom();
        indicator.moveTo(x, y);
        indicator.lineTo(x - side, y);
        indicator.lineTo(x, y - side);
        indicator.close();
        TextPaint paint = getPaint();
        int alpha = paint.getAlpha();
        paint.setAlpha(192);
        canvas.drawPath(indicator, paint);
        paint.setAlpha(alpha);
    }

    @Override protected void onMeasure(int w, int h) {
        super.onMeasure(w, h);
        ViewGroup.LayoutParams layout = getLayoutParams();
        if (triangle && layout != null && layout.width == ViewGroup.LayoutParams.WRAP_CONTENT)
            setMeasuredDimension(getMeasuredWidth() + side, getMeasuredHeight());
    }
}
