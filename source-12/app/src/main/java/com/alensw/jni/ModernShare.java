// SPDX-License-Identifier: MIT
package com.alensw.jni;
import android.app.Activity;
import android.content.ClipData;
import android.content.Context;
import android.content.ContentResolver;
import android.content.Intent;
import android.net.Uri;
import android.os.Parcelable;
import android.util.Log;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;

/** Platform share UI. Keep selection and URI generation; correct legacy multi-share MIME. */
public final class ModernShare {
    private ModernShare() { }
    public static boolean show(Context context, Intent original) {
        Intent chooser = chooser(context, original);
        if (chooser == null) return false;
        try {
            context.startActivity(chooser);
            return true;
        } catch (RuntimeException failed) {
            // Never include private URI paths or payloads in diagnostics.
            Log.w("QuickPicShare", "Unable to open system share");
            return false;
        }
    }
    /** Package-private for inspecting the exact host handoff. No media is opened. */
    static Intent chooser(Context context, Intent original) {
        if (context == null || original == null || original.getComponent() != null
                || original.getPackage() != null) return null;
        String action = original.getAction();
        if (!Intent.ACTION_SEND.equals(action) && !Intent.ACTION_SEND_MULTIPLE.equals(action)) return null;
        try {
            Intent target = new Intent(original);
            CompatIntents.prepare(context, target);
            ArrayList<Uri> streams = new ArrayList<Uri>();
            if (Intent.ACTION_SEND_MULTIPLE.equals(action)) {
                ArrayList<Parcelable> supplied = target.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
                if (supplied == null || supplied.isEmpty()) return null;
                for (Parcelable value : supplied) {
                    if (!(value instanceof Uri) || !"content".equals(((Uri) value).getScheme())) return null;
                    streams.add((Uri) value);
                }
            } else {
                Parcelable value = target.getParcelableExtra(Intent.EXTRA_STREAM);
                if (!(value instanceof Uri) || !"content".equals(((Uri) value).getScheme())) return null;
                streams.add((Uri) value);
            }
            if (Intent.ACTION_SEND_MULTIPLE.equals(action))
                target.setDataAndType(target.getData(), multipleType(context, streams, target.getType()));
            // MIME lookup above reads metadata only. Raw URI clips retain exact
            // order/duplicates and never open the selected media contents.
            ClipData clip = ClipData.newRawUri("", streams.get(0));
            for (int i = 1; i < streams.size(); i++) clip.addItem(new ClipData.Item(streams.get(i)));
            target.setClipData(clip);
            target.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            Intent chooser = Intent.createChooser(target, null);
            chooser.setClipData(clip);
            chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if (!(context instanceof Activity)) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            return chooser;
        } catch (RuntimeException invalid) {
            return null;
        }
    }
    /** Resolve once per unique URI, and use the narrowest common MIME family. */
    private static String multipleType(Context context, ArrayList<Uri> streams, String fallback) {
        try {
            ContentResolver resolver = context.getContentResolver();
            if (resolver == null) return fallback;
            HashMap<Uri, String> known = new HashMap<Uri, String>();
            String common = null;
            for (Uri uri : streams) {
                String type = known.get(uri);
                if (type == null) {
                    type = resolver.getType(uri);
                    if (type == null) return fallback;
                    type = type.trim().toLowerCase(Locale.ROOT);
                    int slash = type.indexOf('/');
                    if (slash <= 0 || slash == type.length() - 1
                            || type.indexOf('/', slash + 1) >= 0 || type.indexOf(';') >= 0
                            || type.indexOf(' ') >= 0 || type.indexOf(9) >= 0
                            || type.indexOf(10) >= 0 || type.indexOf(13) >= 0)
                        return fallback;
                    known.put(uri, type);
                }
                if (common == null) common = type;
                else if (!common.equals(type)) {
                    String family = common.substring(0, common.indexOf('/'));
                    if (!family.equals(type.substring(0, type.indexOf('/')))) return "*/*";
                    common = family + "/*";
                }
            }
            return common == null ? fallback : common;
        } catch (RuntimeException unavailable) {
            // A provider may not supply MIME metadata. Preserve the original
            // handoff instead of blocking a share or reading image file bytes.
            return fallback;
        }
    }

}
