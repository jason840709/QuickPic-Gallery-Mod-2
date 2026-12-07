package com.alensw.jni;

import android.content.ContentResolver;
import android.content.Context;
import android.content.UriPermission;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.system.OsConstants;
import android.webkit.MimeTypeMap;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Locale;

/** The platform-side adapter to native path planning and descriptor-relative file operations. */
public final class RustFileOps {
    private static final String DOCUMENTS="com.android.externalstorage.documents";
    private static volatile Context app;
    static { System.loadLibrary("rust_quickpic"); }
    private RustFileOps() {}
    public static void init(Context context) { app=context.getApplicationContext(); }

    private static native long nativeDelete(String path,boolean recursive);
    private static native boolean nativeOriginalTree(android.app.Dialog dialog,String path,String boundary,boolean inspect) throws IOException;
    static boolean originalTree(android.app.Dialog dialog,File file,String boundary,boolean inspect) throws IOException {
        return nativeOriginalTree(dialog,file.getAbsolutePath(),boundary,inspect);
    }
    static boolean rawDelete(File file) { return delete(file,false)>0; }

    private static native int nativeTransfer(String from,String to,boolean move);
    private static native String nativeDocument(String path,String primary,String tree,boolean allowTree);
    private static String primary() { return Environment.getExternalStorageDirectory().getAbsolutePath(); }

    private static boolean safePath(File file) throws IOException {
        return file!=null && file.getAbsolutePath().equals(file.getCanonicalPath());
    }
    static long delete(File file,boolean recursive) {
        if(file==null) return -OsConstants.EINVAL;
        String path=file.getAbsolutePath();
        if (path.equals("/") || path.equals("/storage") || path.equals("/mnt") ||
                path.equals("/mnt/media_rw") || path.equals("/storage/emulated") ||
                path.equals(primary()) || path.matches("/(?:storage|mnt/media_rw)/[^/]+"))
            return -OsConstants.EINVAL;
        return nativeDelete(path,recursive);
    }
    static boolean permission(long error) {
        return error==OsConstants.EACCES || error==OsConstants.EROFS || error==OsConstants.EPERM;
    }
    static Uri document(Context context,File file,boolean write,boolean allowTree) {
        if (context==null || file==null) return null;
        Uri best=null;
        int length=-1;
        try {
            if(!safePath(file)) return null;
            for(UriPermission grant:context.getContentResolver().getPersistedUriPermissions()) {
                Uri tree=grant.getUri();
                if ((write?!grant.isWritePermission():!grant.isReadPermission()) || tree==null
                        || !"content".equals(tree.getScheme()) || !DOCUMENTS.equals(tree.getAuthority())) continue;
                try {
                    String id=DocumentsContract.getTreeDocumentId(tree);
                    String planned=nativeDocument(file.getAbsolutePath(),primary(),id,allowTree);
                    if(planned!=null && id.length()>length) {
                        best=DocumentsContract.buildDocumentUriUsingTree(tree,planned);
                        length=id.length();
                    }
                } catch(RuntimeException ignored) { /* Non-tree permission. */ }
            }
        } catch(IOException | RuntimeException ignored) { return null; }
        return best;
    }
    static boolean isSecondaryPath(File file) {
        if(file==null) return false;
        String p=file.getAbsolutePath(), root=primary();
        if(p.equals(root)||p.startsWith(root+"/")) return false;
        return p.matches("/(?:storage|mnt/media_rw)/[a-zA-Z0-9][a-zA-Z0-9_-]*/.+")
                && !p.startsWith("/storage/emulated/") && !p.startsWith("/storage/self/");
    }
    static boolean deleteDocument(Context context,File file) {
        Uri document=document(context,file,true,false);
        try {
            return document!=null && DocumentsContract.deleteDocument(context.getContentResolver(),document);
        } catch(Exception error) { return false; }
    }

