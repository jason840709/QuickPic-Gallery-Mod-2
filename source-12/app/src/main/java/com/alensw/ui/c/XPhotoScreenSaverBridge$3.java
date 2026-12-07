package com.alensw.ui.c;

class XPhotoScreenSaverBridge$3 implements java.util.Comparator<java.io.File> {
    XPhotoScreenSaverBridge$3() {
    }

    @Override
    public int compare(java.io.File file, java.io.File file2) {
        long jLastModified = file.lastModified();
        long jLastModified2 = file2.lastModified();
        return jLastModified == jLastModified2 ? file.getName().compareTo(file2.getName()) : jLastModified < jLastModified2 ? 1 : -1;
    }
}
