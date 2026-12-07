package com.alensw.ui.c;

class cf extends com.alensw.ui.a.ao {
    final java.util.ArrayList a;
    final com.alensw.a.ba b;
    final com.alensw.a.ThumbnailDiskCache c;
    final com.alensw.ui.c.bz e;
    private com.alensw.jni.FolderDelete.Result folderDeleteResult;

    cf(com.alensw.ui.c.bz bzVar, android.app.Activity activity, java.lang.String str, int i, java.util.ArrayList arrayList, com.alensw.a.ba baVar, com.alensw.a.ThumbnailDiskCache bcVar) {
        super(activity, str, arrayList.size());
        this.e = bzVar;
        this.a = arrayList;
        this.b = baVar;
        this.c = bcVar;
    }

    @Override
    protected void runInBackground() {
        java.util.ArrayList arrayList = this.a;
        com.alensw.jni.FolderDelete.Result folderDelete$Result = new com.alensw.jni.FolderDelete.Result(arrayList.size());
        this.folderDeleteResult = folderDelete$Result;
        java.util.Iterator it = arrayList.iterator();
        while (it.hasNext() && com.alensw.jni.FolderDelete.mayContinue(this, folderDelete$Result)) {
            com.alensw.a.e eVar = (com.alensw.a.e) it.next();
            this.b.a(eVar.getPath());
            com.alensw.jni.FolderDelete.deleteOne(this, eVar, folderDelete$Result);
            if (!d()) {
                break;
            }
        }
        java.util.ArrayList arrayList2 = this.a;
        com.alensw.jni.FolderDelete.flush(this, folderDelete$Result);
        folderDelete$Result.settleSelected(arrayList2);
        java.util.Iterator it2 = com.alensw.jni.FolderDelete.snapshot(this.e.l.h(), this.a).iterator();
        while (it2.hasNext()) {
            com.alensw.a.e eVar2 = (com.alensw.a.e) it2.next();
            if (folderDelete$Result.wasDeleted(eVar2)) {
                for (int iJ = eVar2.j() - 1; iJ >= 0; iJ--) {
                    com.alensw.a.d dVarE = eVar2.e(iJ);
                    if (dVarE != null) {
                        this.c.invalidatePath(new java.io.File(eVar2, dVarE.b).getPath());
                    }
                }
            }
        }
    }

    @Override
    protected void onTaskCompleted() {
        com.alensw.jni.FolderDelete.Result folderDelete$Result = this.folderDeleteResult;
        if (folderDelete$Result != null) {
            java.util.Iterator it = com.alensw.jni.FolderDelete.snapshot(this.e.l.h(), this.a).iterator();
            while (it.hasNext()) {
                com.alensw.a.e eVar = (com.alensw.a.e) it.next();
                if (folderDelete$Result.wasDeleted(eVar)) {
                    this.e.l.f(eVar);
                } else if (folderDelete$Result.wasAttempted(eVar)) {
                    if (folderDelete$Result.shouldRequestPermission(eVar)) {
                        this.e.a(eVar.getPath());
                    }
                    this.e.a(eVar, (java.lang.Runnable) null);
                }
            }
            com.alensw.jni.FolderDelete.finish(this, folderDelete$Result);
        }
        com.alensw.ui.c.cx cxVar = this.e.C;
        if (cxVar.q()) {
            cxVar.d(false);
        }
        this.e.j.requestLayout();
    }
}
