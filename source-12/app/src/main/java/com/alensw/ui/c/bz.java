package com.alensw.ui.c;

/** Moments timeline controller. Builds date groups from the media model and dispatches selections to the shared file-operation flows. */
public class bz extends com.alensw.ui.c.a {
    protected static final java.lang.String[] B = {"Pictures", "Photos", "Picture", "Photo"};
    private static final com.alensw.b.a.h N = new com.alensw.b.a.h(256);
    protected static java.lang.String f;
    protected static int g;
    protected static float h;
    protected static int i;
    private com.alensw.a.e M;
    protected com.alensw.ui.view.ImageGridView j;
    protected com.alensw.ui.view.PathBar k;
    protected com.alensw.a.x l;
    protected com.alensw.b.h.h m;
    protected boolean n;
    protected boolean o;
    protected boolean p;
    protected int q;
    protected int r;
    protected int s;
    protected int t;
    protected int u;
    protected int w;
    protected int x;
    protected float y;
    protected int v = -1;
    protected com.alensw.a.e z = new com.alensw.a.e(com.alensw.a.e.b, 0);
    protected final java.util.LinkedHashSet A = new java.util.LinkedHashSet(64);
    private final android.graphics.Rect L = new android.graphics.Rect();
    private final com.alensw.ui.view.aj O = new com.alensw.ui.c.ci(this);

    public static java.lang.String c(int i2) {
        java.lang.String str = (java.lang.String) N.a(java.lang.Integer.valueOf(i2));
        if (str != null) {
            return str;
        }
        java.lang.String strB = io.github.jason840709.quickpic.QuickApp.b(1000L * i2);
        N.a(java.lang.Integer.valueOf(i2), strB);
        return strB;
    }

    protected static java.io.File t() {
        for (java.lang.String str : B) {
            java.io.File file = new java.io.File(com.alensw.a.e.b + java.io.File.separatorChar + str + java.io.File.separatorChar);
            if (file.exists()) {
                return file;
            }
        }
        return new java.io.File(com.alensw.a.e.b);
    }

    @Override
    public void onResume() {
        java.lang.String string;
        boolean z = false;
        super.onResume();
        // Do not leave album covers behind work queued by the folder we just left.
        io.github.jason840709.quickpic.QuickApp.t.a(true);
        android.content.SharedPreferences defaultSharedPreferences = android.preference.PreferenceManager.getDefaultSharedPreferences(this.C);
        this.j.setHorizontal(defaultSharedPreferences.getBoolean("horizontal_scroll", this.j.c));
        int iA = com.alensw.a.x.a(this.o, this.s, this.t);
        int iE = this.l.e();
        boolean z2 = iA != iE;
        if (z2) {
            b(iE);
        }
        boolean z3 = a(this.u) || z2;
        if (z3 || !this.o) {
            z = z3;
        } else if (this.z == null || this.z.e != g || !this.z.getPath().equals(f)) {
            z = true;
        }
        if (z) {
            a(true);
        } else {
            u();
        }
        if (this.u != 3 || (string = defaultSharedPreferences.getString("dest_folder", null)) == null) {
            return;
        }
        com.alensw.a.e eVar = new com.alensw.a.e(string, -1);
        eVar.d = com.alensw.a.q.a(this.C).a(eVar);
        int iA2 = this.l.a(eVar);
        if (iA2 >= 0) {
            this.j.post(new com.alensw.ui.c.ca(this, iA2));
        }
    }

    @Override
    public void onContentInsetsChanged(int i2, int i3, int i4, int i5) {
        super.onContentInsetsChanged(i2, i3, i4, i5);
        p();
    }

    @Override
    public void onActivityResult(int i2, int i3, android.content.Intent intent) {
        android.net.Uri data;
        java.lang.String strJ;
        if (i2 == 1 && i3 == -1 && (data = intent.getData()) != null && this.M != null && (strJ = com.alensw.bean.UriFile.a('I', data, intent.getType()).j()) != null) {
            com.alensw.a.n.a(this.C).a(this.M.getPath(), strJ);
            c(this.M);
        }
        this.M = null;
    }

