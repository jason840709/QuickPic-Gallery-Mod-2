package com.alensw.jni;

import android.graphics.Path;
import android.graphics.RectF;

/** Replays one native geometry packet against the platform path. */
public final class SvgPath {
    static { System.loadLibrary("rust_quickpic"); }
    private SvgPath() { }

    public static Path parse(String text) {
        float[] commands = nativeCommands(text);
        if (commands == null) throw new IllegalArgumentException("Malformed SVG path");
        Path path = new Path();
        RectF oval = null;
        for (int i = 0; i < commands.length;) {
            switch ((int) commands[i++]) {
                case 0: path.moveTo(commands[i++], commands[i++]); break;
                case 1: path.lineTo(commands[i++], commands[i++]); break;
                case 2: path.rLineTo(commands[i++], commands[i++]); break;
                case 3: path.rMoveTo(commands[i++], commands[i++]); break;
                case 4: path.cubicTo(commands[i++], commands[i++], commands[i++], commands[i++], commands[i++], commands[i++]); break;
                case 5: path.close(); break;
                case 6:
                    if (oval == null) oval = new RectF();
                    oval.set(commands[i++], commands[i++], commands[i++], commands[i++]);
                    path.addArc(oval, commands[i++], commands[i++]); break;
                default: throw new IllegalStateException("Unrecognized SVG path opcode");
            }
        }
        return path;
    }

    private static native float[] nativeCommands(String source);
}
