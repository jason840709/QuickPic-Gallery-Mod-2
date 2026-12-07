package com.alensw.bean;

import android.os.Parcel;
import android.os.Parcelable;

final class j implements Parcelable.Creator<LocalFolder> {
    j() {
    }

    @Override

    public LocalFolder createFromParcel(Parcel parcel) {
        return a(parcel);
    }

    public LocalFolder a(Parcel parcel) {
        return new LocalFolder(parcel, (char) parcel.readInt());
    }

    @Override

    public LocalFolder[] newArray(int count) {
        return a(count);
    }

    public LocalFolder[] a(int i) {
        return new LocalFolder[i];
    }
}
