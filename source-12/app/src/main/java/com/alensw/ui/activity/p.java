package com.alensw.ui.activity;

import android.annotation.TargetApi;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.preference.PreferenceManager;
import android.provider.DocumentsContract;
import android.provider.Settings;
import android.text.TextUtils;
import android.text.format.Formatter;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.content.pm.ActivityInfo;
import android.view.WindowManager;
import android.widget.ImageView;
import com.alensw.jni.JniUtils;
import com.alensw.jni.SafTree;
import com.alensw.ui.view.cd;
import io.github.jason840709.quickpic.CropActivity;
import io.github.jason840709.quickpic.FileProvider;
import io.github.jason840709.quickpic.GalleryActivity;
import io.github.jason840709.quickpic.PlayerActivity;
import io.github.jason840709.quickpic.QuickApp;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;

/** Activity shared by the gallery, cropper, and player. */
public class p extends ao implements Handler.Callback {
    private static final int REQUEST_EXTERNAL_SD = 4;
    private static final int REQUEST_SAF_PROBE = 0x3228c;
    private static final String DOCUMENTS_UI = "com.android.documentsui";
    private static final int READ_WRITE_GRANTS =
            Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION;

    // Names used by existing gallery and player subclasses are part of their bytecode ABI.
    public static Uri D;
    public static Uri E;
    protected Handler A;
    protected int B;
    protected cd C;

