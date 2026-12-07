package com.alensw.b.g;

import android.app.ActionBar;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;
import android.graphics.Rect;
import android.os.Build;
import android.view.*;
import android.widget.*;
import com.alensw.ui.activity.ao;
import io.quickpic.eink.R;
import java.util.ArrayList;

/** Android Menu implementation used by custom action bars and popups. Preserve the constructor and Menu APIs used by probes. */
public class b implements Menu {
    public final int a, b, c; // action tint, menu tint and icon size
    protected final Context d;
    protected final ArrayList<l> e = new ArrayList<>(8);
    private boolean f;

    public b(Context context) {
        d = context;
        a = resolveColor(context, R.attr.colorActionIcon);
        b = resolveColor(context, R.attr.colorMenuIcon);
        c = context.getResources().getDimensionPixelSize(R.dimen.menu_icon_size);
    }

    private static int resolveColor(Context context, int attribute) {
        android.util.TypedValue value = new android.util.TypedValue();
        context.getTheme().resolveAttribute(attribute, value, true);
        return context.getResources().getColor(value.resourceId);
    }

    public static void a(Context context, int resource, Menu menu) {
        try {
            ((Activity)context).getMenuInflater().inflate(resource, menu);
            if (Build.VERSION.SDK_INT < 11) return;
            int tint = ao.b(context, R.attr.colorActionIcon);
            int size = ao.b(context);
            for (int index = 0; index < menu.size(); index++) {
                MenuItem item = menu.getItem(index);
                if (item.getIcon() == null) l.a(context, item, tint, size);
            }
        } catch (Throwable unavailable) {}
    }

    public static void a(Context context, View anchor, k populate) {
        b menu = new b(context);
        if (populate.populateMenu(menu, anchor)) menu.a(anchor);
    }

    private static void a(Context context, a rows, View anchor, j select) {
        try {
            if (Build.VERSION.SDK_INT >= 11) b(context, rows, anchor, select);
            else c(context, rows, anchor, select);
        } catch (Throwable unavailable) {}
    }

    static void a(Context context, a rows, CharSequence title, j select) { b(context, rows, title, select); }
    static void a(PopupWindow popup, View anchor, int width, int height) { b(popup, anchor, width, height); }

    private SubMenu b(int group, int id, int order, CharSequence title) {
        l parent = a(group, id, order, title);
        m sub = new m(d, parent);
        parent.a(sub);
        sub.a(f);
        return sub;
    }

