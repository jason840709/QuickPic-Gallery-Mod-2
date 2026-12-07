package com.b.a;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Compatibility cursor for SVG numbers. Path streams themselves are decoded in Rust. */
public class a {
    private static final Pattern NUMBER = Pattern.compile("[+-]?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)(?:[eE][+-]?[0-9]+)?");
    public int a;
    private final CharSequence text;

    public a(CharSequence text, int start) {
        this.text = text;
        a = start;
        text.charAt(start); // Preserve the original constructor's range check.
    }

    public static float a(int mantissa, int exponent) {
        if (exponent < -125 || mantissa == 0) return 0f;
        if (exponent >= 128) return mantissa > 0 ? Float.POSITIVE_INFINITY : Float.NEGATIVE_INFINITY;
        if (exponent == 0) return mantissa;
        if (mantissa >= 67108864) mantissa++;
        double power = Math.pow(10, Math.abs(exponent));
        return (float) (exponent > 0 ? mantissa * power : mantissa / power);
    }

    public void a() { while (a < text.length() && Character.isWhitespace(text.charAt(a))) c(); }
    public void b() { while (a < text.length() && ("\t\n ,".indexOf(text.charAt(a)) >= 0)) c(); }
    public void c() { if (a < text.length()) a++; }

    public float d() {
        Matcher match = NUMBER.matcher(text).region(a, text.length());
        if (!match.lookingAt()) return 0f;
        a = match.end();
        return Float.parseFloat(match.group());
    }

    public float e() { a(); float value = d(); b(); return value; }
}
