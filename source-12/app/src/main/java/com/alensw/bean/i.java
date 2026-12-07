package com.alensw.bean;

import android.os.Parcel;
import android.os.Parcelable;

final class i implements Parcelable.Creator<LocalFile> {
    i() {
    }

    @Override

    public LocalFile createFromParcel(Parcel parcel) {
        return a(parcel);
    }

    public LocalFile a(Parcel parcel) {
        return new LocalFile(parcel, (char) parcel.readInt());
    }

    @Override

    public LocalFile[] newArray(int count) {
        return a(count);
    }

    public LocalFile[] a(int i) {
        return new LocalFile[i];
    }
}
