package com.alensw.a;

/** Mounted storage roots, camera paths, UUIDs and labels. */
public class bh {
    public static final String[] a = {"/mnt/emmc", "/mnt/sdcard-ext", "/mnt/sdcard2", "/mnt/external_sd", "/mnt/external_sdcard", "/mnt/flash", "/external1", "/Removable/MicroSD"};
    private final String[] b;
    private final String[] c;
    private final String[] d;
    private final String[] e;
    private final String[] f;
    private final String[] g;

    public bh(android.content.Context context) {
        java.util.ArrayList<String> paths = new java.util.ArrayList<>(4);
        java.util.HashMap<String, String> uuids = new java.util.HashMap<>(4);
        java.util.HashMap<String, String> labels = new java.util.HashMap<>(4);
        try {
            if (!com.alensw.jni.StorageVolumesCompat.populate(context, paths, uuids, labels)) {
                android.os.storage.StorageManager manager = (android.os.storage.StorageManager)
                        context.getSystemService("storage");
                Object[] volumes = (Object[]) android.os.storage.StorageManager.class.getMethod("getVolumeList").invoke(manager);
                Class<?> volumeType = Class.forName("android.os.storage.StorageVolume");
                java.lang.reflect.Method getPath = volumeType.getMethod("getPath");
                java.lang.reflect.Method getUuid = null;
                java.lang.reflect.Method getLabel = null;
                try {
                    getUuid = volumeType.getMethod("getUuid");
                    getLabel = volumeType.getMethod("getUserLabel");
                } catch (Throwable ignored) {
                    // Both metadata accessors are optional on older firmware.
                }
                for (Object volume : volumes) {
                    String path = (String) getPath.invoke(volume);
                    if (path == null) continue;
                    paths.add(path);
                    if (getUuid != null) uuids.put(path, (String) getUuid.invoke(volume));
                    if (getLabel != null) labels.put(path, (String) getLabel.invoke(volume));
                }
            }
        } catch (Throwable ignored) {
            // Fall back to the primary and first known removable root.
        }
        String primary = com.alensw.a.e.b;
        if (paths.isEmpty()) {
            for (String candidate : a) {
                if (new java.io.File(candidate).exists()) {
                    if (!primary.equals(candidate)) paths.add(candidate);
                    break;
                }
            }
            paths.add(0, primary);
        } else if (paths.size() > 1 && paths.remove(primary)) {
            paths.add(0, primary);
        }
        int count = paths.size();
        this.b = paths.toArray(new String[count]);
        this.c = new String[count];
        this.d = new String[count];
        this.e = new String[count];
        this.f = new String[count];
        this.g = new String[count];
        String cameraSuffix = io.github.jason840709.quickpic.QuickApp.j != 3
                ? "/DCIM/" + io.github.jason840709.quickpic.QuickApp.l
                : new java.io.File(primary + "/Camera").exists() ? "/Camera" : "/DCIM";
        for (int index = 0; index < count; index++) {
            String root = this.b[index];
            this.c[index] = root + "/DCIM";
            this.d[index] = root + cameraSuffix;
            this.e[index] = root + "/Android/data";
            this.f[index] = uuids.get(root);
            this.g[index] = labels.get(root);
        }
        if (this.f[0] == null) this.f[0] = "primary";
    }

    public boolean a(String str) {
        for (String str2 : this.b) {
            if (com.alensw.b.l.b.a(str, str2)) {
                return true;
            }
        }
        return false;
    }

    public final String[] a() {
        return this.b;
    }

    public boolean b(String str) {
        for (String str2 : this.b) {
            if (com.alensw.b.l.b.c(str2, str)) {
                return true;
            }
        }
        return false;
    }

    public int c(String str) {
        for (String str2 : this.c) {
            if (com.alensw.b.l.b.c(str2, str)) {
                for (String str3 : this.d) {
                    if (com.alensw.b.l.b.a(str3, str)) {
                        return 2;
                    }
                }
                return 1;
            }
        }
        return 0;
    }

    public String d(String str) {
        String[] strArr = this.b;
        for (int i = 0; i < strArr.length; i++) {
            String str2 = this.f[i];
            if (str2 == null) {
                if (str == null) {
                    return strArr[i];
                }
            } else {
                if (str2.equals(str)) {
                    return strArr[i];
                }
            }
        }
        return null;
    }

    public String[] e(String str) {
        String[] strArr = this.b;
        for (int i = 0; i < strArr.length; i++) {
            String str2 = strArr[i];
            if (com.alensw.b.l.b.c(str2, str)) {
                int length = str2.length();
                if (str.length() > length && str.charAt(length) == java.io.File.separatorChar) {
                    length++;
                }
                return new String[]{this.f[i], str.substring(length)};
            }
        }
        return null;
    }

    public String f(String str) {
        String[] strArr = this.b;
        for (int i = 0; i < strArr.length; i++) {
            if (com.alensw.b.l.b.c(strArr[i], str)) {
                return this.g[i];
            }
        }
        return null;
    }

    public boolean g(String str) {
        for (String str2 : this.e) {
            if (com.alensw.b.l.b.c(str2, str)) {
                return true;
            }
        }
        return false;
    }
}