    public static int b(Intent intent) {
        String action = intent.getAction();
        if (Intent.ACTION_PICK.equals(action) || Intent.ACTION_GET_CONTENT.equals(action)) {
            String mimeType = intent.getType();
            if ("video/*".equals(mimeType) || "vnd.android.cursor.dir/video".equals(mimeType)) {
                return 2;
            }
            if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mimeType)) {
                return 3;
            }
            return "*/*".equals(mimeType) ? 4 : 1;
        }
        if (Intent.ACTION_SET_WALLPAPER.equals(action)) {
            return 1;
        }
        return "io.quickpic.eink.action.PICK_MULTIPLE".equals(action) ? 5 : 0;
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent result) {
        // Preserve the existing probe ordering independently of the legacy SD result branch.
        if (resultCode == RESULT_OK && requestCode == REQUEST_SAF_PROBE) {
            SafTree.probe(getApplicationContext(), result.getData(), result.getFlags());
        }
        super.onActivityResult(requestCode, resultCode, result);
        if (resultCode != RESULT_OK || requestCode != REQUEST_EXTERNAL_SD) {
            return;
        }
        try {
            Uri tree = result.getData();
            String documentId = DocumentsContract.getTreeDocumentId(tree);
            int separator = documentId.lastIndexOf(':');
            String volume = separator < 0 ? documentId : documentId.substring(0, separator);
            com.alensw.a.c.a = volume;
            PreferenceManager.getDefaultSharedPreferences(this).edit()
                    .putString("external_sd_uuid", volume).commit();
            getContentResolver().takePersistableUriPermission(tree, result.getFlags() & READ_WRITE_GRANTS);
        } catch (Throwable failure) {
            com.alensw.b.l.b.a(this, failure);
        }
    }

    /** Fills the built-in SD permission illustration with the device's DocumentsUI labels. */
    public Drawable a(int icon, long internalBytes, long externalBytes, String volumeLabel) {
        try (InputStream input = getResources().openRawResource(icon)) {
            ByteArrayOutputStream output = new ByteArrayOutputStream(4096);
            byte[] buffer = new byte[4096];
            for (int count; (count = input.read(buffer)) > 0;) {
                output.write(buffer, 0, count);
            }
            String svg = output.toString();
            try {
                Resources documents = createPackageContext(DOCUMENTS_UI, 0).getResources();
                String openTitle = documentString(documents, "title_open");
                if (openTitle != null) {
                    svg = svg.replace("Open from", openTitle);
                }
                String recentTitle = documentString(documents, "root_recent");
                if (recentTitle != null) {
                    svg = svg.replace("Recent", recentTitle);
                }
                String selectLabel = documentString(documents, "menu_select");
                if (selectLabel != null) {
                    svg = svg.replace("SELECT 'SD card'", TextUtils.expandTemplate(
                            selectLabel, volumeLabel == null ? "SD card" : volumeLabel));
                }
                if (volumeLabel != null) {
                    svg = svg.replace("SD card", volumeLabel);
                }
                if (internalBytes > 0) {
                    String label = availableSpace(documents, internalBytes);
                    if (label != null) svg = svg.replace("00GB", label);
                }
                if (externalBytes > 0) {
                    String label = availableSpace(documents, externalBytes);
                    if (label != null) svg = svg.replace("??GB", label);
                }
            } catch (Throwable unavailable) {
                // Missing DocumentsUI resources leave the built-in strings in place.
                unavailable.printStackTrace();
            }
            return com.b.a.d.a(svg).a();
        } catch (Throwable unavailable) {
            return com.b.a.b.a(getResources(), icon);
        }
    }

    private static String documentString(Resources documents, String name) {
        return documents.getString(documents.getIdentifier(name, "string", DOCUMENTS_UI));
    }

    private String availableSpace(Resources documents, long bytes) {
        int id = documents.getIdentifier("root_available_bytes", "string", DOCUMENTS_UI);
        return documents.getString(id, Formatter.formatFileSize(this, bytes));
    }

    public void a(int orientation) {
        boolean observeRotation = orientation == 4 && Build.VERSION.SDK_INT >= 11
                && Settings.System.getInt(getContentResolver(), "accelerometer_rotation", 0) == 0;
        if (observeRotation && C == null) {
            C = new u(this, this);
            C.a();
        } else if (!observeRotation && C != null) {
            C.b();
            C = null;
        }
        setRequestedOrientation(orientation);
    }

    /** Updates stream URIs for Android's share targets without consuming the action. */
    public boolean a(Intent intent) {
        String action = intent.getAction();
        com.alensw.a.ba mediaStore = QuickApp.s;
        if (Intent.ACTION_SEND.equals(action)) {
            Uri stream = intent.getParcelableExtra(Intent.EXTRA_STREAM);
            if (stream != null && "file".equals(stream.getScheme())) {
                String path = stream.getPath();
                char type = intent.getType().startsWith("video/") ? 'V' : 'I';
                Uri contentUri = mediaStore.b(path, type);
                intent.putExtra(Intent.EXTRA_STREAM, contentUri == null ? FileProvider.a(path) : contentUri);
            }
        } else if (Intent.ACTION_SEND_MULTIPLE.equals(action) && intent.hasExtra("multiple_files")) {
            ArrayList<Uri> streams = intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
            ArrayList<String> paths = intent.getStringArrayListExtra("multiple_files");
            ArrayList<Integer> types = intent.getIntegerArrayListExtra("multiple_types");
            int count = streams.size();
            for (int index = 0; index < count; index++) {
                String path = paths.get(index);
                Uri contentUri = mediaStore.b(path, (char) types.get(index).intValue());
                streams.set(index, contentUri == null ? FileProvider.a(path) : contentUri);
            }
            intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, streams);
        }
        return false;
    }

    public boolean a(String path) {
        if (path == null || path.startsWith(com.alensw.a.e.b + File.separatorChar)) {
            return false;
        }
        if (Build.VERSION.SDK_INT >= 21) {
            Uri document = com.alensw.a.c.a(path);
            if (document != null && checkCallingOrSelfUriPermission(document,
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION) == 0) {
                return true;
            }
            b(path);
            return true;
        }
        if (Build.VERSION.SDK_INT < 19) {
            return false;
        }
        AlertDialog dialog = com.alensw.ui.a.f.a((Context) this, android.R.string.dialog_alert_title,
                (Object) getString(io.quickpic.eink.R.string.no_write_sd_permission));
        dialog.setButton(AlertDialog.BUTTON_POSITIVE, getString(android.R.string.ok), new r(this));
        dialog.setButton(AlertDialog.BUTTON_NEGATIVE, getString(io.quickpic.eink.R.string.details), new s(this));
        com.alensw.ui.a.f.a(dialog);
        return true;
    }

    public void b(String path) {
        if (Build.VERSION.SDK_INT < 21) return;
        com.alensw.ui.a.u dialog = com.alensw.ui.a.u.a(this, android.R.string.dialog_alert_title,
                io.quickpic.eink.R.layout.sd_permission);
        if (dialog == null) return;
        ImageView image = (ImageView) dialog.findViewById(io.quickpic.eink.R.id.image);
        image.setImageDrawable(a(io.quickpic.eink.R.raw.sd_steps, JniUtils.fuGetAvailBytes(com.alensw.a.e.b),
                JniUtils.fuGetAvailBytes(path), QuickApp.p.f(path)));
        dialog.setButton(AlertDialog.BUTTON_POSITIVE, getString(android.R.string.ok), new t(this));
        com.alensw.ui.a.f.a(dialog);
    }

    public int g() {
        return (U & 0x00ffffff) | 0xd0000000;
    }

    @Override public boolean handleMessage(Message message) {
        return false;
    }

    @Override
    @TargetApi(14)
    public void onCreate(Bundle state) {
        A = new Handler(this);
        M = true;
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(this);
        N = preferences.getBoolean("split_bar", N) || this instanceof CropActivity;
        if (preferences.getBoolean("hide_status_bar", false)) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        }
        if (Build.VERSION.SDK_INT >= 14) {
            getWindow().setUiOptions(N ? ActivityInfo.UIOPTION_SPLIT_ACTION_BAR_WHEN_NARROW : 0,
                    ActivityInfo.UIOPTION_SPLIT_ACTION_BAR_WHEN_NARROW);
        }
        super.onCreate(state);
        B = getResources().getConfiguration().orientation;
    }

    @Override public boolean onMenuOpened(int featureId, Menu menu) {
        if (Build.VERSION.SDK_INT >= 11 || featureId != 0 || K == null) {
            return super.onMenuOpened(featureId, menu);
        }
        K.a(I);
        return false;
    }

    @Override public void onPause() {
        super.onPause();
        if (C != null) C.b();
    }

    @Override public void onResume() {
        if (C != null) C.a();
        super.onResume();
    }

    @Override public void onStart() {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(this);
        int theme = this instanceof PlayerActivity ? -1 : preferences.getInt("main_theme", 0);
        boolean recreateActivity = false;
        if (T != theme) {
            T = theme;
            recreateActivity = true;
        } else if (T == -3 || T == -2) {
            int barColor = preferences.getInt("actionbar_color", V);
            if (V != barColor) {
                V = barColor;
                recreateActivity = true;
            }
        }
        R = preferences.getBoolean("auto_black_bkgnd", false);
        boolean splitBar = preferences.getBoolean("split_bar", N) || this instanceof CropActivity;
        if (N != splitBar) {
            N = splitBar;
            recreateActivity = true;
        }
        super.onStart();
        if (recreateActivity) A.post(new q(this));
    }

    @Override public void onStop() {
        super.onStop();
    }

    @Override public void setContentView(View view) {
        super.setContentView(view);
        if (M) {
            if (Build.VERSION.SDK_INT == 19) {
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS
                        | WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
            } else if (Build.VERSION.SDK_INT >= 21) {
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            }
        }
        if (!(this instanceof GalleryActivity)) g(true);
        a((ViewGroup) I.findViewById(io.quickpic.eink.R.id.bottom_bar));
    }
}
