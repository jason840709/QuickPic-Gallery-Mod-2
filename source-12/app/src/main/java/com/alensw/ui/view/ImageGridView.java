package com.alensw.ui.view;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Region;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.OvalShape;
import android.os.Build;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.Animation;

@SuppressLint({"Instantiatable"})
/** Canvas-backed thumbnail grid. Layout, hit testing, range selection and scrolling share layout state; keep draw and input free of new JNI or locks. */
public class ImageGridView extends com.alensw.ui.view.bp {
    public static final boolean a;
    private int A;
    private int B;
    private int C;
    private int D;
    private int E;
    private int F;
    private int G;
    private int H;
    private int I;
    private int J;
    private int K;
    private int L;
    private int M;
    private int N;
    private int O;
    private int P;
    private int Q;
    private int R;
    private float S;
    private float T;
    private float U;
    private final float V;
    private final float W;
    private float aA;
    private float aB;
    private final Runnable aC;
    private final float aa;
    private final float ab;
    private final Runnable ac;
    private final View.OnClickListener ad;
    private final View.OnLongClickListener ae;
    private Runnable af;
    private float ag;
    private RectF ah;
    private long ai;
    private long aj;
    private int ak;
    private int al;
    private float am;
    private final RectF an;
    private final Rect ao;
    private final RectF ap;
    private final RectF aq;
    private final Paint ar;
    private float as;
    private final Rect at;
    private final RectF au;
    private int av;
    private int aw;
    private int ax;
    private int ay;
    private float az;
    public boolean b;
    public boolean c;
    public boolean d;
    public int e;
    private com.alensw.ui.view.aj r;
    private Bitmap s;
    private String t;
    private StaticLayout u;
    private com.alensw.ui.view.ak[] v;
    private final RectF w;
    private final Paint x;
    private final TextPaint y;
    private int z;

    static {
        a = Build.VERSION.SDK_INT >= 11;
    }

    public ImageGridView(Context context) {
        this(context, null);
    }

    public ImageGridView(Context context, AttributeSet attributeSet) throws Resources.NotFoundException {
        super(context, attributeSet);
        this.b = Build.VERSION.SDK_INT >= 16;
        this.e = 0;
        this.v = new com.alensw.ui.view.ak[8];
        this.w = new RectF();
        this.x = new Paint();
        this.y = new TextPaint(129);
        this.G = -1;
        this.H = -1;
        this.I = Integer.MAX_VALUE;
        this.J = Integer.MIN_VALUE;
        this.S = 100.0f;
        this.T = 100.0f;
        this.ac = new com.alensw.ui.view.ab(this);
        this.ad = new com.alensw.ui.view.ac(this);
        this.ae = new com.alensw.ui.view.ad(this);
        this.af = new com.alensw.ui.view.ae(this);
        this.an = new RectF();
        this.ao = new Rect();
        this.ap = new RectF();
        this.aq = new RectF();
        this.ar = new Paint(5);
        this.as = 0.0f;
        this.at = new Rect();
        this.au = new RectF();
        this.av = -1;
        this.aw = -1;
        this.ax = -1;
        this.ay = -1;
        this.az = -1.0f;
        this.aA = -1.0f;
        this.aB = -1.0f;
        this.aC = new com.alensw.ui.view.ai(this);
        setDrawingCacheEnabled(false);
        setWillNotCacheDrawing(true);
        Resources resources = getResources();
        Resources.Theme theme = context.getTheme();
        TypedValue typedValue = new TypedValue();
        theme.resolveAttribute(16842806, typedValue, true);
        this.B = resources.getColor(typedValue.resourceId);
        theme.resolveAttribute(io.quickpic.eink.R.attr.colorBackground, typedValue, true);
        this.A = resources.getColor(typedValue.resourceId);
        theme.resolveAttribute(io.quickpic.eink.R.attr.colorMask, typedValue, true);
        this.z = resources.getColor(typedValue.resourceId);
        int color = resources.getColor(io.quickpic.eink.R.color.accent_theme_light);
        this.o.f(-1, color);
        this.V = resources.getDisplayMetrics().density;
        this.M = 2;
        int iRound = Math.round(this.V * this.M);
        this.O = iRound;
        this.N = iRound;
        this.P = (int) (this.V * 2.0f);
        float dimension = resources.getDimension(io.quickpic.eink.R.dimen.grid_text_size);
        this.W = dimension;
        this.U = dimension;
        this.aa = resources.getDimension(io.quickpic.eink.R.dimen.grid_subtext_size);
        this.ab = this.V * 10.0f;
        int i = (int) (this.V * 28.0f);
        this.s = com.alensw.b.h.b.a(i, i, Bitmap.Config.ARGB_8888);
        if (this.s != null) {
            Canvas canvas = new Canvas(this.s);
            int i2 = (int) (this.V * 2.0f);
            ShapeDrawable shapeDrawable = new ShapeDrawable(new OvalShape());
            shapeDrawable.getPaint().setColor(color);
            shapeDrawable.getPaint().setShadowLayer(this.V, this.V / 2.0f, this.V / 2.0f, -1610612736);
            shapeDrawable.setBounds(i2, i2, i - i2, i - i2);
            shapeDrawable.draw(canvas);
            com.b.a.l lVarA = com.b.a.b.a(resources, io.quickpic.eink.R.raw.ic_menu_done, -1, i);
            lVarA.setBounds(0, 0, i, i);
            lVarA.draw(canvas);
        }
        setOnClickListener(this.ad);
        setOnLongClickListener(this.ae);
    }

