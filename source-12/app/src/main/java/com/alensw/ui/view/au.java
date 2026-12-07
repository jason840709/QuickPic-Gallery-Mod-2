package com.alensw.ui.view;

import android.content.Context;
import android.graphics.Canvas;

public class au {
    private final com.alensw.ui.view.bp a;
    private final android.support.v4.widget.j b;
    private final android.support.v4.widget.j c;
    private final android.support.v4.widget.j d;
    private final android.support.v4.widget.j e;
    private float f;
    private float g;
    private int h;
    private int i;

    public au(com.alensw.ui.view.bp bpVar) {
        Context context = bpVar.getContext();
        this.a = bpVar;
        this.b = new android.support.v4.widget.j(context);
        this.c = new android.support.v4.widget.j(context);
        this.d = new android.support.v4.widget.j(context);
        this.e = new android.support.v4.widget.j(context);
    }

    public void a(float f, float f2) {
        this.f = f;
        this.g = f2;
    }

    public void a(int i, int i2) {
        this.h = i;
        this.i = i2;
    }

    public void a(int i, int i2, int i3, int i4, int i5, int i6) {
        if (i == i3 && i2 == i4) {
            if (i5 > 0) {
                int i7 = this.h + i3;
                if (i7 < 0) {
                    this.d.a((float) this.h / this.a.getWidth(), this.g / this.a.getHeight());
                    if (!this.e.a()) {
                        this.e.b();
                    }
                } else if (i7 > i5) {
                    this.e.a((float) this.h / this.a.getWidth(), 1.0f - (this.g / this.a.getHeight()));
                    if (!this.d.a()) {
                        this.d.b();
                    }
                }
                this.h = 0;
            }
            if (i6 > 0) {
                int i8 = this.i + i4;
                if (i8 < 0) {
                    this.b.a((float) this.i / this.a.getHeight(), this.f / this.a.getWidth());
                    if (!this.c.a()) {
                        this.c.b();
                    }
                } else if (i8 > i6) {
                    this.c.a((float) this.i / this.a.getHeight(), 1.0f - (this.f / this.a.getWidth()));
                    if (!this.b.a()) {
                        this.b.b();
                    }
                }
                this.i = 0;
            }
        }
    }

    public boolean a() {
        return (this.b.a() && this.c.a() && this.d.a() && this.e.a()) ? false : true;
    }

    public boolean a(Canvas canvas) {
        boolean zA;
        int scrollX = this.a.getScrollX();
        int scrollY = this.a.getScrollY();
        int width = this.a.getWidth();
        int height = this.a.getHeight();
        if (this.b.a()) {
            zA = false;
        } else {
            int iSave = canvas.save();
            canvas.translate(scrollX, this.a.getPaddingTop() + Math.min(0, scrollY));
            this.b.a(width, height);
            zA = this.b.a(canvas) | false;
            canvas.restoreToCount(iSave);
        }
        if (!this.c.a()) {
            int iSave2 = canvas.save();
            canvas.translate((-width) + scrollX, (Math.max(this.a.getScrollRangeY(), scrollY) + height) - this.a.getPaddingBottom());
            canvas.rotate(180.0f, width, 0.0f);
            this.c.a(width, height);
            zA |= this.c.a(canvas);
            canvas.restoreToCount(iSave2);
        }
        if (!this.d.a()) {
            int iSave3 = canvas.save();
            canvas.rotate(270.0f);
            canvas.translate((-height) - scrollY, Math.min(0, scrollX) + this.a.getPaddingLeft());
            this.d.a(height, width);
            zA |= this.d.a(canvas);
            canvas.restoreToCount(iSave3);
        }
        if (this.e.a()) {
            return zA;
        }
        int iSave4 = canvas.save();
        canvas.rotate(90.0f);
        canvas.translate(scrollY, -((Math.max(this.a.getScrollRangeX(), scrollX) + width) - this.a.getPaddingRight()));
        this.e.a(height, width);
        boolean zA2 = zA | this.e.a(canvas);
        canvas.restoreToCount(iSave4);
        return zA2;
    }

    public void b() {
        this.b.b();
        this.c.b();
        this.d.b();
        this.e.b();
    }

    public void b(int i, int i2, int i3, int i4, int i5, int i6) {
        if (i6 > 0) {
            if (i2 < 0 && i4 >= 0) {
                this.b.a((int) this.a.p.e());
                if (!this.c.a()) {
                    this.c.b();
                }
            } else if (i2 > i6 && i4 <= i6) {
                this.c.a((int) this.a.p.e());
                if (!this.b.a()) {
                    this.b.b();
                }
            }
        }
        if (i5 > 0) {
            if (i < 0 && i3 >= 0) {
                this.d.a((int) this.a.p.e());
                if (this.e.a()) {
                    return;
                }
                this.e.b();
                return;
            }
            if (i <= i5 || i3 > i5) {
                return;
            }
            this.e.a((int) this.a.p.e());
            if (this.d.a()) {
                return;
            }
            this.d.b();
        }
    }
}
