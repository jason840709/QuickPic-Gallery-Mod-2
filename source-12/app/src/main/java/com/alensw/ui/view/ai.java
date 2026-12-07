package com.alensw.ui.view;

class ai implements Runnable {
    final com.alensw.ui.view.ImageGridView a;

    ai(com.alensw.ui.view.ImageGridView imageGridView) {
        this.a = imageGridView;
    }

    @Override
    public void run() {
        int iA;
        int iA2;
        if (this.a.isPressed() && this.a.isShown()) {
            int scrollY = this.a.getScrollY();
            int scrollRangeY = this.a.getScrollRangeY();
            int height = this.a.getHeight();
            float fK = com.alensw.ui.view.ImageGridView.k(this.a) * 8.0f;
            float fK2 = com.alensw.ui.view.ImageGridView.k(this.a) * 64.0f;
            float paddingTop = this.a.getPaddingTop() + fK2;
            float paddingBottom = this.a.getPaddingBottom() + fK2;
            if (com.alensw.ui.view.ImageGridView.l(this.a) < com.alensw.ui.view.ImageGridView.m(this.a) && com.alensw.ui.view.ImageGridView.l(this.a) < paddingTop) {
                this.a.scrollBy(0, -Math.min(Math.round(((paddingTop - com.alensw.ui.view.ImageGridView.l(this.a)) / fK2) * fK), scrollY));
            } else if (com.alensw.ui.view.ImageGridView.l(this.a) > com.alensw.ui.view.ImageGridView.m(this.a) && com.alensw.ui.view.ImageGridView.l(this.a) > height - paddingBottom) {
                this.a.scrollBy(0, Math.min(Math.round(((com.alensw.ui.view.ImageGridView.l(this.a) - (height - paddingBottom)) / fK2) * fK), scrollRangeY - scrollY));
            }
            int iB = this.a.b(com.alensw.ui.view.ImageGridView.n(this.a), com.alensw.ui.view.ImageGridView.l(this.a));
            if (iB != -1) {
                if (iB >= com.alensw.ui.view.ImageGridView.a(this.a)) {
                    iA2 = com.alensw.ui.view.ImageGridView.a(this.a);
                    iA = iB + 1;
                } else {
                    iA = com.alensw.ui.view.ImageGridView.a(this.a);
                    iA2 = iB;
                }
                if (com.alensw.ui.view.ImageGridView.c(this.a) != null && this.a.isShown()) {
                    boolean z = Math.abs(com.alensw.ui.view.ImageGridView.o(this.a) - com.alensw.ui.view.ImageGridView.p(this.a)) > 1;
                    if (z) {
                        com.alensw.ui.view.ImageGridView.c(this.a).setRangeSelected(com.alensw.ui.view.ImageGridView.o(this.a), com.alensw.ui.view.ImageGridView.p(this.a), false);
                    }
                    if (z || com.alensw.ui.view.ImageGridView.o(this.a) != iA2 || com.alensw.ui.view.ImageGridView.p(this.a) != iA) {
                        com.alensw.ui.view.ImageGridView.c(this.a).setRangeSelected(iA2, iA, true);
                    }
                }
                com.alensw.ui.view.ImageGridView.c(this.a, iA2);
                com.alensw.ui.view.ImageGridView.d(this.a, iA);
            }
            this.a.a(this);
        }
    }
}