    @Override
    public void onCreate(android.os.Bundle bundle) {
        java.lang.String stringExtra;
        super.onCreate(bundle);
        super.h(io.quickpic.eink.R.layout.browser);
        if (i != this.C.U) {
            i = this.C.U;
            io.github.jason840709.quickpic.QuickApp.v.c();
        }
        this.l = io.github.jason840709.quickpic.QuickApp.o;
        this.u = com.alensw.ui.activity.p.b(this.E);
        if (this.u == 0) {
            this.n = this.C.getPackageManager().hasSystemFeature("android.hardware.camera");
        }
        this.y = F().getDisplayMetrics().density;
        if (bundle != null) {
            android.net.Uri uri = (android.net.Uri) bundle.getParcelable("current_uri");
            if (uri != null && uri.getPath() != null) {
                this.z = new com.alensw.a.e(uri.getPath(), 0);
            }
            h = bundle.getFloat("scroll_pos");
        }
        this.c = (android.view.ViewGroup) f(io.quickpic.eink.R.id.bottom_bar);
        this.j = (com.alensw.ui.view.ImageGridView) f(io.quickpic.eink.R.id.grid);
        this.j.setFastScrollEnabled(true);
        this.j.setSpaceWidth((io.github.jason840709.quickpic.QuickApp.h / 320) * 2);
        java.lang.String strG = g(io.quickpic.eink.R.string.local_albums);
        if (this.u != 0) {
            stringExtra = this.E.getStringExtra("activity_title");
            if (stringExtra == null) {
                stringExtra = strG + " - " + g(io.quickpic.eink.R.string.pick);
            }
        } else {
            stringExtra = strG;
        }
        b((java.lang.CharSequence) stringExtra);
        b(android.preference.PreferenceManager.getDefaultSharedPreferences(this.C).getInt("gallery_mode", this.l.e()));
    }

    protected void a(com.alensw.a.e eVar, int i2) {
        android.net.Uri uriFromFile = android.net.Uri.fromFile(eVar);
        android.content.Intent intent = new android.content.Intent();
        if (this.u != 0) {
            android.content.Intent intent2 = this.C.getIntent();
            intent.setAction(intent2.getAction());
            intent.setDataAndType(uriFromFile, intent2.getType());
            intent.putExtras(intent2);
        } else {
            intent.setData(uriFromFile);
        }
        this.C.a(com.alensw.ui.c.ThumbnailGridController.class, intent, (android.os.Bundle) null);
    }

    public void a(com.alensw.a.e eVar, com.alensw.a.d dVar) {
        io.github.jason840709.quickpic.QuickApp.t.a(dVar, true, (com.alensw.a.aj) new com.alensw.ui.c.cd(this, eVar));
    }

    protected void a(com.alensw.a.e eVar, boolean z) {
        if (!z) {
            this.M = null;
            com.alensw.a.n.a(this.C).a(eVar.getPath(), null);
            c(eVar);
        } else {
            this.M = eVar;
            android.content.Intent intent = new android.content.Intent();
            intent.setAction("android.intent.action.GET_CONTENT");
            intent.setClass(this.C, io.github.jason840709.quickpic.GalleryActivity.class);
            intent.setType("image/*");
            com.alensw.ui.activity.a.a((android.app.Activity) this.C, intent, 1);
        }
    }

    public void a(boolean z) {
        v();
        this.v = -1;
        if (z) {
            io.github.jason840709.quickpic.QuickApp.v.c();
            io.github.jason840709.quickpic.QuickApp.w.c();
            this.l.g();
            this.A.clear();
        }
        io.github.jason840709.quickpic.QuickApp.x = false;
        u();
    }

    @Override
    @android.annotation.TargetApi(11)
    public boolean onCreateOptionsMenu(android.view.Menu menu) {
        if (this.j.d) {
            return false;
        }
        com.alensw.b.g.b.a(this.C, io.quickpic.eink.R.menu.gallery, menu);
        if (this.u == 0) {
            a(menu, io.quickpic.eink.R.id.search, 2);
        } else {
            menu.removeItem(io.quickpic.eink.R.id.search);
            menu.removeItem(io.quickpic.eink.R.id.settings);
            if (this.u == 3) {
                a(menu.findItem(io.quickpic.eink.R.id.add).setVisible(true), 2);
                if (this.o) {
                    a(menu.findItem(io.quickpic.eink.R.id.done).setVisible(true), 2);
                }
            }
        }
        if (this.n) {
            a(menu, io.quickpic.eink.R.id.camera, 2);
            return true;
        }
        menu.removeItem(io.quickpic.eink.R.id.camera);
        return true;
    }

