package com.alensw.b.l;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import io.quickpic.eink.R;

/** The legacy notification API within the app's supported Android API range. */
public class a {
    private static NotificationManager manager(Context context) {
        return (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    public static void a(Context context, int id) {
        try { manager(context).cancel(id); }
        catch (Throwable unavailable) { unavailable.printStackTrace(); }
    }

    public static void a(Context context, int id, boolean autoCancel, int icon, int showLargeIcon,
                         int title, CharSequence message, PendingIntent action) {
        Bitmap bitmap = null;
        if (showLargeIcon != 0) {
            try { bitmap = ((BitmapDrawable) context.getResources().getDrawable(R.drawable.ic_about).mutate()).getBitmap(); }
            catch (Throwable unavailable) { unavailable.printStackTrace(); }
        }
        a(context, id, autoCancel, icon, bitmap, context.getString(title), message, action);
    }

    public static void a(Context context, int id, boolean autoCancel, int icon, Bitmap artwork,
                         CharSequence title, CharSequence message, PendingIntent action) {
        Notification notification = new Notification.Builder(context).setSmallIcon(icon)
            .setLargeIcon(artwork).setContentTitle(title).setContentText(message).setTicker(message)
            .setOnlyAlertOnce(true).setAutoCancel(autoCancel).setOngoing(action != null).setContentIntent(action).build();
        try { manager(context).notify(id, notification); }
        catch (Throwable unavailable) { unavailable.printStackTrace(); }
    }
}
