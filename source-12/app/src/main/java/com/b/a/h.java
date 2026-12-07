package com.b.a;

import android.graphics.Color;
import org.xml.sax.Attributes;

/** SVG inline style has priority over presentation attributes. */
class h {
    private final k style;
    private final Attributes attributes;

    h(Attributes attributes) {
        this.attributes = attributes;
        String value = d.a("style", attributes);
        style = value == null ? null : new k(value);
    }

    public String a(String name) {
        String value = style == null ? null : style.a(name);
        return value == null ? d.a(name, attributes) : value;
    }

    public String b(String name) { return a(name); }

    public Integer c(String name) {
        String value = a(name);
        if (value == null) return null;
        try {
            if (value.startsWith("#") && value.length() == 4) {
                int rgb = Integer.parseInt(value.substring(1), 16);
                return ((rgb >> 8) * 17 << 16) | (((rgb >> 4) & 15) * 17 << 8) | (rgb & 15) * 17;
            }
            if (value.startsWith("#") && value.length() == 7) return Integer.parseInt(value.substring(1), 16);
            return Color.parseColor(value);
        } catch (IllegalArgumentException invalidColor) {
            return null;
        }
    }

    public Float d(String name) {
        String value = a(name);
        if (value == null) return null;
        try { return Float.valueOf(value); }
        catch (NumberFormatException invalidNumber) { return null; }
    }
}
