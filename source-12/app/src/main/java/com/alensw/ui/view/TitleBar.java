package com.alensw.ui.view;

import android.app.Activity;
import android.content.Context;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;
import com.alensw.b.g.b;
import com.alensw.b.g.l;
import com.alensw.b.g.m;
import io.quickpic.eink.R;

/** Shared gallery action bar. XML inflation and TitleBarProbe use the existing constructor and overloaded action methods. */
public class TitleBar extends LinearLayout {
    private final int iconColor;
    private final int buttonWidth;
    private final int buttonHeight;
    private final int splitWidthLimit;

    private boolean split;
    private ImageView overflow;
    private HomeButton home;
    private TitleView title;
    private TextView subtitle;
    private ProgressBar progress;
    private ActionLayout actions;
    private LinearLayout bottomBar;
    private b menu;
    private cb menuCallback;
    private final OnClickListener actionClick = this::onActionClick;
    private final OnLongClickListener actionLongClick = this::onActionLongClick;
    private final Runnable layoutActions = this::e;

    public TitleBar(Context context) {
        this(context, null);
    }

    public TitleBar(Context context, AttributeSet attributes) {
        super(context, attributes);
        Resources resources = getResources();
        TypedValue color = new TypedValue();
        context.getTheme().resolveAttribute(R.attr.colorActionIcon, color, true);
        iconColor = resources.getColor(color.resourceId);
        buttonWidth = resources.getDimensionPixelSize(R.dimen.button_width);
        buttonHeight = resources.getDimensionPixelSize(R.dimen.button_height);
        splitWidthLimit = (int) (resources.getDisplayMetrics().density * 480f);
        TypedArray background = context.obtainStyledAttributes(attributes,
                new int[] {android.R.attr.background}, android.R.attr.windowTitleBackgroundStyle, 0);
        setBackgroundDrawable(background.getDrawable(0));
        background.recycle();
    }

    /** Attach the optional bottom bar that holds actions on narrow windows. */
    public View a() {
        bottomBar = new LinearLayout(getContext());
        bottomBar.setBackgroundDrawable(getBackground());
        bottomBar.setClickable(true);
        ((ViewGroup) getParent()).addView(bottomBar, LayoutParams.MATCH_PARENT, buttonHeight);
        ViewGroup.LayoutParams params = bottomBar.getLayoutParams();
        if (params instanceof RelativeLayout.LayoutParams) {
            ((RelativeLayout.LayoutParams) params).addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
        } else {
            try {
                params.getClass().getDeclaredField("gravity").setInt(params, Gravity.BOTTOM);
            } catch (Throwable ignored) {
                // The parent does not support positioning with a gravity field.
            }
        }
        f();
        return bottomBar;
    }

    public View a(int viewId) {
        View view = findViewById(viewId);
        return view == null ? actions.findViewById(viewId) : view;
    }

    /** Only actions not visible as buttons appear in the overflow popup. */
    public void a(Menu options) {
        for (int index = actions.getChildCount() - 2; index >= 0; index--) {
            View button = actions.getChildAt(index);
            MenuItem item = options.findItem(button.getId());
            if (item != null) {
                item.setVisible(button.getVisibility() != VISIBLE);
            }
        }
        overflow.setVisibility(options.hasVisibleItems() ? VISIBLE : GONE);
    }

    public void a(MenuItem item, int actionFlags) {
        int id = item.getItemId();
        actions.removeView(actions.findViewById(id));
        if (actionFlags == 0) {
            return;
        }
        ImageView button = (ImageView) View.inflate(getContext(), R.layout.action_button, null);
        button.setId(id);
        button.setImageDrawable(item.getIcon());
        button.setOnClickListener(actionClick);
        button.setOnLongClickListener(actionLongClick);
        button.setTag(actionFlags);
        button.setVisibility(item.isVisible() ? VISIBLE : GONE);
        actions.addView(button, actions.getChildCount() - 1, new LayoutParams(buttonWidth, buttonHeight));
        f();
    }

    public void a(View anchor) {
        if (d() && menu.hasVisibleItems()) {
            View popupAnchor = anchor != null ? anchor
                    : overflow.getVisibility() == VISIBLE ? overflow : actions;
            menu.a(popupAnchor);
        }
    }

    public void a(View view, ViewGroup.LayoutParams params) {
        addView(view, 2, params);
        f();
    }

    public void a(boolean showAsUp) {
        home.a(showAsUp);
    }

    public void b(boolean showDoneIcon) {
        home.b(showDoneIcon);
    }

    public boolean b() {
        return bottomBar != null && split;
    }

    /** Clear the action buttons and rebuild the menu on demand. */
    public void c() {
        for (int index = actions.getChildCount() - 2; index >= 0; index--) {
            actions.removeViewAt(index);
        }
        if (menu != null) {
            menu.clear();
            menu = null;
        }
        f();
    }

    public void c(boolean showTitleIndicator) {
        title.a(showTitleIndicator);
    }

    /** Create the options menu on first use, then prepare it for the present state. */
    public boolean d() {
        Context context = getContext();
        boolean created = false;
        if (menu == null) {
            menu = new b(context);
            if (menuCallback != null) {
                created = menuCallback.a(this, menu);
            } else if (context instanceof Activity) {
                created = ((Activity) context).onCreateOptionsMenu(menu);
            } else {
                menu = null;
            }
        }
        if (menu == null) {
            return created;
        }
        if (menuCallback != null) {
            return menuCallback.b(this, menu);
        }
        return context instanceof Activity && ((Activity) context).onPrepareOptionsMenu(menu);
    }

