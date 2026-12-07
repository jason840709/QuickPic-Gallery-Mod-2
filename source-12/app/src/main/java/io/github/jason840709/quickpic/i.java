package io.github.jason840709.quickpic;

import android.view.Gravity;
import android.view.View;
import android.widget.Toast;

/** Long-press callback for the crop toolbar. */
final class i implements View.OnLongClickListener {
    i(CropActivity owner) {}
    @Override public boolean onLongClick(View button) {
        CharSequence label = button.getContentDescription();
        if (label == null) return false;
        int[] position = new int[2];
        button.getLocationOnScreen(position);
        boolean top = position[1] + button.getHeight() < button.getRootView().getHeight() / 2;
        Toast toast = Toast.makeText(button.getContext(), label, Toast.LENGTH_SHORT);
        toast.setGravity(Gravity.LEFT | (top ? Gravity.TOP : Gravity.BOTTOM), position[0], button.getHeight());
        toast.show();
        return true;
    }
}
