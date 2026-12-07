package com.alensw.ui.c;

class j extends com.alensw.ui.a.ao {
    final com.alensw.a.e a;
    final com.alensw.a.ba b;
    final java.lang.String c;
    final java.lang.Runnable e;
    final com.alensw.ui.c.a f;

    j(com.alensw.ui.c.a aVar, android.app.Activity activity, java.lang.String str, int i, com.alensw.a.e eVar, com.alensw.a.ba baVar, java.lang.String str2, java.lang.Runnable runnable) {
        super(activity, str, i);
        this.f = aVar;
        this.a = eVar;
        this.b = baVar;
        this.c = str2;
        this.e = runnable;
    }

    private void a(java.lang.Object obj) {
        this.f.b.post(new com.alensw.ui.c.k(this, obj));
    }

    @Override
    protected void runInBackground() {
        try {
            java.io.File fileA = com.alensw.b.l.b.a(new java.io.File(this.a, "test"), "tmp");
            if (!com.alensw.b.l.b.b(fileA)) {
                throw new java.lang.RuntimeException("test write failed!");
            }
            com.alensw.b.l.b.c(fileA);
            if (!this.b.d(this.c)) {
                a("Hide from the media store failed!\nPlease try again later.");
            } else if (this.b.c()) {
                a((java.lang.Object) io.quickpic.eink.R.string.can_not_operate_now);
            } else {
                this.a.f = com.alensw.b.l.b.a((java.io.File) this.a, true) ? 1 : 0;
            }
        } catch (java.lang.Throwable th) {
            th.printStackTrace();
        }
    }

    @Override
    protected void onTaskCompleted() {
        if (!this.a.a(true)) {
            this.f.a(this.a.getPath());
        } else if (this.e != null) {
            this.e.run();
        }
    }
}
