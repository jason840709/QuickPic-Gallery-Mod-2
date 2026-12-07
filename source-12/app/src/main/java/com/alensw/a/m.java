package com.alensw.a;

final class m implements java.util.Comparator {
    m() {
    }

    public int a(com.alensw.a.d dVar, com.alensw.a.d dVar2) {
        int i = (int) (dVar2.f - dVar.f);
        return i == 0 ? com.alensw.b.b.b.a.a(dVar2.b, dVar.b) : i;
    }

    @Override
    public int compare(Object obj, Object obj2) {
        return a((com.alensw.a.d) obj, (com.alensw.a.d) obj2);
    }
}
