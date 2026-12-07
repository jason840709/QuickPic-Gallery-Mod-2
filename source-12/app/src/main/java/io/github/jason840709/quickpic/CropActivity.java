package io.github.jason840709.quickpic;

import android.app.ActionBar;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.Message;
import android.preference.PreferenceManager;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.SubMenu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;
import com.alensw.a.PictureLoader;
import com.alensw.a.PictureRequest;
import com.alensw.b.h.j;
import com.alensw.jni.CompatIntents;
import com.alensw.jni.RustMaintenanceRules;
import java.util.ArrayList;

/** Crop workflow Activity. Owns Intent, toolbar and output delivery. Requests preset geometry only when opening the menu. */
public class CropActivity extends com.alensw.ui.activity.p {
    private static final int[][] RESOLUTIONS = {{2560,1600},{1920,1200},{1280,800},{1024,768},
            {800,600},{640,480},{320,240}};
    static final int FREE = 998, RATIO = 1000, RESOLUTION = 2000;
    static final int IMAGE_LOADED = 30, PROGRESS = 1000, OUTPUT_READY = 1001;
    private static final String CAMERA_CROP = "com.android.camera.action.CROP";

    q viewport;
    int outputWidth, outputHeight, ratioX, ratioY;
    private LinearLayout actions;
    private Intent shareTarget;
    private boolean allowPresets, closing;
    private int originalRotation;
    private PictureRequest previewLoad, fullLoad;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        Intent request = getIntent();
        if (request == null) {
            finish();
            return;
        }
        boolean wallpaper = Intent.ACTION_SET_WALLPAPER.equals(request.getAction())
                || request.getBooleanExtra("setWallpaper", false)
                || request.getBooleanExtra("set-as-wallpaper", false);
        if (wallpaper) {
            setRequestedOrientation(com.alensw.b.l.b.b(this) == Configuration.ORIENTATION_LANDSCAPE
                    ? ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE : ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        }
        boolean vendorCrop = wallpaper && CAMERA_CROP.equals(request.getAction());
        Bundle extras = request.getExtras();
        if (extras != null) for (String key : extras.keySet()) vendorCrop |= key.contains("lockscreen");
        if (vendorCrop) {
            forwardVendorRequest(request);
            finish();
            return;
        }
        viewport = new q(this);
        M = false;
        setContentView(viewport);
        if (!viewport.open(request, wallpaper, A, QuickApp.s)) {
            finish();
            return;
        }
        if (!H) getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setupActions();
        allowPresets = !viewport.requireExactSize && viewport.requestAspect == 0;
        if (allowPresets) {
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
            setSelection(prefs.getBoolean("output_crop", true), prefs.getInt("output_width", 0),
                    prefs.getInt("output_height", 0), prefs.getInt("output_ratio_x", 0),
                    prefs.getInt("output_ratio_y", 0), false);
        }
        if (!viewport.e()) load(request.getData());
    }

    private void forwardVendorRequest(Intent request) {
        Intent query = new Intent(CAMERA_CROP).setDataAndType(request.getData(),
                request.getType() == null ? "image/*" : request.getType());
        for (Object match : com.alensw.ui.activity.a.a((android.content.Context) this, query, 0)) {
            ResolveInfo target = (ResolveInfo) match;
            String name = target.activityInfo.applicationInfo.packageName;
            if (name.contains(".android.gallery3d") || name.startsWith("com.cooliris.media")
                    || name.startsWith("com.htc.album")) {
                com.alensw.ui.activity.a.a(this, request, target);
                return;
            }
        }
    }