    static float a(com.alensw.ui.view.ImageGridView imageGridView, float f) {
        imageGridView.ag = f;
        return f;
    }

    public static int a(float f) {
        return Math.max(Math.round(f), 1);
    }

    static int a(com.alensw.ui.view.ImageGridView imageGridView) {
        return imageGridView.H;
    }

    static int a(com.alensw.ui.view.ImageGridView imageGridView, int i) {
        imageGridView.I = i;
        return i;
    }

    static RectF a(com.alensw.ui.view.ImageGridView imageGridView, RectF rectF) {
        imageGridView.ah = rectF;
        return rectF;
    }

    static int b(com.alensw.ui.view.ImageGridView imageGridView, int i) {
        imageGridView.J = i;
        return i;
    }

    static Runnable b(com.alensw.ui.view.ImageGridView imageGridView) {
        return imageGridView.ac;
    }

    static int c(com.alensw.ui.view.ImageGridView imageGridView, int i) {
        imageGridView.ax = i;
        return i;
    }

    static com.alensw.ui.view.aj c(com.alensw.ui.view.ImageGridView imageGridView) {
        return imageGridView.r;
    }

    static int d(com.alensw.ui.view.ImageGridView imageGridView) {
        return imageGridView.I;
    }

    static int d(com.alensw.ui.view.ImageGridView imageGridView, int i) {
        imageGridView.ay = i;
        return i;
    }

    static int e(com.alensw.ui.view.ImageGridView imageGridView) {
        return imageGridView.J;
    }

    static RectF f(com.alensw.ui.view.ImageGridView imageGridView) {
        return imageGridView.ah;
    }

    static long g(com.alensw.ui.view.ImageGridView imageGridView) {
        return imageGridView.aj;
    }

    static int h(com.alensw.ui.view.ImageGridView imageGridView) {
        return imageGridView.al;
    }

    static int i(com.alensw.ui.view.ImageGridView imageGridView) {
        return imageGridView.F;
    }

    private void i() {
        if (this.t == null) {
            this.u = null;
            return;
        }
        TextPaint textPaint = this.y;
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(this.V * 18.0f);
        textPaint.setColor(this.B);
        this.u = new StaticLayout(this.t, textPaint, (getClientWidth() * 9) / 10, Layout.Alignment.ALIGN_CENTER, 1.0f, 0.0f, false);
    }

    static int j(com.alensw.ui.view.ImageGridView imageGridView) {
        return imageGridView.E;
    }

    static float k(com.alensw.ui.view.ImageGridView imageGridView) {
        return imageGridView.V;
    }

    static float l(com.alensw.ui.view.ImageGridView imageGridView) {
        return imageGridView.aB;
    }

    static float m(com.alensw.ui.view.ImageGridView imageGridView) {
        return imageGridView.az;
    }

    static float n(com.alensw.ui.view.ImageGridView imageGridView) {
        return imageGridView.aA;
    }

    static int o(com.alensw.ui.view.ImageGridView imageGridView) {
        return imageGridView.ax;
    }

    static int p(com.alensw.ui.view.ImageGridView imageGridView) {
        return imageGridView.ay;
    }

    public long a(float f, float f2) {
        int i;
        int i2;
        float f3;
        float f4;
        float f5 = this.S + this.N;
        float f6 = this.T + this.O;
        float scrollX = f + (getScrollX() - getPaddingLeft());
        float scrollY = f2 + (getScrollY() - getPaddingTop());
        if (this.c) {
            i = (int) ((scrollX - this.N) / f5);
            i2 = (int) ((scrollY - this.O) / f6);
            f4 = (f5 * i) + this.N;
            f3 = (f6 * i2) + this.O;
        } else {
            i = (int) ((scrollY - this.O) / f6);
            i2 = (int) ((scrollX - this.N) / f5);
            f3 = (f6 * i) + this.O;
            f4 = (f5 * i2) + this.N;
        }
        if (scrollX >= f4 && scrollX < f4 + this.S && scrollY >= f3 && scrollY < f3 + this.T) {
            // The upper word is the major-axis cell. Widen before shifting:
            // an int shift by 32 does not move any bits.
            return (((long) i) << 32) | (long) i2;
        }
        return -1L;
    }

