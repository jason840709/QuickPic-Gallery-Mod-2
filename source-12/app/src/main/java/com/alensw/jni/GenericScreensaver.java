package com.alensw.jni;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.Toast;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.concurrent.atomic.AtomicBoolean;

/** Generic backend only. Bigme and BOOX continue through the original ScreensaverFlow. */
final class GenericScreensaver {
    private static final AtomicBoolean BUSY=new AtomicBoolean();
    private static final String ALBUM="QuickPic-Screensaver";
    private GenericScreensaver() {}

    static void choose(Context context,String path) {
        if (Build.VERSION.SDK_INT<29) { ScreensaverFlow.choose(context,path,0); return; }
        int[] size=ScreensaverPreference.dimensions(context);
        new AlertDialog.Builder(context).setTitle("屏保裁切範圍")
            .setItems(new String[]{"預設範圍（置中裁切）","自訂範圍"},(dialog,which)->{
                if(which==0) save(context,path,size[0],size[1],null,null);
                else {
                    Intent intent=new Intent(context,ScreensaverCropActivity.class)
                            .putExtra("source",path).putExtra("backend",0)
                            .putExtra("width",size[0]).putExtra("height",size[1]);
                    if(!(context instanceof Activity)) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(intent);
                }
            }).setNegativeButton("取消",null).show();
    }

    static boolean save(Context context,String path,int width,int height,
            ScreensaverImage.Crop crop,Runnable done) {
        if (Build.VERSION.SDK_INT<29) return ScreensaverFlow.save(context,path,0,width,height,crop,done);
        if (!ScreensaverImage.validSize(width,height)) return false;
        Context app=context.getApplicationContext();
        if (!BUSY.compareAndSet(false,true)) {
            Toast.makeText(app,"正在處理圖片，請稍候",Toast.LENGTH_SHORT).show();
            return false;
        }
        Handler main=new Handler(Looper.getMainLooper());
        Toast progress=Toast.makeText(app,"正在處理圖片…",Toast.LENGTH_SHORT);
        progress.show();
        new Thread(()->{
            File staged=null;
            Uri published=null;
            String failure=null;
            try {
                File local=new File(app.getCacheDir(),"screensaver-stage");
                staged=ScreensaverImage.prepare(path,width,height,local,true,crop);
                ScreensaverPng.verify(staged,width,height,128L*1024*1024);
                clearOldMarker();
                published=publish(app.getContentResolver(),staged);
            } catch(Exception error) {
                Log.w("QuickPicScreensaver","Unable to publish generic PNG",error);
                failure="無法製作屏保圖片，請檢查圖片與儲存空間";
            } catch(OutOfMemoryError error) {
                failure="記憶體不足，請調小屏保圖片尺寸";
            } finally {
                if(staged!=null) staged.delete();
                Uri result=published;
                String message=failure;
                main.post(()->{
                    BUSY.set(false);
                    progress.cancel();
                    if(result!=null) ScreensaverOpener.open(context,result);
                    else if(message!=null) Toast.makeText(app,message,Toast.LENGTH_LONG).show();
                    if(done!=null) done.run();
                });
            }
        },"QuickPicGenericScreensaver").start();
        return true;
    }

    private static void clearOldMarker() throws IOException {
        File pictures=Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).getCanonicalFile();
        File album=new File(pictures,ALBUM);
        if(!album.equals(album.getCanonicalFile())) throw new IOException("Invalid album path");
        File marker=new File(album,".nomedia");
        if(marker.exists() && (!marker.equals(marker.getCanonicalFile()) || !marker.isFile() || !marker.delete()))
            throw new IOException("Unable to clear old .nomedia");
    }

    static Uri publish(ContentResolver resolver,File staged) throws IOException {
        Uri images=MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
        ContentValues row=new ContentValues();
        row.put(MediaStore.MediaColumns.DISPLAY_NAME,staged.getName());
        row.put(MediaStore.MediaColumns.MIME_TYPE,"image/png");
        row.put(MediaStore.MediaColumns.RELATIVE_PATH,Environment.DIRECTORY_PICTURES+"/"+ALBUM);
        row.put(MediaStore.MediaColumns.IS_PENDING,1);
        Uri uri=resolver.insert(images,row);
        if(uri==null) throw new IOException("MediaStore insert failed");
        boolean committed=false;
        try {
            try (FileInputStream in=new FileInputStream(staged);
                    OutputStream out=resolver.openOutputStream(uri,"w")) {
                if (out==null) throw new IOException("MediaStore output unavailable");
                byte[] buffer=new byte[65536];
                for (int n;(n=in.read(buffer))!=-1;) out.write(buffer,0,n);
            }
            row.clear();
            row.put(MediaStore.MediaColumns.IS_PENDING,0);
            if(resolver.update(uri,row,null,null)!=1) throw new IOException("MediaStore publish failed");
            committed=true;
            return uri;
        } finally {
            if(!committed) try { resolver.delete(uri,null,null); }
            catch(RuntimeException cleanup) { Log.w("QuickPicScreensaver","Pending row cleanup failed",cleanup); }
        }
    }
}
