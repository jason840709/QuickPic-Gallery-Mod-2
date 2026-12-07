package com.alensw.a;

/** MediaStore change notification for an active query. */
class aw extends android.database.ContentObserver {
    final Object[] a;
    final com.alensw.a.av b;

    aw(com.alensw.a.av avVar, android.os.Handler handler, Object[] objArr) {
        super(handler);
        this.b = avVar;
        this.a = objArr;
    }

    @Override
    public void onChange(boolean z) {
        super.onChange(z);
        com.alensw.a.av.a(this.b).unregisterContentObserver(this);
        if (com.alensw.a.av.b(this.b)) {
            z = java.util.Arrays.equals(this.a, com.alensw.a.av.c(this.b).a(com.alensw.a.av.a(this.b))) ? false : true;
            android.util.Log.d(com.alensw.a.av.d(this.b), "changed=" + z);
        }
        com.alensw.a.av.f(this.b).post(new com.alensw.a.ax(this, z));
    }
}
