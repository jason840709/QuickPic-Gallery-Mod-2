package com.alensw.ui.activity;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.app.ActionBar;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.AssetManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.shapes.Shape;
import android.os.Build;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.ActionMode;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.Window;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import com.alensw.ui.view.TitleBar;
import com.alensw.ui.view.TitleView;
import io.github.jason840709.quickpic.PlayerActivity;
import io.github.jason840709.quickpic.QuickApp;
import java.lang.reflect.Field;

@SuppressLint({"Registered"})
public class ao extends Activity {
    public static final boolean F;
    public static final boolean G;
    public static final boolean H;
    private static int actionBarSize;
    private static int menuIconSize;
    protected View I;
    protected ActionBar J;
    protected TitleBar K;
    protected ViewGroup L;
    protected boolean M;
    protected boolean N;
    protected int O;
    protected int P;
    public boolean Q;
    public boolean R;
    public long S;
    private View bottomInset;
    private boolean menuInvalidated;
    private ActionMode actionMode;
    private TitleView selectionTitle;
    private TitleBar selectionTitleBar;
    private TitleBar regularTitleBar;
    public int T = 0;
    public int U = -16777216;
    public int V = -12303292;
    public int W = -12303292;
    public int X = -7829368;
    public int Y = -1;
    public final View.OnClickListener Z = new ap(this);
    protected final Runnable aa = new az(this);
    private int windowBackgroundColor = -1;
    private ColorDrawable windowBackground = new ColorDrawable(windowBackgroundColor);

    static {
        F = Build.VERSION.SDK_INT >= 11;
        G = Build.VERSION.SDK_INT >= 11;
        H = Build.VERSION.SDK_INT >= 16;
    }

    // Members referenced by retained DEX callers keep their original names.
    @TargetApi(11)
    public static int a(Context context) {
        if (actionBarSize == 0) {
            Resources resources = context.getResources();
            if (F) {
                TypedValue typedValue = new TypedValue();
                context.getTheme().resolveAttribute(android.R.attr.actionBarSize, typedValue, true);
                actionBarSize = (int) typedValue.getDimension(resources.getDisplayMetrics());
            } else {
                actionBarSize = resources.getDimensionPixelSize(io.quickpic.eink.R.dimen.button_height);
            }
        }
        return actionBarSize;
    }

    public static void a(Activity activity, int i2) {
        ImageView imageViewA;
        if (F && Build.VERSION.SDK_INT < 21) {
            View viewFindViewById = activity.findViewById(android.R.id.home);
            if (viewFindViewById != null) {
                ViewGroup.LayoutParams layoutParams = viewFindViewById.getLayoutParams();
                layoutParams.width = 0;
                if (layoutParams instanceof ViewGroup.MarginLayoutParams) {
                    ViewGroup.MarginLayoutParams marginLayoutParams = (ViewGroup.MarginLayoutParams) layoutParams;
                    marginLayoutParams.rightMargin = 0;
                    marginLayoutParams.leftMargin = 0;
                }
                viewFindViewById.setLayoutParams(layoutParams);
                viewFindViewById.setVisibility(8);
            }
            imageViewA = android.support.a.a.k.a(activity, viewFindViewById);
            android.support.a.a.a.a(activity, i2);
        } else if (Build.VERSION.SDK_INT >= 21) {
            int identifier = activity.getResources().getIdentifier("up", "id", "android");
            View imageViewFindViewById = identifier != 0 ? activity.findViewById(identifier) : null;
            imageViewA = imageViewFindViewById instanceof ImageView ? (ImageView) imageViewFindViewById : null;
            if (QuickApp.e && imageViewFindViewById != null) {
                ViewParent parent = imageViewFindViewById.getParent();
                while (true) {
                    if (parent == null) {
                        break;
                    }
                    View view = (View) parent;
                    if ((view instanceof LinearLayout) && view.getId() == -1) {
                        view.setOnClickListener(new ar(activity));
                        break;
                    }
                    parent = parent.getParent();
                }
            }
        } else {
            imageViewA = null;
        }
        if (imageViewA != null) {
            ViewGroup.LayoutParams layoutParams2 = imageViewA.getLayoutParams();
            layoutParams2.width = activity.getResources().getDimensionPixelSize(io.quickpic.eink.R.dimen.home_width);
            layoutParams2.height = -1;
            if (layoutParams2 instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams marginLayoutParams2 = (ViewGroup.MarginLayoutParams) layoutParams2;
                marginLayoutParams2.rightMargin = 0;
                marginLayoutParams2.leftMargin = 0;
            }
            imageViewA.setLayoutParams(layoutParams2);
            imageViewA.setPadding(0, 0, 0, 0);
            imageViewA.setScaleType(ImageView.ScaleType.CENTER);
        }
    }

