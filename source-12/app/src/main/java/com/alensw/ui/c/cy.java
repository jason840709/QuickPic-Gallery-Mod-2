package com.alensw.ui.c;

class cy implements java.lang.Runnable {
    final com.alensw.ui.c.cu a;
    final com.alensw.ui.c.cx b;

    cy(com.alensw.ui.c.cx cxVar, com.alensw.ui.c.cu cuVar) {
        this.b = cxVar;
        this.a = cuVar;
    }

    @Override
    public void run() {
        if (this.a != null) {
            this.a.clearTransitionHighlight();
        }
    }
}
