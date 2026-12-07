package com.alensw.ui.activity;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.preference.ListPreference;
import android.preference.Preference;
import android.preference.PreferenceScreen;
import android.preference.SwitchPreference;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;
import com.alensw.jni.DateSort;
import com.alensw.jni.LockCredentials;
import com.alensw.ui.a.x;
import com.alensw.ui.view.ConfirmPreference;
import io.github.jason840709.quickpic.QuickApp;
import io.quickpic.eink.R;
import java.util.Locale;

/** Settings activity. Android owns Preference XML, dialogs and persisted types; Rust receives only cold-path rule inputs. */
public class MainPreference extends ba {
    private static final String XDA = "https://forum.xda-developers.com/android/apps-games/mod-gallery-quickpic-based-4-7-4-t3790425";
    private static final String VIEW = Intent.ACTION_VIEW;
    private static final String PASSWORD = "password", PASSWORD_PROTECT = "password_protect";
    private final Runnable clearThumbs = MainPreference::clearThumbnailCaches;

    public static Intent a(Context context) {
        String link = " ".equals(context.getResources().getConfiguration().locale.getLanguage()) ? "http://t.cn/zWYtuBy" : XDA;
        return new Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, context.getString(R.string.share_message, link));
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        addPreferencesFromResource(R.xml.main_pref);
        String page = getIntent().getStringExtra("screen");
        if (page == null && state != null) page = state.getString("screen");
        PreferenceScreen root = getPreferenceScreen();
        if (root == null || page == null) return;
        for (int i = 0; i < root.getPreferenceCount(); i++) {
            Preference item = root.getPreference(i);
            if (item instanceof PreferenceScreen && page.equals(item.getTitle())) {
                item.getOnPreferenceClickListener().onPreferenceClick(item);
                return;
            }
        }
    }

    private SharedPreferences settings() { return getPreferenceManager().getSharedPreferences(); }

    @Override protected void a(PreferenceScreen page) {
        super.a(page);
        CharSequence title = page.getTitle();
        if (title.equals(getString(R.string.interface_))) {
            page.findPreference("main_theme").setOnPreferenceClickListener(item -> {
                startActivityForResult(new Intent(this, SelectThemeActivity.class), 1001);
                return true;
            });
        } else if (title.equals(getString(R.string.local_albums))) {
            albums(page);
        } else if (title.equals(getString(R.string.view))) {
            a((ListPreference) page.findPreference("screen_orientation"));
        } else if (title.equals(getString(R.string.security))) {
            security(page);
        } else if (title.equals(getString(R.string.slideshow))) {
            slideshow(page);
        } else if (title.equals(getString(R.string.cache))) {
            ((ConfirmPreference) page.findPreference("clear_preview_cache")).a = this::clearPreviewCache;
            ((ConfirmPreference) page.findPreference("clear_thumb_cache")).a = clearThumbs;
        } else if (title.equals(getString(R.string.android_11_warning))) {
            about(page);
        }
    }

    private void albums(PreferenceScreen page) {
        page.findPreference("included_folders").setIntent(PathListActivity.a(this, false));
        page.findPreference("excluded_folders").setIntent(PathListActivity.a(this, true));
        SwitchPreference crop = (SwitchPreference) page.findPreference("crop_thumbnail");
        crop.setOnPreferenceClickListener(item -> {
            QuickApp.r.cropThumbnails = crop.isChecked();
            com.alensw.ui.a.f.a(this, R.string.clear_thumbnails, getString(R.string.clear_thumbnails_confirm), clearThumbs, (Runnable) null);
            return true;
        });
        page.findPreference("default_sort").setOnPreferenceClickListener(item -> {
            int mode = settings().getInt("default_sort", 0);
            int id;
            switch (mode) {
                case 1: case 3: id = R.id.sort_by_date; break;
                case 2: case 4: id = R.id.sort_by_name; break;
                case 5: case 6: id = R.id.sort_by_exif; break;
                case 7: case 8: id = R.id.sort_by_size; break;
                default: id = R.id.sort_default;
            }
            com.alensw.ui.activity.a.a(this, null,
                new int[]{R.id.sort_default, R.id.sort_by_name, R.id.sort_by_date, R.id.sort_by_exif, R.id.sort_by_size},
                DateSort.selected(mode, id), DateSort.reverse(mode, mode == 2 || mode == 3 || mode == 5 || mode == 7));
            return true;
        });
    }

    private void security(PreferenceScreen page) {
        SharedPreferences preferences = settings();
        SwitchPreference control = (SwitchPreference) page.findPreference(PASSWORD_PROTECT);
        String stored = preferences.getString(PASSWORD, "");
        control.setChecked(!stored.isEmpty());
        if (!stored.isEmpty()) control.setSummary(modeLabel(stored));
        control.setOnPreferenceClickListener(item -> {
            if (control.isChecked()) {
                preferences.edit().remove(PASSWORD).commit();
                control.setChecked(false);
                control.setSummary((CharSequence) null);
                com.alensw.b.g.b menu = new com.alensw.b.g.b(this);
                MenuItem.OnMenuItemClickListener setup = selected -> {
                    a(selected.getItemId() == 1, control);
                    return true;
                };
                menu.add(0, 1, 0, R.string.password_mode_pattern).setOnMenuItemClickListener(setup);
                menu.add(0, 2, 0, R.string.password_mode_pin).setOnMenuItemClickListener(setup);
                menu.a(getString(R.string.password_mode));
            } else if (!preferences.getString(PASSWORD, "").isEmpty()) {
                control.setChecked(true);
                x.a(this, PASSWORD_PROTECT, () -> {
                    preferences.edit().remove(PASSWORD).commit();
                    control.setChecked(false);
                    control.setSummary((CharSequence) null);
                    a(R.string.password_cleared);
                }, null);
            }
            return true;
        });
        for (int i = 1; i < page.getPreferenceCount(); i++) {
            Preference item = page.getPreference(i);
            if (!(item instanceof SwitchPreference) || !PASSWORD_PROTECT.equals(item.getDependency())) continue;
            SwitchPreference target = (SwitchPreference) item;
            target.setTitle("" + item.getTitle());
            target.setOnPreferenceClickListener(clicked -> {
                if (!target.isChecked() && !preferences.getString(PASSWORD, "").isEmpty()) {
                    target.setChecked(true);
                    x.a(this, target.getKey(), () -> target.setChecked(false), null);
                }
                return true;
            });
        }
    }

    private static int modeLabel(String value) {
        return Character.isDigit(value.charAt(0)) ? R.string.password_mode_pin : R.string.password_mode_pattern;
    }

    protected void a(boolean pattern, SwitchPreference control) {
        x.a(this, pattern, (view, input) -> {
            String stored = LockCredentials.store(input);
            if (stored == null) {
                x.a(view);
            } else {
                settings().edit().putString(PASSWORD, stored).commit();
                control.setChecked(true);
                control.setSummary(modeLabel(stored));
                QuickApp.y = stored;
                com.alensw.ui.a.f.a((Context) this, android.R.string.dialog_alert_title, (CharSequence) getString(R.string.password_stored));
            }
            return true;
        });
    }

    private void slideshow(PreferenceScreen page) {
        ListPreference animation = (ListPreference) page.findPreference("slideshow_animation");
        String[] indices = new String[animation.getEntries().length];
        for (int i = 0; i < indices.length; i++) indices[i] = Integer.toString(i);
        animation.setEntryValues(indices);
        a(animation);
        SharedPreferences preferences = settings();
        ListPreference interval = (ListPreference) page.findPreference("slideshow_interval");
        int[] slideshow = com.alensw.jni.RustMaintenanceRules.slideshowSettings(
                preferences.getString("slideshow_interval", null));
        int last = slideshow[0];
        String custom = getString(R.string.custom), units = com.alensw.b.l.b.a(getResources(), "seconds", "s");
        String[] choices = new String[slideshow.length];
        for (int i = 1; i < slideshow.length; i++) choices[i - 1] = Integer.toString(slideshow[i]);
        choices[choices.length - 1] = custom;
        interval.setEntries(choices);
        interval.setEntryValues(choices);
        interval.setSummary(last + " " + units);
        interval.setOnPreferenceChangeListener((pref, selection) -> {
            if (!custom.equals(selection)) {
                interval.setSummary(selection + " " + units);
            } else {
                preferences.edit().putString("slideshow_interval", Integer.toString(last)).commit();
                com.alensw.ui.a.f.a(this, R.string.slideshow_interval, last, (CharSequence) null, value -> {
                    preferences.edit().putString("slideshow_interval", value).commit();
                    interval.setSummary(value + " " + units);
                });
            }
            return true;
        });
    }

    private void about(PreferenceScreen page) {
        Locale locale = getResources().getConfiguration().locale;
        boolean legacyLocalized = " ".equals(locale.getLanguage());
        String pkg = getPackageName();
        try { setTitle(getString(R.string.app_name) + ": " + getPackageManager().getPackageInfo(pkg, 0).versionName); }
        catch (Throwable unavailable) { /* Leave the existing title. */ }
        Preference author = page.findPreference("author");
        String email = legacyLocalized ? "快宜团队" : "wstxda@gmail.com";
        author.setSummary(email);
        a(author, new Intent(VIEW, Uri.parse("mailto:" + email)).putExtra("subject", getString(R.string.app_name)));
        Preference blog = page.findPreference("blog");
        blog.setSummary("t.me/WSTprojects");
        blog.setIntent(new Intent(VIEW, Uri.parse("http://t.me/WSTprojects")));
        Preference translator = page.findPreference("translator");
        if (translator != null) {
            CharSequence summary = translator.getSummary();
            if (legacyLocalized || summary == null || summary.length() == 0) a(page, "translator");
            else if (summary.toString().contains("@"))
                a(translator, new Intent(VIEW, Uri.parse("mailto:" + summary)));
        }
        page.findPreference("details").setOnPreferenceClickListener(pref -> {
            if (!com.alensw.ui.activity.a.a(this, VIEW, "market://details?id=" + pkg))
                com.alensw.ui.activity.a.a(this, VIEW, "http://market.android.com/details?id=" + pkg);
            return false;
        });
        Preference donate = page.findPreference("donate");
        if (donate != null) {
            if (Locale.SIMPLIFIED_CHINESE.equals(locale)) page.removePreference(donate);
            else donate.setIntent(new Intent(VIEW, Uri.parse(XDA)));
        }
        page.findPreference("share").setIntent(Intent.createChooser(a((Context) this), getString(R.string.share)));
    }

    private static void clearThumbnailCaches() {
        QuickApp.t.a(true);
        QuickApp.v.c();
        QuickApp.w.c();
        QuickApp.r.invalidateAll();
        QuickApp.q.a(4, null, null);
        QuickApp.a(true);
    }

    private void clearPreviewCache() {
        new com.alensw.ui.a.ao(this, getString(R.string.running_wait), 0) {
            @Override protected void runInBackground() { if (QuickApp.u != null) QuickApp.u.clearDiskCaches(); }
        }.c();
    }

    protected void a(int message) { Toast.makeText(this, message, Toast.LENGTH_LONG).show(); }
    protected void a(ListPreference list) {
        list.setSummary(list.getEntry());
        list.setOnPreferenceChangeListener((pref, value) -> {
            int index = list.findIndexOfValue(String.valueOf(value));
            if (index >= 0 && index < list.getEntries().length) list.setSummary(list.getEntries()[index]);
            return true;
        });
    }
    protected void a(Preference pref, Intent intent) {
        pref.setOnPreferenceClickListener(item -> {
            com.alensw.ui.activity.a.a(this, intent);
            return true;
        });
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        if (request == 1001 && result == Activity.RESULT_OK) recreate();
        else super.onActivityResult(request, result, data);
    }

    @Override public boolean onCreateOptionsMenu(Menu menu) {
        MenuItem help = menu.add(0, R.id.help, 0, "FAQ");
        com.alensw.b.g.l.a(this, help);
        a(help, MenuItem.SHOW_AS_ACTION_ALWAYS);
        return true;
    }

    @Override public boolean onOptionsItemSelected(MenuItem item) {
        SharedPreferences preferences = settings();
        int previous = preferences.getInt("default_sort", 0);
        int next = DateSort.creationModeForItem(item, previous);
        if (next < 0) {
            switch (item.getItemId()) {
                case R.id.help:
                    String prefix = " ".equals(getResources().getConfiguration().locale.getLanguage()) ? "FAQ" : "";
                    com.alensw.ui.activity.a.a(this, VIEW, "https://telegra.ph/" + prefix + "QuickPic-Gallery-Mod-FAQ-01-19-2");
                    return true;
                case R.id.sort_default: next = 0; break;
                case R.id.sort_by_name: next = previous == 2 ? 4 : 2; break;
                case R.id.sort_by_date: next = previous == 1 ? 3 : 1; break;
                case R.id.sort_by_exif: next = previous == 6 ? 5 : 6; break;
                case R.id.sort_by_size: next = previous == 7 ? 8 : 7; break;
                default: return super.onOptionsItemSelected(item);
            }
        }
        if (previous != next) {
            com.alensw.a.q.a(this).a = next;
            QuickApp.a(true);
            preferences.edit().putInt("default_sort", next).commit();
        }
        return true;
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        PreferenceScreen screen = getPreferenceScreen();
        if (screen == null) state.remove("screen");
        else state.putString("screen", screen.getTitle().toString());
    }

    @Override public void onStop() { super.onStop(); QuickApp.y = "FAQ"; }
    @Override public void recreate() { super.recreate(); }
}
