package com.alensw.a;

/** POSIX scanner lifetime and file-extension configuration. */
public class al extends com.alensw.jni.JniUtils {
    private static java.lang.reflect.Method b;
    private int a;

    static {
        new com.alensw.a.e(com.alensw.a.e.b, 0).a((char) 0, 0, 0L, null);
        for (java.lang.reflect.Method method : com.alensw.a.e.class.getMethods()) {
            Class<?>[] parameterTypes = method.getParameterTypes();
            if (parameterTypes.length == 4 && parameterTypes[0] == Character.TYPE && parameterTypes[1] == Integer.TYPE && parameterTypes[2] == Long.TYPE && parameterTypes[3] == String.class && method.getReturnType() == Void.TYPE) {
                b = method;
                break;
            }
        }
    }

    public al() {
        if (b == null) {
            throw new RuntimeException("no Folder.add!");
        }
        this.a = fsCreateScanner(b);
        if (this.a == 0) {
            throw new RuntimeException("create failed!");
        }
    }

    public static String a(boolean z, boolean z2, android.content.SharedPreferences sharedPreferences) {
        String[][] strArr = com.alensw.b.f.c.a;
        StringBuilder sb = new StringBuilder(128);
        if (z) {
            for (String str : strArr[0]) {
                sb.append('/').append('I').append(str);
            }
            String strA = a(strArr[1], 'I', sharedPreferences);
            if (strA != null && strA.length() > 0) {
                sb.append(strA);
            }
        }
        if (z2) {
            for (String str2 : strArr[2]) {
                sb.append('/').append('V').append(str2);
            }
            String strA2 = a(strArr[3], 'V', sharedPreferences);
            if (strA2 != null && strA2.length() > 0) {
                sb.append(strA2);
            }
        }
        return sb.toString();
    }

    private static String a(String[] strArr, char c, android.content.SharedPreferences sharedPreferences) {
        String str = (c == 'I' ? "extra_images_" : "extra_videos_") + strArr.length;
        String string = sharedPreferences.getString(str, null);
        if (string != null) {
            return string;
        }
        StringBuilder sb = new StringBuilder(128);
        for (String str2 : strArr) {
            if (com.alensw.b.f.c.d("0." + str2)) {
                sb.append('/').append(c).append(str2);
            }
        }
        String string2 = sb.toString();
        android.content.SharedPreferences.Editor sharedPreferences$EditorEdit = sharedPreferences.edit();
        sharedPreferences$EditorEdit.putString(str, string2);
        com.alensw.b.l.b.a(sharedPreferences$EditorEdit);
        return string2;
    }

    public int a(com.alensw.a.e eVar, int i) {
        return fsScanFolders(this.a, eVar, i);
    }

    public void a(String str) {
        fsInitExtensions(this.a, str);
    }

    public void a(boolean z) {
        fsCancelScan(this.a, z);
    }

    public int b(com.alensw.a.e eVar, int i) {
        return fsScanPictures(this.a, eVar, i);
    }

    protected void finalize() {
        int i = this.a;
        this.a = 0;
        if (i != 0) {
            com.alensw.jni.JniUtils.fsDestroyScanner(i);
        }
    }
}
