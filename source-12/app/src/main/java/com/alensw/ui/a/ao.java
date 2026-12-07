package com.alensw.ui.a;

import android.app.Activity;
import android.app.ProgressDialog;
import android.content.DialogInterface;
import android.os.Build;
import android.os.Bundle;

import com.alensw.b.k.a;

/** Runs file operations off the UI thread and delegates progress and completion to subclasses. */
public abstract class ao extends ProgressDialog {
    public static final a d = new a(1, 2, 8, 10);
    private final Activity a;

    public ao(Activity activity, String label, int maximum) {
        super(activity, u.a(activity));
        a = activity;
        setCanceledOnTouchOutside(false);
        boolean hasMaximum = maximum > 0;
        setCancelable(hasMaximum);
        setIndeterminate(!hasMaximum);
        if (hasMaximum) {
            setMax(maximum);
            setProgressStyle(STYLE_HORIZONTAL);
            setButton(DialogInterface.BUTTON_NEGATIVE, activity.getString(android.R.string.cancel),
                    new ap(this));
            setTitle(label);
        } else {
            setMessage(label);
        }
    }

    static Activity a(ao dialog) {
        return dialog.a;
    }

    protected abstract void runInBackground();

    protected void a(String message) {
        a.runOnUiThread(new as(this, message));
    }

    protected void onTaskCompleted() {
    }

    public void c() {
        if (f.a(this)) d.a(new aq(this));
    }

    protected boolean d() {
        if (!isShowing()) return false;
        incrementProgressBy(1);
        return true;
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (Build.VERSION.SDK_INT < 21) u.a(a, this);
    }
}
