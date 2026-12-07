package com.alensw.ui.c;

class XPhotoScreenSaverBridge$1 implements java.lang.Runnable {
    final android.content.Context val$context;
    final java.io.File val$output;

    XPhotoScreenSaverBridge$1(android.content.Context context, java.io.File file) {
        this.val$context = context;
        this.val$output = file;
    }

    @Override
    public void run() {
        com.alensw.ui.c.XPhotoScreenSaverBridge.access$000(this.val$context, this.val$output);
    }
}
