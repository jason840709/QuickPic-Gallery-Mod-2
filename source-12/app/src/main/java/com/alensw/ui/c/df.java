package com.alensw.ui.c;

/** Picture and media details model. Collects image dimensions, file statistics, dates and metadata for the details and editing UI. */
public class df {
    public static final java.lang.String[] a = {"mime_type", "resolution", "duration", "datetaken"};
    private static java.text.DateFormat b;
    private static java.text.DateFormat c;
    private final android.content.Context d;
    private android.net.Uri e;
    private char f;
    private long g;
    private long h;
    private java.lang.String i;
    private java.lang.String j;
    private com.alensw.b.h.k k;
    private boolean l;
    private boolean m;

    public df(android.content.Context context, android.net.Uri uri, char c2, java.lang.String str, com.alensw.b.h.k kVar) {
        this.d = context;
        if (b == null) {
            b = android.text.format.DateFormat.getDateFormat(context);
            c = android.text.format.DateFormat.getTimeFormat(context);
        }
        a(uri, c2, str, kVar);
    }

    public df(android.content.Context context, com.alensw.bean.CommonFile commonFile, com.alensw.b.h.k kVar) {
        this.d = context;
        if (b == null) {
            b = android.text.format.DateFormat.getDateFormat(context);
            c = android.text.format.DateFormat.getTimeFormat(context);
        }
        a(commonFile.i(), commonFile.h(), commonFile.b(), kVar);
        java.lang.String strJ = commonFile.j();
        if (strJ != null) {
            this.i = strJ;
        }
    }

    static android.content.Context a(com.alensw.ui.c.df dfVar) {
        return dfVar.d;
    }

    public static android.net.Uri a(android.net.Uri uri, char c2) {
        return "file".equals(uri.getScheme()) ? a(uri.getPath(), c2) : uri;
    }

    public static android.net.Uri a(java.lang.String str, char c2) {
        android.net.Uri uriB = io.github.jason840709.quickpic.QuickApp.s.b(str, c2);
        return uriB == null ? io.github.jason840709.quickpic.FileProvider.a(str) : uriB;
    }

    private void a(boolean z) {
        if (this.f != 'V') {
            com.alensw.b.c.f fVarC = null;
            if (z && (fVarC = c()) != null) {
                this.h = fVarC.e();
                com.alensw.b.h.c cVarA = com.alensw.b.h.c.a(fVarC, true);
                if (cVarA != null) {
                    cVarA.a(this.k, fVarC.f());
                    cVarA.a();
                }
            }
            if (this.k.a == 0 || this.k.b == 0 || this.h == 0) {
                if (fVarC == null) {
                    fVarC = c();
                }
                if (fVarC != null) {
                    com.alensw.b.h.a aVar = new com.alensw.b.h.a();
                    if (com.alensw.b.h.b.b(fVarC, aVar)) {
                        this.k.a = aVar.outWidth;
                        this.k.b = aVar.outHeight;
                        this.k.o = aVar.outMimeType;
                    }
                    this.h = fVarC.e();
                }
            }
            if (this.k.j == 0 && this.i != null) {
                this.k.j = new java.io.File(this.i).lastModified();
            }
            if (this.k.a > 0 && this.k.b > 0) {
                this.j = java.lang.Integer.toString(this.k.a) + "x" + this.k.b + "=" + com.alensw.b.l.b.b(this.k.a * this.k.b);
            }
            if (fVarC != null) {
                fVarC.h();
            }
        } else if (this.i != null) {
            java.lang.String[] strArrA = io.github.jason840709.quickpic.QuickApp.s.a(this.i, this.f, a);
            if (strArrA != null) {
                this.k.o = strArrA[0];
                this.j = strArrA[1];
                this.g = com.alensw.b.l.b.a(strArrA[2], 0L);
                this.k.j = com.alensw.b.l.b.a(strArrA[3], 0L);
            }
            this.h = new java.io.File(this.i).length();
        }
        if (this.k.o != null || this.i == null) {
            return;
        }
        this.k.o = com.alensw.b.f.c.a(this.i, this.f);
    }

    static long b(com.alensw.ui.c.df dfVar) {
        return dfVar.d();
    }

    private com.alensw.b.c.f c() {
        try {
            return com.alensw.b.c.f.a(this.d.getContentResolver(), this.e);
        } catch (java.lang.Throwable th) {
            return null;
        }
    }

    static com.alensw.b.h.k c(com.alensw.ui.c.df dfVar) {
        return dfVar.k;
    }

