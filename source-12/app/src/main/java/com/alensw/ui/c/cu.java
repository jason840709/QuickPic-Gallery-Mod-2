package com.alensw.ui.c;

/** Controller contract used by the gallery host to dispatch lifecycle, input, menu and activity-result events. */
public class cu {
    protected com.alensw.ui.c.cx C;
    protected android.view.View D;
    protected android.content.Intent E;
    protected java.lang.CharSequence F;
    protected java.lang.CharSequence G;
    protected int H;
    protected boolean I;
    protected boolean J;
    protected final android.view.ViewTreeObserver.OnGlobalLayoutListener K = new com.alensw.ui.c.cv(this);

    public boolean A() {
        return this.I;
    }

    public java.lang.CharSequence B() {
        return this.F;
    }

    public java.lang.CharSequence C() {
        return this.G;
    }

    public android.view.View D() {
        return this.D;
    }

    public void E() {
        if (this.C.d() > 1) {
            this.C.c(this);
        } else {
            this.C.finish();
        }
    }

    public android.content.res.Resources F() {
        return this.C.getResources();
    }

    public android.graphics.RectF G() {
        int left = this.D.getLeft();
        int top = this.D.getTop();
        int width = this.D.getWidth();
        int height = this.D.getHeight();
        if (width <= 0 || height <= 0) {
            android.view.View rootView = this.D.getRootView();
            left = rootView.getLeft();
            top = rootView.getTop();
            width = rootView.getWidth();
            height = rootView.getHeight();
        }
        return new android.graphics.RectF(left, top, width + left, height + top);
    }

    public long animateTransition(boolean z, android.graphics.RectF rectF) {
        android.graphics.RectF rectFG = G();
        android.view.animation.Animation animationA = this.C.a(z, com.alensw.ui.c.cx.G, rectF, rectFG);
        long duration = animationA.getDuration();
        if (duration > 0) {
            if (z) {
                this.D.startAnimation(animationA);
            } else {
                this.D.post(new com.alensw.ui.c.cw(this, animationA));
            }
        }
        return duration;
    }

    public void onResume() {
    }

    public void onContentInsetsChanged(int i, int i2, int i3, int i4) {
    }

    public void onActivityResult(int i, int i2, android.content.Intent intent) {
    }

    public void onCreate(android.os.Bundle bundle) {
    }

    public boolean onMenuOpened(int i, android.view.Menu menu) {
        return true;
    }

    public boolean onKeyEvent(android.view.KeyEvent keyEvent, boolean z) {
        return false;
    }

    public boolean onCreateOptionsMenu(android.view.Menu menu) {
        return true;
    }

    public boolean onOptionsItemSelected(android.view.MenuItem menuItem) {
        return false;
    }

    public boolean onTouchEvent(android.view.MotionEvent motionEvent) {
        return false;
    }

    public void onPause() {
    }

    public void onViewerResult(android.content.Intent intent) {
    }

    public void onSaveInstanceState(android.os.Bundle bundle) {
    }

    public void b(android.view.View view) {
        this.D = view;
        this.D.getViewTreeObserver().addOnGlobalLayoutListener(this.K);
    }

    public void b(java.lang.CharSequence charSequence) {
        this.F = charSequence;
        if (this.H == 2) {
            this.C.setTitle(charSequence);
        }
    }

    public boolean onPrepareOptionsMenu(android.view.Menu menu) {
        return true;
    }

    public void c(java.lang.CharSequence charSequence) {
        this.G = charSequence;
        if (this.H == 2) {
            this.C.a(charSequence);
        }
    }

    public void c(boolean z) {
        this.J = z;
        if (this.H == 2) {
            this.C.i(z);
        }
    }

    protected boolean onCreateSelectionMenu(android.view.Menu menu) {
        return false;
    }

    protected boolean onPrepareSelectionMenu(android.view.Menu menu) {
        return false;
    }

    public void e(int i) {
        switch (i) {
            case 0:
                if (this.H == 2) {
                    e(1);
                }
                if (this.H == 1) {
                    onDestroy();
                    this.H = 0;
                    break;
                }
                break;
            case 1:
                if (this.H != 0) {
                    if (this.H == 2) {
                        this.H = 1;
                        onPause();
                        break;
                    }
                } else {
                    this.H = 1;
                    break;
                }
                break;
            case 2:
                if (this.H == 1) {
                    this.H = 2;
                    onResume();
                    break;
                }
                break;
        }
    }

    public void onOptionsMenuClosed(android.view.Menu menu) {
    }

    public android.view.View f(int i) {
        return this.D.findViewById(i);
    }

    public boolean f() {
        return true;
    }

    public java.lang.String g(int i) {
        return this.C.getString(i);
    }

    public void onDestroy() {
        if (this.D != null) {
            this.D.getViewTreeObserver().removeGlobalOnLayoutListener(this.K);
        }
    }

    public android.graphics.RectF getTransitionBounds() {
        android.graphics.RectF rectFG = G();
        rectFG.inset(rectFG.width() / 4.0f, rectFG.height() / 4.0f);
        return rectFG;
    }

    public void h(int i) {
        b(this.C.getLayoutInflater().inflate(i, (android.view.ViewGroup) null));
    }

    public void clearTransitionHighlight() {
    }

    protected android.net.Uri[] getSelectionUris() {
        return null;
    }

    protected void onSelectionModeFinished() {
    }
}
