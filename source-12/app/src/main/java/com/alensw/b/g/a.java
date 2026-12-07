package com.alensw.b.g;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import io.quickpic.eink.R;
import java.util.ArrayList;

/** BaseAdapter for styled menu and selector rows. It maps Android state, tint and dimensions onto existing row views. */
public class a extends BaseAdapter {
    public static final int[] i = {android.R.attr.state_checked};
    public static final int[] j = {};
    protected final int a, b, c; // checkbox size, accent, warning text
    protected final boolean d;
    protected final Context e;
    protected boolean f;
    protected int g;
    protected ArrayList<l> h;

    public a(Context context, int accent) {
        Resources res = context.getResources();
        e = context;
        a = res.getDimensionPixelSize(R.dimen.check_box_size);
        b = accent;
        c = res.getColor(R.color.app_warning);
        d = Build.VERSION.SDK_INT >= 17 && (res.getConfiguration().screenLayout
            & Configuration.SCREENLAYOUT_LAYOUTDIR_MASK) == Configuration.SCREENLAYOUT_LAYOUTDIR_RTL;
    }

    public static Drawable a(Resources res, int size, int tint, boolean radio) {
        StateListDrawable result = new StateListDrawable();
        result.addState(i, com.b.a.b.a(res, radio ? R.raw.ic_button_radio_on : R.raw.ic_button_check_on, tint, size));
        result.addState(j, com.b.a.b.a(res, radio ? R.raw.ic_button_radio_off : R.raw.ic_button_check_off, tint, size));
        return result;
    }

    public static int[] a(ListAdapter adapter) {
        int spec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        int width = 0, height = 0;
        View row = null;
        for (int index = 0, count = adapter.getCount(); index < count; index++) {
            row = adapter.getView(index, row, null);
            row.measure(spec, spec);
            width = Math.max(width, row.getMeasuredWidth());
            height += row.getMeasuredHeight();
        }
        return new int[]{width, height};
    }

    public void a(b menu) {
        if (h == null) h = new ArrayList<>(menu.size());
        else h.clear();
        for (int index = 0; index < menu.size(); index++) {
            l item = (l)menu.getItem(index);
            if (item.isVisible()) h.add(item);
        }
        f = menu.a();
    }

    public int[] a() {
        Resources res = e.getResources();
        int[] size = a(this);
        size[0] = Math.min(res.getDimensionPixelSize(R.dimen.menu_max_width),
                Math.max(size[0], res.getDimensionPixelSize(R.dimen.menu_min_width)));
        return size;
    }

    @Override public int getCount() { return h.size(); }
    @Override public Object getItem(int position) { return h.get(position); }
    @Override public long getItemId(int position) { return h.get(position).getItemId(); }

    @Override public View getView(int position, View recycled, ViewGroup parent) {
        LinearLayout row = (LinearLayout)recycled;
        if (row == null) {
            row = (LinearLayout)View.inflate(e, R.layout.menu_item, null);
            TextView label = row.findViewById(R.id.title);
            if (d) {
                for (int index = 0, half = row.getChildCount() / 2; index < half; index++) {
                    row.bringChildToFront(row.getChildAt(index));
                }
                label.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
            }
            if (g == 0) g = label.getTextColors().getDefaultColor();
        }
        l item = h.get(position);
        ImageView icon = row.findViewById(R.id.icon);
        TextView title = row.findViewById(R.id.title);
        CompoundButton check = row.findViewById(R.id.check);
        icon.setVisibility(f ? View.VISIBLE : View.GONE);
        if (f) icon.setImageDrawable(item.getIcon());
        item.a();
        int flags = item.b();
        int textColor = item.isEnabled() ? g : (g & 0xffffff) | 0x80000000;
        title.setTextColor((flags & l.WARNING) != 0 ? c : textColor);
        title.setText(item.getTitle());
        if (item.isCheckable()) {
            check.setVisibility(View.VISIBLE);
            check.setChecked(item.isChecked());
            check.setButtonDrawable(a(e.getResources(), a, b, (flags & l.EXCLUSIVE) != 0));
        } else check.setVisibility(View.GONE);
        return row;
    }
}