    public static void a(View view, int i2) {
        if (view instanceof ImageView) {
            Resources resources = view.getResources();
            ImageView imageView = (ImageView) view;
            imageView.setImageDrawable(com.b.a.b.a(resources, io.quickpic.eink.R.raw.ic_menu_overflow, i2, resources.getDimensionPixelSize(io.quickpic.eink.R.dimen.overflow_size)));
            imageView.setScaleType(ImageView.ScaleType.CENTER);
        }
    }

    public static void a(ImageView imageView, Shape shape) {
        a(imageView, shape, -1426063361);
    }

    public static void a(ImageView imageView, Shape shape, int i2) {
        ViewGroup.LayoutParams layoutParams = imageView.getLayoutParams();
        int iMin = Math.min((Math.max(imageView.getWidth(), layoutParams.width) - imageView.getPaddingLeft()) - imageView.getPaddingRight(), (Math.max(imageView.getHeight(), layoutParams.height) - imageView.getPaddingTop()) - imageView.getPaddingBottom());
        imageView.setImageDrawable(com.alensw.ui.d.d.a(shape, iMin, iMin, i2));
    }

    public static int b(Context context) {
        if (menuIconSize == 0) {
            menuIconSize = context.getResources().getDimensionPixelSize(io.quickpic.eink.R.dimen.menu_icon_size);
        }
        return Math.max((a(context) * 2) / 3, menuIconSize);
    }

    public static int b(Context context, int i2) {
        TypedValue typedValue = new TypedValue();
        context.getTheme().resolveAttribute(i2, typedValue, true);
        return context.getResources().getColor(typedValue.resourceId);
    }

    public static View b(ViewGroup viewGroup) {
        View viewB;
        for (int childCount = viewGroup.getChildCount() - 1; childCount >= 0; childCount--) {
            View childAt = viewGroup.getChildAt(childCount);
            if ((childAt instanceof ViewGroup) && (viewB = b((ViewGroup) childAt)) != null) {
                return viewB;
            }
            if (childAt.getVisibility() != 8 && childAt.getClass().getName().contains("OverflowMenuButton")) {
                return childAt;
            }
        }
        return null;
    }

    public static int c(Context context) throws Resources.NotFoundException {
        if (Build.VERSION.SDK_INT < 11) {
            return android.R.style.TextAppearance_Medium;
        }
        int[] iArr = {android.R.attr.actionBarStyle};
        TypedArray typedArrayObtainStyledAttributes = context.obtainStyledAttributes(iArr);
        int resourceId = typedArrayObtainStyledAttributes.getResourceId(0, 0);
        typedArrayObtainStyledAttributes.recycle();
        iArr[0] = context.getResources().getIdentifier("titleTextStyle", "attr", "android");
        TypedArray typedArrayObtainStyledAttributes2 = context.obtainStyledAttributes(resourceId, iArr);
        int resourceId2 = typedArrayObtainStyledAttributes2.getResourceId(0, 0);
        typedArrayObtainStyledAttributes2.recycle();
        return resourceId2;
    }

