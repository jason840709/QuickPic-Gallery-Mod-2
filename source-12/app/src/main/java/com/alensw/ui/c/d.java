package com.alensw.ui.c;

class d extends com.alensw.ui.a.ao {
    final java.io.File a;
    final com.alensw.a.ba b;
    final com.alensw.a.ThumbnailDiskCache c;
    final java.util.HashSet e;
    final java.util.ArrayList f;
    final java.util.ArrayList g;
    final com.alensw.ui.c.c h;

    d(com.alensw.ui.c.c cVar, android.app.Activity activity, java.lang.String str, int i, java.io.File file, com.alensw.a.ba baVar, com.alensw.a.ThumbnailDiskCache bcVar, java.util.HashSet hashSet, java.util.ArrayList arrayList, java.util.ArrayList arrayList2) {
        super(activity, str, i);
        this.h = cVar;
        this.a = file;
        this.b = baVar;
        this.c = bcVar;
        this.e = hashSet;
        this.f = arrayList;
        this.g = arrayList2;
    }

    private boolean a(java.io.File file, long j) {
        long jFuGetAvailBytes = com.alensw.jni.JniUtils.fuGetAvailBytes(file.getPath());
        if (jFuGetAvailBytes > 4194304 + j) {
            return true;
        }
        a("Low available space: " + android.text.format.Formatter.formatFileSize(this.h.f.C, jFuGetAvailBytes));
        return false;
    }

    @Override
    protected void runInBackground() {
        char cH;
        java.lang.String str;
        java.lang.String strA;
        android.net.Uri uriFromFile;
        boolean succeeded;
        com.alensw.a.e.a(this.a);
        java.util.Iterator it = this.h.d.iterator();
        while (it.hasNext()) {
            java.lang.Object next = it.next();
            if (next instanceof com.alensw.a.d) {
                com.alensw.a.d dVar = (com.alensw.a.d) next;
                cH = dVar.c;
                str = dVar.b;
                strA = dVar.a();
                uriFromFile = android.net.Uri.fromFile(new java.io.File(strA));
            } else if (next instanceof com.alensw.bean.CommonFile) {
                com.alensw.bean.CommonFile commonFile = (com.alensw.bean.CommonFile) next;
                java.lang.String strA2 = commonFile.a();
                cH = commonFile.h();
                if (com.alensw.b.f.c.a(strA2) == 0) {
                    strA2 = com.alensw.b.f.c.a(strA2, commonFile.b());
                }
                java.lang.String strJ = commonFile.j();
                uriFromFile = commonFile.i();
                str = strA2;
                strA = strJ;
            } else {
                continue;
            }
            java.io.File file = new java.io.File(this.a, str);
            if (strA == null || !strA.equalsIgnoreCase(file.getPath())) {
                java.io.File fileA = file.exists() ? com.alensw.b.l.b.a(file, (java.lang.String) null) : file;
                if (this.h.b) {
                    int localCopy = com.alensw.jni.RustFileOps.copyLocal(strA, fileA);
                    succeeded = localCopy > 0;
                    if (localCopy < 0) {
                        try {
                            com.alensw.b.c.f fVarA = com.alensw.b.c.f.a(this.h.e, uriFromFile);
                            if (!a(this.a, fVarA.e())) {
                                return;
                            }
                            succeeded = com.alensw.b.l.b.a(fVarA, fileA);
                            try {
                                fVarA.h();
                            } catch (java.lang.Throwable th) {
                                th.printStackTrace();

                            }
                        } catch (java.lang.Throwable th2) {
                            th2.printStackTrace();
                            succeeded = false;
                        }
                    }
                } else {
                    try {
                        succeeded = com.alensw.jni.RustFileOps.move(new java.io.File(strA), fileA);
                    } catch (java.lang.Throwable th3) {
                        succeeded = false;
                        th3.printStackTrace();
                    }
                    if (succeeded && strA != null) {
                        this.b.a(strA, cH, false);
                        this.c.invalidatePath(strA);
                    }
                }
                if (succeeded) {
                    this.e.add(next);
                    this.f.add(fileA.getName());
                } else if (strA != null) {
                    this.g.add(strA);
                }
                com.alensw.b.f.a.a(this.h.f.C, this.h.b ? com.alensw.b.f.b.h : com.alensw.b.f.b.g, cH == 'V' ? "video" : "image");
                if (!d()) {
                    return;
                }
            }
        }
    }

    @Override
    protected void onTaskCompleted() {
        this.h.a.onTransferCompleted(this.h.b, this.e);
        java.lang.String path = this.a.getPath();
        com.alensw.a.e eVarA = io.github.jason840709.quickpic.QuickApp.o.a(this.h.f.C, android.net.Uri.fromFile(this.a));
        if (eVarA != null) {
            io.github.jason840709.quickpic.QuickApp.o.a(eVarA, true);
        }
        if (this.f.size() > 0) {
            io.github.jason840709.quickpic.QuickApp.s.a(path, this.f);
            io.github.jason840709.quickpic.QuickApp.x = false;
            io.github.jason840709.quickpic.QuickApp.q.a(4, path, null);
            return;
        }
        this.g.add(0, path);
        java.util.Iterator it = this.g.iterator();
        while (it.hasNext()) {
            java.lang.String str = (java.lang.String) it.next();
            if (!str.startsWith(com.alensw.a.e.b + java.io.File.separatorChar)) {
                this.h.f.a(str);
                return;
            }
        }
    }
}
