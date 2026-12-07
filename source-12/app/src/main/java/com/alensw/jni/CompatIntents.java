package com.alensw.jni;

import android.app.Activity;
import android.content.ClipData;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Parcelable;
import io.github.jason840709.quickpic.FileProvider;
import java.io.File;
import java.util.ArrayList;

/** File handoffs use the private provider and grant access to only the returned items. */
public final class CompatIntents {
    private CompatIntents() {}

    public static void prepareResult(Activity activity, Intent intent) {
        String caller=activity.getCallingPackage();
        if (caller==null && activity.getCallingActivity()!=null)
            caller=activity.getCallingActivity().getPackageName();
        if (activity.getPackageName().equals(caller)) return;
        prepare(activity,intent);
    }
    private static Uri content(Context context, Uri uri) {
        if (uri==null || !"file".equals(uri.getScheme())) return uri;
        try { return FileProvider.getUriForFile(context,new File(uri.getPath())); }
        catch (IllegalArgumentException | NullPointerException invalid) { return null; }
    }
    public static void prepare(Context context, Intent intent) {
        if (intent==null) return;
        ComponentName component=intent.getComponent();
        if (component!=null && context.getPackageName().equals(component.getPackageName())) return;

        ArrayList<Uri> grants=new ArrayList<>();
        Uri data=intent.getData(), mapped=content(context,data);
        boolean changed=mapped!=data;
        if (changed) intent.setDataAndType(mapped,intent.getType());
        add(grants,mapped);

        if (Intent.ACTION_SEND_MULTIPLE.equals(intent.getAction())) {
            ArrayList<Parcelable> list=intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
            if (list!=null) {
                ArrayList<Parcelable> replacement=new ArrayList<>();
                for (Parcelable item:list) {
                    if (!(item instanceof Uri)) { replacement.add(item); continue; }
                    Uri out=content(context,(Uri)item);
                    changed|=out!=item;
                    if (out!=null) replacement.add(out);
                    add(grants,out);
                }
                if (changed) intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM,replacement);
            }
        } else {
            Parcelable item=intent.getParcelableExtra(Intent.EXTRA_STREAM);
            if (item instanceof Uri) {
                Uri out=content(context,(Uri)item);
                if (out!=item) {
                    changed=true;
                    if (out==null) intent.removeExtra(Intent.EXTRA_STREAM);
                    else intent.putExtra(Intent.EXTRA_STREAM,out);
                }
                add(grants,out);
            }
        }

        ClipData existing=intent.getClipData();
        if (existing!=null) {
            ClipData next=null;
            for (int i=0;i<existing.getItemCount();i++) {
                ClipData.Item item=existing.getItemAt(i);
                Uri uri=item.getUri(), safe=content(context,uri);
                changed|=uri!=safe;
                if (uri!=null && safe==null) continue;
                if (uri!=safe) item=new ClipData.Item(item.getText(),item.getHtmlText(),item.getIntent(),safe);
                if (next==null) next=new ClipData(existing.getDescription(),item);
                else next.addItem(item);
                add(grants,safe);
            }
            if (changed) intent.setClipData(next);
        }
        if (changed && intent.getClipData()==null && !grants.isEmpty()) {
            ClipData clip=ClipData.newRawUri("",grants.get(0));
            for (int i=1;i<grants.size();i++) clip.addItem(new ClipData.Item(grants.get(i)));
            intent.setClipData(clip);
        }
        if (!grants.isEmpty()) intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        if (changed) intent.setFlags(intent.getFlags() & ~(Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION));
    }
    private static void add(ArrayList<Uri> out,Uri uri) {
        if (uri!=null && "content".equals(uri.getScheme()) && !out.contains(uri)) out.add(uri);
    }
}
