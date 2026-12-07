package io.github.jason840709.quickpic;

/** Finalizes rotation in the crop viewport. */
final class w implements Runnable {
    private final q view;
    w(q view) { this.view = view; }
    @Override public void run() {
        view.a(0, false);
        view.transformFinished();
    }
}
