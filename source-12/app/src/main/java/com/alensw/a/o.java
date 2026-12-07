package com.alensw.a;

/** Persisted included and excluded folder list. */
public class o {
    private static com.alensw.a.o b;
    private final com.alensw.b.c.a a = new com.alensw.b.c.a(16);

    public static synchronized com.alensw.a.o a(android.content.Context context) {
        if (b == null) {
            b = new com.alensw.a.o();
            b.b(context);
        }
        return b;
    }

    private void b(android.content.Context context) {
        this.a.a(com.alensw.b.l.b.b(context, "folder_list"));
    }

    public String a() {
        java.util.ArrayList arrayListA = a(false);
        int size = arrayListA.size();
        if (size == 0) {
            return null;
        }
        String str = (String) arrayListA.get(0);
        if (size == 1) {
            return str;
        }
        StringBuilder sb = new StringBuilder();
        int length = str.length();
        int iIndexOf = str.indexOf(java.io.File.separatorChar);
        while (iIndexOf >= 0 && iIndexOf < length - 1) {
            int iIndexOf2 = str.indexOf(java.io.File.separatorChar, iIndexOf + 1);
            int i = iIndexOf2 == -1 ? length : iIndexOf2;
            String strSubstring = str.substring(iIndexOf, i);
            for (int i2 = 1; i2 < size; i2++) {
                if (!((String) arrayListA.get(i2)).startsWith(strSubstring, iIndexOf)) {
                    return sb.length() > 0 ? sb.toString() : java.io.File.separator;
                }
            }
            sb.append(strSubstring);
            iIndexOf = i;
        }
        return sb.length() > 0 ? sb.toString() : java.io.File.separator;
    }

    public synchronized java.util.ArrayList a(boolean z) {
        java.util.ArrayList arrayList;
        arrayList = new java.util.ArrayList(this.a.c());
        for (Object rawEntry : this.a.f()) {
                java.util.Map.Entry map$Entry = (java.util.Map.Entry) rawEntry;
            if (((Boolean) map$Entry.getValue()).booleanValue() == z) {
                arrayList.add(map$Entry.getKey());
            }
        }
        return arrayList;
    }

    public synchronized void a(com.alensw.a.e eVar) {
        this.a.a(eVar.getPath(), (Object) true);
        this.a.h();
    }

    public synchronized void a(java.util.ArrayList arrayList, boolean z) {
        java.util.ArrayList arrayList2 = new java.util.ArrayList(this.a.c());
        for (Object rawEntry : this.a.f()) {
                java.util.Map.Entry map$Entry = (java.util.Map.Entry) rawEntry;
            if (((Boolean) map$Entry.getValue()).booleanValue() != z) {
                arrayList2.add(map$Entry.getKey());
            }
        }
        this.a.d();
        java.util.Iterator it = arrayList2.iterator();
        while (it.hasNext()) {
            this.a.a((String) it.next(), Boolean.valueOf(!z));
        }
        java.util.Iterator it2 = arrayList.iterator();
        while (it2.hasNext()) {
            this.a.a((String) it2.next(), Boolean.valueOf(z));
        }
        this.a.h();
    }
}
