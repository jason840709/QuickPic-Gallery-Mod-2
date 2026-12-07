package com.alensw.ui.view;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.LinearLayout;
import io.quickpic.eink.R;

class ActionLayout extends LinearLayout {
    private final int buttonPadding;

    public ActionLayout(Context context) { this(context, null); }
    public ActionLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        buttonPadding = getResources().getDimensionPixelSize(R.dimen.button_padding);
    }

    @Override public void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        int width = right - left, height = bottom - top;
        if (width <= 0 || height <= 0 || getLayoutParams().width != LayoutParams.MATCH_PARENT) return;
        int buttons = 0, used = 0, count = getChildCount();
        for (int i = 0; i < count; i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE) continue;
            buttons++;
            used += child.getWidth();
        }
        if (buttons == 0) return;
        int free = width - used;
        int padding = Math.max(Math.min(free / buttons, buttonPadding), 0);
        int spacing = (free - padding * buttons) / Math.max(1, buttons - 1);
        int cursor = buttons == 1 ? free / 2 : 0;
        for (int i = 0; i < count; i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE) continue;
            int w = child.getWidth() + padding;
            if (i == count - 1) child.layout(width - w, 0, width, height);
            else { child.layout(cursor, 0, cursor + w, height); cursor += w + spacing; }
        }
    }
}
