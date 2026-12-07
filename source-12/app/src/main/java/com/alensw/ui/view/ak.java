package com.alensw.ui.view;

public class ak {
    final com.alensw.ui.view.ImageGridView e;
    private int f = -1;
    private int g = 255;
    public com.alensw.b.h.h a = null;
    public int b = 0;
    public String c = null;
    public String[] d = new String[3];

    public ak(com.alensw.ui.view.ImageGridView imageGridView) {
        this.e = imageGridView;
    }

    static int a(com.alensw.ui.view.ak akVar) {
        return akVar.f;
    }

    static int a(com.alensw.ui.view.ak akVar, int i) {
        akVar.f = i;
        return i;
    }

    static int b(com.alensw.ui.view.ak akVar) {
        return akVar.g;
    }

    static int b(com.alensw.ui.view.ak akVar, int i) {
        akVar.g = i;
        return i;
    }

    public void a() {
        this.f = -1;
        if (this.a != null) {
            this.a.m();
        }
        this.a = null;
        this.c = null;
        this.b = 0;
        String[] strArr = this.d;
        String[] strArr2 = this.d;
        this.d[2] = null;
        strArr2[1] = null;
        strArr[0] = null;
    }
}
