package com.vivo.services.rms.sp.sdk;

import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;
import android.os.ParcelFileDescriptor;
import android.os.Process;
import android.os.RemoteException;
import java.io.IOException;

/* loaded from: classes.dex */
public abstract class SpClientStub extends Binder implements ISpClient {
    public SpClientStub() {
        attachInterface(this, ISpClient.DESCRIPTOR);
    }

    public static ISpClient asInterface(IBinder obj) {
        if (obj == null) {
            return null;
        }
        ISpClient in = (ISpClient) obj.queryLocalInterface(ISpClient.DESCRIPTOR);
        if (in != null) {
            return in;
        }
        return new SpClientProxy(obj);
    }

    @Override // android.os.IInterface
    public IBinder asBinder() {
        return this;
    }

    @Override // android.os.Binder
    public boolean onTransact(int i, Parcel parcel, Parcel parcel2, int i2) throws IOException, RemoteException {
        switch (i) {
            case 1:
                ParcelFileDescriptor fileDescriptor = parcel.readFileDescriptor();
                String[] strArrCreateStringArray = parcel.createStringArray();
                if (fileDescriptor != null) {
                    try {
                        dumpData(fileDescriptor.getFileDescriptor(), strArrCreateStringArray);
                        try {
                            fileDescriptor.close();
                        } catch (IOException e) {
                        }
                    } finally {
                    }
                }
                parcel2.writeNoException();
                return true;
            case 2:
                parcel2.writeInt(myPid());
                parcel2.writeNoException();
                return true;
            case 3:
                Bundle bundle = new Bundle();
                bundle.readFromParcel(parcel);
                doInit(bundle);
                parcel2.writeNoException();
                return true;
            case 4:
                String string = ParcelUtils.readString(parcel);
                Bundle bundle2 = new Bundle();
                bundle2.readFromParcel(parcel);
                boolean bundle3 = setBundle(string, bundle2);
                parcel2.writeNoException();
                parcel2.writeInt(bundle3 ? 1 : 0);
                return true;
            case 5:
                Bundle bundle4 = getBundle(ParcelUtils.readString(parcel));
                if (bundle4 == null) {
                    bundle4 = new Bundle();
                }
                parcel2.writeNoException();
                bundle4.writeToParcel(parcel2, 0);
                return true;
            case 6:
                notifyErrorPackage(ParcelUtils.readString(parcel), parcel.readInt(), parcel.readLong(), parcel.readInt());
                parcel2.writeNoException();
                return true;
            default:
                return super.onTransact(i, parcel, parcel2, i2);
        }
    }

    @Override // com.vivo.services.rms.sp.sdk.ISpClient
    public int myPid() throws RemoteException {
        return Process.myPid();
    }
}
