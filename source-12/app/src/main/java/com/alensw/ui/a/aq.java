package com.alensw.ui.a;

import com.alensw.b.k.k;

class aq implements k {
    final ao a;

    aq(ao progress) {
        a = progress;
    }

    @Override
    public void onTaskCancelled() {
        // The compatibility executor does not need a start notification.
    }

    @Override
    public void onTaskDone() {
        ao.a(a).runOnUiThread(new ar(this));
    }

    @Override
    public Object call() {
        return c();
    }

    public Void c() {
        a.runInBackground();
        return null;
    }
}
