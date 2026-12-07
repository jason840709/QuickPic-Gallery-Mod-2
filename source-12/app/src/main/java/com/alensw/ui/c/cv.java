package com.alensw.ui.c;

class cv implements android.view.ViewTreeObserver.OnGlobalLayoutListener {
    final com.alensw.ui.c.cu a;
    private int b;
    private int c;
    private int d;
    private int e;

    cv(com.alensw.ui.c.cu cuVar) {
        this.a = cuVar;
    }

    @Override
    public void onGlobalLayout() {
        int left = this.a.D.getLeft();
        int right = this.a.D.getRight();
        int top = this.a.D.getTop();
        int bottom = this.a.D.getBottom();
        if (this.b == left && this.c == right && this.d == top && this.e == bottom) {
            return;
        }
        this.b = left;
        this.c = right;
        this.d = top;
        this.e = bottom;
        this.a.onContentInsetsChanged(left, top, right, bottom);
    }
}
