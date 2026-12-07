package com.alensw.ui.view;

class bb implements com.alensw.ui.view.y {
    final com.alensw.ui.view.PictureView a;
    private float b;
    private float c;

    bb(com.alensw.ui.view.PictureView pictureView) {
        this.a = pictureView;
    }

    @Override
    public void a() {
        this.a.b(this.a.af);
    }

    @Override
    public void a(float f, float f2) {
        if (this.a.m()) {
            this.a.h();
        }
        this.b = this.a.getTransRotation();
        this.c = 0.0f;
    }

    @Override
    public boolean a(float f, float f2, float f3) {
        if (this.a.getPictureType() <= 0 || Float.isNaN(f) || Float.isInfinite(f)) {
            return false;
        }
        if (f < 1.0f) {
            float fMin = Math.min(this.a.getPictureWidth(), 16);
            float fMin2 = Math.min(this.a.getPictureHeight(), 16);
            float fWidth = this.a.P.width();
            float fHeight = this.a.P.height();
            if (fWidth * f < fMin || fHeight * f < fMin2) {
                return false;
            }
        }
        this.a.a(f, f2, f3);
        if (this.a.K != null && this.a.isShown()) {
            this.a.K.onScaleChanged(f, true);
        }
        return true;
    }

    @Override
    public void b(float f, float f2) {
        com.alensw.ui.view.PictureView pictureView = this.a;
        if (com.alensw.jni.TapPageNavigation.onConfirmedTap(pictureView, pictureView, f, f2) || this.a.K == null || !this.a.isShown()) {
            return;
        }
        this.a.K.onSingleTap(f, f2);
    }

    @Override
    public boolean b(float f, float f2, float f3) {
        if (this.a.getPictureType() <= 0) {
            return false;
        }
        this.a.c(f, f2, f3);
        this.c = f;
        return true;
    }

    @Override
    public void c(float f, float f2) {
        if (this.a.K == null || !this.a.isShown()) {
            return;
        }
        this.a.K.onDoubleTap(f, f2);
    }

    @Override
    public void d(float f, float f2) {
        this.a.c(f, f2);
    }

    @Override
    public void e(float f, float f2) {
        this.a.d(f, f2);
    }

    @Override
    public void f(float f, float f2) {
        float transRotation = this.a.getTransRotation();
        if (transRotation == 0.0f && this.b == 0.0f) {
            this.a.e(f, f2);
            return;
        }
        int iSignum = (int) Math.signum(this.c);
        if (Math.abs(transRotation - this.b) < 20.0f) {
            transRotation = 0.0f;
        } else if (iSignum > 0) {
            transRotation += 45.0f;
        } else if (iSignum < 0) {
            transRotation -= 45.0f;
        }
        this.a.a(Math.round(transRotation / 90.0f) * 90, false, f, f2, this.a.ad, null);
    }
}
