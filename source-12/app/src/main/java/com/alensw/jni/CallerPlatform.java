package com.alensw.jni;
import java.util.ArrayList;import com.alensw.a.d;
/** VM-only failure edges: keep Java check-cast/null dereference semantics. */
public final class CallerPlatform {
 public static Class<?> recordType(){return d.class;}
 public static int size(ArrayList<?> list){return list.size();}
 public static Object get(ArrayList<?> list,int index){return list.get(index);}
 public static String name(Object record){return ((d)record).b;}
 public static char kind(Object record){return ((d)record).c;}
 public static com.alensw.a.PictureRequest load(com.alensw.a.PictureLoader loader,android.net.Uri uri,char kind,int request,android.os.Handler handler){return loader.requestPicture(uri,kind,request,handler);}
}
