package com.alensw.ui.c;

class c implements com.alensw.ui.c.m {
    final com.alensw.ui.c.n a;
    final boolean b;
    final int c;
    final java.util.HashSet d;
    final android.content.ContentResolver e;
    final com.alensw.ui.c.a f;

    c(com.alensw.ui.c.a aVar, com.alensw.ui.c.n nVar, boolean z, int i, java.util.HashSet hashSet, android.content.ContentResolver contentResolver) {
        this.f = aVar;
        this.a = nVar;
        this.b = z;
        this.c = i;
        this.d = hashSet;
        this.e = contentResolver;
    }

    @Override
    public void a(android.content.Intent intent) {
        this.a.onTransferStarted(this.b);
        java.io.File file = new java.io.File(intent.getData().getPath());
        new com.alensw.ui.c.d(this, this.f.C, this.f.g(this.b ? io.quickpic.eink.R.string.copy_to : io.quickpic.eink.R.string.move_to) + ": " + file.getName(), this.c, file, io.github.jason840709.quickpic.QuickApp.s, io.github.jason840709.quickpic.QuickApp.r, new java.util.HashSet(this.c), new java.util.ArrayList(this.c), new java.util.ArrayList(this.c)).c();
    }
}
