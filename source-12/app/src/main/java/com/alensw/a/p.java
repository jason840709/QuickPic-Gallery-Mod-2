package com.alensw.a;

/** Album cover thumbnail composition. */
public class p extends com.alensw.b.h.h {
    private static final android.graphics.RectF a = new android.graphics.RectF();
    private static final android.graphics.Matrix c = new android.graphics.Matrix();
    private static final android.graphics.Paint d = new android.graphics.Paint(1);
    private static final android.graphics.Bitmap o = com.alensw.b.h.b.a(1, 1, android.graphics.Bitmap.Config.RGB_565);
    private static final android.graphics.Canvas p = new android.graphics.Canvas();
    private static final android.graphics.Paint q = new android.graphics.Paint(3);
    private static final android.graphics.RectF r = new android.graphics.RectF();
    private int h;
    private final int i;
    private final int j;
    private final int k;
    private final float l;
    private final boolean m;
    private final com.alensw.b.h.h[] n;

    public p(int i, int i2, int i3, float f, int i4, int i5, boolean z) {
        super(i2, i3, 0, 0);
        this.n = new com.alensw.b.h.h[5];
        this.k = i;
        this.i = i5;
        this.l = f;
        this.m = z;
        this.j = Math.min(b(i), i4);
        if (i == 2) {
            this.b.a = Math.min(i2, (((this.j - 1) * i3) / 10) + i3);
        }
    }

    public static com.alensw.b.h.h a(android.content.res.Resources resources, int i, int i2, int i3, int i4) {
        com.alensw.b.h.h hVarA;
        int i5 = 0;
        int i6 = i == 2 ? io.github.jason840709.quickpic.QuickApp.r.thumbnailWidth : i2;
        int i7 = i == 2 ? io.github.jason840709.quickpic.QuickApp.r.thumbnailHeight : i3;
        com.alensw.b.h.h hVarA2 = com.alensw.b.h.h.a(i6, i7, com.alensw.a.ThumbnailDiskCache.THUMBNAIL_CONFIG);
        if (hVarA2 == null) {
            return null;
        }
        int iArgb = android.graphics.Color.argb(255, ((android.graphics.Color.red(i4) * 208) + 6144) / 256, ((android.graphics.Color.green(i4) * 208) + 6144) / 256, ((208 * android.graphics.Color.blue(i4)) + 6144) / 256);
        hVarA2.d().eraseColor(iArgb);
        int iMin = Math.min((i6 * 3) / 4, (i7 * 3) / 4);
        com.b.a.l lVarA = com.b.a.b.a(resources, io.quickpic.eink.R.raw.ic_menu_folder, -7829368, iMin);
        lVarA.setBounds((i6 - iMin) / 2, (i7 - iMin) / 2, (i6 + iMin) / 2, (iMin + i7) / 2);
        lVarA.draw(new android.graphics.Canvas(hVarA2.d()));
        if (i != 2 || (hVarA = com.alensw.b.h.h.a(i6, i7, com.alensw.a.ThumbnailDiskCache.THUMBNAIL_CONFIG)) == null) {
            return hVarA2;
        }
        hVarA.d().eraseColor(iArgb);
        com.alensw.a.p pVar = new com.alensw.a.p(i, i2, i3, resources.getDisplayMetrics().density, 4, i4, false);
        int iB = b(i);
        while (i5 < iB) {
            pVar.a(i5, i5 == 0 ? hVarA2 : hVarA);
            i5++;
        }
        hVarA2.m();
        hVarA.m();
        return pVar;
    }

    private void a(android.graphics.Canvas canvas, android.graphics.RectF rectF, android.graphics.Paint paint) {
        if (this.k == 2) {
            for (int i = this.j - 1; i >= 0; i--) {
                com.alensw.b.h.h hVar = this.n[i];
                if (hVar != null && hVar.j()) {
                    c(canvas, rectF, i, hVar, paint);
                }
            }
            return;
        }
        for (int i2 = 0; i2 < this.j; i2++) {
            com.alensw.b.h.h hVar2 = this.n[i2];
            if (hVar2 != null && hVar2.j()) {
                if (this.k == 1) {
                    a(canvas, rectF, i2, hVar2, paint);
                } else if (this.k == 3) {
                    b(canvas, rectF, i2, hVar2, paint);
                }
            }
        }
    }

    public static int b(int i) {
        switch (i) {
            case 1:
                return 4;
            case 2:
            case 3:
                return 3;
            default:
                return 1;
        }
    }

    private com.alensw.b.h.h o() {
        int iE = e();
        int iF = f();
        com.alensw.b.h.h hVarA = com.alensw.b.h.h.a(iE, iF, com.alensw.a.ThumbnailDiskCache.THUMBNAIL_CONFIG);
        if (hVarA != null) {
            p.setBitmap(hVarA.d());
            if (!hVarA.i()) {
                p.drawColor(this.i);
            }
            r.set(0.0f, 0.0f, iE, iF);
            a(p, r, q);
            p.setBitmap(o);
            p();
            this.n[4] = hVarA;
        }
        return hVarA;
    }

