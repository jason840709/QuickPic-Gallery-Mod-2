package com.alensw.a;

class ai extends com.alensw.b.k.a {
    final com.alensw.a.ah a;

    ai(com.alensw.a.ah ahVar, int i, int i2, int i3, int i4) {
        super(i, i2, i3, i4);
        this.a = ahVar;
    }

    @Override
    protected void a(Runnable runnable) {
        super.a(runnable);
        if (runnable instanceof com.alensw.a.ak) {
            com.alensw.a.ah.a(this.a).remove(((com.alensw.a.ak) runnable).b());
        }
    }

    @Override
    protected void afterExecute(Runnable runnable, Throwable th) {
        super.afterExecute(runnable, th);
        if (runnable instanceof com.alensw.a.ak) {
            com.alensw.a.ah.a(this.a).remove(((com.alensw.a.ak) runnable).b());
        }
    }
}