    /** Retained local-copy/move call sites use the same path and conflict policy. */
    public static boolean copy(File source,File destination) { return transfer(source,destination,false); }
    /** -1 for abstract provider objects that still use the existing resolver copy seam. */
    public static int copyLocal(String path,File destination) {
        return -1; // Original resolver/FD copy entry in the existing worker.
    }
    public static boolean move(File source,File destination) {
        return source!=null && destination!=null && nativeTransfer(source.getAbsolutePath(),destination.getAbsolutePath(),true)==0;
    }
    public static boolean rename(File source,String name) {
        if(source==null || name==null || name.isEmpty() || "/".equals(name) ||
                name.indexOf('/')>=0 || ".".equals(name) || "..".equals(name) || name.indexOf('\0')>=0)
            return false;
        return transfer(source,new File(source.getParentFile(),name),true);
    }
    private static boolean transfer(File source,File target,boolean moving) {
        if (source==null || target==null || source.equals(target)) return false;
        int error=nativeTransfer(source.getAbsolutePath(),target.getAbsolutePath(),moving);
        if(error==0) return true;
        Context context=app;
        if (context==null || Build.VERSION.SDK_INT<29 ||
                (!permission(error) && error!=OsConstants.EXDEV)) return false;
        try {
            if(!safePath(source) || !safePath(target) || target.exists()) return false;
            return transferDocument(context,source,target,moving);
        } catch(Exception failure) { return false; }
    }
    private static boolean transferDocument(Context context,File source,File target,boolean moving) throws IOException {
        ContentResolver resolver=context.getContentResolver();
        Uri sourceUri=document(context,source,moving,false);
        Uri targetDir=document(context,target.getParentFile(),true,true);
        Uri sourceDir=document(context,source.getParentFile(),moving,true);
        if (targetDir==null && !target.getParentFile().isDirectory()) return false;
        if (targetDir!=null && childExists(resolver,targetDir,target.getName())) return false;
        if (moving && sourceUri!=null && sourceDir!=null && targetDir!=null
                && sourceDir.equals(targetDir)) {
            return DocumentsContract.renameDocument(resolver,sourceUri,target.getName())!=null;
        }
        if (moving && sourceUri!=null && sourceDir!=null && targetDir!=null
                && source.getName().equals(target.getName()) && Build.VERSION.SDK_INT>=24
                && DocumentsContract.getTreeDocumentId(sourceDir).equals(DocumentsContract.getTreeDocumentId(targetDir))) {
            try {
                Uri moved=DocumentsContract.moveDocument(resolver,sourceUri,sourceDir,targetDir);
                if(moved!=null) return true;
            } catch(UnsupportedOperationException unsupported) { /* Stream below when available. */ }
        }
        if (source.isDirectory()) return false;

        Uri readUri=document(context,source,false,false);
        ParcelFileDescriptor input=readUri!=null ? resolver.openFileDescriptor(readUri,"r") :
                ParcelFileDescriptor.open(source,ParcelFileDescriptor.MODE_READ_ONLY);
        if(input==null) return false;
        Uri created=null;
        boolean localCreated=false, success=false;
        try (FileInputStream in=new ParcelFileDescriptor.AutoCloseInputStream(input)) {
            ParcelFileDescriptor output;
            if (targetDir!=null) {
                created=DocumentsContract.createDocument(resolver,targetDir,type(target),target.getName());
                if(created==null) return false;
                try (Cursor row=resolver.query(created,new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME},null,null,null)) {
                    if(row==null || !row.moveToFirst() || !target.getName().equals(row.getString(0))) return false;
                }
                output=resolver.openFileDescriptor(created,"w");
            } else {
                // Reserve a new file exclusively even if another task changed the destination.
                localCreated=target.createNewFile();
                if(!localCreated) return false;
                output=ParcelFileDescriptor.open(target,ParcelFileDescriptor.MODE_WRITE_ONLY);
            }
            if(output==null) return false;
            try (FileOutputStream out=new ParcelFileDescriptor.AutoCloseOutputStream(output)) {
                byte[] buffer=new byte[65536];
                for(int n;(n=in.read(buffer))!=-1;) out.write(buffer,0,n);
                out.getFD().sync();
            }
            if(moving && !(sourceUri!=null ? DocumentsContract.deleteDocument(resolver,sourceUri) : delete(source,false)>0))
                return false;
            success=true;
            return true;
        } finally {
            if(!success) {
                if(created!=null) try { DocumentsContract.deleteDocument(resolver,created); } catch(Exception ignored) {}
                if(localCreated) delete(target,false);
            }
        }
    }

    private static boolean childExists(ContentResolver resolver,Uri dir,String name) throws IOException {
        Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(dir,DocumentsContract.getDocumentId(dir));
        try(Cursor rows=resolver.query(children,new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME},null,null,null)) {
            if(rows==null) throw new IOException("Cannot read destination");
            while(rows.moveToNext()) if(name.equals(rows.getString(0))) return true;
            return false;
        }
    }
    private static String type(File file) {
        String n=file.getName();
        int dot=n.lastIndexOf('.');
        String type=dot>=0 ? MimeTypeMap.getSingleton().getMimeTypeFromExtension(n.substring(dot+1).toLowerCase(Locale.ROOT)) : null;
        return type==null?"application/octet-stream":type;
    }

    /** One parameterized delete per bounded group. Never request cleanup for a path still present. */
    static void cleanupFolders(Context context,Collection<String> folders) {
        ArrayList<String> args=new ArrayList<>();
        StringBuilder where=new StringBuilder();
        for(String path:folders) {
            File current=new File(path);
            try {
                android.system.Os.lstat(path);
                continue;
            } catch(android.system.ErrnoException e) { if(e.errno!=OsConstants.ENOENT) continue; }
            if(where.length()>0) where.append(" OR ");
            where.append("(_data = ? COLLATE BINARY OR (_data >= ? COLLATE BINARY AND _data < ? COLLATE BINARY))");
            args.add(current.getAbsolutePath()); args.add(path+"/"); args.add(path+"0");
            if(args.size()>=90) { cleanup(context,where,args); where.setLength(0); args.clear(); }
        }
        if(!args.isEmpty()) cleanup(context,where,args);
    }
    private static void cleanup(Context context,StringBuilder where,ArrayList<String> args) {
        context.getContentResolver().delete(MediaStore.Files.getContentUri("external"),where.toString(),args.toArray(new String[0]));
    }
}
