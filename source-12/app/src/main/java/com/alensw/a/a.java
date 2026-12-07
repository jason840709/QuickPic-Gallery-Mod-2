package com.alensw.a;

/** Timestamp and entry-count pair used by the folder cache. */
class a {
    int a;
    int b;

    public a(int i, int i2) {
        this.a = i;
        this.b = i2;
    }

    public boolean equals(Object obj) {
        if (!(obj instanceof com.alensw.a.a)) {
            return false;
        }
        com.alensw.a.a aVar = (com.alensw.a.a) obj;
        return this.a == aVar.a && this.b == aVar.b;
    }
}
