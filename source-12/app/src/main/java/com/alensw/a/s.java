package com.alensw.a;

/** Folder scan options and persistent positive / negative caches. */
public class s {
    public static final String[] a = {"Android/data/com.facebook.orca/files/stickers", "clockworkmod/blobs", "Pictures/cache", "autonavi/mini_mapv3", "BaiduMap/vmp", "taobao/wvcache"};
    private static final com.alensw.b.k.a d = new com.alensw.b.k.a(2, 2, Integer.MAX_VALUE, 3);
    private static final com.alensw.b.k.a e = new com.alensw.b.k.a(2, 2, Integer.MAX_VALUE, 3);
    private final android.content.Context f;
    private final java.io.File j;
    private final java.io.File k;
    private final String l;
    private com.alensw.a.FolderScanWorker o;
    private final com.alensw.jni.RustPageList quickpicAlbumState = new com.alensw.jni.RustPageList();
    private final com.alensw.a.b h = new com.alensw.a.b(2048);
    private final com.alensw.a.b i = new com.alensw.a.b(2048);
    private final com.alensw.b.c.d m = new com.alensw.b.c.d(4096);
    private String n = "";
    private final com.alensw.a.al g = new com.alensw.a.al();

    public s(android.content.Context context) {
        this.f = context;
        this.j = com.alensw.b.c.b.a(context, "folder_cache");
        this.k = com.alensw.b.c.b.a(context, "folder_cache2");
        this.l = com.alensw.b.c.b.b(context, "others_").getPath();
    }

    private int a(com.alensw.a.al alVar, com.alensw.a.e eVar, boolean z, boolean z2) {
        java.util.HashMap map;
        int i;
        Integer num;
        String path = eVar.getPath();
        if (z2 && eVar.h != null && (num = (Integer) this.m.b(path)) != null) {
            if (num.intValue() == eVar.e && eVar.e != 0) {
                return 0;
            }
            this.m.c(path);
        }
        int i2 = eVar.h != null ? 1 : 0;
        if (z) {
            i2 |= 8;
        }
        int iD = eVar.d();
        boolean z3 = (iD == 2 || iD == 4) ? false : true;
        boolean z4 = com.alensw.a.e.a || eVar.f();
        boolean z5 = iD == 7 || iD == 8;
        java.util.concurrent.Future<?> futureSubmit = null;
        if (z3) {
            futureSubmit = z4 ? d.submit(new com.alensw.a.t(this, z5, path)) : null;
            if (!z4 || !com.alensw.a.am.d(path)) {
                i2 |= 240;
            }
        }
        if (alVar.b(eVar, i2) < 0) {
            return 0;
        }
        java.util.ArrayList arrayList = eVar.i;
        java.util.ArrayList arrayList2 = eVar.h;
        int size = arrayList.size();
        if (size <= 8 && arrayList2 != null) {
            int i3 = size - 1;
            while (i3 >= 0) {
                if (com.alensw.b.f.c.c(((com.alensw.a.d) arrayList.get(i3)).b)) {
                    arrayList.remove(i3);
                    i = size - 1;
                } else {
                    i = size;
                }
                i3--;
                size = i;
            }
        }
        if (z2 && size == 0 && eVar.e != 0 && arrayList2 != null && arrayList2.size() == 0) {
            if (this.m.c() < 4096) {
                this.m.a(path, Integer.valueOf(eVar.e));
            }
        } else if (size > 0) {
            this.m.c(path);
        }
        if (z3 && z4 && size > 0) {
            try {
                map = (java.util.HashMap) futureSubmit.get();
            } catch (Throwable th) {
                th.printStackTrace();
                map = null;
            }
            java.util.HashMap map2 = map == null ? new java.util.HashMap() : map;
            String strE = com.alensw.b.l.b.e(path);
            if (z5) {
                java.util.Iterator it = arrayList.iterator();
                while (it.hasNext()) {
                    com.alensw.a.d dVar = (com.alensw.a.d) it.next();
                    long[] jArr = (long[]) map2.get(dVar.b);
                    if (jArr != null) {
                        dVar.f = jArr[0];
                    } else if (dVar.f == 0) {
                        dVar.f = com.alensw.jni.JniUtils.fuGetFileSize(strE + dVar.b);
                    }
                }
            } else {
                java.util.Iterator it2 = arrayList.iterator();
                while (it2.hasNext()) {
                    com.alensw.a.d dVar2 = (com.alensw.a.d) it2.next();
                    long[] jArr2 = (long[]) map2.get(dVar2.b);
                    if (jArr2 != null) {
                        dVar2.d = (int) jArr2[0];
                        dVar2.e = (int) (jArr2[1] / 1000);
                        if (dVar2.e == 0) {
                            dVar2.e = dVar2.d;
                        }
                    } else if (dVar2.d == 0) {
                        int iFuGetFileTime = com.alensw.jni.JniUtils.fuGetFileTime(strE + dVar2.b);
                        dVar2.d = iFuGetFileTime;
                        dVar2.e = iFuGetFileTime;
                    }
                }
            }
            map2.clear();
        }
        eVar.l();
        return size;
    }

