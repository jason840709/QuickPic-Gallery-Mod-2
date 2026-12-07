package android.support.v4.widget;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Parcelable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;

/** The original main.xml two-child drawer on API 21+, with the retained controller contract. */
public class DrawerLayout extends ViewGroup {
    private static final int UNLOCKED=0, LOCKED_CLOSED=1, LOCKED_OPEN=2;
    private final int margin, edge, slop, minVelocity;
    private int scrim=0x99000000, leftLock, rightLock, insetTop, insetLeft, insetRight, insetBottom;
    private final Paint paint=new Paint();
    private Drawable statusBar;
    private View drawer,content;
    private d listener;
    private float offset, startOffset, x0, y0;
    private int pointer=-1;
    private boolean dragging, edgeDown, outside, first=true, open, disallowed;
    private VelocityTracker velocity;
    private ValueAnimator animator;

    public static class LayoutParams extends MarginLayoutParams {
        final int gravity;
        LayoutParams(Context c,AttributeSet attrs) {
            super(c,attrs);
            TypedArray a=c.obtainStyledAttributes(attrs,new int[]{android.R.attr.layout_gravity});
            gravity=a.getInt(0,0);
            a.recycle();
        }
        LayoutParams(ViewGroup.LayoutParams p) { super(p);gravity=p instanceof LayoutParams?((LayoutParams)p).gravity:0; }
        LayoutParams(int w,int h) { super(w,h);gravity=0; }
    }
    public DrawerLayout(Context context) { this(context,null); }
    public DrawerLayout(Context context,AttributeSet attrs) { this(context,attrs,0); }
    public DrawerLayout(Context context,AttributeSet attrs,int style) {
        super(context,attrs,style);
        float scale=getResources().getDisplayMetrics().density;
        margin=Math.round(64*scale);
        edge=Math.round(20*scale);
        slop=ViewConfiguration.get(context).getScaledTouchSlop();
        minVelocity=Math.round(400*scale);
        setDescendantFocusability(FOCUS_AFTER_DESCENDANTS);
        setFocusableInTouchMode(true);
        setMotionEventSplittingEnabled(false);
        if(getFitsSystemWindows()) {
            setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
            setOnApplyWindowInsetsListener((view,insets)->{
                insetTop=insets.getSystemWindowInsetTop();insetBottom=insets.getSystemWindowInsetBottom();
                insetLeft=insets.getSystemWindowInsetLeft();insetRight=insets.getSystemWindowInsetRight();
                requestLayout();
                return insets.consumeSystemWindowInsets();
            });
            TypedArray a=context.obtainStyledAttributes(new int[]{android.R.attr.statusBarColor});
            statusBar=a.getDrawable(0);a.recycle();
        }
        setWillNotDraw(statusBar==null);
    }
    private int side(int gravity) { return Gravity.getAbsoluteGravity(gravity,getLayoutDirection())&Gravity.HORIZONTAL_GRAVITY_MASK; }
    private int drawerSide() { return drawer==null?Gravity.LEFT:side(((LayoutParams)drawer.getLayoutParams()).gravity); }
    private boolean left() {return drawerSide()==Gravity.LEFT;}
    private int lock() {return left()?leftLock:rightLock;}
    private boolean matches(int gravity) { return drawer!=null && side(gravity)==drawerSide(); }
    private void findChildren() {
        for(int i=0;i<getChildCount();i++) {
            View child=getChildAt(i);
            if(((LayoutParams)child.getLayoutParams()).gravity==0) content=child; else drawer=child;
        }
    }
    @Override protected void onMeasure(int wSpec,int hSpec) {
        int w=MeasureSpec.getSize(wSpec),h=MeasureSpec.getSize(hSpec);
        setMeasuredDimension(w,h);
        findChildren();
        for(int i=0;i<getChildCount();i++) {
            View child=getChildAt(i);
            LayoutParams lp=(LayoutParams)child.getLayoutParams();
            if(child.getVisibility()==GONE) continue;
            int x=lp.leftMargin+lp.rightMargin+insetLeft+insetRight;
            int y=lp.topMargin+lp.bottomMargin+insetTop+insetBottom;
            if(child==drawer) {
                child.measure(getChildMeasureSpec(wSpec,x+margin,lp.width),getChildMeasureSpec(hSpec,y,lp.height));
            } else {
                child.measure(MeasureSpec.makeMeasureSpec(Math.max(0,w-x),MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(Math.max(0,h-y),MeasureSpec.EXACTLY));
            }
        }
    }
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b) {
        if(content!=null) {
            LayoutParams p=(LayoutParams)content.getLayoutParams();
            int x=p.leftMargin+insetLeft,y=p.topMargin+insetTop;
            content.layout(x,y,x+content.getMeasuredWidth(),y+content.getMeasuredHeight());
        }
        if(drawer!=null) {
            LayoutParams p=(LayoutParams)drawer.getLayoutParams();
            int x=drawerX(),y=p.topMargin+insetTop;
            drawer.layout(x,y,x+drawer.getMeasuredWidth(),y+drawer.getMeasuredHeight());
            drawer.setVisibility(offset==0?INVISIBLE:VISIBLE);
        }
        first=false;
    }
    private int drawerX() {
        int w=drawer.getMeasuredWidth(),x=(int)(w*offset);
        return left()? -w+x : getWidth()-x;
    }
    private void apply(float value) {
        float next=Math.min(1,Math.max(0,value));
        if(next==offset) return;
        offset=next;
        if(drawer!=null) {
            drawer.setVisibility(offset==0?INVISIBLE:VISIBLE);
            drawer.offsetLeftAndRight(drawerX()-drawer.getLeft());
            if(listener!=null) listener.a(drawer,offset);
        }
        invalidate();
    }
    private void state(int state) { if(listener!=null && drawer!=null) listener.a(drawer,true,state); }
    private void settled(boolean next) {
        boolean changed=open!=next;
        open=next;
        if(content!=null) content.setImportantForAccessibility(open?
                IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS:IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        if(changed && listener!=null && drawer!=null) {
            if(open) listener.a(drawer); else listener.b(drawer);
        }
        state(0);
    }
    private void stopAnimation() {
        if(animator!=null) {
            animator.removeAllListeners();
            animator.cancel();
            animator=null;
        }
    }
    private void slide(boolean show) {
        findChildren();
        if(drawer==null) return;
        float target=show?1:0;
        stopAnimation();
        if(first || !isLaidOut() || target==offset) {
            apply(target);settled(show);return;
        }
        state(2);
        animator=ValueAnimator.ofFloat(offset,target);
        animator.setDuration(Math.max(120,Math.round(360*Math.abs(target-offset))));
        animator.setInterpolator(input->{float v=input-1;return 1+v*v*v*v*v;});
        animator.addUpdateListener(a->apply((Float)a.getAnimatedValue()));
        animator.addListener(new AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(Animator finished) {
                animator=null;apply(target);settled(show);
            }
        });
        animator.start();
    }
    public void c(int gravity) { findChildren();if(matches(gravity) && lock()!=LOCKED_CLOSED) slide(true); }
    public void d(int gravity) { findChildren();if(matches(gravity) && lock()!=LOCKED_OPEN) slide(false); }
    public boolean e(int gravity) { return matches(gravity) && open; }
    public boolean f(int gravity) { return matches(gravity) && offset>0; }
    public void a(int mode,int gravity) {
        int side=side(gravity);
        if(side==Gravity.LEFT) leftLock=mode; else if(side==Gravity.RIGHT) rightLock=mode;
        findChildren();
        if(matches(gravity)) {
            if(mode==LOCKED_CLOSED) slide(false);
            else if(mode==LOCKED_OPEN) slide(true);
        }
    }
    public void setDrawerLockMode(int mode) { a(mode,Gravity.LEFT);a(mode,Gravity.RIGHT); }
    public void setDrawerListener(d callback) { listener=callback; }
    public void setScrimColor(int color) { scrim=color;invalidate(); }
    public void setStatusBarBackground(Drawable background) {
        statusBar=background;setWillNotDraw(background==null);invalidate();
    }
    public void setStatusBarBackground(int resource) {
        setStatusBarBackground(resource==0?null:getContext().getDrawable(resource));
    }
    public void setStatusBarBackgroundColor(int color) {
        setStatusBarBackground(new android.graphics.drawable.ColorDrawable(color));
    }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if(statusBar!=null && insetTop>0) {
            statusBar.setBounds(0,0,getWidth(),insetTop);statusBar.draw(canvas);
        }
    }
    @Override protected boolean drawChild(Canvas canvas,View child,long time) {
        if(child!=content || drawer==null || offset==0) return super.drawChild(canvas,child,time);
        int leftBound=0,rightBound=getWidth();
        Drawable background=drawer.getBackground();
        if(drawer.getHeight()>=getHeight() && background!=null && background.getOpacity()==PixelFormat.OPAQUE) {
            if(left()) leftBound=drawer.getRight(); else rightBound=drawer.getLeft();
        }
        int mark=canvas.save();
        canvas.clipRect(leftBound,0,rightBound,getHeight());
        boolean result=super.drawChild(canvas,child,time);
        canvas.restoreToCount(mark);
        paint.setColor((scrim&0xffffff)|(((int)((scrim>>>24)*offset))<<24));
        canvas.drawRect(leftBound,drawer.getTop(),rightBound,drawer.getBottom(),paint);
        return result;
    }

    private void begin(MotionEvent e) {
        endTracker();
        pointer=e.getPointerId(0);x0=e.getX();y0=e.getY();startOffset=offset;
        disallowed=false;dragging=false;
        edgeDown=left()? x0<edge : x0>getWidth()-edge;
        outside=offset>0 && (left()?x0>drawer.getRight():x0<drawer.getLeft());
        velocity=VelocityTracker.obtain();velocity.addMovement(e);
    }
    private void endTracker() { if(velocity!=null) {velocity.recycle();velocity=null;}pointer=-1; }
    private boolean canDrag(MotionEvent e) {
        int i=e.findPointerIndex(pointer);
        if(i<0 || lock()!=UNLOCKED || disallowed || (!edgeDown && offset==0)) return false;
        float dx=e.getX(i)-x0,dy=e.getY(i)-y0;
        return Math.abs(dx)>slop && Math.abs(dx)>Math.abs(dy)
                && (offset>0 || (left()?dx>0:dx<0));
    }
    private void startDrag() { stopAnimation();dragging=true;state(1); }
    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        if(drawer==null) return false;
        switch(e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:begin(e);return outside;
            case MotionEvent.ACTION_MOVE:
                if(canDrag(e)) {startDrag();return true;}
                return dragging||outside;
            case MotionEvent.ACTION_CANCEL:
            case MotionEvent.ACTION_UP:endTracker();break;
            default:break;
        }
        return false;
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        if(drawer==null) return false;
        if(e.getActionMasked()==MotionEvent.ACTION_DOWN && pointer<0) begin(e);
        if(velocity!=null) velocity.addMovement(e);
        int i=e.findPointerIndex(pointer);
        switch(e.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                if(!dragging && canDrag(e)) startDrag();
                if(dragging && i>=0)
                    apply(startOffset+(left()?1:-1)*(e.getX(i)-x0)/Math.max(1,drawer.getWidth()));
                break;
            case MotionEvent.ACTION_POINTER_UP:
                if(e.getPointerId(e.getActionIndex())==pointer) {
                    int next=e.getActionIndex()==0?1:0;
                    if(next<e.getPointerCount()) {
                        pointer=e.getPointerId(next);x0=e.getX(next);y0=e.getY(next);startOffset=offset;
                    }
                }
                break;
            case MotionEvent.ACTION_UP:
                if(dragging) {
                    float speed=0;
                    if(velocity!=null) {
                        velocity.computeCurrentVelocity(1000);
                        speed=velocity.getXVelocity(pointer)*(left()?1:-1);
                    }
                    slide(Math.abs(speed)>=minVelocity?speed>0:offset>.5f);
                } else if(outside && lock()!=LOCKED_OPEN && Math.abs(e.getX()-x0)<slop && Math.abs(e.getY()-y0)<slop)
                    slide(false);
                dragging=false;endTracker();
                break;
            case MotionEvent.ACTION_CANCEL:
                if(dragging) slide(open);
                dragging=false;endTracker();break;
            default:break;
        }
        return true;
    }
    @Override public void requestDisallowInterceptTouchEvent(boolean disallow) {
        super.requestDisallowInterceptTouchEvent(disallow);
        disallowed=disallow;
    }
    @Override protected void onDetachedFromWindow() {
        stopAnimation();endTracker();first=true;super.onDetachedFromWindow();
    }
    @Override protected Parcelable onSaveInstanceState() {
        Bundle state=new Bundle();
        state.putParcelable("super",super.onSaveInstanceState());
        state.putInt("left",leftLock);state.putInt("right",rightLock);
        return state;
    }
    @Override protected void onRestoreInstanceState(Parcelable saved) {
        if(!(saved instanceof Bundle)) {super.onRestoreInstanceState(saved);return;}
        Bundle state=(Bundle)saved;
        super.onRestoreInstanceState(state.getParcelable("super"));
        leftLock=state.getInt("left");rightLock=state.getInt("right");
        // The gallery's drawer is transient. A recreated task starts without a scrim.
        slide(false);
    }
    @Override public void requestLayout() { super.requestLayout(); }

    @Override protected boolean checkLayoutParams(ViewGroup.LayoutParams p) { return p instanceof LayoutParams; }
    @Override protected LayoutParams generateDefaultLayoutParams() { return new LayoutParams(-1,-1); }
    @Override public LayoutParams generateLayoutParams(AttributeSet attrs) { return new LayoutParams(getContext(),attrs); }
    @Override protected LayoutParams generateLayoutParams(ViewGroup.LayoutParams p) { return new LayoutParams(p); }
}
