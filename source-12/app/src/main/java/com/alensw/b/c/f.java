package com.alensw.b.c;

import android.content.ContentResolver;
import android.net.Uri;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;

public class f {
    private static Field c;
    private static Constructor d;
    private final Uri a;
    private ParcelFileDescriptor b;

    static {
        try {
            c = FileDescriptor.class.getDeclaredField("descriptor");
            c.setAccessible(true);
            d = ParcelFileDescriptor.class.getDeclaredConstructor(FileDescriptor.class);
            d.setAccessible(true);
        } catch (Throwable th) {
        }
    }

    public f(Uri uri, ParcelFileDescriptor parcelFileDescriptor) {
        this.b = parcelFileDescriptor;
        this.a = uri;
    }

    public static ParcelFileDescriptor a(ContentResolver contentResolver, Uri uri, boolean z) throws FileNotFoundException {
        try {
            return contentResolver.openFileDescriptor(uri, z ? "r" : "rw");
        } catch (FileNotFoundException e) {
            if ("file".equals(uri.getScheme())) {
                return openLegacy(uri.getPath(), z);
            }
            throw e;
        }
    }

    private static ParcelFileDescriptor a(String str, boolean z) throws ReflectiveOperationException, IOException {
        int i;
        if (Build.VERSION.SDK_INT >= 13) {
            if (z) {
                i = c.getInt(new FileInputStream(str).getFD());
            } else {
                i = c.getInt(new FileOutputStream(str).getFD());
            }
            if (i != -1) {
                return ParcelFileDescriptor.fromFd(i);
            }
        }
        throw new FileNotFoundException();
    }

    private static ParcelFileDescriptor openLegacy(String path, boolean readOnly) {
        try {
            return a(path, readOnly);
        } catch (ReflectiveOperationException | IOException failure) {
            return f.<RuntimeException, ParcelFileDescriptor>rethrow(failure);
        }
    }

    // Keep the checked exception type reaching the existing DEX callers.
    @SuppressWarnings("unchecked")
    private static <E extends Throwable, T> T rethrow(Throwable failure) throws E {
        throw (E) failure;
    }

    public static f a(ContentResolver contentResolver, Uri uri) {
        try {
            return new f(uri, a(contentResolver, uri, true));
        } catch (FileNotFoundException missing) {
            return f.<RuntimeException, f>rethrow(missing);
        }
    }

    public static f a(File file, boolean z) {
        return new f(Uri.fromFile(file), b(file, z));
    }

    public static boolean a(Uri uri) {
        return "file".equals(uri.getScheme());
    }

    public static ParcelFileDescriptor b(File file, boolean z) {
        try {
            return ParcelFileDescriptor.open(file, z ? 268435456 : 939524096);
        } catch (FileNotFoundException e) {
            return openLegacy(file.getPath(), z);
        }
    }

    public boolean a() {
        return "file".equals(this.a.getScheme());
    }

    public FileDescriptor b() throws FileNotFoundException {
        if (this.b == null) {
            throw new FileNotFoundException("file not open");
        }
        return this.b.getFileDescriptor();
    }

    public int c() {
        if (this.b != null) {
            try {
                return Build.VERSION.SDK_INT >= 12 ? this.b.getFd() : c.getInt(this.b.getFileDescriptor());
            } catch (Throwable th) {
                th.printStackTrace();
            }
        }
        return -1;
    }

    public String d() {
        return this.a.getPath();
    }

    public long e() {
        if (this.b != null) {
            try {
                return this.b.getStatSize();
            } catch (Throwable th) {
            }
        }
        return 0L;
    }

    public boolean equals(Object obj) {
        return (obj instanceof f) && this.a.equals(((f) obj).a);
    }

    public long f() {
        try {
            return new File(this.a.getPath()).lastModified();
        } catch (Throwable th) {
            return 0L;
        }
    }

    protected void finalize() {
        h();
    }

    public Uri g() {
        return this.a;
    }

    public void h() {
        if (this.b != null) {
            try {
                this.b.close();
            } catch (Throwable th) {
            }
        }
        this.b = null;
    }

    public int hashCode() {
        return this.a.hashCode();
    }
}
