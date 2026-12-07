package com.b.a;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.parsers.SAXParserFactory;
import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.XMLReader;
import android.content.res.Resources;
import android.graphics.Matrix;
import android.graphics.Path;
import android.graphics.Picture;
import android.graphics.RectF;
import com.alensw.jni.SvgPath;

/** Local vector resource loading and the legacy Android matrix convention. */
public class d {
    static float a = 72f;
    private static final Pattern TRANSFORM = Pattern.compile("([a-zA-Z]+)\\(([^)]*)\\)");
    private static final Pattern NUMBER = Pattern.compile("[+-]?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)(?:[eE][+-]?[0-9]+)?");

    public static b a(Resources resources, int id) {
        return parse(resources.openRawResource(id), null, resources.getDisplayMetrics().densityDpi);
    }

    public static b a(Resources resources, int id, int tint) {
        return parse(resources.openRawResource(id), tint, resources.getDisplayMetrics().densityDpi);
    }

    public static b a(String svg) {
        return parse(new ByteArrayInputStream(svg.getBytes(StandardCharsets.UTF_8)), null, a);
    }

    static XMLReader xml(i handler) throws Exception {
        SAXParserFactory factory = SAXParserFactory.newInstance();
        factory.setNamespaceAware(true);
        XMLReader reader = factory.newSAXParser().getXMLReader();
        reader.setContentHandler(handler);
        reader.setEntityResolver((publicId, systemId) -> new InputSource(new java.io.StringReader("")));
        return reader;
    }

    private static b parse(InputStream raw, Integer tint, float dpi) {
        try (InputStream input = new BufferedInputStream(raw)) {
            Picture picture = new Picture();
            i renderer = new i(picture);
            renderer.a(tint);
            renderer.a(dpi);
            xml(renderer).parse(new InputSource(input));
            b result = new b(picture, renderer.explicitBounds);
            if (!Float.isInfinite(renderer.geometryBounds.top)) result.a(renderer.geometryBounds);
            return result;
        } catch (Exception failure) {
            throw new c(failure);
        }
    }

    public static String b(String s) {
        return s.replace("\"", "&quot;").replace("'", "&apos").replace("<", "&lt;")
            .replace(">", "&gt;").replace("&", "&amp;");
    }

    static String a(String key, Attributes attributes) {
        for (int i = 0; i < attributes.getLength(); i++)
            if (key.equals(attributes.getLocalName(i)) || key.equals(attributes.getQName(i)))
                return attributes.getValue(i);
        return null;
    }

    static g b(String key, Attributes attributes) {
        String value = a(key, attributes);
        return value == null ? null : numbers(value);
    }

    static g numbers(String values) {
        ArrayList<Float> result = new ArrayList<>();
        Matcher match = NUMBER.matcher(values);
        int end = 0;
        while (match.find()) {
            if (!values.substring(end, match.start()).matches("[\\s,]*")) break;
            result.add(Float.valueOf(match.group()));
            end = match.end();
        }
        return new g(result, end);
    }

    static Matrix c(String s) {
        Matrix result = new Matrix();
        if (s == null) return result;
        Matcher match = TRANSFORM.matcher(s);
        while (match.find()) {
            g args = numbers(match.group(2));
            int size = args.size();
            if (size == 0) continue;
            float x = args.get(0);
            switch (match.group(1)) {
                case "matrix":
                    if (size == 6) {
                        Matrix affine = new Matrix();
                        affine.setValues(new float[]{x,args.get(2),args.get(4),args.get(1),args.get(3),args.get(5),0,0,1});
                        result.preConcat(affine);
                    }
                    break;
                case "translate": result.preTranslate(x, size > 1 ? args.get(1) : 0); break;
                case "scale": result.preScale(x, size > 1 ? args.get(1) : x); break;
                case "skewX": result.preSkew((float) Math.tan(x), 0); break;
                case "skewY": result.preSkew(0, (float) Math.tan(x)); break;
                case "rotate":
                    float pivotX = size > 2 ? args.get(1) : 0f, pivotY = size > 2 ? args.get(2) : 0f;
                    result.preTranslate(pivotX, pivotY);
                    result.preRotate(x);
                    result.preTranslate(-pivotX, -pivotY);
                    break;
                default: break;
            }
        }
        return result;
    }

    static RectF d(String s) {
        if (s == null) return null;
        g values = numbers(s);
        return values.size() < 4 ? null : new RectF(values.get(0), values.get(1), values.get(2), values.get(3));
    }

    static Path e(String s) { return SvgPath.parse(s); }
}
