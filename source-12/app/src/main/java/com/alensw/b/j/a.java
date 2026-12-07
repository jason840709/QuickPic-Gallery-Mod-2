package com.alensw.b.j;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.database.Cursor;
import android.graphics.Point;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import java.io.File;
import java.io.FileNotFoundException;
import java.util.List;

/** The retained document URI and legacy provider contract. */
public class a {
    public static final String[] a={"_display_name","parent_id"};

    private static Uri.Builder content(String authority) {
        return new Uri.Builder().scheme("content").authority(authority);
    }

    private static Bundle document(Uri uri) {
        Bundle args=new Bundle();
        args.putString("document_id",b(uri));
        return args;
    }

    public static Uri a(ContentResolver resolver,Uri uri,String mime,String name) {
        if (Build.VERSION.SDK_INT<11) {
            ContentValues values=new ContentValues(2);
            values.put("mime_type",mime);
            values.put("_display_name",name);
            return resolver.insert(uri,values);
        }
        Bundle args=document(uri);
        args.putString("mime_type",mime);
        args.putString("_display_name",name);
        return c(uri.getAuthority(),resolver.call(uri,"android:createDocument",null,args).getString("document_id"));
    }

    public static Uri a(Uri uri) { return uri.buildUpon().appendPath("children").build(); }
    public static Uri a(String authority) { return content(authority).appendPath("quickpic.account").build(); }
    public static Uri a(String authority,String account) { return a(authority).buildUpon().appendPath(account).build(); }

    public static ParcelFileDescriptor a(ContentResolver resolver,Uri uri,int size) throws FileNotFoundException {
        if (Build.VERSION.SDK_INT<11) {
            Uri requested=uri.buildUpon().appendQueryParameter("thumbnail_size",Integer.toString(size)).build();
            return resolver.openAssetFileDescriptor(requested,"r").getParcelFileDescriptor();
        }
        Bundle options=new Bundle();
        options.putParcelable("thumbnail_size",new Point(size,size));
        return resolver.openTypedAssetFileDescriptor(uri,"image/*",options).getParcelFileDescriptor();
    }

    public static void a(ContentResolver resolver,Uri uri) {
        if (!c(uri)) return;
        Uri cancel=uri.buildUpon().appendQueryParameter("quickpic.cancel","true").build();
        try (Cursor ignored=resolver.query(cancel,null,null,null,null)) { }
    }

    public static boolean a(ContentResolver resolver,Uri item,Uri source,Uri destination) {
        if (Build.VERSION.SDK_INT<11) {
            ContentValues values=new ContentValues(2);
            values.put("src_uri",b(source));
            values.put("dst_uri",b(destination));
            return resolver.update(item,values,null,null)==1;
        }
        Bundle args=document(item);
        args.putString("src_uri",b(source));
        args.putString("dst_uri",b(destination));
        return resolver.call(item,"android:moveDocument",null,args)!=null;
    }

    public static Uri b(String authority) { return content(authority).appendPath("root").build(); }
    public static Uri b(String authority,String id) { return a(c(authority,id)); }

    public static String b(Uri uri) {
        List<String> segments=uri.getPathSegments();
        if (segments.size()>=2 && "document".equals(segments.get(0))) return segments.get(1);
        if (segments.size()>=4 && "tree".equals(segments.get(0)) && "document".equals(segments.get(2)))
            return segments.get(3);
        throw new IllegalArgumentException("Invalid URI: "+uri);
    }

    public static boolean b(ContentResolver resolver,Uri uri) {
        if (Build.VERSION.SDK_INT<11) return resolver.delete(uri,null,null)==1;
        return resolver.call(uri,"android:deleteDocument",null,document(uri))!=null;
    }

    public static Uri c(String authority,String id) { return content(authority).appendPath("document").appendPath(id).build(); }

    public static String c(ContentResolver resolver,Uri uri) {
        String authority=uri.getAuthority();
        StringBuilder path=new StringBuilder(256);
        for (Uri current=uri; current!=null;) {
            try (Cursor cursor=resolver.query(current,a,null,null,null)) {
                if (cursor==null || !cursor.moveToFirst()) break;
                String name=cursor.getString(0), parent=cursor.getString(1);
                if (name!=null && !name.isEmpty()) path.insert(0,File.separatorChar).insert(1,name);
                current=parent==null ? null : c(authority,parent);
            } catch (Throwable unavailable) {
                break;
            }
        }
        return path.length()==0 ? File.separator : path.toString();
    }

    public static boolean c(Uri uri) { return uri!=null && c(uri.getAuthority()); }

    // The removed cloud-provider family no longer claims any authority.
    public static boolean c(String authority) { return false; }

    public static String d(ContentResolver resolver,Uri uri) {
        String authority=uri.getAuthority();
        String[] columns={"parent_id"};
        String root=null;
        for (Uri current=uri; current!=null;) {
            try (Cursor cursor=resolver.query(current,columns,null,null,null)) {
                if (cursor==null || !cursor.moveToFirst()) break;
                String parent=cursor.getString(0);
                if (parent==null) break;
                root=parent;
                current=c(authority,parent);
            } catch (Throwable unavailable) {
                break;
            }
        }
        return root;
    }

    private static final String AUTH="quickpic.authorization";

    public static String d(String uri,String token) {
        return Uri.parse(uri).buildUpon().appendQueryParameter(AUTH,token).build().toString();
    }

    public static boolean d(Uri uri) {
        List<String> segments=uri.getPathSegments();
        return segments.size()>=2 && "document".equals(segments.get(0));
    }

    public static String[] e(Uri uri) {
        String value=uri.toString(), token=uri.getQueryParameter(AUTH);
        if (token!=null) {
            String key=AUTH+"=";
            int start=value.lastIndexOf(key);
            int end=value.indexOf('&',start+key.length());
            if (start>0 && (value.charAt(start-1)=='?' || value.charAt(start-1)=='&')) start--;
            if (end==-1) end=value.length();
            value=value.replace(value.substring(start,end),"");
        }
        return new String[]{value,token};
    }
}
