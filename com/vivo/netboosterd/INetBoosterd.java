package com.vivo.netboosterd;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface INetBoosterd extends IInterface {
    public static final String DESCRIPTOR = "com.vivo.netboosterd.INetBoosterd";

    boolean isAlive() throws RemoteException;

    public static class Default implements INetBoosterd {
        @Override // com.vivo.netboosterd.INetBoosterd
        public boolean isAlive() throws RemoteException {
            return false;
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements INetBoosterd {
        static final int TRANSACTION_isAlive = 1;

        public Stub() {
            attachInterface(this, INetBoosterd.DESCRIPTOR);
        }

        public static INetBoosterd asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(INetBoosterd.DESCRIPTOR);
            if (iin != null && (iin instanceof INetBoosterd)) {
                return (INetBoosterd) iin;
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
                data.enforceInterface(INetBoosterd.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(INetBoosterd.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    boolean _result = isAlive();
                    reply.writeNoException();
                    reply.writeBoolean(_result);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements INetBoosterd {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return INetBoosterd.DESCRIPTOR;
            }

            @Override // com.vivo.netboosterd.INetBoosterd
            public boolean isAlive() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(INetBoosterd.DESCRIPTOR);
                    this.mRemote.transact(1, _data, _reply, 0);
                    _reply.readException();
                    boolean _result = _reply.readBoolean();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }
        }
    }
}
