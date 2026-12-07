package com.alensw.ui.activity;

import android.annotation.TargetApi;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import com.alensw.jni.CompatIntents;
import com.alensw.jni.DateSort;
import io.github.jason840709.quickpic.PlayerActivity;
import io.github.jason840709.quickpic.QuickApp;
import io.quickpic.eink.R;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

/** Common intent dispatch and contextual actions for media activities. */
public class a {
    private static final String ACTION_SEND_MSG = "android.intent.action.SEND_MSG";
    private static final String ACTION_CROP_AND_SET_WALLPAPER =
            "android.service.wallpaper.CROP_AND_SET_WALLPAPER";

    @TargetApi(13)
    public static int a(Context context, Intent intent, int unusedTitle, View anchor, o selection) {
        List<ResolveInfo> recipients = a(context, intent, 0);
        String action = intent.getAction();
        Intent alternate = new Intent();
        HashSet<ResolveInfo> alternateRecipients = new HashSet<>();
        if (Intent.ACTION_SEND.equals(action)) {
            alternate.setAction(ACTION_SEND_MSG).setType(intent.getType()).putExtras(intent);
            List<ResolveInfo> smsRecipients = a(context, alternate, 0);
            recipients.addAll(smsRecipients);
            alternateRecipients.addAll(smsRecipients);
        } else if (Intent.ACTION_SEND_MULTIPLE.equals(action)) {
            alternate.setAction(Intent.ACTION_SEND).setType(intent.getType()).putExtras(intent);
            for (ResolveInfo recipient : a(context, alternate, 0)) {
                if (recipient.activityInfo.applicationInfo.packageName.startsWith("com.htc.")) {
                    recipients.add(recipient);
                    alternateRecipients.add(recipient);
                    break;
                }
            }
        } else if (Intent.ACTION_ATTACH_DATA.equals(action) && Build.VERSION.SDK_INT >= 19) {
            alternate.setAction(ACTION_CROP_AND_SET_WALLPAPER)
                    .setDataAndType(intent.getData(), intent.getType());
            for (ResolveInfo recipient : a(context, alternate, 0)) {
                boolean alreadyListed = false;
                for (ResolveInfo present : recipients) {
                    if (present.activityInfo.name.equals(recipient.activityInfo.name)) {
                        alreadyListed = true;
                        break;
                    }
                }
                if (!alreadyListed && !"com.android.wallpapercropper".equals(
                        recipient.activityInfo.applicationInfo.packageName)) {
                    recipients.add(recipient);
                    alternateRecipients.add(recipient);
                }
            }
        }

        int count = recipients.size();
        if (count == 0) return 0;
        if (count == 1 && !Intent.ACTION_SEND.equals(action) && !Intent.ACTION_SEND_MULTIPLE.equals(action)) {
            ResolveInfo only = recipients.get(0);
            selection.onShareTargetSelected(alternateRecipients.contains(only) ? alternate : intent, only);
            return count;
        }

        PackageManager packages = context.getPackageManager();
        SharedPreferences ranking = context.getSharedPreferences("activity_menu", Context.MODE_PRIVATE);
        com.alensw.b.l.b.a(recipients, new b(packages, context, ranking));
        g onSelection = new g(recipients, selection, alternateRecipients, alternate, intent, ranking);
        com.alensw.b.g.b menu = new com.alensw.b.g.b(context);
        menu.a(true);
        int firstLevelCount = anchor == null || count <= 6 ? count : 5;
        appendRecipients(menu, recipients, 0, firstLevelCount, packages, onSelection);
        if (firstLevelCount < count) {
            String moreLabel = com.alensw.b.l.b.a(context.getResources(), "more_item_label", "More");
            com.alensw.b.g.m more = (com.alensw.b.g.m) menu.addSubMenu(moreLabel + '…');
            appendRecipients(more, recipients, firstLevelCount, count, packages, onSelection);
        }
        menu.a(anchor);
        return count;
    }

    private static void appendRecipients(com.alensw.b.g.b menu, List<ResolveInfo> recipients,
            int start, int end, PackageManager packages, MenuItem.OnMenuItemClickListener listener) {
        for (int index = start; index < end; ++index) {
            ResolveInfo recipient = recipients.get(index);
            CharSequence label = recipient.loadLabel(packages);
            com.alensw.b.g.l item = menu.a(0, index, 0, label == null ? recipient.activityInfo.name : label);
            item.a(recipient);
            item.setOnMenuItemClickListener(listener);
        }
    }

