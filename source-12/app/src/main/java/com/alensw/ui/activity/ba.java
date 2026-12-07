package com.alensw.ui.activity;

import android.app.ActionBar;
import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.preference.Preference;
import android.preference.PreferenceActivity;
import android.preference.PreferenceGroup;
import android.preference.PreferenceManager;
import android.preference.PreferenceScreen;
import android.provider.Settings;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.CheckBox;
import android.widget.ImageView;
import com.alensw.ui.view.TitleBar;
import io.github.jason840709.quickpic.QuickApp;
import io.quickpic.eink.R;
import java.util.ArrayDeque;

/** Preference navigation uses an activity-owned screen stack, not separate settings windows. */
public class ba extends PreferenceActivity {
    public int a, b;
    protected int c, d;
    protected TitleBar e;
    protected final View.OnClickListener f = view -> onMenuItemSelected(0, com.alensw.b.g.l.a(view));
    private final ArrayDeque<PreferenceScreen> backStack = new ArrayDeque<>();
    private int enterAnimation;
    private Animation pageTransition;

    protected void a(PreferenceScreen page) {
        setPreferenceScreen(page);
        if (enterAnimation == 0) return;
        try {
            if (pageTransition == null) pageTransition = AnimationUtils.loadAnimation(this, enterAnimation);
            getListView().startAnimation(pageTransition);
        } catch (Throwable unavailable) { /* Animation is optional. */ }
    }

    public void a(MenuItem item, int mode) {
        if (item == null) return;
        if (ao.F) item.setShowAsAction(mode);
        if (e != null && item instanceof com.alensw.b.g.l) e.a(item, mode);
    }

    public void a(ViewGroup group) {
        for (int i = group.getChildCount() - 1; i >= 0; i--) {
            View view = group.getChildAt(i);
            if (view instanceof ViewGroup) a((ViewGroup) view);
            else if (view instanceof CheckBox)
                ((CheckBox) view).setButtonDrawable(com.alensw.b.g.a.a(view.getResources(), d, c, false));
            else if (view.getClass() == ImageView.class) {
                view.setBackgroundDrawable(null);
                ((ImageView) view).setImageDrawable(null);
            }
        }
    }

    protected boolean a(PreferenceGroup group, String key) {
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            Preference item = group.getPreference(i);
            if (key.equals(item.getKey())) { group.removePreference(item); return true; }
            if (item instanceof PreferenceGroup && a((PreferenceGroup) item, key)) return true;
        }
        return false;
    }

    @Override public void addPreferencesFromResource(int xml) {
        super.addPreferencesFromResource(xml);
        PreferenceScreen root = getPreferenceScreen();
        if (root != null) {
            root.setTitle(getTitle());
            b(root);
        }
    }

    protected void b(PreferenceScreen root) {
        PreferenceManager manager = getPreferenceManager();
        for (int i = 0; i < root.getPreferenceCount(); i++) {
            Preference item = root.getPreference(i);
            if (!(item instanceof PreferenceScreen)) continue;
            PreferenceScreen nested = (PreferenceScreen) item;
            PreferenceScreen separate = manager.createPreferenceScreen(this);
            for (int child = 0; child < nested.getPreferenceCount(); child++)
                separate.addPreference(nested.getPreference(child));
            separate.setKey(nested.getKey());
            separate.setTitle(nested.getTitle());
            item.setOnPreferenceClickListener(clicked -> {
                backStack.push(getPreferenceScreen());
                a(separate);
                return true;
            });
            b(nested);
            nested.removeAll();
        }
    }

    @Override public void onBackPressed() {
        if (backStack.isEmpty()) super.onBackPressed();
        else a(backStack.pop());
    }

    @Override public void onCreate(Bundle saved) {
        if (Settings.System.getFloat(getContentResolver(), "transition_animation_scale", 1f) > 0) {
            enterAnimation = getResources().getIdentifier("dialog_enter", "anim", "android");
            int exitAnimation = getResources().getIdentifier("dialog_exit", "anim", "android");
            overridePendingTransition(enterAnimation, exitAnimation);
        }
        SharedPreferences settings = PreferenceManager.getDefaultSharedPreferences(this);
        a = settings.getInt("main_theme", 0);
        setTheme(ao.h(a));
        boolean custom = a == -3 || a == -2;
        b = custom ? settings.getInt("actionbar_color", b) : ao.b(this, R.attr.colorActionBar);
        d = getResources().getDimensionPixelSize(R.dimen.check_box_size);
        c = ao.b(this, R.attr.menuIconColor);
        super.onCreate(saved);
        com.alensw.jni.PlatformCompat.fitFixedContent(this);
        ((QuickApp) getApplication()).a((Activity) this);
        if (ao.F) {
            ActionBar bar = getActionBar();
            bar.setDisplayHomeAsUpEnabled(true);
            if (custom) {
                bar.setBackgroundDrawable(new ColorDrawable(b));
                bar.setSplitBackgroundDrawable(new ColorDrawable(b));
                getWindow().setStatusBarColor(b);
            }
            ao.a(this, ao.b(this, R.attr.colorActionIcon));
        } else {
            getWindow().setFeatureInt(7, R.layout.title_bar);
            TitleBar title = (TitleBar) findViewById(R.id.title_bar);
            title.setBackgroundColor(b);
            title.setTitle(super.getTitle());
            title.setOnHomeClickListener(f);
            title.a(true);
            e = title;
        }
    }

    @Override public void onDestroy() { super.onDestroy(); ((QuickApp) getApplication()).b(this); }
    @Override public void onStart() { super.onStart(); ((QuickApp) getApplication()).c(this); }
    @Override public void onStop() { super.onStop(); ((QuickApp) getApplication()).d(this); }

    @Override public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() != android.R.id.home && item.getItemId() != R.id.home) return false;
        onBackPressed();
        return true;
    }

    @Override public void onPostCreate(Bundle state) {
        super.onPostCreate(state);
        if (e != null) e.d();
    }

    @Override public boolean onPrepareOptionsMenu(Menu menu) {
        if (e != null) e.a(menu);
        return true;
    }

    @Override protected void onTitleChanged(CharSequence title, int color) {
        if (e != null) e.setTitle(title);
        super.onTitleChanged(title, color);
    }

    @Override public void setContentView(int id) { setContentView(getLayoutInflater().inflate(id, null)); }
    @Override public void setContentView(View view) { super.setContentView(view); }
}