    @Override
    @android.annotation.TargetApi(11)
    public boolean onOptionsItemSelected(android.view.MenuItem menuItem) {
        boolean z;
        int i2;
        int itemId = menuItem.getItemId();
        android.view.View viewC = this.C.c(itemId);
        int iA = com.alensw.a.x.a(this.o, this.s, this.t);
        com.alensw.a.e eVarB = this.A.size() > 0 ? (com.alensw.a.e) this.A.iterator().next() : this.l.b(this.v);
        int iCreationModeForItem = com.alensw.jni.DateSort.creationModeForItem(menuItem, this.t);
        if (iCreationModeForItem >= 0) {
            this.t = iCreationModeForItem;
        } else {
            switch (itemId) {
                case 16908319:
                    if (this.j.d) {
                        if (this.A.size() < this.l.f()) {
                            this.A.addAll(this.l.h());
                        } else {
                            this.A.clear();
                        }
                        this.j.b();
                        if (this.C.q()) {
                            this.C.a((java.lang.CharSequence) (java.lang.Integer.toString(this.A.size()) + "/" + this.l.f()), false);
                            break;
                        }
                    }
                    break;
                case io.quickpic.eink.R.id.done:
                    if (this.u == 3) {
                        com.alensw.a.e eVar = (eVarB == null && this.o) ? this.z : eVarB;
                        if (eVar == null) {
                            android.widget.Toast.makeText(this.C, io.quickpic.eink.R.string.select_a_folder, 0).show();
                            break;
                        } else {
                            a((java.io.File) eVar);
                            break;
                        }
                    }
                    break;
                case io.quickpic.eink.R.id.add:
                    if (this.o && this.z != null) {
                        com.alensw.ui.a.f.a(this.C, io.quickpic.eink.R.string.new_folder, "", (java.lang.CharSequence) null, new com.alensw.ui.c.co(this));
                        break;
                    } else {
                        com.alensw.ui.a.ae.a(this.C, 2, t(), new com.alensw.ui.c.cp(this));
                        break;
                    }
                case io.quickpic.eink.R.id.browse_mode:
                    com.alensw.b.g.b.a(this.C, viewC, new com.alensw.ui.c.cq(this));
                    break;
                case io.quickpic.eink.R.id.browse_default:
                    this.s = 0;
                    break;
                case io.quickpic.eink.R.id.browse_stack:
                    this.s = 1;
                    break;
                case io.quickpic.eink.R.id.browse_grid:
                    this.s = 3;
                    break;
                case io.quickpic.eink.R.id.browse_list:
                    this.s = 2;
                    break;
                case io.quickpic.eink.R.id.browse_explorer:
                    this.o = !this.o;
                    break;
                case io.quickpic.eink.R.id.delete:
                    java.util.Iterator it = this.A.iterator();
                    int iJ = 0;
                    while (it.hasNext()) {
                        iJ = ((com.alensw.a.e) it.next()).j() + iJ;
                    }
                    com.alensw.ui.activity.a.a(this.C, iJ, viewC, new com.alensw.ui.c.cl(this));
                    break;
                case io.quickpic.eink.R.id.search:
                    c("folders");
                    break;
                case io.quickpic.eink.R.id.sort:
                    switch (this.t) {
                        case 1:
                            z = true;
                            i2 = io.quickpic.eink.R.id.sort_by_name;
                            break;
                        case 2:
                            z = false;
                            i2 = io.quickpic.eink.R.id.sort_by_name;
                            break;
                        case 3:
                            z = true;
                            i2 = io.quickpic.eink.R.id.sort_by_date;
                            break;
                        case 4:
                            z = false;
                            i2 = io.quickpic.eink.R.id.sort_by_date;
                            break;
                        case 5:
                            z = true;
                            i2 = io.quickpic.eink.R.id.sort_by_path;
                            break;
                        case 6:
                            z = false;
                            i2 = io.quickpic.eink.R.id.sort_by_path;
                            break;
                        default:
                            z = false;
                            i2 = 0;
                            break;
                    }
                    int i3 = this.t;
                    com.alensw.ui.activity.a.a(this.C, viewC, new int[]{io.quickpic.eink.R.id.sort_by_name, io.quickpic.eink.R.id.sort_by_date, io.quickpic.eink.R.id.sort_by_path}, com.alensw.jni.DateSort.selected(i3, i2), com.alensw.jni.DateSort.reverse(i3, z));
                    break;
                case io.quickpic.eink.R.id.desktop_link:
                    if (eVarB != null) {
                        a(eVarB);
                        break;
                    }
                    break;
                case io.quickpic.eink.R.id.hide:
                    if (eVarB != null) {
                        if (!eVarB.a(true)) {
                            if (!d()) {
                                com.alensw.ui.a.f.a(this.C, io.quickpic.eink.R.string.hide, g(io.quickpic.eink.R.string.hide_confirm), new com.alensw.ui.c.cj(this, eVarB), (java.lang.Runnable) null);
                                break;
                            }
                        } else if (a(eVarB, false, (java.lang.Runnable) null)) {
                            this.j.invalidate();
                            break;
                        }
                    }
                    break;
                case io.quickpic.eink.R.id.top:
                    if (eVarB != null) {
                        eVarB.d = com.alensw.a.e.a(eVarB.c() ? 2 : 1, eVarB.a(), eVarB.d());
                        this.l.i();
                        this.j.requestLayout();
                        com.alensw.a.q.a(this.C).b(eVarB);
                        break;
                    }
                    break;
                case io.quickpic.eink.R.id.exclude:
                    z();
                    break;
                case io.quickpic.eink.R.id.rename:
                    if (eVarB != null && !d()) {
                        com.alensw.ui.a.f.a(this.C, io.quickpic.eink.R.string.rename, eVarB.getName(), (java.lang.CharSequence) null, new com.alensw.ui.c.cm(this, eVarB));
                        break;
                    }
                    break;
                case io.quickpic.eink.R.id.cover_select:
                case io.quickpic.eink.R.id.cover_default:
                    if (eVarB != null) {
                        a(eVarB, itemId == io.quickpic.eink.R.id.cover_select);
                        break;
                    }
                    break;
                case io.quickpic.eink.R.id.camera:
                    com.alensw.ui.activity.a.a(this.C, viewC);
                    break;
                case io.quickpic.eink.R.id.show_hidden:
                    o();
                    break;
                case io.quickpic.eink.R.id.sort_by_name:
                    this.t = this.t != 1 ? 1 : 2;
                    break;
                case io.quickpic.eink.R.id.sort_by_date:
                    this.t = this.t == 4 ? 3 : 4;
                    break;
                case io.quickpic.eink.R.id.sort_by_path:
                    this.t = this.t == 5 ? 6 : 5;
                    break;
                default:
                    return super.onOptionsItemSelected(menuItem);
            }
        }
        int iA2 = com.alensw.a.x.a(this.o, this.s, this.t);
        if (iA2 == iA) {
            return true;
        }
        boolean z2 = this.l.b() != this.o;
        boolean z3 = this.l.a() != this.s;
        if (z2) {
            v();
        }
        android.preference.PreferenceManager.getDefaultSharedPreferences(this.C).edit().putInt("gallery_mode", iA2).commit();
        b(iA2);
        n();
        if (z2) {
            a(true);
        } else if (z3) {
            io.github.jason840709.quickpic.QuickApp.v.c();
        }
        if (!z2) {
            return true;
        }
        this.c.startAnimation(this.C.c(this.o));
        return true;
    }

