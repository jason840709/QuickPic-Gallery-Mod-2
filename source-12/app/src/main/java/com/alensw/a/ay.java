package com.alensw.a;

class ay implements Runnable {
    final android.database.Cursor a;
    final boolean b;
    final com.alensw.a.av c;

    ay(com.alensw.a.av avVar, android.database.Cursor cursor, boolean z) {
        this.c = avVar;
        this.a = cursor;
        this.b = z;
    }

    @Override
    public void run() {
        com.alensw.a.av.e(this.c).onFolderLoadCompleted(this.a != null || !com.alensw.a.av.c(this.c).n() ? com.alensw.a.av.c(this.c) : null, this.b ? false : true);
    }
}
