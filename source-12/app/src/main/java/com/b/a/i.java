package com.b.a;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Picture;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.Base64;
import java.util.ArrayDeque;
import java.util.HashMap;
import org.xml.sax.Attributes;
import org.xml.sax.helpers.DefaultHandler;

/** Streams SVG presentation attributes and records platform drawing commands. */
class i extends DefaultHandler {
    private final Picture picture;
    private final ArrayDeque<Group> groups = new ArrayDeque<>();
    private final HashMap<String, f> gradients = new HashMap<>();
    private final RectF scratch = new RectF();
    final RectF geometryBounds = new RectF(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY,
        Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY);
    RectF explicitBounds;
    Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Canvas canvas;
    private boolean inheritedFill;
    private boolean inheritedStroke;
    private float opacity = 1f;
    private float dpi = d.a;
    private Integer tint;
    private int hiddenDepth, boundsDepth, definitionsDepth;
    private f gradient;
    private j text;

    private static final class Group {
        final Paint fill, stroke;
        final boolean inheritedFill, inheritedStroke;
        final float opacity;
        final int hiddenDepth, boundsDepth;
        Group(i renderer) {
            fill = new Paint(renderer.fill);
            stroke = new Paint(renderer.stroke);
            inheritedFill = renderer.inheritedFill;
            inheritedStroke = renderer.inheritedStroke;
            opacity = renderer.opacity;
            hiddenDepth = renderer.hiddenDepth;
            boundsDepth = renderer.boundsDepth;
        }
    }

    i(Picture picture) {
        this.picture = picture;
        stroke.setStyle(Paint.Style.STROKE);
        fill.setStyle(Paint.Style.FILL);
    }

    public void a(float dpi) { this.dpi = dpi; }
    public void a(Integer tint) { this.tint = tint; }

    Float a(String key, Attributes attrs, Float fallback) {
        String raw = d.a(key, attrs);
        if (raw == null) return fallback;
        int length = raw.length();
        if (raw.endsWith("%")) {
            float part = Float.parseFloat(raw.substring(0, length - 1));
            if (canvas == null) return fallback;
            if (key.indexOf('x') >= 0 || key.equals("width")) return canvas.getWidth() / 100f * part;
            if (key.indexOf('y') >= 0 || key.equals("height")) return canvas.getHeight() / 100f * part;
            return (canvas.getHeight() + canvas.getWidth()) / 2f * part;
        }
        if (length < 2) return Float.valueOf(raw);
        String unit = raw.substring(length - 2);
        float multiplier;
        switch (unit) {
            case "px": multiplier = 1; break;
            case "pt": multiplier = dpi / 72f; break;
            case "pc": multiplier = dpi / 6f; break;
            case "cm": multiplier = dpi / 2.54f; break;
            case "mm": multiplier = dpi / 254f; break;
            case "in": multiplier = dpi; break;
            case "em": multiplier = fill.getTextSize(); break;
            case "ex": multiplier = fill.getTextSize() / 2f; break;
            default: return Float.valueOf(raw);
        }
        return Float.parseFloat(raw.substring(0, length - 2)) * multiplier;
    }

    private float value(String key, Attributes attrs) { return a(key, attrs, 0f); }

    private void save(Attributes attrs) {
        canvas.save();
        String transform = d.a("transform", attrs);
        if (transform != null) canvas.concat(d.c(transform));
    }

    private void addBounds(float x, float y, float right, float bottom) {
        geometryBounds.left = Math.min(geometryBounds.left, x);
        geometryBounds.top = Math.min(geometryBounds.top, y);
        geometryBounds.right = Math.max(geometryBounds.right, right);
        geometryBounds.bottom = Math.max(geometryBounds.bottom, bottom);
    }

    private int color(h style, int rgb, String fallbackKey) {
        Float alpha = style.d("opacity");
        if (alpha == null) alpha = style.d(fallbackKey);
        if (alpha == null) alpha = 1f;
        return (Math.round((alpha * 255f) * opacity) << 24) | rgb;
    }

