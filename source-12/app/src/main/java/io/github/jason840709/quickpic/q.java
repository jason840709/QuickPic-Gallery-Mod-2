package io.github.jason840709.quickpic;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.widget.Toast;
import com.alensw.a.ba;
import com.alensw.b.h.j;
import com.alensw.jni.ScreensaverImage;
import java.io.File;
import java.util.Locale;

/** Crop viewport. Retains draw, gesture and transform state. Rust receives the output rectangle only on explicit Save. */
class q extends com.alensw.ui.view.j {
    private final RectF mappedImage = new RectF();
    final RectF selection = Q;
    final Rect insets = new Rect();
    final aa overlay = new aa(this);
    private com.alensw.ui.view.w gestures;
    Handler handler;
    private boolean busy, showSelection = true, cropEnabled = true;
    boolean detectFace, requireExactSize, returnBitmap, wallpaper, indexedSource;
    volatile boolean saving;
    float aspect, requestAspect, outputScale = 1f;
    private int aspectX, aspectY, originalAspectX, originalAspectY;
    int outputWidth, outputHeight;
    String sourcePath;
    long sourceTime;
    Uri destination;
    Bitmap output;
    Bitmap.CompressFormat format;

    public q(Context context) { this(context, null); }
    public q(Context context, AttributeSet attrs) { super(context, attrs); }

    boolean open(Intent intent, boolean setWallpaper, Handler handler, ba mediaStore) {
        this.handler = handler;
        wallpaper = setWallpaper;
        gestures = new com.alensw.ui.view.w(getContext(), new z(this), handler);
        Bundle extras = intent.getExtras();
        Bitmap supplied = null;
        if (extras != null) {
            supplied = extras.getParcelable("data");
            returnBitmap = supplied != null || extras.getBoolean("return-data");
            destination = wallpaper ? null : (Uri) extras.getParcelable("output");
            if (destination != null) {
                String requestedFormat = extras.getString("outputFormat");
                if (requestedFormat != null) {
                    try { format = Bitmap.CompressFormat.valueOf(requestedFormat.toUpperCase(Locale.ROOT)); }
                    catch (IllegalArgumentException ignored) { /* The camera crop contract defaults to JPEG. */ }
                }
            }
            originalAspectX = extras.getInt("aspectX");
            originalAspectY = extras.getInt("aspectY");
            if (originalAspectX > 0 && originalAspectY > 0) {
                aspectX = originalAspectX;
                aspectY = originalAspectY;
                requestAspect = aspect = (float) aspectX / aspectY;
            }
            outputWidth = extras.getInt("outputX");
            outputHeight = extras.getInt("outputY");
            detectFace = !extras.getBoolean("noFaceDetection");
        }
        requireExactSize = outputWidth > 0 && outputHeight > 0;
        if (supplied != null) {
            display(new j(supplied, 2));
            return true;
        }
        Uri uri = intent.getData();
        if (uri == null) return false;
        if (requireExactSize && !allocateOutput(outputWidth, outputHeight)) {
            Toast.makeText(getContext(), "Create output bitmap failed: " + outputWidth + "x" + outputHeight,
                    Toast.LENGTH_LONG).show();
            return false;
        }
        if ("file".equals(uri.getScheme())) {
            sourcePath = uri.getPath();
            indexedSource = mediaStore.a(sourcePath, 'I') != null;
        } else if ("content".equals(uri.getScheme())) {
            sourcePath = mediaStore.b(uri);
            indexedSource = "media".equals(uri.getAuthority());
        }
        if (sourcePath != null) sourceTime = new File(sourcePath).lastModified();
        return true;
    }

    void display(j picture) {
        super.a(picture, true);
        if (picture == null || picture.d <= 1) return;
        f();
        centerSelection();
        if (detectFace) post(new t(this));
    }

