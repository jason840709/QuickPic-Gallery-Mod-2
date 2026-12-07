package com.alensw.ui.view;

import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

/** Gallery layout and touch container. Coordinates top and bottom bars with the active content viewport. */
public class bp extends View {
    public static final int[] f = new int[0];
    public static final int[] g = {16842910, 16842919};
    private final Drawable.Callback a;
    private boolean b;
    private final Runnable c;
    private boolean d;
    private final GestureDetector.OnGestureListener e;
    protected boolean h;
    protected int i;
    protected int j;
    protected com.alensw.ui.view.au k;
    protected final int l;
    protected final Drawable m;
    protected final RippleDrawable n;
    protected final com.alensw.ui.view.bn o;
    protected final android.support.v4.widget.k p;
    protected final GestureDetector q;

    public bp(Context context) {
        this(context, null);
    }

    @TargetApi(9)
    public bp(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        this.a = new com.alensw.ui.view.bq(this);
        this.c = new com.alensw.ui.view.br(this);
        this.e = new com.alensw.ui.view.bs(this);
        this.l = ViewConfiguration.getPressedStateDuration();
        this.m = com.alensw.b.l.b.e(context);
        this.m.setCallback(this.a);
        this.n = (Build.VERSION.SDK_INT < 21 || !(this.m instanceof RippleDrawable)) ? null : (RippleDrawable) this.m;
        this.q = new GestureDetector(context, this.e);
        this.o = new com.alensw.ui.view.bn(context, this);
        this.p = new android.support.v4.widget.k(context);
        if (this.p.a()) {
            try {
                this.k = new com.alensw.ui.view.au(this);
            } catch (Throwable th) {
            }
            ViewConfiguration viewConfiguration = ViewConfiguration.get(context);
            this.i = viewConfiguration.getScaledOverscrollDistance();
            this.j = viewConfiguration.getScaledOverflingDistance();
        }
    }

    public void a(Canvas canvas, RectF rectF) {
        canvas.save(2);
        canvas.clipRect(rectF);
        this.m.setBounds((int) rectF.left, (int) rectF.top, (int) rectF.right, (int) rectF.bottom);
        this.m.draw(canvas);
        canvas.restore();
    }

    public void a(MotionEvent motionEvent) {
    }

    public void a(MotionEvent motionEvent, MotionEvent motionEvent2, float f2, float f3) {
    }

    public void a(Runnable runnable) {
        if (Build.VERSION.SDK_INT >= 16) {
            postOnAnimation(runnable);
        } else {
            postDelayed(runnable, 16L);
        }
    }

    public void a(boolean z) {
        removeCallbacks(this.c);
        if (!z) {
            postDelayed(this.c, this.l);
        } else if (this.m.isStateful()) {
            this.m.setState(g);
        }
    }

    @TargetApi(9)
    public boolean a(int i, int i2, int i3, int i4, int i5, int i6, boolean z) {
        boolean z2;
        boolean z3;
        int scrollRangeX = getScrollRangeX();
        int scrollRangeY = getScrollRangeY();
        if (this.p.a()) {
            if (this.k != null) {
                this.k.a(i, i2);
            }
            boolean zOverScrollBy = super.overScrollBy(i, i2, i3, i4, scrollRangeX, scrollRangeY, i5, i6, z);
            if (this.k == null || !this.k.a()) {
                return zOverScrollBy;
            }
            g();
            return zOverScrollBy;
        }
        int i7 = i3 + i;
        int i8 = i4 + i2;
        if (i7 < 0) {
            scrollRangeX = 0;
            z2 = true;
        } else if (i7 > scrollRangeX) {
            z2 = true;
        } else {
            scrollRangeX = i7;
            z2 = false;
        }
        if (i8 < 0) {
            scrollRangeY = 0;
            z3 = true;
        } else if (i8 > scrollRangeY) {
            z3 = true;
        } else {
            scrollRangeY = i8;
            z3 = false;
        }
        onOverScrolled(scrollRangeX, scrollRangeY, z2, z3);
        return z2 || z3;
    }

    public void b(MotionEvent motionEvent) {
    }

    public void b(MotionEvent motionEvent, MotionEvent motionEvent2, float f2, float f3) {
    }

    public void c(float f2, float f3) {
    }

    public void c(MotionEvent motionEvent) {
    }

    @Override
    public void computeScroll() {
        boolean z;
        int i = 0;
        if (this.p.b()) {
            int scrollX = getScrollX();
            int scrollY = getScrollY();
            int iC = this.p.c();
            int iD = this.p.d();
            if (scrollX != iC || scrollY != iD) {
                a(iC - scrollX, iD - scrollY, scrollX, scrollY, this.j, this.j, false);
            }
            if (this.k != null) {
                this.k.b(iC, iD, scrollX, scrollY, getScrollRangeX(), getScrollRangeY());
            }
            g();
            this.b = false;
            return;
        }
        if (this.b) {
            return;
        }
        int scrollRangeX = getScrollRangeX();
        int scrollRangeY = getScrollRangeY();
        int scrollX2 = getScrollX();
        int scrollY2 = getScrollY();
        if (scrollX2 < 0) {
            z = true;
            scrollX2 = 0;
        } else if (scrollX2 > scrollRangeX) {
            scrollX2 = scrollRangeX;
            z = true;
        } else {
            z = false;
        }
        if (scrollY2 < 0) {
            z = true;
        } else if (scrollY2 > scrollRangeY) {
            z = true;
            i = scrollRangeY;
        } else {
            i = scrollY2;
        }
        if (z) {
            scrollTo(scrollX2, i);
            this.b = true;
        }
    }