    public static int d(Context context) {
        if (context instanceof ao) {
            int i2 = ((ao) context).V;
            int iRed = Color.red(i2);
            int iGreen = Color.green(i2);
            int iBlue = Color.blue(i2);
            if (iRed != iGreen || iGreen != iBlue) {
                return i2;
            }
        }
        return context.getResources().getColor(io.quickpic.eink.R.color.accent_theme_light);
    }

    public static boolean e(Context context) {
        Resources resources = context.getResources();
        int identifier = resources.getIdentifier("split_action_bar_is_narrow", "bool", "android");
        return identifier != 0 && resources.getBoolean(identifier);
    }

    public static int h(int i2) {
        switch (i2) {
            case -3:
                return io.quickpic.eink.R.style.Theme_DarkColor;
            case -2:
                return io.quickpic.eink.R.style.Theme_LightColor;
            case -1:
                return io.quickpic.eink.R.style.Theme_Player;
            case 0:
            default:
                return io.quickpic.eink.R.style.Theme_Translucid;
            case 1:
                return io.quickpic.eink.R.style.Theme_Blue;
            case 2:
                return io.quickpic.eink.R.style.Theme_Dark;
            case 3:
                return io.quickpic.eink.R.style.Theme_Black;
        }
    }

    public void a(Rect rect, Rect rect2) {
        boolean zM = m();
        rect2.set(rect);
        if (Build.VERSION.SDK_INT < 19) {
            int iJ = j();
            if (iJ > 0 && rect2.top < iJ) {
                rect2.top = iJ + rect2.top;
            }
            int iK = k();
            if (zM && iK > 0 && rect2.bottom < iK) {
                rect2.bottom = iK + rect2.bottom;
            }
        }
        if (QuickApp.j == 3 && !zM) {
            rect2.bottom = 0;
        }
        if (bottomInset != null) {
            bottomInset.getLayoutParams().height = rect2.bottom;
        }
    }

    public void a(Menu menu, int i2, int i3) {
        a(menu.findItem(i2), i3);
    }

    public void a(Menu menu, int i2, boolean z) {
        a(menu.findItem(i2), z);
    }

    @TargetApi(11)
    public void a(MenuItem menuItem, int i2) {
        if (menuItem != null) {
            if (F) {
                menuItem.setShowAsAction(i2);
            } else {
                if (this.K == null || !(menuItem instanceof com.alensw.b.g.l)) {
                    return;
                }
                this.K.a(menuItem, i2);
            }
        }
    }

    public void a(MenuItem menuItem, boolean z) {
        if (menuItem != null) {
            menuItem.setVisible(z);
        }
    }

    public void a(ViewGroup viewGroup) {
        this.L = viewGroup;
    }

    public void a(TitleBar titleBar) {
        ViewGroup viewGroup = (ViewGroup) this.I.getParent();
        if (this.K != null) {
            viewGroup.removeView(this.K);
        }
        this.K = titleBar;
        if (this.K != null) {
            viewGroup.addView(this.K, this.M ? -1 : 0);
            this.K.setBackgroundColor(this.V);
            this.K.setTitle(getTitle());
            if (this.N) {
                this.K.a();
            }
        }
    }

    public void a(CharSequence charSequence) {
        if (this.J != null) {
            this.J.setSubtitle(charSequence);
        } else {
            if (this.K == null || this.K == selectionTitleBar) {
                return;
            }
            this.K.setSubtitle(charSequence);
        }
    }

    @TargetApi(11)
    public void a(CharSequence charSequence, boolean z) {
        if (selectionTitle != null) {
            selectionTitle.setText(charSequence);
        }
        if (actionMode != null) {
            actionMode.setTitle(charSequence);
            if (z) {
                actionMode.invalidate();
                return;
            }
            return;
        }
        if (selectionTitleBar != null) {
            selectionTitleBar.setTitle(charSequence);
            if (z) {
                selectionTitleBar.requestLayout();
            }
        }
    }

