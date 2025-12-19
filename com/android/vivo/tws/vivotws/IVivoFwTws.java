package com.android.vivo.tws.vivotws;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface IVivoFwTws extends IInterface {
    public static final String DESCRIPTOR = "com.android.vivo.tws.vivotws.IVivoFwTws";

    boolean isUpgrading() throws RemoteException;

    public static class Default implements IVivoFwTws {
        @Override // com.android.vivo.tws.vivotws.IVivoFwTws
        public boolean isUpgrading() throws RemoteException {
            return false;
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IVivoFwTws {
        static final int TRANSACTION_isUpgrading = 1;

        public Stub() {
            attachInterface(this, IVivoFwTws.DESCRIPTOR);
        }

        public static IVivoFwTws asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(IVivoFwTws.DESCRIPTOR);
            if (iin != null && (iin instanceof IVivoFwTws)) {
                return (IVivoFwTws) iin;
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
                data.enforceInterface(IVivoFwTws.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(IVivoFwTws.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    boolean _result = isUpgrading();
                    reply.writeNoException();
                    reply.writeBoolean(_result);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IVivoFwTws {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return IVivoFwTws.DESCRIPTOR;
            }

            @Override // com.android.vivo.tws.vivotws.IVivoFwTws
            public boolean isUpgrading() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IVivoFwTws.DESCRIPTOR);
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
