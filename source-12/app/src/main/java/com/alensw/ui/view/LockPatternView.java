package com.alensw.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.view.animation.AnimationUtils;
import android.view.animation.Interpolator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Nine-cell input grid with the original hit boxes, interpolation, and accessible hover mapping. */
public class LockPatternView extends View {
    private static final float HIT_SIZE = 0.6f, PRESSED_SCALE = 2.3333333f, UNSET = Float.MIN_VALUE;
    private final ap[][] cells = new ap[3][3];
    private final boolean[][] selected = new boolean[3][3];
    private final ArrayList<ao> pattern = new ArrayList<>(9);
    private final Paint dots = new Paint(5), lines = new Paint(5);
    private final Rect oldDirty = new Rect(), newDirty = new Rect();
    private final Path linePath = new Path();
    private final Interpolator normal, arrive;
    private final float diameter, lineWidth;
    private final int ink;
    private aq listener;
    private boolean stealth, drawing;
    private float x = -1f, y = -1f, columnWidth, rowHeight;

    public LockPatternView(Context context) { this(context, null); }

    public LockPatternView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setClickable(true);
        TypedValue value = new TypedValue();
        context.getTheme().resolveAttribute(android.R.attr.textColorPrimary, value, true);
        ink = getResources().getColor(value.resourceId);
        float density = getResources().getDisplayMetrics().density;
        diameter = density * 12f;
        lineWidth = density * 3f;
        lines.setColor(ink);
        lines.setStyle(Paint.Style.STROKE);
        lines.setStrokeJoin(Paint.Join.ROUND);
        lines.setStrokeCap(Paint.Cap.ROUND);
        lines.setStrokeWidth(lineWidth);
        for (int row = 0; row < 3; row++)
            for (int column = 0; column < 3; column++) cells[row][column] = new ap();
        normal = AnimationUtils.loadInterpolator(context, android.R.interpolator.fast_out_slow_in);
        arrive = AnimationUtils.loadInterpolator(context, android.R.interpolator.linear_out_slow_in);
    }

    public static String a(List<ao> cells) {
        if (cells == null) return "";
        StringBuilder key = new StringBuilder(cells.size());
        for (ao cell : cells) key.append((char) ('a' + cell.a() * 3 + cell.b()));
        return key.toString();
    }

    public ap[][] getCellStates() { return cells; }
    public void setInStealthMode(boolean enabled) { stealth = enabled; }
    public void setOnPatternListener(aq listener) { this.listener = listener; }
    public void setTactileFeedbackEnabled(boolean enabled) { /* The legacy switch was not used in the drawing path. */ }

    private float centerX(int col) { return getPaddingLeft() + col * columnWidth + columnWidth / 2f; }
    private float centerY(int row) { return getPaddingTop() + row * rowHeight + rowHeight / 2f; }

    private static int hit(float position, float step, int padding) {
        float inside = step * HIT_SIZE, first = (step - inside) / 2f + padding;
        for (int i = 0; i < 3; i++) {
            float start = first + i * step;
            if (position >= start && position <= start + inside) return i;
        }
        return -1;
    }

    private void activate(ao cell) {
        selected[cell.a][cell.b] = true;
        pattern.add(cell);
        if (!stealth) animate(cell);
        if (listener != null) listener.a(pattern);
    }

    private ao detect(float x, float y) {
        int row = hit(y, rowHeight, getPaddingTop());
        int col = hit(x, columnWidth, getPaddingLeft());
        if (row < 0 || col < 0 || selected[row][col]) return null;
        if (!pattern.isEmpty()) {
            ao previous = pattern.get(pattern.size() - 1);
            int deltaRow = row - previous.a, deltaCol = col - previous.b;
            int betweenRow = previous.a, betweenCol = previous.b;
            if (Math.abs(deltaRow) == 2 && Math.abs(deltaCol) != 1) betweenRow += deltaRow / 2;
            if (Math.abs(deltaCol) == 2 && Math.abs(deltaRow) != 1) betweenCol += deltaCol / 2;
            if (!selected[betweenRow][betweenCol]) activate(ao.a(betweenRow, betweenCol));
        }
        ao cell = ao.a(row, col);
        activate(cell);
        return cell;
    }

    private void animateScale(ap state, float from, float to, long duration, Interpolator timing, Runnable next) {
        new bt(this, timing) {
            @Override public void a(float fraction) { state.a = from + (to - from) * fraction; invalidate(); }
            @Override public void b() { if (next != null) next.run(); }
        }.a(duration, true);
    }

    private void animate(ao cell) {
        ap state = cells[cell.a][cell.b];
        animateScale(state, 1f, PRESSED_SCALE, 96L, arrive,
            () -> animateScale(state, PRESSED_SCALE, 1f, 192L, normal, null));
        float startX = x, startY = y, endX = centerX(cell.b), endY = centerY(cell.a);
        bt segment = new bt(this, normal) {
            @Override public void a(float fraction) {
                state.d = (1f - fraction) * startX + endX * fraction;
                state.e = (1f - fraction) * startY + endY * fraction;
                invalidate();
            }
            @Override public void b() { state.f = null; }
        };
        segment.a(100L, true);
        state.f = segment;
    }

    public void a() {
        pattern.clear();
        for (boolean[] row : selected) Arrays.fill(row, false);
        invalidate();
    }

    private void down(MotionEvent event) {
        a();
        float px = event.getX(), py = event.getY();
        // The current position is committed after adding the point, as on move.
        ao point = detect(px, py);
        if (point != null) {
            drawing = true;
            if (listener != null) listener.a();
            float cx = centerX(point.b), cy = centerY(point.a);
            invalidate((int) (cx - columnWidth / 2), (int) (cy - rowHeight / 2),
                       (int) (cx + columnWidth / 2), (int) (cy + rowHeight / 2));
        } else if (drawing) {
            drawing = false;
            if (listener != null) listener.b();
        }
        x = px; y = py;
    }

    private void move(MotionEvent event) {
        int history = event.getHistorySize();
        newDirty.setEmpty();
        boolean changed = false;
        for (int i = 0; i <= history; i++) {
            float px = i < history ? event.getHistoricalX(i) : event.getX();
            float py = i < history ? event.getHistoricalY(i) : event.getY();
            ao added = detect(px, py);
            if (added != null && pattern.size() == 1) {
                drawing = true;
                if (listener != null) listener.a();
            }
            changed |= px != x || py != y;
            if (!drawing || pattern.isEmpty()) continue;
            ao last = pattern.get(pattern.size() - 1);
            float lx = centerX(last.b), ly = centerY(last.a);
            float left = Math.min(px, lx) - lineWidth, right = Math.max(px, lx) + lineWidth;
            float top = Math.min(py, ly) - lineWidth, bottom = Math.max(py, ly) + lineWidth;
            if (added != null) {
                float cx = centerX(added.b), cy = centerY(added.a);
                left = Math.min(left, cx - columnWidth / 2);
                right = Math.max(right, cx + columnWidth / 2);
                top = Math.min(top, cy - rowHeight / 2);
                bottom = Math.max(bottom, cy + rowHeight / 2);
            }
            newDirty.union(Math.round(left), Math.round(top), Math.round(right), Math.round(bottom));
        }
        x = event.getX(); y = event.getY();
        if (changed) {
            oldDirty.union(newDirty);
            invalidate(oldDirty);
            oldDirty.set(newDirty);
        }
    }

    private void up() {
        if (pattern.isEmpty()) return;
        drawing = false;
        for (ap[] row : cells) for (ap state : row) {
            if (state.f != null) {
                state.f.c();
                state.d = state.e = UNSET;
            }
        }
        if (listener != null) listener.b(pattern);
        invalidate();
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (!isEnabled()) return false;
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN: down(event); return true;
            case MotionEvent.ACTION_MOVE: move(event); return true;
            case MotionEvent.ACTION_UP: up(); return true;
            case MotionEvent.ACTION_CANCEL:
                if (drawing) {
                    drawing = false;
                    a();
                    if (listener != null) listener.b();
                }
                return true;
            default: return false;
        }
    }

    private void line(Canvas canvas, float x0, float y0, float x1, float y1) {
        linePath.rewind();
        linePath.moveTo(x0, y0);
        linePath.lineTo(x1, y1);
        canvas.drawPath(linePath, lines);
    }

    @Override protected void onDraw(Canvas canvas) {
        for (int row = 0; row < 3; row++) for (int col = 0; col < 3; col++) {
            ap state = cells[row][col];
            dots.setColor(ink);
            dots.setAlpha((int) (255f * state.c));
            canvas.drawCircle((int) centerX(col), state.b + (int) centerY(row), state.a * diameter / 2f, dots);
        }
        if (stealth) return;
        lines.setColor(ink);
        float previousX = 0f, previousY = 0f;
        boolean linked = false;
        for (ao point : pattern) {
            if (!selected[point.a][point.b]) break;
            ap state = cells[point.a][point.b];
            float cx = centerX(point.b), cy = centerY(point.a);
            if (linked) {
                boolean animated = state.d != UNSET && state.e != UNSET;
                line(canvas, previousX, previousY, animated ? state.d : cx, animated ? state.e : cy);
            }
            previousX = cx; previousY = cy; linked = true;
        }
        if (drawing && linked) {
            float dx = x - previousX, dy = y - previousY;
            float distance = (float) Math.sqrt(dx * dx + dy * dy);
            float alpha = Math.min(1f, Math.max(0f, (distance / columnWidth - 0.3f) * 4f));
            lines.setAlpha((int) (alpha * 255f));
            line(canvas, previousX, previousY, x, y);
        }
    }

    @Override public boolean onHoverEvent(MotionEvent event) {
        AccessibilityManager manager = (AccessibilityManager) getContext().getSystemService(Context.ACCESSIBILITY_SERVICE);
        if (manager != null && manager.isTouchExplorationEnabled()) {
            int original = event.getAction();
            if (original == MotionEvent.ACTION_HOVER_ENTER) event.setAction(MotionEvent.ACTION_DOWN);
            else if (original == MotionEvent.ACTION_HOVER_MOVE) event.setAction(MotionEvent.ACTION_MOVE);
            else if (original == MotionEvent.ACTION_HOVER_EXIT) event.setAction(MotionEvent.ACTION_UP);
            onTouchEvent(event);
            event.setAction(original);
        }
        return super.onHoverEvent(event);
    }

    private static int measureDimension(int spec, int suggested) {
        int size = MeasureSpec.getSize(spec), mode = MeasureSpec.getMode(spec);
        if (mode == MeasureSpec.AT_MOST) return Math.max(size, suggested);
        return mode == MeasureSpec.UNSPECIFIED ? suggested : size;
    }

    @Override protected void onMeasure(int width, int height) {
        int w = measureDimension(width, getSuggestedMinimumWidth()), h = measureDimension(height, getSuggestedMinimumHeight());
        setMeasuredDimension(w, Math.min(w, h));
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        columnWidth = (w - getPaddingLeft() - getPaddingRight()) / 3f;
        rowHeight = (h - getPaddingTop() - getPaddingBottom()) / 3f;
    }
}