    @TargetApi(11)
    public void a(boolean z) {
        u();
        f(z);
        if (this.J != null && this.J.isShowing() != z && !H) {
            if (z) {
                this.J.show();
            } else {
                this.J.hide();
            }
        }
        int i2 = z ? 0 : 4;
        if (this.K != null && this.K.getVisibility() != i2) {
            if (!G) {
                this.K.setVisibility(8);
            }
            this.K.setVisibility(i2);
            this.K.startAnimation(c(z));
        }
        if (this.L != null && this.L.getVisibility() != i2 && this.L.getVisibility() != 8) {
            if (!G) {
                this.L.setVisibility(8);
            }
            this.L.setVisibility(i2);
            this.L.startAnimation(c(z));
        }
        int i3 = (!z && this.R) ? -16777216 : this.U;
        if (windowBackgroundColor != i3) {
            new aq(this, this.I, null, windowBackgroundColor, i3, i3).a(300L, true);
        }
    }

    @TargetApi(11)
    public boolean a() {
        if (this.J == null || !this.J.isShowing()) {
            return this.K != null && this.K.getVisibility() == 0;
        }
        return true;
    }

    @TargetApi(11)
    public boolean a(float f, float f2) {
        if (this.J == null || !this.J.isShowing()) {
            if (this.K != null && this.K.getVisibility() == 0 && f2 >= this.K.getTop() && f2 < this.K.getBottom()) {
                return true;
            }
            if (this.L != null && this.L.getVisibility() == 0 && f2 >= this.L.getTop() && f2 < this.L.getBottom()) {
                return true;
            }
        } else if (f2 < this.J.getHeight() || f2 >= this.I.getHeight() - k()) {
            return true;
        }
        return false;
    }

    public View c(int i2) {
        View viewA;
        View viewA2;
        if (i2 != 0) {
            if (this.K != null && (viewA2 = this.K.a(i2)) != null && viewA2.getVisibility() == 0) {
                return viewA2;
            }
            View viewFindViewById = findViewById(i2);
            if (viewFindViewById != null && viewFindViewById.getVisibility() == 0) {
                return viewFindViewById;
            }
        }
        if (F) {
            View viewP = p();
            if (viewP != null) {
                return viewP;
            }
        } else if (this.K != null && (viewA = this.K.a(io.quickpic.eink.R.id.menu)) != null) {
            return viewA;
        }
        return bottomInset != null ? bottomInset : this.I;
    }

    public Animation c(boolean z) {
        AlphaAnimation alphaAnimation = new AlphaAnimation(z ? 0.0f : 1.0f, z ? 1.0f : 0.0f);
        alphaAnimation.setDuration(300L);
        return alphaAnimation;
    }

    protected boolean c(Menu menu) {
        return false;
    }

    protected void d(int i2) {
        if (this.P != i2) {
            int i3 = this.P;
            this.P = i2;
            if (!this.Q || (i3 & 2) == 0 || (i2 & 2) != 0 || this.J == null || this.J.isShowing()) {
                return;
            }
            a(true);
            this.S = System.currentTimeMillis();
        }
    }