    public static Intent a(Intent intent, ResolveInfo recipient) {
        Intent explicit = new Intent(intent);
        explicit.setComponent(new ComponentName(recipient.activityInfo.applicationInfo.packageName,
                recipient.activityInfo.name));
        explicit.addFlags(Intent.FLAG_ACTIVITY_FORWARD_RESULT | Intent.FLAG_ACTIVITY_PREVIOUS_IS_TOP);
        return explicit;
    }

    public static List<ResolveInfo> a(Context context, Intent intent, int flags) {
        try {
            return context.getPackageManager().queryIntentActivities(intent, flags);
        } catch (RuntimeException unavailable) {
            return new ArrayList<>();
        }
    }

    public static void a(Context context, double latitude, double longitude, View anchor) {
        String coordinates = com.alensw.b.l.b.a("%.7f,%.7f", latitude, longitude);
        String geo = "geo:" + coordinates + "?z=16";
        String web = "http://maps.google.com/maps?q=loc:" + coordinates;
        Intent map = new Intent(Intent.ACTION_VIEW, Uri.parse(geo));
        if (a(context, map, R.string.show_in_map, anchor, new i(web, geo, coordinates, context)) == 0) {
            a(context, Intent.ACTION_VIEW, web);
        }
    }

    public static void a(Context context, int count, View anchor, Runnable deleteAction) {
        j confirm = new j(context, deleteAction);
        String label = context.getString(R.string.delete);
        if (count > 1) label += " (" + count + ")";
        if (anchor == null) {
            com.alensw.ui.a.f.a(context, 0, label + "?", confirm, (Runnable) null);
            return;
        }

        Resources resources = context.getResources();
        com.alensw.ui.b.a icon = new com.alensw.ui.b.a(com.b.a.b.a(resources, R.raw.ic_menu_delete,
                resources.getColor(R.color.app_warning),
                resources.getDimensionPixelSize(R.dimen.menu_icon_size)), false);
        anchor.postDelayed(new l(icon), 150L);
        com.alensw.b.g.b menu = new com.alensw.b.g.b(context);
        ((com.alensw.b.g.l) menu.add(0, R.id.delete, 0, label))
                .a(32).setIcon(icon).setOnMenuItemClickListener(new k(confirm));
        menu.a(true);
        menu.a(anchor);
    }

    public static void a(Context context, Intent intent, ResolveInfo recipient) {
        a(context, a(intent, recipient));
        String recipientPackage = recipient.activityInfo.packageName;
        if (recipientPackage == null || context.getPackageName().equals(recipientPackage)) return;

        String action = intent.getAction();
        com.alensw.b.f.b event;
        int count;
        if (Intent.ACTION_SEND.equals(action)) {
            event = com.alensw.b.f.b.j;
            count = 1;
        } else if (Intent.ACTION_SEND_MULTIPLE.equals(action)) {
            event = com.alensw.b.f.b.j;
            ArrayList<Uri> streams = intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
            count = streams == null ? 0 : streams.size();
        } else if (Intent.ACTION_EDIT.equals(action)) {
            event = com.alensw.b.f.b.k;
            count = 1;
        } else {
            return;
        }
        if (event != null && count > 0) {
            HashMap<String, String> details = new HashMap<>(1);
            details.put("t", recipientPackage.replaceAll("com.", ""));
            com.alensw.b.f.a.a(context, event, details, count);
        }
    }

    public static void a(Context context, Uri uri) {
        Intent intent = new Intent();
        intent.setComponent(new ComponentName("com.google.android.gms",
                "com.google.android.gms.panorama.PanoramaViewActivity"));
        intent.setData(uri);
        a(context, intent);
    }

    public static void a(Context context, Uri uri, String mimeType) {
        Intent view = new Intent(Intent.ACTION_VIEW);
        String[] mediaSource = com.alensw.b.j.a.e(uri);
        if (mediaSource == null || mediaSource.length < 2 || mediaSource[1] == null) {
            view.setDataAndType(uri, mimeType);
        } else {
            view.setClass(context, PlayerActivity.class);
            view.setDataAndType(Uri.parse(mediaSource[0]), mimeType);
            Bundle headers = new Bundle();
            headers.putString("Authorization", mediaSource[1]);
            view.putExtra("com.android.browser.headers", headers);
        }
        a(context, view);
        com.alensw.b.f.a.a(context, com.alensw.b.f.b.f);
    }