    public void d(MotionEvent motionEvent) {
    }

    @Override
    public void draw(Canvas canvas) {
        super.draw(canvas);
        if (this.k != null && this.k.a(canvas)) {
            g();
        }
        if (this.o.a()) {
            this.o.a(canvas);
        }
    }

    public String e() {
        return null;
    }

    public final boolean f() {
        return !this.p.f() || this.o.c();
    }

    public void g() {
        if (Build.VERSION.SDK_INT >= 16) {
            postInvalidateOnAnimation();
        } else {
            invalidate();
        }
    }

    public int getClientHeight() {
        return (getHeight() - getPaddingTop()) - getPaddingBottom();
    }

    public int getClientWidth() {
        return (getWidth() - getPaddingLeft()) - getPaddingRight();
    }

    public int getScrollMode() {
        int i = getScrollRangeX() > 0 ? 1 : 0;
        return getScrollRangeY() > 0 ? i | 2 : i;
    }

    public float getScrollPosX() {
        int scrollRangeX = getScrollRangeX();
        if (scrollRangeX > 0) {
            return (float) getScrollX() / scrollRangeX;
        }
        return 0.0f;
    }

    public float getScrollPosY() {
        int scrollRangeY = getScrollRangeY();
        if (scrollRangeY > 0) {
            return (float) getScrollY() / scrollRangeY;
        }
        return 0.0f;
    }

    public int getScrollRangeX() {
        return computeHorizontalScrollRange() - getClientWidth();
    }

    public int getScrollRangeY() {
        return computeVerticalScrollRange() - getClientHeight();
    }

    public void h() {
        if (Build.VERSION.SDK_INT >= 16) {
            postInvalidateOnAnimation();
        } else {
            postInvalidate();
        }
    }

    @Override
    @TargetApi(14)
    public boolean onGenericMotionEvent(MotionEvent motionEvent) {
        float axisValue;
        float f2;
        if (Build.VERSION.SDK_INT < 14) {
            return true;
        }
        if ((motionEvent.getSource() & 2) != 0) {
            switch (motionEvent.getAction()) {
                case 8:
                    if (!isPressed()) {
                        if ((motionEvent.getMetaState() & 1) != 0) {
                            axisValue = motionEvent.getAxisValue(9);
                            f2 = 0.0f;
                        } else {
                            axisValue = motionEvent.getAxisValue(10);
                            f2 = -motionEvent.getAxisValue(9);
                        }
                        if (axisValue != 0.0f || f2 != 0.0f) {
                            c(axisValue, f2);
                            return true;
                        }
                    }
                    break;
            }
        }
        return super.onGenericMotionEvent(motionEvent);
    }

    @Override
    protected void onOverScrolled(int i, int i2, boolean z, boolean z2) {
        int scrollRangeX = getScrollRangeX();
        int scrollRangeY = getScrollRangeY();
        int scrollX = getScrollX();
        int scrollY = getScrollY();
        super.scrollTo(i, i2);
        if (this.k != null) {
            this.k.a(i, i2, scrollX, scrollY, scrollRangeX, scrollRangeY);
        }
        if (this.p.f()) {
            return;
        }
        if (z || z2) {
            this.p.a(i, i2, 0, scrollRangeX, 0, scrollRangeY);
        }
    }

    @Override
    protected void onScrollChanged(int i, int i2, int i3, int i4) {
        if (i == i3 && i2 == i4) {
            return;
        }
        this.o.c(this.h);
    }

    @Override
    protected void onSizeChanged(int i, int i2, int i3, int i4) {
        if (i <= 0 || i2 <= 0) {
            return;
        }
        this.o.c(this.h);
    }
    /** Dispatch touch coordinates to the appropriate region of the shared gallery layout. */
    @Override
    public boolean onTouchEvent(MotionEvent motionEvent) {
        if (this.o.a(motionEvent)) {
            if (this.p.f()) {
                return true;
            }
            this.p.a(true);
            return true;
        }
        switch (motionEvent.getAction()) {
            case 0:
                this.d = true;
                if (this.n != null) {
                    this.n.setHotspot(motionEvent.getX() + getScrollX(), motionEvent.getY() + getScrollY());
                    g();
                    break;
                }
                break;
            case 1:
            case 3:
                if (this.d) {
                    a(true);
                    this.d = false;
                }
                a(false);
                if (this.k != null) {
                    this.k.b();
                }
                if (this.p.a(getScrollX(), getScrollY(), 0, getScrollRangeX(), 0, getScrollRangeY())) {
                    g();
                    break;
                }
                break;
            case 2:
                this.d = false;
                if (this.k != null) {
                    this.k.a(motionEvent.getX(), motionEvent.getY());
                }
                if (this.n != null) {
                    this.n.setHotspot(motionEvent.getX() + getScrollX(), motionEvent.getY() + getScrollY());
                    g();
                    break;
                }
                break;
        }
        return this.q.onTouchEvent(motionEvent);
    }

    public void setFastScrollEnabled(boolean z) {
        this.h = z;
    }

    public void setScrollPosX(float f2) {
        int scrollRangeX = getScrollRangeX();
        if (scrollRangeX > 0) {
            scrollTo(Math.round(scrollRangeX * Math.max(0.0f, Math.min(1.0f, f2))), 0);
        }
    }

    public void setScrollPosY(float f2) {
        int scrollRangeY = getScrollRangeY();
        if (scrollRangeY > 0) {
            scrollTo(0, Math.round(scrollRangeY * Math.max(0.0f, Math.min(1.0f, f2))));
        }
    }
}
