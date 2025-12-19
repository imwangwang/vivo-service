package com.vivo.dr;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface IDMClient extends IInterface {
    public static final String DESCRIPTOR = "com.vivo.dr.IDMClient";

    void callbackFinished(boolean z) throws RemoteException;

    public static class Default implements IDMClient {
        @Override // com.vivo.dr.IDMClient
        public void callbackFinished(boolean success) throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IDMClient {
        static final int TRANSACTION_callbackFinished = 1;

        public Stub() {
            attachInterface(this, IDMClient.DESCRIPTOR);
        }

        public static IDMClient asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(IDMClient.DESCRIPTOR);
            if (iin != null && (iin instanceof IDMClient)) {
                return (IDMClient) iin;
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
                data.enforceInterface(IDMClient.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(IDMClient.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    boolean _arg0 = data.readBoolean();
                    data.enforceNoDataAvail();
                    callbackFinished(_arg0);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IDMClient {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return IDMClient.DESCRIPTOR;
            }

            @Override // com.vivo.dr.IDMClient
            public void callbackFinished(boolean success) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IDMClient.DESCRIPTOR);
                    _data.writeBoolean(success);
                    this.mRemote.transact(1, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }
        }
    }
}
