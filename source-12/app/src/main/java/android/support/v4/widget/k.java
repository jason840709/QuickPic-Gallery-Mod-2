package android.support.v4.widget;

import android.content.Context;
import android.widget.OverScroller;

/** Direct framework calls, retaining the original grid/viewer scroll contract. */
public final class k {
    private final OverScroller scroller;
    public k(Context context) { scroller=new OverScroller(context); }
    public void a(int x,int y,int vx,int vy,int minX,int maxX,int minY,int maxY,int overX,int overY) {
        scroller.fling(x,y,vx,vy,minX,maxX,minY,maxY,overX,overY);
    }
    public void a(boolean stop) { scroller.forceFinished(stop); }
    public boolean a() { return true; }
    public boolean a(int x,int y,int minX,int maxX,int minY,int maxY) { return scroller.springBack(x,y,minX,maxX,minY,maxY); }
    public boolean b() { return scroller.computeScrollOffset(); }
    public int c() { return scroller.getCurrX(); }
    public int d() { return scroller.getCurrY(); }
    public float e() { return scroller.getCurrVelocity(); }
    public boolean f() { return scroller.isFinished(); }
    public void g() { scroller.abortAnimation(); }
}
