package com.alensw.ui.view;

import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import com.alensw.bean.CommonRoot;
import com.alensw.bean.MediaStoreRoot;
import com.alensw.ui.activity.ao;
import io.github.jason840709.quickpic.GalleryActivity;
import io.quickpic.eink.R;
import java.util.ArrayList;

/** The two local library destinations and the actions underneath them in the side drawer. */
public class bc extends BaseAdapter {
    /** An action is stored as [menu item ID, icon resource, label resource]. */
    public static final int[][] b = {
        {R.id.camera, R.raw.ic_menu_camera, R.string.camera},
        {R.id.settings, R.raw.logo_settings, R.string.settings}
    };

    /** Currently selected adapter position, accessed by the gallery. */
    public int c = -1;

    private final GalleryActivity gallery;
    private final ListView drawer;
    private final int iconTint;
    private final int destinationRowHeight;
    private final Drawable selectionIndicator;
    private final CommonRoot albums;
    private final CommonRoot moments;
    private final ArrayList<CommonRoot> entries = new ArrayList<>(8);

    public bc(GalleryActivity gallery, ListView drawer) {
        this.gallery = gallery;
        this.drawer = drawer;
        Resources resources = gallery.getResources();
        iconTint = ao.b(gallery, android.R.attr.textColorSecondary);
        destinationRowHeight = resources.getDimensionPixelSize(R.dimen.folder_item_size);
        selectionIndicator = resources.getDrawable(R.drawable.circle_indictor);

        albums = new CommonRoot(resources.getString(R.string.local_albums), "*/*", 0);
        albums.l = R.raw.logo_gallery;
        albums.n = "folders";

        moments = new MediaStoreRoot(resources.getString(R.string.local_moments), "*/*");
        moments.l = R.raw.logo_moments;
        moments.n = "moments";
    }

    /** Stable destination key used by the gallery. */
    public static String a(CommonRoot root) {
        if (root == null) {
            return null;
        }
        if (root.n != null) {
            return root.n.substring(root.n.indexOf('@') + 1);
        }
        switch (root.l) {
            case R.raw.logo_cloud_upload: return "CloudBackup";
            case R.raw.logo_discovery: return "Discovery";
            case R.raw.logo_gallery: return "Gallery";
            case R.raw.logo_moments: return "Moments";
            case R.raw.logo_settings: return "Settings";
            case R.raw.logo_transfer: return "Transfer";
            case R.raw.add_2: return "AddCloud";
            default: return null;
        }
    }

    public static boolean b(String key) {
        return "folders".equals(key) || "moments".equals(key);
    }

    /** Resolve the saved local destination, using Albums as the fallback. */
    public CommonRoot a(String key) {
        if ("moments".equals(key)) {
            c = 1;
            return moments;
        }
        c = 0;
        return albums;
    }

    public void a() {
        if (entries.isEmpty()) {
            a(entries);
            notifyDataSetChanged();
        }
    }

    public void a(int selection) {
        if (c != selection) {
            c = selection;
            notifyDataSetChanged();
        }
    }

    public void a(ArrayList<CommonRoot> result) {
        result.add(0, albums);
        result.add(1, moments);
        for (int[] action : b) {
            CommonRoot row = new CommonRoot(gallery.getString(action[2]), null, 0);
            row.l = action[1];
            result.add(row);
        }
    }

    public boolean a(AdapterView<?> parent, View view, int position, long id) {
        CommonRoot row = c(position);
        if (row != null) {
            for (int[] action : b) {
                if (row.l == action[1]) {
                    gallery.onOptionsItemSelected(new com.alensw.b.g.l(null, gallery, 0, action[0], null));
                    break;
                }
            }
        }
        return true;
    }

    public boolean a(String key, boolean unused) {
        a();
        for (int i = 0; i < entries.size(); i++) {
            CommonRoot root = entries.get(i);
            if (root.n != null && root.n.equals(key)) {
                drawer.performItemClick(drawer, i, getItemId(i));
                return true;
            }
        }
        return false;
    }

    public boolean b(AdapterView<?> parent, View view, int position, long id) {
        return false;
    }

    public CommonRoot c(int position) {
        return position < 0 || position >= entries.size() ? null : entries.get(position);
    }

    @Override
    public int getCount() {
        return entries.size();
    }

    @Override
    public Object getItem(int position) {
        return entries.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View row, ViewGroup parent) {
        CommonRoot item = (CommonRoot) getItem(position);
        RowViews views;
        if (row == null) {
            row = View.inflate(gallery, R.layout.folder_item, null);
            views = new RowViews(row);
            row.setTag(views);
        } else {
            views = (RowViews) row.getTag();
        }
        if (views.boundRoot != item) {
            views.boundRoot = item;
            views.title.setText(item.a());
            String summary = item.o;
            views.summary.setText(summary);
            views.summary.setVisibility(summary == null || summary.length() == 0 ? View.GONE : View.VISIBLE);
            if (item.p == null) {
                item.p = com.alensw.b.l.b.a(gallery.getResources(), item.l, iconTint);
            }
            views.icon.setImageDrawable(item.p);
        }
        views.icon.setBackgroundDrawable(position == c ? selectionIndicator : null);
        row.setMinimumHeight(item.n == null ? 0 : destinationRowHeight);
        return row;
    }

    private static final class RowViews {
        final TextView title;
        final TextView summary;
        final ImageView icon;
        CommonRoot boundRoot;

        RowViews(View row) {
            title = (TextView) row.findViewById(R.id.title);
            summary = (TextView) row.findViewById(R.id.summary);
            icon = (ImageView) row.findViewById(R.id.icon);
        }
    }
}
