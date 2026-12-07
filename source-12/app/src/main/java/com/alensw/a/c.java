package com.alensw.a;

/** Android external-storage and document-provider operations. */
public class c {
    public static String a;
    private static android.content.ContentResolver b;
    private static com.alensw.a.bh c;

    protected static int a(android.net.Uri uri, String str, String[] strArr) {
        try {
            return b.delete(uri, str, strArr);
        } catch (Throwable th) {
            android.util.Log.e("ExternalStorage", "remove: ", th);
            return -1;
        }
    }

    protected static android.net.Uri a(android.net.Uri uri, android.content.ContentValues contentValues) {
        try {
            return b.insert(uri, contentValues);
        } catch (Throwable th) {
            android.util.Log.e("ExternalStorage", "insert: ", th);
            return null;
        }
    }

    protected static android.net.Uri a(java.io.File file, boolean z) {
        try {
            return android.provider.DocumentsContract.createDocument(b, b(file.getParent()), z ? "vnd.android.document/directory" : "", file.getName());
        } catch (Throwable th) {
            android.util.Log.e("ExternalStorage", "create file: ", th);
            return null;
        }
    }

    public static android.net.Uri a(String str) {
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            return b(str);
        }
        if (android.os.Build.VERSION.SDK_INT >= 11) {
            return c(str);
        }
        return null;
    }

    public static android.os.ParcelFileDescriptor a(java.io.File file, String str) {
        android.net.Uri uriA = file.exists() ? a(file.getPath()) : b(file);
        if (uriA != null) {
            try {
                return b.openFileDescriptor(uriA, str);
            } catch (Throwable th) {
                android.util.Log.e("ExternalStorage", "open file:", th);
            }
        }
        return null;
    }

    public static void a(android.content.Context context, com.alensw.a.bh bhVar) {
        com.alensw.jni.RustFileOps.init(context);
        b = context.getContentResolver();
        c = bhVar;
    }

    public static boolean a(java.io.File file) {
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            return d(file);
        }
        if (android.os.Build.VERSION.SDK_INT >= 11) {
            return g(file);
        }
        return false;
    }

    public static android.net.Uri b(java.io.File file) {
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            return e(file);
        }
        if (android.os.Build.VERSION.SDK_INT >= 11) {
            return h(file);
        }
        return null;
    }

    protected static android.net.Uri b(String str) {
        String[] strArrE;
        try {
            String[] strArrE2 = c.e(str);
            if (strArrE2 == null) {
                if (str.startsWith("/mnt/")) {
                    str = "/storage/" + str.substring(5);
                } else if (!str.startsWith("/storage/")) {
                    str = "/storage" + str;
                }
                strArrE = c.e(str);
            } else {
                strArrE = strArrE2;
            }
            if (strArrE == null || strArrE.length < 2) {
                throw new RuntimeException("invalid path: " + str);
            }
            String str2 = strArrE[0] != null ? strArrE[0] : a;
            if (str2 == null) {
                throw new RuntimeException("invalid uuid: " + str);
            }
            android.net.Uri uriBuildDocumentUriUsingTree = android.provider.DocumentsContract.buildDocumentUriUsingTree(android.provider.DocumentsContract.buildTreeDocumentUri("com.android.externalstorage.documents", str2 + ':'), str2 + ':' + strArrE[1]);
            android.util.Log.d("ExternalStorage", "get uri: " + uriBuildDocumentUriUsingTree);
            return uriBuildDocumentUriUsingTree;
        } catch (Throwable th) {
            android.util.Log.e("ExternalStorage", "get uri: ", th);
            return null;
        }
    }

    public static boolean b(java.io.File file, String str) {
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            return c(file, str);
        }
        return false;
    }

    protected static android.net.Uri c(String path) {
        android.net.Uri files = android.provider.MediaStore.Files.getContentUri("external");
        try (android.database.Cursor rows = b.query(files, new String[]{"_id"}, "_data=?", new String[]{path}, null)) {
            return rows != null && rows.moveToFirst()
                    ? android.content.ContentUris.withAppendedId(files, rows.getInt(0)) : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean c(java.io.File file) {
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            return f(file);
        }
        if (android.os.Build.VERSION.SDK_INT >= 11) {
            return i(file);
        }
        return false;
    }

    protected static boolean c(java.io.File file, String str) {
        try {
            return android.provider.DocumentsContract.renameDocument(b, b(file.getPath()), str) != null;
        } catch (Throwable th) {
            android.util.Log.e("ExternalStorage", "rename file: ", th);
            return false;
        }
    }

    protected static boolean d(java.io.File file) {
        return a(file, true) != null;
    }

    protected static android.net.Uri e(java.io.File file) {
        return a(file, false);
    }

    protected static boolean f(java.io.File file) {
        try {
            if (com.alensw.jni.DeleteTiming.isDirectory(file)) {
                return false;
            }
            return com.alensw.jni.DeleteTiming.deleteDocument(b, quickpicTimedDeleteUri(file.getPath()));
        } catch (Throwable th) {
            android.util.Log.e("ExternalStorage", "delete file: ", th);
            return false;
        }
    }

    protected static boolean g(java.io.File file) {
        android.net.Uri contentUri = android.provider.MediaStore.Files.getContentUri("external");
        android.content.ContentValues contentValues = new android.content.ContentValues();
        contentValues.put("_data", file.getPath());
        a(contentUri, contentValues);
        contentValues.put("_data", new java.io.File(file, "!qpicfake.jpg").getPath());
        android.net.Uri uriA = a(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues);
        if (uriA != null) {
            a(uriA, null, null);
        }
        return file.exists();
    }

    protected static android.net.Uri h(java.io.File file) {
        String path = file.getPath();
        android.net.Uri uriC = c(path);
        if (uriC != null) {
            return uriC;
        }
        android.net.Uri contentUri = android.provider.MediaStore.Files.getContentUri("external");
        android.content.ContentValues contentValues = new android.content.ContentValues();
        contentValues.put("_data", path);
        return a(contentUri, contentValues);
    }

    protected static boolean i(java.io.File file) {
        android.net.Uri contentUri = android.provider.MediaStore.Files.getContentUri("external");
        String path = file.getPath();
        String[] strArr = {path};
        a(contentUri, "_data=?", strArr);
        if (!file.exists()) {
            return true;
        }
        android.content.ContentValues contentValues = new android.content.ContentValues();
        contentValues.put("_data", path);
        a(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues);
        a(contentUri, "_data=?", strArr);
        return !file.exists();
    }

    public static android.net.Uri quickpicTimedDeleteUri(String str) {
        com.alensw.jni.DeleteTiming.beginUri();
        try {
            return b(str);
        } finally {
            com.alensw.jni.DeleteTiming.endUri();
        }
    }
}