    boolean fill(h style) {
        if ("none".equals(style.a("display"))) return false;
        String value = style.a("fill");
        if (value == null && inheritedFill) return fill.getColor() != 0;
        if (value != null && value.startsWith("url(#") && value.endsWith(")")) {
            f shader = gradients.get(value.substring(5, value.length() - 1));
            if (shader != null) {
                fill.setShader(shader.a());
                return true;
            }
        }
        fill.setShader(null);
        if (value == null) fill.setColor(tint == null ? 0xff000000 : tint);
        else if ("none".equalsIgnoreCase(value)) fill.setColor(0);
        else {
            Integer color = style.c("fill");
            fill.setColor(color(style, color == null ? 0xff000000 : color, "fill-opacity"));
        }
        return true;
    }

    boolean stroke(h style) {
        if ("none".equals(style.a("display"))) return false;
        Float width = style.d("stroke-width");
        if (width != null) stroke.setStrokeWidth(width);
        if (stroke.getStrokeWidth() <= 0f) return false;
        String cap = style.a("stroke-linecap"), join = style.a("stroke-linejoin");
        if ("round".equals(cap)) stroke.setStrokeCap(Paint.Cap.ROUND);
        else if ("square".equals(cap)) stroke.setStrokeCap(Paint.Cap.SQUARE);
        else if ("butt".equals(cap)) stroke.setStrokeCap(Paint.Cap.BUTT);
        if ("round".equals(join)) stroke.setStrokeJoin(Paint.Join.ROUND);
        else if ("bevel".equals(join)) stroke.setStrokeJoin(Paint.Join.BEVEL);
        else if ("miter".equals(join)) stroke.setStrokeJoin(Paint.Join.MITER);
        String pattern = style.a("stroke-dasharray");
        if ("none".equals(pattern)) stroke.setPathEffect(null);
        else if (pattern != null) {
            g parts = d.numbers(pattern);
            int count = parts.size();
            if (count > 0) {
                float[] cycle = new float[count % 2 == 0 ? count : count * 2];
                float period = 0;
                for (int n = 0; n < cycle.length; n++) period += cycle[n] = parts.get(n % count);
                Float offset = style.d("stroke-dashoffset");
                stroke.setPathEffect(new DashPathEffect(cycle, offset == null || period == 0 ? 0f : offset % period));
            }
        }
        String value = style.a("stroke");
        if (value == null) {
            if (inheritedStroke) return stroke.getColor() != 0;
            stroke.setColor(width != null && tint != null ? tint : 0);
            return width != null && tint != null;
        }
        Integer rgb = "none".equalsIgnoreCase(value) ? null : style.c("stroke");
        stroke.setColor(rgb == null ? 0 : color(style, rgb, "stroke-opacity"));
        return rgb != null;
    }

    void font(Attributes attrs, Paint paint) {
        Float size = a("font-size", attrs, (Float) null);
        if (size != null) paint.setTextSize(size);
        String anchor = d.a("text-anchor", attrs);
        if (anchor != null)
            paint.setTextAlign("middle".equals(anchor) ? Paint.Align.CENTER : "end".equals(anchor) ? Paint.Align.RIGHT : Paint.Align.LEFT);
        String family = d.a("font-family", attrs), style = d.a("font-style", attrs), weight = d.a("font-weight", attrs);
        if (family != null || style != null || weight != null)
            paint.setTypeface(Typeface.create(family,
                ("italic".equals(style) ? Typeface.ITALIC : 0) | ("bold".equals(weight) ? Typeface.BOLD : 0)));
    }

    private void group(Attributes attrs) {
        groups.push(new Group(this));
        if (boundsDepth != 0 || "bounds".equalsIgnoreCase(d.a("id", attrs))) boundsDepth++;
        if (hiddenDepth != 0 || "none".equals(d.a("display", attrs))) hiddenDepth++;
        save(attrs);
        h style = new h(attrs);
        Float alpha = a("opacity", attrs, (Float) null);
        if (alpha != null) opacity *= alpha;
        font(attrs, fill);
        font(attrs, stroke);
        fill(style);
        stroke(style);
        inheritedFill |= style.a("fill") != null;
        inheritedStroke |= style.a("stroke") != null;
    }

