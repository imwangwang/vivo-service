package com.vivo.services.proxy.transact;

import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
class Transaction {
    int mCode;
    Parcel mData;

    Transaction(int code, Parcel data) {
        this.mCode = code;
        this.mData = data;
        this.mData.setRecycleable(false);
    }

    void send2Target(IBinder binder) throws RemoteException {
        if (binder != null && this.mData != null) {
            binder.transact(this.mCode, this.mData, null, 1);
        }
    }

    void recycleData() {
        if (this.mData != null) {
            this.mData.setRecycleable(true);
            this.mCode = -1;
            this.mData = null;
        }
    }

    public boolean isEqual(Transaction t) {
        return this.mCode == t.mCode;
    }

    public String toString() {
        return "code=" + this.mCode;
    }
}
