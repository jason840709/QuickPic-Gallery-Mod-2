package com.alensw.b.c;

import java.io.File;
import java.io.FileFilter;

final class c implements FileFilter {
    c() {
    }

    @Override
    public boolean accept(File file) {
        if (file.isDirectory()) {
            b.a(file);
            return false;
        }
        file.delete();
        return false;
    }
}
