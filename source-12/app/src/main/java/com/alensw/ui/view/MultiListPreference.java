package com.alensw.ui.view;

import android.app.AlertDialog;
import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;

/** Multiple checkboxes stored in the original preference bit mask. */
public class MultiListPreference extends ModernListPreference {
    private boolean initialized;
    private int mask;
    private final boolean[] pending;

    public MultiListPreference(Context context) { this(context, null); }
    public MultiListPreference(Context context, AttributeSet attrs) { this(context, attrs, 0); }
    public MultiListPreference(Context context, AttributeSet attrs, int style) {
        super(context, attrs, style);
        pending = new boolean[getEntries().length];
    }

    public void a(int mask) {
        boolean changed = this.mask != mask;
        if (!changed && initialized) return;
        this.mask = mask;
        initialized = true;
        persistInt(mask);
        if (changed) notifyChanged();
        CharSequence[] labels = getEntries();
        StringBuilder summary = new StringBuilder(128);
        for (int n = 0; n < pending.length; n++) {
            if ((mask & (1 << n)) == 0) continue;
            if (summary.length() > 0) summary.append(", ");
            summary.append(labels[n]);
        }
        setSummary(summary.toString());
    }

    @Override protected void onPrepareDialogBuilder(AlertDialog.Builder builder) {
        for (int n = 0; n < pending.length; n++) pending[n] = (mask & (1 << n)) != 0;
        builder.setMultiChoiceItems(getEntries(), pending, (dialog, n, enabled) -> pending[n] = enabled);
    }

    @Override protected void onDialogClosed(boolean confirmed) {
        if (!confirmed) return;
        int choice = 0;
        for (int n = 0; n < pending.length; n++) if (pending[n]) choice |= 1 << n;
        if (choice != mask && callChangeListener(choice)) a(choice);
    }

    @Override protected Object onGetDefaultValue(TypedArray attrs, int index) { return attrs.getInt(index, 0); }
    @Override protected void onSetInitialValue(boolean restore, Object value) {
        a(restore ? getPersistedInt(mask) : (Integer) value);
    }
}