    private void onActionClick(View view) {
        Activity host = (Activity) view.getContext();
        if (d()) {
            MenuItem item = menu.findItem(view.getId());
            m subMenu = item == null ? null : (m) item.getSubMenu();
            if (subMenu != null && subMenu.size() != 0) {
                subMenu.a(view);
                return;
            }
        }
        host.onOptionsItemSelected(l.a(view));
    }

    private boolean onActionLongClick(View view) {
        MenuItem item = d() ? menu.findItem(view.getId()) : null;
        if (item == null) {
            return false;
        }
        int height = getHeight();
        int[] location = new int[2];
        view.getLocationOnScreen(location);
        boolean showAbove = location[1] + height >= view.getRootView().getHeight() / 2;
        Toast tooltip = Toast.makeText(view.getContext(), item.getTitle(), Toast.LENGTH_SHORT);
        tooltip.setGravity((showAbove ? Gravity.BOTTOM : Gravity.TOP) | Gravity.LEFT, location[0], height);
        tooltip.show();
        return true;
    }

    private static boolean isRequired(View button) {
        Object flags = button.getTag();
        return flags != null && (((Integer) flags) & MenuItem.SHOW_AS_ACTION_ALWAYS) != 0;
    }

    /** Reparent the action strip and apply the original two-pass button width budget. */
    protected void e() {
        int width = getWidth();
        split = bottomBar != null && width < splitWidthLimit;
        int budget = split ? width : width / 2;
        int buttonCount = actions.getChildCount() - 1;
        for (int index = 0; index < buttonCount; index++) {
            View button = actions.getChildAt(index);
            if (isRequired(button)) {
                budget -= button.getMeasuredWidth();
            }
        }
        if (overflow.getVisibility() != GONE) {
            budget -= overflow.getMeasuredWidth();
        }
        for (int index = 0; index < buttonCount; index++) {
            View button = actions.getChildAt(index);
            boolean visible = isRequired(button) || budget >= button.getMeasuredWidth();
            button.setVisibility(visible ? VISIBLE : GONE);
            if (visible) {
                budget -= button.getMeasuredWidth();
            }
        }
        ViewGroup previous = (ViewGroup) actions.getParent();
        LinearLayout destination = split ? bottomBar : this;
        if (previous != destination) {
            if (previous != null) {
                previous.removeView(actions);
            }
            int layoutWidth = split ? LayoutParams.MATCH_PARENT : LayoutParams.WRAP_CONTENT;
            destination.addView(actions, new LayoutParams(layoutWidth, buttonHeight));
        }
        if (bottomBar != null) {
            bottomBar.setVisibility(split ? getVisibility() : GONE);
        }
    }

    protected void f() {
        post(layoutActions);
    }

    public int getButtonHeight() {
        return buttonHeight;
    }

    public int getSplitBarHeight() {
        return b() ? Math.max(bottomBar.getHeight(), buttonHeight) : 0;
    }

    public int getTitleColor() {
        return (iconColor & 0x00ffffff) | 0xff000000;
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        home = (HomeButton) findViewById(R.id.home);
        home.setId(android.R.id.home);
        home.a(iconColor);
        int titleColor = getTitleColor();
        title = (TitleView) findViewById(android.R.id.title);
        title.setTextColor(titleColor);
        subtitle = (TextView) findViewById(R.id.subtitle);
        subtitle.setTextColor((titleColor & 0x00ffffff) | 0xc0000000);
        progress = (ProgressBar) findViewById(R.id.circular);
        actions = (ActionLayout) findViewById(R.id.container);
        overflow = (ImageView) actions.findViewById(R.id.menu);
        overflow.setImageDrawable(com.b.a.b.a(getResources(), R.raw.ic_menu_overflow, iconColor));
        overflow.setOnClickListener(this::a);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(buttonHeight, MeasureSpec.EXACTLY));
        setMeasuredDimension(getMeasuredWidth(), buttonHeight);
    }

    @Override
    public void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        e();
        post(this::relayoutAfterSizeChange);
    }

    private void relayoutAfterSizeChange() {
        actions.requestLayout();
        requestLayout();
        if (split && bottomBar != null) {
            bottomBar.requestLayout();
        }
    }

    @Override
    public void setAnimation(Animation animation) {
        super.setAnimation(animation);
        if (bottomBar != null && split) {
            bottomBar.setAnimation(animation);
        }
    }

    @Override
    public void setBackgroundDrawable(Drawable drawable) {
        super.setBackgroundDrawable(drawable);
        if (bottomBar != null) {
            bottomBar.setBackgroundDrawable(drawable);
        }
    }

    public void setHomeButtonEnabled(boolean enabled) {
        home.setEnabled(enabled);
    }

    public void setMenuCallback(cb callback) {
        menuCallback = callback;
    }

    public void setOnHomeClickListener(OnClickListener listener) {
        home.setOnClickListener(listener);
    }

    public void setOnTitleClickListener(OnClickListener listener) {
        ((View) title.getParent()).setOnClickListener(view -> listener.onClick(title));
    }

    public void setProgressVisible(boolean visible) {
        progress.setVisibility(visible ? VISIBLE : GONE);
    }
    /** Update the subtitle in the current toolbar layout. Keep the public signature for TitleBarProbe. */
    public void setSubtitle(CharSequence text) {
        subtitle.setText(text);
        subtitle.setVisibility(text == null || text.length() == 0 ? GONE : VISIBLE);
    }
    /** Update the title in the current toolbar layout. Keep the public signature for TitleBarProbe. */
    public void setTitle(CharSequence text) {
        title.setText(text);
    }

    @Override
    public void setVisibility(int visibility) {
        super.setVisibility(visibility);
        if (bottomBar != null && split) {
            bottomBar.setVisibility(visibility);
        }
    }
}
