package com.alensw.ui.a;

import java.io.File;
import java.util.Comparator;

/** Folder ordering uses the selected locale-aware or logical filename comparator. */
final class af implements Comparator<File> {
    @Override
    public int compare(File first, File second) {
        return a(first, second);
    }

    public int a(File first, File second) {
        return com.alensw.b.b.b.a.a(first.getName(), second.getName());
    }
}
