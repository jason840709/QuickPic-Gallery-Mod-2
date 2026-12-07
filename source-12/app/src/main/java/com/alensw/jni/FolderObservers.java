package com.alensw.jni;

import android.content.ContentResolver;
import android.database.ContentObserver;
import android.net.Uri;

/** Provider notification compatibility; leaves folder identity and readers unchanged. */
public final class FolderObservers {
    private FolderObservers() {}

    private static boolean providerlessLocal(Uri uri) {
        if (uri == null) return false;
        if (Uri.EMPTY.equals(uri)) return true;
        if (!"file".equals(uri.getScheme())) return false;
        String authority = uri.getAuthority();
        return authority == null || authority.length() == 0;
    }

    public static void register(ContentResolver resolver, Uri uri, ContentObserver observer) {
        // Keep framework argument failures and every real-provider exception visible.
        if (resolver == null || observer == null || !providerlessLocal(uri)) {
            resolver.registerContentObserver(uri, false, observer);
        }
    }

    public static void unregister(ContentResolver resolver, Uri uri, ContentObserver observer) {
        if (resolver == null || observer == null || !providerlessLocal(uri)) {
            resolver.unregisterContentObserver(observer);
        }
    }
}
