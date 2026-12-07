package com.alensw.a;

/** Lightweight row for a media file in an album. */
public class d {
    public String a;
    public String b;
    public char c;
    public int d;
    public int e;
    public long f;

    public d(java.io.File file, char c, int i) {
        this.a = file.getParent();
        this.b = file.getName();
        this.c = c;
        this.d = i;
        this.e = i;
    }

    public d(String str, String str2, char c, int i, int i2, long j) {
        this.a = str;
        this.b = str2;
        this.c = c;
        this.d = i;
        this.e = i2 == 0 ? i : i2;
        this.f = j;
    }

    public String a() {
        return com.alensw.b.l.b.b(this.a, this.b);
    }

    public void a(com.alensw.a.d dVar) {
        this.a = dVar.a;
        this.b = dVar.b;
        this.c = dVar.c;
        this.d = dVar.d;
        this.e = dVar.e;
    }

    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof com.alensw.a.d)) {
            return false;
        }
        com.alensw.a.d dVar = (com.alensw.a.d) obj;
        return this.d == dVar.d && (this.a == dVar.a || this.a.equals(dVar.a)) && (this.b == dVar.b || this.b.equals(dVar.b));
    }

    public int hashCode() {
        return this.a.hashCode() + this.b.hashCode() + this.d;
    }

    public String toString() {
        return this.a + '/' + this.b;
    }
}