    private void beginGradient(String tag, Attributes attrs) {
        f next = new f();
        next.linear = tag.equals("linearGradient");
        next.id = d.a("id", attrs);
        String href = d.a("href", attrs);
        if (href != null) next.href = href.startsWith("#") ? href.substring(1) : href;
        if (next.linear) {
            next.x1 = value("x1", attrs); next.y1 = value("y1", attrs);
            next.x2 = value("x2", attrs); next.y2 = value("y2", attrs);
        } else {
            next.cx = value("cx", attrs); next.cy = value("cy", attrs);
            next.radius = value("r", attrs);
        }
        String transform = d.a("gradientTransform", attrs);
        if (transform != null) next.matrix = d.c(transform);
        gradient = next;
    }

    @Override public void startElement(String uri, String tag, String qualified, Attributes attrs) {
        if (tag.isEmpty()) tag = qualified;
        if (!inheritedFill) fill.setAlpha(255);
        if (!inheritedStroke) stroke.setAlpha(255);
        if ("svg".equals(tag)) {
            int w = (int) Math.ceil(value("width", attrs)), h = (int) Math.ceil(value("height", attrs));
            if (w == 0 || h == 0) {
                RectF box = d.d(d.a("viewBox", attrs));
                if (box != null && !box.isEmpty()) { w = Math.round(box.width()); h = Math.round(box.height()); }
            }
            canvas = picture.beginRecording(w, h);
            return;
        }
        if ("defs".equals(tag)) { definitionsDepth++; return; }
        if (definitionsDepth > 0 || canvas == null) return;
        if ("linearGradient".equals(tag) || "radialGradient".equals(tag)) {
            beginGradient(tag, attrs);
            return;
        }
        if ("stop".equals(tag) && gradient != null) {
            h style = new h(attrs);
            String rgba = style.a("stop-color");
            int color = rgba == null ? 0xff000000 : Integer.parseInt(rgba.startsWith("#") ? rgba.substring(1) : rgba, 16);
            Float alpha = style.d("stop-opacity");
            gradient.offsets.add(value("offset", attrs));
            gradient.colors.add(color | (alpha == null ? 0xff000000 : Math.round(alpha * 255f) << 24));
            return;
        }
        if ("g".equals(tag)) { group(attrs); return; }
        if (boundsDepth > 0) {
            if ("rect".equals(tag)) {
                float x = value("x", attrs), y = value("y", attrs);
                explicitBounds = new RectF(x, y, x + value("width", attrs), y + value("height", attrs));
            }
            return;
        }
        if (hiddenDepth > 0) return;
        if ("text".equals(tag)) { save(attrs); text = new j(this, attrs); return; }
        switch (tag) {
            case "image": image(attrs); return;
            case "path": case "polygon": case "polyline":
            case "circle": case "ellipse": case "line": case "rect":
                shape(tag, attrs);
                break;
            default: break;
        }
    }

