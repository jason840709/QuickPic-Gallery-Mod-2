package io.github.jason840709.quickpic;

import android.app.WallpaperManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Message;
import com.alensw.b.c.f;
import com.alensw.b.h.c;
import com.alensw.b.h.j;
import com.alensw.b.h.n;
import com.alensw.b.l.b;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Locale;

/** Worker for crop bitmap output and publication. Retains Android bitmap and resolver ownership. */
final class x implements Runnable {
    final q viewport;
    final boolean sharing;
    private final RectF selection;
    private final Matrix fullMatrix, previewMatrix;
    private final Context context;
    private final ContentResolver resolver;
    private final int action;

    x(q viewport, RectF selection, Matrix fullMatrix, Matrix previewMatrix, boolean sharing,
            Context context, ContentResolver resolver, int action) {
        this.viewport = viewport;
        this.selection = selection;
        this.fullMatrix = fullMatrix;
        this.previewMatrix = previewMatrix;
        this.sharing = sharing;
        this.context = context;
        this.resolver = resolver;
        this.action = action;
    }

    private boolean render() {
        float[] values = new float[9];
        fullMatrix.getValues(values);
        float scale = j.a(values);
        if (scale <= 0 || selection.isEmpty()) return false;
        int width = viewport.outputWidth > 0 ? viewport.outputWidth
                : Math.round(viewport.outputScale * selection.width() / scale);
        int height = viewport.outputHeight > 0 ? viewport.outputHeight
                : Math.round(viewport.outputScale * selection.height() / scale);
        if (viewport.output != null) {
            if (viewport.output.getWidth() == width && viewport.output.getHeight() == height)
                viewport.output.eraseColor(0);
            else {
                viewport.output.recycle();
                viewport.output = null;
            }
        }
        if (viewport.output == null && !viewport.allocateOutput(width, height)) return false;
        j picture = viewport.getFullPicture();
        if (picture == null) return false;
        try {
            Canvas canvas = new Canvas(viewport.output);
            Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
            float outputScale = viewport.output.getWidth() / selection.width();
            canvas.scale(outputScale, outputScale);
            canvas.translate(-selection.left, -selection.top);
            if (picture instanceof n) {
                j preview = viewport.getPicture();
                if (preview != null) {
                    try { preview.a(canvas, previewMatrix, null, null, paint, false); }
                    finally { preview.m(); }
                }
                drawTiles((n) picture, canvas, paint, n.a((1f / scale) / outputScale, 1f));
            } else picture.a(canvas, fullMatrix, null, null, paint, false);
            return true;
        } finally {
            picture.m();
        }
    }

    private void drawTiles(n picture, Canvas canvas, Paint paint, int level) {
        Matrix transform = new Matrix();
        if (!fullMatrix.invert(transform)) return;
        RectF source = new RectF(selection);
        transform.mapRect(source);
        int sample = 1 << level;
        int tileSize = com.alensw.b.h.m.b << level;
        int shift = level + com.alensw.b.h.m.a;
        int left = (Math.max((int) Math.floor(source.left), 0) >> shift) << shift;
        int top = (Math.max((int) Math.floor(source.top), 0) >> shift) << shift;
        int right = Math.min((int) Math.ceil(source.right), picture.e());
        int bottom = Math.min((int) Math.ceil(source.bottom), picture.f());
        com.alensw.b.h.a options = new com.alensw.b.h.a();
        Rect region = new Rect();
        for (int y = top; y < bottom; y += tileSize) {
            for (int x = left; x < right; x += tileSize) {
                region.set(x, y, x + tileSize, y + tileSize);
                options.inSampleSize = sample;
                Bitmap tile = picture.a(region, options);
                if (tile == null) continue;
                try {
                    transform.setScale(sample, sample);
                    transform.postTranslate(region.left, region.top);
                    transform.postConcat(fullMatrix);
                    canvas.drawBitmap(tile, transform, paint);
                } finally {
                    n.b(tile);
                }
            }
        }
    }

    private String chooseExtension(String path) {
        if (viewport.format != null) return viewport.format.toString().toLowerCase(Locale.ENGLISH);
        String extension = b.a(path, true);
        if ("png".equals(extension) || "bmp".equals(extension)) {
            viewport.format = Bitmap.CompressFormat.PNG;
            return "png";
        }
        viewport.format = Bitmap.CompressFormat.JPEG;
        return "jpg";
    }

    private OutputStream open(Uri uri, File file) throws IOException {
        try {
            return resolver.openOutputStream(uri);
        } catch (IOException | RuntimeException denied) {
            if (file == null) throw denied;
            return b.e(file);
        }
    }

    boolean write(Intent result) throws IOException {
        Uri source = viewport.getPictureUri(), target = viewport.destination;
        File file = null;
        if (target == null) {
            String path = viewport.sourcePath != null ? viewport.sourcePath : source == null ? null : source.getPath();
            if (path == null) return false;
            String extension = chooseExtension(path);
            file = sharing ? com.alensw.b.c.b.c(context, path) : b.a(new File(path), "." + extension);
            if (file == null) return false;
            b.c(file);
            target = Uri.fromFile(file);
            result.setDataAndType(target, "image/" + extension);
        }
        OutputStream stream = open(target, file);
        if (stream == null) return false;
        if (viewport.format == null) viewport.format = Bitmap.CompressFormat.JPEG;
        try (BufferedOutputStream buffer = new BufferedOutputStream(stream)) {
            if (!viewport.output.compress(viewport.format, 90, buffer)) return false;
        }
        if (file != null) {
            if (source != null) copyMetadata(source, file);
            if (viewport.sourceTime != 0) file.setLastModified(viewport.sourceTime);
        }
        return true;
    }

    private void copyMetadata(Uri uri, File file) {
        f source = f.a(resolver, uri);
        if (source == null) return;
        try {
            c metadata = c.a(source, true);
            if (metadata == null) return;
            try {
                f destination = b.d(file);
                if (destination == null) return;
                try { metadata.a(destination); }
                finally { destination.h(); }
            } finally {
                metadata.a();
            }
        } finally {
            source.h();
        }
    }

    @Override public void run() {
        Intent result = new Intent();
        Message completed = viewport.handler.obtainMessage(CropActivity.OUTPUT_READY, action, 0, result);
        try {
            if (render()) {
                if (viewport.returnBitmap) {
                    result.putExtra("data", viewport.output);
                    viewport.output = null;
                    completed.arg2 = 1;
                } else if (viewport.wallpaper) {
                    WallpaperManager.getInstance(context).setBitmap(viewport.output);
                    completed.arg2 = 1;
                } else completed.arg2 = write(result) ? 1 : 0;
            }
        } catch (Exception | OutOfMemoryError failure) {
            android.util.Log.w("CropActivity", "Could not export crop", failure);
        } finally {
            viewport.handler.post(new y(this, completed));
        }
    }
}
