package com.alensw.ui.view;

import android.app.ActionBar;
import android.app.Activity;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Build;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.FrameLayout;
import com.alensw.jni.PlatformCompat;
import com.alensw.ui.activity.ao;
import com.alensw.ui.activity.ba;
import io.quickpic.eink.R;

/** Applies the host window insets and draws the legacy translucent system bars. */
public class ContainerLayout extends FrameLayout {
    /** Legacy name used by the retained Activity implementations. */
    public static final boolean b = Build.VERSION.SDK_INT == 19;

    private u insetsListener;
    private boolean drawLegacyBars;
    private final int navigationBarColor;
    private final int statusBarColor;
    private final int navigationBarSize;
    private final int statusBarHeight;
    private final Rect lastInsets = new Rect();
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public ContainerLayout(Context context) {
        this(context, null);
    }

    public ContainerLayout(Context context, AttributeSet attributes) {
        super(context, attributes);
        if (!b) {
            navigationBarColor = statusBarColor = navigationBarSize = statusBarHeight = 0;
            return;
        }
        Resources resources = context.getResources();
        Resources.Theme theme = context.getTheme();
        TypedValue value = new TypedValue();
        theme.resolveAttribute(R.attr.colorNavigateBar, value, true);
        navigationBarColor = resources.getColor(value.resourceId);
        theme.resolveAttribute(R.attr.colorStatusBar, value, true);
        int normalStatusColor = resources.getColor(value.resourceId);
        if (context instanceof ao) {
            ao host = (ao) context;
            statusBarColor = host.T == -3 || host.T == -2 ? host.V : normalStatusColor;
        } else if (context instanceof ba) {
            ba host = (ba) context;
            statusBarColor = host.a == -3 || host.a == -2 ? host.b : normalStatusColor;
        } else {
            statusBarColor = normalStatusColor;
        }
        statusBarHeight = systemDimension(resources, "status_bar_height");
        navigationBarSize = systemDimension(resources, "navigation_bar_size");
        drawLegacyBars = (getSystemUiVisibility() & View.SYSTEM_UI_FLAG_FULLSCREEN) == 0;
    }

    private static int systemDimension(Resources resources, String name) {
        int identifier = resources.getIdentifier(name, "dimen", "android");
        return identifier == 0 ? 0 : resources.getDimensionPixelSize(identifier);
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        if (!b || !drawLegacyBars || !(getContext() instanceof Activity)) {
            return;
        }
        Activity host = (Activity) getContext();
        int flags = host.getWindow().getAttributes().flags;
        boolean translucentStatus = (flags & WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS) != 0;
        boolean translucentNavigation = (flags & WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION) != 0;
        if (!translucentStatus && !translucentNavigation) {
            return;
        }

        boolean navigationAtRight = lastInsets.right > 0;
        ActionBar actionBar = host.getActionBar();
        int actionBarHeight = actionBar == null ? 0 : actionBar.getHeight();
        int width = getWidth() - (navigationAtRight ? navigationBarSize : 0);
        if (translucentStatus) {
            int height = statusBarHeight != 0 && lastInsets.top > actionBarHeight
                    ? statusBarHeight : lastInsets.top - actionBarHeight;
            if (height > 0) {
                barPaint.setColor(statusBarColor);
                canvas.drawRect(0, 0, width, height, barPaint);
            }
        }
        if (!translucentNavigation || navigationAtRight) {
            return;
        }
        if (host instanceof ao) {
            actionBarHeight = ((ao) host).k();
        } else if (!ao.e(host)) {
            actionBarHeight = 0;
        }
        int height = navigationBarSize != 0 ? navigationBarSize : lastInsets.bottom - actionBarHeight;
        if (height > 0) {
            barPaint.setColor(navigationBarColor);
            int bottom = getHeight();
            canvas.drawRect(0, bottom - height, width, bottom, barPaint);
        }
    }

    @Override
    protected boolean fitSystemWindows(Rect insets) {
        lastInsets.set(insets);
        if (insetsListener != null) {
            insetsListener.a(insets);
        }
        return super.fitSystemWindows(insets);
    }

    @Override
    public WindowInsets onApplyWindowInsets(WindowInsets insets) {
        if (Build.VERSION.SDK_INT < 35) {
            return super.onApplyWindowInsets(insets);
        }
        fitSystemWindows(PlatformCompat.systemInsets(insets));
        return insets;
    }

    @Override
    public void onWindowSystemUiVisibilityChanged(int visibility) {
        super.onWindowSystemUiVisibilityChanged(visibility);
        boolean shouldDraw = b && (visibility & View.SYSTEM_UI_FLAG_FULLSCREEN) == 0;
        if (drawLegacyBars != shouldDraw) {
            drawLegacyBars = shouldDraw;
            invalidate();
        }
    }

    public void setOnInsetsListener(u listener) {
        insetsListener = listener;
    }
}
