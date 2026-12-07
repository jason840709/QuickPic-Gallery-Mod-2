package com.alensw.ui.view;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.support.a.a.m;
import android.util.AttributeSet;
import android.widget.ImageView;
import io.quickpic.eink.R;

class HomeButton extends ImageView {
    private int tint;
    private final int padding;
    private final m arrow;
    private boolean isBack, customIcon;

    public HomeButton(Context context) { this(context, null); }
    public HomeButton(Context context, AttributeSet attrs) {
        super(context, attrs);
        padding = getResources().getDimensionPixelSize(R.dimen.button_padding);
        arrow = new m(context);
    }

    public void a(int tint) { this.tint = tint; arrow.a(tint); }

    public void a(boolean back) {
        isBack = back;
        if (!customIcon) {
            arrow.b(back ? 1f : 0f);
            super.setImageDrawable(arrow);
        }
    }

    public void b(boolean checked) {
        if (checked) {
            super.setImageDrawable(com.b.a.b.a(getResources(), R.raw.ic_menu_done, tint));
            super.setPadding(padding, padding, padding, padding);
        } else {
            super.setImageDrawable(arrow);
            super.setPadding(0, 0, 0, 0);
        }
    }

    @Override public void setImageDrawable(Drawable icon) {
        customIcon = icon != null;
        if (icon instanceof m) ((m) icon).a(tint);
        else if (icon == null && arrow != null) {
            arrow.b(isBack ? 1f : 0f);
            icon = arrow;
        }
        super.setImageDrawable(icon);
    }
}
