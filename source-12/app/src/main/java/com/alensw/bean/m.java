package com.alensw.bean;

import android.os.Parcel;
import android.os.Parcelable;

final class m implements Parcelable.Creator<MediaStoreFolder> {
    m() {
    }

    @Override

    public MediaStoreFolder createFromParcel(Parcel parcel) {
        return a(parcel);
    }

    public MediaStoreFolder a(Parcel parcel) {
        return new MediaStoreFolder(parcel, (char) parcel.readInt());
    }

    @Override

    public MediaStoreFolder[] newArray(int count) {
        return a(count);
    }

    public MediaStoreFolder[] a(int i) {
        return new MediaStoreFolder[i];
    }
}
