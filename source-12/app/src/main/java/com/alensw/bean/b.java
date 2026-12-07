package com.alensw.bean;

import java.util.Comparator;

final class b implements Comparator<CommonFile> {
    b() {
    }

    @Override

    public int compare(CommonFile first, CommonFile second) {
        return a(first, second);
    }

    public int a(CommonFile commonFile, CommonFile commonFile2) {
        int i = commonFile.b == 'D' ? 0 : 1;
        int i2 = commonFile2.b != 'D' ? 1 : 0;
        return i != i2 ? i2 - i : com.alensw.b.b.b.a.a(commonFile2.c, commonFile.c);
    }
}
