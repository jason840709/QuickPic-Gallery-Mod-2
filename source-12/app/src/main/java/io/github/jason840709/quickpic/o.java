package io.github.jason840709.quickpic;

/** Applies a custom width-to-height ratio returned by the crop dialog. */
final class o implements com.alensw.ui.a.t {
    private final n menu;
    o(n menu) { this.menu = menu; }
    @Override public void a(int x, int y) { menu.owner.setSelection(true, 0, 0, x, y, true); }
}
