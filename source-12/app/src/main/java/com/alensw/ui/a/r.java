package com.alensw.ui.a;

import android.content.DialogInterface;
import android.view.View;
import android.widget.Spinner;
import com.alensw.ui.view.TitleView;

final class r implements DialogInterface.OnClickListener {
    final View a;
    final s b;

    r(View selection, s onChosen) {
        a = selection;
        b = onChosen;
    }

    @Override
    public void onClick(DialogInterface dialog, int which) {
        Object selection = a instanceof Spinner ? ((Spinner) a).getSelectedItem() : ((TitleView) a).getText();
        b.onTextConfirmed(selection.toString());
    }
}