    @Override
    public void onPause() {
        super.onPause();
        v();
    }

    protected void b(int i2) {
        java.lang.String strA;
        int i3 = 2;
        boolean zB = this.l.b();
        this.l.a(i2);
        this.o = this.l.b();
        this.s = this.l.a();
        this.t = this.l.c();
        int i4 = this.j.e;
        switch (this.s) {
            case 0:
                this.w = io.github.jason840709.quickpic.QuickApp.r.albumCoverWidth;
                this.x = io.github.jason840709.quickpic.QuickApp.r.albumCoverHeight;
                this.q = 0;
                i3 = 1;
                break;
            case 1:
                this.w = io.github.jason840709.quickpic.QuickApp.r.albumCoverWidth;
                this.x = java.lang.Math.min(io.github.jason840709.quickpic.QuickApp.r.albumCoverHeight, io.github.jason840709.quickpic.QuickApp.r.thumbnailHeight);
                this.q = 2;
                i3 = 3;
                break;
            case 2:
                int[] iArrE = e();
                this.w = iArrE[0];
                this.x = iArrE[1];
                this.q = 0;
                break;
            case 3:
                this.w = io.github.jason840709.quickpic.QuickApp.r.albumCoverWidth;
                this.x = io.github.jason840709.quickpic.QuickApp.r.albumCoverHeight;
                this.q = 1;
                i3 = 3;
                break;
            default:
                i3 = i4;
                break;
        }
        io.github.jason840709.quickpic.QuickApp.v.a(((com.alensw.b.h.b.b * 1024000) / 5) / ((this.w * this.x) * 2));
        this.r = com.alensw.a.p.b(this.q);
        if (this.m != null) {
            this.m.m();
            this.m = null;
        }
        if (zB != this.o && this.u == 3) {
            this.C.invalidateOptionsMenu();
        }
        if (this.o) {
            if (com.alensw.ui.view.PathBar.a.getPath().equals(f)) {
                f = null;
            }
            if (f != null) {
                this.z = new com.alensw.a.e(f, g);
            }
            if (com.alensw.a.e.b.equals(this.z.getPath()) && (strA = com.alensw.a.o.a(this.C).a()) != null) {
                this.z = new com.alensw.a.e(strA, 0);
            }
            q();
            this.k.setPath(this.z);
        }
        this.j.b = com.alensw.ui.view.ImageGridView.a && this.r == 1;
        this.j.a(this.O, this.w, this.x);
        this.j.a(i3, true);
        if (this.j.getHeight() > 0) {
            p();
        }
        this.c.setVisibility(this.o ? 0 : 8);
    }

