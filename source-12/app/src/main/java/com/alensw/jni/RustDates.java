// SPDX-License-Identifier: MIT
package com.alensw.jni;

import android.content.Context;
import android.os.Build;
import android.util.AtomicFile;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.security.MessageDigest;

/** Synchronous date transactions. State, arrival/generation, cache and binary codec are Rust. */
public final class RustDates {
    private RustDates() { }
    private static final boolean ENABLED = false;
    private static final class Library {
        static final boolean AVAILABLE=load();
        private static boolean load() {
            try {System.loadLibrary("rust_quickpic");return nativeProtocol()==1;}
            catch(UnsatisfiedLinkError unavailable) {return false;}
        }
    }
    /** The pinned MediaDates wrappers choose before entering either complete implementation. */
    public static boolean ready() {return ENABLED&&Library.AVAILABLE;}
    public static void configure(Context context) {nativeConfigure(context);}
    public static long modified(File file) {return nativeModified(file);}
    public static long created(File file) {return nativeCreated(file);}
    public static boolean isNew(File file) {return nativeIsNew(file);}
    public static void observeDirectory(File directory,File[] entries) {nativeObserveDirectory(directory,entries);}
    private static native int nativeProtocol();
    private static native void nativeConfigure(Context context);
    private static native long nativeModified(File file);
    private static native long nativeCreated(File file);
    private static native boolean nativeIsNew(File file);
    private static native void nativeObserveDirectory(File directory,File[] entries);

    /** Platform operations only. This class performs no date/cache/arrival/journal decisions. */
    private static final class Platform {
        static File filesDir(Context context) {return context.getFilesDir();}
        static boolean ensureDirectory(File file) {return file.isDirectory()||file.mkdirs();}
        static int sdk() {return Build.VERSION.SDK_INT;}
        static long now() {return System.currentTimeMillis();}
        static File child(File parent,String name) {return new File(parent,name);}
        static MessageDigest newDigest() throws Exception {return MessageDigest.getInstance("SHA-256");}
        static byte[] digest(MessageDigest digest,String path) throws Exception {return digest.digest(path.getBytes("UTF-8"));}
        static String cacheFile(String root,String name) {return new File(new File(root),name).getPath();}
        static long birth(File file) throws IOException {return Api26.birth(file);}
        static FileInputStream open(String path) throws IOException {return new AtomicFile(new File(path)).openRead();}
        static Write prepare(String path) {return new Write(new AtomicFile(new File(path)));}
        static void start(Write output) throws IOException {output.stream=output.atomic.startWrite();}
        static int read(FileInputStream input,byte[] bytes,int length) throws IOException {return input.read(bytes,0,length);}
        static int available(FileInputStream input) throws IOException {return input.available();}
        static void closeRead(FileInputStream input) throws IOException {input.close();}
        static void write(Write output,byte[] bytes,int length) throws IOException {output.stream.write(bytes,0,length);}
        static void flush(Write output) throws IOException {output.stream.flush();}
        static void finish(Write output) {output.atomic.finishWrite(output.stream);output.stream=null;}
        static void fail(Write output) {output.atomic.failWrite(output.stream);output.stream=null;}
        // Raw abandoned streams have no Rust buffer flush/commit. Preserve any primary failure.
        static void abandon(Write output) throws IOException {if(output.stream!=null){output.stream.close();output.stream=null;}}
    }
    private static final class Write {
        final AtomicFile atomic;
        FileOutputStream stream;
        Write(AtomicFile atomic) {this.atomic=atomic;}
    }
    private static final class Api26 {
        static long birth(File file) throws IOException {
            return java.nio.file.Files.readAttributes(file.toPath(),java.nio.file.attribute.BasicFileAttributes.class).creationTime().toMillis();
        }
    }
}
