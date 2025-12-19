package com.vivo.netboosterd;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface INetBoosterdUnsolicitedEventListener extends IInterface {
    public static final String DESCRIPTOR = "com.vivo.netboosterd.INetBoosterdUnsolicitedEventListener";

    void onRegistered() throws RemoteException;

    public static class Default implements INetBoosterdUnsolicitedEventListener {
        @Override // com.vivo.netboosterd.INetBoosterdUnsolicitedEventListener
        public void onRegistered() throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements INetBoosterdUnsolicitedEventListener {
        static final int TRANSACTION_onRegistered = 1;

        public Stub() {
            attachInterface(this, INetBoosterdUnsolicitedEventListener.DESCRIPTOR);
        }

        public static INetBoosterdUnsolicitedEventListener asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(INetBoosterdUnsolicitedEventListener.DESCRIPTOR);
            if (iin != null && (iin instanceof INetBoosterdUnsolicitedEventListener)) {
                return (INetBoosterdUnsolicitedEventListener) iin;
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
                data.enforceInterface(INetBoosterdUnsolicitedEventListener.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(INetBoosterdUnsolicitedEventListener.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    onRegistered();
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements INetBoosterdUnsolicitedEventListener {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return INetBoosterdUnsolicitedEventListener.DESCRIPTOR;
            }

            @Override // com.vivo.netboosterd.INetBoosterdUnsolicitedEventListener
            public void onRegistered() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(INetBoosterdUnsolicitedEventListener.DESCRIPTOR);
                    this.mRemote.transact(1, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }
        }
    }
}
