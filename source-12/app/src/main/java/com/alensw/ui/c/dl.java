package com.alensw.ui.c;

class dl implements com.alensw.ui.activity.o {
    final android.os.Bundle a;
    final com.alensw.ui.c.df b;

    dl(com.alensw.ui.c.df dfVar, android.os.Bundle bundle) {
        this.b = dfVar;
        this.a = bundle;
    }

    @Override
    public void onShareTargetSelected(android.content.Intent intent, android.content.pm.ResolveInfo resolveInfo) {
        if (!io.github.jason840709.quickpic.CropActivity.class.getName().equals(resolveInfo.activityInfo.name)) {
            com.alensw.ui.activity.a.a(com.alensw.ui.c.df.a(this.b), intent, resolveInfo);
            return;
        }
        intent.setClass(com.alensw.ui.c.df.a(this.b), io.github.jason840709.quickpic.CropActivity.class);
        if (this.a != null) {
            intent.putExtras(this.a);
        }
        com.alensw.ui.activity.a.a((android.app.Activity) com.alensw.ui.c.df.a(this.b), intent, 2);
    }
}
