package com.alensw.ui.activity;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import com.alensw.jni.FolderPathUi;
import com.alensw.jni.StorageRootPicker;
import io.github.jason840709.quickpic.QuickApp;
import java.io.File;
import java.util.ArrayList;

/** Edits the original Included/Excluded lists and delegates storage roots to the current picker. */
public class PathListActivity extends ao {
    protected ArrayList<String> a;
    protected BaseAdapter b;
    protected ListView c;
    protected boolean d, e;
    protected final View.OnClickListener f = view -> {
        a.remove(view.getTag());
        d = true;
        b.notifyDataSetChanged();
    };
    protected final View.OnClickListener g = this::editPath;

    public static Intent a(Context context, boolean exclude) {
        return new Intent(context, PathListActivity.class).putExtra("exclude_mode", exclude);
    }

    protected void b() {
        com.alensw.ui.a.an listener = this::addPath;
        StorageRootPicker.show(this, e ? 0 : 1, null, listener);
    }

    private void addPath(File file) {
        String path = stripTrailingSlash(file.getPath());
        int index = com.alensw.b.l.b.a(a, path, com.alensw.b.b.b.a);
        if (index >= 0) return;
        a.add(-index - 1, path);
        d = true;
        b.notifyDataSetChanged();
    }

    private static String stripTrailingSlash(String path) {
        return path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
    }

    private void editPath(View view) {
        String previous = (String) view.getTag();
        EditText entry = new EditText(this);
        entry.setText(previous);
        new AlertDialog.Builder(this)
            .setTitle(FolderPathUi.editTitle(this))
            .setView(entry)
            .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                String next = stripTrailingSlash(entry.getText().toString().trim());
                if (next.isEmpty()) {
                    Toast.makeText(this, "Path cannot be empty", Toast.LENGTH_SHORT).show();
                    return;
                }
                int index = a.indexOf(previous);
                if (index < 0) return;
                a.set(index, next);
                d = true;
                savePaths();
                b.notifyDataSetChanged();
            })
            .setNegativeButton(android.R.string.selectAll, null).show();
        entry.requestFocus();
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        c = new ListView(this);
        setContentView(c);
        g(true);
        e = getIntent().getBooleanExtra("exclude_mode", true);
        setTitle(e ? io.quickpic.eink.R.string.excluded_folders : io.quickpic.eink.R.string.included_folders);
        a = com.alensw.a.o.a(this).a(e);
        com.alensw.b.l.b.a(a, com.alensw.b.b.b.a);
        Drawable removeIcon = com.b.a.b.a(getResources(), io.quickpic.eink.R.raw.ic_menu_cancel, ao.b(this, io.quickpic.eink.R.attr.menuIconColor));
        b = new PathAdapter(removeIcon);
        c.setAdapter(b);
    }

    @Override public boolean onCreateOptionsMenu(Menu menu) {
        MenuItem add = menu.add(0, io.quickpic.eink.R.id.add, 0, io.quickpic.eink.R.string.add);
        com.alensw.b.g.l.a(this, add);
        a(add, MenuItem.SHOW_AS_ACTION_ALWAYS);
        return true;
    }

    @Override public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() != io.quickpic.eink.R.id.add) return super.onOptionsItemSelected(item);
        b();
        return true;
    }

    @Override public void onStop() { super.onStop(); if (d) savePaths(); }

    private void savePaths() {
        com.alensw.a.o.a(this).a(a, e);
        getContentResolver().notifyChange(com.alensw.a.ba.a('I'), null);
        QuickApp.a(true);
        QuickApp.q.a(4, null, null);
        d = false;
    }

    private final class PathAdapter extends BaseAdapter {
        private final Drawable remove;
        PathAdapter(Drawable remove) { this.remove = remove; }
        @Override public int getCount() { return a.size(); }
        @Override public Object getItem(int index) { return null; }
        @Override public long getItemId(int index) { return 0; }
        @Override public View getView(int index, View row, ViewGroup parent) {
            if (row == null) {
                row = getLayoutInflater().inflate(io.quickpic.eink.R.layout.text_button, null);
                ImageView image = (ImageView) row.findViewById(io.quickpic.eink.R.id.icon);
                image.setImageDrawable(remove);
                image.setOnClickListener(f);
                row.findViewById(io.quickpic.eink.R.id.edit_icon).setOnClickListener(g);
            }
            String path = a.get(index);
            ((TextView) row.findViewById(io.quickpic.eink.R.id.title)).setText(path);
            row.findViewById(io.quickpic.eink.R.id.icon).setTag(path);
            ImageView edit = (ImageView) row.findViewById(io.quickpic.eink.R.id.edit_icon);
            FolderPathUi.tintEditIcon(edit);
            edit.setTag(path);
            return row;
        }
    }
}
