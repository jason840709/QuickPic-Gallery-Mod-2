package android.support.a.a;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

/** Resolves the existing action-bar up indicator used by the reader and picker. */
public final class k {
    private k() {}
    public static ImageView a(Activity activity,View home) {
        if(home==null) home=activity.findViewById(android.R.id.home);
        if(home!=null && home.getParent() instanceof ViewGroup) {
            ViewGroup group=(ViewGroup)home.getParent();
            if(group.getChildCount()==2) {
                View other=group.getChildAt(group.getChildAt(0).getId()==android.R.id.home?1:0);
                if(other instanceof ImageView) return (ImageView)other;
            }
        }
        int id=activity.getResources().getIdentifier("up","id","android");
        View indicator=activity.findViewById(id);
        return indicator instanceof ImageView?(ImageView)indicator:null;
    }
}