    @Override
    public void onViewerResult(android.content.Intent intent) {
        android.net.Uri data;
        if (intent == null || (data = intent.getData()) == null) {
            return;
        }
        java.lang.String path = data.getPath();
        int iB = this.v;
        com.alensw.a.e eVarB = this.l.b(iB);
        if (path != null && eVarB != null && !path.equals(eVarB.getPath())) {
            com.alensw.a.e eVar = new com.alensw.a.e(path, -1);
            eVar.d = com.alensw.a.q.a(this.C).a(eVar);
            iB = this.l.b(eVar);
        }
        if (iB < 0) {
            iB = -1;
        }
        this.v = iB;
        this.j.c(this.v);
    }

    @Override
    public void onSaveInstanceState(android.os.Bundle bundle) {
        if (this.z != null) {
            bundle.putParcelable("current_uri", android.net.Uri.fromFile(this.z));
        } else {
            bundle.remove("current_uri");
        }
        h = this.j.getScrollPos();
        bundle.putFloat("scroll_pos", h);
    }

    protected void b(com.alensw.a.e eVar) {
        if (eVar == null) {
            eVar = new com.alensw.a.e(com.alensw.a.e.b, 0);
        }
        this.z = eVar;
        this.v = -1;
        q();
        this.k.setPath(this.z);
        a(true);
    }

    protected void b(java.io.File file) {
        if (!file.exists() && !com.alensw.b.l.b.a(file)) {
            if (a(file.getParent())) {
                return;
            }
            android.widget.Toast.makeText(this.C, "Create folder '" + file.getName() + "' failed!", 1).show();
            return;
        }
        io.github.jason840709.quickpic.QuickApp.q.a(4, file.getPath(), null);
        com.alensw.a.e eVar = new com.alensw.a.e(file, -1);
        eVar.d = com.alensw.a.q.a(this.C).a(eVar);
        if (this.u == 3) {
            a((java.io.File) eVar);
            return;
        }
        com.alensw.ui.c.cb cbVar = new com.alensw.ui.c.cb(this, eVar);
        if (io.github.jason840709.quickpic.QuickApp.q.quickpicAlbumHidden() || !eVar.a(true)) {
            cbVar.run();
        } else {
            com.alensw.ui.a.x.a(this.C, "protect_hidden", cbVar, null);
        }
    }

    @Override
    public boolean onPrepareOptionsMenu(android.view.Menu menu) {
        if (this.j.d) {
            return false;
        }
        android.view.MenuItem menuItemFindItem = menu.findItem(io.quickpic.eink.R.id.show_hidden);
        if (menuItemFindItem != null) {
            menuItemFindItem.setTitle(io.github.jason840709.quickpic.QuickApp.q.quickpicAlbumHidden() ? io.quickpic.eink.R.string.hide_hidden : io.quickpic.eink.R.string.show_hidden);
        }
        return true;
    }

    public void c(com.alensw.a.e eVar) {
        io.github.jason840709.quickpic.QuickApp.v.c(eVar);
        this.j.d(this.l.a(eVar));
        d(eVar);
    }

