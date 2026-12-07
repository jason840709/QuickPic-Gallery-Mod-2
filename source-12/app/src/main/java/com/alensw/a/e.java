package com.alensw.a;

/** Gallery page model. Rust supplies order, index and generation for backed paths; Java retains the actual media objects. */
public class e extends java.io.File {
    public static final boolean a;
    public static final String b;
    public static final java.util.Comparator j;
    public static final java.util.Comparator k;
    public static final java.util.Comparator l;
    public static final java.util.Comparator m;
    public static final java.util.Comparator n;
    public static final java.util.Comparator o;
    public static final java.util.Comparator p;
    public static final java.util.Comparator q;
    public int d;
    public int e;
    public int f;
    public int g;
    public java.util.ArrayList h;
    public final java.util.ArrayList i;
    private java.util.Comparator r;

    static {
        a = android.os.Build.VERSION.SDK_INT >= 11;
        b = android.os.Environment.getExternalStorageDirectory().getPath();
        j = new com.alensw.a.f();
        k = new com.alensw.a.g();
        l = new com.alensw.a.h();
        m = new com.alensw.a.i();
        n = new com.alensw.a.j();
        o = new com.alensw.a.k();
        p = new com.alensw.a.l();
        q = new com.alensw.a.m();
    }

    public e(java.io.File file, int i) {
        super(file.getPath());
        this.d = 0;
        this.e = 0;
        this.f = -1;
        this.g = 0;
        this.h = null;
        this.i = new com.alensw.jni.RustPageList();
        this.r = j;
        i(i);
    }

    public e(java.io.File file, String str, int i) {
        super(file, str);
        this.d = 0;
        this.e = 0;
        this.f = -1;
        this.g = 0;
        this.h = null;
        this.i = new com.alensw.jni.RustPageList();
        this.r = j;
        i(i);
    }

    public e(String str, int i) {
        super(str);
        this.d = 0;
        this.e = 0;
        this.f = -1;
        this.g = 0;
        this.h = null;
        this.i = new com.alensw.jni.RustPageList();
        this.r = j;
        i(i);
    }

    public static int a(int i, int i2) {
        return (i << 4) | i2;
    }

    public static int a(int i, int i2, int i3) {
        return (i << 8) | (i2 << 4) | i3;
    }

    public static boolean a(java.io.File file) {
        java.io.File file2 = new java.io.File(file, "!qpicfake.jpg");
        return file2.exists() && file2.length() == 0 && com.alensw.b.l.b.c(file2);
    }

    public static boolean a(java.io.File file, com.alensw.a.d dVar, String str) {
        String str2 = dVar.b;
        String strA = com.alensw.b.l.b.a(str2, false);
        if (strA.length() > 0) {
            str = str + "." + strA;
        }
        if (!com.alensw.b.l.b.b(new java.io.File(file, str2), str)) {
            return false;
        }
        dVar.b = str;
        return true;
    }

    private void i(int i) {
        this.g = io.github.jason840709.quickpic.QuickApp.p.c(getPath());
        if (i == -1) {
            n();
        } else {
            this.e = i;
        }
    }

    public final int a() {
        return (this.d >> 4) & 15;
    }

    public final int a(int i) {
        return a(0, i == 0 ? this.g == 0 ? 2 : a ? 6 : 1 : i);
    }

    public int a(int i, String str) {
        com.alensw.a.d dVarE = e(i);
        if (dVarE == null || !a(this, dVarE, str)) {
            return -1;
        }
        h(i);
        return c(dVarE);
    }

    public int a(com.alensw.a.d dVar) {
        int iA;
        if (e() && dVar.d == -1) {
            b(dVar);
        }
        int iA2 = com.alensw.b.l.b.a(this.i, dVar, this.r);
        return (iA2 >= 0 || (iA = a(dVar.b)) == -1) ? iA2 : iA;
    }

    public int a(java.io.File file, char c) {
        return a(new com.alensw.a.d(file, c, -1));
    }

    public int a(String str) {
        int size = this.i.size();
        for (int i = 0; i < size; i++) {
            if (((com.alensw.a.d) this.i.get(i)).b.equals(str)) {
                return i;
            }
        }
        return -1;
    }

    public int a(String str, char c) {
        return a(new com.alensw.a.d(new java.io.File(str), c, -1));
    }

