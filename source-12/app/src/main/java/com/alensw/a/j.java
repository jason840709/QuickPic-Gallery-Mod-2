package com.alensw.a;

final class j implements java.util.Comparator {
    j() {
    }

    public int a(com.alensw.a.d dVar, com.alensw.a.d dVar2) {
        int i = dVar.e - dVar2.e;
        return i == 0 ? com.alensw.b.b.b.a.a(dVar.b, dVar2.b) : i;
    }

    @Override
    public int compare(Object obj, Object obj2) {
        return a((com.alensw.a.d) obj, (com.alensw.a.d) obj2);
    }
}
