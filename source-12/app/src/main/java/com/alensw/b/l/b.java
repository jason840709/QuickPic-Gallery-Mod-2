package com.alensw.b.l;

import android.R;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.Signature;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.provider.Settings;
import android.view.Display;
import android.view.WindowManager;
import com.alensw.b.c.f;
import com.alensw.jni.FileDelete;
import com.alensw.jni.JniUtils;
import com.alensw.jni.RustDateSort;
import com.alensw.jni.RustFileOps;
import com.alensw.jni.RustPageList;
import com.alensw.jni.ScreensaverImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.TimeZone;
import java.util.UUID;
import java.util.regex.Pattern;

public class b {
    public static final char[] a;
    private static final Random b = new Random(System.nanoTime());
    private static final SimpleDateFormat c = new SimpleDateFormat("yyyyMMdd'T'HHmmss.SSS'Z'");
    private static Field d;
    private static final Pattern e;
    private static Handler f;

    static {
        c.setTimeZone(TimeZone.getTimeZone("UTC"));
        try {
            d = ArrayList.class.getDeclaredField("array");
            d.setAccessible(true);
        } catch (Throwable th) {
        }
        a = new char[]{'0', '1', '2', '3', '4', '5', '6', '7', '8', '9', 'a', 'b', 'c', 'd', 'e', 'f'};
        e = Pattern.compile("[\\\\/:*?\"<>|]");
    }

    public static int a(int i) {
        int iNextInt;
        synchronized (b) {
            iNextInt = b.nextInt(i);
        }
        return iNextInt;
    }

    public static int a(PackageInfo packageInfo, byte[] bArr, byte[] bArr2) {
        try {
            MessageDigest messageDigest = MessageDigest.getInstance("MD5");
            for (Signature signature : packageInfo.signatures) {
                messageDigest.update(signature.toByteArray());
                byte[] bArrDigest = messageDigest.digest();
                if (Arrays.equals(bArrDigest, bArr)) {
                    return 0;
                }
                if (Arrays.equals(bArrDigest, bArr2)) {
                    return 1;
                }
                messageDigest.reset();
            }
        } catch (Throwable th) {
            th.printStackTrace();
        }
        return -1;
    }

    public static int a(String str, int i) {
        try {
            return Integer.valueOf(str).intValue();
        } catch (Throwable th) {
            return i;
        }
    }

    public static int a(String str, int i, boolean z) {
        try {
            File file = new File(str);
            long jLastModified = file.lastModified();
            f fVarD = d(file);
            if (fVarD == null) {
                return -1;
            }
            int iA = com.alensw.b.h.c.a(fVarD, i, z);
            fVarD.h();
            if (iA != -1) {
                file.setLastModified(jLastModified);
            }
            return iA;
        } catch (Throwable th) {
            return -1;
        }
    }

    public static int a(List list, Object obj, Comparator comparator) {
        Integer numTryFolderSearch = RustDateSort.tryFolderSearch(list, obj, comparator);
        if (numTryFolderSearch != null) {
            return numTryFolderSearch.intValue();
        }
        if (Build.VERSION.SDK_INT >= 9) {
            try {
                Object[] objArr = (Object[]) d.get(list);
                if (objArr == null) {
                    throw new NoSuchFieldException();
                }
                return Arrays.binarySearch(objArr, 0, list.size(), obj, comparator);
            } catch (Throwable th) {
            }
        }
        return Collections.binarySearch(list, obj, comparator);
    }

    public static long a(File file, char c2, long j) {
        String path = file.getPath();
        long jLastModified = j == 0 ? file.lastModified() : j;
        if (c2 == 'I') {
            com.alensw.b.h.c cVarA = com.alensw.b.h.c.a(path, true);
            if (cVarA == null) {
                return jLastModified;
            }
            long jA = cVarA.a(jLastModified);
            cVarA.a();
            return jA;
        }
        if (Build.VERSION.SDK_INT < 10) {
            return jLastModified;
        }
        MediaMetadataRetriever mediaMetadataRetriever = new MediaMetadataRetriever();
        try {
            mediaMetadataRetriever.setDataSource(path);
            String recorded = mediaMetadataRetriever.extractMetadata(5);
            if (recorded != null) {
                long time = c.parse(recorded).getTime();
                if (time > 0) jLastModified = time;
            }
        } catch (Throwable ignored) {
            // Failed metadata extraction leaves the original modification time.
        } finally {
            try { mediaMetadataRetriever.release(); } catch (Throwable ignored) {}
        }
        return jLastModified;
    }

