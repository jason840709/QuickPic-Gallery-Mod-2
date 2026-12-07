package com.alensw.jni;
import com.alensw.a.e;
import java.io.File;
import java.lang.reflect.*;
import java.util.Locale;

/** One scanner authority is chosen once per process, before its first public operation. */
public final class RustScannerEntry {
    private static final java.util.concurrent.atomic.AtomicLong nativeAttempts=new java.util.concurrent.atomic.AtomicLong();
    private static final java.util.concurrent.atomic.AtomicLong nativeCompleted=new java.util.concurrent.atomic.AtomicLong();
    private static final java.util.concurrent.atomic.AtomicLong nativeUnsupported=new java.util.concurrent.atomic.AtomicLong();
    private static final boolean BATCH = true;
    private static final java.util.concurrent.atomic.AtomicLong folderBatches =
            new java.util.concurrent.atomic.AtomicLong();
    private static final boolean ENABLED = true;
    private RustScannerEntry() {}
    private static final class Library {
        static final boolean AVAILABLE=load();
        private static boolean load(){
            try {System.loadLibrary("rust_quickpic");return true;}
            catch(UnsatisfiedLinkError missing){return false;}
        }
    }
    private static final class Selection {
        static final boolean NATIVE=ENABLED&&Library.AVAILABLE;
    }
    public static boolean ready(){return Selection.NATIVE;}
    public static void register(Object lock,Class<?> owner,int id,Method callback){register0(lock,owner,id,callback);}
    public static void initialize(Object lock,int id,String text){initialize0(lock,id,text);}
    public static void cancel(Object lock,int id,boolean value){cancel0(lock,id,value);}
    public static void destroy(Object lock,int id){destroy0(lock,id);}
    public static int scan(Object lock,int id,Object folder,int flags,boolean folders){
        nativeAttempts.incrementAndGet();
        int result=scan0(lock,id,folder,flags,folders);
        nativeCompleted.incrementAndGet();return result;
    }
    public static long[] stats(){return stats0();}
    private static String lower(String input){return input.toLowerCase(Locale.ROOT);}
    private static boolean direct(Method method){
        return Modifier.isPublic(method.getModifiers())&&Modifier.isPublic(method.getDeclaringClass().getModifiers());
    }
    private static boolean batchCallback(Method callback) {
        return BATCH && callback.getDeclaringClass() == e.class && callback.getName().equals("a");
    }
    private static boolean applyFolderBatch(e folder, char[] names, long[] rows) {
        if(folder.getClass()==e.class){
            try {folder.quickpicScanBatch(names,rows);folderBatches.incrementAndGet();return true;}
            catch(Throwable failure){return false;}
        }
        int offset = 0;
        for (int column = 0; column < rows.length; column += 4) {
            int length = (int)rows[column + 3];
            String name = new String(names, offset, length);
            offset += length;
            try {
                folder.a((char)rows[column], (int)rows[column + 1], rows[column + 2], name);
            } catch (Throwable failure) {
                // The original direct JNI callback also stops when the receiver throws.
                return false;
            }
        }
        folderBatches.incrementAndGet();
        return true;
    }
    private static void observeNames(File directory,String[] names){
        File[] entries=new File[names.length];
        for(int i=0;i<names.length;i++)entries[i]=new File(directory,names[i]);
        MediaDates.observeDirectory(directory,entries);
    }
    private static void observeListed(File directory,File[] entries){MediaDates.observeDirectory(directory,entries);}
    private static native void register0(Object lock,Class<?> owner,int id,Method method);
    private static native void initialize0(Object lock,int id,String text);
    private static native void cancel0(Object lock,int id,boolean value);
    private static native void destroy0(Object lock,int id);
    private static native int scan0(Object lock,int id,Object folder,int flags,boolean folders);
    private static native long[] stats0();
}
