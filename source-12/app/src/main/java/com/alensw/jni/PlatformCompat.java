package com.alensw.jni;

import android.Manifest;
import android.app.Activity;
import android.app.PendingIntent;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Insets;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;

/** Android shell only. Does not enumerate files, alter scanner/cache state, or decode images. */
public final class PlatformCompat {
    private static final int RUNTIME_REQUEST = 0x3b23;
    private static final int SETTINGS_REQUEST = 0x3b30;
    // All access is on the activity's main thread. Values never strongly own their activity.
    private static final Map<Activity, Gate> GATES = new WeakHashMap<Activity, Gate>();

    private PlatformCompat() { }

    public static boolean hasStorage(Context context) {
        if (Build.VERSION.SDK_INT >= 30) return Api30.hasStorage();
        if (Build.VERSION.SDK_INT < 23) return true;
        return context.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                    == PackageManager.PERMISSION_GRANTED
                && context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    == PackageManager.PERMISSION_GRANTED;
    }

    /** Called only after the original base activity has built its empty container. */
    public static void showStorageGate(final Activity activity) {
        final Gate gate = new Gate();
        GATES.put(activity, gate);
        if (hasStorage(activity)) { finishGrant(activity, gate); return; }
        activity.setTitle("快圖Eink");
        final boolean dark = (activity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        int ink = dark ? 0xffffffff : 0xff171717;
        int paper = dark ? 0xff161616 : 0xfff7f7f7;
        int cardPaper = dark ? 0xff242424 : 0xffffffff;

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(paper);
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setGravity(Gravity.CENTER);
        int margin = dp(activity, 20);
        body.setPadding(margin, margin, margin, margin);
        scroll.addView(body, new ScrollView.LayoutParams(-1, -2));

        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(margin, margin, margin, margin);
        card.setBackground(shape(activity, cardPaper, ink, 12));
        body.addView(card, new LinearLayout.LayoutParams(-1, -2));

        TextView title = label(activity, ink, 25, localized(activity, "開啟圖片前", "Before opening your photos"));
        title.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        add(card, title, 0);
        add(card, label(activity, ink, 17, localized(activity,
                "快圖Eink 需要檔案存取權限，才能讀取與整理你的圖片。",
                "QuickPic needs file access to open and organize your photos.")), 12);
        add(card, label(activity, ink, 16, localized(activity,
                "• 瀏覽本機與記憶卡的圖片。\n• 複製或移動你選取的檔案。",
                "• Browse pictures on this device and SD cards.\n• Copy or move files you select.")), 12);
        TextView status = label(activity, ink, 15, localized(activity, Build.VERSION.SDK_INT >= 30
                ? "下一步會開啟系統設定，請允許管理所有檔案。"
                : "下一步會由 Android 詢問是否允許檔案存取。",
                Build.VERSION.SDK_INT >= 30
                        ? "Next, turn on all-files access in Android settings."
                        : "Next, Android will ask you to allow file access."));
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        gate.message = new WeakReference<TextView>(status);
        add(card, status, 14);

        Button allow = button(activity, dark ? 0xff161616 : 0xffffffff, ink, ink,
                localized(activity, "繼續授權", "Continue to permission"));
        allow.setOnClickListener(view -> requestStorage(activity, gate));
        add(card, allow, 18);
        Button close = button(activity, ink, cardPaper, ink, localized(activity, "離開", "Exit"));
        close.setOnClickListener(view -> activity.finish());
        add(card, close, 8);
        ViewGroup content = (ViewGroup) activity.findViewById(android.R.id.content);
        // The legacy gallery is already installed by its base activity. Its
        // translucent title and drawer must not sit over the permission page
        // or remain accessible behind it. Grant recreates the gallery normally.
        for (int i = 0; i < content.getChildCount(); i++) {
            content.getChildAt(i).setVisibility(View.INVISIBLE);
        }
        android.app.ActionBar bar = activity.getActionBar();
        if (bar != null) bar.hide();
        content.addView(scroll, new ViewGroup.LayoutParams(-1, -1));
    }

    private static int dp(Context context, int size) {
        return Math.round(size * context.getResources().getDisplayMetrics().density);
    }

    private static GradientDrawable shape(Context context, int fill, int border, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(context, radius));
        shape.setStroke(dp(context, 1), border);
        return shape;
    }

    private static TextView label(Context context, int color, int size, String text) {
        TextView view = new TextView(context);
        view.setTextColor(color);
        view.setTextSize(size);
        view.setText(text);
        return view;
    }

