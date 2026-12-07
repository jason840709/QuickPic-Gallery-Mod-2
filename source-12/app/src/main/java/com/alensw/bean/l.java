package com.alensw.bean;

import android.content.ContentResolver;
import com.alensw.a.ba;

class l implements Runnable {
    final /* synthetic */ ContentResolver a;
    final /* synthetic */ MediaStoreFolder b;

    l(MediaStoreFolder mediaStoreFolder, ContentResolver contentResolver) {
        this.b = mediaStoreFolder;
        this.a = contentResolver;
    }

    @Override
    public void run() {
        this.a.notifyChange(ba.a('I'), null);
    }
}
