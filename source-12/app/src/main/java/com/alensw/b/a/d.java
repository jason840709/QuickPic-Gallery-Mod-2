package com.alensw.b.a;

/** Circular sentinel list, from least recently used (next) to most recent (previous). */
class d {
    final a a;
    private final c b;
    private d(a owner) {
        a = owner;
        b = new e(this);
    }
    d(a owner, b marker) { this(owner); }

    public void a() {
        c current = b.g;
        while (current != b && current != null) {
            c next = current.g;
            current.f = current.g = null;
            current.e = null;
            a.a(current);
            current = next;
        }
        b.f = b.g = b;
    }

    public void a(c entry) {
        c previous = b.f;
        entry.g = b;
        entry.f = previous;
        previous.g = b.f = entry;
    }

    public c b() { return b.g == b ? null : b.g; }

    public boolean b(c entry) {
        boolean linked = entry.f != null && entry.g != null;
        if (linked) {
            entry.f.g = entry.g;
            entry.g.f = entry.f;
        }
        entry.f = entry.g = null;
        return linked;
    }
}
