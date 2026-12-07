package com.alensw.ui.c;
/** Hides the album message bar and starts the host dismissal animation when the bar is tapped. */
class AlbumMessageDismissListener implements android.view.View.OnClickListener {
    final com.alensw.ui.c.AlbumListController controller;

    AlbumMessageDismissListener(com.alensw.ui.c.AlbumListController controller) {
        this.controller = controller;
    }

    @Override
    public void onClick(android.view.View view) {
        this.controller.messageBar.setVisibility(8);
        this.controller.messageBar.startAnimation(this.controller.C.c(false));
    }
}
