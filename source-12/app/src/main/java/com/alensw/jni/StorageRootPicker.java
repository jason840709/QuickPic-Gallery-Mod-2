// SPDX-License-Identifier: MIT
package com.alensw.jni;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.widget.Toast;
import java.io.File;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Locale;

/** The legacy browser and callback still own navigation and persistence. */
public final class StorageRootPicker {
    private StorageRootPicker() {}

    static String text(Locale locale, String traditional, String simplified, String english) {
        if (!"zh".equals(locale.getLanguage())) return english;
        String script = locale.getScript();
        String region = locale.getCountry();
        return "Hans".equals(script) || (!"Hant".equals(script)
                && ("CN".equals(region) || "SG".equals(region))) ? simplified : traditional;
    }

    static boolean chooseDevice(List<StorageRoots.Root> roots) {
        return roots.size() > 1;
    }

    static String title(Locale locale) {
        return text(locale, "選擇儲存裝置", "选择存储设备", "Choose storage");
    }

    static String label(StorageRoots.Root root, Locale locale) {
        String name = root.primary
                ? text(locale, "內部儲存空間", "内部存储空间", "Internal storage") : root.description;
        return name + "\n" + root.directory.getPath();
    }

    public static void show(Context context, int mode, File initial, Object callback) {
        if (mode != 1 || initial != null) {
            openOriginal(context, mode, initial, callback, false);
            return;
        }
        List<StorageRoots.Root> roots = StorageRoots.collect(context);
        if (!chooseDevice(roots)) {
            // Use the original null-path entry, which starts at the primary root.
            openOriginal(context, mode, null, callback, false);
            return;
        }
        Locale locale = context.getResources().getConfiguration().locale;
        String[] labels = new String[roots.size()];
        for (int i = 0; i < labels.length; i++) labels[i] = label(roots.get(i), locale);
        new AlertDialog.Builder(context).setTitle(title(locale))
                .setItems(labels, (dialog, which) ->
                        openOriginal(context, mode, roots.get(which).directory, callback, true))
                .setNegativeButton(android.R.string.cancel, null).show();
    }

    private static void openOriginal(Context context, int mode, File start, Object callback, boolean explicit) {
        Locale locale = context.getResources().getConfiguration().locale;
        try {
            ClassLoader loader = context.getClassLoader();
            Class<?> browser = loader.loadClass("com.alensw.ui.a.ae");
            Class<?> listener = loader.loadClass("com.alensw.ui.a.an");
            if (!explicit) {
                browser.getMethod("a", Context.class, Integer.TYPE, File.class, listener)
                        .invoke(null, context, mode, start, callback);
                return;
            }
            Dialog dialog = (Dialog) browser.getConstructor(Context.class, Integer.TYPE, File.class, listener)
                    .newInstance(context, mode, start, callback);
            Field current = browser.getDeclaredField("k");
            current.setAccessible(true);
            Object actual = current.get(dialog);
            // The original constructor falls back to primary on an invalid path.
            if (start.equals(actual) && start.isDirectory() && start.canRead()) {
                dialog.show();
                return;
            }
            dialog.dismiss();
            Toast.makeText(context, text(locale, "目前無法讀取此儲存裝置。",
                    "目前无法读取此存储设备。", "This storage device is not readable."), Toast.LENGTH_LONG).show();
        } catch (ReflectiveOperationException | RuntimeException unavailable) {
            Toast.makeText(context, text(locale, "無法開啟資料夾瀏覽器。", "无法打开文件夹浏览器。",
                    "Unable to open the folder browser."), Toast.LENGTH_LONG).show();
        }
    }
}
