package com.alensw.ui.c;

/** Album search controller. Keeps search UI and navigation in Java, and passes matching work to the search bridge. */
public class dc extends com.alensw.ui.c.AlbumListController {
    private java.lang.String B;
    private com.alensw.b.k.d L;
    private android.content.ContentResolver M;
    private java.util.ArrayList quickpicSearchDeleted;
    private java.util.ArrayList quickpicSearchHidden;

    public static android.content.Intent a(android.content.Context context, java.lang.String str, java.lang.String str2) {
        com.alensw.bean.CommonFile mediaStoreFolder = "moments".equals(str2) ? new com.alensw.bean.MediaStoreFolder(0, str, -1879048142, 0L, 0L, null, true, true) : new com.alensw.bean.LocalFolder("/search", str, 268435506, 0L, 0L);
        android.content.Intent intent = new android.content.Intent();
        intent.setData(mediaStoreFolder.i());
        intent.putExtra("QuickPic.folder", mediaStoreFolder);
        intent.putExtra("QuickPic.keyword", str);
        if (str2 != null) {
            intent.putExtra("QuickPic.root_id", str2);
        }
        return intent;
    }

    static java.lang.String a(com.alensw.ui.c.dc dcVar) {
        return dcVar.B;
    }

    private void a(com.alensw.a.d dVar) {
        if (this.H != 0) {
            this.b.sendMessage(this.b.obtainMessage(3010, new com.alensw.bean.LocalFile(dVar.c, dVar.a, dVar.b, com.alensw.b.f.c.a(dVar.b, dVar.c), 5, 0L, dVar.d, dVar.d)));
        }
    }

    static void a(com.alensw.ui.c.dc dcVar, com.alensw.a.d dVar) {
        dcVar.a(dVar);
    }

    static void a(com.alensw.ui.c.dc dcVar, com.alensw.a.e eVar) {
        dcVar.b(eVar);
    }

    static void a(com.alensw.ui.c.dc dcVar, com.alensw.bean.CommonFile commonFile) {
        dcVar.b(commonFile);
    }

    private void b(com.alensw.a.e eVar) {
        com.alensw.a.d dVarE = eVar.e(0);
        if (this.H == 0 || dVarE == null) {
            return;
        }
        com.alensw.bean.LocalFolder localFolder = new com.alensw.bean.LocalFolder(dVarE.a(), eVar.getName(), 268435461, 0L, 0L);
        localFolder.quickpicSearchDirectory = eVar.getPath();
        this.b.sendMessage(this.b.obtainMessage(3010, localFolder));
    }

    private void b(com.alensw.bean.CommonFile commonFile) {
        if (this.H != 0) {
            this.b.sendMessage(this.b.obtainMessage(3010, commonFile));
        }
    }

    @Override
    public void onCreate(android.os.Bundle bundle) {
        super.onCreate(bundle);
        this.B = this.E.getStringExtra("QuickPic.root_id");
        if (this.B == null || this.B.length() == 0) {
            this.B = "folders";
        }
        this.M = this.C.getApplication().getContentResolver();
        com.alensw.b.f.a.a(this.C, com.alensw.b.f.b.i, this.B);
    }

    @Override
    public void openFolder(com.alensw.bean.CommonFolder commonFolder) {
        if (!(commonFolder instanceof com.alensw.bean.LocalFolder)) {
            super.openFolder(commonFolder);
            return;
        }
        java.lang.String strJ = commonFolder.j();
        android.content.Intent intent = new android.content.Intent();
        intent.setData(android.net.Uri.fromFile(new java.io.File(strJ)));
        this.C.a(com.alensw.ui.c.ThumbnailGridController.class, intent, (android.os.Bundle) null);
    }

    @Override
    public void removeFiles(java.util.Collection collection) {
        java.lang.String str;
        java.util.ArrayList arrayList = this.quickpicSearchDeleted;
        if (arrayList == null) {
            arrayList = new java.util.ArrayList();
            this.quickpicSearchDeleted = arrayList;
        }
        for (java.lang.Object obj : collection) {
            if ((obj instanceof com.alensw.bean.LocalFolder) && (str = ((com.alensw.bean.LocalFolder) obj).quickpicSearchDirectory) != null) {
                arrayList.add(android.net.Uri.fromFile(new java.io.File(str)));
            }
        }
        if (arrayList.isEmpty()) {
            super.removeFiles(collection);
            return;
        }
        java.util.ArrayList arrayList2 = new java.util.ArrayList(collection);
        com.alensw.bean.CommonFolder commonFolder = this.currentFolder;
        int i = 0;
        while (true) {
            com.alensw.bean.CommonFolder commonFolder2 = this.currentFolder;
            if (i >= commonFolder2.o()) {
                break;
            }
            com.alensw.bean.CommonFile commonFileA = commonFolder2.a(i);
            i++;
            if (com.alensw.jni.SearchDelete.covered(commonFileA.i(), arrayList) && !arrayList2.contains(commonFileA)) {
                arrayList2.add(commonFileA);
            }
        }
        com.alensw.a.x xVar = io.github.jason840709.quickpic.QuickApp.o;
        java.util.Iterator it = new java.util.ArrayList(xVar.h()).iterator();
        while (it.hasNext()) {
            com.alensw.a.e eVar = (com.alensw.a.e) it.next();
            if (com.alensw.jni.SearchDelete.covered(android.net.Uri.fromFile(eVar), arrayList)) {
                xVar.f(eVar);
            }
        }
        super.removeFiles(arrayList2);
    }