    public void a(char c, int i, long j2, String str) {
        if (c != 'D') {
            this.i.add(new com.alensw.a.d(getPath(), str, c, i, i, j2));
        } else if (this.h != null) {
            this.h.add(new com.alensw.a.e(this, str, i));
        }
    }

    public void a(com.alensw.a.e eVar, boolean z) {
        if (this.d == 0) {
            this.d = eVar.d;
        }
        this.e = eVar.e;
        this.f = eVar.f;
        this.g = eVar.g;
        if (!z) {
            if (quickpicCursor() == -1) {
                quickpicCursor(eVar.quickpicCursor());
                return;
            }
            return;
        }
        com.alensw.a.d dVarE = e(quickpicCursor());
        com.alensw.jni.RustPageList.replaceContents(this.i, eVar.i);
        if (eVar.h != null) {
            this.h = new com.alensw.jni.RustPageList(eVar.h);
        } else {
            this.h = null;
        }
        if (dVarE != null) {
            quickpicCursor(a(dVarE));
        }
    }

    public void a(java.util.Collection collection) {
        for (Object obj : collection) {
            if (obj instanceof com.alensw.a.d) {
                d((com.alensw.a.d) obj);
            }
        }
    }

    public boolean a(com.alensw.a.e eVar, int i) {
        int iJ = j();
        if (iJ != eVar.j()) {
            return false;
        }
        if (i > iJ) {
            i = iJ;
        }
        for (int i2 = 0; i2 < i; i2++) {
            if (!((com.alensw.a.d) this.i.get(i2)).equals(eVar.e(i2))) {
                return false;
            }
        }
        return true;
    }

    public boolean a(boolean z) {
        if (this.f == -1 || z) {
            this.f = com.alensw.b.l.b.h(getPath()) ? 1 : 0;
        }
        return this.f == 1;
    }

    public final int b() {
        return (this.d >> 8) & 15;
    }

    public int b(boolean z) {
        com.alensw.a.d dVarE = e(quickpicCursor());
        k();
        n();
        int iB = io.github.jason840709.quickpic.QuickApp.q.b(this, z);
        if (iB == 1 && o()) {
            iB--;
        }
        if (dVarE != null) {
            if (e() && dVarE.d == -1) {
                b(dVarE);
            }
            quickpicCursor(a(dVarE));
        }
        return iB;
    }

    public final android.net.Uri b(String str) {
        return android.net.Uri.fromFile(new java.io.File(this, str));
    }

    public final String b(int i) {
        return (i < 0 || i >= this.i.size()) ? "" : ((com.alensw.a.d) this.i.get(i)).a();
    }

    public void b(com.alensw.a.d dVar) {
        String strA = dVar.a();
        dVar.d = com.alensw.jni.JniUtils.fuGetFileTime(strA);
        if (f()) {
            dVar.e = (int) (com.alensw.b.h.c.a(strA) / 1000);
        } else {
            dVar.e = dVar.d;
        }
    }

    public int c(com.alensw.a.d dVar) {
        int iA = a(dVar);
        if (iA >= 0) {
            ((com.alensw.a.d) this.i.get(iA)).a(dVar);
            return iA;
        }
        int i = (-iA) - 1;
        this.i.add(i, dVar);
        return i;
    }

    public final java.io.File c(int i) {
        if (i < 0 || i >= this.i.size()) {
            return null;
        }
        return new java.io.File(this, ((com.alensw.a.d) this.i.get(i)).b);
    }

    public final boolean c() {
        int i = (this.d >> 8) & 15;
        if (i != 1) {
            return i == 0 && this.g == 2;
        }
        return true;
    }

    public final int d() {
        return this.d & 15;
    }

    public final android.net.Uri d(int i) {
        return (i < 0 || i >= this.i.size()) ? android.net.Uri.EMPTY : android.net.Uri.fromFile(new java.io.File(this, ((com.alensw.a.d) this.i.get(i)).b));
    }

    public boolean d(com.alensw.a.d dVar) {
        int iA = a(dVar);
        if (iA < 0) {
            return false;
        }
        this.i.remove(iA);
        return true;
    }

    public final com.alensw.a.d e(int i) {
        if (i < 0 || i >= this.i.size()) {
            return null;
        }
        return (com.alensw.a.d) this.i.get(i);
    }

