package io.github.jason840709.quickpic;

/** Applies an explicit resolution returned by the custom-size dialog. */
final class p implements com.alensw.ui.a.t {
    private final n menu;
    p(n menu) { this.menu = menu; }
    @Override public void a(int x, int y) { menu.owner.setSelection(true, x, y, 0, 0, true); }
}
