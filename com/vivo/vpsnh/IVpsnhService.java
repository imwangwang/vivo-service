package com.vivo.vpsnh;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;
import com.vivo.vpsnh.IIpcWakeupUnsolicitedEventListener;

/* loaded from: classes.dex */
public interface IVpsnhService extends IInterface {
    public static final String DESCRIPTOR = "com.vivo.vpsnh.IVpsnhService";

    IBinder getFreezeNetCtrl() throws RemoteException;

    boolean isAlive() throws RemoteException;

    void registerIpcWakeupEventListener(IIpcWakeupUnsolicitedEventListener iIpcWakeupUnsolicitedEventListener) throws RemoteException;

    void unregisterIpcWakeupEventListener(IIpcWakeupUnsolicitedEventListener iIpcWakeupUnsolicitedEventListener) throws RemoteException;

    public static class Default implements IVpsnhService {
        @Override // com.vivo.vpsnh.IVpsnhService
        public boolean isAlive() throws RemoteException {
            return false;
        }

        @Override // com.vivo.vpsnh.IVpsnhService
        public IBinder getFreezeNetCtrl() throws RemoteException {
            return null;
        }

        @Override // com.vivo.vpsnh.IVpsnhService
        public void registerIpcWakeupEventListener(IIpcWakeupUnsolicitedEventListener listener) throws RemoteException {
        }

        @Override // com.vivo.vpsnh.IVpsnhService
        public void unregisterIpcWakeupEventListener(IIpcWakeupUnsolicitedEventListener listener) throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IVpsnhService {
        static final int TRANSACTION_getFreezeNetCtrl = 2;
        static final int TRANSACTION_isAlive = 1;
        static final int TRANSACTION_registerIpcWakeupEventListener = 3;
        static final int TRANSACTION_unregisterIpcWakeupEventListener = 4;

        public Stub() {
            attachInterface(this, IVpsnhService.DESCRIPTOR);
        }

        public static IVpsnhService asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(IVpsnhService.DESCRIPTOR);
            if (iin != null && (iin instanceof IVpsnhService)) {
                return (IVpsnhService) iin;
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
                data.enforceInterface(IVpsnhService.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(IVpsnhService.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    boolean _result = isAlive();
                    reply.writeNoException();
                    reply.writeBoolean(_result);
                    return true;
                case 2:
                    IBinder _result2 = getFreezeNetCtrl();
                    reply.writeNoException();
                    reply.writeStrongBinder(_result2);
                    return true;
                case 3:
                    IIpcWakeupUnsolicitedEventListener _arg0 = IIpcWakeupUnsolicitedEventListener.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    registerIpcWakeupEventListener(_arg0);
                    reply.writeNoException();
                    return true;
                case 4:
                    IIpcWakeupUnsolicitedEventListener _arg02 = IIpcWakeupUnsolicitedEventListener.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    unregisterIpcWakeupEventListener(_arg02);
                    reply.writeNoException();
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IVpsnhService {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return IVpsnhService.DESCRIPTOR;
            }

            @Override // com.vivo.vpsnh.IVpsnhService
            public boolean isAlive() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IVpsnhService.DESCRIPTOR);
                    this.mRemote.transact(1, _data, _reply, 0);
                    _reply.readException();
                    boolean _result = _reply.readBoolean();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.vivo.vpsnh.IVpsnhService
            public IBinder getFreezeNetCtrl() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IVpsnhService.DESCRIPTOR);
                    this.mRemote.transact(2, _data, _reply, 0);
                    _reply.readException();
                    IBinder _result = _reply.readStrongBinder();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.vivo.vpsnh.IVpsnhService
            public void registerIpcWakeupEventListener(IIpcWakeupUnsolicitedEventListener listener) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IVpsnhService.DESCRIPTOR);
                    _data.writeStrongInterface(listener);
                    this.mRemote.transact(3, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.vivo.vpsnh.IVpsnhService
            public void unregisterIpcWakeupEventListener(IIpcWakeupUnsolicitedEventListener listener) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IVpsnhService.DESCRIPTOR);
                    _data.writeStrongInterface(listener);
                    this.mRemote.transact(4, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }
        }
    }
}
