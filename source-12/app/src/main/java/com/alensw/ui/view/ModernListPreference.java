package com.alensw.ui.view;

import android.content.Context;
import android.preference.ListPreference;
import android.util.AttributeSet;
import android.widget.CheckedTextView;

/** The supported API range uses Android's own list dialog directly. */
public class ModernListPreference extends ListPreference {
    public ModernListPreference(Context context) { super(context, null); }
    public ModernListPreference(Context context, AttributeSet attrs) { super(context, attrs); }
    public ModernListPreference(Context context, AttributeSet attrs, int ignored) { super(context, attrs); }

    public static void a(ListPreference preference, boolean multiple) { /* pre-21 workaround retired */ }

    public static void a(CheckedTextView view, int size, int color, boolean multiple) {
        view.setCheckMarkDrawable(com.alensw.b.g.a.a(view.getResources(), size, color, !multiple));
    }
}
