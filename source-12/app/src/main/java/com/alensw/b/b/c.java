package com.alensw.b.b;

import java.text.Collator;
import java.util.Comparator;

/** Locale order with a code-unit tie breaker for distinct names. */
public class c implements Comparator<String> {
    private final Collator collator = Collator.getInstance();

    public int a(String left, String right) {
        int order = collator.compare(left, right);
        return order != 0 || left == null ? order : left.compareTo(right);
    }

    @Override public int compare(String left, String right) { return a(left, right); }
}
