package com.alensw.ui.view;

import android.view.View;

class ac implements View.OnClickListener {
    final com.alensw.ui.view.ImageGridView a;

    ac(com.alensw.ui.view.ImageGridView imageGridView) {
        this.a = imageGridView;
    }

    @Override
    public void onClick(View view) {
        int iA = com.alensw.ui.view.ImageGridView.a(this.a);
        if (iA != -1) {
            this.a.postDelayed(com.alensw.ui.view.ImageGridView.b(this.a), this.a.l);
        }
        if (com.alensw.ui.view.ImageGridView.c(this.a) == null || !this.a.isShown() || iA < 0 || iA >= com.alensw.ui.view.ImageGridView.c(this.a).getCount()) {
            return;
        }
        com.alensw.ui.view.ImageGridView.c(this.a).onItemClick(iA);
    }
}
