package com.alensw.b.g;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.util.SparseIntArray;
import android.view.*;
import com.alensw.ui.activity.ao;
import io.quickpic.eink.R;

/** Android MenuItem implementation. Keeps checked and enabled flags, icon mapping and click dispatch for the custom menu. */
public class l implements MenuItem {
    static final int CHECKABLE = 1, CHECKED = 2, DISABLED = 4, HIDDEN = 8, EXCLUSIVE = 16, WARNING = 32;
    public static final int[][] a = {
        {R.id.add, R.raw.ic_menu_add}, {R.id.camera, R.raw.ic_menu_camera},
        {R.id.clear, R.raw.ic_menu_cancel}, {R.id.crop, R.raw.ic_menu_crop},
        {R.id.delete, R.drawable.ic_bar_delete}, {R.id.done, R.raw.ic_menu_done},
        {R.id.download, R.raw.ic_menu_download}, {R.id.flip, R.raw.ic_menu_flip},
        {R.id.help, R.drawable.ic_bar_help}, {R.id.retry, R.raw.ic_menu_retry},
        {R.id.rotate, R.raw.ic_menu_rotate}, {R.id.rotation, R.raw.ic_menu_rotation},
        {R.id.search, R.raw.ic_menu_search}, {R.id.select, R.drawable.ic_bar_select},
        {R.id.share, R.drawable.ic_bar_share}, {R.id.shrink, R.raw.ic_menu_shrink},
        {R.id.slideshow, R.drawable.ic_bar_slideshow}, {R.id.upload, R.raw.ic_menu_upload}
    };
    public static final SparseIntArray b = new SparseIntArray(a.length);
    static {
        for (int[] mapping : a) b.put(mapping[0], mapping[1]);
    }

    private final b c;
    private final Context d;
    private final int e, f; // group and item IDs
    private int g;
    private CharSequence h;
    private Drawable i;
    private Object j;
    private SubMenu k;
    private OnMenuItemClickListener l;

    public l(b menu, Context context, int group, int id, CharSequence title) {
        c = menu;
        d = context;
        e = group;
        f = id;
        h = title;
    }

    private static Drawable loadResource(Resources res, int resourceId, int tint, int size) {
        try { return com.b.a.b.a(res, resourceId, tint, size); }
        catch (Throwable unsupportedFormat) { return res.getDrawable(resourceId); }
    }

    public static Drawable a(Context context, MenuItem item) {
        int tint = ao.b(context, R.attr.colorActionIcon);
        int size = context.getResources().getDimensionPixelSize(R.dimen.menu_icon_size);
        return a(context, item, tint, size);
    }

    public static Drawable a(Context context, MenuItem item, int tint, int size) {
        int resourceId = b.get(item.getItemId());
        if (resourceId == 0) return null;
        Drawable icon = loadResource(context.getResources(), resourceId, tint, size);
        if (icon != null) item.setIcon(icon);
        return icon;
    }

    public static Drawable a(Context context, Object source, int tint, int size) {
        try {
            if (source instanceof Integer) return loadResource(context.getResources(), (Integer)source, tint, size);
            if (source instanceof ResolveInfo) return ((ResolveInfo)source).loadIcon(context.getPackageManager());
        } catch (Throwable unavailable) {}
        return null;
    }

    public static l a(View target) { return new l(null, target.getContext(), 0, target.getId(), null); }
    public MenuItem a(ResolveInfo activity) { j = activity; return this; }
    public l a(int flags) { g = flags; return this; }
    public void a() { if (j != null) i = null; }
    protected void a(SubMenu submenu) { k = submenu; }
    public int b() { return g; }
    protected boolean c() { return l != null && l.onMenuItemClick(this); }

    @Override public int getItemId() { return f; }
    @Override public int getGroupId() { return e; }
    @Override public int getOrder() { return 0; }
    @Override public CharSequence getTitle() { return h; }
    @Override public CharSequence getTitleCondensed() { return h; }
    @Override public MenuItem setTitle(CharSequence title) { h = title; return this; }
    @Override public MenuItem setTitle(int id) {
        if (id != 0) setTitle(d.getString(id));
        return this;
    }
    @Override public MenuItem setTitleCondensed(CharSequence ignored) { return this; }

    @Override public Drawable getIcon() {
        if (i != null) return i;
        if (j == null) {
            int resourceId = b.get(f);
            if (resourceId != 0) j = resourceId;
        }
        if (j != null) i = a(d, j, c.a, c.c);
        return i;
    }

    @Override public MenuItem setIcon(int resource) { j = resource == 0 ? null : Integer.valueOf(resource); return this; }
    @Override public MenuItem setIcon(Drawable icon) { i = icon; j = null; return this; }
    @Override public SubMenu getSubMenu() { return k; }
    @Override public boolean hasSubMenu() { return k != null; }
    @Override public MenuItem setOnMenuItemClickListener(OnMenuItemClickListener click) { l = click; return this; }
    @Override public boolean isCheckable() { return (g & CHECKABLE) != 0; }
    @Override public boolean isChecked() { return (g & CHECKED) != 0; }
    @Override public boolean isVisible() { return (g & HIDDEN) == 0; }
    @Override public boolean isEnabled() { return (g & DISABLED) == 0; }

    private MenuItem flag(int mask, boolean on) {
        g = on ? g | mask : g & ~mask;
        return this;
    }

    @Override public MenuItem setCheckable(boolean on) { return flag(CHECKABLE, on); }
    @Override public MenuItem setVisible(boolean visible) { return flag(HIDDEN, !visible); }
    @Override public MenuItem setEnabled(boolean enabled) { return flag(DISABLED, !enabled); }
    @Override public MenuItem setChecked(boolean checked) {
        if (checked && e != 0 && (g & EXCLUSIVE) != 0) {
            for (int index = 0; index < c.size(); index++) {
                MenuItem peer = c.getItem(index);
                if (peer instanceof l && peer.getGroupId() == e) ((l)peer).g &= ~CHECKED;
            }
        }
        return flag(CHECKED, checked);
    }

    // The original custom menu uses direct item callbacks, with no shortcut or action-view layer.
    @Override public MenuItem setIntent(Intent intent) { return this; }
    @Override public Intent getIntent() { return null; }
    @Override public MenuItem setShortcut(char digit, char letter) { return this; }
    @Override public MenuItem setNumericShortcut(char shortcut) { return this; }
    @Override public char getNumericShortcut() { return 0; }
    @Override public MenuItem setAlphabeticShortcut(char shortcut) { return this; }
    @Override public char getAlphabeticShortcut() { return 0; }
    @Override public ContextMenu.ContextMenuInfo getMenuInfo() { return null; }
    @Override public void setShowAsAction(int flags) {}
    @Override public MenuItem setShowAsActionFlags(int flags) { return null; }
    @Override public MenuItem setActionView(View view) { return this; }
    @Override public MenuItem setActionView(int resource) { return this; }
    @Override public View getActionView() { return null; }
    @Override public MenuItem setActionProvider(ActionProvider provider) { return this; }
    @Override public ActionProvider getActionProvider() { return null; }
    @Override public boolean expandActionView() { return false; }
    @Override public boolean collapseActionView() { return false; }
    @Override public boolean isActionViewExpanded() { return false; }
    @Override public MenuItem setOnActionExpandListener(OnActionExpandListener listener) { return this; }
}
