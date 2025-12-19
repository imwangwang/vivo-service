package com.android.internal.net;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface IOemNetdUnsolicitedEventListener extends IInterface {
    public static final String DESCRIPTOR = "com.android.internal.net.IOemNetdUnsolicitedEventListener";

    void onBindedNetwork(int i, int i2) throws RemoteException;

    void onRegistered() throws RemoteException;

    public static class Default implements IOemNetdUnsolicitedEventListener {
        @Override // com.android.internal.net.IOemNetdUnsolicitedEventListener
        public void onRegistered() throws RemoteException {
        }

        @Override // com.android.internal.net.IOemNetdUnsolicitedEventListener
        public void onBindedNetwork(int uid, int netId) throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IOemNetdUnsolicitedEventListener {
        static final int TRANSACTION_onBindedNetwork = 2;
        static final int TRANSACTION_onRegistered = 1;

        public Stub() {
            attachInterface(this, IOemNetdUnsolicitedEventListener.DESCRIPTOR);
        }

        public static IOemNetdUnsolicitedEventListener asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(IOemNetdUnsolicitedEventListener.DESCRIPTOR);
            if (iin != null && (iin instanceof IOemNetdUnsolicitedEventListener)) {
                return (IOemNetdUnsolicitedEventListener) iin;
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
                data.enforceInterface(IOemNetdUnsolicitedEventListener.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(IOemNetdUnsolicitedEventListener.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    onRegistered();
                    return true;
                case 2:
                    int _arg0 = data.readInt();
                    int _arg1 = data.readInt();
                    data.enforceNoDataAvail();
                    onBindedNetwork(_arg0, _arg1);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IOemNetdUnsolicitedEventListener {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return IOemNetdUnsolicitedEventListener.DESCRIPTOR;
            }

            @Override // com.android.internal.net.IOemNetdUnsolicitedEventListener
            public void onRegistered() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IOemNetdUnsolicitedEventListener.DESCRIPTOR);
                    this.mRemote.transact(1, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.android.internal.net.IOemNetdUnsolicitedEventListener
            public void onBindedNetwork(int uid, int netId) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IOemNetdUnsolicitedEventListener.DESCRIPTOR);
                    _data.writeInt(uid);
                    _data.writeInt(netId);
                    this.mRemote.transact(2, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }
        }
    }
}