    @Override
    protected boolean onPrepareSelectionMenu(android.view.Menu menu) {
        java.util.ArrayList arrayList = this.quickpicSearchHidden;
        if (arrayList == null) {
            arrayList = new java.util.ArrayList();
            this.quickpicSearchHidden = arrayList;
        }
        java.util.Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            ((android.view.MenuItem) it.next()).setVisible(true);
        }
        arrayList.clear();
        boolean zD = super.onPrepareSelectionMenu(menu);
        java.util.Iterator it2 = this.selectedFiles.iterator();
        while (true) {
            if (!it2.hasNext()) {
                break;
            }
            if (it2.next() instanceof com.alensw.bean.LocalFolder) {
                for (int i = 0; i < menu.size(); i++) {
                    android.view.MenuItem item = menu.getItem(i);
                    int itemId = item.getItemId();
                    if (itemId != io.quickpic.eink.R.id.delete && itemId != 16908319 && item.isVisible()) {
                        this.quickpicSearchHidden.add(item);
                        item.setVisible(false);
                    }
                }
            }
        }
        return zD;
    }

    @Override
    public void onDestroy() {
        if (this.L != null) {
            this.L.cancel(false);
            this.L = null;
        }
        super.onDestroy();
    }

    @Override
    public boolean handleMessage(android.os.Message message) {
        int i = message.what;
        if (i == 3010 && this.quickpicSearchDeleted != null && com.alensw.jni.SearchDelete.covered(((com.alensw.bean.CommonFile) message.obj).i(), this.quickpicSearchDeleted)) {
            return true;
        }
        switch (i) {
            case 3010:
                if (this.H != 0) {
                    com.alensw.bean.CommonFile commonFile = (com.alensw.bean.CommonFile) message.obj;
                    int index = this.currentFolder.b(commonFile);
                    if (index < 0) {
                        this.currentFolder.a(-index - 1, commonFile);
                    }
                    this.imageGrid.requestLayout();
                }
                return true;
            default:
                return super.handleMessage(message);
        }
    }

    @Override
    public void reloadFolder() {
        if (this.L == null) {
            c(true);
            this.imageGrid.setEmptyText(g(io.quickpic.eink.R.string.loading));
            this.L = com.alensw.ui.a.ao.d.a(new com.alensw.ui.c.dd(this, this.E.getStringExtra("QuickPic.keyword")));
        }
    }

    public boolean quickpicSearchFolder(int i) {
        if (this.pickMode != 0 || !"folders".equals(this.B)) {
            return false;
        }
        com.alensw.bean.CommonFile commonFileA = this.currentFolder.a(i);
        return (commonFileA instanceof com.alensw.bean.LocalFolder) && ((com.alensw.bean.LocalFolder) commonFileA).quickpicSearchDirectory != null;
    }

    public boolean quickpicSearchSelectAll() {
        if (this.pickMode != 0 || !"folders".equals(this.B) || !this.imageGrid.d) {
            return false;
        }
        java.util.ArrayList arrayList = new java.util.ArrayList();
        com.alensw.bean.CommonFolder commonFolder = this.currentFolder;
        int iO = commonFolder.o();
        for (int i = 0; i < iO; i++) {
            com.alensw.bean.CommonFile commonFileA = commonFolder.a(i);
            if (commonFileA != null && (commonFileA.h() != 'D' || quickpicSearchFolder(i))) {
                arrayList.add(commonFileA);
            }
        }
        java.util.LinkedHashSet linkedHashSet = this.selectedFiles;
        if (linkedHashSet.containsAll(arrayList)) {
            linkedHashSet.clear();
        } else {
            linkedHashSet.addAll(arrayList);
        }
        this.imageGrid.b();
        updateSelectionMode();
        return true;
    }
}
