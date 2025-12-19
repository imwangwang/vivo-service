package com.vivo.services.rms.sp.sdk;

import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public abstract class SpServerStub extends Binder implements ISpServer {
    public static final String SERVICE_NAME = "sps";
    public static final String VERSION = "1.0";

    public SpServerStub() {
        attachInterface(this, ISpServer.DESCRIPTOR);
    }

    public static ISpServer asInterface(IBinder obj) {
        if (obj == null) {
            return null;
        }
        ISpServer in = (ISpServer) obj.queryLocalInterface(ISpServer.DESCRIPTOR);
        if (in != null) {
            return in;
        }
        return new SpServerProxy(obj);
    }

    @Override // android.os.IInterface
    public IBinder asBinder() {
        return this;
    }

    @Override // android.os.Binder
    public boolean onTransact(int i, Parcel parcel, Parcel parcel2, int i2) throws RemoteException {
        switch (i) {
            case 1:
                String string = ParcelUtils.readString(parcel);
                Bundle bundle = new Bundle();
                bundle.readFromParcel(parcel);
                boolean bundle2 = setBundle(string, bundle);
                parcel2.writeNoException();
                parcel2.writeInt(bundle2 ? 1 : 0);
                return true;
            case 2:
                Bundle bundle3 = getBundle(ParcelUtils.readString(parcel));
                if (bundle3 == null) {
                    bundle3 = new Bundle();
                }
                parcel2.writeNoException();
                bundle3.writeToParcel(parcel2, 0);
                return true;
            case 3:
                reportErrorPackage(ParcelUtils.readString(parcel), parcel.readInt(), parcel.readLong(), parcel.readInt());
                parcel2.writeNoException();
                return true;
            default:
                return super.onTransact(i, parcel, parcel2, i2);
        }
    }
}