    public static long a(String str, long j) {
        try {
            return Long.valueOf(str).longValue();
        } catch (Throwable th) {
            return j;
        }
    }

    public static Point a(Context context) {
        Display defaultDisplay = ((WindowManager) context.getSystemService("window")).getDefaultDisplay();
        Point point = new Point();
        try {
            Display.class.getMethod("getRealSize", Point.class).invoke(defaultDisplay, point);
        } catch (Throwable th) {
            point.set(defaultDisplay.getWidth(), defaultDisplay.getHeight());
        }
        return point;
    }

    public static Drawable a(Resources resources, int i, int i2) {
        return a(resources, i, i2, -1);
    }

    public static Drawable a(Resources resources, int i, int i2, int i3) {
        try {
            return com.b.a.b.a(resources, i, i2, i3);
        } catch (Throwable th) {
            try {
                return resources.getDrawable(i);
            } catch (Throwable th2) {
                return null;
            }
        }
    }

    public static Drawable a(Resources resources, String str) {
        try {
            return resources.getDrawable(resources.getIdentifier(str, "drawable", "android"));
        } catch (Throwable th) {
            return null;
        }
    }

    public static File a(File file, String str) {
        if (file.exists()) {
            File parentFile = file.getParentFile();
            String name = file.getName();
            int iLastIndexOf = name.lastIndexOf(46);
            if (iLastIndexOf > 0) {
                if (str == null) {
                    str = name.substring(iLastIndexOf);
                }
                name = name.substring(0, iLastIndexOf);
            }
            synchronized (b.class) {
                int i = 1;
                while (true) {
                    int i2 = i;
                    file = new File(parentFile, name + (i2 < 10 ? "~0" : "~") + Integer.toString(i2) + str);
                    if (!file.exists()) {
                        break;
                    }
                    i = i2 + 1;
                }
            }
        }
        return file;
    }

    @SuppressLint({"DefaultLocale"})
    public static String a(long j) {
        int i = (int) ((500 + j) / 1000);
        int i2 = i % 60;
        int i3 = (i / 60) % 60;
        int i4 = i / 3600;
        return i4 > 0 ? String.format("%d:%02d:%02d", Integer.valueOf(i4), Integer.valueOf(i3), Integer.valueOf(i2)) : String.format("%02d:%02d", Integer.valueOf(i3), Integer.valueOf(i2));
    }

    public static String a(Resources resources, String str, String str2) {
        try {
            return resources.getString(resources.getIdentifier(str, "string", "android"));
        } catch (Throwable th) {
            return str2;
        }
    }

    public static String a(FileInputStream fileInputStream, String str) {
        try {
            FileChannel channel = fileInputStream.getChannel();
            long size = channel.size();
            MappedByteBuffer map = channel.map(FileChannel.MapMode.READ_ONLY, 0L, size);
            MessageDigest messageDigest = MessageDigest.getInstance(str);
            byte[] bArr = new byte[ScreensaverImage.MAX_AXIS];
            long j = size / 8192;
            int i = (int) (size - (j * 8192));
            for (long j2 = 0; j2 < j; j2++) {
                map.get(bArr);
                messageDigest.update(bArr);
            }
            if (i > 0) {
                map.get(bArr, 0, i);
                messageDigest.update(bArr, 0, i);
            }
            return a(messageDigest.digest());
        } catch (Throwable th) {
            return "";
        }
    }

    public static String a(String str, char c2) {
        int i = 0;
        int length = str.length();
        while (i < length && str.charAt(i) == c2) {
            i++;
        }
        while (i < length && str.charAt(length - 1) == c2) {
            length--;
        }
        return i < length ? str.substring(i, length) : "";
    }

