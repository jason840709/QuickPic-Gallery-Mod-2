package io.github.jason840709.quickpic;

/** Finalizes crop transform after the viewport callback. */
final class v implements Runnable {
    private final q view;
    v(q view) { this.view = view; }
    @Override public void run() { view.transformFinished(); }
}
