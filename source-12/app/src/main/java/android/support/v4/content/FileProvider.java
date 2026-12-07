package android.support.v4.content;

import android.content.Context;
import android.net.Uri;
import com.alensw.jni.GrantFileProvider;
import java.io.File;

/** Kept only as a manifest compatibility name. Policy is implemented in GrantFileProvider. */
public final class FileProvider extends GrantFileProvider {
    @Override protected String suffix() { return ".provider"; }
    public static Uri getUriForFile(Context context,String authority,File file) {
        if (!authority(context,".provider").equals(authority))
            throw new IllegalArgumentException("Invalid authority");
        return uri(context,".provider",file);
    }
}
