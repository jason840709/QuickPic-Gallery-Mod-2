package com.alensw.ui.c;

class dg implements android.view.View.OnClickListener {
    final float[] a;
    final android.widget.TextView b;
    final com.alensw.ui.c.df c;

    dg(com.alensw.ui.c.df dfVar, float[] fArr, android.widget.TextView textView) {
        this.c = dfVar;
        this.a = fArr;
        this.b = textView;
    }

    @Override
    public void onClick(android.view.View view) {
        com.alensw.ui.activity.a.a(com.alensw.ui.c.df.a(this.c), this.a[0], this.a[1], this.b);
    }
}
