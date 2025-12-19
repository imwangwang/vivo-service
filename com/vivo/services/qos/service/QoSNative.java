package com.vivo.services.qos.service;

import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public abstract class QoSNative extends Binder implements IQoS {
    public static final String SERVICE_NAME = "qos";
    public static final String VERSION = "1.0";

    public QoSNative() {
        attachInterface(this, IQoS.DESCRIPTOR);
    }

    public static IQoS asInterface(IBinder obj) {
        if (obj == null) {
            return null;
        }
        return (IQoS) obj.queryLocalInterface(IQoS.DESCRIPTOR);
    }

    @Override // android.os.IInterface
    public IBinder asBinder() {
        return this;
    }

    @Override // android.os.Binder
    public boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
        return super.onTransact(code, data, reply, flags);
    }
}
