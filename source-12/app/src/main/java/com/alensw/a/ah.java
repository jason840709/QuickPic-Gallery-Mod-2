package com.alensw.a;

public class ah {
    private static final int a;
    private final android.content.ContentResolver f;
    private final com.alensw.b.k.a b;
    private com.alensw.jni.RustThumbnailQueue rustGridQueue = com.alensw.jni.RustThumbnailQueue.create(a);
    private final java.util.concurrent.ConcurrentHashMap c = new java.util.concurrent.ConcurrentHashMap(256);
    private final java.util.concurrent.ConcurrentLinkedQueue d = new java.util.concurrent.ConcurrentLinkedQueue();
    private final android.graphics.Paint e = new android.graphics.Paint(5);
    private final com.alensw.b.i.c g = new com.alensw.b.i.c(4);

    static {
        a = com.alensw.b.k.a.c > 1 ? 2 : 1;
    }

    public ah(android.content.Context context) {
        this.b=this.rustGridQueue==null?new com.alensw.a.ai(this,a,a+2,256,5):null;
        if (this.b != null) this.b.prestartCoreThread();
        this.e.setColor(-855638017);
        this.f = context.getContentResolver();
    }

    static java.util.concurrent.ConcurrentHashMap a(com.alensw.a.ah ahVar) {
        return ahVar.c;
    }

    static android.graphics.Paint b(com.alensw.a.ah ahVar) {
        return ahVar.e;
    }

    static android.content.ContentResolver c(com.alensw.a.ah ahVar) {
        return ahVar.f;
    }

    static java.util.concurrent.ConcurrentLinkedQueue d(com.alensw.a.ah ahVar) {
        return ahVar.d;
    }

    protected com.alensw.ui.d.g a() {
        com.alensw.ui.d.g gVar;
        synchronized (this.g) {
            gVar = (com.alensw.ui.d.g) this.g.a();
        }
        return gVar == null ? new com.alensw.ui.d.g(0) : gVar;
    }

    public void a(com.alensw.a.d dVar, boolean z, com.alensw.a.aj ajVar) {
        if (dVar == null || this.c.containsKey(dVar)) {
            return;
        }
        com.alensw.a.ak akVar = new com.alensw.a.ak(this, dVar, z, ajVar);
        java.util.concurrent.ConcurrentHashMap<Object, Object> concurrentHashMap = this.c;
        Object objB = akVar.b();
        concurrentHashMap.put(objB, akVar);
        com.alensw.jni.RustThumbnailQueue rustThumbnailQueue = this.rustGridQueue;
        if (rustThumbnailQueue != null) {
            rustThumbnailQueue.submit(concurrentHashMap, objB, akVar);
        } else {
            this.b.execute(akVar);
        }
    }

    public void a(com.alensw.bean.CommonFile commonFile, boolean z, com.alensw.a.aj ajVar) {
        if (commonFile == null || this.c.containsKey(commonFile)) {
            return;
        }
        com.alensw.a.ak akVar = new com.alensw.a.ak(this, commonFile, z, ajVar);
        java.util.concurrent.ConcurrentHashMap<Object, Object> concurrentHashMap = this.c;
        Object objB = akVar.b();
        concurrentHashMap.put(objB, akVar);
        com.alensw.jni.RustThumbnailQueue rustThumbnailQueue = this.rustGridQueue;
        if (rustThumbnailQueue != null) {
            rustThumbnailQueue.submit(concurrentHashMap, objB, akVar);
        } else {
            this.b.execute(akVar);
        }
    }

    protected void a(com.alensw.ui.d.g gVar) {
        synchronized (this.g) {
            this.g.b(gVar);
        }
    }

    public void a(boolean z) {
        com.alensw.jni.RustThumbnailQueue rustThumbnailQueue = this.rustGridQueue;
        if (rustThumbnailQueue != null) {
            rustThumbnailQueue.clearPending();
        } else {
            this.b.a();
        }
        if (!z) {
            return;
        }
        while (true) {
            com.alensw.a.ak akVar = (com.alensw.a.ak) this.d.poll();
            if (akVar == null) {
                return;
            }
            this.c.remove(akVar.b());
            akVar.c();
        }
    }
}
