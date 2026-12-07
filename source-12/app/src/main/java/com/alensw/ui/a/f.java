package com.alensw.ui.a;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Build;
import android.text.InputType;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import com.alensw.b.l.b;
import com.alensw.ui.view.TitleView;
import io.quickpic.eink.R;

import java.util.List;

import static android.content.DialogInterface.BUTTON_NEGATIVE;
import static android.content.DialogInterface.BUTTON_POSITIVE;

/** Legacy dialog entry points used by file actions, preferences and overlay controls. */
public class f {
    public static AlertDialog a(Context context, int title, Object content) {
        return a(context, title, content, null);
    }

    public static AlertDialog a(Context context, int title, Object content,
                                DialogInterface.OnClickListener click) {
        try {
            AlertDialog.Builder builder = new AlertDialog.Builder(context).setIcon(0);
            if (title != 0) builder.setTitle(title);
            if (content instanceof CharSequence) {
                builder.setMessage((CharSequence) content);
            } else if (content instanceof CharSequence[]) {
                builder.setItems((CharSequence[]) content, click);
            } else if (content instanceof ListAdapter) {
                builder.setAdapter((ListAdapter) content, click);
            }
            AlertDialog dialog = builder.create();
            if (Build.VERSION.SDK_INT < 21) dialog.setOnShowListener(new g(context, dialog));
            return dialog;
        } catch (Throwable unavailable) {
            return null;
        }
    }

    /** A titled choice list, with the original pre-Honeycomb text fallback. */
    public static void a(Context context, int title, int label, List<CharSequence> options, s onChoice) {
        u dialog = u.a(context, title, 0);
        if (dialog == null) return;
        LinearLayout body = form(context, dialog);
        if (label != 0) {
            TextView description = new TextView(context);
            description.setText(label);
            description.setTextSize(18f);
            body.addView(description);
        }

        o adapter = new o(context, android.R.layout.simple_spinner_item, options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        View selection;
        if (Build.VERSION.SDK_INT >= 11) {
            Spinner spinner = new Spinner(context);
            spinner.setAdapter(adapter);
            selection = spinner;
        } else {
            TitleView legacyPicker = (TitleView) View.inflate(context, R.layout.action_text, null);
            legacyPicker.a(true);
            if (!options.isEmpty()) legacyPicker.setText(options.get(0));
            legacyPicker.setOnClickListener(new p(context, title, adapter, legacyPicker));
            selection = legacyPicker;
        }
        body.addView(selection);
        dialog.setButton(BUTTON_POSITIVE, context.getString(android.R.string.ok), new r(selection, onChoice));
        dialog.setButton(BUTTON_NEGATIVE, context.getString(android.R.string.cancel), new h());
        a(dialog);
    }

    public static void a(Context context, int title, CharSequence message) {
        AlertDialog dialog = a(context, title, (Object) message);
        if (dialog == null) return;
        dialog.setButton(BUTTON_POSITIVE, context.getString(android.R.string.ok), new j());
        a(dialog);
    }

    /** Resize input, keeping the original shared button handler and integer fallbacks. */
    public static void a(Context context, int title, CharSequence message,
                         int width, int height, t onSize) {
        u dialog = u.a(context, title, R.layout.size_dlg);
        if (dialog == null) return;
        if (message != null) {
            TextView label = dialog.findViewById(R.id.middle);
            label.setText(message);
        }
        EditText widthField = dialog.findViewById(R.id.width);
        EditText heightField = dialog.findViewById(R.id.height);
        widthField.setText(Integer.toString(width));
        heightField.setText(Integer.toString(height));
        i listener = new i(widthField, heightField, onSize);
        dialog.setButton(BUTTON_POSITIVE, context.getString(android.R.string.ok), listener);
        dialog.setButton(BUTTON_NEGATIVE, context.getString(android.R.string.cancel), listener);
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        a(dialog);
    }

    public static void a(Context context, int title, CharSequence message,
                         Runnable accepted, Runnable rejected) {
        AlertDialog dialog = a(context, title, (Object) message);
        if (dialog == null) return;
        dialog.setButton(BUTTON_POSITIVE, context.getString(android.R.string.yes), new k(accepted));
        dialog.setButton(BUTTON_NEGATIVE, context.getString(android.R.string.no), new l(rejected));
        dialog.setOnCancelListener(new m(rejected));
        a(dialog);
    }

    /** Shared single-line editor (rename, create folder and numeric preferences). */
    public static void a(Context context, int title, Object initialValue,
                         CharSequence message, s onConfirm) {
        u dialog = u.a(context, title, 0);
        if (dialog == null) return;
        LinearLayout body = form(context, dialog);
        EditText input = new EditText(context);
        input.setFocusable(true);
        input.setSingleLine(true);
        if (initialValue != null) {
            if (initialValue instanceof Integer) input.setInputType(InputType.TYPE_CLASS_NUMBER);
            input.setText(initialValue.toString());
            input.selectAll();
        }
        body.addView(input);
        if (message != null) {
            TextView description = new TextView(context);
            description.setText(message);
            description.setTextSize(18f);
            body.addView(description);
        }
        n listener = new n(onConfirm, input);
        dialog.setButton(BUTTON_POSITIVE, context.getString(android.R.string.ok), listener);
        dialog.setButton(BUTTON_NEGATIVE, context.getString(android.R.string.cancel), listener);
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        a(dialog);
    }

    private static LinearLayout form(Context context, u dialog) {
        int padding = context.getResources().getDimensionPixelSize(R.dimen.button_padding);
        LinearLayout body = new LinearLayout(context);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(padding, padding, padding, padding);
        dialog.setView(body);
        return body;
    }

    public static boolean a(Dialog dialog) {
        try {
            dialog.show();
            return true;
        } catch (Throwable failure) {
            if (dialog != null) b.a(dialog.getContext(), failure);
            return false;
        }
    }

    public static boolean b(Dialog dialog) {
        try {
            dialog.dismiss();
            return true;
        } catch (Throwable failure) {
            return false;
        }
    }
}
