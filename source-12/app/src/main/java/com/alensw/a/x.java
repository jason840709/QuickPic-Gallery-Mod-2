package com.alensw.a;

/** Album repository. Owns Java folder objects and refresh listeners while delegating supported ordering to Rust. */
public class x {
    public static final java.util.Comparator b = new com.alensw.a.y();
    public static final java.util.Comparator c = new com.alensw.a.z();
    public static final java.util.Comparator d = new com.alensw.a.aa();
    public static final java.util.Comparator e = new com.alensw.a.ab();
    public static final java.util.Comparator f = new com.alensw.a.ac();
    public static final java.util.Comparator g = new com.alensw.a.ad();
    public static final java.util.Comparator h = new com.alensw.a.ae();
    public static final java.util.Comparator i = new com.alensw.a.af();
    public static final java.util.Comparator j = new com.alensw.a.ag();
    protected java.util.Comparator a = d;
    private final java.util.ArrayList l = new com.alensw.jni.RustAlbumList(256);

    public static final int a(com.alensw.a.e eVar, com.alensw.a.e eVar2) {
        String path = eVar.getPath();
        String path2 = eVar2.getPath();
        if (path.length() == path2.length() && path.equalsIgnoreCase(path2)) {
            return 0;
        }
        return com.alensw.b.b.b.a.a(path, path2);
    }

    public static int a(boolean z, int i2, int i3) {
        return (z ? 65536 : 0) | (i3 << 8) | i2;
    }

    public static final int b(com.alensw.a.e eVar, com.alensw.a.e eVar2) {
        int iA = a(eVar, eVar2);
        if (iA == 0) {
            return iA;
        }
        int i2 = eVar.e - eVar2.e;
        if (i2 == 0) {
            i2 = iA;
        }
        return i2;
    }

    public static final int c(com.alensw.a.e eVar, com.alensw.a.e eVar2) {
        int iA = a(eVar, eVar2);
        if (iA == 0) {
            return iA;
        }
        int iA2 = com.alensw.b.b.b.a.a(eVar.getName(), eVar2.getName());
        if (iA2 == 0) {
            iA2 = iA;
        }
        return iA2;
    }

    public static final int d(com.alensw.a.e eVar, com.alensw.a.e eVar2) {
        int iA = a(eVar, eVar2);
        if (iA == 0) {
            return iA;
        }
        int i2 = eVar.j() > 0 ? 0 : 1;
        int i3 = eVar2.j() <= 0 ? 1 : 0;
        if (i2 != i3) {
            return i2 - i3;
        }
        int iA2 = com.alensw.b.b.b.a.a(eVar.getName(), eVar2.getName());
        if (iA2 == 0) {
            iA2 = iA;
        }
        return iA2;
    }

    public static final int e(com.alensw.a.e eVar, com.alensw.a.e eVar2) {
        int i2 = 1;
        int iB = eVar.b();
        int iB2 = eVar2.b();
        int i3 = (iB == 1 || (iB == 0 && eVar.g == 2)) ? 0 : 1;
        if (iB2 == 1 || (iB2 == 0 && eVar2.g == 2)) {
            i2 = 0;
        }
        return i3 - i2;
    }

    public final int a() {
        return quickpicAlbumOrder() & 255;
    }

    public int a(int i2, String str) {
        if (i2 < 0 || i2 >= this.l.size()) {
            return -1;
        }
        com.alensw.a.e eVar = (com.alensw.a.e) this.l.get(i2);
        java.io.File parentFile = eVar.getParentFile();
        if (parentFile == null) {
            return -1;
        }
        com.alensw.a.e eVar2 = new com.alensw.a.e(parentFile, str, 0);
        try {
            if (!eVar2.exists()) {
                if (com.alensw.b.l.b.b(eVar, str)) {
                    eVar2.a(eVar, true);
                    c(i2);
                    return d(eVar2);
                }
            }
            return -1;
        } catch (Throwable th) {
            return -1;
        }
    }

    public int a(com.alensw.a.e eVar) {
        int iA = com.alensw.b.l.b.a(this.l, eVar, this.a);
        if (iA < 0 && quickpicAlbumList().hasPath(eVar.getPath().toLowerCase().hashCode())) {
            android.util.Log.w("Gallery", "not found: " + eVar.getPath());
            int iC = c(eVar);
            if (iC >= 0) {
                return iC;
            }
        }
        return iA;
    }

    public com.alensw.a.e a(android.content.Context context, android.net.Uri uri) {
        com.alensw.a.e eVar;
        String strA = io.github.jason840709.quickpic.QuickApp.s.a(uri);
        if (strA == null) {
            return null;
        }
        java.io.File file = new java.io.File(strA);
        boolean zIsDirectory = file.isDirectory();
        if (zIsDirectory) {
            eVar = new com.alensw.a.e(strA, -1);
        } else {
            String parent = file.getParent();
            eVar = parent != null ? new com.alensw.a.e(parent, -1) : null;
        }
        if (eVar == null) {
            return null;
        }
        eVar.d = com.alensw.a.q.a(context).a(eVar);
        int iA = a(eVar);
        if (iA < 0) {
            return eVar;
        }
        com.alensw.a.e eVarB = b(iA);
        if (zIsDirectory) {
            eVarB.quickpicCursor(-1);
            return eVarB;
        }
        if (!strA.equals(eVarB.b(eVarB.quickpicCursor()))) {
            char cA = com.alensw.b.f.c.a(strA);
            if (cA == 0) {
                cA = 'I';
            }
            eVarB.quickpicCursor(eVarB.a(file, cA));
            if (eVarB.quickpicCursor() < 0) {
                eVarB.quickpicCursor(eVarB.c(new com.alensw.a.d(file, cA, -1)));
            }
        }
        return eVarB;
    }

