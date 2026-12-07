package com.alensw.ui.activity;

import android.content.Intent;
import android.content.res.Resources;
import android.graphics.ColorFilter;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ImageView;
import com.alensw.jni.CompatIntents;
import java.util.ArrayList;
import java.util.HashMap;

/** Theme previews using the original layout and theme/color sequence. */
public class SelectThemeActivity extends ao {
    public static final int[] a = {0, 1, 2, 3};
    public static final int[] b = {-28928,-37632,-49920,-2818048,-3862174,-1035142,-2804484,-5635841,
        -8630785,-10354454,-14064897,-12285185,-16736539,-16734786,-16738393,-16738680,-16731493,-16729737,-16731061};
    private GridView grid;
    private Drawable selectedMark;
    private int menuIconSize, cellWidth = 144;
    private final ArrayList<Preview> previews = new ArrayList<>(64);
    private final HashMap<Integer, ColorFilter> filters = new HashMap<>(4);
    private final ViewTreeObserver.OnGlobalLayoutListener adjustColumns = () -> {
        if (grid.getWidth() <= 0) return;
        int columns = grid.getWidth() / cellWidth;
        grid.setNumColumns(columns + (columns & 1));
    };

    private static final class Preview {
        final int mode, bar, background, icon;
        Preview(int mode, int bar, int background, int icon) {
            this.mode = mode; this.bar = bar; this.background = background; this.icon = icon;
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        grid = new GridView(this);
        grid.setNumColumns(2);
        grid.getViewTreeObserver().addOnGlobalLayoutListener(adjustColumns);
        setContentView(grid);
        g(true);
        Resources res = getResources();
        float density = res.getDisplayMetrics().density;
        menuIconSize = (int) (24f * density);
        cellWidth = (int) (144f * density);
        selectedMark = com.b.a.b.a(res, io.quickpic.eink.R.raw.ic_menu_done, Y);
        int gap = (int) (4f * density);
        grid.setHorizontalSpacing(gap);
        grid.setVerticalSpacing(gap);
        grid.setPadding(gap, gap, gap, gap);
        grid.setBackgroundColor(-2236963);
        grid.setDrawSelectorOnTop(true);
        Resources.Theme theme = res.newTheme();
        TypedValue value = new TypedValue();
        for (int mode : a) {
            theme.applyStyle(h(mode), true);
            previews.add(new Preview(mode, color(theme, value, io.quickpic.eink.R.attr.colorActionBar),
                    color(theme, value, io.quickpic.eink.R.attr.colorBackground), color(theme, value, io.quickpic.eink.R.attr.colorActionIcon)));
        }
        theme.applyStyle(io.quickpic.eink.R.style.Theme_DarkColor, true);
        int dark = color(theme, value, io.quickpic.eink.R.attr.colorBackground), darkIcon = color(theme, value, io.quickpic.eink.R.attr.colorActionIcon);
        theme.applyStyle(io.quickpic.eink.R.style.Theme_LightColor, true);
        int light = color(theme, value, io.quickpic.eink.R.attr.colorBackground), lightIcon = color(theme, value, io.quickpic.eink.R.attr.colorActionIcon);
        for (int color : b) {
            if (color >>> 24 == 255) previews.add(new Preview(-3, color, dark, darkIcon));
            previews.add(new Preview(-2, color, light, lightIcon));
        }
        grid.setAdapter(new ThemeAdapter());
        grid.setOnItemClickListener((parent, view, position, id) -> select(previews.get(position)));
    }

    private int color(Resources.Theme theme, TypedValue value, int attribute) {
        theme.resolveAttribute(attribute, value, true);
        return getResources().getColor(value.resourceId);
    }

    private boolean selected(Preview item) { return item.mode == T && item.bar == V; }

    private void select(Preview item) {
        boolean changed = !selected(item);
        if (changed) PreferenceManager.getDefaultSharedPreferences(this).edit()
            .putInt("main_theme", item.mode).putInt("actionbar_color", item.bar).commit();
        Intent result = new Intent();
        CompatIntents.prepareResult(this, result);
        setResult(changed ? RESULT_OK : RESULT_CANCELED, result);
        finish();
    }

    @Override public void onDestroy() {
        grid.getViewTreeObserver().removeOnGlobalLayoutListener(adjustColumns);
        super.onDestroy();
    }

    private final class ThemeAdapter extends BaseAdapter {
        @Override public int getCount() { return previews.size(); }
        @Override public Object getItem(int index) { return previews.get(index); }
        @Override public long getItemId(int index) { return 0; }

        @Override public View getView(int index, View row, ViewGroup parent) {
            if (row == null) {
                row = View.inflate(SelectThemeActivity.this, io.quickpic.eink.R.layout.theme_item, null);
                ((ImageView) row.findViewById(io.quickpic.eink.R.id.home)).setImageDrawable(new android.support.a.a.m(SelectThemeActivity.this));
                ((ImageView) row.findViewById(io.quickpic.eink.R.id.menu)).setImageDrawable(
                    com.b.a.b.a(getResources(), io.quickpic.eink.R.raw.ic_menu_overflow, X, menuIconSize));
            }
            Preview item = previews.get(index);
            row.findViewById(io.quickpic.eink.R.id.title_bar).setBackgroundColor(item.bar);
            ((android.support.a.a.m) ((ImageView) row.findViewById(io.quickpic.eink.R.id.home)).getDrawable()).a(item.icon);
            ColorFilter tint = filters.get(item.icon);
            if (tint == null) {
                tint = new PorterDuffColorFilter(item.icon, PorterDuff.Mode.SRC_IN);
                filters.put(item.icon, tint);
            }
            ((ImageView) row.findViewById(io.quickpic.eink.R.id.menu)).getDrawable().setColorFilter(tint);
            ((ImageView) row.findViewById(io.quickpic.eink.R.id.check)).setImageDrawable(selected(item) ? selectedMark : null);
            row.setBackgroundColor(item.background);
            return row;
        }
    }
}
