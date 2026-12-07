package io.github.jason840709.quickpic;

import android.os.Message;

/** Delivers the completed crop action to the Activity thread. */
final class y implements Runnable {
    private final x export;
    private final Message result;
    y(x export, Message result) { this.export = export; this.result = result; }
    @Override public void run() {
        q view = export.viewport;
        view.saving = false;
        if (export.sharing) {
            if (view.output != null) view.output.recycle();
            view.output = null;
            view.progress(0);
        }
        view.handler.sendMessage(result);
    }
}