    public long a(boolean z, long j, RectF rectF) {
        Animation agVar;
        this.ai = j;
        if (j <= 0) {
            return 0L;
        }
        this.ag = 0.0f;
        if (this.ah != rectF) {
            this.ah = new RectF(rectF);
        }
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return j;
        }
        this.aj = System.currentTimeMillis() + j;
        float fMin = Math.min(rectF.width() / width, rectF.height() / height);
        float f = z ? fMin : 1.0f;
        float f2 = z ? 1.0f - fMin : fMin - 1.0f;
        if (z) {
            agVar = new com.alensw.ui.view.af(this, f, f2);
        } else {
            this.au.set(0.0f, 0.0f, getWidth(), getHeight());
            agVar = new com.alensw.ui.view.ag(this, z, true, this.au, this.au, f, f2);
            this.o.a(false);
        }
        agVar.setDuration(j);
        agVar.setInterpolator(new com.alensw.ui.view.cc());
        agVar.setAnimationListener(new com.alensw.ui.view.ah(this, z));
        startAnimation(agVar);
        return j;
    }

    public void a(int i) {
        if (this.G != -1) {
            d(this.G);
        }
        if (this.e != 2) {
            this.G = i;
        }
        if (this.G != -1) {
            d(this.G);
        }
    }

    public void a(int i, int i2, boolean z) {
        if (this.r != null) {
            removeCallbacks(this.af);
            if (i < i2) {
                this.r.onViewportChanged(i, i2, this.al);
            }
            if (z) {
                postDelayed(this.af, 300L);
            }
        }
    }

    public void a(int i, boolean z) {
        this.e = i;
        this.U = z ? this.W : this.aa;
        requestLayout();
    }

    protected void a(Canvas canvas, int i, RectF rectF) {
        RectF rectF2;
        if (this.ah == null || this.ag == 0.0f) {
            rectF2 = rectF;
        } else {
            float f = 1.0f - this.ag;
            float fCenterX = rectF.centerX() - getScrollX();
            float fCenterY = rectF.centerY() - getScrollY();
            float fCenterX2 = (this.ah.centerX() - fCenterX) * f;
            float fCenterY2 = (this.ah.centerY() - fCenterY) * f;
            RectF rectF3 = this.aq;
            rectF3.set(rectF);
            rectF3.offset(fCenterX2, fCenterY2);
            rectF2 = rectF3;
        }
        com.alensw.ui.view.ak akVarE = e(i);
        boolean z = (akVarE.b & 2) != 0;
        boolean zIsFocused = isFocused();
        boolean z2 = i == this.H && zIsFocused;
        if (this.n == null && z2 && !z && (this.e == 2 || zIsFocused)) {
            a(canvas, rectF2);
        }
        if (this.e == 2) {
            float f2 = rectF.bottom + (this.O / 2);
            this.y.setColor(-1602191232);
            canvas.drawLine(rectF.left, f2, this.S + rectF.left, f2, this.y);
        }
        if (i != this.G) {
            if (this.ah == null && this.b) {
                if (akVarE.a == null) {
                    com.alensw.ui.view.ak.b(akVarE, 0);
                } else {
                    com.alensw.ui.view.ak.b(akVarE, com.alensw.ui.view.ak.b(akVarE) >= 223 ? 255 : com.alensw.ui.view.ak.b(akVarE) + 32);
                }
                this.x.setAlpha(com.alensw.ui.view.ak.b(akVarE));
            } else {
                this.x.setAlpha(255);
            }
            a(canvas, akVarE, rectF2, z2 && !this.d, z);
        }
        if ((akVarE.b & 16) != 0) {
            this.r.drawTileOverlay(i, canvas, rectF2);
        } else if (akVarE.c != null) {
            a(canvas, akVarE, rectF2, (akVarE.b & 1) != 0);
        }
        if (this.n == null || i != this.aw) {
            return;
        }
        a(canvas, rectF2);
    }

    protected void a(Canvas canvas, com.alensw.ui.view.ak akVar, RectF rectF, boolean z) {
        float f = this.V * 4.0f;
        float f2 = this.V * 2.0f;
        float f3 = this.e == 2 ? this.U + (this.V * 2.0f) : this.U;
        int i = this.B;
        int i2 = (-1610612736) | (16777215 & i);
        String str = akVar.d[0];
        TextPaint textPaint = this.y;
        RectF rectF2 = this.ap;
        rectF2.set(rectF);
        textPaint.setTextAlign(Paint.Align.LEFT);
        canvas.save(2);
        if (this.e == 1) {
            rectF2.top = rectF2.bottom - (((str != null ? this.aa + f2 : 0.0f) + f3) + (5.0f * f2));
            textPaint.setColor(this.z);
            canvas.drawRect(rectF2, textPaint);
            rectF2.inset(f, 0.0f);
            canvas.clipRect(rectF2);
            rectF2.top += 2.0f * f2;
            if (str != null) {
                textPaint.setColor(i2);
                textPaint.setTextSize(this.aa);
                canvas.drawText(str, rectF2.left, rectF2.top + f3 + (f2 * 2.0f) + this.aa, textPaint);
            }
            textPaint.setTextSize(f3);
        } else if (this.e == 2) {
            int length = akVar.d.length;
            float fHeight = (rectF2.height() - ((this.aa * (length - 1)) + f3)) / (length + 1);
            rectF2.left += this.Q + f;
            rectF2.top += fHeight;
            rectF2.inset(f, 0.0f);
            canvas.clipRect(rectF2);
            textPaint.setColor(i2);
            if (str != null) {
                textPaint.setTextSize(f3);
                float fMeasureText = textPaint.measureText(akVar.c);
                textPaint.setTextSize(this.aa);
                float fMeasureText2 = textPaint.measureText(str);
                float fMin = Math.min(fMeasureText + rectF2.left + f, rectF2.right - fMeasureText2);
                textPaint.setColor(i2);
                canvas.drawText(str, fMin, rectF2.top + f3, textPaint);
                rectF2.right -= f + fMeasureText2;
            } else {
                textPaint.setTextSize(this.aa);
            }
            float f4 = rectF2.left;
            float f5 = this.aa + rectF2.top + f3 + fHeight;
            for (int i3 = 1; i3 < length && akVar.d[i3] != null; i3++) {
                canvas.drawText(akVar.d[i3], f4, f5, textPaint);
                f5 += this.aa + fHeight;
            }
            textPaint.setTextSize(f3);
        } else if (this.e == 3) {
            rectF2.top = (rectF2.bottom - f3) - this.ab;
            rectF2.inset(f, f2);
            canvas.clipRect(rectF2);
            textPaint.setTextSize(f3);
            float fMeasureText3 = textPaint.measureText(akVar.c);
            if (str != null) {
                textPaint.setTextSize(this.aa);
                float fMeasureText4 = textPaint.measureText(str);
                float f6 = ((rectF2.left + rectF2.right) - ((fMeasureText3 + fMeasureText4) + f)) / 2.0f;
                if (rectF2.left < f6) {
                    rectF2.left = f6;
                }
                float fMin2 = Math.min(fMeasureText3 + rectF2.left + f, rectF2.right - fMeasureText4);
                textPaint.setColor(i2);
                canvas.drawText(str, fMin2, rectF2.top + f3, textPaint);
                rectF2.right -= f + fMeasureText4;
            } else {
                float f7 = ((rectF2.left + rectF2.right) - fMeasureText3) / 2.0f;
                if (rectF2.left < f7) {
                    rectF2.left = f7;
                }
            }
            textPaint.setTextSize(f3);
        }
        canvas.restore();
        boolean z2 = rectF2.right < rectF.right;
        if (z2) {
            canvas.save(2);
            canvas.clipRect(rectF2);
        }
        textPaint.setColor(z ? i2 : i);
        canvas.drawText(akVar.c, rectF2.left, rectF2.top + textPaint.getTextSize(), textPaint);
        if (z2) {
            canvas.restore();
        }
    }

    protected void a(Canvas canvas, com.alensw.ui.view.ak akVar, RectF rectF, boolean z, boolean z2) {
        RectF rectF2 = this.an;
        rectF2.set(rectF);
        boolean z3 = akVar.a != null;
        int alpha = this.x.getAlpha();
        if ((!z3 || alpha < 255) && this.ah == null && this.e <= 1) {
            this.y.setColor(((z3 ? ((255 - alpha) * 48) / 255 : 48) << 24) | 8421504);
            if (z) {
                rectF2.inset(this.P, this.P);
            }
            a(rectF2, this.Q, this.R);
            canvas.drawRect(rectF2, this.y);
        }
        if (z3) {
            int iE = akVar.a.e();
            int iF = akVar.a.f();
            if (z && this.e != 2) {
                rectF2.inset(this.P, this.P);
            }
            a(rectF2, iE, iF);
            float fWidth = rectF2.width() - iE;
            float fHeight = rectF2.height() - iF;
            Bitmap bitmapD = akVar.a.d();
            if (bitmapD != null && !a && Math.abs(fWidth) <= 2.0f && Math.abs(fHeight) <= 2.0f) {
                canvas.drawBitmap(bitmapD, rectF2.left + (fWidth / 2.0f), rectF2.top + (fHeight / 2.0f), this.x);
            } else if (bitmapD != null) {
                this.ao.set(0, 0, iE, iF);
                canvas.drawBitmap(bitmapD, this.ao, rectF2, this.x);
            } else {
                this.ao.set(0, 0, iE, iF);
                akVar.a.a(canvas, this.ao, rectF2, this.x);
            }
        }
        if (!z2 || this.s == null) {
            return;
        }
        float f = this.V * 4.0f;
        canvas.drawBitmap(this.s, (rectF.right - f) - this.s.getWidth(), f + rectF.top, (Paint) null);
    }

    protected void a(RectF rectF, int i, int i2) {
        if (this.e == 2) {
            rectF.right = rectF.left + this.Q;
        } else if (this.e == 3) {
            rectF.bottom -= this.U + this.ab;
        }
        float fWidth = rectF.width();
        float fHeight = rectF.height();
        float fMin = Math.min(fWidth / i, fHeight / i2);
        float f = i * fMin;
        float f2 = fMin * i2;
        rectF.left = ((fWidth - f) / 2.0f) + rectF.left;
        rectF.right = rectF.left + f;
        rectF.top += (fHeight - f2) / 2.0f;
        rectF.bottom = rectF.top + f2;
    }

    @Override
    public void a(MotionEvent motionEvent) {
        int iB = b(motionEvent.getX(), motionEvent.getY());
        this.aw = iB;
        this.av = iB;
    }

    @Override
    public void a(MotionEvent motionEvent, MotionEvent motionEvent2, float f, float f2) {
        if (this.H != -1) {
            post(this.ac);
        }
    }

    public void a(com.alensw.ui.view.aj ajVar, int i, int i2) {
        this.r = ajVar;
        this.Q = i;
        this.R = i2;
        requestLayout();
    }

    public boolean a() {
        float paddingTop;
        float height;
        int i;
        int count = getCount();
        if (this.c) {
            float f = this.S + this.N;
            int scrollX = getScrollX();
            paddingTop = ((scrollX - getPaddingLeft()) - this.N) / f;
            height = ((scrollX + getWidth()) - this.N) / f;
            i = this.D;
        } else {
            float f2 = this.T + this.O;
            int scrollY = getScrollY();
            paddingTop = ((scrollY - getPaddingTop()) - this.O) / f2;
            height = ((scrollY + getHeight()) - this.O) / f2;
            i = this.C;
        }
        int iMax = Math.max(((int) paddingTop) * i, 0);
        int iMin = Math.min(((int) Math.ceil(height)) * i, count);
        if (this.E == iMax && this.F == iMin) {
            return false;
        }
        this.E = iMax;
        this.F = iMin;
        return true;
    }

    public boolean a(int i, RectF rectF) {
        if (i < 0 || i >= getCount() || this.C <= 0 || this.D <= 0) {
            return false;
        }
        float f = this.S + this.N;
        float f2 = this.T + this.O;
        if (this.c) {
            rectF.left = (f * (i / this.D)) + this.N;
            rectF.top = ((i % this.D) * f2) + this.O;
        } else {
            rectF.left = (f * (i % this.C)) + this.N;
            rectF.top = ((i / this.C) * f2) + this.O;
        }
        rectF.left += (-getScrollX()) + getPaddingLeft();
        rectF.top += (-getScrollY()) + getPaddingTop();
        rectF.right = rectF.left + this.S;
        rectF.bottom = rectF.top + this.T;
        return true;
    }

    public int b(float f, float f2) {
        long jA = a(f, f2);
        if (jA == -1) {
            return -1;
        }
        int i = ((this.c ? this.D : this.C) * ((int) ((jA >> 32) & 2147483647L))) + ((int) jA);
        if (i < 0 || i >= getCount()) {
            return -1;
        }
        return i;
    }

    public int b(int i, boolean z) {
        if (this.H == i) {
            return this.H;
        }
        removeCallbacks(this.ac);
        if (this.H != -1) {
            d(this.H);
        }
        if (i < 0 || i >= getCount()) {
            i = -1;
        }
        this.H = i;
        if (this.H != -1) {
            d(this.H);
            if (z) {
                c(this.H);
            }
        }
        setPressed(this.H != -1);
        return this.H;
    }

    public void b() {
        for (int i = 0; i < this.v.length; i++) {
            if (this.v[i] != null) {
                this.v[i].a();
            }
        }
        invalidate();
    }

    public void b(int i) {
        if (b(i, true) != -1) {
            postDelayed(this.ac, this.l);
        }
    }

    @Override
    public void b(MotionEvent motionEvent) {
        int iB = b(motionEvent.getX(), motionEvent.getY());
        this.aw = iB;
        b(iB, false);
    }

    @Override
    public void b(MotionEvent motionEvent, MotionEvent motionEvent2, float f, float f2) {
        if (this.H != -1) {
            post(this.ac);
        }
    }

    public boolean b(int i, RectF rectF) {
        if (!a(i, rectF)) {
            return false;
        }
        int iG = this.Q;
        int iH = this.R;
        com.alensw.ui.view.ak akVarE = e(i);
        if (akVarE.a != null) {
            iG = akVarE.a.g();
            iH = akVarE.a.h();
            akVarE.a.m();
            akVarE.a = null;
        }
        a(rectF, iG, iH);
        return true;
    }

    public void c() {
        removeCallbacks(this.af);
    }

    @Override
    public void c(float f, float f2) {
        if (this.c) {
            f *= this.S;
        } else {
            f2 *= this.T;
        }
        a((int) f, (int) f2, getScrollX(), getScrollY(), this.i, this.i, false);
    }

    public void c(int i) {
        RectF rectF = this.w;
        if (a(i, rectF)) {
            if (this.c) {
                int clientWidth = getClientWidth();
                int paddingLeft = getPaddingLeft();
                int i2 = clientWidth + paddingLeft;
                float fWidth = rectF.width() + this.N;
                float f = rectF.left >= ((float) i2) ? (rectF.left - i2) + fWidth : rectF.right <= ((float) paddingLeft) ? (rectF.right - paddingLeft) - fWidth : 0.0f;
                if (f != 0.0f) {
                    scrollBy(Math.round(f), 0);
                    return;
                }
                return;
            }
            int clientHeight = getClientHeight();
            int paddingTop = getPaddingTop();
            int i3 = clientHeight + paddingTop;
            float fHeight = rectF.height() + this.O;
            float f2 = rectF.top >= ((float) i3) ? (rectF.top - i3) + fHeight : rectF.bottom <= ((float) paddingTop) ? (rectF.bottom - paddingTop) - fHeight : 0.0f;
            if (f2 != 0.0f) {
                scrollBy(0, Math.round(f2));
            }
        }
    }

    @Override
    public void c(MotionEvent motionEvent) {
        int iB = b(motionEvent.getX(), motionEvent.getY());
        if (iB != this.av) {
            iB = -1;
        }
        b(iB, false);
        this.av = -1;
        if (this.H == -1 || !isShown()) {
            return;
        }
        performClick();
    }

    @Override
    protected int computeHorizontalScrollRange() {
        return this.K;
    }

    @Override
    protected int computeVerticalScrollRange() {
        return this.L;
    }

    protected void d() {
        float clientWidth = getClientWidth();
        float clientHeight = getClientHeight();
        int count = getCount();
        int iRound = Math.round(this.V * this.M);
        this.O = iRound;
        this.N = iRound;
        if (this.c) {
            if (this.e == 2) {
                this.D = a((clientHeight - this.N) / this.R);
                this.S = Math.min(this.V * 400.0f, clientWidth) - this.N;
                this.T = (clientHeight - (this.O * (this.D + 1))) / this.D;
            } else {
                int i = this.R;
                if (this.e == 3) {
                    i = (int) (i + this.U + this.ab);
                }
                this.D = a((clientHeight - this.O) / (i + this.O));
                if (this.D > 8 && (this.D & 1) == 1) {
                    this.D--;
                }
                this.T = (clientHeight - (this.O * (this.D + 1))) / this.D;
                this.S = ((this.e == 3 ? (this.T - this.U) - this.ab : this.T) * this.Q) / this.R;
            }
            this.C = ((this.D + count) - 1) / this.D;
        } else {
            if (this.e == 2) {
                this.C = a((clientWidth - this.N) / (this.V * 400.0f));
                this.S = ((clientWidth - (this.N * (this.C + 1))) / this.C) - this.N;
                this.T = this.R;
            } else {
                this.C = a((clientWidth - this.N) / (this.Q + this.N));
                if (this.C > 8 && (this.C & 1) == 1) {
                    this.C--;
                }
                this.S = (clientWidth - (this.N * (this.C + 1))) / this.C;
                this.T = (this.S * this.R) / this.Q;
                if (this.e == 3) {
                    this.T += this.U + this.ab;
                }
            }
            this.D = ((this.C + count) - 1) / this.C;
        }
        this.K = Math.round(Math.max(((this.S + this.N) * this.C) + this.N, clientWidth));
        this.L = Math.round(Math.max(((this.T + this.O) * this.D) + this.O, clientHeight));
    }

    @Override
    public void d(MotionEvent motionEvent) {
        this.aA = motionEvent.getX();
        float y = motionEvent.getY();
        this.az = y;
        this.aB = y;
        if (this.H == -1 || !isShown()) {
            return;
        }
        performLongClick();
        if (this.d && isPressed() && isShown()) {
            a(this.aC);
        }
    }

    public boolean d(int i) {
        if (i >= this.E && i < this.F) {
            RectF rectF = this.w;
            if (a(i, rectF)) {
                com.alensw.ui.view.ak akVar = this.v[i % this.v.length];
                if (akVar != null) {
                    akVar.a();
                }
                rectF.offset(getScrollX(), getScrollY());
                invalidate((int) rectF.left, (int) rectF.top, Math.round(rectF.right), Math.round(rectF.bottom));
                return true;
            }
        }
        return false;
    }

    protected com.alensw.ui.view.ak e(int i) {
        com.alensw.ui.view.ak akVar = this.v[i % this.v.length];
        if (akVar == null) {
            com.alensw.ui.view.ak[] akVarArr = this.v;
            int length = i % this.v.length;
            akVar = new com.alensw.ui.view.ak(this);
            akVarArr[length] = akVar;
        }
        boolean z = com.alensw.ui.view.ak.a(akVar) != i;
        if (z || akVar.a == null) {
            akVar.a();
            com.alensw.ui.view.ak.a(akVar, i);
            if (z) {
                com.alensw.ui.view.ak.b(akVar, 255);
            }
            if (this.r != null) {
                this.r.bindTile(i, akVar);
            }
        }
        return akVar;
    }

    @Override
    public String e() {
        int i = this.E;
        RectF rectF = this.w;
        if (a(i, rectF)) {
            if (this.c && rectF.right <= getPaddingLeft()) {
                i += this.D;
            }
            if (!this.c && rectF.bottom <= getPaddingTop()) {
                i += this.C;
            }
        }
        if (this.r == null || i < 0 || i >= this.r.getCount()) {
            return null;
        }
        return this.r.getSectionLabel(i);
    }

    public final int getCount() {
        if (this.r != null) {
            return this.r.getCount();
        }
        return 0;
    }

    public final int getFirstVisible() {
        return Math.max(this.E, 0);
    }

    @Override
    public void getFocusedRect(Rect rect) {
        int paddingLeft = getPaddingLeft();
        int height = getHeight() / 2;
        rect.set(paddingLeft, height - 10, paddingLeft + 20, height + 10);
    }

    public final int getLastVisible() {
        return Math.min(this.F, getCount());
    }

    public float getScrollPos() {
        return this.c ? getScrollPosX() : getScrollPosY();
    }

    public final int getSelectedIndex() {
        return this.H;
    }

    public final int getVisibleCount() {
        return this.F - this.E;
    }

    @Override
    protected void onDetachedFromWindow() {
        for (int i = 0; i < this.v.length; i++) {
            if (this.v[i] != null) {
                if (a) {
                    this.v[i].a = null;
                }
                this.v[i].a();
                this.v[i] = null;
            }
        }
        super.onDetachedFromWindow();
    }
    /** Draw the current thumbnail viewport, selection and overlays using existing layout state. */
    @Override
    protected void onDraw(Canvas canvas) {
        boolean z;
        boolean z2;
        boolean z3;
        boolean z4 = this.ah != null;
        Animation animation = getAnimation();
        if (animation instanceof com.alensw.ui.view.bu) {
            RectF rectF = this.au;
            rectF.set(0.0f, 0.0f, getWidth(), getHeight());
            boolean zA = ((com.alensw.ui.view.bu) animation).a(rectF, rectF);
            if (zA) {
                rectF.offset(getScrollX(), getScrollY());
                canvas.save(2);
                canvas.clipRect(rectF, Region.Op.INTERSECT);
                z = zA;
                z2 = true;
            } else {
                z = zA;
                z2 = z4;
            }
        } else {
            z = false;
            z2 = z4;
        }
        int count = getCount();
        if (count != 0) {
            canvas.getClipBounds(this.at);
            int paddingLeft = this.N + getPaddingLeft();
            int paddingTop = this.O + getPaddingTop();
            int iMax = Math.max(this.E, 0);
            int iMin = Math.min(this.F, count);
            int i = this.c ? this.D : this.C;
            int i2 = iMax / i;
            float f = this.N + this.S;
            float f2 = this.O + this.T;
            RectF rectF2 = this.w;
            if (this.c) {
                rectF2.left = (i2 * f) + paddingLeft;
                rectF2.top = paddingTop;
            } else {
                rectF2.left = paddingLeft;
                rectF2.top = (i2 * f2) + paddingTop;
            }
            this.x.setFilterBitmap(this.ah == null && !f());
            int i3 = iMax;
            boolean z5 = z2;
            while (i3 < iMin) {
                rectF2.right = rectF2.left + this.S;
                rectF2.bottom = rectF2.top + this.T;
                if (rectF2.intersects(this.at.left, this.at.top, this.at.right, this.at.bottom)) {
                    a(canvas, i3, rectF2);
                    z3 = (this.x.getAlpha() < 255) | z5;
                } else {
                    z3 = z5;
                }
                if (this.c) {
                    rectF2.top += f2;
                } else {
                    rectF2.left += f;
                }
                if ((i3 + 1) % i == 0) {
                    if (this.c) {
                        rectF2.top = paddingTop;
                        rectF2.left += f;
                    } else {
                        rectF2.left = paddingLeft;
                        rectF2.top += f2;
                    }
                }
                i3++;
                z5 = z3;
            }
            z2 = z5;
        } else if (this.t != null && this.u != null) {
            float clientWidth = getClientWidth();
            float f3 = this.V * 20.0f;
            TextPaint textPaint = this.y;
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTextSize(this.V * 18.0f);
            textPaint.setColor(this.B);
            String str = this.t;
            int lineCount = this.u.getLineCount();
            float paddingLeft2 = (clientWidth / 2.0f) + getPaddingLeft();
            int i4 = 0;
            int i5 = 0;
            float clientHeight = ((getClientHeight() - (lineCount * f3)) / 2.0f) + this.V + getPaddingTop();
            while (i5 < lineCount) {
                int lineEnd = this.u.getLineEnd(i5);
                canvas.drawText(str, i4, lineEnd, paddingLeft2, clientHeight - textPaint.descent(), (Paint) textPaint);
                i5++;
                clientHeight += f3;
                i4 = lineEnd;
            }
        }
        if (z) {
            canvas.restore();
        }
        if (z2) {
            g();
        }
    }

    @Override
    public boolean onKeyDown(int i, KeyEvent keyEvent) {
        int iMin;
        int count = getCount();
        int i2 = this.c ? this.D : 1;
        int i3 = this.c ? 1 : this.C;
        int i4 = this.H;
        if (i4 != -1) {
            switch (i) {
                case 19:
                    iMin = i4 - i3;
                    break;
                case 20:
                    iMin = i4 + i3;
                    break;
                case 21:
                    iMin = i4 - i2;
                    break;
                case 22:
                    iMin = i2 + i4;
                    break;
                default:
                    return super.onKeyDown(i, keyEvent);
            }
        } else {
            switch (i) {
                case 19:
                case 20:
                case 21:
                case 22:
                    int i5 = this.E;
                    if (this.c) {
                        if (a(i5, this.w) && this.w.left < (-getPaddingLeft())) {
                            i5 += this.D;
                        }
                    } else if (a(i5, this.w) && this.w.top < (-getPaddingTop())) {
                        i5 += this.C;
                    }
                    iMin = Math.min(count - 1, i5);
                    break;
                default:
                    return super.onKeyDown(i, keyEvent);
            }
        }
        if (iMin < 0 || iMin >= count) {
            iMin = -1;
        }
        b(iMin, true);
        return iMin != -1;
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        if (right - left > 0 && bottom - top > 0) {
            int oldRange = this.c ? getScrollRangeX() : getScrollRangeY();
            int oldEnd = this.F;
            float scrollPosition = this.am;
            d();
            int count = getCount();
            if (this.ak != 0 && this.ak != count) {
                int newRange = this.c ? getScrollRangeX() : getScrollRangeY();
                if (newRange > 0) {
                    scrollPosition = (oldRange * scrollPosition) / newRange;
                }
            }
            this.ak = count;
            setScrollPos(scrollPosition);
            if (a()) {
                this.al = this.F - oldEnd;
            }
            int stride = this.c ? this.D : this.C;
            int capacity = Math.max(((stride + (this.F - this.E) + 3) >> 2) << 2, 8);
            if (this.v.length < capacity) {
                ak[] cells = new ak[capacity];
                System.arraycopy(this.v, 0, cells, 0, this.v.length);
                this.v = cells;
            }
            a(this.E, this.F, true);
            this.o.c(this.h);
            b();
        }
        if (changed) {
            i();
        }
    }

    @Override
    protected void onScrollChanged(int i, int i2, int i3, int i4) {
        super.onScrollChanged(i, i2, i3, i4);
        this.am = getScrollPos();
        if (a()) {
            this.al = this.c ? i - i3 : i2 - i4;
            a(this.E, this.F, true);
        }
    }

    @Override
    protected void onSizeChanged(int i, int i2, int i3, int i4) {
        super.onSizeChanged(i, i2, i3, i4);
        if (i <= 0 || i2 <= 0 || this.ah == null || this.ag != 0.0f) {
            return;
        }
        a(true, this.ai, this.ah);
    }
    /** Route input through the existing hit-test, range-selection and scrolling state. */
    @Override
    public boolean onTouchEvent(MotionEvent motionEvent) {
        if (this.d && this.H != -1 && isPressed()) {
            switch (motionEvent.getAction()) {
                case 1:
                case 3:
                    this.ax = -1;
                    this.ay = -1;
                    this.az = -1.0f;
                    this.aA = -1.0f;
                    this.aB = -1.0f;
                    removeCallbacks(this.aC);
                    if (this.H != b(motionEvent.getX(), motionEvent.getY())) {
                        this.I = Integer.MAX_VALUE;
                        this.J = Integer.MIN_VALUE;
                    }
                    if (this.H != -1) {
                        post(this.ac);
                        break;
                    }
                    break;
                case 2:
                    this.aA = motionEvent.getX();
                    this.aB = motionEvent.getY();
                    break;
            }
        }
        return super.onTouchEvent(motionEvent);
    }

    public void setEmptyText(String str) {
        this.t = str;
        i();
        if (getCount() == 0) {
            scrollTo(0, 0);
            this.am = 0.0f;
            requestLayout();
        }
    }

    public void setHorizontal(boolean z) {
        if (!this.p.f()) {
            this.p.a(true);
        }
        if (this.c != z) {
            this.c = z;
            requestLayout();
        }
    }

    public void setMultiSelect(boolean z) {
        this.d = z;
        b();
    }

    public void setScrollPos(float f) {
        this.am = f;
        if (this.c) {
            setScrollPosX(f);
        } else {
            setScrollPosY(f);
        }
    }

    public void setSpaceWidth(int i) {
        this.M = i;
        requestLayout();
    }

    public void setTextMode(int i) {
        a(i, false);
    }
}
