package com.alensw.ui.view;

import android.content.Context;
import android.view.View;

class a {
    protected View a;
    private boolean f;
    private com.alensw.ui.view.bt g;
    protected int b = 0;
    protected int c = 240;
    protected int d = 0;
    protected Runnable e = new com.alensw.ui.view.b(this);
    private Runnable h = new com.alensw.ui.view.c(this);

    public a(Context context, View view) {
        this.a = view;
    }

    static boolean a(com.alensw.ui.view.a aVar) {
        return aVar.f;
    }

    static Runnable b(com.alensw.ui.view.a aVar) {
        return aVar.h;
    }

    public void a(int i) {
        switch (i) {
            case 0:
                b(0);
                b();
                break;
            case 1:
                b(false);
                break;
            case 2:
                b(true);
                break;
            case 3:
                b(this.c);
                b();
                break;
        }
        this.b = i;
    }

    public void a(boolean z) {
        if (z && this.b <= 1) {
            a(2);
        } else {
            if (z || this.b < 2) {
                return;
            }
            a(1);
        }
    }

    public boolean a() {
        return this.b != 0;
    }

    protected void b() {
    }

    public void b(int i) {
        if (this.d != i) {
            this.d = i;
            b();
        }
    }

    public void b(boolean z) {
        if (this.g != null) {
            this.g.c();
        }
        this.f = z;
        if (this.g == null) {
            this.g = new com.alensw.ui.view.d(this, this.a, null);
        }
        this.g.a(300L, true);
    }
}
