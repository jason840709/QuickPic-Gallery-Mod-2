// SPDX-License-Identifier: MIT
package com.alensw.jni;
import android.content.Context;
import android.os.Build;
import android.os.Environment;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.HashSet;
import java.util.Set;

/** Bounded volume metadata only: no filesystem enumeration, canonicalization or media reads. */
public final class StorageRoots {
    public static final int MAX_ROOTS = 16;
    private StorageRoots() { }
    public static final class Root {
        public final File directory;
        public final String description;
        public final boolean primary;
        public final String uuid;
        Root(File d, String label, boolean p) { this(d,label,p,null); }
        Root(File d, String label, boolean p, String id) { directory=d;description=label;primary=p;uuid=id; }
    }
    public static boolean absolutePath(String path) {
        return path != null && path.startsWith("/") && path.indexOf('\0') < 0;
    }
    /** Reverse only this app's public Android/data/<package>/files suffix. */
    static File fromAppFiles(File files, String packageName) {
        if (files==null || !absolutePath(files.getPath()) || !"files".equals(files.getName())) return null;
        File app=files.getParentFile(),data=app==null?null:app.getParentFile();
        File android=data==null?null:data.getParentFile();
        if(app==null||!packageName.equals(app.getName())||data==null||!"data".equals(data.getName())
                ||android==null||!"Android".equals(android.getName()))return null;
        File root=android.getParentFile();
        return root!=null&&absolutePath(root.getPath())?root:null;
    }
    private static void add(LinkedHashMap<String,Root> roots,File path,String description,boolean primary) {
        if(path==null||!absolutePath(path.getPath())||roots.size()>=MAX_ROOTS)return;
        String key=path.getAbsolutePath();
        if(!roots.containsKey(key))roots.put(key,new Root(path,description==null?"Storage":description,primary));
    }
    public static ArrayList<Root> collect(Context context) {
        LinkedHashMap<String,Root> roots=new LinkedHashMap<String,Root>();
        File primary=null;
        try{primary=Environment.getExternalStorageDirectory();}catch(RuntimeException unavailable){}
        ArrayList<File> fallback=new ArrayList<File>();
        try{
            File[] appFiles=context.getExternalFilesDirs(null);
            if(appFiles!=null)for(int i=0;i<appFiles.length&&i<64;i++)fallback.add(fromAppFiles(appFiles[i],context.getPackageName()));
        }catch(RuntimeException unavailable){}
        Set<String> unavailable=new HashSet<String>();
        if(Build.VERSION.SDK_INT>=24)Api24.collect(context,roots,primary,fallback,unavailable);
        boolean hasPrimary=false;
        for(Root root:roots.values())hasPrimary|=root.primary;
        if(!hasPrimary){
            File value=primary!=null?primary:(fallback.isEmpty()?null:fallback.get(0));
            if(value!=null&&!unavailable.contains(value.getAbsolutePath())){
                if(roots.size()>=MAX_ROOTS){String last=null;for(String key:roots.keySet())last=key;if(last!=null)roots.remove(last);}
                add(roots,value,"Primary storage",true);
            }
        }
        for(int i=0;i<fallback.size();i++){
            // The first external-files directory is the primary volume, even if aliased.
            if(i==0)continue;
            File value=fallback.get(i);if(value!=null&&!unavailable.contains(value.getAbsolutePath()))add(roots,value,value.getName(),false);
        }
        ArrayList<Root> result=new ArrayList<Root>();
        for(Root root:roots.values())if(root.primary)result.add(root);
        for(Root root:roots.values())if(!root.primary)result.add(root);
        return result;
    }
    private static final class Api24 {
        static void collect(Context context,LinkedHashMap<String,Root> roots,File primary,List<File> fallback,Set<String> blocked) {
            try{
                StorageManager manager=(StorageManager)context.getSystemService(Context.STORAGE_SERVICE);
                if(manager==null)return;
                List<StorageVolume> volumes=manager.getStorageVolumes();
                if(volumes==null)return;
                int count=0;
                for(StorageVolume volume:volumes){
                    if(++count>64)break;
                    if(volume==null)continue;
                    try{
                        String state=volume.getState();
                        if(!Environment.MEDIA_MOUNTED.equals(state)&&!Environment.MEDIA_MOUNTED_READ_ONLY.equals(state)){
                            String uuid=volume.getUuid();
                            for(int i=0;i<fallback.size();i++){File candidate=fallback.get(i);if(candidate!=null&&((i==0&&volume.isPrimary())||(uuid!=null&&uuid.equalsIgnoreCase(candidate.getName()))))blocked.add(candidate.getAbsolutePath());}
                            if(volume.isPrimary()&&primary!=null)blocked.add(primary.getAbsolutePath());
                            continue;
                        }
                        File directory=Build.VERSION.SDK_INT>=30?Api30.directory(volume):null;
                        if(directory==null){
                            if(volume.isPrimary())directory=primary!=null?primary:(fallback.isEmpty()?null:fallback.get(0));
                            else{
                                String uuid=volume.getUuid();
                                if(uuid!=null)for(File candidate:fallback)if(candidate!=null&&uuid.equalsIgnoreCase(candidate.getName())){directory=candidate;break;}
                            }
                        }
                        add(roots,directory,volume.getDescription(context),volume.isPrimary());
                    }catch(RuntimeException unavailable){}
                }
            }catch(RuntimeException unavailable){}
        }
    }
    private static final class Api30 {
        static File directory(StorageVolume volume){return volume.getDirectory();}
    }
    /** Strict app-model snapshot, separate from the picker's tolerant collect(). */
    public static final class Snapshot {
        public final boolean complete, usable;
        public final String reason;
        public final List<Root> roots;
        public final List<String> skipped;
        private Snapshot(boolean complete,boolean usable,String reason,List<Root> roots,List<String> skipped) {
            this.complete=complete;this.usable=usable;this.reason=reason;
            this.roots=java.util.Collections.unmodifiableList(new ArrayList<Root>(roots));
            this.skipped=java.util.Collections.unmodifiableList(new ArrayList<String>(skipped));
        }
    }
    private static Snapshot strictFailure(String reason,List<String> skipped) {
        return new Snapshot(false,false,reason,java.util.Collections.<Root>emptyList(),skipped);
    }
    public static Snapshot strictSnapshot(Context context) {
        ArrayList<String> skipped=new ArrayList<String>();
        if(Build.VERSION.SDK_INT<24)return strictFailure("api_below_24",skipped);
        if(context==null)return strictFailure("null_context",skipped);
        try{return StrictApi24.collect(context,skipped);}
        catch(RuntimeException unavailable){return strictFailure("public_metadata_failure",skipped);}
    }
    private static final class StrictApi24 {
        static Snapshot collect(Context context,ArrayList<String> skipped) {
            StorageManager manager=(StorageManager)context.getSystemService(Context.STORAGE_SERVICE);
            if(manager==null)return strictFailure("missing_storage_service",skipped);
            List<StorageVolume> volumes=manager.getStorageVolumes();
            if(volumes==null)return strictFailure("null_volume_list",skipped);
            LinkedHashMap<String,Root> roots=new LinkedHashMap<String,Root>();
            ArrayList<File> fallback=null;
            boolean hasPrimary=false;int count=0;
            for(StorageVolume volume:volumes){
                if(++count>64)return strictFailure("volume_limit",skipped);
                if(volume==null)return strictFailure("null_volume",skipped);
                String state=volume.getState();
                if(state==null)return strictFailure("null_volume_state",skipped);
                if(!Environment.MEDIA_MOUNTED.equals(state)&&!Environment.MEDIA_MOUNTED_READ_ONLY.equals(state)){
                    skipped.add("volume_"+count+":not_mounted:"+state);
                    continue;
                }
                boolean primary=volume.isPrimary();
                String uuid=volume.getUuid(),description=volume.getDescription(context);
                File directory=null;
                if(Build.VERSION.SDK_INT>=30){
                    directory=Api30.directory(volume);
                    if(directory==null||!absolutePath(directory.getPath()))return strictFailure("mounted_volume_without_directory",skipped);
                }
                if(primary){
                    // e.b and existing preferences use exactly Environment's path.
                    directory=Environment.getExternalStorageDirectory();
                    if(directory==null||!absolutePath(directory.getPath()))return strictFailure("invalid_primary_path",skipped);
                }else if(Build.VERSION.SDK_INT<30){
                    if(uuid==null)return strictFailure("unmapped_mounted_volume",skipped);
                    if(fallback==null){
                        fallback=new ArrayList<File>();
                        File[] files=context.getExternalFilesDirs(null);
                        if(files==null||files.length>64)return strictFailure("unavailable_app_files_snapshot",skipped);
                        String packageName=context.getPackageName();
                        if(packageName==null)return strictFailure("missing_package_name",skipped);
                        for(File file:files)fallback.add(fromAppFiles(file,packageName));
                    }
                    for(int i=1;i<fallback.size();i++){
                        File candidate=fallback.get(i);
                        if(candidate!=null&&uuid.equalsIgnoreCase(candidate.getName())){
                            if(directory!=null&&!directory.getPath().equals(candidate.getPath()))return strictFailure("ambiguous_volume_path",skipped);
                            directory=candidate;
                        }
                    }
                    if(directory==null)return strictFailure("unmapped_mounted_volume",skipped);
                }
                String path=directory.getPath();
                Root prior=roots.get(path);
                if(prior!=null){
                    if(prior.primary!=primary||!java.util.Objects.equals(prior.uuid,uuid)
                            ||!java.util.Objects.equals(prior.description,description))return strictFailure("conflicting_duplicate_volume",skipped);
                    skipped.add("volume_"+count+":duplicate");continue;
                }
                if(roots.size()>=MAX_ROOTS)return strictFailure("root_limit",skipped);
                if(primary&&hasPrimary)return strictFailure("multiple_primary_volumes",skipped);
                roots.put(path,new Root(directory,description,primary,uuid));hasPrimary|=primary;
            }
            boolean usable=hasPrimary&&!roots.isEmpty();
            return new Snapshot(true,usable,usable?"complete":"no_mounted_primary",new ArrayList<Root>(roots.values()),skipped);
        }
    }

}