    private static void b(Context context, a rows, View anchor, j select) {
        Rect frame = new Rect();
        anchor.getWindowVisibleDisplayFrame(frame);
        int maxHeight = frame.height();
        if (maxHeight > frame.width() && context instanceof Activity) {
            ActionBar bar = ((Activity)context).getActionBar();
            if (bar != null) maxHeight -= bar.getHeight() * 3 / 2;
        }
        int style = Build.VERSION.SDK_INT >= 21 ? android.R.attr.actionOverflowMenuStyle : android.R.attr.popupMenuStyle;
        int[] size = rows.a();
        ListPopupWindow popup = new ListPopupWindow(context, null, style);
        popup.setAdapter(rows);
        popup.setAnchorView(anchor);
        popup.setContentWidth(size[0]);
        if (size[1] > maxHeight) popup.setHeight(maxHeight);
        popup.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);
        popup.setModal(true);
        popup.setOnItemClickListener(new f(rows, popup, size, maxHeight, select));
        int extra = anchor.getWidth() - popup.getWidth();
        if (extra > 0) {
            View root = anchor.getRootView();
            popup.setHorizontalOffset(root.getWidth() <= root.getHeight() ? extra / 2 : 0);
        }
        popup.show();
    }

    private static void b(Context context, a rows, CharSequence title, j select) {
        AlertDialog dialog = com.alensw.ui.a.f.a(context, 0, rows, new e(rows, context, select));
        if (dialog == null) return;
        if (title != null) dialog.setTitle(title);
        com.alensw.ui.a.f.a(dialog);
    }

    private static void b(PopupWindow popup, View anchor, int width, int maxHeight) {
        popup.getContentView().post(new i(popup, width));
        if (anchor.getHeight() >= maxHeight) {
            popup.showAtLocation(anchor, Gravity.CENTER_HORIZONTAL, 0, anchor.getBottom());
        } else if (anchor.isShown()) {
            popup.showAsDropDown(anchor);
        } else {
            View root = anchor.getRootView();
            popup.showAtLocation(root, Gravity.CENTER_HORIZONTAL, 0, root.getBottom());
        }
    }

    private static void c(Context context, a rows, View anchor, j select) {
        Resources res = context.getResources();
        int padding = Math.round(res.getDisplayMetrics().density * 6);
        ListView list = new ListView(context);
        list.setAdapter(rows);
        list.setDivider(null);
        PopupWindow popup = new PopupWindow(context);
        popup.setAnimationStyle(android.R.style.Animation_Dialog);
        popup.setBackgroundDrawable(com.alensw.ui.d.d.a(ao.b(context, R.attr.colorDialog), padding));
        popup.setContentView(list);
        popup.setFocusable(true);
        popup.setTouchable(true);
        popup.setOutsideTouchable(true);
        popup.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);
        int[] size = rows.a();
        int maxHeight = res.getDisplayMetrics().heightPixels * 3 / 4;
        int height = size[1] + list.getDividerHeight() * (rows.getCount() - 1);
        popup.setHeight(Math.min(height, maxHeight) + 2 * padding);
        popup.setWindowLayoutMode(0, ViewGroup.LayoutParams.WRAP_CONTENT);
        list.setScrollbarFadingEnabled(true);
        list.setOnItemClickListener(new g(rows, popup, anchor, padding, maxHeight, select));
        list.setOnKeyListener(new h(popup));
        b(popup, anchor, size[0] + 2 * padding, maxHeight);
    }

    public int a(int id) {
        for (int idx = 0; idx < e.size(); idx++) if (e.get(idx).getItemId() == id) return idx;
        return -1;
    }
    public l a(int group, int id, int order, CharSequence title) {
        l item = new l(this, d, group, id, title);
        e.add(item);
        return item;
    }
    public void a(View anchor) {
        if (anchor == null) a((CharSequence)null);
        else a(d, b(), anchor, new c(this));
    }
    public void a(CharSequence title) { b(d, b(), title, new d(this)); }
    public void a(boolean showIcons) { f = showIcons; }
    public boolean a() { return f; }

    public a b() {
        a rows = new a(d, b);
        rows.a(this);
        return rows;
    }
    public void b(int index) {
        if (index >= 0 && index < e.size()) e.remove(index);
    }

    @Override public MenuItem add(int title) { return a(0, 0, 0, d.getString(title)); }
    @Override public MenuItem add(CharSequence title) { return a(0, 0, 0, title); }
    @Override public MenuItem add(int group, int id, int order, int title) { return a(group, id, order, d.getString(title)); }
    @Override public MenuItem add(int group, int id, int order, CharSequence title) { return a(group, id, order, title); }
    @Override public SubMenu addSubMenu(int title) { return b(0, 0, 0, d.getText(title)); }
    @Override public SubMenu addSubMenu(CharSequence title) { return b(0, 0, 0, title); }
    @Override public SubMenu addSubMenu(int group, int id, int order, int title) { return b(group, id, order, d.getText(title)); }
    @Override public SubMenu addSubMenu(int group, int id, int order, CharSequence title) { return b(group, id, order, title); }
    @Override public int addIntentOptions(int group, int id, int order, ComponentName caller, Intent[] specifics,
            Intent intent, int flags, MenuItem[] items) { return 0; }

    @Override public int size() { return e.size(); }
    @Override public MenuItem getItem(int index) { return e.get(index); }
    @Override public void clear() { e.clear(); }
    @Override public void close() {}
    @Override public MenuItem findItem(int id) {
        for (l item : e) {
            if (item.getItemId() == id) return item;
            if (item.hasSubMenu()) {
                MenuItem found = item.getSubMenu().findItem(id);
                if (found != null) return found;
            }
        }
        return null;
    }

    @Override public boolean hasVisibleItems() {
        for (l item : e) if (item.isVisible()) return true;
        return false;
    }
    @Override public void removeItem(int id) { b(a(id)); }
    @Override public void removeGroup(int group) {
        for (int idx = e.size() - 1; idx >= 0; idx--) if (e.get(idx).getGroupId() == group) b(idx);
    }
    @Override public void setGroupCheckable(int group, boolean checkable, boolean exclusive) {
        int flags = (checkable ? l.CHECKABLE : 0) | (exclusive ? l.EXCLUSIVE : 0);
        for (l item : e) if (item.getGroupId() == group) item.a(flags);
    }
    @Override public void setGroupVisible(int group, boolean visible) {
        for (l item : e) if (item.getGroupId() == group) item.setVisible(visible);
    }
    @Override public void setGroupEnabled(int group, boolean enabled) {
        for (l item : e) if (item.getGroupId() == group) item.setEnabled(enabled);
    }

    @Override public boolean isShortcutKey(int code, KeyEvent key) { return false; }
    @Override public boolean performIdentifierAction(int id, int flags) { return false; }
    @Override public boolean performShortcut(int code, KeyEvent key, int flags) { return false; }
    @Override public void setQwertyMode(boolean qwerty) {}
}
