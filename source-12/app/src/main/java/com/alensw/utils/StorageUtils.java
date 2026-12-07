package com.alensw.utils;

import android.content.Context;
import com.alensw.jni.StorageRoots;
import java.util.ArrayList;

/** Compatibility adapter for the old storage list descriptor. */
public class StorageUtils {
    public static class StorageInfo {
        public boolean isRemovable;
        public String name;
        public String path;

        public StorageInfo(String name, String path, boolean removable) {
            this.name = name;
            this.path = path;
            this.isRemovable = removable;
        }

        public String getDisplayName() { return isRemovable ? "SD Card" : "Internal Storage"; }
    }

    public static ArrayList<StorageInfo> getStorageList(Context context) {
        ArrayList<StorageInfo> result = new ArrayList<>();
        for (StorageRoots.Root root : StorageRoots.collect(context))
            result.add(new StorageInfo(null, root.directory.getAbsolutePath(), !root.primary));
        return result;
    }
}