    @Override
    @android.annotation.TargetApi(11)
    protected boolean onCreateSelectionMenu(android.view.Menu menu) {
        com.alensw.b.g.b.a(this.C, io.quickpic.eink.R.menu.folder, menu);
        menu.findItem(io.quickpic.eink.R.id.hide).setIcon((android.graphics.drawable.Drawable) null);
        menu.findItem(io.quickpic.eink.R.id.exclude).setIcon((android.graphics.drawable.Drawable) null);
        menu.add(0, 16908319, 0, 17039373);
        menu.removeItem(io.quickpic.eink.R.id.slideshow);
        menu.removeItem(io.quickpic.eink.R.id.browse_mode);
        menu.removeItem(io.quickpic.eink.R.id.sort);
        menu.removeItem(io.quickpic.eink.R.id.fix_date);
        a(menu, io.quickpic.eink.R.id.select, false);
        if (com.alensw.ui.activity.ao.F) {
            for (int size = menu.size() - 1; size >= 0; size--) {
                menu.getItem(size).setShowAsAction(0);
            }
        }
        a(menu, io.quickpic.eink.R.id.delete, 2);
        this.A.clear();
        this.j.setMultiSelect(true);
        return true;
    }

    public void d(com.alensw.a.e eVar) {
        com.alensw.a.p pVar;
        int i2;
        int iMin = java.lang.Math.min(this.r, eVar.j());
        java.lang.String strA = com.alensw.a.n.a(this.C).a(eVar.getPath());
        if (strA != null) {
            if (io.github.jason840709.quickpic.QuickApp.v.a(eVar)) {
                return;
            }
            a(eVar, new com.alensw.a.d(new java.io.File(strA), 'I', -1));
            return;
        }
        if (iMin == 1) {
            if (io.github.jason840709.quickpic.QuickApp.v.a(eVar)) {
                return;
            }
            a(eVar, eVar.e(0));
            return;
        }
        if (iMin > 0) {
            com.alensw.b.h.h hVar = (com.alensw.b.h.h) io.github.jason840709.quickpic.QuickApp.v.b(eVar);
            if (hVar instanceof com.alensw.a.p) {
                com.alensw.a.p pVar2 = (com.alensw.a.p) hVar;
                if (pVar2.b()) {
                    return;
                }
                i2 = 0;
                while (i2 < iMin && pVar2.a(i2)) {
                    i2++;
                }
                pVar = pVar2;
            } else {
                com.alensw.a.p pVar3 = new com.alensw.a.p(this.q, this.w, this.x, this.y, iMin, this.C.U, io.github.jason840709.quickpic.QuickApp.r.cropThumbnails);
                io.github.jason840709.quickpic.QuickApp.v.a(eVar, pVar3);
                pVar = pVar3;
                i2 = 0;
            }
            io.github.jason840709.quickpic.QuickApp.t.a(eVar.e(i2), false, (com.alensw.a.aj) new com.alensw.ui.c.ct(this, eVar, pVar, iMin, i2));
        }
    }

    @Override
    protected boolean onPrepareSelectionMenu(android.view.Menu menu) {
        int size = this.A.size();
        a(menu, io.quickpic.eink.R.id.hide, size == 1);
        a(menu, io.quickpic.eink.R.id.rename, size == 1);
        a(menu, io.quickpic.eink.R.id.cover, size == 1);
        a(menu, io.quickpic.eink.R.id.desktop_link, size == 1);
        a(menu, io.quickpic.eink.R.id.top, size == 1);
        if (size == 1) {
            com.alensw.a.e eVar = (com.alensw.a.e) this.A.iterator().next();
            menu.findItem(io.quickpic.eink.R.id.hide).setTitle(eVar.a(true) ? io.quickpic.eink.R.string.unhide : io.quickpic.eink.R.string.hide);
            menu.findItem(io.quickpic.eink.R.id.top).setTitle(eVar.c() ? io.quickpic.eink.R.string.top_cancel : io.quickpic.eink.R.string.top_on);
            a(menu, io.quickpic.eink.R.id.cover, eVar.j() > 0);
            a(menu, io.quickpic.eink.R.id.desktop_link, eVar.j() > 0);
        }
        menu.findItem(16908319).setTitle(size == this.l.f() ? io.quickpic.eink.R.string.deselect_all : 17039373);
        return true;
    }