    private long d() {
        java.io.File file = new java.io.File(this.i);
        long jLastModified = file.lastModified();
        try {
            if (this.f == 'V' && this.k.j == jLastModified) {
                this.k.j = com.alensw.b.l.b.a(file, this.f, this.k.j);
            }
            if (file.setLastModified(this.k.j)) {
                jLastModified = this.k.j;
            }
        } catch (java.lang.Throwable th) {
        }
        com.alensw.a.ba baVar = io.github.jason840709.quickpic.QuickApp.s;
        java.lang.Integer numA = baVar.a(this.i, this.f);
        if (numA != null) {
            android.content.ContentValues contentValues = new android.content.ContentValues();
            contentValues.put("datetaken", java.lang.Long.valueOf(this.k.j));
            contentValues.put("date_modified", java.lang.Integer.valueOf((int) (jLastModified / 1000)));
            baVar.a(com.alensw.a.ba.a(this.f), contentValues, "_id=" + numA, (java.lang.String[]) null);
        }
        io.github.jason840709.quickpic.QuickApp.r.updateModifiedTime(this.i, (int) (jLastModified / 1000));
        return jLastModified;
    }

    public java.lang.String a(char c2) {
        a();
        java.lang.StringBuilder sb = new java.lang.StringBuilder(256);
        if (this.j != null) {
            java.lang.String strSubstring = this.j;
            int iLastIndexOf = strSubstring.lastIndexOf(61);
            if (iLastIndexOf != -1) {
                strSubstring = strSubstring.substring(0, iLastIndexOf);
            }
            sb.append(strSubstring);
        }
        if (this.g != 0) {
            sb.append(c2).append(com.alensw.b.l.b.a(this.g));
        }
        if (this.k.n != null) {
            sb.append(c2).append(this.k.n);
        }
        if (this.k.j != 0) {
            sb.append(c2).append(a(this.k.j));
        }
        return sb.toString();
    }

    public java.lang.String a(long j) {
        java.lang.StringBuffer stringBuffer = new java.lang.StringBuffer();
        java.text.FieldPosition fieldPosition = new java.text.FieldPosition(0);
        b.format(java.lang.Long.valueOf(j), stringBuffer, fieldPosition);
        stringBuffer.append(' ');
        return c.format(java.lang.Long.valueOf(j), stringBuffer, fieldPosition).toString();
    }

    public java.lang.String a(android.net.Uri uri) {
        this.e = uri;
        if (com.alensw.b.j.a.d(uri)) {
            this.i = com.alensw.b.j.a.b(uri);
        }
        if (this.i == null || this.i.length() == 0) {
            this.i = uri.getPath();
        }
        return this.i;
    }

    public void a() {
        if (this.l) {
            return;
        }
        a(this.m);
        this.l = true;
    }

    public void a(android.net.Uri uri, char c2, java.lang.String str, com.alensw.b.h.k kVar) {
        a(uri);
        this.f = c2;
        this.g = 0L;
        this.h = 0L;
        this.j = null;
        if (c2 == 0) {
            if (kVar != null && kVar.o != null) {
                this.f = kVar.o.startsWith("video/") ? 'V' : 'I';
            } else if (this.i != null) {
                this.f = com.alensw.b.f.c.a(this.i);
            }
        }
        if (kVar != null) {
            this.k = new com.alensw.b.h.k(kVar);
        } else {
            this.k = new com.alensw.b.h.k();
            this.k.o = str;
        }
        this.l = false;
        this.m = kVar == null;
    }

    public void a(android.view.View view) {
        a();
        java.lang.String str = this.k.o;
        if (str == null || "image/webp".equals(str)) {
            str = "image/*";
        }
        android.net.Uri uriA = a(this.e, this.f);
        android.content.Intent intent = new android.content.Intent("android.intent.action.SEND");
        intent.setType(str);
        intent.addFlags(1);
        intent.putExtra("android.intent.extra.STREAM", uriA);
        com.alensw.jni.ModernShare.show(this.d, intent);
    }

    public void a(android.view.View view, android.os.Bundle bundle) {
        a();
        android.net.Uri uriA = a(this.e, this.f);
        android.content.Intent intent = new android.content.Intent("android.intent.action.EDIT");
        intent.setDataAndType(uriA, "image/*");
        intent.addFlags(1);
        intent.putExtra("noFaceDetection", true);
        intent.putExtra("scale", true);
        com.alensw.ui.activity.a.a(this.d, intent, io.quickpic.eink.R.string.edit, view, new com.alensw.ui.c.dl(this, bundle));
    }

