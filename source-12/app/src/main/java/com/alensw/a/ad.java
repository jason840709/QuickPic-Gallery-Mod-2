package com.alensw.a;

final class ad implements java.util.Comparator {
    ad() {
    }

    public int a(com.alensw.a.e eVar, com.alensw.a.e eVar2) {
        int iE = com.alensw.a.x.e(eVar, eVar2);
        return iE != 0 ? iE : com.alensw.a.x.a(eVar2, eVar);
    }

    @Override
    public int compare(Object obj, Object obj2) {
        return a((com.alensw.a.e) obj, (com.alensw.a.e) obj2);
    }
}
