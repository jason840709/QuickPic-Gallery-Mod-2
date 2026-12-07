package com.alensw.ui.view;

import android.content.Context;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.alensw.b.l.b;
import com.alensw.ui.activity.ao;
import io.quickpic.eink.R;
import java.io.File;

/** Breadcrumb view for storage navigation. Maintains the active path and forwards clicks to its controller. */
public class PathBar extends HorizontalScrollView {
    /** Legacy name for the root breadcrumb's path. */
    public static final File a = new File(File.separator);

    private File path = a;
    private OnClickListener pathListener;
    private final int minLabelWidth;
    private final int maxLabelWidth;
    private final int labelColor;
    private final LinearLayout strip;
    private final LinearLayout.LayoutParams labelParams =
            new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT);
    private final OnClickListener ancestorClick = this::selectAncestor;

    public PathBar(Context context) {
        this(context, null);
    }

    public PathBar(Context context, AttributeSet attributes) {
        super(context, attributes);
        DisplayMetrics metrics = getResources().getDisplayMetrics();
        minLabelWidth = (int) (metrics.density * 8f);
        maxLabelWidth = Math.min(metrics.widthPixels, metrics.heightPixels) * 3 / 4;
        labelColor = ao.b(context, android.R.attr.textColorPrimary);
        strip = new LinearLayout(context);
        strip.setGravity(Gravity.CENTER_VERTICAL);
        addView(strip);
        setHorizontalScrollBarEnabled(false);
        setPath(a);
    }

    @Override
    public void setOnClickListener(OnClickListener listener) {
        pathListener = listener;
    }

    public File getPath() {
        return path;
    }
    /** Trim existing crumbs when moving to an ancestor, or rebuild the breadcrumbs for a different branch. */
    public void setPath(File newPath) {
        if (newPath == null) {
            return;
        }
        int childCount = strip.getChildCount();
        if (path.equals(newPath) && childCount > 0) {
            return;
        }
        String newPathString = newPath.getPath();
        if (path.getPath().startsWith(b.e(newPathString)) && childCount > 0) {
            trimToAncestor(newPathString.length(), childCount);
        } else {
            rebuildBreadcrumbs(newPath);
        }
        path = newPath;
        post(this::scrollToEnd);
    }

    private void selectAncestor(View crumb) {
        Object tag = crumb.getTag();
        if (tag != null) {
            setPath((File) tag);
            if (pathListener != null) {
                pathListener.onClick(crumb);
            }
        }
    }

    private void rebuildBreadcrumbs(File newPath) {
        strip.removeAllViews();
        for (File parent = newPath.getParentFile(); parent != null; parent = parent.getParentFile()) {
            TextView crumb = addBreadcrumb(parent, 0);
            crumb.setPaintFlags(crumb.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
            crumb.setOnClickListener(ancestorClick);
            if (!parent.equals(a)) {
                addSeparator(0);
            }
        }
        if (!newPath.equals(a)) {
            addSeparator(-1);
        }
        addBreadcrumb(newPath, -1);
    }

    private void trimToAncestor(int pathLength, int childCount) {
        int index = childCount - 1;
        while (index >= 0) {
            File crumbPath = (File) strip.getChildAt(index).getTag();
            if (crumbPath != null && crumbPath.getPath().length() <= pathLength) {
                break;
            }
            strip.removeViewAt(index--);
        }
        TextView leaf = (TextView) strip.getChildAt(index);
        if (leaf != null) {
            leaf.setPaintFlags(leaf.getPaintFlags() & ~Paint.UNDERLINE_TEXT_FLAG);
            leaf.setOnClickListener(null);
        }
    }

    private void addSeparator(int index) {
        TextView separator = addLabel(">", index);
        separator.setClickable(false);
        separator.setFocusable(false);
    }

    private TextView addBreadcrumb(File file, int index) {
        TextView crumb = addLabel(file.equals(a) ? "root" : file.getName(), index);
        crumb.setTag(file);
        return crumb;
    }

    private TextView addLabel(String text, int index) {
        TextView label = (TextView) View.inflate(getContext(), R.layout.action_text, null);
        label.setMinWidth(minLabelWidth);
        label.setMaxWidth(maxLabelWidth);
        label.setText(text);
        label.setTextColor(labelColor);
        strip.addView(label, index, labelParams);
        return label;
    }

    private void scrollToEnd() {
        int range = computeHorizontalScrollRange();
        int contentWidth = getWidth() - getPaddingLeft() - getPaddingRight();
        if (contentWidth > 0) {
            smoothScrollTo(Math.max(range - contentWidth, 0), 0);
        }
    }
}
