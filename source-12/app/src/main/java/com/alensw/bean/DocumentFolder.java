package com.alensw.bean;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.os.Parcel;
import android.os.Parcelable;
import java.util.Iterator;
import java.util.Set;

public class DocumentFolder extends CommonFolder {
    protected final String u;
    protected final String v;
    private Uri x;
    public static final String[] w = {"document_id", "_display_name", "mime_type", "flags", "_size", "last_modified", "datetaken", "comment"};
    public static final Parcelable.Creator CREATOR = new h();

    public DocumentFolder(Parcel parcel, char c) {
        super(parcel, c);
        this.u = parcel.readString();
        this.v = parcel.readString();
        int i = parcel.readInt();
        for (int i2 = 0; i2 < i; i2++) {
            char c2 = (char) parcel.readInt();
            this.n.add(c2 == 'D' ? new DocumentFolder(parcel, c2) : new DocumentFile(parcel, c2));
        }
    }

    public DocumentFolder(CommonFile commonFile, String str, String str2) {
        super(commonFile);
        this.u = str;
        this.v = str2 == null ? "" : str2;
    }

    public DocumentFolder(String str, String str2, String str3, int i, long j, long j2, String str4) {
        super(str3, i, j, j2, str4);
        this.u = str;
        this.v = str2 == null ? "" : str2;
    }

    @Override
    public int a(Uri uri) {
        if (!this.u.equals(uri.getAuthority())) {
            return super.a(uri);
        }
        try {
            String strB = com.alensw.b.j.a.b(uri);
            int size = this.n.size();
            for (int i = 0; i < size; i++) {
                CommonFile commonFile = (CommonFile) this.n.get(i);
                if ((commonFile instanceof DocumentFile) && ((DocumentFile) commonFile).l.equals(strB)) {
                    return i;
                }
            }
            return super.a(uri);
        } catch (Throwable th) {
            return super.a(uri);
        }
    }

    @Override
    public Cursor a(ContentResolver contentResolver, String str) {
        return contentResolver.query(q(), w, null, null, str);
    }

    @Override
    public void a(Cursor cursor, Set set) {
        if (cursor.moveToFirst()) {
            do {
                String string = cursor.getString(0);
                String string2 = cursor.getString(1);
                String string3 = cursor.getString(2);
                int i = cursor.getInt(3);
                long j = cursor.getLong(4) / 1000;
                long j2 = cursor.getLong(5) / 1000;
                String string4 = cursor.getString(6);
                if ((set == null || !set.contains(string)) && CommonFile.a(string3, string2) == 'D') {
                    this.n.add(new DocumentFolder(this.u, string, string2, i, j, j2, string4));
                }
            } while (cursor.moveToNext());
        }
    }

    @Override
    public Object[] a(ContentResolver resolver) {
        Cursor cursor;
        try {
            cursor = resolver.query(i(), new String[]{"_size", "last_modified"}, null, null, null);
        } catch (Throwable ignored) {
            return null;
        }
        if (cursor == null) return null;
        try {
            return cursor.moveToNext() ? new Object[]{cursor.getLong(0), cursor.getLong(1)} : null;
        } finally {
            cursor.close();
        }
    }

    @Override
    public CommonFolder a(boolean includeContents) {
        return b(includeContents);
    }

    public DocumentFolder b(boolean z) {
        DocumentFolder documentFolder = new DocumentFolder(this, this.u, this.v);
        documentFolder.quickpicCursor(quickpicCursor());
        documentFolder.l = this.l;
        if (z) {
            documentFolder.a((CommonFolder) this, true);
        }
        return documentFolder;
    }

    @Override
    public void b(ContentResolver contentResolver) {
        com.alensw.b.j.a.a(contentResolver, q());
    }

    @Override
    public void b(Cursor cursor, Set set) {
        if (cursor.moveToFirst()) {
            int size = this.n.size();
            int count = cursor.getCount();
            if (count > 0) {
                this.n.ensureCapacity(size + count);
            }
            do {
                String string = cursor.getString(0);
                String string2 = cursor.getString(1);
                String string3 = cursor.getString(2);
                int i = cursor.getInt(3);
                long j = cursor.getLong(4);
                long j2 = cursor.getLong(5) / 1000;
                long j3 = cursor.getLong(6) / 1000;
                String string4 = cursor.getString(7);
                if (set == null || !set.contains(string)) {
                    char cA = CommonFile.a(string3, string2);
                    this.n.add(cA == 'D' ? new DocumentFolder(this.u, string, string2, i, j2, j3, string4) : new DocumentFile(cA, this.u, string, string2, string3, i, j, j2, j3, string4));
                }
            } while (cursor.moveToNext());
        }
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof DocumentFolder)) {
            return false;
        }
        DocumentFolder documentFolder = (DocumentFolder) obj;
        return this.g == documentFolder.g && this.b == documentFolder.b && (this.v == documentFolder.v || this.v.equals(documentFolder.v));
    }

    @Override
    public int hashCode() {
        return this.v.hashCode() + ((int) this.g) + this.b;
    }

    @Override
    public Uri i() {
        if (this.j == null) {
            this.j = com.alensw.b.j.a.c(this.u, this.v);
        }
        return this.j;
    }

    @Override
    public Uri q() {
        if (this.x == null) {
            this.x = com.alensw.b.j.a.a(i());
        }
        return this.x;
    }

    public String t() {
        return this.v;
    }

    @Override
    public void writeToParcel(Parcel parcel, int i) {
        super.writeToParcel(parcel, i);
        parcel.writeString(this.u);
        parcel.writeString(this.v);
        parcel.writeInt(this.n.size());
        Iterator it = this.n.iterator();
        while (it.hasNext()) {
            ((CommonFile) it.next()).writeToParcel(parcel, i);
        }
    }
}