    public static String a(String str, double d2, double d3) {
        return String.format(Locale.ENGLISH, str, Double.valueOf(d2), Double.valueOf(d3));
    }

    public static String a(String str, boolean z) {
        int iLastIndexOf = str != null ? str.lastIndexOf(46) : -1;
        if (iLastIndexOf == -1) {
            return "";
        }
        String strSubstring = str.substring(iLastIndexOf + 1);
        return z ? strSubstring.toLowerCase(Locale.ENGLISH) : strSubstring;
    }

    public static String a(byte[] bArr) {
        char[] cArr = new char[bArr.length * 2];
        for (int i = 0; i < bArr.length; i++) {
            int i2 = bArr[i] & 255;
            cArr[i * 2] = a[i2 >>> 4];
            cArr[(i * 2) + 1] = a[i2 & 15];
        }
        return new String(cArr);
    }

    public static void a(Context context, Throwable th) {
        Throwable cause = th.getCause();
        if (cause != null) {
            th.printStackTrace();
            th = cause;
        }
        th.printStackTrace();
        String message = th.getMessage();
        if (message == null || message.length() == 0) {
            message = th.getClass().getName();
        }
        c(context, message);
    }

    public static void a(SharedPreferences.Editor editor) {
        if (Build.VERSION.SDK_INT >= 9) {
            editor.apply();
        } else {
            editor.commit();
        }
    }

    public static void a(Canvas canvas, RectF rectF, float f2, Paint paint) {
        canvas.drawRect(rectF.left, rectF.top, rectF.right, rectF.top + f2, paint);
        canvas.drawRect(rectF.left, rectF.bottom - f2, rectF.right, rectF.bottom, paint);
        canvas.drawRect(rectF.left, rectF.top + f2, rectF.left + f2, rectF.bottom - f2, paint);
        canvas.drawRect(rectF.right - f2, rectF.top + f2, rectF.right, rectF.bottom - f2, paint);
    }

    public static boolean a(Context context, String str) {
        try {
            return context.getPackageManager().getPackageInfo(str, 0) != null;
        } catch (Throwable th) {
            return false;
        }
    }

    public static boolean a(f source, File destination) {
        try {
            f output = d(destination);
            boolean copied = source != null && output != null && JniUtils.fuCopyFD(source.c(), output.c());
            if (output != null) output.h();
            if (!copied) return false;
            destination.setLastModified(source.f());
        } catch (Throwable ignored) {
            // Preserve the original stat-based final check after an I/O failure.
        }
        return source.e() == destination.length() && destination.length() > 0;
    }

    public static boolean a(File file) {
        try {
            if (file.mkdir()) {
                return true;
            }
        } catch (Throwable th) {
        }
        return com.alensw.a.c.a(file);
    }

    public static boolean a(File file, File file2) {
        try {
            com.alensw.b.c.f source=com.alensw.b.c.f.a(file,true);
            boolean result=a(source,file2);
            if(source!=null)source.h();
            return result;
        } catch(Throwable failure){return false;}
    }

    public static boolean a(File file, boolean z) {
        if (z) {
            return b(new File(file, ".nomedia"));
        }
        while (file != null) {
            File file2 = new File(file, ".nomedia");
            file = file.getParentFile();
            if (!c(file2)) {
                return false;
            }
        }
        return true;
    }

    public static boolean a(String str) {
        int length;
        if (str == null || (length = str.length()) == 0) {
            return false;
        }
        for (int i = 0; i < length; i++) {
            char cCharAt = str.charAt(i);
            if ((cCharAt < '0' || cCharAt > '9') && ((cCharAt < 'a' || cCharAt > 'f') && (cCharAt < 'A' || cCharAt > 'F'))) {
                return false;
            }
        }
        return true;
    }

    public static boolean a(String str, String str2) {
        if (str == str2) {
            return true;
        }
        if (str == null || str2 == null || str.length() != str2.length()) {
            return false;
        }
        return str.equals(str2);
    }

    public static boolean a(ArrayList arrayList, Comparator comparator) {
        boolean zTrySort = RustDateSort.trySort(arrayList, comparator);
        return zTrySort ? zTrySort : quickpicOriginalDateOrder(arrayList, comparator);
    }