    private void p() {
        for (int i = 0; i < this.n.length; i++) {
            if (this.n[i] != null) {
                this.n[i].m();
                this.n[i] = null;
            }
        }
    }

    @Override
    protected void a() {
        super.a();
        p();
    }

    public void a(int i, com.alensw.b.h.h hVar) {
        if (n() <= 0) {
            return;
        }
        boolean zB = b();
        if (i >= 0 && i < 4) {
            this.h |= 1 << i;
            if (this.n[i] != null) {
                this.n[i].m();
            }
            this.n[i] = hVar != null ? (com.alensw.b.h.h) hVar.l() : null;
        }
        if (zB || !b()) {
            return;
        }
        o();
    }

    @Override
    public void a(android.graphics.Canvas canvas, android.graphics.Rect rect, android.graphics.RectF rectF, android.graphics.Paint paint) {
        com.alensw.b.h.h hVar = this.n[4];
        if (hVar == null || !hVar.j()) {
            a(canvas, rectF, paint);
            return;
        }
        int i = this.b.a;
        int i2 = this.b.b;
        float fWidth = rectF.width() - i;
        float fHeight = rectF.height() - i2;
        if (Math.abs(fWidth) >= 2.0f || Math.abs(fHeight) >= 2.0f) {
            canvas.drawBitmap(hVar.d(), rect, rectF, paint);
            return;
        }
        canvas.drawBitmap(hVar.d(), (fWidth / 2.0f) + rectF.left, (fHeight / 2.0f) + rectF.top, paint);
    }

    protected void a(android.graphics.Canvas canvas, android.graphics.RectF rectF, int i, com.alensw.b.h.h hVar, android.graphics.Paint paint) {
        float fWidth = rectF.width() / 2.0f;
        float fHeight = rectF.height() / 2.0f;
        android.graphics.RectF rectF2 = a;
        rectF2.left = ((i - ((i / 2) * 2)) * fWidth) + rectF.left;
        rectF2.right = rectF2.left + fWidth;
        rectF2.top = ((i / 2) * fHeight) + rectF.top;
        rectF2.bottom = rectF2.top + fHeight;
        c.reset();
        hVar.a(c, fWidth, fHeight, this.m ? 2 : 1);
        c.postTranslate(rectF2.left, rectF2.top);
        hVar.a(c, rectF2);
        canvas.save();
        canvas.clipRect(rectF2);
        canvas.drawBitmap(hVar.d(), c, paint);
        canvas.restore();
    }

    public boolean a(int i) {
        return (this.h & (1 << i)) != 0;
    }

    protected void b(android.graphics.Canvas canvas, android.graphics.RectF rectF, int i, com.alensw.b.h.h hVar, android.graphics.Paint paint) {
        float fMin = Math.min(rectF.width(), rectF.height());
        android.graphics.RectF rectF2 = a;
        if (i == 0) {
            rectF2.left = rectF.left;
            rectF2.right = rectF2.left + fMin;
            rectF2.top = rectF.top;
            rectF2.bottom = rectF.bottom;
        } else {
            rectF2.left = rectF.left + fMin;
            rectF2.right = rectF2.left + (fMin / 2.0f);
            rectF2.top = (i == 1 ? 0.0f : fMin / 2.0f) + rectF.top;
            rectF2.bottom = rectF2.top + (fMin / 2.0f);
        }
        c.reset();
        hVar.a(c, rectF2.width(), rectF2.height(), this.m ? 2 : 1);
        c.postTranslate(rectF2.left, rectF2.top);
        hVar.a(c, rectF2);
        canvas.save();
        canvas.clipRect(rectF2);
        canvas.drawBitmap(hVar.d(), c, paint);
        canvas.restore();
    }

    public boolean b() {
        return this.h == (1 << this.j) + (-1);
    }

    protected void c(android.graphics.Canvas canvas, android.graphics.RectF rectF, int i, com.alensw.b.h.h hVar, android.graphics.Paint paint) {
        float fWidth = rectF.width();
        float fMin = Math.min(fWidth, rectF.height());
        float f = fMin / 10.0f;
        float f2 = fMin - ((f / 4.0f) * i);
        android.graphics.RectF rectF2 = a;
        rectF2.right = (((fWidth - fMin) - ((this.j - 1) * f)) / 2.0f) + rectF.left + fMin + (i * f);
        rectF2.left = rectF2.right - f2;
        rectF2.bottom = rectF.bottom;
        rectF2.top = rectF2.bottom - f2;
        c.reset();
        hVar.a(c, rectF2.width(), rectF2.height(), 1);
        c.postTranslate(rectF2.left, rectF2.top);
        hVar.a(c, rectF2);
        d.setColor(this.i);
        d.setShadowLayer(this.l / 3.0f, this.l / 3.0f, 0.0f, -16777216);
        canvas.drawRect(rectF2, d);
        canvas.drawBitmap(hVar.d(), c, paint);
    }

    public boolean c() {
        return n() > 0;
    }
}
