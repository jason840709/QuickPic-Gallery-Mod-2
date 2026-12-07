package com.alensw.ui.view;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Region;
import android.os.Build;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.animation.Animation;

@SuppressLint({"Instantiatable"})
/** Picture viewport with gestures, chrome and reader-mode integration. Bitmap ownership and drawing stay in Java. */
public class PictureView extends com.alensw.ui.view.j implements com.alensw.jni.TapPageNavigation.Host {
    private final com.alensw.ui.view.w a;
    private final RectF b;
    private boolean c;
    private int d;
    private final com.alensw.ui.view.y e;

    public PictureView(Context context) {
        this(context, null);
    }

    public PictureView(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        this.b = new RectF();
        this.e = new com.alensw.ui.view.bb(this);
        this.a = new com.alensw.ui.view.w(context, this.e, getHandler());
    }

    private RectF b() {
        Animation animation = getAnimation();
        if (animation instanceof com.alensw.ui.view.bu) {
            RectF rectF = this.b;
            rectF.set(0.0f, 0.0f, this.C, this.D);
            rectF.intersect(this.P);
            rectF.offset(0.0f, this.d);
            if (((com.alensw.ui.view.bu) animation).a(rectF, rectF)) {
                return rectF;
            }
        }
        return null;
    }

    public void a() {
        if (Build.VERSION.SDK_INT >= 16) {
            postInvalidateOnAnimation();
        } else {
            invalidate();
        }
    }

    @Override
    public void a(com.alensw.b.h.j jVar, boolean z) {
        super.a(jVar, z);
        this.c = jVar != null;
        if (this.c) {
            b();
        }
    }

    @Override
    public void draw(Canvas canvas) {
        boolean z = false;
        if (this.c) {
            RectF rectFB = b();
            z = rectFB != null;
            if (z) {
                canvas.save(2);
                canvas.clipRect(rectFB, Region.Op.INTERSECT);
            }
        }
        if (this.d != 0) {
            canvas.translate(0.0f, this.d);
        }
        super.draw(canvas);
        if (this.d != 0) {
            canvas.translate(0.0f, -this.d);
        }
        if (z) {
            canvas.restore();
            a();
        }
    }

    @Override
    public void getFocusedRect(Rect rect) {
        int paddingLeft = getPaddingLeft();
        int i = this.D / 2;
        rect.set(paddingLeft, i - 10, paddingLeft + 20, i + 10);
    }

    @Override
    @TargetApi(14)
    public boolean onGenericMotionEvent(MotionEvent motionEvent) {
        if (Build.VERSION.SDK_INT < 14) {
            return true;
        }
        if ((motionEvent.getSource() & 2) != 0) {
            switch (motionEvent.getAction()) {
                case 8:
                    float axisValue = motionEvent.getAxisValue(9);
                    if (axisValue != 0.0f) {
                        a((Math.signum(axisValue) * this.ae) / 2.0f);
                        return true;
                    }
                    break;
            }
        }
        return super.onGenericMotionEvent(motionEvent);
    }

    @Override
    public boolean onKeyDown(int i, KeyEvent keyEvent) {
        float f = this.ah * 2.0f;
        switch (i) {
            case 19:
                h();
                if (this.P.top < -1.0f && d(0.0f, f)) {
                    return true;
                }
                break;
            case 20:
                h();
                if (this.P.bottom - this.D > 1.0f && d(0.0f, -f)) {
                    return true;
                }
                if (getTransScale() > 1.0f && d(false) < 1.0f) {
                    return true;
                }
                break;
            case 21:
            case 22:
                h();
                if (i != 21) {
                    f = -f;
                }
                if (d(f, 0.0f)) {
                    return true;
                }
                break;
            case 23:
            case 66:
                if (this.K != null && isShown()) {
                    this.K.onSingleTap(this.C / 2, this.D / 2);
                    break;
                }
                break;
            case 92:
            case 93:
                h();
                if (i != 92) {
                    f = -f;
                }
                if (a(f)) {
                    return true;
                }
                break;
        }
        return super.onKeyDown(i, keyEvent);
    }

    @Override
    protected void onSizeChanged(int i, int i2, int i3, int i4) {
        h();
        if (Build.VERSION.SDK_INT < 16) {
            int[] iArr = new int[2];
            getLocationOnScreen(iArr);
            this.d = -iArr[1];
            i2 += iArr[1];
        }
        super.onSizeChanged(i, i2, i3, i4);
    }
    /** Let the active gesture detector handle input before falling back to the parent viewport. */
    @Override
    public boolean onTouchEvent(MotionEvent motionEvent) {
        com.alensw.jni.TapPageNavigation.track(this, motionEvent);
        return this.a.a(motionEvent);
    }

    @Override
    public boolean quickpicTapControlsHit(float f, float f2) {
        Context context = getContext();
        if (!(context instanceof com.alensw.ui.c.cx)) {
            return true;
        }
        int[] location = new int[2];
        getLocationInWindow(location);
        return ((com.alensw.ui.c.cx) context).a(location[0] + f, location[1] + f2);
    }

    @Override
    public boolean quickpicTapReady() {
        return this.K != null;
    }

    @Override
    public boolean quickpicTapToggleControls() {
        Context context = getContext();
        if (!(context instanceof com.alensw.ui.c.cx)) {
            return false;
        }
        ((com.alensw.ui.c.cx) context).v();
        return true;
    }

    @Override
    public void quickpicTapTurn(int i) {
        com.alensw.ui.view.q qVar = this.K;
        if (qVar != null) {
            qVar.turnPage(i);
        }
    }
}