    void setSelection(boolean enabled, int width, int height, int ratioWidth, int ratioHeight) {
        cropEnabled = enabled;
        outputWidth = width;
        outputHeight = height;
        if (width > 0 && height > 0) { aspectX = width; aspectY = height; }
        else if (ratioWidth > 0 && ratioHeight > 0) { aspectX = ratioWidth; aspectY = ratioHeight; }
        else { aspectX = originalAspectX; aspectY = originalAspectY; }
        aspect = aspectX > 0 && aspectY > 0 ? (float) aspectX / aspectY : 0f;
        if (e()) {
            S.reset();
            j();
            centerSelection();
        }
    }
    /** Map the centered source crop into the current display bounds and constrain it to the viewport. */
    void centerSelection() {
        int sw = getPictureWidth(), sh = getPictureHeight();
        if (sw <= 0 || sh <= 0) return;
        int targetX = aspect == 0 ? sw : aspectX, targetY = aspect == 0 ? sh : aspectY;
        // This is the same source-space crop used for screensaver exports. Map the
        // uncut axis using the current display bounds, including after rotation.
        ScreensaverImage.Crop source = ScreensaverImage.centeredCrop(sw, sh, targetX, targetY);
        float width = P.width(), height = P.height();
        float sourceAspect = (float) (source.width / source.height);
        if (source.height < sh) height = width / sourceAspect;
        else width = height * sourceAspect;
        float left = (C - width) * .5f, top = (D - height) * .5f;
        selection.set(left, top, left + width, top + height);
        if (C > 0 && D > 0) clampSelection();
    }
    /** Constrain the interactive box in Java; this method is used during viewport and gesture changes. */
    void clampSelection() {
        float width = selection.width(), height = selection.height();
        float maxWidth = Math.min(P.width(), C), maxHeight = Math.min(P.height(), D);
        if (width > maxWidth) {
            width = maxWidth;
            if (aspect != 0) height = width / aspect;
        }
        if (height > maxHeight) {
            height = maxHeight;
            if (aspect != 0) width = height * aspect;
        }
        RectF clip = getClipRect();
        if (selection.left < clip.left) {
            selection.offset(clip.left - selection.left, 0);
            selection.right = selection.left + width;
        } else if (selection.right > clip.right) {
            selection.offset(clip.right - selection.right, 0);
            selection.left = selection.right - width;
        } else selection.inset((selection.width() - width) / 2f, 0);
        if (selection.top < clip.top) {
            selection.offset(0, clip.top - selection.top);
            selection.bottom = selection.top + height;
        } else if (selection.bottom > clip.bottom) {
            selection.offset(0, clip.bottom - selection.bottom);
            selection.top = selection.bottom - height;
        } else selection.inset(0, (selection.height() - height) / 2f);
        c(0f);
    }

    void keepSelectionOnScreen() {
        float dx = selection.left < 0 ? -selection.left : Math.min(0, C - selection.right);
        float dy = selection.top < 0 ? -selection.top : Math.min(0, D - selection.bottom);
        if (dx != 0 || dy != 0) {
            b(dx, dy);
            l();
        }
    }

    private void inscribedImage(RectF bounds) {
        V.getValues(ab);
        float scale = j.a(ab);
        float[] transform = getTransValues();
        double angle = Math.abs(Math.atan2(transform[3], transform[4]));
        double sin = Math.sin(angle), cos = Math.cos(angle);
        double width = getPictureWidth() * scale, height = getPictureHeight() * scale;
        double innerHeight = Math.min(height * height / (width * sin + height * cos),
                height * width / (width * cos + height * sin));
        double innerWidth = innerHeight * width / height;
        float left = (float) (P.centerX() - innerWidth / 2), top = (float) (P.centerY() - innerHeight / 2);
        bounds.set(left, top, (float) (left + innerWidth), (float) (top + innerHeight));
    }

    void fitSelection() {
        float current = getTransScale();
        float factor = Math.min(C / selection.width(), D / selection.height()) * .6f;
        float target = Math.max(Math.min(factor * current, getScaleRanges()[1]), 1f);
        if (current / target < .9f || current / target > 1.11f) {
            if (J != null) J.c();
            J = new u(this, this, L, current, target - current, selection.centerX(), selection.centerY(), target);
            J.a(ad / 2, false);
        } else clampSelection();
    }