    @TargetApi(11)
    public void d(boolean z) {
        TitleBar titleBar;
        TitleBar titleBar2 = null;
        if (F) {
            if (actionMode != null) {
                actionMode.finish();
                actionMode = null;
            }
            if (z) {
                actionMode = startActionMode(new au(this));
                selectionTitle = (TitleView) getLayoutInflater().inflate(io.quickpic.eink.R.layout.action_text, (ViewGroup) null, false);
                selectionTitle.a(true);
                selectionTitle.setId(android.R.id.selectAll);
                selectionTitle.setMinHeight(j());
                selectionTitle.setTextAppearance(this, c(this));
                selectionTitle.setOnClickListener(this.Z);
                FrameLayout frameLayout = new FrameLayout(this);
                frameLayout.addView(selectionTitle, new FrameLayout.LayoutParams(-2, -1));
                actionMode.setCustomView(frameLayout);
                return;
            }
            return;
        }
        if (z && selectionTitleBar == null) {
            selectionTitleBar = (TitleBar) getLayoutInflater().inflate(io.quickpic.eink.R.layout.title_bar, (ViewGroup) this.I.getParent(), false);
            selectionTitleBar.setMenuCallback(new av(this));
            selectionTitleBar.b(true);
            selectionTitleBar.setOnHomeClickListener(new aw(this));
            selectionTitleBar.c(true);
            selectionTitleBar.setOnTitleClickListener(new ax(this));
            titleBar2 = this.K;
            titleBar = selectionTitleBar;
            regularTitleBar = this.K;
        } else if (selectionTitleBar != null) {
            TitleBar titleBar3 = selectionTitleBar;
            titleBar = regularTitleBar;
            selectionTitleBar = null;
            regularTitleBar = null;
            r();
            titleBar2 = titleBar3;
        } else {
            titleBar = null;
        }
        if (titleBar2 != null) {
            titleBar2.setVisibility(8);
            titleBar2.startAnimation(c(false));
        }
        if (titleBar != null) {
            a(titleBar);
            titleBar.d();
            titleBar.setVisibility(0);
            titleBar.startAnimation(c(true));
        }
    }

    protected boolean d(Menu menu) {
        return false;
    }

    public void e(int i2) {
        if (Build.VERSION.SDK_INT >= 11) {
            getWindow().getDecorView().setSystemUiVisibility(i2);
        }
    }

    @TargetApi(19)
    public boolean e(boolean z) {
        if (!H) {
            return false;
        }
        View decorView = getWindow().getDecorView();
        int i2 = 1280;
        this.Q = z;
        if (z) {
            i2 = 1792;
            if (Build.VERSION.SDK_INT >= 19) {
                i2 = 3840;
            }
        }
        decorView.setSystemUiVisibility(i2);
        decorView.setOnSystemUiVisibilityChangeListener(new ay(this));
        return true;
    }

    public void f(int i2) {
        this.I.removeCallbacks(this.aa);
        this.I.postDelayed(this.aa, i2);
    }

    @TargetApi(19)
    public void f(boolean z) {
        if (Build.VERSION.SDK_INT >= 11) {
            int iT = t();
            int i2 = z ? iT & (-2) : iT | 1;
            if (H) {
                if ((iT & 1024) != 0) {
                    i2 = z ? i2 & (-5) : i2 | 4;
                }
                if ((iT & 512) != 0) {
                    i2 = z ? i2 & (-3) : i2 | 2;
                }
            }
            if (i2 != iT) {
                e(i2);
            }
        }
    }

    public void g(int i2) {
        if (windowBackgroundColor != i2) {
            windowBackgroundColor = i2;
            if (Build.VERSION.SDK_INT >= 11) {
                windowBackground.setColor(i2);
            } else {
                windowBackground = new ColorDrawable(i2);
            }
            getWindow().setBackgroundDrawable(windowBackground);
        }
    }

    @TargetApi(11)
    public void g(boolean z) {
        if (this.J != null) {
            this.J.setDisplayHomeAsUpEnabled(z);
        } else if (this.K != null) {
            this.K.a(z);
        }
    }

    @TargetApi(11)
    protected void h() {
        if (F) {
            try {
                ProgressBar progressBar = (ProgressBar) findViewById(getResources().getIdentifier("progress_circular", "id", "android"));
                progressBar.setScaleX(0.5f);
                progressBar.setScaleY(0.5f);
                progressBar.setVisibility(8);
            } catch (Throwable th) {
            }
        }
    }

    @TargetApi(14)
    public void h(boolean z) {
        if (Build.VERSION.SDK_INT >= 14 && this.J != null) {
            this.J.setHomeButtonEnabled(z);
        } else if (this.K != null) {
            this.K.setHomeButtonEnabled(z);
        }
    }

    protected void i() {
        View viewO = o();
        if (viewO instanceof ViewGroup) {
            View viewB = b((ViewGroup) viewO);
            if (viewB instanceof ImageView) {
                a(viewB, this.X);
            }
            viewO.getViewTreeObserver().addOnGlobalLayoutListener(new at(this, viewO));
        }
    }

