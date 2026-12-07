package com.b.a;

import java.util.HashMap;

/** Presentation attributes stored in an SVG style string. */
class k {
    private final HashMap<String, String> properties = new HashMap<>();

    k(String style) {
        for (String entry : style.split(";")) {
            String[] pair = entry.split(":");
            if (pair.length == 2) properties.put(pair[0], pair[1]);
        }
    }

    public String a(String name) { return properties.get(name); }
}
