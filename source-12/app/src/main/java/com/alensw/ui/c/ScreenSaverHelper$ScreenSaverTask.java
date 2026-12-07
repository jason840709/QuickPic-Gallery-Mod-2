package com.alensw.ui.c;

final class ScreenSaverHelper$ScreenSaverTask implements java.lang.Runnable {
    private final android.content.Context context;
    private final java.lang.String filePath;

    ScreenSaverHelper$ScreenSaverTask(android.content.Context context, java.lang.String str) {
        this.context = context;
        this.filePath = str;
    }

    @Override
    public void run() {
        com.alensw.ui.c.XPhotoScreenSaverBridge.prepareAndOpen(this.context, this.filePath);
    }
}
