package com.alensw.a;

public class av implements com.alensw.b.k.k {
    private String a = "QueryCursorTask";
    private final boolean b;
    private final java.util.Set c;
    private final boolean d;
    private final boolean e;
    private final String f;
    private final com.alensw.a.az g;
    private final com.alensw.bean.CommonFolder h;
    private final android.content.ContentResolver i;
    private final android.os.Handler j;
    private volatile boolean k;

    public av(android.content.ContentResolver contentResolver, com.alensw.bean.CommonFolder commonFolder, boolean z, java.util.Set set, android.os.Handler handler, com.alensw.a.az azVar) {
        this.b = z;
        this.c = set;
        int iC = commonFolder.c();
        this.d = (268435456 & iC) == 0;
        this.e = (536870912 & iC) == 0;
        this.i = contentResolver;
        this.j = handler;
        this.g = azVar;
        this.h = commonFolder.a(false);
        int iL = commonFolder.l();
        if (this.d && iL == 3) {
            this.f = "datetaken ASC";
        } else if (this.d && iL == 1) {
            this.f = "datetaken DESC";
        } else {
            this.f = null;
        }
    }

    static android.content.ContentResolver a(com.alensw.a.av avVar) {
        return avVar.i;
    }

    static boolean b(com.alensw.a.av avVar) {
        return avVar.e;
    }

    static com.alensw.bean.CommonFolder c(com.alensw.a.av avVar) {
        return avVar.h;
    }

    static String d(com.alensw.a.av avVar) {
        return avVar.a;
    }

    static com.alensw.a.az e(com.alensw.a.av avVar) {
        return avVar.g;
    }

    static android.os.Handler f(com.alensw.a.av avVar) {
        return avVar.j;
    }

    @Override
    public void onTaskCancelled() {
        this.k = true;
    }

    @Override
    public void onTaskDone() {
    }

    public Void c() {
        boolean z;
        Object[] objArrA = this.e ? this.h.a(this.i) : null;
        android.database.Cursor cursorA = this.h.a(this.i, this.f);
        if (cursorA != null) {
            if (!this.k) {
                android.os.Bundle extras = cursorA.getExtras();
                boolean z2 = extras != null && extras.getBoolean("loading");
                if (z2) {
                    this.i.registerContentObserver(android.os.Build.VERSION.SDK_INT >= 19 ? cursorA.getNotificationUri() : this.h.q(), false, new com.alensw.a.aw(this, this.j, objArrA));
                }
                if (this.b) {
                    this.h.a(cursorA, this.c);
                } else {
                    this.h.b(cursorA, this.c);
                }
                cursorA.close();
                z = z2;
            }
            return null;
        }
        z = false;
        if (!this.k) {
            if (com.alensw.jni.DateSort.isCommonDate(this.h.l()) || (this.d && !this.h.m())) {
                this.h.s();
            }
            if (!this.k) {
                this.j.post(new com.alensw.a.ay(this, cursorA, z));
            }
        }
        return null;
    }

    @Override
    public Object call() {
        return c();
    }
}
