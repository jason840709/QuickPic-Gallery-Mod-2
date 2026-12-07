package com.alensw.ui.view;

import android.content.Context;
import android.graphics.PointF;
import android.os.Handler;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.ViewConfiguration;

/** Gesture state machine for tap, drag, pinch and fling. Pointer coordinates and Android motion dispatch stay in Java. */
public class w {
    private boolean b;
    private boolean c;
    private boolean d;
    private boolean e;
    private float f;
    private float g;
    private float h;
    private float i;
    private float j;
    private float k;
    private float l;
    private float m;
    private float n;
    private MotionEvent o;
    private MotionEvent p;
    private VelocityTracker q;
    private final int r;
    private final int s;
    private final int t;
    private final float u;
    private final float v;
    private final float w;
    private final float x;
    private final Handler y;
    private final com.alensw.ui.view.y z;
    private int a = 0;
    private final PointF A = new PointF();
    private final PointF B = new PointF();
    private final PointF C = new PointF();
    private final PointF D = new PointF();
    private boolean E = false;
    private final Runnable F = new com.alensw.ui.view.x(this);

    public w(Context context, com.alensw.ui.view.y yVar, Handler handler) {
        this.z = yVar;
        this.y = handler == null ? new Handler() : handler;
        ViewConfiguration viewConfiguration = ViewConfiguration.get(context);
        float scaledTouchSlop = viewConfiguration.getScaledTouchSlop();
        this.v = scaledTouchSlop;
        this.u = scaledTouchSlop;
        this.w = viewConfiguration.getScaledDoubleTapSlop();
        this.r = viewConfiguration.getScaledMaximumFlingVelocity();
        this.s = viewConfiguration.getScaledMinimumFlingVelocity();
        this.t = ViewConfiguration.getDoubleTapTimeout();
        this.x = context.getResources().getDisplayMetrics().density * 2.0f;
    }

    private float a(float f) {
        this.k = Math.abs(f) + this.v;
        if (this.k <= this.v || this.l <= 0.0f) {
            return 1.0f;
        }
        boolean z = this.k >= this.l;
        float fAbs = Math.abs(1.0f - (this.k / this.l)) * this.j;
        return z ? 1.0f + fAbs : 1.0f - fAbs;
    }

    public static float a(float f, float f2, float f3, float f4) {
        return (float) Math.hypot(f3 - f, f4 - f2);
    }

    private boolean a(MotionEvent motionEvent, MotionEvent motionEvent2, MotionEvent motionEvent3) {
        return this.d && motionEvent3.getEventTime() - motionEvent2.getEventTime() <= ((long) this.t) && a(motionEvent.getX(), motionEvent.getY(), motionEvent3.getX(), motionEvent3.getY()) < this.w;
    }

    static boolean a(com.alensw.ui.view.w wVar) {
        return wVar.c;
    }

    static boolean a(com.alensw.ui.view.w wVar, boolean z) {
        wVar.E = z;
        return z;
    }

    public static float b(float f, float f2, float f3, float f4) {
        return (float) Math.toDegrees(Math.atan2(f4 - f2, f3 - f));
    }

    static int b(com.alensw.ui.view.w wVar) {
        return wVar.a;
    }

    private void b(MotionEvent motionEvent) {
        this.f = motionEvent.getX(0);
        this.g = motionEvent.getY(0);
        this.h = motionEvent.getX(1);
        this.i = motionEvent.getY(1);
        this.C.set((this.f + this.h) / 2.0f, (this.g + this.i) / 2.0f);
        this.k = a(this.f, this.g, this.h, this.i);
        this.m = b(this.f, this.g, this.h, this.i);
    }

    static PointF c(com.alensw.ui.view.w wVar) {
        return wVar.A;
    }

    private boolean c(float f, float f2, float f3, float f4) {
        return (this.f - f) * (this.h - f3) > 0.0f && (this.g - f2) * (this.i - f4) > 0.0f;
    }

    static com.alensw.ui.view.y d(com.alensw.ui.view.w wVar) {
        return wVar.z;
    }

