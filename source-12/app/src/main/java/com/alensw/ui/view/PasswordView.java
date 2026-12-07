package com.alensw.ui.view;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.TextView;
import io.quickpic.eink.R;
import java.util.List;

public class PasswordView extends LinearLayout {
    private static final char SUBMIT = '\u2713', DELETE = '\u2190';
    public static final char[] a = {'1','2','3','4','5','6','7','8','9',SUBMIT,'0',DELETE};
    private TextView entry;
    private ay listener;

    public PasswordView(Context context) { this(context, null); }
    public PasswordView(Context context, AttributeSet attrs) { super(context, attrs); }

    @Override protected void onFinishInflate() {
        super.onFinishInflate();
        entry = (TextView) findViewById(R.id.pin_code);
    }

    public void setInputListener(ay listener) { this.listener = listener; }

    public void setPatternMode(boolean patternMode) {
        LockPatternView pattern = (LockPatternView) findViewById(R.id.pattern);
        GridView keyboard = (GridView) findViewById(R.id.grid);
        pattern.setVisibility(patternMode ? VISIBLE : GONE);
        keyboard.setVisibility(patternMode ? GONE : VISIBLE);
        entry.setVisibility(patternMode ? GONE : VISIBLE);
        if (patternMode) {
            pattern.setOnPatternListener(new aq() {
                @Override public void a() { }
                @Override public void a(List<ao> selected) { }
                @Override public void b() { }
                @Override public void b(List<ao> selected) {
                    if (selected.size() <= 1) pattern.a();
                    else if (listener != null) listener.a(PasswordView.this, LockPatternView.a(selected));
                }
            });
        } else keyboard.setAdapter(new DigitAdapter());
    }

    private void digit(View button) {
        char value = (Character) button.getTag();
        CharSequence text = entry.getText();
        if (value == DELETE) {
            if (text.length() > 0) entry.setText(text.subSequence(0, text.length() - 1));
        } else if (value == SUBMIT) {
            if (listener != null) listener.a(this, text.toString());
        } else entry.setText(android.text.TextUtils.concat(text, Character.toString(value)));
    }

    private final class DigitAdapter extends BaseAdapter {
        @Override public int getCount() { return a.length; }
        @Override public Object getItem(int position) { return a[position]; }
        @Override public long getItemId(int position) { return a[position]; }
        @Override public View getView(int position, View row, ViewGroup parent) {
            TextView button;
            if (row == null) {
                button = (TextView) View.inflate(getContext(), R.layout.pin_code, null);
                button.setOnClickListener(PasswordView.this::digit);
            } else button = (TextView) row;
            char value = a[position];
            button.setText(Character.toString(value));
            button.setTag(value);
            return button;
        }
    }
}
