package com.alensw.ui.c;

public final class ScreenSaverHelper {
    private static final int STRING_SET_AS_CHOOSE = io.quickpic.eink.R.string.set_as_choose;
    private static final int STRING_SET_AS_SCREENSAVER = io.quickpic.eink.R.string.set_as_screensaver;
    private static final int STRING_SET_AS_SCREENSAVER_FAILED = io.quickpic.eink.R.string.set_as_screensaver_failed;
    private static final int STRING_WALLPAPER = io.quickpic.eink.R.string.wallpaper;

    private ScreenSaverHelper() {
    }

    public static boolean setAsScreenSaver(android.content.Context context, java.lang.String str) {
        if (context == null || str == null || str.length() == 0) {
            return false;
        }
        try {
            java.lang.Thread thread = new java.lang.Thread(new com.alensw.ui.c.ScreenSaverHelper$ScreenSaverTask(context, str), "QuickPic885-XPhotoBridge");
            thread.setPriority(4);
            thread.start();
            return true;
        } catch (java.lang.Throwable th) {
            th.printStackTrace();
            return false;
        }
    }

    public static void showScreenSaverDialog(android.content.Context context, java.lang.String str, com.alensw.ui.c.ScreenSaverHelper$Callback screenSaverHelper$Callback) {
        com.alensw.jni.ScreensaverMenu.show(context, io.quickpic.eink.R.string.set_as_choose, new java.lang.CharSequence[]{context.getString(io.quickpic.eink.R.string.wallpaper), context.getString(io.quickpic.eink.R.string.set_as_screensaver), "設置為 B1051C 屏保", "設置為文石屏保"}, new com.alensw.ui.c.ScreenSaverHelper$DialogClickListener(context, str, screenSaverHelper$Callback));
    }
}
