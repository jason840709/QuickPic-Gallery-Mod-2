package com.alensw.b.c;

import android.os.Environment;
import android.util.Log;
import com.alensw.jni.RustFolderCache;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public abstract class g {
    private static final String e = Environment.getExternalStorageDirectory().getPath();
    private File a;
    private boolean b;
    private boolean c = true;
    private final ConcurrentHashMap d;

    public g(int i) {
        this.d = new ConcurrentHashMap(i);
    }

    public static String a(String str, int i, String str2, String str3) {
        int length = str2.length();
        if (i < length || !str.substring(0, length).equals(str2)) {
            return null;
        }
        return str3 + str.substring(length);
    }

    private boolean a(File file, ArrayList arrayList) {
        if (RustFolderCache.canWrite(this, file)) {
            return RustFolderCache.write(this, file, arrayList, this.c);
        }
        try {
            boolean zDelete = file.delete();
            if (arrayList.isEmpty()) {
                return zDelete;
            }
            FileOutputStream fileOutputStream = new FileOutputStream(file);
            DataOutputStream dataOutputStream = new DataOutputStream(fileOutputStream);
            dataOutputStream.writeInt(2);
            dataOutputStream.writeUTF(a());
            dataOutputStream.writeInt(arrayList.size());
            Iterator it = arrayList.iterator();
            while (it.hasNext()) {
                Map.Entry entry = (Map.Entry) it.next();
                String strF = (String) entry.getKey();
                if (this.c) {
                    strF = f(strF);
                }
                Object value = entry.getValue();
                if (strF != null && value != null) {
                    dataOutputStream.writeUTF(strF);
                    a(dataOutputStream, value);
                }
            }
            dataOutputStream.close();
            fileOutputStream.close();
            return true;
        } catch (Throwable th) {
            Log.e("PropertyFile", "save: ", th);
            return false;
        }
    }

    public static String e(String str) {
        String strA;
        return (str == null || (strA = a(str, str.length(), "${SD}", e)) == null) ? str : strA;
    }

    public static String f(String str) {
        String strA;
        return (str == null || (strA = a(str, str.length(), e, "${SD}")) == null) ? str : strA;
    }

    public Object a(String str, Object obj) {
        Object objPut = this.d.put(str, obj);
        if (objPut != obj && (objPut == null || obj == null || !objPut.equals(obj))) {
            this.b = true;
        }
        return objPut;
    }

    protected abstract String a();

    protected abstract void a(DataOutputStream dataOutputStream, Object obj) throws IOException;

    public void a(boolean z) {
        this.b = z;
    }

    public boolean a(File file) {
        d();
        this.a = file;
        this.b = false;
        try {
            ConcurrentHashMap concurrentHashMap = this.d;
            FileInputStream fileInputStream = new FileInputStream(file);
            DataInputStream dataInputStream = new DataInputStream(fileInputStream);
            int i = dataInputStream.readInt();
            String utf = dataInputStream.readUTF();
            if (i == 2 && a().equals(utf)) {
                int i2 = dataInputStream.readInt();
                for (int i3 = 0; i3 < i2; i3++) {
                    String utf2 = dataInputStream.readUTF();
                    if (this.c) {
                        utf2 = e(utf2);
                    }
                    Object objB = b(dataInputStream);
                    if (utf2 != null && utf2.length() > 0 && objB != null) {
                        concurrentHashMap.put(utf2, objB);
                    }
                }
            }
            dataInputStream.close();
            fileInputStream.close();
            return concurrentHashMap.size() > 0;
        } catch (FileNotFoundException e2) {
            return false;
        } catch (Throwable th) {
            Log.e("PropertyFile", "load: ", th);
            return false;
        }
    }

    public boolean a(String str) {
        return this.d.containsKey(str);
    }

    protected abstract Object b(DataInputStream dataInputStream) throws IOException;

    public Object b(String str) {
        return this.d.get(str);
    }

    public void b(File file) {
        if (file != null) {
            this.a = file;
        }
        h();
    }

    public boolean b() {
        return this.d.isEmpty();
    }

    public int c() {
        return this.d.size();
    }

    public Object c(String str) {
        Object objRemove = this.d.remove(str);
        if (objRemove != null) {
            this.b = true;
        }
        return objRemove;
    }

    public void d() {
        this.b = this.d.size() > 0;
        this.d.clear();
    }

    public boolean d(String str) {
        return str != null && a(new File(str));
    }

    public boolean e() {
        return this.b;
    }

    public Set f() {
        return this.d.entrySet();
    }

    public HashMap g() {
        return new HashMap(this.d);
    }

    public void h() {
        if (this.a != null) {
            try {
                File file = new File(this.a.getPath());
                ArrayList arrayList = new ArrayList(this.d.size());
                arrayList.addAll(this.d.entrySet());
                if (a(file, arrayList)) {
                    this.b = false;
                }
            } catch (Throwable th) {
            }
        }
    }

    public int quickpicFolderIndexValue(Object obj) {
        throw new IllegalStateException();
    }

    public boolean quickpicFolderIndexWriter() {
        return false;
    }

    public final void quickpicPutFolderIndex(String str, int i) {
        this.d.put(str, Integer.valueOf(i));
    }

    public final boolean quickpicStartFolderIndex(File file) {
        d();
        this.a = file;
        this.b = false;
        return this.c;
    }
}
