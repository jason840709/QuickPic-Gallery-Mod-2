package com.alensw.bean;

import android.os.Parcel;
import android.os.Parcelable;

final class k implements Parcelable.Creator<MediaStoreFile> {
    k() {
    }

    @Override

    public MediaStoreFile createFromParcel(Parcel parcel) {
        return a(parcel);
    }

    public MediaStoreFile a(Parcel parcel) {
        return new MediaStoreFile(parcel, (char) parcel.readInt());
    }

    @Override

    public MediaStoreFile[] newArray(int count) {
        return a(count);
    }

    public MediaStoreFile[] a(int i) {
        return new MediaStoreFile[i];
    }
}
