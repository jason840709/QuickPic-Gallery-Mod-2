package com.alensw.ui.a;

import android.app.Activity;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.view.WindowManager;
import android.widget.BaseAdapter;
import android.widget.ListView;
import android.widget.Toast;

import com.alensw.a.e;
import com.alensw.jni.RustPageList;
import com.alensw.ui.view.PathBar;
import io.github.jason840709.quickpic.QuickApp;
import io.quickpic.eink.R;

import java.io.File;
import java.util.Comparator;

/** The in-app folder browser with a breadcrumb, folder list, and optional creation. */
public class ae extends u {
    private static final int INCLUDE_HIDDEN = 1;
    private static final int REQUIRE_WRITABLE = 2;
    private static final int OPEN_TREE_REQUEST = 205452;

    public static final Comparator<File> m = new af();

    // These aliases retain the binder contract with the row renderer and listeners.
    protected final PathBar c;
    protected final ListView d;
    protected final Drawable e;
    protected final boolean f;
    protected final boolean g;
    protected final int h;
    protected final int i;
    protected final int j;
    protected com.alensw.a.e k;
    protected com.alensw.a.e l;
    protected BaseAdapter n;

    public ae(Context context, int mode, File initialFolder, an onSelected) {
        super(context);
        n = new am(this);
        super.setTitle(R.string.select_a_folder);
        super.a(R.layout.path_dlg);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM
                | WindowManager.LayoutParams.FLAG_FULLSCREEN);

        Resources resources = context.getResources();
        h = resources.getDimensionPixelSize(R.dimen.menu_icon_size);
        j = resources.getDimensionPixelSize(R.dimen.button_padding);
        i = h + 2 * j;
        e = com.b.a.b.a(resources, R.raw.folder_2,
                com.alensw.ui.activity.ao.b(context, android.R.attr.textColorSecondary), h);
        f = (mode & INCLUDE_HIDDEN) != 0;
        g = (mode & REQUIRE_WRITABLE) != 0;

        File folder = initialFolder != null && initialFolder.exists()
                ? initialFolder : Environment.getExternalStorageDirectory();
        k = new e(folder, 0);
        k.h = new RustPageList(128);
        File parent = k.getParentFile();
        l = parent == null ? null : new e(parent, 0);

        c = findViewById(R.id.path);
        c.setPath(folder);
        c.setOnClickListener(new ag(this));
        d = findViewById(R.id.list);
        d.setAdapter(n);
        d.setScrollbarFadingEnabled(true);
        d.setOnItemClickListener(new ah(this));

        super.setButton(DialogInterface.BUTTON_POSITIVE, context.getString(android.R.string.ok),
                new ai(this, onSelected));
        super.setButton(DialogInterface.BUTTON_NEGATIVE, context.getString(android.R.string.cancel),
                new aj(this));
        if (g) {
            super.setButton(DialogInterface.BUTTON_NEUTRAL, context.getString(R.string.new_folder),
                    new ak(this, context, onSelected));
        }
    }

    /** Creates or resolves a child directory, asking for SAF access if a direct write fails. */
    protected File a(String name) {
        File folder = c.getPath();
        File child = new File(folder, name);
        int match = com.alensw.b.l.b.a(k.h, child, m);
        if (match >= 0) return (File) k.h.get(match);
        if (child.exists() || com.alensw.b.l.b.a(child)) return child;

        if (!(a instanceof com.alensw.ui.activity.p)
                || !((com.alensw.ui.activity.p) a).a(folder.getPath())) {
            Toast.makeText(a, "Create folder '" + name + "' failed!", Toast.LENGTH_LONG).show();
        }
        return null;
    }

    /** Refreshes rows and write-dependent buttons after a breadcrumb or row selection. */
    protected void a(File folder) {
        // onItemClick runs before AbsListView releases the old pressed row.
        // Retire that visual state before binding the next directory's rows.
        d.cancelPendingInputEvents();
        d.setPressed(false);
        for (int index = 0; index < d.getChildCount(); index++) {
            android.view.View row = d.getChildAt(index);
            row.setPressed(false);
            row.clearAnimation();
            row.jumpDrawablesToCurrentState();
        }
        Drawable selector = d.getSelector();
        if (selector != null) {
            selector.setState(new int[0]);
            selector.jumpToCurrentState();
        }
        d.jumpDrawablesToCurrentState();
        k = new e(folder, 0);
        if (QuickApp.q.a(k, f) > 0) com.alensw.b.l.b.a(k.h, m);

        File parent = folder.getParentFile();
        l = parent == null ? null : new e(parent, 0);
        if (l != null) k.h.add(0, l);

        // Reset ListView's selector rectangle and selection as well as its data.
        // Keeping the same adapter preserves the row renderer and normal feedback.
        d.setAdapter(n);
        if (g) {
            String path = folder.getPath();
            boolean writable = (folder.canWrite() || QuickApp.p.b(path)) && !QuickApp.p.g(path);
            getButton(DialogInterface.BUTTON_POSITIVE).setEnabled(writable);
            getButton(DialogInterface.BUTTON_NEUTRAL).setEnabled(writable);
        }
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        a(c.getPath());
    }

    /**
     * The legacy move/copy entry uses this method. Path settings use the existing
     * StorageRootPicker directly and keep their separately managed callback.
     */
    public static void a(Context context, int mode, File initialFolder, an onSelected) {
        SharedPreferences preferences =
                context.getSharedPreferences("io.quickpic.eink_preferences", Context.MODE_PRIVATE);
        boolean useSaf = preferences.getBoolean("external_files", Build.VERSION.SDK_INT >= 30);
        if (useSaf && mode == REQUIRE_WRITABLE) {
            setupSaf(context);
        } else {
            new ae(context, mode, initialFolder, onSelected).show();
        }
    }

    static void setupSaf(Context context) {
        ((Activity) context).startActivityForResult(
                new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), OPEN_TREE_REQUEST);
    }
}
