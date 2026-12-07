// SPDX-License-Identifier: MIT
package com.alensw.jni;

import android.os.ParcelFileDescriptor;
import java.io.File;
import java.io.IOException;

/** Verifies the staged PNG before any Android or OEM handoff. */
public final class ScreensaverPng {
    private ScreensaverPng() {}
    static { System.loadLibrary("rust_quickpic"); }
    private static native boolean nativeVerify(int fd, int width, int height, long maximumBytes);

    public static void verify(File file, int width, int height, long maximumBytes) throws IOException {
        if (file == null || !file.isFile()) throw new IOException("無法讀取屏保圖片");
        try (ParcelFileDescriptor fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)) {
            if (!nativeVerify(fd.getFd(), width, height, maximumBytes))
                throw new IOException("屏保 PNG 尺寸、長度或區段校驗不符");
        }
    }
}
