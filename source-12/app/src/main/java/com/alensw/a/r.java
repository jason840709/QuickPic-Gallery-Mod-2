package com.alensw.a;

/** Folder-mode cache with legacy value migration. */
class r extends com.alensw.b.c.d {
    final com.alensw.a.q a;

    r(com.alensw.a.q qVar, int i) {
        super(i);
        this.a = qVar;
    }

    @Override
    protected Integer a(java.io.DataInputStream dataInputStream) throws java.io.IOException {
        int iA = dataInputStream.readInt();
        if (((iA >> 16) & 255) != 0) {
            int i = (iA & 240) >> 4;
            int i2 = iA & 15;
            if (i2 == 3) {
                i2 = 5;
            } else if (i2 == 1) {
                i2 = 6;
            }
            iA = com.alensw.a.e.a(i, i2);
        }
        return Integer.valueOf(iA);
    }

    @Override
    protected Object b(java.io.DataInputStream dataInputStream) throws java.io.IOException {
        return a(dataInputStream);
    }
}
