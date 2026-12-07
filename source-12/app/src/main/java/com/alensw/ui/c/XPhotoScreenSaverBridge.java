package com.alensw.ui.c;

public final class XPhotoScreenSaverBridge {
    private static final int KEEP_OUTPUT_FILES = 2;
    private static final java.lang.String OUTPUT_DIR = "QuickPic-Screensaver";
    private static final java.lang.String OUTPUT_PREFIX = "screensaver-1860x2480-";
    private static final byte[] PNG_MAGIC = {-119, 80, 78, 71, 13, 10, 26, 10};
    private static final java.lang.String TAG = "QP885-XPhotoBridge";
    private static final int TARGET_HEIGHT = 2480;
    private static final int TARGET_WIDTH = 1860;
    private static final java.lang.String XPHOTO_PACKAGE = "com.ebook.imagemanager";
    private static final java.lang.String XPHOTO_VIEWER = "com.xrz.photo.ImageFolderSubAt";

    private static void openXPhoto(android.content.Context context, java.io.File file) {
        com.alensw.jni.ScreensaverOpener.open(context, file);
    }

    public static boolean prepareAndOpen(android.content.Context context, java.lang.String str) {
        return com.alensw.jni.ScreensaverExport.prepareAndOpen(context, str);
    }

    static void access$000(android.content.Context context, java.io.File file) {
        openXPhoto(context, file);
    }

    static java.lang.String access$100(java.lang.Throwable th) {
        return shortMessage(th);
    }

    private XPhotoScreenSaverBridge() {
    }

