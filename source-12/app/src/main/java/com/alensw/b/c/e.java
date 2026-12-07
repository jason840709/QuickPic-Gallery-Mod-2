package com.alensw.b.c;

import android.util.Log;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public abstract class e implements Iterable {
    private File a;
    private boolean b;
    private final CopyOnWriteArrayList c = new CopyOnWriteArrayList();

    public int a(Object obj) {
        return this.c.indexOf(obj);
    }

    public Object a(int i) {
        return this.c.get(i);
    }

    public Object a(int i, Object obj) {
        Object obj2 = this.c.set(i, obj);
        if (obj2 != obj && (obj2 == null || obj == null || !obj2.equals(obj))) {
            this.b = true;
        }
        return obj2;
    }

    public abstract String a();

    public abstract void a(DataOutputStream dataOutputStream, Object obj);

    public void a(Collection collection) {
        this.c.addAll(collection);
        this.b = true;
    }

    public boolean a(File file) {
        e();
        this.a = file;
        this.b = false;
        try {
            LinkedList linkedList = new LinkedList();
            FileInputStream fileInputStream = new FileInputStream(file);
            DataInputStream dataInputStream = new DataInputStream(fileInputStream);
            int i = dataInputStream.readInt();
            String utf = dataInputStream.readUTF();
            if (i == 1 && a().equals(utf)) {
                int i2 = dataInputStream.readInt();
                for (int i3 = 0; i3 < i2; i3++) {
                    Object objB = b(dataInputStream);
                    if (objB != null) {
                        linkedList.add(objB);
                    }
                }
            }
            this.c.addAll(linkedList);
            dataInputStream.close();
            fileInputStream.close();
            return linkedList.size() > 0;
        } catch (FileNotFoundException e) {
            return false;
        } catch (Throwable th) {
            Log.e("ListFile", "load: ", th);
            return false;
        }
    }

    public abstract Object b(DataInputStream dataInputStream);

    public void b(Object obj) {
        this.c.add(obj);
        this.b = true;
    }

    public boolean b() {
        return this.c.isEmpty();
    }

    public int c() {
        return this.c.size();
    }

    public boolean c(Object obj) {
        boolean zRemove = this.c.remove(obj);
        if (zRemove) {
            this.b = true;
        }
        return zRemove;
    }

    public List d() {
        Object[] array = this.c.toArray();
        ArrayList arrayList = new ArrayList(array.length);
        for (Object obj : array) {
            arrayList.add(obj);
        }
        return arrayList;
    }

    public void e() {
        this.b = this.c.size() > 0;
        this.c.clear();
    }

    public boolean f() {
        return this.b;
    }

    public boolean g() {
        if (this.a != null) {
            try {
                boolean zDelete = this.a.delete();
                if (b()) {
                    return zDelete;
                }
                Object[] array = this.c.toArray();
                FileOutputStream fileOutputStream = new FileOutputStream(this.a);
                DataOutputStream dataOutputStream = new DataOutputStream(fileOutputStream);
                dataOutputStream.writeInt(1);
                dataOutputStream.writeUTF(a());
                dataOutputStream.writeInt(array.length);
                for (Object obj : array) {
                    a(dataOutputStream, obj);
                }
                dataOutputStream.close();
                fileOutputStream.close();
                return true;
            } catch (Throwable th) {
                Log.e("ListFile", "save: ", th);
            }
        }
        return false;
    }

    @Override
    public Iterator iterator() {
        return this.c.iterator();
    }
}