    public void a(int i2) {
        quickpicAlbumList().albumState(2, i2);
        boolean zB = b();
        java.util.Comparator comparator = this.a;
        switch (c()) {
            case 1:
                this.a = zB ? h : d;
                break;
            case 2:
                this.a = zB ? i : e;
                break;
            case 3:
                this.a = b;
                break;
            case 4:
                this.a = c;
                break;
            case 5:
                this.a = f;
                break;
            case 6:
                this.a = g;
                break;
        }
        this.a = com.alensw.jni.DateSort.folderComparator(this.l, c(), this.a);
        if (this.a != comparator) {
            i();
        }
    }

    public void a(com.alensw.a.e eVar, boolean z) {
        eVar.n();
        if (d()) {
            i();
        }
        if (eVar.h()) {
            f(eVar);
        } else if (z) {
            io.github.jason840709.quickpic.QuickApp.v.c(eVar);
        }
    }

    public boolean a(boolean z) {
        boolean z2;
        boolean z3 = false;
        int size = this.l.size() - 1;
        while (size >= 0) {
            if (((com.alensw.a.e) this.l.get(size)).a(z)) {
                c(size);
                z2 = true;
            } else {
                z2 = z3;
            }
            size--;
            z3 = z2;
        }
        return z3;
    }

    public int b(com.alensw.a.e eVar) {
        return com.alensw.b.l.b.a(this.l, eVar, this.a);
    }

    public final com.alensw.a.e b(int i2) {
        if (i2 < 0 || i2 >= this.l.size()) {
            return null;
        }
        return (com.alensw.a.e) this.l.get(i2);
    }

    public final boolean b() {
        return ((quickpicAlbumOrder() >> 16) & 255) != 0;
    }

    public final int c() {
        return (quickpicAlbumOrder() >> 8) & 255;
    }

    public int c(com.alensw.a.e eVar) {
        int size = this.l.size();
        for (int i2 = 0; i2 < size; i2++) {
            if (a((com.alensw.a.e) this.l.get(i2), eVar) == 0) {
                return i2;
            }
        }
        return -1;
    }

    public com.alensw.a.e c(int i2) {
        if (i2 < 0 || i2 >= this.l.size()) {
            return null;
        }
        com.alensw.a.e eVar = (com.alensw.a.e) this.l.remove(i2);
        quickpicAlbumList().removePath(eVar.getPath().toLowerCase().hashCode());
        io.github.jason840709.quickpic.QuickApp.v.c(eVar);
        return eVar;
    }

    public int d(com.alensw.a.e eVar) {
        int iA;
        if (eVar.j() == 1) {
            eVar.o();
        }
        int iA2 = a(eVar);
        if (iA2 >= 0) {
            com.alensw.a.e eVar2 = (com.alensw.a.e) this.l.get(iA2);
            if (eVar2.d != eVar.d && eVar.d != 0) {
                eVar2.d = eVar.d;
                com.alensw.a.q.a(io.github.jason840709.quickpic.QuickApp.a()).b(eVar2);
            }
            this.l.remove(iA2);
            quickpicAlbumList().removePath(eVar2.getPath().toLowerCase().hashCode());
            if (!eVar.a(eVar2, 4)) {
                io.github.jason840709.quickpic.QuickApp.v.c(eVar2);
            }
            iA = a(eVar);
        } else {
            iA = iA2;
        }
        if (iA < 0) {
            iA = (-iA) - 1;
            this.l.add(iA, eVar);
        }
        quickpicAlbumList().insertPath(eVar.getPath().toLowerCase().hashCode());
        return iA;
    }

    public final boolean d() {
        return com.alensw.jni.DateSort.isFolderDate(c());
    }

    public final int e() {
        return quickpicAlbumOrder();
    }

    public void e(com.alensw.a.e eVar) {
        f(eVar);
        String path = eVar.getPath();
        for (int size = this.l.size() - 1; size >= 0; size--) {
            if (com.alensw.b.l.b.c(path, ((com.alensw.a.e) this.l.get(size)).getPath())) {
                c(size);
            }
        }
    }

    public final int f() {
        return this.l.size();
    }

    public com.alensw.a.e f(com.alensw.a.e eVar) {
        int iA = a(eVar);
        if (iA < 0 || iA >= this.l.size()) {
            return null;
        }
        return c(iA);
    }

    public void g() {
        java.util.Iterator it = this.l.iterator();
        while (it.hasNext()) {
            ((com.alensw.a.e) it.next()).k();
        }
        this.l.clear();
        quickpicAlbumList().clearPaths();
    }

    public final java.util.ArrayList h() {
        return quickpicAlbumList().stableSnapshot();
    }

    public void i() {
        com.alensw.jni.RustAlbumList.sort(this.l, this.a);
    }

    public final com.alensw.jni.RustAlbumList quickpicAlbumList() {
        return (com.alensw.jni.RustAlbumList) this.l;
    }

    public final int quickpicAlbumOrder() {
        return quickpicAlbumList().albumState(2);
    }
}
