package com.alensw.ui.c;

import com.alensw.bean.CommonFile;

/** Apply the provider timestamps and refresh the folder when needed. */
class az implements GpsCoordinatesCallback {
    final CommonFile a;
    final as b;

    az(as viewer, CommonFile file) {
        this.b = viewer;
        this.a = file;
    }

    @Override
    public void onDatesEdited(long modifiedMillis, long captureMillis) {
        this.a.a(modifiedMillis / 1000, captureMillis / 1000);
        if (as.b(this.b).m()) {
            as.b(this.b).s();
        }
    }
}
