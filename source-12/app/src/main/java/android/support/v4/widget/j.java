package android.support.v4.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.widget.EdgeEffect;

/** Bridges the existing grid methods to API 21's EdgeEffect. */
public final class j {
    private final EdgeEffect effect;
    public j(Context context) { effect=new EdgeEffect(context); }
    public void a(int velocity) { effect.onAbsorb(velocity); }
    public void a(int width,int height) { effect.setSize(width,height); }
    public boolean a() { return effect.isFinished(); }
    public boolean a(float delta) { return a(delta,.5f); }
    public boolean a(float delta,float displacement) { effect.onPull(delta,displacement);return true; }
    public boolean a(Canvas canvas) { return effect.draw(canvas); }
    public boolean b() { effect.onRelease();return effect.isFinished(); }
}
