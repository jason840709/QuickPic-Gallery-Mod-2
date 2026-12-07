package com.alensw.ui.c;
/** Prepares single-item or multiple-item share intents and launches the selected Android target. */
class AlbumShareTargetCallback implements com.alensw.ui.activity.o {
    final com.alensw.ui.c.AlbumListController controller;

    AlbumShareTargetCallback(com.alensw.ui.c.AlbumListController controller) {
        this.controller = controller;
    }

    @Override
    public void onShareTargetSelected(android.content.Intent intent, android.content.pm.ResolveInfo resolveInfo) {
        if ("android.intent.action.SEND_MULTIPLE".equals(intent.getAction())) {
            this.controller.C.a(intent);
        } else {
            intent.setType(null);
            intent.setFlags(0);
            intent.removeExtra("android.intent.extra.STREAM");
        }
        com.alensw.ui.activity.a.a(this.controller.C, intent, resolveInfo);
    }
}
