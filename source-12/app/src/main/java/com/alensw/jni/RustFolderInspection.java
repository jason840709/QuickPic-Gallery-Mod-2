// SPDX-License-Identifier: MIT
package com.alensw.jni;

import android.app.Dialog;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Inspect an existing tree before the existing Android provider operation. */
public final class RustFolderInspection {
    private RustFolderInspection() {}

    private static final class Library {
        static final boolean AVAILABLE = load();

        private static boolean load() {
            try {
                System.loadLibrary("rust_quickpic");
                return true;
            } catch (LinkageError unavailable) {
                return false;
            }
        }
    }

    public static int verify(Dialog dialog, File folder) throws IOException {
        if (!Library.AVAILABLE) return 0;
        if (!dialog.isShowing()) return 3;
        File absolute = folder.getAbsoluteFile();
        if (!absolute.equals(folder.getCanonicalFile()) || !folder.isDirectory()) return 2;
        String path = absolute.getPath();
        byte[] utf8 = path.getBytes(StandardCharsets.UTF_8);
        if (!path.equals(new String(utf8, StandardCharsets.UTF_8))) return 0;

        try {
            int inspection = scan(utf8, dialog);
            if (inspection == 4) throw new IOException("Folder changed during inspection");
            if (inspection != 1) return inspection;
            if (!absolute.equals(folder.getCanonicalFile())) throw new IOException("Folder path changed");
            return dialog.isShowing() ? 1 : 3;
        } catch (LinkageError unavailable) {
            return 0;
        }
    }

    private static native int scan(byte[] path, Dialog dialog);
}
