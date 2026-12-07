package com.b.a;

import java.util.ArrayList;

/** Ordered coordinates from a points list or transform. */
class g {
    private final ArrayList<Float> values;
    private final int stop;

    public g(ArrayList<Float> values, int stop) { this.values = values; this.stop = stop; }
    int size() { return values.size(); }
    float get(int index) { return values.get(index); }
}
