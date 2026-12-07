package android.support.a.a;

import android.app.ActionBar;
import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.support.v4.widget.DrawerLayout;
import android.support.v4.widget.d;

/** Framework ActionBar adapter. The legacy method names are a retained DEX contract. */
public class a implements d {
    private final Activity activity;
    private final DrawerLayout drawer;
    private final m indicator,back;
    private final int openDescription,closeDescription;
    private boolean enabled=true;

    public a(Activity activity,DrawerLayout drawer,Object style,int openDescription,int closeDescription) {
        this.activity=activity;this.drawer=drawer;
        this.openDescription=openDescription;this.closeDescription=closeDescription;
        indicator=arrow(activity);
        if(style instanceof Integer) indicator.a((Integer)style);
        back=arrow(activity);
        back.a(indicator.b());
        progress(back,1f);
    }
    private static m arrow(final Activity activity) {
        ActionBar bar=activity.getActionBar();
        Context themed=bar==null?activity:bar.getThemedContext();
        return new m(themed) {
            @Override protected boolean a() {
                return activity.getWindow().getDecorView().getLayoutDirection()==View.LAYOUT_DIRECTION_RTL;
            }
        };
    }
    private static void progress(m image,float fraction) {
        if(fraction==1) image.a(true);
        else if(fraction==0) image.a(false);
        image.b(fraction);
    }
    private static void set(Activity activity,m drawable,int description) {
        ActionBar bar=activity.getActionBar();
        if(bar!=null) {
            bar.setHomeAsUpIndicator(drawable);
            bar.setHomeActionContentDescription(description);
        }
    }
    public static m a(Activity activity,int color) {
        m image=arrow(activity);
        image.a(color);progress(image,1);
        set(activity,image,0);
        return image;
    }
    public void a() {
        boolean open=drawer.e(Gravity.START);
        progress(indicator,open?1:0);
        if(enabled) set(activity,indicator,open?closeDescription:openDescription);
    }
    public void a(float fraction) { progress(enabled?indicator:back,Math.min(1,Math.max(0,fraction))); }
    public void a(Configuration config) { a(); }
    public void a(boolean enabled) {
        if(this.enabled==enabled) return;
        this.enabled=enabled;
        if(enabled) a(); else set(activity,back,0);
    }
    public boolean b() { return enabled; }
    public boolean a(MenuItem item) {
        if(!enabled || item==null || item.getItemId()!=android.R.id.home) return false;
        if(drawer.f(Gravity.START)) drawer.d(Gravity.START); else drawer.c(Gravity.START);
        return true;
    }
    @Override public void a(View child,float fraction) { progress(indicator,fraction); }
    @Override public void a(View child) { a(); }
    @Override public void b(View child) { a(); }
    @Override public void a(View child,boolean isDrawer,int state) { }
}
