package com.alensw.ui.d;

import android.R;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.*;
import android.graphics.drawable.shapes.Shape;
import android.os.Build;
import android.view.Gravity;
import android.widget.ImageView;

/** Small state, shadow, and checkerboard drawables used by the original layouts. */
public class d {
    public static final int[] a = {};
    public static final int[] b = {R.attr.state_enabled, R.attr.state_selected};
    public static final int[] c = {-1, -3355444, -3355444, -1};

    public static Drawable a(int color) {
        StateListDrawable states = new StateListDrawable();
        states.addState(b, new ClipDrawable(new ColorDrawable(color), Gravity.BOTTOM, ClipDrawable.VERTICAL));
        states.addState(a, new ColorDrawable(0));
        states.setLevel(Math.round(416.66666f));
        return states;
    }

    public static Drawable a(int color, int inset) {
        float radius = inset * 3 / 4f;
        PaintDrawable fill = new PaintDrawable(color);
        fill.getPaint().setShadowLayer(radius, radius / 4f, radius / 4f, Color.BLACK);
        fill.setCornerRadius(inset / 2f);
        fill.setPadding(0, 0, 0, 0);
        return new InsetDrawable(fill, inset);
    }

    public static Drawable a(Context context) { return new e(com.alensw.b.l.b.e(context), 0); }

    public static ShapeDrawable a(Shape shape, int width, int height, int color) {
        ShapeDrawable result = new ShapeDrawable(shape);
        result.getPaint().setColor(color);
        result.setIntrinsicWidth(width);
        result.setIntrinsicHeight(height);
        return result;
    }

    public static void a(ImageView image) {
        if (Build.VERSION.SDK_INT <= 21) image.setBackgroundDrawable(a(image.getContext()));
    }

    public static Shader b(int scale) {
        Bitmap bitmap = Bitmap.createBitmap(c, 2, 2, Bitmap.Config.RGB_565);
        BitmapShader shader = new BitmapShader(bitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
        if (scale != 1) {
            Matrix transform = new Matrix();
            transform.setScale(scale, scale);
            shader.setLocalMatrix(transform);
        }
        return shader;
    }
}
