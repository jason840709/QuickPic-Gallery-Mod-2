package com.alensw.bean;

import android.net.Uri;
import android.os.Parcel;
import android.os.Parcelable;
import java.io.File;

public class LocalFile extends CommonFile {
    public static final Parcelable.Creator CREATOR = new i();
    protected final String k;

    public LocalFile(char c, String str, String str2, String str3, int i, long j, long j2, long j3) {
        super(c, str2, str3, i, j, j2, j3, null, null);
        this.k = str;
    }

    public LocalFile(Parcel parcel, char c) {
        super(parcel, c);
        this.k = parcel.readString();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof LocalFile)) {
            return false;
        }
        LocalFile localFile = (LocalFile) obj;
        return this.g == localFile.g && this.b == localFile.b && (this.c == localFile.c || this.c.equals(localFile.c)) && (this.k == localFile.k || this.k.equals(localFile.k));
    }

    @Override
    public int hashCode() {
        return (this.k != null ? this.k.hashCode() : 0) + this.c.hashCode() + ((int) this.g);
    }

    @Override
    public Uri i() {
        if (this.j == null) {
            this.j = Uri.fromFile(new File(this.k, this.c));
        }
        return this.j;
    }

    @Override
    public String j() {
        return com.alensw.b.l.b.e(this.k) + this.c;
    }

    @Override
    public void writeToParcel(Parcel parcel, int i) {
        super.writeToParcel(parcel, i);
        parcel.writeString(this.k);
    }
}
