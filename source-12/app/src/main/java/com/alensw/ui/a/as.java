package com.alensw.ui.a;

import android.widget.Toast;

class as implements Runnable {
    final String a;
    final ao b;

    as(ao progress, String message) {
        b = progress;
        a = message;
    }

    @Override
    public void run() {
        Toast.makeText(ao.a(b), a, Toast.LENGTH_LONG).show();
    }
}
