package com.alensw.ui.c;

class cn extends com.alensw.ui.a.ao {
    final com.alensw.ui.c.cm a;

    cn(com.alensw.ui.c.cm cmVar, android.app.Activity activity, java.lang.String str, int i) {
        super(activity, str, i);
        this.a = cmVar;
    }

    @Override
    protected void runInBackground() {
        io.github.jason840709.quickpic.QuickApp.r.invalidateDirectory(this.a.a.getPath());
    }

    @Override
    protected void onTaskCompleted() {
        io.github.jason840709.quickpic.QuickApp.b(true);
    }
}