    public void i(boolean z) {
        try {
            if (F) {
                setProgressBarIndeterminateVisibility(z);
            } else if (this.K != null) {
                this.K.setProgressVisible(z);
            }
        } catch (Throwable th) {
        }
    }

    @Override
    @TargetApi(11)
    public void invalidateOptionsMenu() {
        if (F) {
            super.invalidateOptionsMenu();
        } else {
            menuInvalidated = true;
        }
        if (this.K != null) {
            this.K.c();
            this.K.d();
        }
    }

    @TargetApi(11)
    public int j() {
        int height = 0;
        if (this.J != null) {
            height = this.J.getHeight();
        } else if (this.K != null) {
            height = this.K.getHeight();
        }
        return height > 0 ? height : a((Context) this);
    }

    public int k() {
        int identifier;
        View viewFindViewById;
        int height;
        if (l()) {
            return (!F || (identifier = getResources().getIdentifier("split_action_bar", "id", "android")) == 0 || (viewFindViewById = findViewById(identifier)) == null || (height = viewFindViewById.getHeight()) <= 0) ? j() : height;
        }
        return 0;
    }

    public boolean l() {
        if (F) {
            return this.N && e(this);
        }
        if (this.K != null) {
            return this.K.b();
        }
        return false;
    }

    public boolean m() {
        View decorView = getWindow().getDecorView();
        int width = decorView.getWidth();
        int height = decorView.getHeight();
        if (width <= 0 || height <= 0) {
            DisplayMetrics displayMetrics = getResources().getDisplayMetrics();
            width = displayMetrics.widthPixels;
            height = displayMetrics.heightPixels;
        }
        return width < Math.min(height, this.O);
    }

    protected void n() {
        if (F) {
            bottomInset = new View(this);
            bottomInset.setClickable(false);
            bottomInset.setWillNotDraw(true);
            ((ViewGroup) this.I.getParent()).addView(bottomInset, -1, 0);
            ViewGroup.LayoutParams layoutParams = bottomInset.getLayoutParams();
            if (layoutParams instanceof RelativeLayout.LayoutParams) {
                ((RelativeLayout.LayoutParams) layoutParams).addRule(12);
            } else {
                try {
                    layoutParams.getClass().getDeclaredField("gravity").setInt(layoutParams, 80);
                } catch (Throwable th) {
                }
            }
        }
    }

    protected View o() {
        int identifier;
        View viewFindViewById;
        if (l() && (identifier = getResources().getIdentifier("split_action_bar", "id", "android")) != 0 && (viewFindViewById = findViewById(identifier)) != null && viewFindViewById.getVisibility() == 0) {
            return viewFindViewById;
        }
        int identifier2 = getResources().getIdentifier("action_bar_container", "id", "android");
        if (identifier2 != 0) {
            return findViewById(identifier2);
        }
        return null;
    }

    @Override
    public void onBackPressed() {
        if (q()) {
            d(false);
        } else {
            super.onBackPressed();
        }
    }

    @Override
    public void onConfigurationChanged(Configuration configuration) {
        actionBarSize = 0;
        menuIconSize = 0;
        if (F && Build.VERSION.SDK_INT < 21) {
            i();
        }
        super.onConfigurationChanged(configuration);
    }