    void animateSelection(float scale, float relative, float x, float y) {
        b(scale, x, y);
        float left = x - (x - selection.left) * relative;
        float top = y - (y - selection.top) * relative;
        selection.set(left, top, left + selection.width() * relative, top + selection.height() * relative);
    }

    void animating(boolean active) {
        I = active;
        if (!active) J = null;
    }

    float density() { return ai; }
    RectF imageBounds() { return P; }
    int viewportWidth() { return C; }
    int viewportHeight() { return D; }
    float gestureThreshold() { return ag; }

    @Override public float[] getScaleRanges() {
        float[] range = super.getScaleRanges(), base = k();
        b(mappedImage);
        range[0] = Math.max(selection.width() / mappedImage.width(), selection.height() / mappedImage.height()) * base[0];
        range[1] = Math.max(base[2] * 4f, range[0]);
        return range;
    }

    void progress(int title) {
        busy = title != 0;
        handler.sendMessage(Message.obtain(handler, CropActivity.PROGRESS, title, saving ? 0 : 1));
        if (getPictureType() != 2) {
            if (busy) g(); else f();
        }
    }

    void flip(boolean horizontal) {
        showSelection = false;
        super.a(0, false);
        super.a(horizontal, new v(this));
    }

    @Override public void b(int degrees) {
        selection.set(0, 0, C, D);
        showSelection = false;
        super.a(degrees + getTransRotation(), true, C / 2f, D / 2f, ad, new w(this));
    }

    void transformFinished() {
        showSelection = true;
        centerSelection();
    }

    void restoreRotation(int degrees) {
        int rotation = (degrees + 360) % 360;
        restore(getPicture(), rotation);
        restore(getFullPicture(), rotation);
    }

    private static void restore(j picture, int rotation) {
        if (picture != null) {
            picture.b.d = rotation;
            picture.m();
        }
    }

    boolean allocateOutput(int width, int height) {
        if (width <= 0 || height <= 0) return false;
        Bitmap reserve = requireExactSize ? null : com.alensw.b.h.b.a(C, D, Bitmap.Config.ARGB_8888);
        try {
            output = com.alensw.b.h.b.a(width, height, (Bitmap.Config) null);
            for (int part = 15; output == null && !requireExactSize && part > 0; --part) {
                output = com.alensw.b.h.b.a((int) ((long) width * part / 16),
                        (int) ((long) height * part / 16), (Bitmap.Config) null);
            }
            return output != null;
        } finally {
            if (reserve != null) reserve.recycle();
        }
    }
    /** Clip a free selection once, then send a snapshot of the selected region and transforms to the worker. */
    void save(int action) {
        if (saving) return;
        if (!cropEnabled || aspect == 0f) {
            RectF bounds = new RectF();
            inscribedImage(bounds);
            float[] clamped = com.alensw.jni.RustMaintenanceRules.intersectOnSave(
                    selection.left, selection.top, selection.right, selection.bottom,
                    bounds.left, bounds.top, bounds.right, bounds.bottom);
            selection.set(clamped[0], clamped[1], clamped[2], clamped[3]);
            invalidate();
        }
        saving = true;
        progress(io.quickpic.eink.R.string.running_wait);
        Context context = getContext();
        QuickApp.u.executeDecode(new x(this, new RectF(selection), new Matrix(V), new Matrix(T),
                action == io.quickpic.eink.R.id.share, context, context.getContentResolver(), action));
    }

    @Override public void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (e() && cropEnabled && showSelection) overlay.draw(canvas);
    }

    @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        if (e()) {
            Intent request = ((CropActivity) getContext()).getIntent();
            float[] values = request.getFloatArrayExtra("QuickPic.matrix_values");
            request.removeExtra("QuickPic.matrix_values");
            if (values != null) setTransValues(values);
            else S.reset();
            j();
            centerSelection();
        }
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        return !busy && gestures != null && gestures.a(event);
    }

    @Override protected void onDetachedFromWindow() {
        if (output != null && !saving) {
            output.recycle();
            output = null;
        }
        super.onDetachedFromWindow();
    }
}
