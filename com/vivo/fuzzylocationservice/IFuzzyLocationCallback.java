package com.vivo.fuzzylocationservice;

import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface IFuzzyLocationCallback extends IInterface {
    public static final String DESCRIPTOR = "com.vivo.fuzzylocationservice.IFuzzyLocationCallback";

    void onFuzzyLocationAvailable(Bundle bundle) throws RemoteException;

    public static class Default implements IFuzzyLocationCallback {
        @Override // com.vivo.fuzzylocationservice.IFuzzyLocationCallback
        public void onFuzzyLocationAvailable(Bundle fuzzyLocationReport) throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IFuzzyLocationCallback {
        static final int TRANSACTION_onFuzzyLocationAvailable = 1;

        public Stub() {
            attachInterface(this, IFuzzyLocationCallback.DESCRIPTOR);
        }

        public static IFuzzyLocationCallback asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(IFuzzyLocationCallback.DESCRIPTOR);
            if (iin != null && (iin instanceof IFuzzyLocationCallback)) {
                return (IFuzzyLocationCallback) iin;
            }
            return new Proxy(obj);
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return this;
        }

        @Override // android.os.Binder
        public boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
            if (code >= 1 && code <= 16777215) {
                data.enforceInterface(IFuzzyLocationCallback.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(IFuzzyLocationCallback.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    Bundle _arg0 = (Bundle) data.readTypedObject(Bundle.CREATOR);
                    data.enforceNoDataAvail();
                    onFuzzyLocationAvailable(_arg0);
                    reply.writeNoException();
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IFuzzyLocationCallback {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return IFuzzyLocationCallback.DESCRIPTOR;
            }

            @Override // com.vivo.fuzzylocationservice.IFuzzyLocationCallback
            public void onFuzzyLocationAvailable(Bundle fuzzyLocationReport) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IFuzzyLocationCallback.DESCRIPTOR);
                    _data.writeTypedObject(fuzzyLocationReport, 0);
                    this.mRemote.transact(1, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }
        }
    }
}
