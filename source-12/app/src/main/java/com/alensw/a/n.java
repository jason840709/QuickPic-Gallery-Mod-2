package com.alensw.a;

/** Persisted custom cover selections. */
public class n {
    private static com.alensw.a.n b;
    private final com.alensw.b.c.h a = new com.alensw.b.c.h(16);

    public static synchronized com.alensw.a.n a(android.content.Context context) {
        if (b == null) {
            b = new com.alensw.a.n();
            b.b(context);
        }
        return b;
    }

    private void b(android.content.Context context) {
        this.a.a(com.alensw.b.l.b.b(context, "folder_covers"));
    }

    public String a(android.net.Uri uri) {
        return "file".equals(uri.getScheme()) ? a(uri.getPath()) : a(uri.toString());
    }

    public String a(String str) {
        return (String) this.a.b(str);
    }

    public void a(String str, String str2) {
        if (str2 != null) {
            this.a.a(str, str2);
        } else {
            this.a.c(str);
        }
        this.a.h();
    }
}
