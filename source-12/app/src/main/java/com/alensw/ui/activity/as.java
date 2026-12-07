package com.alensw.ui.activity;

import android.content.Context;
import android.graphics.Rect;
import com.alensw.ui.view.ContainerLayout;

class as extends ContainerLayout {
    final ao a;
    private final Rect c;
    private final Rect d;

    as(ao aoVar, Context context) {
        super(context);
        this.a = aoVar;
        this.c = new Rect();
        this.d = new Rect();
    }

    @Override
    protected boolean fitSystemWindows(Rect rect) {
        if (!this.c.equals(rect)) {
            this.c.set(rect);
            this.a.a(rect, this.d);
            setPadding(this.d.left, this.d.top, this.d.right, this.d.bottom);
        }
        return super.fitSystemWindows(rect);
    }

    @Override
    protected void onSizeChanged(int i, int i2, int i3, int i4) {
        super.onSizeChanged(i, i2, i3, i4);
        this.a.a(this.c, this.d);
        setPadding(this.d.left, this.d.top, this.d.right, this.d.bottom);
    }
}
