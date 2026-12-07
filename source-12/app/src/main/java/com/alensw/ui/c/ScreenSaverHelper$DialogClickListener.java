package com.alensw.ui.c;

final class ScreenSaverHelper$DialogClickListener implements android.content.DialogInterface.OnClickListener {
    private final com.alensw.ui.c.ScreenSaverHelper$Callback callback;
    private final android.content.Context context;
    private final java.lang.String filePath;

    ScreenSaverHelper$DialogClickListener(android.content.Context context, java.lang.String str, com.alensw.ui.c.ScreenSaverHelper$Callback screenSaverHelper$Callback) {
        this.context = context;
        this.filePath = str;
        this.callback = screenSaverHelper$Callback;
    }

    @Override
    public void onClick(android.content.DialogInterface dialogInterface, int i) {
        if (i == 3) {
            com.alensw.jni.BooxScreensaver.confirm(this.context, this.filePath);
            return;
        }
        if (i == 2) {
            com.alensw.jni.BigmeScreensaver.confirm(this.context, this.filePath);
            return;
        }
        if (i == 0) {
            if (this.callback != null) {
                this.callback.onWallpaperSelected();
            }
        } else if (i == 1) {
            android.widget.Toast.makeText(this.context, "正在產生屏保 PNG，完成後將開啟圖片檢視器…", 0).show();
            if (com.alensw.ui.c.ScreenSaverHelper.setAsScreenSaver(this.context, this.filePath)) {
                return;
            }
            android.widget.Toast.makeText(this.context, io.quickpic.eink.R.string.set_as_screensaver_failed, 0).show();
        }
    }
}