    private void shape(String tag, Attributes attrs) {
        h style = new h(attrs);
        if ("none".equals(style.a("display"))) return;
        save(attrs);
        try {
            boolean drawFill = !tag.equals("line") && fill(style);
            switch (tag) {
                case "rect": {
                    float x = value("x", attrs), y = value("y", attrs);
                    float right = x + value("width", attrs), bottom = y + value("height", attrs);
                    float rx = value("rx", attrs), ry = value("ry", attrs);
                    if (drawFill) {
                        addBounds(x, y, right, bottom);
                        rect(x, y, right, bottom, rx, ry, fill);
                    }
                    if (stroke(style)) rect(x, y, right, bottom, rx, ry, stroke);
                    break;
                }
                case "circle": case "ellipse": {
                    Float x = a("cx", attrs, (Float) null), y = a("cy", attrs, (Float) null);
                    boolean round = "circle".equals(tag);
                    Float rx = a(round ? "r" : "rx", attrs, (Float) null);
                    Float ry = round ? rx : a("ry", attrs, (Float) null);
                    if (x == null || y == null || rx == null || ry == null) break;
                    scratch.set(x - rx, y - ry, x + rx, y + ry);
                    if (drawFill) {
                        addBounds(scratch.left, scratch.top, scratch.right, scratch.bottom);
                        if (round) canvas.drawCircle(x, y, rx, fill); else canvas.drawOval(scratch, fill);
                    }
                    if (stroke(style)) {
                        if (round) canvas.drawCircle(x, y, rx, stroke); else canvas.drawOval(scratch, stroke);
                    }
                    break;
                }
                case "line": {
                    if (stroke(style)) {
                        float x = value("x1", attrs), y = value("y1", attrs),
                              endX = value("x2", attrs), endY = value("y2", attrs);
                        addBounds(x, y, x, y);
                        addBounds(endX, endY, endX, endY);
                        canvas.drawLine(x, y, endX, endY, stroke);
                    }
                    break;
                }
                default: {
                    Path path = tag.equals("path") ? d.e(d.a("d", attrs)) : polygon(attrs, tag.equals("polygon"));
                    if (path == null) break;
                    if (drawFill) {
                        path.computeBounds(scratch, false);
                        addBounds(scratch.left, scratch.top, scratch.right, scratch.bottom);
                        canvas.drawPath(path, fill);
                    }
                    if (stroke(style)) canvas.drawPath(path, stroke);
                }
            }
        } finally {
            canvas.restore();
        }
    }

    private void rect(float x, float y, float right, float bottom, float rx, float ry, Paint paint) {
        if (rx > 0 || ry > 0) {
            scratch.set(x, y, right, bottom);
            canvas.drawRoundRect(scratch, rx, ry, paint);
        } else {
            canvas.drawRect(x, y, right, bottom, paint);
        }
    }

    private Path polygon(Attributes attrs, boolean closed) {
        g values = d.b("points", attrs);
        if (values == null || values.size() < 2) return null;
        Path path = new Path();
        path.moveTo(values.get(0), values.get(1));
        for (int n = 2; n + 1 < values.size(); n += 2) path.lineTo(values.get(n), values.get(n + 1));
        if (closed) path.close();
        return path;
    }

    private void image(Attributes attrs) {
        String href = d.a("href", attrs);
        if (href == null || !href.startsWith("data") || !href.contains("base64")) return;
        byte[] bytes = Base64.decode(href.substring(href.indexOf(',') + 1), Base64.DEFAULT);
        Bitmap image = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        if (image == null) return;
        save(attrs);
        try {
            float x = value("x", attrs), y = value("y", attrs);
            scratch.set(x, y, x + value("width", attrs), y + value("height", attrs));
            addBounds(x, y, scratch.right, scratch.bottom);
            canvas.clipRect(scratch);
            canvas.drawBitmap(image, null, scratch, new Paint(3));
        } finally {
            canvas.restore();
        }
    }

    @Override public void characters(char[] value, int start, int length) {
        if (text != null) text.a(value, start, length);
    }

    @Override public void endElement(String uri, String tag, String qualified) {
        if (tag.isEmpty()) tag = qualified;
        if ("defs".equals(tag)) { definitionsDepth--; return; }
        if (definitionsDepth > 0) return;
        if ("svg".equals(tag)) {
            picture.endRecording();
        } else if ("g".equals(tag)) {
            canvas.restore();
            Group prior = groups.pop();
            stroke = prior.stroke; fill = prior.fill;
            inheritedFill = prior.inheritedFill; inheritedStroke = prior.inheritedStroke;
            opacity = prior.opacity;
            hiddenDepth = prior.hiddenDepth; boundsDepth = prior.boundsDepth;
        } else if ("text".equals(tag) && hiddenDepth == 0 && boundsDepth == 0 && text != null) {
            text.a(canvas);
            text.b();
            text = null;
            canvas.restore();
        } else if (("linearGradient".equals(tag) || "radialGradient".equals(tag)) && gradient != null) {
            f parent = gradients.get(gradient.href);
            if (parent != null) gradient = parent.a(gradient);
            if (gradient.id != null) gradients.put(gradient.id, gradient);
            gradient = null;
        }
    }
}