    @Override
    public boolean f() {
        java.io.File parentFile;
        boolean z = false;
        if (this.C.q() && this.l.f() != 0) {
            this.C.d(false);
        } else if (!s() || (parentFile = this.z.getParentFile()) == null) {
            z = true;
        } else {
            b(new com.alensw.a.e(parentFile, 0));
        }
        n();
        return z;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (this.m != null) {
            this.m.m();
            this.m = null;
        }
    }

    @Override
    public android.graphics.RectF getTransitionBounds() {
        android.graphics.RectF rectF = new android.graphics.RectF();
        this.j.c(this.v);
        if (this.v < 0 || !this.j.b(this.v, rectF)) {
            return super.getTransitionBounds();
        }
        if (this.s != 0) {
            return rectF;
        }
        rectF.right = rectF.left + rectF.height();
        return rectF;
    }

    @Override
    public boolean handleMessage(android.os.Message message) {
        switch (message.what) {
            case 10:
                boolean z = message.arg1 == 1;
                this.j.setEmptyText(z ? null : g(io.quickpic.eink.R.string.loading));
                if (!z) {
                    io.github.jason840709.quickpic.QuickApp.x = false;
                    this.p = true;
                    this.l.i();
                    c(true);
                }
                return true;
            case 11:
                if (!(message.arg1 == 1)) {
                    boolean z2 = this.l.f() == 0;
                    io.github.jason840709.quickpic.QuickApp.x = message.arg2 == 1;
                    this.p = false;
                    if (io.github.jason840709.quickpic.QuickApp.x && z2) {
                        this.j.setEmptyText(g(io.quickpic.eink.R.string.no_picture_in_album));
                    } else {
                        this.j.setEmptyText(z2 ? g(io.quickpic.eink.R.string.no_picture_in_album) : null);
                        this.j.requestLayout();
                    }
                    c(false);
                } else if (!io.github.jason840709.quickpic.QuickApp.x || this.l.f() == 0) {
                    w();
                }
                return true;
            case 12:
                this.l.d((com.alensw.a.e) message.obj);
                if (this.H == 2) {
                    this.j.requestLayout();
                    this.j.a();
                }
                if (this.l.f() >= this.j.getVisibleCount() + 1) {
                    this.p = false;
                }
                return true;
            case 13:
                com.alensw.a.e eVar = (com.alensw.a.e) message.obj;
                if (this.C.q() && this.A.remove(eVar)) {
                    this.C.a((java.lang.CharSequence) (java.lang.Integer.toString(this.A.size()) + "/" + this.l.f()), false);
                }
                this.l.f(eVar);
                this.j.requestLayout();
                return true;
            case 14:
                this.p = false;
                c(false);
                if (this.H == 2) {
                    this.j.requestLayout();
                }
                return true;
            default:
                return true;
        }
    }

    @Override
    public void clearTransitionHighlight() {
        super.clearTransitionHighlight();
    }

    @Override
    protected android.net.Uri[] getSelectionUris() {
        return l();
    }

    @Override
    protected void onSelectionModeFinished() {
        this.A.clear();
        this.j.setMultiSelect(false);
    }

    public android.net.Uri[] l() {
        if (this.A.size() == 0) {
            return null;
        }
        java.util.Iterator it = this.A.iterator();
        int iJ = 0;
        while (it.hasNext()) {
            iJ = ((com.alensw.a.e) it.next()).j() + iJ;
        }
        if (iJ == 0) {
            return null;
        }
        android.net.Uri[] uriArr = new android.net.Uri[iJ];
        java.util.Iterator it2 = this.A.iterator();
        int i2 = 0;
        while (it2.hasNext()) {
            com.alensw.a.e eVar = (com.alensw.a.e) it2.next();
            int iJ2 = eVar.j();
            int i3 = 0;
            while (i3 < iJ2) {
                uriArr[i2] = eVar.d(i3);
                i3++;
                i2++;
            }
        }
        return uriArr;
    }

    protected com.alensw.b.h.h m() {
        if (this.m == null) {
            this.m = com.alensw.a.p.a(F(), this.q, this.w, this.x, this.C.U);
        }
        return this.m;
    }

    protected void n() {
    }

    public void o() {
        boolean z = !io.github.jason840709.quickpic.QuickApp.q.quickpicAlbumHidden();
        if (z) {
            com.alensw.ui.a.x.a(this.C, "protect_hidden", new com.alensw.ui.c.cr(this, z), null);
            return;
        }
        io.github.jason840709.quickpic.QuickApp.q.quickpicAlbumHidden(z);
        v();
        if (this.l.a(true)) {
            this.j.requestLayout();
        }
        u();
    }

