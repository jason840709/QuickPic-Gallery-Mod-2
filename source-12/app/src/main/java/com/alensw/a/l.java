package com.alensw.a;

final class l implements java.util.Comparator {
    l() {
    }

    public int a(com.alensw.a.d dVar, com.alensw.a.d dVar2) {
        int i = (int) (dVar.f - dVar2.f);
        return i == 0 ? com.alensw.b.b.b.a.a(dVar.b, dVar2.b) : i;
    }

    @Override
    public int compare(Object obj, Object obj2) {
        return a((com.alensw.a.d) obj, (com.alensw.a.d) obj2);
    }
}
