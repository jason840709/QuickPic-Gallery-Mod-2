package com.alensw.jni;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.DocumentsContract;

/** Probe the newly selected tree without leaving a placeholder image behind. */
public final class SafTree {
    private SafTree() {}
    public static void probe(Context context,Uri uri,int returnedFlags) {
        if(context==null || uri==null) return;
        try {
            ContentResolver resolver=context.getContentResolver();
            int mode=returnedFlags & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            // The result may omit the persistable flag. The resolver checks the actual grant.
            if (mode!=0) {
                try { resolver.takePersistableUriPermission(uri,mode); }
                catch (SecurityException unavailable) { /* Provider only issued a temporary grant. */ }
            }
            Uri parent=DocumentsContract.buildDocumentUriUsingTree(uri,DocumentsContract.getTreeDocumentId(uri));
            Uri created=DocumentsContract.createDocument(resolver,parent,"image/jpeg","!qpicfake.jpg");
            if(created!=null) DocumentsContract.deleteDocument(resolver,created);
        } catch(Exception ignored) { }
    }
}
