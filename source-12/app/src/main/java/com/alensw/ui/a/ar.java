package com.alensw.ui.a;



class ar implements Runnable {
    final aq a;

    ar(aq task) {
        a = task;
    }

    @Override
    public void run() {
        f.b(a.a);
        a.a.onTaskCompleted();
    }
}
