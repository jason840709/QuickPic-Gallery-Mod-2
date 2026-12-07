package com.alensw.bean;

import java.util.Comparator;

final class f implements Comparator<CommonFile> {
    f() {
    }

    @Override

    public int compare(CommonFile first, CommonFile second) {
        return a(first, second);
    }

    public int a(CommonFile commonFile, CommonFile commonFile2) {
        long jA = commonFile2.f - commonFile.f;
        if (jA == 0) {
            jA = com.alensw.b.b.b.a.a(commonFile2.c, commonFile.c);
        }
        if (jA > 0) {
            return 1;
        }
        return jA < 0 ? -1 : 0;
    }
}
