package com.alensw.bean;

import android.net.Uri;
import android.os.Parcel;
import android.os.Parcelable;

public class CommonFile implements Parcelable {
    public static CommonFile a = new CommonFile((char) 0, "", "", 0, 0, 0, 0, null, Uri.EMPTY);
    protected final char b;
    protected final String c;
    protected final String d;
    protected final int e;
    protected final long f;
    protected long g;
    protected long h;
    protected String i;
    protected Uri j;

    public CommonFile(char c, String str, String str2, int i, long j, long j2, long j3, String str3, Uri uri) {
        this.b = c;
        this.c = str == null ? "" : str;
        this.d = str2;
        this.e = i;
        this.f = j;
        this.g = j2;
        this.h = j3 == 0 ? j2 : j3;
        this.i = str3;
        this.j = uri;
    }

    public CommonFile(Parcel parcel, char c) {
        this.b = c;
        this.c = parcel.readString();
        this.d = parcel.readString();
        this.e = parcel.readInt();
        this.f = parcel.readLong();
        this.g = parcel.readLong();
        this.h = parcel.readLong();
        this.i = parcel.readString();
    }

    public CommonFile(CommonFile commonFile) {
        this.b = commonFile.b;
        this.c = commonFile.c;
        this.d = commonFile.d;
        this.e = commonFile.e;
        this.f = commonFile.f;
        this.g = commonFile.g;
        this.h = commonFile.h;
        this.i = commonFile.i;
        this.j = commonFile.j;
    }

    public static char a(String str, String str2) {
        if (str == null) {
            return com.alensw.b.f.c.a(str2);
        }
        if (str.startsWith("image/")) {
            return 'I';
        }
        if (str.startsWith("video/")) {
            return 'V';
        }
        if ("vnd.android.document/directory".equals(str)) {
            return 'D';
        }
        if (str.startsWith("audio/")) {
            return 'A';
        }
        return com.alensw.b.f.c.a(str2);
    }

    public String a() {
        return this.c;
    }

    public void a(long j, long j2) {
        this.g = j;
        this.h = j2;
    }

    public String b() {
        return this.d;
    }

    public int c() {
        return this.e;
    }

    public long d() {
        return this.f;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public long e() {
        return this.g;
    }

    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof CommonFile)) {
            return false;
        }
        CommonFile commonFile = (CommonFile) obj;
        if (this.g != commonFile.g || this.b != commonFile.b) {
            return false;
        }
        Uri uriI = i();
        Uri uriI2 = commonFile.i();
        return uriI == uriI2 || uriI.equals(uriI2);
    }

    public long f() {
        return this.h;
    }

    public String g() {
        return this.i;
    }

    public char h() {
        return this.b;
    }

    public int hashCode() {
        return i().hashCode() + ((int) this.g) + this.b;
    }

    public Uri i() {
        return this.j != null ? this.j : Uri.EMPTY;
    }

    public String j() {
        return null;
    }

    @Override
    public void writeToParcel(Parcel parcel, int i) {
        parcel.writeInt(this.b);
        parcel.writeString(this.c);
        parcel.writeString(this.d);
        parcel.writeInt(this.e);
        parcel.writeLong(this.f);
        parcel.writeLong(this.g);
        parcel.writeLong(this.h);
        parcel.writeString(this.i);
    }
}
