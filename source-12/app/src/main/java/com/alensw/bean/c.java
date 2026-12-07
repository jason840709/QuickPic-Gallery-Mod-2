package com.alensw.bean;

import java.util.Comparator;

final class c implements Comparator<CommonFile> {
    c() {
    }

    @Override

    public int compare(CommonFile first, CommonFile second) {
        return a(first, second);
    }

    public int a(CommonFile commonFile, CommonFile commonFile2) {
        long jA = commonFile.h - commonFile2.h;
        if (jA == 0) {
            jA = com.alensw.b.b.b.a.a(commonFile.c, commonFile2.c);
        }
        if (jA > 0) {
            return 1;
        }
        return jA < 0 ? -1 : 0;
    }
}
