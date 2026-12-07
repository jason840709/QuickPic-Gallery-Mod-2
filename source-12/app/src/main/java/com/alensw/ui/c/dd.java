package com.alensw.ui.c;

class dd implements com.alensw.b.k.k, com.alensw.jni.RustSearch.Host {
    final com.alensw.ui.c.dc a;
    private volatile boolean b;
    private final java.lang.String c;
    private final java.util.regex.Pattern d;
    private final java.util.ArrayList e;
    private final com.alensw.bean.CommonFolder f;

    public dd(com.alensw.ui.c.dc dcVar, java.lang.String str) {
        this.a = dcVar;
        str = str == null ? "" : str;
        this.c = str.toLowerCase();
        this.d = java.util.regex.Pattern.compile(str, 2);
        if ("moments".equals(com.alensw.ui.c.dc.a(dcVar))) {
            this.e = null;
            this.f = new com.alensw.bean.MediaStoreRoot(dcVar.g(io.quickpic.eink.R.string.local_moments), "*/*").l();
        } else {
            this.e = io.github.jason840709.quickpic.QuickApp.o.h();
            this.f = null;
        }
    }

    private int a(com.alensw.bean.CommonFolder commonFolder) {
        java.lang.Integer numTryProvider = com.alensw.jni.RustSearch.tryProvider(this, commonFolder, this.c, this.d);
        if (numTryProvider != null) {
            return numTryProvider.intValue();
        }
        int i = 0;
        int iO = commonFolder.o();
        for (int i2 = 0; i2 < iO; i2++) {
            com.alensw.bean.CommonFile commonFileA = commonFolder.a(i2);
            if (commonFileA != null) {
                if (a(commonFileA.a())) {
                    com.alensw.ui.c.dc.a(this.a, commonFileA);
                }
                if (a(commonFileA.g())) {
                    com.alensw.ui.c.dc.a(this.a, commonFileA);
                    i++;
                }
            }
            if (this.b) {
                break;
            }
        }
        return i;
    }

    private int a(java.util.ArrayList arrayList) {
        int i;
        java.lang.Integer numTryLocal = com.alensw.jni.RustSearch.tryLocal(this, arrayList, this.c, this.d);
        if (numTryLocal != null) {
            return numTryLocal.intValue();
        }
        java.util.Iterator it = arrayList.iterator();
        int i2 = 0;
        while (true) {
            if (!it.hasNext()) {
                i = i2;
                break;
            }
            com.alensw.a.e eVar = (com.alensw.a.e) it.next();
            if (a(eVar.getName())) {
                com.alensw.ui.c.dc.a(this.a, eVar);
                i = i2 + 1;
            } else {
                i = i2;
            }
            if (this.b) {
                break;
            }
            i2 = i;
        }
        java.util.Iterator it2 = arrayList.iterator();
        do {
            int i3 = i;
            if (!it2.hasNext()) {
                return i3;
            }
            com.alensw.a.e eVar2 = (com.alensw.a.e) it2.next();
            int iJ = eVar2.j();
            int i4 = 0;
            while (true) {
                if (i4 >= iJ) {
                    i = i3;
                    break;
                }
                com.alensw.a.d dVarE = eVar2.e(i4);
                if (dVarE != null && a(dVarE.b)) {
                    com.alensw.ui.c.dc.a(this.a, dVarE);
                    i3++;
                }
                if (this.b) {
                    i = i3;
                    break;
                }
                i4++;
            }
        } while (!this.b);
        return i;
    }

    private boolean a(java.lang.String str) {
        if (str == null || str.length() == 0) {
            return false;
        }
        return str.toLowerCase().contains(this.c) || this.d.matcher(str).matches();
    }

    @Override
    public void onTaskCancelled() {
        this.b = true;
    }

    @Override
    public void onTaskDone() {
        this.a.b.post(new com.alensw.ui.c.de(this));
    }

    public java.lang.Void c() {
        if (this.e != null) {
            a(this.e);
            return null;
        }
        if (this.f == null) {
            return null;
        }
        a(this.f);
        return null;
    }

    @Override
    public java.lang.Object call() {
        return c();
    }

    @Override
    public void searchAlbum(com.alensw.a.e eVar) {
        com.alensw.ui.c.dc.a(this.a, eVar);
    }

    @Override
    public boolean searchCanceled() {
        return this.b;
    }

    @Override
    public void searchCommon(com.alensw.bean.CommonFile commonFile) {
        com.alensw.ui.c.dc.a(this.a, commonFile);
    }

    @Override
    public void searchPicture(com.alensw.a.d dVar) {
        com.alensw.ui.c.dc.a(this.a, dVar);
    }
}
