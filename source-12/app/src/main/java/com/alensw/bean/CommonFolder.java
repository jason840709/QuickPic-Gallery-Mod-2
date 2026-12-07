package com.alensw.bean;

import android.content.ContentResolver;
import android.database.ContentObserver;
import android.database.Cursor;
import android.net.Uri;
import android.os.Parcel;
import com.alensw.jni.DateSort;
import com.alensw.jni.FolderObservers;
import com.alensw.jni.RustPageList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public class CommonFolder extends CommonFile {
    public static final Comparator o = new a();
    public static final Comparator p = new b();
    public static final Comparator q = new c();
    public static final Comparator r = new d();
    public static final Comparator s = new e();
    public static final Comparator t = new f();
    public int l;
    protected Comparator m;
    protected final ArrayList<CommonFile> n;

    public CommonFolder(Parcel parcel, char c) {
        super(parcel, c);
        this.l = 0;
        this.m = o;
        this.n = new RustPageList();
        quickpicCursor(parcel.readInt());
        this.l = parcel.readInt();
    }

    public CommonFolder(CommonFile commonFile) {
        super(commonFile);
        this.l = 0;
        this.m = o;
        this.n = new RustPageList();
    }

    public CommonFolder(String str, int i, long j, long j2, String str2) {
        super('D', str, "vnd.android.document/directory", i, 0L, j, j2, str2, null);
        this.l = 0;
        this.m = o;
        this.n = new RustPageList();
    }

    public static int a(int i, int i2) {
        return (i << 4) | i2;
    }

    public int a(Uri uri) {
        int size = this.n.size();
        for (int i = 0; i < size; i++) {
            if (((CommonFile) this.n.get(i)).i().equals(uri)) {
                return i;
            }
        }
        return -1;
    }

    public int a(CommonFile commonFile) {
        int iA;
        int iA2 = com.alensw.b.l.b.a(this.n, commonFile, this.m);
        return (iA2 >= 0 || (iA = a(commonFile.i())) == -1) ? iA2 : iA;
    }

    public Cursor a(ContentResolver contentResolver, String str) {
        return null;
    }

    public final CommonFile a(int i) {
        return (i < 0 || i >= this.n.size()) ? CommonFile.a : (CommonFile) this.n.get(i);
    }

    public CommonFolder a(boolean z) {
        CommonFolder commonFolder = new CommonFolder(this);
        commonFolder.quickpicCursor(quickpicCursor());
        commonFolder.l = this.l;
        if (z) {
            commonFolder.a(this, true);
        }
        return commonFolder;
    }

    public void a(int i, CommonFile commonFile) {
        this.n.add(i, commonFile);
    }

    public void a(ContentResolver contentResolver, ContentObserver contentObserver) {
        FolderObservers.register(contentResolver, i(), contentObserver);
    }

    public void a(Cursor cursor, Set set) {
    }

    public void a(CommonFolder commonFolder, boolean z) {
        RustPageList.replaceProvider(quickpicPageList(), commonFolder.quickpicPageList(), commonFolder.a(commonFolder.quickpicCursor()), z);
    }

    public void a(Collection collection) {
        for (Object obj : collection) {
            if (obj instanceof CommonFile) {
                d((CommonFile) obj);
            }
        }
    }

    public Object[] a(ContentResolver contentResolver) {
        return null;
    }

    public int b(CommonFile commonFile) {
        return com.alensw.b.l.b.a(this.n, commonFile, this.m);
    }

    public final Uri b(int i) {
        return (i < 0 || i >= this.n.size()) ? Uri.EMPTY : ((CommonFile) this.n.get(i)).i();
    }

    public void b(ContentResolver contentResolver) {
    }

    public void b(ContentResolver contentResolver, ContentObserver contentObserver) {
        FolderObservers.unregister(contentResolver, i(), contentObserver);
    }

    public void b(Cursor cursor, Set set) {
    }

    public int c(CommonFile commonFile) {
        int iA = a(commonFile);
        if (iA < 0) {
            iA = (-iA) - 1;
        }
        this.n.add(iA, commonFile);
        return iA;
    }

    public boolean c(int i) {
        int size = this.n.size();
        if (i < 0 || i >= size) {
            return false;
        }
        this.n.remove(i);
        int i2 = size - 1;
        if (quickpicCursor() >= i2) {
            quickpicCursor(i2 - 1);
        } else if (quickpicCursor() > i) {
            quickpicCursor(quickpicCursor() - 1);
        }
        return true;
    }

    public boolean d(CommonFile commonFile) {
        int iA = a(commonFile);
        if (iA < 0) {
            return false;
        }
        c(iA);
        return true;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public final int k() {
        return (this.l & 240) >> 4;
    }

    public final int l() {
        return this.l & 15;
    }

    public final boolean m() {
        int i = this.l & 15;
        return i == 3 || i == 1;
    }

    public boolean n() {
        return this.n.isEmpty();
    }

    public int o() {
        return this.n.size();
    }

    public final List p() {
        ArrayList arrayList = new ArrayList(this.n.size());
        for (CommonFile commonFile : n) {
            if (commonFile.h() != 'D') {
                arrayList.add(commonFile);
            }
        }
        return arrayList;
    }

    public Uri q() {
        return Uri.EMPTY;
    }

    public final int quickpicCursor() {
        return quickpicPageList().cursor();
    }

    public final void quickpicCursor(int i) {
        quickpicPageList().cursor(i);
    }

    public final RustPageList quickpicPageList() {
        return (RustPageList) this.n;
    }

    public void r() {
        this.n.clear();
        quickpicCursor(-1);
    }

    /** Keep the reader on the same item after applying the selected sort order. */
    public void s() {
        int order = l();
        switch (order) {
            case 1: m = r; break;
            case 2: m = o; break;
            case 3: m = q; break;
            case 4: m = p; break;
            case 7: m = s; break;
            case 8: m = t; break;
            default: break;
        }
        if (order != 5 && order != 6) m = DateSort.commonComparator(n, order, m);
        CommonFile selected = a(quickpicCursor());
        com.alensw.b.l.b.a(n, m);
        if (selected != null) quickpicCursor(a(selected));
    }

    @Override
    public void writeToParcel(Parcel parcel, int i) {
        super.writeToParcel(parcel, i);
        parcel.writeInt(quickpicCursor());
        parcel.writeInt(this.l);
    }
}
