package com.alensw.ui.c;

class ci implements com.alensw.ui.view.aj {
    final com.alensw.ui.c.bz a;
    private final int b = com.alensw.a.e.b.length();
    private int c;

    ci(com.alensw.ui.c.bz bzVar) {
        this.a = bzVar;
    }

    private void quickpicOriginalThumbnailViewport(int i, int i2, int i3) {
        boolean z = true;
        if (this.a.H == 2) {
            if (i3 != 0) {
                if (i3 < 0) {
                    z = false;
                }
            } else if (this.c < 0) {
                z = false;
            }
            if (this.c != i3) {
                this.c = i3;
                io.github.jason840709.quickpic.QuickApp.t.a(false);
            }
            int i4 = i2 - i;
            for (int i5 = 0; i5 < i4; i5++) {
                com.alensw.a.x xVar = this.a.l;
                int i6 = z ? i + i5 : (i2 - 1) - i5;
                com.alensw.a.e eVarB = xVar.b(i6);
                if (eVarB != null) {
                    this.a.d(eVarB);
                }
            }
        }
    }

    @Override
    public int getCount() {
        return this.a.l.f();
    }

    @Override
    public java.lang.String getSectionLabel(int i) {
        com.alensw.a.e eVarB = this.a.l.b(i);
        return (this.a.t == 3 || this.a.t == 4) ? com.alensw.ui.c.bz.c(eVarB.e) : this.a.b(eVarB.getName());
    }

    public java.lang.String a(java.lang.String str) {
        int iLastIndexOf;
        return (str == null || (iLastIndexOf = str.lastIndexOf(java.io.File.separatorChar)) <= 0) ? str : (!str.startsWith(com.alensw.a.e.b) || iLastIndexOf <= this.b) ? (!str.startsWith("/storage/") || iLastIndexOf <= 9) ? (!str.startsWith("/mnt/") || iLastIndexOf <= 5) ? str.substring(0, iLastIndexOf) : str.substring(5, iLastIndexOf) : str.substring(9, iLastIndexOf) : str.substring(this.b, iLastIndexOf);
    }

    @Override
    public void onViewportChanged(int i, int i2, int i3) {
        quickpicOriginalThumbnailViewport(i, i2, i3);
    }

    @Override
    public void setRangeSelected(int i, int i2, boolean z) {
        while (i < i2) {
            com.alensw.a.e eVarB = this.a.l.b(i);
            if (eVarB != null) {
                if (z) {
                    this.a.A.add(eVarB);
                } else {
                    this.a.A.remove(eVarB);
                }
            }
            i++;
        }
        this.a.j.b();
        this.a.C.a((java.lang.CharSequence) (java.lang.Integer.toString(this.a.A.size()) + "/" + this.a.l.f()), false);
    }

    @Override
    public void drawTileOverlay(int i, android.graphics.Canvas canvas, android.graphics.RectF rectF) {
    }

    @Override
    public void bindTile(int i, com.alensw.ui.view.ak akVar) {
        com.alensw.a.e eVarB = this.a.l.b(i);
        int i2 = eVarB.i();
        int iJ = eVarB.j();
        if (iJ > 0) {
            akVar.a = io.github.jason840709.quickpic.QuickApp.v.quickpicAcquireThumbnail(eVarB);
        } else {
            akVar.a = this.a.m();
            if (akVar.a != null) {
                akVar.a.l();
            }
        }
        if (i2 == 0 && eVarB.g == 2) {
            akVar.c = this.a.g(io.quickpic.eink.R.string.camera);
        } else {
            akVar.c = eVarB.getName();
        }
        if (this.a.s == 2) {
            java.lang.String strC = com.alensw.ui.c.bz.c(eVarB.e);
            akVar.d[0] = iJ > 0 ? java.lang.Integer.toString(iJ) : "";
            if (this.a.o) {
                akVar.d[1] = strC;
            } else {
                akVar.d[1] = a(eVarB.getPath());
                akVar.d[2] = strC;
            }
        } else if (iJ > 0) {
            akVar.d[0] = java.lang.Integer.toString(iJ);
        }
        if (this.a.j.d && this.a.A.contains(eVarB)) {
            akVar.b = 2;
        }
        if (io.github.jason840709.quickpic.QuickApp.q.quickpicAlbumHidden() && eVarB.a(false)) {
            akVar.b |= 1;
        }
    }

    @Override
    public void onItemClick(int i) {
        if (this.a.H != 2) {
            return;
        }
        this.a.j.d(this.a.v);
        this.a.v = i;
        this.a.j.d(i);
        com.alensw.a.e eVarB = this.a.l.b(i);
        if (this.a.u == 3 && (!this.a.o || eVarB.i() == 0)) {
            this.a.a((java.io.File) eVarB);
            return;
        }
        if (!this.a.j.d) {
            if (eVarB.i() != 0) {
                this.a.b(eVarB);
                return;
            } else {
                this.a.a(eVarB, i);
                com.alensw.ui.c.a.a(this.a.C, "local");
                return;
            }
        }
        if (this.a.A.contains(eVarB)) {
            this.a.A.remove(eVarB);
        } else {
            this.a.A.add(eVarB);
        }
        this.a.j.d(i);
        if (this.a.C.q()) {
            if (this.a.A.isEmpty()) {
                this.a.C.d(false);
            } else {
                this.a.C.a((java.lang.CharSequence) (java.lang.Integer.toString(this.a.A.size()) + "/" + this.a.l.f()), false);
            }
        }
    }

    @Override
    public void onItemLongClick(int i) {
        if (this.a.H != 2) {
            return;
        }
        if (this.a.u != 0) {
            onItemClick(i);
        } else {
            if (this.a.C.q()) {
                return;
            }
            this.a.C.d(true);
            this.a.v = i;
            setRangeSelected(i, i + 1, true);
        }
    }
}
