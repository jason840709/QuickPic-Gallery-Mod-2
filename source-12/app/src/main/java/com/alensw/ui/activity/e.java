package com.alensw.ui.activity;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import io.quickpic.eink.R;

class e extends com.alensw.b.g.a {
    final d k;

    e(d dVar, Context context, int i) {
        super(context, i);
        this.k = dVar;
    }

    public Drawable a(Resources resources, int i, int i2) {
        StateListDrawable stateListDrawable = new StateListDrawable();
        stateListDrawable.addState(this.i, com.b.a.b.a(resources, R.raw.ic_menu_done, i, i2));
        stateListDrawable.addState(j, new ColorDrawable(0));
        return stateListDrawable;
    }

    public Drawable b(Resources resources, int i, int i2, boolean z) {
        StateListDrawable stateListDrawable = new StateListDrawable();
        f fVar = new f(this, com.b.a.b.a(resources, R.raw.ic_button_forward, i, i2).a(), i2, i2, z);
        stateListDrawable.addState(this.i, fVar);
        stateListDrawable.addState(j, fVar);
        return stateListDrawable;
    }

    @Override
    public View getView(int i, View view, ViewGroup viewGroup) {
        View view2 = super.getView(i, view, viewGroup);
        if (((com.alensw.b.g.l) this.h.get(i)).getItemId() == this.k.f) {
            CompoundButton compoundButton = (CompoundButton) view2.findViewById(R.id.check);
            Resources resources = compoundButton.getResources();
            if (this.k.f == R.id.sort_default) {
                compoundButton.setButtonDrawable(a(resources, this.b, this.a));
            } else {
                compoundButton.setButtonDrawable(b(resources, this.b, this.a, this.k.g));
            }
        }
        return view2;
    }
}