    private static Button button(Context context, int color, int fill, int border, String text) {
        Button button = new Button(context);
        button.setAllCaps(false);
        button.setTextSize(17);
        button.setTextColor(color);
        button.setText(text);
        button.setMinHeight(dp(context, 48));
        int inset = dp(context, 12);
        button.setPadding(inset, inset, inset, inset);
        button.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x44808080), shape(context, fill, border, 8), null));
        return button;
    }

    private static void add(LinearLayout parent, View child, int top) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(parent.getContext(), top);
        parent.addView(child, params);
    }

    private static void requestStorage(Activity activity, Gate gate) {
        if (gate.waiting || gate.recreating || activity.isFinishing()) return;
        if (hasStorage(activity)) { finishGrant(activity, gate); return; }
        gate.waiting = true;
        if (Build.VERSION.SDK_INT >= 30) {
            Intent app = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:" + activity.getPackageName()));
            if (launchSettings(activity, app)) return;
            if (launchSettings(activity, new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))) return;
            gate.waiting = false;
            message(gate, localized(activity, "無法開啟檔案存取設定，請從系統設定允許。",
                    "File access settings are unavailable. Allow access in system settings."));
        } else if (Build.VERSION.SDK_INT >= 23) {
            if (gate.asked && !activity.shouldShowRequestPermissionRationale(Manifest.permission.READ_EXTERNAL_STORAGE)
                    && !activity.shouldShowRequestPermissionRationale(Manifest.permission.WRITE_EXTERNAL_STORAGE)) {
                Intent app = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + activity.getPackageName()));
                if (launchSettings(activity, app)) return;
                gate.waiting = false;
                message(gate, localized(activity, "無法開啟系統設定，請在 App 權限中允許檔案存取。",
                        "Settings are unavailable. Allow file access in app permissions."));
                return;
            }
            gate.asked = true;
            activity.requestPermissions(new String[] {Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE}, RUNTIME_REQUEST);
        } else {
            gate.waiting = false;
            finishGrant(activity, gate);
        }
    }

    private static boolean launchSettings(Activity activity, Intent intent) {
        try {
            activity.startActivityForResult(intent, SETTINGS_REQUEST);
            return true;
        } catch (ActivityNotFoundException unavailable) {
            return false;
        } catch (SecurityException denied) {
            return false;
        }
    }

    public static void onResume(Activity activity) {
        Gate gate = GATES.get(activity);
        if (gate == null) return;
        if (hasStorage(activity)) finishGrant(activity, gate);
        else if (gate.waiting) denied(activity, gate);
    }

    public static boolean onActivityResult(Activity activity, int request, int result, Intent data) {
        Gate gate = GATES.get(activity);
        if (gate == null || request != SETTINGS_REQUEST) return false;
        if (hasStorage(activity)) finishGrant(activity, gate); else denied(activity, gate);
        return true;
    }

    public static void onRequestPermissionsResult(Activity activity, int request) {
        Gate gate = GATES.get(activity);
        if (gate == null || request != RUNTIME_REQUEST) return;
        if (hasStorage(activity)) finishGrant(activity, gate); else denied(activity, gate);
    }

    private static void denied(Activity activity, Gate gate) {
        gate.waiting = false;
        message(gate, localized(activity, "尚未允許檔案存取，請再試一次或離開。",
                "File access was not allowed. Try again or exit."));
    }

    private static String localized(Context context, String chinese, String english) {
        return "zh".equals(context.getResources().getConfiguration().locale.getLanguage())
                ? chinese : english;
    }

    private static void message(Gate gate, String text) {
        TextView label = gate.message == null ? null : gate.message.get();
        if (label != null) label.setText(text);
    }

    private static void finishGrant(final Activity activity, final Gate gate) {
        if (gate.recreating || activity.isFinishing() || activity.isDestroyed()) return;
        gate.recreating = true;
        gate.waiting = false;
        // Re-enter the original full onCreate chain once. Never invoke or duplicate its scanner.
        activity.getWindow().getDecorView().post(new Runnable() {
            @Override public void run() {
                if (GATES.get(activity) == gate && !activity.isFinishing() && !activity.isDestroyed()) {
                    activity.recreate();
                }
            }
        });
    }

    public static void onDestroyed(Activity activity) { GATES.remove(activity); }

    public static void onContentReady(Activity activity) {
        activity.getWindow().getDecorView().requestApplyInsets();
    }

    /** Two pinned notification content intents have explicit destinations and no fill-in users. */
    public static PendingIntent notificationActivity(Context context, int request, Intent intent, int flags) {
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getActivity(context, request, intent, flags);
    }

    /** Feed modern system-bar/cutout geometry into the existing legacy Rect layout path. */
    public static Rect systemInsets(WindowInsets insets) {
        if (Build.VERSION.SDK_INT >= 30) return Api30.systemInsets(insets);
        return new Rect(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
    }

    /**
     * Fixed pages stay below the framework ActionBar under edge-to-edge. Use the
     * insets dispatched to the content frame (which include the ActionBar), not
     * root-window insets or a guessed toolbar height. Leave gallery/viewer
     * hosts alone: they already consume these insets in ContainerLayout.
     */
    public static void fitFixedContent(Activity activity) {
        if (Build.VERSION.SDK_INT < 35) return;
        View content = activity.findViewById(android.R.id.content);
        if (content == null) return;
        final int left = content.getPaddingLeft(), top = content.getPaddingTop();
        final int right = content.getPaddingRight(), bottom = content.getPaddingBottom();
        content.setOnApplyWindowInsetsListener((view, insets) -> {
            Rect safe = systemInsets(insets);
            view.setPadding(left + safe.left, top + safe.top,
                    right + safe.right, bottom + safe.bottom);
            // Propagate only the remaining geometry (e.g. the IME) to children.
            return insets.inset(safe.left, safe.top, safe.right, safe.bottom);
        });
        content.requestApplyInsets();
    }

    /** Target only the existing page-number overlay; never pad the whole image/gallery. */
    public static int pageBottomInset(View host) {
        if (Build.VERSION.SDK_INT < 35) return 0;
        WindowInsets insets = host.getRootWindowInsets();
        return insets == null ? 0 : Api30.systemInsets(insets).bottom;
    }

    private static final class Gate {
        boolean waiting;
        boolean asked;
        boolean recreating;
        WeakReference<TextView> message;
    }

    private static final class Api30 {
        static boolean hasStorage() { return Environment.isExternalStorageManager(); }
        static Rect systemInsets(WindowInsets insets) {
            Insets safe = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            return new Rect(safe.left, safe.top, safe.right, safe.bottom);
        }
    }
}