    static int a(com.alensw.a.s sVar, com.alensw.a.al alVar, com.alensw.a.e eVar, boolean z, boolean z2) {
        return sVar.a(alVar, eVar, z, z2);
    }

    static com.alensw.a.b a(com.alensw.a.s sVar) {
        return sVar.h;
    }

    static com.alensw.a.b b(com.alensw.a.s sVar) {
        return sVar.i;
    }

    static java.io.File c(com.alensw.a.s sVar) {
        return sVar.j;
    }

    static com.alensw.b.k.a d() {
        return e;
    }

    static java.io.File d(com.alensw.a.s sVar) {
        return sVar.k;
    }

    static android.content.Context e(com.alensw.a.s sVar) {
        return sVar.f;
    }

    static String f(com.alensw.a.s sVar) {
        return sVar.n;
    }

    static com.alensw.b.c.d g(com.alensw.a.s sVar) {
        return sVar.m;
    }

    static String h(com.alensw.a.s sVar) {
        return sVar.l;
    }

    public int a(com.alensw.a.e eVar, boolean z) {
        if (eVar.h != null) {
            eVar.h.clear();
        } else {
            eVar.h = new com.alensw.jni.RustPageList(128);
        }
        int iA = this.g.a(eVar, z ? 2 : 0);
        if (iA < 0) {
            return 0;
        }
        return iA;
    }

    public void a() {
        if (this.o == null) {
            this.o = new com.alensw.a.FolderScanWorker(this, null);
        }
        this.o.b();
    }

    public void a(int i, android.content.SharedPreferences sharedPreferences) {
        if (quickpicAlbumOptions() != i) {
            quickpicAlbumOptions(i);
            this.m.d();
            this.n = com.alensw.a.al.a((i & 1) != 0, (i & 2) != 0, sharedPreferences);
            this.g.a(this.n);
        }
    }

    public void a(int i, Object obj, android.os.Handler handler) {
        if (this.o != null) {
            this.o.b(i, 0, 0, new Object[]{obj, handler});
        }
    }

    public int b(com.alensw.a.e eVar, boolean z) {
        return a(this.g, eVar, z, false);
    }

    public void b() {
        if (this.o != null) {
            this.o.c();
            this.o = null;
        }
    }

    public void c() {
        if (this.o != null) {
            this.o.a(true);
        }
    }

    public final void quickpicAlbumHidden(boolean z) {
        this.quickpicAlbumState.albumState(0, z ? 1 : 0);
    }

    public final boolean quickpicAlbumHidden() {
        return this.quickpicAlbumState.albumState(0) != 0;
    }

    public final int quickpicAlbumOptions() {
        return this.quickpicAlbumState.albumState(1);
    }

    public final void quickpicAlbumOptions(int i) {
        this.quickpicAlbumState.albumState(1, i);
    }
}
