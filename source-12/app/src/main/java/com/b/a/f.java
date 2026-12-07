package com.b.a;

import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import java.util.ArrayList;

class f {
    String id, href;
    boolean linear;
    float x1, y1, x2, y2, cx, cy, radius;
    Matrix matrix;
    ArrayList<Float> offsets = new ArrayList<>();
    ArrayList<Integer> colors = new ArrayList<>();
    private Shader shader;

    public Shader a() {
        if (shader == null) {
            int[] argb = new int[colors.size()];
            float[] position = new float[offsets.size()];
            for (int i = 0; i < argb.length; i++) {
                argb[i] = colors.get(i);
                position[i] = offsets.get(i);
            }
            shader = linear ? new LinearGradient(x1, y1, x2, y2, argb, position, Shader.TileMode.CLAMP)
                            : new RadialGradient(cx, cy, radius, argb, position, Shader.TileMode.CLAMP);
            if (matrix != null) shader.setLocalMatrix(matrix);
        }
        return shader;
    }

    public f a(f child) {
        child.offsets = offsets;
        child.colors = colors;
        if (child.matrix == null) child.matrix = matrix;
        else if (matrix != null) {
            Matrix combined = new Matrix(matrix);
            combined.preConcat(child.matrix);
            child.matrix = combined;
        }
        return child;
    }
}
