package com.alensw.ui.c;

class dk implements java.lang.Runnable {
    final com.alensw.ui.c.dj a;

    dk(com.alensw.ui.c.dj djVar) {
        this.a = djVar;
    }

    @Override
    public void run() {
        long jB = com.alensw.ui.c.df.b(this.a.b);
        if (this.a.a != null) {
            this.a.a.onDatesEdited(jB, com.alensw.ui.c.df.c(this.a.b).j);
        }
    }
}
