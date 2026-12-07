package com.alensw.ui.c;

class da implements com.alensw.ui.view.u {
    final com.alensw.ui.c.cx a;

    da(com.alensw.ui.c.cx cxVar) {
        this.a = cxVar;
    }

    @Override
    public void a(android.graphics.Rect rect) {
        if (this.a.d.equals(rect)) {
            return;
        }
        this.a.d.set(rect);
        java.util.Iterator it = com.alensw.ui.c.cx.b(this.a).iterator();
        while (it.hasNext()) {
            com.alensw.ui.c.cu cuVar = (com.alensw.ui.c.cu) it.next();
            android.view.View view = cuVar.D;
            cuVar.onContentInsetsChanged(view.getLeft(), view.getTop(), view.getRight(), view.getBottom());
        }
    }
}
