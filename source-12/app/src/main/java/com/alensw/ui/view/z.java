package com.alensw.ui.view;

import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;
import java.util.HashMap;
import java.util.Iterator;

public abstract class z extends BaseAdapter {
    private final int a;
    private final int b;
    private final HashMap c = new HashMap(256);
    private final HashMap d = new HashMap(64);

    public z(int i, int i2) {
        this.a = i;
        this.b = i2;
    }

    public static void a(ImageView imageView, com.alensw.b.h.h hVar) {
        if (hVar != null) {
            hVar.l();
        }
        Object tag = imageView.getTag();
        if (tag != null && (tag instanceof com.alensw.b.h.h)) {
            ((com.alensw.b.h.h) tag).m();
        }
        imageView.setTag(hVar);
        imageView.setImageBitmap((hVar == null || !hVar.j()) ? null : hVar.d());
    }

    public abstract Uri a(int i, View view);

    public abstract View a(int i, ViewGroup viewGroup);

    public ImageView a(Uri uri) {
        return (ImageView) this.d.get(uri);
    }

    public void a() {
        Iterator it = this.d.values().iterator();
        while (it.hasNext()) {
            a((ImageView) it.next(), (com.alensw.b.h.h) null);
        }
        this.d.clear();
        this.c.clear();
    }

    @Override
    public final View getView(int i, View view, ViewGroup viewGroup) {
        if (view == null) {
            view = a(i, viewGroup);
        }
        ImageView imageView = (ImageView) view.findViewById(this.a);
        TextView textView = (TextView) view.findViewById(this.b);
        Uri uriA = a(i, view);
        if (uriA == null) {
            if (imageView != null) {
                a(imageView, (com.alensw.b.h.h) null);
            }
            if (textView != null) {
                textView.setText((CharSequence) null);
            }
        } else {
            com.alensw.bean.CommonFile commonFileA = (com.alensw.bean.CommonFile) this.c.get(uriA);
            if (commonFileA == null) {
                commonFileA = com.alensw.bean.UriFile.a(uriA);
                this.c.put(uriA, commonFileA);
            }
            com.alensw.bean.CommonFile commonFile = commonFileA;
            if (imageView != null) {
                this.d.put(uriA, imageView);
                com.alensw.b.h.h hVarQuickpicAcquireThumbnail = io.github.jason840709.quickpic.QuickApp.w.quickpicAcquireThumbnail(commonFile);
                a(imageView, hVarQuickpicAcquireThumbnail);
                if (hVarQuickpicAcquireThumbnail != null) {
                    hVarQuickpicAcquireThumbnail.m();
                }
                if (hVarQuickpicAcquireThumbnail == null) {
                    io.github.jason840709.quickpic.QuickApp.t.a(commonFile, false, (com.alensw.a.aj) new com.alensw.ui.view.aa(this, imageView, uriA));
                }
            }
            if (textView != null) {
                textView.setText(commonFile.a());
            }
        }
        return view;
    }
}
