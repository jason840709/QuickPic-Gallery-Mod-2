// SPDX-License-Identifier: MIT
package com.alensw.jni;

import android.content.Context;
import android.os.Build;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;

/** One atomic metadata import for the original storage-model constructor. */
public final class StorageVolumesCompat {
    private StorageVolumesCompat() { }

    public static boolean populate(Context context,ArrayList<String> paths,
                                   HashMap<String,String> uuids,HashMap<String,String> labels) {
        // API21-29 keep the original constructor path, without app-directory queries.
        // The pinned constructor supplies three fresh, exact JDK collections.
        if(Build.VERSION.SDK_INT<30||context==null||paths==null||uuids==null||labels==null)return false;
        if(paths.getClass()!=ArrayList.class||uuids.getClass()!=HashMap.class||labels.getClass()!=HashMap.class)return false;
        if(!paths.isEmpty()||!uuids.isEmpty()||!labels.isEmpty())return false;
        ArrayList<String> stagedPaths=new ArrayList<String>();
        HashMap<String,String> stagedUuids=new HashMap<String,String>(),stagedLabels=new HashMap<String,String>();
        try{
            StorageRoots.Snapshot snapshot=StorageRoots.strictSnapshot(context);
            if(!snapshot.complete||!snapshot.usable||snapshot.roots.isEmpty()||snapshot.roots.size()>StorageRoots.MAX_ROOTS)return false;
            HashSet<String> seen=new HashSet<String>();boolean primary=false;
            for(StorageRoots.Root root:snapshot.roots){
                if(root==null||root.directory==null)return false;
                String path=root.directory.getPath();
                if(!StorageRoots.absolutePath(path)||!seen.add(path))return false;
                stagedPaths.add(path);stagedUuids.put(path,root.uuid);stagedLabels.put(path,root.description);
                primary|=root.primary;
            }
            if(!primary)return false;
        }catch(RuntimeException unavailable){return false;}
        try{
            paths.addAll(stagedPaths);uuids.putAll(stagedUuids);labels.putAll(stagedLabels);
            return true;
        }catch(RuntimeException failure){
            paths.clear();uuids.clear();labels.clear();return false;
        }catch(OutOfMemoryError failure){
            paths.clear();uuids.clear();labels.clear();throw failure;
        }
    }
}
