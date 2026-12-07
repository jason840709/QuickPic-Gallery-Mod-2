package com.alensw.a;

class ak implements Runnable {
    final com.alensw.a.ah a;
    private final boolean b;
    private final com.alensw.a.d c;
    private final com.alensw.bean.CommonFile d;
    private final com.alensw.a.aj e;
    private com.alensw.b.h.a f;
    private android.net.Uri g;

    public ak(com.alensw.a.ah ahVar, com.alensw.a.d dVar, boolean z, com.alensw.a.aj ajVar) {
        this.a = ahVar;
        this.b = z;
        this.c = dVar;
        this.d = null;
        this.e = ajVar;
    }

    public ak(com.alensw.a.ah ahVar, com.alensw.bean.CommonFile commonFile, boolean z, com.alensw.a.aj ajVar) {
        this.a = ahVar;
        this.b = z;
        this.d = commonFile;
        this.c = null;
        this.e = ajVar;
    }

    private com.alensw.b.c.f a(java.io.File file, android.net.Uri uri, int i) {
        if (file != null) {
            try {
                return com.alensw.b.c.f.a(file, true);
            } catch (Throwable failure) {
                if (!(failure instanceof java.io.FileNotFoundException)) return null;
            }
        }
        try {
            if (!com.alensw.b.j.a.d(uri)) {
                return com.alensw.b.c.f.a(com.alensw.a.ah.c(this.a), uri);
            }
            synchronized (this) {
                this.g = uri;
            }
            return new com.alensw.b.c.f(uri, com.alensw.b.j.a.a(com.alensw.a.ah.c(this.a), uri, i));
        } catch (Throwable th2) {
            return null;
        }
    }

    protected void a() {
        android.net.Uri uri;
        java.io.File file;
        char cH;
        com.alensw.b.h.h hVarA;
        com.alensw.a.ThumbnailDiskCache bcVar = io.github.jason840709.quickpic.QuickApp.r;
        com.alensw.b.h.a aVar = this.f;
        long jE = 0;
        if (this.c != null) {
            java.io.File file2 = new java.io.File(this.c.a, this.c.b);
            cH = this.c.c;
            jE = this.c.d > 0 ? this.c.d : com.alensw.jni.JniUtils.fuGetFileTime(file2.getPath());
            file = file2;
            uri = null;
        } else if (this.d != null) {
            String strJ = this.d.j();
            java.io.File file3 = strJ != null ? new java.io.File(strJ) : null;
            android.net.Uri uriI = this.d.i();
            cH = this.d.h();
            jE = this.d.e();
            uri = uriI;
            file = file3;
        } else {
            uri = null;
            file = null;
            cH = 0;
        }
        if (file == null && uri == null) {
            return;
        }
        aVar.c = 0;
        aVar.inPreferredConfig = com.alensw.a.ThumbnailDiskCache.THUMBNAIL_CONFIG;
        com.alensw.b.h.h hVarA2 = file != null ? bcVar.acquireThumbnail(file.getPath(), jE, aVar) : null;
        if (hVarA2 == null && uri != null && !aVar.mCancel) {
            hVarA2 = bcVar.acquireThumbnail(uri, jE, aVar);
        }
        if (hVarA2 != null) {
            if (this.b && hVarA2.g() <= bcVar.thumbnailWidth && hVarA2.h() <= bcVar.thumbnailHeight) {
                hVarA2.m();
                hVarA2 = null;
            } else if (!this.b && ((hVarA2.g() >= bcVar.albumCoverWidth || hVarA2.h() >= bcVar.albumCoverHeight) && (hVarA = hVarA2.a(bcVar.thumbnailWidth, bcVar.thumbnailHeight, bcVar.cropThumbnails, com.alensw.a.ThumbnailDiskCache.THUMBNAIL_CONFIG)) != null)) {
                hVarA2.m();
                hVarA2 = hVarA;
            }
        }
        if (hVarA2 == null && !aVar.mCancel) {
            int i = this.b ? bcVar.albumCoverWidth : bcVar.thumbnailWidth;
            int i2 = this.b ? bcVar.albumCoverHeight : bcVar.thumbnailHeight;
            com.alensw.b.c.f fVarA = a(file, uri, (i * 4) / 3);
            if (fVarA != null) {
                hVarA2 = bcVar.decodeThumbnail(fVarA, (uri == null || !com.alensw.b.j.a.d(uri)) ? cH : 'I', i, i2, jE, aVar);
                fVarA.h();
            }
        }
        if (hVarA2 != null) {
            if (!aVar.mCancel) {
                if (cH == 'V') {
                    com.alensw.ui.d.g gVarA = this.a.a();
                    hVarA2.a(this.b ? bcVar.albumCoverWidth : bcVar.thumbnailWidth, this.b ? bcVar.albumCoverHeight : bcVar.thumbnailHeight, 0.33333334f, gVarA, com.alensw.a.ah.b(this.a));
                    this.a.a(gVarA);
                }
                this.e.onThumbnailDecoded(b(), hVarA2);
            }
            hVarA2.m();
        }
    }

    public Object b() {
        return this.c != null ? this.c : this.d;
    }

    public void c() {
        android.net.Uri uri;
        com.alensw.b.h.a aVar;
        synchronized (this) {
            uri = this.g;
            aVar = this.f;
        }
        if (uri != null) {
            try {
                com.alensw.b.j.a.a(com.alensw.a.ah.c(this.a), this.d.i());
            } catch (Throwable th) {
            }
        }
        if (aVar != null) {
            aVar.requestCancelDecode();
        }
    }

    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj instanceof com.alensw.a.ak) {
            com.alensw.a.ak akVar = (com.alensw.a.ak) obj;
            if (this.c != null) {
                return this.c.equals(akVar.c);
            }
            if (this.d != null) {
                return this.d.equals(akVar.d);
            }
        }
        return false;
    }

    public int hashCode() {
        return this.c != null ? this.c.hashCode() : this.d != null ? this.d.hashCode() : super.hashCode();
    }

    @Override
    public void run() {
        com.alensw.b.h.a aVarE = com.alensw.b.h.a.e();
        synchronized (this) {
            this.f = aVarE;
        }
        com.alensw.a.ah.d(this.a).add(this);
        a();
        com.alensw.a.ah.d(this.a).remove(this);
        synchronized (this) {
            this.f = null;
        }
        com.alensw.b.h.a.a(aVarE);
    }

    public String toString() {
        return "Name=" + (this.c != null ? this.c.b : this.d != null ? this.d.a() : null);
    }
}
