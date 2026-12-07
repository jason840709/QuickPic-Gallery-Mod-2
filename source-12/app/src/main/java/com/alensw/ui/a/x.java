package com.alensw.ui.a;

import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;
import android.view.View;
import android.widget.Toast;
import com.alensw.jni.LockCredentials;
import com.alensw.ui.view.PasswordView;
import io.github.jason840709.quickpic.QuickApp;
import io.quickpic.eink.R;

/** Presents the original setup, confirmation and challenge dialogs. */
public class x extends u {
    private static final String PRIMARY_SECRET = "password";

    public x(Context context, String title, boolean pattern, ad action, Runnable cancel) {
        super(context);
        super.setTitle(title);
        super.a(R.layout.password);
        PasswordView input = (PasswordView) super.b;
        input.setPatternMode(pattern);
        input.setInputListener((view, value) -> { if (action.a(view, value)) dismiss(); });
        if (cancel != null) super.setOnCancelListener(dialog -> cancel.run());
    }

    public static void a(Context context, String protection, Runnable unlocked, Runnable cancelled) {
        a(context, PRIMARY_SECRET, protection, unlocked, cancelled);
    }

    public static void a(Context context, String key, String protection, Runnable unlocked, Runnable cancelled) {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
        boolean primary = PRIMARY_SECRET.equals(key);
        String stored = preferences.getString(key, "");
        if (!preferences.getBoolean(protection, false) || stored.isEmpty() || (primary && stored.equals(QuickApp.y))) {
            unlocked.run();
            return;
        }
        boolean pattern = !Character.isDigit(stored.charAt(0));
        new x(context, context.getString(R.string.password_input), pattern, (view, input) -> {
            if (!LockCredentials.matches(stored, input)) {
                a(view);
                if (cancelled != null) cancelled.run();
            } else {
                if (primary) {
                    QuickApp.y = stored;
                    QuickApp.applyHiddenAfterUnlock();
                }
                if (unlocked != null) unlocked.run();
            }
            return true;
        }, cancelled).show();
    }

    public static void a(Context context, boolean pattern, ad action) {
        new x(context, context.getString(R.string.password_setup), pattern, (view, initial) -> {
            if (initial.isEmpty()) action.a(view, "");
            else new x(context, context.getString(R.string.password_confirm), pattern, (confirmation, input) -> {
                if (LockCredentials.matches(initial, input)) action.a(confirmation, initial);
                else a(confirmation);
                return true;
            }, null).show();
            return true;
        }, null).show();
    }

    public static void a(View view) {
        Toast.makeText(view.getContext(), R.string.password_invalid, Toast.LENGTH_SHORT).show();
        view.performHapticFeedback(1, 3);
    }
}
