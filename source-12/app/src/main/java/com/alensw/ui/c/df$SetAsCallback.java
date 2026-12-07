package com.alensw.ui.c;

class df$SetAsCallback implements com.alensw.ui.c.ScreenSaverHelper$Callback {
    private android.os.Bundle bundle;
    private com.alensw.ui.c.df this$0;
    private android.view.View view;

    df$SetAsCallback(com.alensw.ui.c.df dfVar, android.view.View view, android.os.Bundle bundle) {
        this.this$0 = dfVar;
        this.view = view;
        this.bundle = bundle;
    }

    @Override
    public void onWallpaperSelected() {
        this.this$0.c(this.view);
    }
}
