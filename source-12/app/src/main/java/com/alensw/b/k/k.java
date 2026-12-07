package com.alensw.b.k;

import java.util.concurrent.Callable;

public interface k extends Callable<Object> {
    void onTaskCancelled();
    void onTaskDone();
}
