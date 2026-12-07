package com.alensw.ui.a;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.res.Resources;
import android.os.Build;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import io.quickpic.eink.R;

/** Uses the current activity's dialog theme, with the original legacy styling fallback. */
public class u extends AlertDialog {
    protected final Context a;
    protected View b;

    protected u(Context context) {
        super(context, a(context));
        super.setIcon(0);
        a = context;
    }

    public static int a(Context context) {
        if (Build.VERSION.SDK_INT < 11) {
            int theme = PreferenceManager.getDefaultSharedPreferences(context).getInt("main_theme", 0);
            return theme == 1 || theme == 3 || theme == -2
                    ? R.style.Theme_Dialog_Light : R.style.Theme_Dialog_Dark;
        }
        TypedValue theme = new TypedValue();
        context.getTheme().resolveAttribute(android.R.attr.alertDialogTheme, theme, true);
        return theme.resourceId;
    }

    public static u a(Context context, int title, int layout) {
        u dialog = new u(context);
        if (title != 0) dialog.setTitle(title);
        if (layout != 0) dialog.a(layout);
        return dialog;
    }

    /** Fixes framework-owned dialog views on pre-Lollipop versions only. */
    public static void a(Context context, Dialog dialog) {
        if (Build.VERSION.SDK_INT >= 21) return;
        Resources resources = context.getResources();
        int textColor = com.alensw.ui.activity.ao.b(context, android.R.attr.textColorPrimary);
        int padding = resources.getDimensionPixelSize(R.dimen.button_padding);
        int buttonHeight = resources.getDimensionPixelSize(R.dimen.button_height);
        try {
            Window window = dialog.getWindow();
            View title = frameworkView(window, resources, "alertTitle");
            if (title instanceof TextView) ((TextView) title).setTextColor(textColor);
            View divider = frameworkView(window, resources, "titleDivider");
            if (divider != null) divider.setVisibility(View.INVISIBLE);
            if (dialog instanceof AlertDialog) {
                ListView list = ((AlertDialog) dialog).getListView();
                if (list != null) list.setDivider(null);
            }
            ViewGroup panel = (ViewGroup) frameworkView(window, resources, "buttonPanel");
            LinearLayout buttons = (LinearLayout) panel.getChildAt(0);
            if (Build.VERSION.SDK_INT >= 11) {
                int horizontal = padding * 3 / 2;
                buttons.setPadding(horizontal, padding, horizontal, padding);
                buttons.setShowDividers(LinearLayout.SHOW_DIVIDER_NONE);
                if (panel instanceof LinearLayout) {
                    ((LinearLayout) panel).setShowDividers(LinearLayout.SHOW_DIVIDER_NONE);
                }
            } else {
                int background = com.alensw.ui.activity.ao.b(context, R.attr.colorDialog);
                window.setBackgroundDrawable(com.alensw.ui.d.d.a(background, padding * 3 / 4));
                panel.setMinimumHeight(buttonHeight);
                ViewGroup container = (ViewGroup) panel.getParent();
                container.setPadding(0, 0, 0, 0);
                for (int i = container.getChildCount() - 1; i >= 0; i--) {
                    container.getChildAt(i).setBackgroundDrawable(null);
                }
                View icon = window.findViewById(android.R.id.icon);
                if (icon != null) icon.setVisibility(View.GONE);
                a((ViewGroup) window.getDecorView(), textColor);
            }
            int minWidth = resources.getDimensionPixelSize(R.dimen.button_width) + 2 * padding;
            for (int i = buttons.getChildCount() - 1; i >= 0; i--) {
                View button = buttons.getChildAt(i);
                LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) button.getLayoutParams();
                params.width = ViewGroup.LayoutParams.WRAP_CONTENT;
                params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                params.weight = 0f;
                if (button instanceof Button) {
                    button.setMinimumWidth(minWidth);
                    button.setMinimumHeight(buttonHeight);
                    if (Build.VERSION.SDK_INT < 11) button.setBackgroundResource(R.drawable.item_background);
                }
            }
            View neutral = buttons.findViewById(android.R.id.button3);
            if (neutral != null) {
                LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) neutral.getLayoutParams();
                buttons.removeView(neutral);
                buttons.addView(neutral, 0, params);
                buttons.addView(new View(context), 1, new LinearLayout.LayoutParams(1, 1, 1f));
            }
        } catch (Throwable layoutUnavailable) {
            layoutUnavailable.printStackTrace();
        }
    }

    private static View frameworkView(Window window, Resources resources, String name) {
        int id = resources.getIdentifier(name, "id", "android");
        return id == 0 ? null : window.findViewById(id);
    }

    public static void a(ViewGroup group, int textColor) {
        for (int i = group.getChildCount() - 1; i >= 0; i--) {
            View row = group.getChildAt(i);
            if (row instanceof ViewGroup) {
                a((ViewGroup) row, textColor);
            } else if (row instanceof EditText) {
                a((EditText) row);
            } else if (row instanceof TextView) {
                ((TextView) row).setTextColor(textColor);
            }
        }
    }

    public static void a(EditText input) {
        input.setOnLongClickListener(new v());
    }

    public void a(int layout) {
        setView(View.inflate(a, layout, null));
    }

    @Override
    public <T extends View> T findViewById(int id) {
        // The form may already be available even when Dialog.onCreate has not run yet.
        T child = b == null ? null : b.findViewById(id);
        return child == null ? super.findViewById(id) : child;
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (Build.VERSION.SDK_INT < 21) a(a, this);
    }

    @Override
    public void setView(View view) {
        b = view;
        super.setView(view);
    }
}