    public final boolean e() {
        int i = this.d & 15;
        return i == 3 || i == 1 || i == 5 || i == 6;
    }

    public final char f(int i) {
        if (i < 0 || i >= this.i.size()) {
            return (char) 0;
        }
        return ((com.alensw.a.d) this.i.get(i)).c;
    }

    public final boolean f() {
        int i = this.d & 15;
        return i == 5 || i == 6;
    }

    public final String g(int i) {
        if (i < 0 || i >= this.i.size()) {
            return null;
        }
        com.alensw.a.d dVar = (com.alensw.a.d) this.i.get(i);
        return com.alensw.b.f.c.a(dVar.b, dVar.c);
    }

    public final boolean g() {
        int i = this.d & 15;
        return i == 2 || i == 4;
    }

    public final boolean h() {
        return this.i.isEmpty() && (this.h == null || this.h.isEmpty());
    }

    public boolean h(int i) {
        int size = this.i.size();
        if (i < 0 || i >= size) {
            return false;
        }
        this.i.remove(i);
        int i2 = size - 1;
        if (quickpicCursor() >= i2) {
            quickpicCursor(i2 - 1);
        } else if (quickpicCursor() > i) {
            quickpicCursor(quickpicCursor() - 1);
        }
        return true;
    }

    public final int i() {
        if (this.h != null) {
            return this.h.size();
        }
        return 0;
    }

    public final int j() {
        return this.i.size();
    }

    public void k() {
        this.i.clear();
        this.h = null;
        quickpicCursor(-1);
        this.e = 0;
        this.f = -1;
    }

    public void l() {
        switch (d()) {
            case 1:
                this.r = m;
                break;
            case 2:
                this.r = j;
                break;
            case 3:
                this.r = l;
                break;
            case 4:
                this.r = k;
                break;
            case 5:
                this.r = n;
                break;
            case 6:
                this.r = o;
                break;
            case 7:
                this.r = p;
                break;
            case 8:
                this.r = q;
                break;
        }
        this.r = com.alensw.jni.DateSort.localComparator(this.i, d(), this.r);
        com.alensw.a.d dVarE = e(quickpicCursor());
        com.alensw.b.l.b.a(this.i, this.r);
        if (dVarE != null) {
            quickpicCursor(a(dVarE));
        }
    }

    public final boolean m() {
        return this.e != com.alensw.jni.JniUtils.fuGetFileTime(getPath());
    }

    public void n() {
        this.e = com.alensw.jni.JniUtils.fuGetFileTime(getPath());
    }

    public boolean o() {
        java.io.File file = new java.io.File(this, "!qpicfake.jpg");
        boolean z = file.exists() && file.length() == 0;
        if (z && this.i.size() == 1 && "!qpicfake.jpg".equals(e(0).b)) {
            h(0);
        }
        return z;
    }

    public boolean p() {
        java.io.File file = new java.io.File(this, "!qpicfake.jpg");
        return file.exists() || com.alensw.b.l.b.b(file);
    }

    public final int quickpicCursor() {
        return quickpicPageList().cursor();
    }

    public final void quickpicCursor(int i) {
        quickpicPageList().cursor(i);
    }

    public final com.alensw.jni.RustPageList quickpicPageList() {
        return (com.alensw.jni.RustPageList) this.i;
    }

    /** Original a(char,int,long,String) row construction, transported as one JNI batch. */
    public void quickpicScanBatch(char[] names,long[] rows) {
        java.util.ArrayList media=new java.util.ArrayList(rows.length/4);
        java.util.ArrayList folders=this.h==null?null:new java.util.ArrayList();
        int offset=0;
        try {
            for(int column=0;column<rows.length;column+=4){
                int length=(int)rows[column+3];String name=new String(names,offset,length);offset+=length;
                char kind=(char)rows[column];int time=(int)rows[column+1];long size=rows[column+2];
                if(kind!='D')media.add(new com.alensw.a.d(getPath(),name,kind,time,time,size));
                else if(folders!=null)folders.add(new com.alensw.a.e(this,name,time));
            }
        } finally {
            this.i.addAll(media);
            if(folders!=null)this.h.addAll(folders);
        }
    }
}