    public static boolean a(List list, Comparator comparator) {
        try {
            Collections.sort(list, comparator);
            return true;
        } catch (Throwable th) {
            return false;
        }
    }

    public static int b(Context context) {
        WindowManager windowManager = (WindowManager) context.getSystemService("window");
        Configuration configuration = context.getResources().getConfiguration();
        int rotation = Build.VERSION.SDK_INT >= 8 ? windowManager.getDefaultDisplay().getRotation() : 0;
        return (((rotation == 0 || rotation == 2) && configuration.orientation == 2) || ((rotation == 1 || rotation == 3) && configuration.orientation == 1)) ? 2 : 1;
    }

    public static File b(Context context, String str) {
        File fileStreamPath = context.getFileStreamPath(str);
        if (!fileStreamPath.exists()) {
            File fileA = com.alensw.b.c.b.a(context, str);
            if (fileA.exists() && a(fileA, fileStreamPath)) {
                c(fileA);
            }
        }
        return fileStreamPath;
    }

    @SuppressLint({"DefaultLocale"})
    public static String b(int i) {
        float f2;
        String str;
        float f3 = i;
        String str2 = "P";
        if (f3 > 900.0f) {
            str2 = "KP";
            f3 /= 1000.0f;
        }
        if (f3 > 900.0f) {
            str2 = "MP";
            f3 /= 1000.0f;
        }
        if (f3 > 900.0f) {
            f2 = f3 / 1000.0f;
            str = "GP";
        } else {
            String str3 = str2;
            f2 = f3;
            str = str3;
        }
        return (f2 < 1.0f ? String.format("%.2f", Float.valueOf(f2)) : f2 < 10.0f ? String.format("%.1f", Float.valueOf(f2)) : String.format("%.0f", Float.valueOf(f2))) + str;
    }

    public static String b(String str) {
        return str != null ? str.substring(str.lastIndexOf(File.separatorChar) + 1) : "";
    }

    public static String b(String str, String str2) {
        int length = str != null ? str.length() : 0;
        return (length <= 0 || str.charAt(length + (-1)) == File.separatorChar) ? str == null ? File.separator + str2 : str + str2 : str + File.separatorChar + str2;
    }

    public static boolean b(File file) {
        try {
            if (file.exists() || file.createNewFile()) return true;
        } catch (Throwable ignored) {
            // Path creation can also be negotiated by the document provider.
        }
        return com.alensw.a.c.b(file) != null;
    }

    public static boolean b(File file, String str) {
        try {
            File destination=new File(file.getParentFile(),str);
            if(destination.exists())return false;
            if(RustFileOps.move(file,destination))return true;
        } catch(Throwable ignored) { }
        return com.alensw.a.c.b(file,str);
    }

    public static String c(Context context) {
        String str;
        String string = Settings.Secure.getString(context.getContentResolver(), "android_id");
        if (string != null && !"9774d56d682e549c".equals(string)) {
            return "a:" + string;
        }
        synchronized (b.class) {
            SharedPreferences sharedPreferences = context.getSharedPreferences("device_id.xml", 0);
            String string2 = sharedPreferences.getString("device_id", "");
            if (string2 == null || string2.length() == 0) {
                string2 = UUID.randomUUID().toString();
                a(sharedPreferences.edit().putString("device_id", string2));
            }
            str = "r:" + string2;
        }
        return str;
    }

    public static String c(String str) {
        String strB = b(str);
        int iLastIndexOf = strB.lastIndexOf(46);
        return iLastIndexOf != -1 ? strB.substring(0, iLastIndexOf) : strB;
    }

    public static void c(Context context, String str) {
        c cVar = new c(context, str);
        if (context instanceof Activity) {
            ((Activity) context).runOnUiThread(cVar);
            return;
        }
        try {
            if (f == null) {
                f = new Handler(Looper.getMainLooper());
            }
            f.post(cVar);
        } catch (Throwable th) {
        }
    }

    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public static boolean c(File file) {
        try {
            if (com.alensw.jni.DeleteTiming.rawDelete(file) || !com.alensw.jni.DeleteTiming.exists(file)) {
                return true;
            }
        } catch (Throwable ignored) {
            // The provider fallback is also required on volumes without raw path access.
        }
        return com.alensw.a.c.c(file);
    }

