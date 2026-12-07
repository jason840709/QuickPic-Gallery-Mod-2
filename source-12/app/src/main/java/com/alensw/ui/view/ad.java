package com.alensw.ui.view;

import android.view.View;

class ad implements View.OnLongClickListener {
    final com.alensw.ui.view.ImageGridView a;

    ad(com.alensw.ui.view.ImageGridView imageGridView) {
        this.a = imageGridView;
    }

    @Override
    public boolean onLongClick(View view) {
        int iA = com.alensw.ui.view.ImageGridView.a(this.a);
        int count = com.alensw.ui.view.ImageGridView.c(this.a) != null ? this.a.getCount() : 0;
        if (com.alensw.ui.view.ImageGridView.c(this.a) != null && this.a.isShown() && iA >= 0 && iA < count) {
            if (this.a.d) {
                if (iA < com.alensw.ui.view.ImageGridView.d(this.a)) {
                    com.alensw.ui.view.ImageGridView.a(this.a, iA);
                }
                if (iA > com.alensw.ui.view.ImageGridView.e(this.a)) {
                    com.alensw.ui.view.ImageGridView.b(this.a, iA);
                }
                if (com.alensw.ui.view.ImageGridView.d(this.a) <= com.alensw.ui.view.ImageGridView.e(this.a)) {
                    com.alensw.ui.view.ImageGridView.c(this.a).setRangeSelected(Math.max(com.alensw.ui.view.ImageGridView.d(this.a), 0), Math.min(com.alensw.ui.view.ImageGridView.e(this.a) + 1, count), true);
                }
                if (com.alensw.ui.view.ImageGridView.d(this.a) < com.alensw.ui.view.ImageGridView.e(this.a)) {
                    com.alensw.ui.view.ImageGridView.a(this.a, Integer.MAX_VALUE);
                    com.alensw.ui.view.ImageGridView.b(this.a, Integer.MIN_VALUE);
                }
            } else {
                com.alensw.ui.view.ImageGridView.a(this.a, com.alensw.ui.view.ImageGridView.b(this.a, iA));
                com.alensw.ui.view.ImageGridView.c(this.a).onItemLongClick(iA);
            }
        }
        return true;
    }
}