    private static java.io.File prepare(java.lang.String str) throws java.lang.Exception {
        if (str == null || str.length() == 0) {
            throw new java.lang.IllegalArgumentException("來源圖片路徑是空的");
        }
        java.io.File file4 = new java.io.File(str);
        if (!file4.isFile() || !file4.canRead()) {
            throw new java.lang.IllegalStateException("來源圖片無法讀取");
        }
        int orientationReflectively = readOrientationReflectively(file4.getAbsolutePath());
        android.graphics.BitmapFactory.Options bitmapFactory$Options = new android.graphics.BitmapFactory.Options();
        bitmapFactory$Options.inJustDecodeBounds = true;
        android.graphics.BitmapFactory.decodeFile(file4.getAbsolutePath(), bitmapFactory$Options);
        if (bitmapFactory$Options.outWidth <= 0 || bitmapFactory$Options.outHeight <= 0) {
            throw new java.lang.IllegalStateException("圖片格式不受支援或檔案已損壞");
        }
        boolean zSwapsDimensions = swapsDimensions(orientationReflectively);
        com.alensw.ui.c.XPhotoScreenSaverBridge$CropRect xPhotoScreenSaverBridge$CropRectCenteredCrop = centeredCrop(zSwapsDimensions ? bitmapFactory$Options.outHeight : bitmapFactory$Options.outWidth, zSwapsDimensions ? bitmapFactory$Options.outWidth : bitmapFactory$Options.outHeight);
        int iDecodeSample = decodeSample(xPhotoScreenSaverBridge$CropRectCenteredCrop.width, xPhotoScreenSaverBridge$CropRectCenteredCrop.height);
        android.graphics.BitmapFactory.Options bitmapFactory$Options2 = new android.graphics.BitmapFactory.Options();
        bitmapFactory$Options2.inSampleSize = iDecodeSample;
        bitmapFactory$Options2.inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888;
        android.graphics.Bitmap bitmapDecodeFile = android.graphics.BitmapFactory.decodeFile(file4.getAbsolutePath(), bitmapFactory$Options2);
        if (bitmapDecodeFile == null) {
            throw new java.lang.IllegalStateException("圖片解碼失敗");
        }

        android.graphics.Bitmap oriented = null;
        android.graphics.Bitmap output = null;
        java.io.File temporary = null;
        try {
            oriented = applyOrientation(bitmapDecodeFile, orientationReflectively);
            if (oriented != bitmapDecodeFile) {
                bitmapDecodeFile.recycle();
                bitmapDecodeFile = null;
            }
            XPhotoScreenSaverBridge$CropRect crop = centeredCrop(oriented.getWidth(), oriented.getHeight());
            output = android.graphics.Bitmap.createBitmap(TARGET_WIDTH, TARGET_HEIGHT, android.graphics.Bitmap.Config.ARGB_8888);
            android.graphics.Canvas canvas = new android.graphics.Canvas(output);
            canvas.drawColor(-1);
            android.graphics.Paint paint = new android.graphics.Paint(7);
            paint.setFilterBitmap(true);
            canvas.drawBitmap(oriented, new android.graphics.Rect(crop.left, crop.top, crop.left + crop.width, crop.top + crop.height),
                    new android.graphics.Rect(0, 0, TARGET_WIDTH, TARGET_HEIGHT), paint);
            java.io.File folder = new java.io.File(android.os.Environment.getExternalStoragePublicDirectory(
                    android.os.Environment.DIRECTORY_PICTURES), OUTPUT_DIR);
            if (!folder.exists() && !folder.mkdirs()) {
                throw new IllegalStateException("無法建立共享屏保暫存資料夾");
            }
            try {
                new java.io.File(folder, ".nomedia").createNewFile();
            } catch (Throwable ignored) {
                // Encoding does not depend on the media scanner marker.
            }
            String name = OUTPUT_PREFIX + System.currentTimeMillis() + ".png";
            java.io.File finished = new java.io.File(folder, name);
            temporary = new java.io.File(folder, "." + name + "." + android.os.Process.myPid() + "." + System.nanoTime() + ".tmp");
            boolean encoded;
            java.io.FileOutputStream stream = new java.io.FileOutputStream(temporary, false);
            try {
                encoded = output.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream);
                stream.flush();
                stream.getFD().sync();
            } finally {
                stream.close();
            }
            if (!encoded || !temporary.isFile() || temporary.length() <= PNG_MAGIC.length) {
                throw new IllegalStateException("PNG 編碼失敗或輸出為空");
            }
            if (finished.exists() && !finished.delete()) {
                throw new IllegalStateException("無法替換上一張屏保 PNG");
            }
            if (!temporary.renameTo(finished)) {
                throw new IllegalStateException("無法完成屏保 PNG 寫入");
            }
            verifyPng(finished);
            pruneOldOutputs(folder, finished);
            temporary = null;
            return finished;
        } finally {
            if (temporary != null) temporary.delete();
            if (output != null && !output.isRecycled()) output.recycle();
            if (oriented != null && !oriented.isRecycled()) oriented.recycle();
            if (bitmapDecodeFile != null && !bitmapDecodeFile.isRecycled()) bitmapDecodeFile.recycle();
        }
    }

    private static void pruneOldOutputs(java.io.File file, java.io.File file2) {
        java.io.File[] fileArrListFiles = file.listFiles();
        if (fileArrListFiles == null || fileArrListFiles.length <= 2) {
            return;
        }
        java.util.Arrays.sort(fileArrListFiles, new com.alensw.ui.c.XPhotoScreenSaverBridge$3());
        int i = 0;
        for (java.io.File file3 : fileArrListFiles) {
            if (file3.isFile() && file3.getName().startsWith("screensaver-1860x2480-") && file3.getName().endsWith(".png")) {
                if (file3.equals(file2) || i < 2) {
                    i++;
                } else {
                    try {
                        file3.delete();
                    } catch (java.lang.Throwable th) {
                    }
                }
            }
        }
    }

    private static int decodeSample(int i, int i2) {
        int i3 = 1;
        while (true) {
            int i4 = i3 * 2;
            if (i / i4 < 1860 || i2 / i4 < 2480) {
                break;
            }
            i3 = i4;
        }
        return i3;
    }

    private static com.alensw.ui.c.XPhotoScreenSaverBridge$CropRect centeredCrop(int i, int i2) {
        if (i <= 0 || i2 <= 0) {
            throw new java.lang.IllegalArgumentException("Invalid source dimensions");
        }
        long j = i * 2480L;
        long j2 = i2 * 1860L;
        if (j > j2) {
            int iMax = java.lang.Math.max(1, java.lang.Math.min(i, (int) java.lang.Math.round((i2 * 1860.0d) / 2480.0d)));
            return new com.alensw.ui.c.XPhotoScreenSaverBridge$CropRect((i - iMax) / 2, 0, iMax, i2);
        }
        if (j < j2) {
            int iMax2 = java.lang.Math.max(1, java.lang.Math.min(i2, (int) java.lang.Math.round((i * 2480.0d) / 1860.0d)));
            return new com.alensw.ui.c.XPhotoScreenSaverBridge$CropRect(0, (i2 - iMax2) / 2, i, iMax2);
        }
        return new com.alensw.ui.c.XPhotoScreenSaverBridge$CropRect(0, 0, i, i2);
    }

    private static android.graphics.Bitmap applyOrientation(android.graphics.Bitmap bitmap, int i) {
        android.graphics.Matrix matrix = new android.graphics.Matrix();
        switch (i) {
            case 2:
                matrix.setScale(-1.0f, 1.0f);
                break;
            case 3:
                matrix.setRotate(180.0f);
                break;
            case 4:
                matrix.setScale(1.0f, -1.0f);
                break;
            case 5:
                matrix.setRotate(90.0f);
                matrix.postScale(-1.0f, 1.0f);
                break;
            case 6:
                matrix.setRotate(90.0f);
                break;
            case 7:
                matrix.setRotate(-90.0f);
                matrix.postScale(-1.0f, 1.0f);
                break;
            case 8:
                matrix.setRotate(-90.0f);
                break;
            default:
                return bitmap;
        }
        return android.graphics.Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
    }

    private static boolean swapsDimensions(int i) {
        return i == 5 || i == 6 || i == 7 || i == 8;
    }

    private static int readOrientationReflectively(java.lang.String str) {
        if (android.os.Build.VERSION.SDK_INT < 24) {
            return 1;
        }
        try {
            java.lang.Class<?> cls = java.lang.Class.forName("android.media.ExifInterface");
            java.lang.Object objInvoke = cls.getMethod("getAttributeInt", java.lang.String.class, java.lang.Integer.TYPE).invoke(cls.getConstructor(java.lang.String.class).newInstance(str), "Orientation", 1);
            if (objInvoke instanceof java.lang.Integer) {
                return ((java.lang.Integer) objInvoke).intValue();
            }
            return 1;
        } catch (java.lang.Throwable th) {
            return 1;
        }
    }

    private static void verifyPng(java.io.File file) throws java.lang.Exception {
        java.io.FileInputStream fileInputStream = new java.io.FileInputStream(file);
        try {
            int length = PNG_MAGIC.length;
            byte[] bArr = new byte[length];
            if (fileInputStream.read(bArr) != length) {
                throw new java.lang.IllegalStateException("輸出檔不是有效 PNG");
            }
            for (int i = 0; i < PNG_MAGIC.length; i++) {
                if (bArr[i] != PNG_MAGIC[i]) {
                    throw new java.lang.IllegalStateException("輸出檔不是有效 PNG");
                }
            }
            fileInputStream.close();
            android.graphics.BitmapFactory.Options bitmapFactory$Options = new android.graphics.BitmapFactory.Options();
            bitmapFactory$Options.inJustDecodeBounds = true;
            android.graphics.BitmapFactory.decodeFile(file.getAbsolutePath(), bitmapFactory$Options);
            if (bitmapFactory$Options.outWidth != 1860 || bitmapFactory$Options.outHeight != 2480) {
                throw new java.lang.IllegalStateException("PNG 尺寸錯誤：" + bitmapFactory$Options.outWidth + "×" + bitmapFactory$Options.outHeight);
            }
        } catch (java.lang.Throwable th) {
            fileInputStream.close();
            throw th;
        }
    }

    private static java.lang.String shortMessage(java.lang.Throwable th) {
        java.lang.String message = th.getMessage();
        if (message != null && message.length() != 0) {
            return message;
        }
        return th.getClass().getSimpleName();
    }
}
