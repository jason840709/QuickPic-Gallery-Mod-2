package com.alensw.bean;

import android.net.Uri;
import android.os.Parcel;
import android.os.Parcelable;

public class DocumentFile extends CommonFile {
    public static final Parcelable.Creator CREATOR = new g();
    protected final String k;
    protected final String l;

    public DocumentFile(char c, String str, String str2, String str3, String str4, int i, long j, long j2, long j3, String str5) {
        super(c, str3, str4, i, j, j2, j3, str5, null);
        this.k = str;
        this.l = str2 == null ? "" : str2;
    }

    public DocumentFile(char c, String str, String str2, String str3, String str4, int i, long j, long j2, long j3, String str5, Uri uri) {
        super(c, str3, str4, i, j, j2, j3, str5, uri);
        this.k = str;
        this.l = str2 == null ? "" : str2;
    }

    public DocumentFile(Parcel parcel, char c) {
        super(parcel, c);
        this.k = parcel.readString();
        this.l = parcel.readString();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof DocumentFile)) {
            return false;
        }
        DocumentFile documentFile = (DocumentFile) obj;
        return this.g == documentFile.g && this.b == documentFile.b && (this.l == documentFile.l || this.l.equals(documentFile.l));
    }

    @Override
    public int hashCode() {
        return this.l.hashCode() + ((int) this.g) + this.b;
    }

    @Override
    public Uri i() {
        if (this.j == null) {
            this.j = com.alensw.b.j.a.c(this.k, this.l);
        }
        return this.j;
    }

    public String k() {
        return this.l;
    }

    @Override
    public void writeToParcel(Parcel parcel, int i) {
        super.writeToParcel(parcel, i);
        parcel.writeString(this.k);
        parcel.writeString(this.l);
    }
}
