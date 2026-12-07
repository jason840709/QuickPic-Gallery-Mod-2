package com.alensw.ui.view;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.PaintDrawable;
import android.os.Build;
import android.util.TypedValue;

/** View-side drawing helper in the gallery chrome. Keep placement and Android draw state local to the view. */
public class bn extends com.alensw.ui.view.v {
    private int A;
    private int B;
    private int C;
    private boolean D;
    private String E;
    private final Matrix k;
    private final Paint l;
    private final Paint m;
    private final Rect n;
    private final Rect o;
    private final Bitmap p;
    private final com.alensw.ui.view.bp q;
    private final PaintDrawable r;
    private final int s;
    private final int t;
    private final int u;
    private final int v;
    private final int w;
    private final int x;
    private int y;
    private int z;

    public bn(Context context, com.alensw.ui.view.bp bpVar) {
        super(context, bpVar);
        this.k = new Matrix();
        this.l = new Paint(5);
        this.m = new Paint(5);
        this.n = new Rect();
        this.o = new Rect();
        this.A = 0;
        this.E = "";
        this.q = bpVar;
        Resources resources = context.getResources();
        float f = resources.getDisplayMetrics().density;
        this.s = (int) (f * 3.0f);
        this.t = (int) (24.0f * f);
        this.l.setColor(-7829368);
        this.u = (int) (28.0f * f);
        this.v = (int) (56.0f * f);
        this.p = com.alensw.b.h.b.a(this.u, this.v, Bitmap.Config.ARGB_8888);
        if (this.p != null) {
            Paint paint = new Paint(5);
            paint.setColor(-1);
            paint.setShadowLayer(2.0f * f, f, f, -1610612736);
            Canvas canvas = new Canvas(this.p);
            RectF rectF = new RectF();
            rectF.set(this.u - (18.0f * f), f * 6.0f, this.u - (f * 4.0f), this.v - (6.0f * f));
            canvas.drawRoundRect(rectF, f * 3.0f, f * 3.0f, paint);
            paint.clearShadowLayer();
            float fWidth = rectF.width() / 4.0f;
            float fCenterX = rectF.centerX();
            float fCenterY = rectF.centerY();
            float f2 = fCenterY / 3.0f;
            Path path = new Path();
            path.moveTo(fCenterX - fWidth, fCenterY - f2);
            path.lineTo(fCenterX + fWidth, fCenterY - f2);
            path.lineTo(fCenterX, (fCenterY - f2) - fWidth);
            path.moveTo(fCenterX - fWidth, fCenterY + f2);
            path.lineTo(fCenterX + fWidth, fCenterY + f2);
            path.lineTo(fCenterX, fCenterY + f2 + fWidth);
            paint.setColor(-12303292);
            canvas.drawPath(path, paint);
        }
        this.m.setColor(-1);
        this.m.setTextSize(TypedValue.applyDimension(2, 16.0f, resources.getDisplayMetrics()));
        this.r = new com.alensw.ui.view.bo(this);
        this.r.setCornerRadius(f * 3.0f);
        this.x = (int) (8.0f * f);
        this.w = (int) (180.0f * f);
        this.C = Math.round(this.m.getTextSize() + (this.x * 2));
    }

    static int a(com.alensw.ui.view.bn bnVar) {
        return bnVar.A;
    }

    @Override
    public void a(int i) {
        if (i == 0) {
            this.D = false;
        }
        super.a(i);
    }

    /** Draw the fading scrollbar thumb and optional label in viewport coordinates. */
    public void a(Canvas canvas) {
        int scrollX = this.q.getScrollX();
        int scrollY = this.q.getScrollY();
        canvas.translate(scrollX, scrollY);
        if (this.f == 0) {
            this.l.setAlpha(this.d);
            canvas.drawRect(this.j.left, this.j.top, this.j.right, this.j.bottom, this.l);
        } else {
            int offsetX = 0;
            int offsetY = 0;
            if (this.b == 1) {
                if (this.A == 1) {
                    offsetY = (this.c - this.d) * this.j.height() / this.c;
                } else if (this.A == 2) {
                    offsetX = (this.c - this.d) * this.j.width() / this.c;
                }
            }
            if (this.D && this.E.length() > 0) {
                this.o.offset(offsetX, offsetY);
                this.r.setBounds(this.o);
                this.r.getPaint().setAlpha(this.d);
                this.r.draw(canvas);
                this.m.setAlpha(this.d);
                canvas.save(2);
                canvas.clipRect(this.o.left, this.o.top, this.o.right - this.x, this.o.bottom);
                canvas.drawText(this.E, this.o.left + this.x,
                        (this.o.bottom - this.x) - this.m.descent() / 2.0f, this.m);
                canvas.restore();
            }
            if (this.p != null) {
                int left = offsetX + this.j.left;
                int top = offsetY + this.j.top;
                this.k.postTranslate(left, top);
                canvas.save(1);
                canvas.concat(this.k);
                this.l.setAlpha(this.d);
                canvas.drawBitmap(this.p, 0.0f, 0.0f, this.l);
                canvas.restore();
                this.k.postTranslate(-left, -top);
            }
        }
        canvas.translate(-scrollX, -scrollY);
    }

