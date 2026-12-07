package com.alensw.ui.c;

class dj implements android.content.DialogInterface.OnClickListener {
    final com.alensw.ui.c.GpsCoordinatesCallback a;
    final com.alensw.ui.c.df b;

    dj(com.alensw.ui.c.df dfVar, com.alensw.ui.c.GpsCoordinatesCallback doVar) {
        this.b = dfVar;
        this.a = doVar;
    }

    @Override
    public void onClick(android.content.DialogInterface dialogInterface, int i) {
        com.alensw.ui.a.f.a(com.alensw.ui.c.df.a(this.b), io.quickpic.eink.R.string.fix_date, com.alensw.ui.c.df.a(this.b).getString(io.quickpic.eink.R.string.fix_date_confirm), new com.alensw.ui.c.dk(this), (java.lang.Runnable) null);
    }
}
