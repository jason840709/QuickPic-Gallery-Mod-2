package com.alensw.bean;

import android.net.Uri;
import android.os.Parcel;
import android.os.Parcelable;
import java.io.File;
import java.util.ArrayList;
import java.util.Iterator;

public class LocalFolder extends CommonFolder {
    public static final Parcelable.Creator CREATOR = new j();
    public String quickpicSearchDirectory;
    protected final String u;
    public ArrayList v;

    public LocalFolder(Parcel parcel, char c) {
        super(parcel, c);
        this.v = null;
        this.u = parcel.readString();
        int i = parcel.readInt();
        for (int i2 = 0; i2 < i; i2++) {
            char c2 = (char) parcel.readInt();
            this.n.add(c2 == 'D' ? new LocalFolder(parcel, c2) : new LocalFile(parcel, c2));
        }
    }

    public LocalFolder(CommonFile commonFile, String str) {
        super(commonFile);
        this.v = null;
        this.u = str;
    }

    public LocalFolder(String str, String str2, int i, long j, long j2) {
        super(str2 != null ? str2 : com.alensw.b.l.b.b(str), i, j, j2, null);
        this.v = null;
        this.u = str;
    }

    @Override
    public int a(Uri uri) {
        if ("file".equals(uri.getScheme())) {
            return super.a(uri);
        }
        String lastPathSegment = uri.getLastPathSegment();
        int size = this.n.size();
        for (int i = 0; i < size; i++) {
            CommonFile commonFile = (CommonFile) this.n.get(i);
            if ((commonFile instanceof LocalFile) && ((LocalFile) commonFile).c.equals(lastPathSegment)) {
                return i;
            }
        }
        return super.a(uri);
    }

    public void a(char c, int i, String str) {
        this.n.ensureCapacity(256);
        if (c != 'D') {
            this.n.add(new LocalFile(c, this.u, str, com.alensw.b.f.c.a(str, c), 5, 0L, i, i));
        } else if (this.v != null) {
            this.v.add(new LocalFolder(com.alensw.b.l.b.b(this.u, str), str, 50, i, i));
        }
    }

    @Override
    public CommonFolder a(boolean includeContents) {
        return b(includeContents);
    }

    public LocalFolder b(boolean z) {
        LocalFolder localFolder = new LocalFolder(this, this.u);
        localFolder.quickpicCursor(quickpicCursor());
        localFolder.l = this.l;
        if (z) {
            localFolder.a((CommonFolder) this, true);
        }
        return localFolder;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof LocalFolder)) {
            return false;
        }
        LocalFolder localFolder = (LocalFolder) obj;
        return this.g == localFolder.g && this.b == localFolder.b && (this.u == localFolder.u || this.u.equals(localFolder.u));
    }

    @Override
    public int hashCode() {
        return this.u.hashCode() + ((int) this.g);
    }

    @Override
    public Uri i() {
        if (this.j == null) {
            this.j = Uri.fromFile(new File(this.u));
        }
        return this.j;
    }

    @Override
    public String j() {
        return this.u;
    }

    @Override
    public void writeToParcel(Parcel parcel, int i) {
        super.writeToParcel(parcel, i);
        parcel.writeString(this.u);
        parcel.writeInt(this.n.size());
        Iterator it = this.n.iterator();
        while (it.hasNext()) {
            ((CommonFile) it.next()).writeToParcel(parcel, i);
        }
    }
}
