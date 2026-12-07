package com.alensw.ui.c;

class XPhotoScreenSaverBridge$2 implements java.lang.Runnable {
    final android.content.Context val$context;
    final java.lang.Throwable val$error;

    XPhotoScreenSaverBridge$2(android.content.Context context, java.lang.Throwable th) {
        this.val$context = context;
        this.val$error = th;
    }

    @Override
    public void run() {
        android.widget.Toast.makeText(this.val$context, "無法準備屏保 PNG：" + com.alensw.ui.c.XPhotoScreenSaverBridge.access$100(this.val$error), 1).show();
    }
}