    /** Prefix matching uses a path-component boundary, not a case-folded comparison. */
    public static boolean c(String str, String str2) {
        int length;
        int length2;
        if (str == null || str2 == null || (length = str.length()) > (length2 = str2.length()) || !str2.startsWith(str)) {
            return false;
        }
        return length == length2 || str2.charAt(length) == File.separatorChar;
    }

    public static int d(Context context) {
        if (Build.VERSION.SDK_INT >= 14) {
            try {
                TypedArray typedArrayObtainStyledAttributes = context.obtainStyledAttributes(new int[]{R.attr.selectableItemBackground});
                int resourceId = typedArrayObtainStyledAttributes.getResourceId(0, io.quickpic.eink.R.drawable.item_background);
                typedArrayObtainStyledAttributes.recycle();
                return resourceId;
            } catch (Throwable th) {
            }
        }
        return io.quickpic.eink.R.drawable.item_background;
    }

    public static f d(File file) {
        try {
            f fVarA = com.alensw.b.c.f.a(file, false);
            if (fVarA != null) {
                return fVarA;
            }
        } catch (Throwable th) {
        }
        ParcelFileDescriptor parcelFileDescriptorA = com.alensw.a.c.a(file, "rw");
        if (parcelFileDescriptorA != null) {
            return new f(Uri.fromFile(file), parcelFileDescriptorA);
        }
        return null;
    }

    public static String d(String str) {
        int iLastIndexOf;
        return (str == null || (iLastIndexOf = str.lastIndexOf(File.separatorChar)) < 0) ? str : str.substring(0, iLastIndexOf);
    }

    public static Drawable e(Context context) {
        return Build.VERSION.SDK_INT >= 21 ? context.getTheme().getDrawable(d(context)) : context.getResources().getDrawable(d(context));
    }

    public static FileOutputStream e(File file) {
        try {
            FileOutputStream fileOutputStream = new FileOutputStream(file);
            if (fileOutputStream != null) {
                return fileOutputStream;
            }
        } catch (Throwable th) {
        }
        ParcelFileDescriptor parcelFileDescriptorA = com.alensw.a.c.a(file, "rw");
        if (parcelFileDescriptorA != null) {
            return new ParcelFileDescriptor.AutoCloseOutputStream(parcelFileDescriptorA);
        }
        return null;
    }

    public static String e(String str) {
        int length = str != null ? str.length() : 0;
        String str2 = (length <= 0 || str.charAt(length + (-1)) == File.separatorChar) ? str : str + File.separatorChar;
        return str2 == null ? File.separator : str2;
    }

    public static boolean f(String str) {
        return str != null && str.contains("/.");
    }

    public static String g(String str) {
        return str == null ? "" : e.matcher(str).replaceAll("_");
    }

    public static boolean h(String str) {
        if (str != null) {
            return JniUtils.fuHasNoMedia(str);
        }
        return false;
    }

    public static boolean i(String str) {
        return str != null && c(new File(str));
    }

    public static int quickpicDelete(Context context, File file) {
        int result = FileDelete.tryDelete(context, file);
        if (result >= 0) return result;
        if (android.os.Build.VERSION.SDK_INT < 30) {
            result = com.alensw.jni.FastMediaDelete.tryDelete(context, file);
            if (result >= 0) return result;
        }
        return c(file) ? 0 : -1;
    }

    public static boolean quickpicOriginalDateOrder(ArrayList arrayList, Comparator comparator) {
        if (arrayList instanceof RustPageList) {
            return a((List) arrayList, comparator);
        }
        try {
            Object[] objArr = (Object[]) d.get(arrayList);
            if (objArr == null) {
                throw new NoSuchFieldException();
            }
            Arrays.sort(objArr, 0, arrayList.size(), comparator);
            return true;
        } catch (Throwable th) {
            return a((List) arrayList, comparator);
        }
    }
}