    public boolean a(MotionEvent motionEvent) {
        int action = motionEvent.getAction() & 255;
        float x = motionEvent.getX();
        float y = motionEvent.getY();
        if (this.q == null) {
            this.q = VelocityTracker.obtain();
        }
        this.q.addMovement(motionEvent);
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                boolean z = this.E;
                if (this.E) {
                    this.y.removeCallbacks(this.F);
                    this.E = false;
                }
                if (!z || this.o == null || this.p == null || !a(this.o, this.p, motionEvent)) {
                    this.y.postDelayed(this.F, this.t);
                    this.E = true;
                } else {
                    this.b = true;
                }
                this.c = true;
                this.d = true;
                this.a = 1;
                this.A.set(x, y);
                if (this.o != null) {
                    this.o.recycle();
                }
                this.o = MotionEvent.obtain(motionEvent);
                this.z.a(this.A.x, this.A.y);
                return true;
            case MotionEvent.ACTION_UP:
                if (this.a == 1 && !this.b) {
                    com.alensw.ui.view.y yVar = this.z;
                    if (yVar instanceof com.alensw.ui.view.bb) {
                        com.alensw.ui.view.PictureView pictureView = ((com.alensw.ui.view.bb) yVar).a;
                        if (com.alensw.jni.TapPageNavigation.onTapRelease(pictureView, pictureView, motionEvent)) {
                            this.y.removeCallbacks(this.F);
                            this.E = false;
                            this.a = 0;
                        }
                    }
                }
                this.c = false;
                if (this.a == 3) {
                    this.z.f(this.C.x, this.C.y);
                } else if (this.a == 2) {
                    VelocityTracker velocityTracker = this.q;
                    velocityTracker.computeCurrentVelocity(1000, this.r);
                    float xVelocity = velocityTracker.getXVelocity();
                    float yVelocity = velocityTracker.getYVelocity();
                    if (Math.max(Math.abs(xVelocity), Math.abs(yVelocity)) > this.s) {
                        this.z.e(xVelocity, yVelocity);
                    } else {
                        this.z.a();
                    }
                } else if (this.b) {
                    this.z.c(this.A.x, this.A.y);
                }
                if (this.p != null) {
                    this.p.recycle();
                }
                this.p = MotionEvent.obtain(motionEvent);
                // UP records the release, then shares tracker teardown with CANCEL.
            case MotionEvent.ACTION_CANCEL:
                if (this.q != null) {
                    this.q.recycle();
                    this.q = null;
                }
                if (action == MotionEvent.ACTION_CANCEL) {
                    this.a = 0;
                }
                this.c = false;
                this.b = false;
                this.e = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                if (this.a == 4) {
                    float f = this.f;
                    float f2 = this.g;
                    float f3 = this.h;
                    float f4 = this.i;
                    if (motionEvent.getPointerCount() > 1) {
                        b(motionEvent);
                    }
                    if (c(f, f2, f3, f4)) {
                        this.z.d(this.C.x - this.D.x, this.C.y - this.D.y);
                        this.e = false;
                    } else {
                        float fAbs = Math.abs(this.k - this.l);
                        if (this.l > 0.0f && this.l != this.k && this.z.a(this.k / this.l, this.C.x, this.C.y)) {
                            this.l = this.k;
                        }
                        if (!this.e) {
                            if (fAbs > this.x) {
                                this.n = this.m;
                            } else if (Math.abs(this.m - this.n) > 3.0f) {
                                this.e = true;
                                this.n = this.m;
                            }
                        }
                        if (this.e && this.n != this.m && this.z.b(this.m - this.n, this.C.x, this.C.y)) {
                            this.n = this.m;
                        }
                    }
                    this.D.set(this.C.x, this.C.y);
                } else if (this.a == 3) {
                    if (this.z.a(a(y), this.C.x, this.C.y)) {
                        this.l = this.k;
                    }
                } else if (this.a == 2) {
                    this.z.d(x - this.B.x, y - this.B.y);
                    this.B.set(x, y);
                } else if (this.a == 1) {
                    float f5 = x - this.A.x;
                    float f6 = y - this.A.y;
                    if (this.b) {
                        this.C.set(this.A);
                        a(y);
                        if (Math.abs(f6) > this.v) {
                            this.a = 3;
                            this.l = this.k;
                            this.j = (float) Math.sqrt((Math.abs(this.A.y) + this.v) / (this.v * 2.0f));
                        }
                    } else if (Math.max(Math.abs(f5), Math.abs(f6)) > this.u) {
                        this.a = 2;
                        this.d = false;
                        this.B.set(x, y);
                    }
                }
                return true;
            case MotionEvent.ACTION_OUTSIDE:
            default:
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
                if (motionEvent.getPointerCount() > 1) {
                    b(motionEvent);
                }
                if (this.k > this.v) {
                    this.a = 4;
                    this.D.set(this.C.x, this.C.y);
                    this.l = this.k;
                    this.n = this.m;
                }
                this.b = false;
                return true;
            case MotionEvent.ACTION_POINTER_UP:
                if (this.a == 4) {
                    this.z.f(this.C.x, this.C.y);
                    this.a = 0;
                    this.l = 0.0f;
                    this.e = false;
                }
                return true;
        }
    }
}
