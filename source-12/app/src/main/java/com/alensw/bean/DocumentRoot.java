package com.alensw.bean;

import android.database.Cursor;
import android.net.Uri;

public class DocumentRoot extends CommonRoot {
    public static final String[] s = {"root_id", "document_id", "title", "mime_type", "flags", "icon", "summary"};
    protected final String q;
    protected final String r;

    public DocumentRoot(String str, String str2, String str3, String str4, int i) {
        super(str3, str4, i);
        this.q = str;
        this.r = str2 == null ? "" : str2;
    }

    public static DocumentRoot a(String str, Cursor cursor) {
        String string = cursor.getString(0);
        DocumentRoot documentRoot = new DocumentRoot(str, cursor.getString(1), cursor.getString(2), cursor.getString(3), cursor.getInt(4));
        documentRoot.l = cursor.getInt(5);
        documentRoot.n = string;
        documentRoot.o = cursor.getString(6);
        return documentRoot;
    }

    @Override
    public Uri i() {
        if (this.j == null) {
            this.j = com.alensw.b.j.a.c(this.q, this.r);
        }
        return this.j;
    }

    public String l() {
        return this.r;
    }

    @Override

    public CommonFolder k() {
        return m();
    }

    public DocumentFolder m() {
        return new DocumentFolder(this.q, this.r, this.c, this.e, this.g, this.h, null);
    }
}
