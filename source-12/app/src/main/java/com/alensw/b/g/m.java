package com.alensw.b.g;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.MenuItem;
import android.view.SubMenu;
import android.view.View;

/** Submenu displayed inside the existing overflow window. */
public class m extends b implements SubMenu {
    private final MenuItem f;
    public m(Context context, MenuItem parent) { super(context); f = parent; }
    @Override public MenuItem getItem() { return f; }
    @Override public SubMenu setIcon(int id) { f.setIcon(id); return this; }
    @Override public SubMenu setIcon(Drawable icon) { f.setIcon(icon); return this; }
    @Override public void clearHeader() {}
    @Override public SubMenu setHeaderTitle(int title) { return this; }
    @Override public SubMenu setHeaderTitle(CharSequence title) { return this; }
    @Override public SubMenu setHeaderIcon(int id) { return this; }
    @Override public SubMenu setHeaderIcon(Drawable icon) { return this; }
    @Override public SubMenu setHeaderView(View header) { return this; }
}