    public static void a(Context context, View anchor) {
        if (QuickApp.j == 3 && Build.VERSION.SDK_INT >= 17) {
            Intent camera = new Intent(Intent.ACTION_MAIN).setComponent(new ComponentName(
                    "com.android.gallery3d", "com.android.camera.CameraLauncher"));
            if (a(context, camera)) {
                com.alensw.b.f.a.a(context, com.alensw.b.f.b.l);
                return;
            }
        }
        if (a(context, new Intent("android.media.action.STILL_IMAGE_CAMERA"))) {
            com.alensw.b.f.a.a(context, com.alensw.b.f.b.l);
        } else {
            a(context, new Intent("android.media.action.IMAGE_CAPTURE"), R.string.camera, anchor, new h(context));
        }
    }

    public static void a(Context context, View anchor, int[] visibleItems, int selected, boolean descending) {
        d menu = new d(context, selected, descending);
        com.alensw.b.g.b.a(context, R.menu.sort, menu);
        int[] allowed = DateSort.prepareMenu(context, menu, visibleItems);
        Arrays.sort(allowed);
        for (int index = menu.size() - 1; index >= 0; --index) {
            MenuItem item = menu.getItem(index);
            int id = item.getItemId();
            if (Arrays.binarySearch(allowed, id) < 0) {
                menu.b(index);
            } else if (id == selected) {
                item.setCheckable(true).setChecked(true);
            }
        }
        menu.a(anchor);
    }

    public static void a(Context context, String path) {
        Integer mediaId = QuickApp.s.a(path, 'V');
        String mimeType = mediaId == null ? null : QuickApp.s.b(com.alensw.a.ba.b,
                new String[]{"mime_type"}, "_id=" + mediaId);
        if (mimeType == null) mimeType = com.alensw.b.f.c.a(path, 'V');
        a(context, Uri.fromFile(new File(path)), mimeType);
    }

    public static boolean a(Activity activity, Intent intent, int requestCode) {
        try {
            CompatIntents.prepare(activity, intent);
            activity.startActivityForResult(intent, requestCode);
            return true;
        } catch (Throwable unavailable) {
            return false;
        }
    }

    public static boolean a(Context context, Intent intent) {
        try {
            CompatIntents.prepare(context, intent);
            context.startActivity(intent);
            return true;
        } catch (Throwable unavailable) {
            return false;
        }
    }

    public static boolean a(Context context, String action, String uri) {
        return a(context, new Intent(action, Uri.parse(uri)));
    }

    public static void b(Context context, View anchor) {
        com.alensw.b.g.b menu = new com.alensw.b.g.b(context);
        com.alensw.b.g.b.a(context, R.menu.flip, menu);
        com.b.a.l icon = com.b.a.b.a(context.getResources(), R.raw.ic_menu_flip, menu.b);
        menu.findItem(R.id.flip_horz).setIcon(icon);
        menu.findItem(R.id.flip_vert).setIcon(new m(icon.a(), -1, -1));
        menu.a(true);
        menu.a(anchor);
    }

    public static boolean b(Context context, Uri uri, String mimeType) {
        Intent view = new Intent(Intent.ACTION_VIEW).setDataAndType(uri, mimeType);
        for (ResolveInfo recipient : a(context, view, 0)) {
            String packageName = recipient.activityInfo.applicationInfo.packageName;
            if (packageName.contains(".android.gallery") || packageName.startsWith("com.cooliris.media")
                    || packageName.startsWith("com.htc.album")) {
                a(context, view, recipient);
                return true;
            }
        }
        return false;
    }

    public static void c(Context context, View anchor) {
        com.alensw.b.g.b menu = new com.alensw.b.g.b(context);
        com.alensw.b.g.b.a(context, R.menu.rotate, menu);
        com.b.a.l icon = com.b.a.b.a(context.getResources(), R.raw.ic_menu_rotate, menu.b);
        menu.findItem(R.id.rotate_right).setIcon(icon);
        menu.findItem(R.id.rotate_left).setIcon(new n(icon.a(), -1, -1));
        menu.findItem(R.id.rotate_180).setIcon(new c(icon.a(), -1, -1));
        menu.a(true);
        menu.a(anchor);
    }
}
