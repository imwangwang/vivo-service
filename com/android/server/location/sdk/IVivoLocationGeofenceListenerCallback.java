package com.android.server.location.sdk;

import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface IVivoLocationGeofenceListenerCallback extends IInterface {
    public static final String DESCRIPTOR = "com.android.server.location.sdk.IVivoLocationGeofenceListenerCallback";

    void sendResult(Bundle bundle) throws RemoteException;

    public static class Default implements IVivoLocationGeofenceListenerCallback {
        @Override // com.android.server.location.sdk.IVivoLocationGeofenceListenerCallback
        public void sendResult(Bundle data) throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IVivoLocationGeofenceListenerCallback {
        static final int TRANSACTION_sendResult = 1;

        public Stub() {
            attachInterface(this, IVivoLocationGeofenceListenerCallback.DESCRIPTOR);
        }

        public static IVivoLocationGeofenceListenerCallback asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(IVivoLocationGeofenceListenerCallback.DESCRIPTOR);
            if (iin != null && (iin instanceof IVivoLocationGeofenceListenerCallback)) {
                return (IVivoLocationGeofenceListenerCallback) iin;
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
                data.enforceInterface(IVivoLocationGeofenceListenerCallback.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(IVivoLocationGeofenceListenerCallback.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    Bundle _arg0 = (Bundle) data.readTypedObject(Bundle.CREATOR);
                    data.enforceNoDataAvail();
                    sendResult(_arg0);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IVivoLocationGeofenceListenerCallback {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return IVivoLocationGeofenceListenerCallback.DESCRIPTOR;
            }

            @Override // com.android.server.location.sdk.IVivoLocationGeofenceListenerCallback
            public void sendResult(Bundle data) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IVivoLocationGeofenceListenerCallback.DESCRIPTOR);
                    _data.writeTypedObject(data, 0);
                    this.mRemote.transact(1, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }
        }
    }
}
