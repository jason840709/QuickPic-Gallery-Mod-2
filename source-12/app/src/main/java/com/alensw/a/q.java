package com.alensw.a;

/** Persisted sort and view modes. */
public class q {
    private static com.alensw.a.q c;
    private final com.alensw.b.c.d b = new com.alensw.a.r(this, 16);
    public int a = 0;

    public static synchronized com.alensw.a.q a(android.content.Context context) {
        if (c == null) {
            c = new com.alensw.a.q();
            c.b(context);
        }
        return c;
    }

    private void b(android.content.Context context) {
        this.a = android.preference.PreferenceManager.getDefaultSharedPreferences(context).getInt("default_sort", 0);
        this.b.a(com.alensw.b.l.b.b(context, "folder_modes"));
        java.io.File fileA = com.alensw.b.c.b.a(context, "cfolder_modes");
        com.alensw.b.c.d dVar = new com.alensw.b.c.d(256);
        if (fileA.exists() && dVar.a(fileA)) {
            for (Object rawEntry : dVar.f()) {
                java.util.Map.Entry map$Entry = (java.util.Map.Entry) rawEntry;
                this.b.a((String) map$Entry.getKey(), map$Entry.getValue());
            }
            if (this.b.e()) {
                this.b.h();
            }
            com.alensw.b.l.b.c(fileA);
        }
    }

    public int a(com.alensw.a.e eVar) {
        Integer num = (Integer) this.b.b(eVar.getPath());
        return num != null ? num.intValue() : eVar.a(this.a);
    }

    public int a(com.alensw.bean.CommonFolder commonFolder) {
        int i = 2;
        Integer num = (Integer) this.b.b(commonFolder.i().toString());
        if (num != null) {
            return num.intValue();
        }
        int iC = commonFolder.c();
        int i2 = (iC & 16) != 0 ? 0 : 2;
        if (this.a != 0) {
            i = this.a == 5 ? 3 : this.a == 6 ? 1 : this.a;
        } else if ((iC & 32) != 0) {
            i = 1;
        }
        return com.alensw.bean.CommonFolder.a(i2, i);
    }

    public void b(com.alensw.a.e eVar) {
        this.b.a(eVar.getPath(), Integer.valueOf(eVar.d));
        this.b.h();
    }

    public void b(com.alensw.bean.CommonFolder commonFolder) {
        this.b.a(commonFolder.i().toString(), Integer.valueOf(commonFolder.l));
        this.b.h();
    }
}
