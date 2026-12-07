package com.alensw.bean;

import android.os.Parcel;
import android.os.Parcelable;

final class h implements Parcelable.Creator<DocumentFolder> {
    h() {
    }

    @Override

    public DocumentFolder createFromParcel(Parcel parcel) {
        return a(parcel);
    }

    public DocumentFolder a(Parcel parcel) {
        return new DocumentFolder(parcel, (char) parcel.readInt());
    }

    @Override

    public DocumentFolder[] newArray(int count) {
        return a(count);
    }

    public DocumentFolder[] a(int i) {
        return new DocumentFolder[i];
    }
}
