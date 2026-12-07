package com.alensw.bean;

import android.os.Parcel;
import android.os.Parcelable;

final class g implements Parcelable.Creator<DocumentFile> {
    g() {
    }

    @Override

    public DocumentFile createFromParcel(Parcel parcel) {
        return a(parcel);
    }

    public DocumentFile a(Parcel parcel) {
        return new DocumentFile(parcel, (char) parcel.readInt());
    }

    @Override

    public DocumentFile[] newArray(int count) {
        return a(count);
    }

    public DocumentFile[] a(int i) {
        return new DocumentFile[i];
    }
}