    public void a(java.lang.String str, com.alensw.ui.c.GpsCoordinatesCallback doVar) {
        a();
        com.alensw.ui.a.u uVarA = com.alensw.ui.a.u.a(this.d, 0, io.quickpic.eink.R.layout.details);
        if (uVarA == null) {
            return;
        }
        uVarA.setTitle(str);
        java.util.ArrayList arrayList = new java.util.ArrayList(16);
        java.lang.String strC = this.i;
        if (strC == null) {
            strC = a(this.e);
        }
        if (!strC.startsWith("/")) {
            strC = com.alensw.b.j.a.c(this.d.getContentResolver(), this.e);
        }
        arrayList.add(new android.util.Pair(io.quickpic.eink.R.string.path, strC));
        if (this.k.m != null) {
            arrayList.add(new android.util.Pair(io.quickpic.eink.R.string.pic_description, this.k.m));
        }
        if (this.k.o != null) {
            arrayList.add(new android.util.Pair(io.quickpic.eink.R.string.pic_type, com.alensw.b.h.j.a(this.i) ? this.k.o + " (3D)" : this.k.o));
        }
        if (this.h != 0) {
            arrayList.add(new android.util.Pair(io.quickpic.eink.R.string.pic_size, android.text.format.Formatter.formatFileSize(this.d, this.h)));
        }
        if (this.j != null) {
            java.lang.String str2 = this.j;
            if (this.k.d != 0) {
                str2 = str2 + " " + this.k.d + (char) 176;
            }
            arrayList.add(new android.util.Pair(io.quickpic.eink.R.string.pic_resolution, str2));
        }
        if (this.k.l != null) {
            arrayList.add(new android.util.Pair(io.quickpic.eink.R.string.pic_camera, this.k.l));
        }
        if (this.k.n != null) {
            arrayList.add(new android.util.Pair(io.quickpic.eink.R.string.pic_exif_info, this.k.n));
        }
        if (this.k.j != 0) {
            arrayList.add(new android.util.Pair(io.quickpic.eink.R.string.pic_date, a(this.k.j)));
        }
        if (this.k.k != null) {
            arrayList.add(new android.util.Pair(io.quickpic.eink.R.string.pic_address, com.alensw.b.l.b.a("(%.7f,%.7f)", this.k.k[0], this.k.k[1])));
        }
        android.view.LayoutInflater layoutInflater = (android.view.LayoutInflater) this.d.getSystemService("layout_inflater");
        android.widget.TableLayout tableLayout = (android.widget.TableLayout) uVarA.findViewById(io.quickpic.eink.R.id.items);
        tableLayout.setColumnShrinkable(1, true);
        java.util.Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            android.util.Pair pair = (android.util.Pair) it.next();
            android.widget.TableRow tableRow = (android.widget.TableRow) layoutInflater.inflate(io.quickpic.eink.R.layout.detail_item, (android.view.ViewGroup) null);
            tableLayout.addView(tableRow);
            ((android.widget.TextView) tableRow.findViewById(io.quickpic.eink.R.id.key)).setText(((java.lang.Integer) pair.first).intValue());
            ((android.widget.TextView) tableRow.findViewById(io.quickpic.eink.R.id.value)).setText((java.lang.CharSequence) pair.second);
        }
        if (this.k.k != null) {
            float[] fArr = this.k.k;
            android.widget.TextView textView = (android.widget.TextView) ((android.widget.TableRow) tableLayout.getChildAt(tableLayout.getChildCount() - 1)).findViewById(io.quickpic.eink.R.id.value);
            textView.setOnClickListener(new com.alensw.ui.c.dg(this, fArr, textView));
            com.alensw.b.d.f.a(this.d).a(fArr[0], fArr[1], 0L, new com.alensw.ui.c.dh(this, textView));
        }
        uVarA.setButton(-1, this.d.getString(17039370), new com.alensw.ui.c.di(this));
        if (doVar != null && this.k.j != 0 && this.i != null && this.i.startsWith("/")) {
            uVarA.setButton(-2, this.d.getString(io.quickpic.eink.R.string.fix_date), new com.alensw.ui.c.dj(this, doVar));
        }
        com.alensw.ui.a.f.a(uVarA);
    }

    public void b(android.view.View view) {
        a();
        if (this.k.k != null) {
            com.alensw.ui.activity.a.a(this.d, this.k.k[0], this.k.k[1], view);
        } else {
            android.widget.Toast.makeText(this.d, io.quickpic.eink.R.string.no_location_in_picture, 1).show();
        }
    }

    public void b(android.view.View view, android.os.Bundle bundle) {
        a();
        java.lang.String str = this.i;
        if (str != null) {
            com.alensw.ui.c.ScreenSaverHelper.showScreenSaverDialog(this.d, str, new com.alensw.ui.c.df$SetAsCallback(this, view, bundle));
        } else {
            c(view);
        }
    }

    public boolean b() {
        return this.k != null && this.k.h;
    }

    public void c(android.view.View view) {
        android.net.Uri uriA = a(this.e, this.f);
        android.content.Intent intent = new android.content.Intent("android.intent.action.ATTACH_DATA");
        intent.setDataAndType(uriA, "image/*");
        intent.addFlags(1);
        intent.putExtra("mimeType", intent.getType());
        com.alensw.ui.activity.a.a(this.d, intent, io.quickpic.eink.R.string.set_as, view, new com.alensw.ui.c.dm(this, uriA));
    }
}
