package com.android.server.location.sdk;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface IVivoLocationDramManagerCallback extends IInterface {
    public static final String DESCRIPTOR = "com.android.server.location.sdk.IVivoLocationDramManagerCallback";

    void dramReady(boolean z) throws RemoteException;

    void needUpdateLocFail(int i) throws RemoteException;

    void needUpdateOutOfZoom(int i, int i2, int i3, int i4, int i5, int i6) throws RemoteException;

    public static class Default implements IVivoLocationDramManagerCallback {
        @Override // com.android.server.location.sdk.IVivoLocationDramManagerCallback
        public void needUpdateOutOfZoom(int row, int col, int zoom, int row2, int col2, int zoom2) throws RemoteException {
        }

        @Override // com.android.server.location.sdk.IVivoLocationDramManagerCallback
        public void needUpdateLocFail(int reason) throws RemoteException {
        }

        @Override // com.android.server.location.sdk.IVivoLocationDramManagerCallback
        public void dramReady(boolean ready) throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IVivoLocationDramManagerCallback {
        static final int TRANSACTION_dramReady = 3;
        static final int TRANSACTION_needUpdateLocFail = 2;
        static final int TRANSACTION_needUpdateOutOfZoom = 1;

        public Stub() {
            attachInterface(this, IVivoLocationDramManagerCallback.DESCRIPTOR);
        }

        public static IVivoLocationDramManagerCallback asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(IVivoLocationDramManagerCallback.DESCRIPTOR);
            if (iin != null && (iin instanceof IVivoLocationDramManagerCallback)) {
                return (IVivoLocationDramManagerCallback) iin;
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
                data.enforceInterface(IVivoLocationDramManagerCallback.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(IVivoLocationDramManagerCallback.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    int _arg0 = data.readInt();
                    int _arg1 = data.readInt();
                    int _arg2 = data.readInt();
                    int _arg3 = data.readInt();
                    int _arg4 = data.readInt();
                    int _arg5 = data.readInt();
                    data.enforceNoDataAvail();
                    needUpdateOutOfZoom(_arg0, _arg1, _arg2, _arg3, _arg4, _arg5);
                    reply.writeNoException();
                    return true;
                case 2:
                    int _arg02 = data.readInt();
                    data.enforceNoDataAvail();
                    needUpdateLocFail(_arg02);
                    reply.writeNoException();
                    return true;
                case 3:
                    boolean _arg03 = data.readBoolean();
                    data.enforceNoDataAvail();
                    dramReady(_arg03);
                    reply.writeNoException();
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IVivoLocationDramManagerCallback {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return IVivoLocationDramManagerCallback.DESCRIPTOR;
            }

            @Override // com.android.server.location.sdk.IVivoLocationDramManagerCallback
            public void needUpdateOutOfZoom(int row, int col, int zoom, int row2, int col2, int zoom2) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IVivoLocationDramManagerCallback.DESCRIPTOR);
                    _data.writeInt(row);
                    _data.writeInt(col);
                    _data.writeInt(zoom);
                    _data.writeInt(row2);
                    _data.writeInt(col2);
                    _data.writeInt(zoom2);
                    this.mRemote.transact(1, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.server.location.sdk.IVivoLocationDramManagerCallback
            public void needUpdateLocFail(int reason) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IVivoLocationDramManagerCallback.DESCRIPTOR);
                    _data.writeInt(reason);
                    this.mRemote.transact(2, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.server.location.sdk.IVivoLocationDramManagerCallback
            public void dramReady(boolean ready) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IVivoLocationDramManagerCallback.DESCRIPTOR);
                    _data.writeBoolean(ready);
                    this.mRemote.transact(3, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }
        }
    }
}