    @Override
    public void onCreate(Bundle bundle) throws Resources.NotFoundException {
        Field declaredField;
        SharedPreferences defaultSharedPreferences = PreferenceManager.getDefaultSharedPreferences(this);
        this.T = this instanceof PlayerActivity ? -1 : defaultSharedPreferences.getInt("main_theme", 0);
        setTheme(h(this.T));
        Resources resources = getResources();
        Resources.Theme theme = getTheme();
        TypedValue typedValue = new TypedValue();
        theme.resolveAttribute(io.quickpic.eink.R.attr.colorBackground, typedValue, true);
        int color = resources.getColor(typedValue.resourceId);
        windowBackgroundColor = color;
        this.U = color;
        if (this.T == -3 || this.T == -2) {
            this.V = defaultSharedPreferences.getInt("actionbar_color", this.V);
        } else {
            theme.resolveAttribute(io.quickpic.eink.R.attr.colorActionBar, typedValue, true);
            this.V = resources.getColor(typedValue.resourceId);
        }
        theme.resolveAttribute(io.quickpic.eink.R.attr.colorNavigateBar, typedValue, true);
        this.W = resources.getColor(typedValue.resourceId);
        theme.resolveAttribute(android.R.attr.textColorPrimary, typedValue, true);
        this.Y = resources.getColor(typedValue.resourceId);
        theme.resolveAttribute(io.quickpic.eink.R.attr.colorActionIcon, typedValue, true);
        this.X = resources.getColor(typedValue.resourceId);
        this.O = (int) (resources.getDisplayMetrics().density * 480.0f);
        if (Build.VERSION.SDK_INT >= 21) {
            try {
                int identifier = resources.getIdentifier("screen_toolbar", "layout", "android");
                int identifier2 = resources.getIdentifier("screen_action_bar", "layout", "android");
                if (identifier == 0 || identifier2 == 0) {
                    throw new RuntimeException("wrong id: " + identifier + ", " + identifier2);
                }
                TypedArray windowStyle = getWindow().getWindowStyle();
                int iIntValue = ((Integer) Class.forName("com.android.internal.R$styleable").getField("Window_windowActionBarFullscreenDecorLayout").get(null)).intValue();
                int resourceId = windowStyle.getResourceId(iIntValue, 0);
                if (resourceId != identifier) {
                    throw new RuntimeException("not material: " + resourceId + ", " + identifier);
                }
                Field declaredField2 = AssetManager.class.getDeclaredField("STYLE_NUM_ENTRIES");
                Field declaredField3 = AssetManager.class.getDeclaredField("STYLE_RESOURCE_ID");
                declaredField2.setAccessible(true);
                declaredField3.setAccessible(true);
                int iIntValue2 = (iIntValue * ((Integer) declaredField2.get(null)).intValue()) + ((Integer) declaredField3.get(null)).intValue();
                try {
                    declaredField = windowStyle.getClass().getDeclaredField("mData");
                    declaredField.setAccessible(true);
                } catch (NoSuchFieldException e) {
                    declaredField = windowStyle.getClass().getSuperclass().getDeclaredField("mData");
                    declaredField.setAccessible(true);
                }
                ((int[]) declaredField.get(windowStyle))[iIntValue2] = identifier2;
            } catch (Throwable th) {
                th.printStackTrace();
            }
        }
        super.onCreate(bundle);
        ((QuickApp) getApplication()).a((Activity) this);
        requestWindowFeature(5);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        if (!F || Build.VERSION.SDK_INT >= 21) {
            return true;
        }
        i();
        return true;
    }

