package com.alensw.b.l;

import android.content.Context;
import android.widget.Toast;

final class c implements Runnable {
    final Context a;
    final String b;

    c(Context context, String message) { a = context; b = message; }

    @Override public void run() {
        try { Toast.makeText(a, b, Toast.LENGTH_LONG).show(); }
        catch (Throwable unavailable) { /* Toasts are best effort. */ }
    }
}
