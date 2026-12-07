package com.alensw.ui.activity;

class az implements Runnable {
    final ao a;

    az(ao aoVar) {
        this.a = aoVar;
    }

    @Override
    public void run() {
        this.a.a(false);
        this.a.I.removeCallbacks(this);
    }
}