    @Override
    protected boolean a(int i, int i2) {
        boolean zA = super.a(i, i2);
        this.D = zA;
        if (this.D) {
            d();
        }
        return zA;
    }

    @Override
    protected void b() {
        this.n.set(this.j);
        this.n.union(this.o);
        this.n.offset(this.a.getScrollX(), this.a.getScrollY());
        if (Build.VERSION.SDK_INT >= 16) {
            this.a.postInvalidateOnAnimation(this.n.left, this.n.top, this.n.right, this.n.bottom);
        } else {
            this.a.invalidate(this.n);
        }
    }

    public void c(boolean z) {
        int clientHeight;
        int scrollRangeY;
        int iMax = 0;
        int scrollMode = this.q.getScrollMode();
        if (this.A != scrollMode) {
            this.A = scrollMode;
            this.k.reset();
            if (this.A == 1) {
                this.y = this.v;
                this.z = this.u;
                this.k.preTranslate((-this.u) / 2.0f, (-this.v) / 2.0f);
                this.k.postRotate(90.0f);
                this.k.postTranslate(this.y / 2.0f, this.z / 2.0f);
                this.k.postScale(-1.0f, 1.0f, this.y / 2.0f, this.z / 2.0f);
            } else {
                this.y = this.u;
                this.z = this.v;
            }
        }
        if (this.A == 1) {
            this.f = 1;
            clientHeight = this.q.getClientWidth();
            scrollRangeY = this.q.getScrollRangeX();
        } else if (this.A != 2) {
            this.f = 0;
            a(false);
            return;
        } else {
            this.f = 2;
            clientHeight = this.q.getClientHeight();
            scrollRangeY = this.q.getScrollRangeY();
        }
        if (clientHeight < 0 || scrollRangeY < clientHeight * 3) {
            this.f = 0;
            z = false;
        }
        this.c = z ? 255 : 128;
        if (this.b != 4) {
            if (this.A == 1) {
                int clientWidth = this.q.getClientWidth();
                float fMax = Math.max(0.0f, Math.min(1.0f, this.q.getScrollPosX()));
                int iMax2 = z ? this.y : clientWidth > 0 ? (int) Math.max(((float) clientWidth / (this.q.getScrollRangeX() + clientWidth)) * clientWidth, this.t) : 0;
                this.j.left = ((int) ((clientWidth - iMax2) * fMax)) + this.q.getPaddingLeft();
                this.j.right = iMax2 + this.j.left;
                this.j.bottom = (this.q.getHeight() - this.q.getPaddingBottom()) - (this.s / 2);
                this.j.top = this.j.bottom - (z ? this.z : this.s);
            } else if (this.A == 2) {
                int clientHeight2 = this.q.getClientHeight();
                float fMax2 = Math.max(0.0f, Math.min(1.0f, this.q.getScrollPosY()));
                if (z) {
                    iMax = this.z;
                } else if (clientHeight2 > 0) {
                    iMax = (int) Math.max(((float) clientHeight2 / (this.q.getScrollRangeY() + clientHeight2)) * clientHeight2, this.t);
                }
                this.j.top = ((int) ((clientHeight2 - iMax) * fMax2)) + this.q.getPaddingTop();
                this.j.bottom = iMax + this.j.top;
                this.j.right = (this.q.getWidth() - this.q.getPaddingRight()) - (this.s / 2);
                this.j.left = this.j.right - (z ? this.y : this.s);
            }
            a(true);
            this.q.removeCallbacks(this.e);
            this.q.postDelayed(this.e, 1000L);
        }
    }

    protected void d() {
        if (this.A == 1) {
            int i = ((this.j.left + this.j.right) - this.B) / 2;
            int i2 = this.B + i;
            int iHeight = this.j.top - this.j.height();
            this.o.set(i, iHeight - this.C, i2, iHeight);
        } else if (this.A == 2) {
            int iWidth = this.j.left - this.j.width();
            int i3 = iWidth - this.B;
            int i4 = ((this.j.top + this.j.bottom) - this.C) / 2;
            this.o.set(i3, i4, iWidth, this.C + i4);
        }
        if (this.A == 1) {
            int paddingLeft = this.q.getPaddingLeft();
            int width = this.q.getWidth() - this.q.getPaddingRight();
            if (this.o.left < paddingLeft) {
                this.o.offset(paddingLeft - this.o.left, 0);
            } else if (this.o.right > width) {
                this.o.offset(width - this.o.right, 0);
            }
        }
    }

    @Override
    protected void e(int i, int i2) {
        char cCharAt;
        float f = (float) i / i2;
        if (this.A == 1) {
            this.q.setScrollPosX(f);
        } else if (this.A == 2) {
            this.q.setScrollPosY(f);
        }
        String strE = this.q.e();
        if (strE != null && strE.length() == 1 && (cCharAt = strE.charAt(0)) >= 'a' && cCharAt <= 'z') {
            strE = Character.toString((char) (cCharAt - ' '));
        }
        if (!this.E.equals(strE)) {
            if (strE == null) {
                strE = "";
            }
            this.E = strE;
            this.B = Math.min(Math.round(this.m.measureText(this.E) + (this.x * 2)), this.w);
        }
        if (this.D) {
            d();
        }
    }

    public void f(int i, int i2) {
        this.m.setColor(i);
        this.r.getPaint().setColor(i2);
    }
}
