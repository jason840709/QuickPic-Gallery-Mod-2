package io.github.jason840709.quickpic;

/** Background MediaStore bucket warm-up. */
class bb implements Runnable {
    final android.content.ContentResolver a;
    final io.github.jason840709.quickpic.QuickApp b;

    bb(io.github.jason840709.quickpic.QuickApp quickApp, android.content.ContentResolver contentResolver) {
        this.b = quickApp;
        this.a = contentResolver;
    }

    @Override
    public void run() {
        com.alensw.a.am.a(this.a);
    }
}
