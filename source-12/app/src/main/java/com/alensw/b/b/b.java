package com.alensw.b.b;

/** Selects the process-wide filename comparator. */
public class b {
    private static final c LOCALE = new c();
    private static final c NUMERIC = new a();
    public static c a = LOCALE;

    public static boolean a(boolean numericOrder) {
        c next = numericOrder ? NUMERIC : LOCALE;
        if (a == next) return false;
        a = next;
        return true;
    }
}