    private void setupActions() {
        actions = (LinearLayout) View.inflate(this, io.quickpic.eink.R.layout.cropper_done, null);
        if (J != null) {
            J.setCustomView(actions, new ActionBar.LayoutParams(Gravity.RIGHT));
            J.setDisplayOptions(ActionBar.DISPLAY_SHOW_CUSTOM, ActionBar.DISPLAY_SHOW_CUSTOM);
        } else if (K != null) {
            K.a(actions, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
        }
        i hint = new i(this);
        ImageView share = (ImageView) actions.findViewById(io.quickpic.eink.R.id.share);
        if (!viewport.returnBitmap && !viewport.wallpaper && viewport.sourcePath != null) {
            setupButton(share, io.quickpic.eink.R.raw.ic_menu_share, hint);
        } else share.setVisibility(View.GONE);
        setupButton((ImageView) actions.findViewById(io.quickpic.eink.R.id.done), io.quickpic.eink.R.raw.ic_menu_done, hint);
    }

    private void setupButton(ImageView button, int drawable, i hint) {
        button.setOnClickListener(Z);
        button.setOnLongClickListener(hint);
        button.setImageDrawable(com.b.a.b.a(getResources(), drawable, X));
    }
    /** Start preview and full-image loading for the requested URI; the Activity still owns the worker callbacks. */
    private void load(Uri uri) {
        PictureLoader loader = QuickApp.u;
        j preview = loader.acquireCachedPicture(uri);
        j full = loader.takeRetainedPicture();
        if (full != null && (preview == null || !full.a(uri))) {
            full.m();
            full = null;
        }
        loader.clearMemoryCaches();
        if (preview != null) originalRotation = preview.b.d;
        if (preview != null && full != null) {
            viewport.display(preview);
            viewport.display(full);
        } else {
            viewport.progress(io.quickpic.eink.R.string.loading);
            previewLoad = loader.requestPicture(uri, 'I', com.alensw.b.h.n.a ? 1 : 4, A);
        }
        if (preview != null) preview.m();
        if (full != null) full.m();
    }

    private void loaded(j picture) {
        if (picture.k()) {
            Toast.makeText(this, io.quickpic.eink.R.string.load_failed, Toast.LENGTH_LONG).show();
            finish();
        } else if (picture.d == 1) {
            originalRotation = picture.b.d;
            viewport.display(picture);
            if (fullLoad != null) fullLoad.cancel(false);
            fullLoad = QuickApp.u.requestPicture(picture.i, 'I', 4, A);
        } else if (picture.d > 0) {
            viewport.progress(0);
            viewport.display(picture);
        }
    }

    @Override public void onStart() {
        super.onStart();
        if (viewport != null) viewport.b(0, U);
    }

    @Override public void finish() {
        if (viewport != null && viewport.saving) return;
        closing = true;
        QuickApp.u.retainPicture((j) null);
        if (previewLoad != null) previewLoad.cancel(false);
        if (fullLoad != null) fullLoad.cancel(false);
        previewLoad = null;
        fullLoad = null;
        if (viewport != null) {
            j snapshot = viewport.a((Bitmap.Config) null);
            viewport.restoreRotation(originalRotation);
            viewport.a(snapshot, true);
            if (snapshot != null) snapshot.m();
        }
        super.finish();
    }

    @Override public boolean handleMessage(Message msg) {
        switch (msg.what) {
            case IMAGE_LOADED:
                if (msg.obj instanceof j) {
                    j picture = (j) msg.obj;
                    if (!closing) loaded(picture);
                    picture.m();
                }
                break;
            case PROGRESS:
                boolean busy = msg.arg1 != 0;
                setTitle(busy ? msg.arg1 : viewport.wallpaper ? io.quickpic.eink.R.string.wallpaper : io.quickpic.eink.R.string.edit);
                i(busy);
                if (actions != null) actions.setVisibility(busy ? View.GONE : View.VISIBLE);
                break;
            case OUTPUT_READY:
                outputReady(msg.arg1, msg.arg2 != 0, (Intent) msg.obj);
                break;
        }
        return true;
    }

    private void outputReady(int action, boolean success, Intent result) {
        Uri uri = result.getData();
        if (action == io.quickpic.eink.R.id.done) {
            if (success && uri != null) {
                com.alensw.a.e file = QuickApp.o.a(this, uri);
                if (file != null) QuickApp.o.a(file, file.quickpicCursor() < 4);
                if (viewport.indexedSource) QuickApp.s.f(uri.getPath());
            } else if (!success && (uri == null || !a(uri.getPath()))) showSaveError();
            result.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            CompatIntents.prepareResult(this, result);
            setResult(success ? RESULT_OK : RESULT_CANCELED, result);
            finish();
        } else if (action == io.quickpic.eink.R.id.share) {
            if (!success || uri == null) showSaveError();
            else if (shareTarget != null) {
                shareTarget.setType(result.getType()).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                shareTarget.putExtra(Intent.EXTRA_STREAM, uri);
                com.alensw.ui.activity.a.a(this, shareTarget);
                shareTarget = null;
            }
        }
    }

    private void showSaveError() {
        Toast.makeText(this, io.quickpic.eink.R.string.save_file_failed, Toast.LENGTH_LONG).show();
    }

    @Override public boolean a(Intent target) {
        shareTarget = target;
        if (viewport.e()) viewport.save(io.quickpic.eink.R.id.share);
        return true;
    }
    /** Apply the new crop mode and optionally persist its established preference keys. */
    void setSelection(boolean enabled, int width, int height, int aspectX, int aspectY, boolean remember) {
        outputWidth = width;
        outputHeight = height;
        ratioX = aspectX;
        ratioY = aspectY;
        viewport.setSelection(enabled, width, height, aspectX, aspectY);
        if (remember) {
            SharedPreferences.Editor prefs = PreferenceManager.getDefaultSharedPreferences(this).edit();
            prefs.putBoolean("output_crop", enabled);
            putDimension(prefs, "output_width", width);
            putDimension(prefs, "output_height", height);
            putDimension(prefs, "output_ratio_x", aspectX);
            putDimension(prefs, "output_ratio_y", aspectY);
            prefs.commit();
        }
    }

    private static void putDimension(SharedPreferences.Editor prefs, String key, int value) {
        if (value > 0) prefs.putInt(key, value);
        else prefs.remove(key);
    }

    void shrinkMenu(Menu menu) {
        if (!viewport.e()) return;
        int width = viewport.getPictureWidth(), height = viewport.getPictureHeight();
        ArrayList<Float> scales = new ArrayList<>(RESOLUTIONS.length);
        m selection = new m(this, scales);
        if (width > 0 && height > 0) for (int[] size : RESOLUTIONS) {
            float scale = (float) size[0] / Math.max(width, height);
            int w = Math.round(width * scale), h = Math.round(height * scale);
            if ((long) w * h < (long) width * height) {
                menu.add(0, scales.size(), 0, w + " x " + h).setOnMenuItemClickListener(selection);
                scales.add(scale);
            }
        }
        menu.add(0, -1, 0, io.quickpic.eink.R.string.default_).setOnMenuItemClickListener(selection);
    }
    /** Build ratio and size menu entries from one native preset batch when the menu opens. */
    void cropMenu(Menu menu) {
        if (!viewport.e()) return;
        int width = viewport.getPictureWidth(), height = viewport.getPictureHeight();
        long pixels = (long) ((long) width * height * viewport.outputScale * viewport.outputScale);
        int[] presets = RustMaintenanceRules.cropPresets(width, height, pixels);
        n selection = new n(this, new ArrayList<Long>(), new ArrayList<Long>());
        SubMenu ratios = menu.addSubMenu(io.quickpic.eink.R.string.ratio);
        SubMenu sizes = menu.addSubMenu(io.quickpic.eink.R.string.pic_resolution);
        menu.add(1, FREE, 0, io.quickpic.eink.R.string.crop_by_cropper).setOnMenuItemClickListener(selection);
        menu.setGroupCheckable(1, true, true);
        for (int i = 0; i < presets.length; i += 2) {
            boolean ratio = i < RustMaintenanceRules.CROP_RATIO_VALUES;
            addPreset(ratio ? ratios : sizes, selection, ratio, presets[i], presets[i + 1]);
        }
        int checkedRatio = finishPresets(ratios, selection, true, ratioX, ratioY);
        int checkedSize = finishPresets(sizes, selection, false, outputWidth, outputHeight);
        menu.findItem(checkedRatio >= 0 ? checkedRatio : checkedSize >= 0 ? checkedSize : FREE).setChecked(true);
    }

    private void addPreset(Menu menu, n selection, boolean ratio, int width, int height) {
        ArrayList<Long> choices = ratio ? selection.ratios : selection.sizes;
        menu.add(ratio ? 2 : 3, (ratio ? RATIO : RESOLUTION) + choices.size(), 0,
                width + (ratio ? " : " : " x ") + height).setOnMenuItemClickListener(selection);
        choices.add(((long) height << 32) | width);
    }

    private int finishPresets(Menu menu, n selection, boolean ratio, int x, int y) {
        ArrayList<Long> choices = ratio ? selection.ratios : selection.sizes;
        int base = ratio ? RATIO : RESOLUTION, group = ratio ? 2 : 3;
        menu.add(group, base + choices.size(), 0, io.quickpic.eink.R.string.custom).setOnMenuItemClickListener(selection);
        menu.setGroupCheckable(group, true, true);
        if (x <= 0 || y <= 0) return -1;
        int index = choices.indexOf(((long) y << 32) | x);
        return base + (index < 0 ? choices.size() : index);
    }

    @Override public boolean onCreateOptionsMenu(Menu menu) {
        com.alensw.b.g.b.a(this, io.quickpic.eink.R.menu.cropper, menu);
        if (allowPresets) {
            a(menu, io.quickpic.eink.R.id.shrink, 1);
            a(menu, io.quickpic.eink.R.id.crop, 1);
        } else {
            menu.removeItem(io.quickpic.eink.R.id.shrink);
            menu.removeItem(io.quickpic.eink.R.id.crop);
        }
        a(menu, io.quickpic.eink.R.id.rotate, 2);
        a(menu, io.quickpic.eink.R.id.flip, 2);
        return true;
    }

    @Override public boolean onOptionsItemSelected(MenuItem item) {
        if (viewport == null || viewport.saving) return false;
        int id = item.getItemId();
        if (id == android.R.id.home || id == io.quickpic.eink.R.id.home) {
            Intent result = new Intent();
            CompatIntents.prepareResult(this, result);
            setResult(RESULT_CANCELED, result);
            finish();
            return true;
        }
        if (!viewport.e()) return false;
        View anchor = c(id);
        if (id == io.quickpic.eink.R.id.done) viewport.save(id);
        else if (id == io.quickpic.eink.R.id.share) {
            Intent share = new Intent(Intent.ACTION_SEND).setType(getIntent().getType());
            share.putExtra(Intent.EXTRA_STREAM, getIntent().getData());
            com.alensw.ui.activity.a.a(this, share, io.quickpic.eink.R.string.share, anchor, new l(this));
        } else if (id == io.quickpic.eink.R.id.shrink) com.alensw.b.g.b.a(this, anchor, new io.github.jason840709.quickpic.j(this));
        else if (id == io.quickpic.eink.R.id.crop) com.alensw.b.g.b.a(this, anchor, new k(this));
        else if (id == io.quickpic.eink.R.id.rotate) com.alensw.ui.activity.a.c(this, anchor);
        else if (id == io.quickpic.eink.R.id.flip) com.alensw.ui.activity.a.b(this, anchor);
        else if (id == io.quickpic.eink.R.id.flip_horz || id == io.quickpic.eink.R.id.flip_vert) viewport.flip(id == io.quickpic.eink.R.id.flip_horz);
        else if (id == io.quickpic.eink.R.id.rotate_left) viewport.b(-90);
        else if (id == io.quickpic.eink.R.id.rotate_right) viewport.b(90);
        else if (id == io.quickpic.eink.R.id.rotate_180) viewport.b(180);
        return true;
    }
}