    @Override
    public void onDestroy() {
        ((QuickApp) getApplication()).b(this);
        super.onDestroy();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem menuItem) {
        switch (menuItem.getItemId()) {
            case android.R.id.home:
            case io.quickpic.eink.R.id.home:
                onBackPressed();
                return true;
            default:
                return super.onOptionsItemSelected(menuItem);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        ((QuickApp) getApplication()).f(this);
    }

    @Override
    public void onPostCreate(Bundle bundle) {
        super.onPostCreate(bundle);
        if (this.K != null) {
            this.K.d();
        }
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        if (Build.VERSION.SDK_INT < 21 && !(menu instanceof com.alensw.b.g.b) && menuInvalidated) {
            menuInvalidated = false;
            menu.clear();
            if (!onCreateOptionsMenu(menu)) {
                return false;
            }
        }
        if (this.K != null) {
            this.K.a(menu);
        }
        return true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        ((QuickApp) getApplication()).e(this);
    }

    @Override
    public void onStart() {
        super.onStart();
        ((QuickApp) getApplication()).c(this);
    }

    @Override
    public void onStop() {
        ((QuickApp) getApplication()).d(this);
        super.onStop();
    }

    @Override
    public void onTitleChanged(CharSequence charSequence, int i2) {
        super.onTitleChanged(charSequence, i2);
        if (this.K == null || this.K == selectionTitleBar) {
            return;
        }
        this.K.setTitle(charSequence);
    }

    protected View p() {
        View viewB;
        if (F) {
            View viewO = o();
            if (viewO == null) {
                viewO = getWindow().getDecorView();
            }
            if ((viewO instanceof ViewGroup) && (viewB = b((ViewGroup) viewO)) != null) {
                return viewB;
            }
        }
        return null;
    }

    public boolean q() {
        return (actionMode == null && selectionTitleBar == null) ? false : true;
    }

    void onSelectionModeDestroyed(ActionMode mode) {
        if (actionMode == mode) {
            actionMode = null;
        }
        r();
    }

    protected void r() {
    }

    @Override
    @TargetApi(11)
    public void recreate() {
        if (Build.VERSION.SDK_INT >= 11) {
            super.recreate();
            return;
        }
        Intent intent = new Intent(getIntent());
        intent.setClass(this, getClass());
        intent.addFlags(67108864);
        startActivity(intent);
    }

    @TargetApi(19)
    public boolean s() {
        return ((t() & 1024) == 0 && (getWindow().getAttributes().flags & 1024) == 0) ? false : true;
    }

    @Override
    public void setContentView(int i2) {
        setContentView(getLayoutInflater().inflate(i2, (ViewGroup) null));
    }

    @Override
    @TargetApi(14)
    public void setContentView(View view) {
        boolean z = Build.VERSION.SDK_INT == 19 && !(this instanceof p);
        if (z) {
            as asVar = new as(this, this);
            asVar.addView(view, -1, -1);
            this.M = true;
            this.I = asVar;
        } else {
            this.I = view;
        }
        Window window = getWindow();
        if (F) {
            if (this.M) {
                window.requestFeature(9);
                window.requestFeature(10);
            }
            super.setContentView(this.I);
            if (!this.M) com.alensw.jni.PlatformCompat.fitFixedContent(this);
            this.J = getActionBar();
            if (this.T == -3 || this.T == -2) {
                this.J.setBackgroundDrawable(new ColorDrawable(this.V));
                if (Build.VERSION.SDK_INT >= 14) {
                    this.J.setStackedBackgroundDrawable(new ColorDrawable(this.V));
                    this.J.setSplitBackgroundDrawable(new ColorDrawable(this.W));
                }
                if (Build.VERSION.SDK_INT >= 21) {
                    window.setStatusBarColor(this.V);
                }
            }
            n();
            h();
            a(this, this.X);
        } else {
            window.requestFeature(1);
            if (this.M) {
                super.setContentView(this.I);
            } else {
                LinearLayout linearLayout = new LinearLayout(this);
                LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -1, 1.0f);
                linearLayout.setOrientation(1);
                linearLayout.addView(this.I, layoutParams);
                super.setContentView(linearLayout);
            }
            TitleBar titleBar = (TitleBar) getLayoutInflater().inflate(io.quickpic.eink.R.layout.title_bar, (ViewGroup) this.I.getParent(), false);
            titleBar.setOnHomeClickListener(this.Z);
            titleBar.setOnTitleClickListener(this.Z);
            a(titleBar);
        }
        if (z) {
            e(false);
            getWindow().addFlags(67108864);
        }
    }

    public int t() {
        if (Build.VERSION.SDK_INT >= 11) {
            return getWindow().getDecorView().getSystemUiVisibility();
        }
        return 0;
    }

    public void u() {
        this.I.removeCallbacks(this.aa);
    }

    public boolean v() {
        boolean z = !a();
        a(z);
        return z;
    }
}