    protected void p() {
        int iR = this.o ? r() : 0;
        this.C.a(this.L);
        this.j.setPadding(this.L.left, this.L.top, this.L.right, iR + this.L.bottom);
        this.c.setPadding(this.L.left, 0, this.L.right, this.L.bottom);
    }

    protected void q() {
        if (this.k == null) {
            int i2 = (int) (this.y * 4.0f);
            this.k = new com.alensw.ui.view.PathBar(this.C);
            this.k.setBackgroundColor(com.alensw.ui.activity.ao.b(this.C, io.quickpic.eink.R.attr.pathBarColor));
            this.k.setPadding(i2, i2, i2, i2);
            this.k.setOnClickListener(new com.alensw.ui.c.cs(this));
            this.c.addView(this.k, -1, F().getDimensionPixelSize(io.quickpic.eink.R.dimen.button_height));
        }
    }

    protected int r() {
        q();
        int height = this.k.getHeight();
        return height == 0 ? F().getDimensionPixelSize(io.quickpic.eink.R.dimen.button_height) : height;
    }

    protected boolean s() {
        return (!this.o || this.z == null || com.alensw.a.e.b.equals(this.z.getPath()) || com.alensw.ui.view.PathBar.a.equals(this.z)) ? false : true;
    }

    public void u() {
        this.j.setScrollPos(h);
        this.j.requestLayout();
        this.j.post(new com.alensw.ui.c.ce(this));
        io.github.jason840709.quickpic.QuickApp.q.a(1, this.l.h(), this.b);
        n();
        if (this.C.q()) {
            this.C.a((java.lang.CharSequence) (java.lang.Integer.toString(this.A.size()) + "/" + this.l.f()), false);
        }
    }

    public void v() {
        h = this.j.getScrollPos();
        this.j.c();
        io.github.jason840709.quickpic.QuickApp.q.c();
        io.github.jason840709.quickpic.QuickApp.t.a(true);
        x();
    }

    public void w() {
        if (this.l.d()) {
            this.l.i();
        }
        if (!this.o) {
            io.github.jason840709.quickpic.QuickApp.q.a(3, null, this.b);
            return;
        }
        this.z.n();
        f = this.z.getPath();
        g = this.z.e;
        io.github.jason840709.quickpic.QuickApp.q.a(2, this.z.getPath(), this.b);
    }

    protected void x() {
        int firstVisible = this.j.getFirstVisible();
        int lastVisible = this.j.getLastVisible();
        for (int i2 = firstVisible; i2 < lastVisible; i2++) {
            io.github.jason840709.quickpic.QuickApp.v.b(this.l.b(i2));
        }
        if (lastVisible > firstVisible) {
            io.github.jason840709.quickpic.QuickApp.v.b(lastVisible - firstVisible);
        }
    }

    protected void y() {
        java.util.ArrayList arrayList = new java.util.ArrayList(this.A.size());
        java.util.Iterator it = this.A.iterator();
        int i2 = 0;
        int iJ = 0;
        while (it.hasNext()) {
            com.alensw.a.e eVar = (com.alensw.a.e) it.next();
            arrayList.add(eVar);
            iJ += eVar.j();
            i2++;
        }
        if (iJ == 0 && i2 == 0) {
            return;
        }
        new com.alensw.ui.c.cf(this, this.C, g(io.quickpic.eink.R.string.delete), iJ, arrayList, io.github.jason840709.quickpic.QuickApp.s, io.github.jason840709.quickpic.QuickApp.r).c();
    }

    protected void z() {
        com.alensw.ui.c.cg cgVar = new com.alensw.ui.c.cg(this);
        com.alensw.a.o oVarA = com.alensw.a.o.a(this.C);
        if (this.A.size() == 1) {
            a((com.alensw.a.e) this.A.iterator().next(), new com.alensw.ui.c.ch(this, oVarA, cgVar));
            return;
        }
        java.util.Iterator it = this.A.iterator();
        while (it.hasNext()) {
            com.alensw.a.e eVar = (com.alensw.a.e) it.next();
            oVarA.a(eVar);
            this.l.f(eVar);
            this.l.e(eVar);
        }
        cgVar.run();
    }
}
