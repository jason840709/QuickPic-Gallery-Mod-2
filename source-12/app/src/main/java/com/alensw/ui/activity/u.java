package com.alensw.ui.activity;

import android.annotation.TargetApi;
import android.content.Context;
import com.alensw.ui.view.cd;

class u extends cd {
    final p a;

    u(p pVar, Context context) {
        super(context);
        this.a = pVar;
    }

    @Override
    @TargetApi(9)
    public void a(int i) {
        int i2 = 0;
        if (this.a.B == 2 && (i = i + 1) > 3) {
            i = 0;
        }
        switch (i) {
            case 0:
                i2 = 1;
                break;
            case 1:
                break;
            case 2:
                i2 = 9;
                break;
            case 3:
                i2 = 8;
                break;
            default:
                i2 = 4;
                break;
        }
        this.a.setRequestedOrientation(i2);
    }
}
