package com.alensw.b.d;

import android.content.Context;
import java.util.Locale;

/** Address components supplied by the retained location adapters. GPS display and geo: are separate. */
public class c {
    public String a, b, c, d, e, f;

    private static void append(StringBuilder result, String part) {
        if (part != null && !part.isEmpty()) result.append(part).append(',');
    }

    private static String finish(StringBuilder result) {
        if (result.length() > 0) result.setLength(result.length() - 1);
        return result.toString();
    }

    public String a() {
        StringBuilder result = new StringBuilder(128);
        append(result, d);
        if (c != null && !c.equals(b)) append(result, c);
        append(result, b);
        String label = finish(result);
        return label.isEmpty() && a != null ? a : label;
    }

    public String a(Context context) {
        StringBuilder result = new StringBuilder(256);
        if (!Locale.CHINA.equals(context.getResources().getConfiguration().locale) || !"中国".equals(a))
            append(result, a);
        append(result, b);
        if (c != null && !c.equals(b)) append(result, c);
        append(result, d);
        append(result, e);
        append(result, f);
        return finish(result);
    }

    @Override public String toString() { return a(); }
}
