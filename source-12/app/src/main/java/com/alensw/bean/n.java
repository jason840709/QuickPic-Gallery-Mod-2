package com.alensw.bean;

class n {
    long a;
    String b;

    public n(long j, String str) {
        this.a = j;
        this.b = str == null ? "" : str;
    }

    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        n nVar = (n) obj;
        return this.a == nVar.a && this.b.equals(nVar.b);
    }

    public int hashCode() {
        return ((int) this.a) + this.b.hashCode();
    }
}
