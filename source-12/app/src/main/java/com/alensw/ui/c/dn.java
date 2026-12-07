package com.alensw.ui.c;

class dn implements com.alensw.ui.activity.o {
    final com.alensw.ui.c.df a;

    dn(com.alensw.ui.c.df dfVar) {
        this.a = dfVar;
    }

    @Override
    public void onShareTargetSelected(android.content.Intent intent, android.content.pm.ResolveInfo resolveInfo) {
        com.alensw.ui.activity.a.a(com.alensw.ui.c.df.a(this.a), intent, resolveInfo);
    }
}
