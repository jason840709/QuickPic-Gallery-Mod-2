package com.alensw.ui.view;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.preference.DialogPreference;
import android.util.AttributeSet;
import com.alensw.ui.a.f;

public class ConfirmPreference extends DialogPreference {
    public Runnable a;

    public ConfirmPreference(Context context) { this(context, null); }
    public ConfirmPreference(Context context, AttributeSet attrs) { super(context, attrs); }
    public ConfirmPreference(Context context, AttributeSet attrs, int style) { super(context, attrs, style); }

    @Override protected void showDialog(Bundle state) {
        Context context = getContext();
        AlertDialog dialog = f.a(context, 0, (Object) getDialogMessage());
        if (dialog == null) return;
        Drawable icon = getDialogIcon();
        if (icon != null) dialog.setIcon(icon);
        dialog.setTitle(getDialogTitle());
        dialog.setButton(DialogInterface.BUTTON_POSITIVE, context.getString(android.R.string.yes), (d, button) -> {
            if (a != null) a.run();
        });
        dialog.setButton(DialogInterface.BUTTON_NEGATIVE, context.getString(android.R.string.no), (d, button) -> {});
        f.a(dialog);
    }
}
