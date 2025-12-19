package android.netboosterd;

import android.netboosterd.IIpcWakeupUnsolicitedEventListener;
import android.netboosterd.INetBoosterdUnsolicitedEventListener;
import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface INetBoosterd extends IInterface {
    public static final String DESCRIPTOR = "android.netboosterd.INetBoosterd";

    IBinder getFreezeNetCtrl() throws RemoteException;

    boolean isAlive() throws RemoteException;

    void registerIpcWakeupEventListener(IIpcWakeupUnsolicitedEventListener iIpcWakeupUnsolicitedEventListener) throws RemoteException;

    void registerUnsolicitedEventListener(INetBoosterdUnsolicitedEventListener iNetBoosterdUnsolicitedEventListener) throws RemoteException;

    void unregisterIpcWakeupEventListener(IIpcWakeupUnsolicitedEventListener iIpcWakeupUnsolicitedEventListener) throws RemoteException;

    void unregisterUnsolicitedEventListener(INetBoosterdUnsolicitedEventListener iNetBoosterdUnsolicitedEventListener) throws RemoteException;

    public static class Default implements INetBoosterd {
        @Override // android.netboosterd.INetBoosterd
        public boolean isAlive() throws RemoteException {
            return false;
        }

        @Override // android.netboosterd.INetBoosterd
        public IBinder getFreezeNetCtrl() throws RemoteException {
            return null;
        }

        @Override // android.netboosterd.INetBoosterd
        public void registerUnsolicitedEventListener(INetBoosterdUnsolicitedEventListener listener) throws RemoteException {
        }

        @Override // android.netboosterd.INetBoosterd
        public void unregisterUnsolicitedEventListener(INetBoosterdUnsolicitedEventListener listener) throws RemoteException {
        }

        @Override // android.netboosterd.INetBoosterd
        public void registerIpcWakeupEventListener(IIpcWakeupUnsolicitedEventListener listener) throws RemoteException {
        }

        @Override // android.netboosterd.INetBoosterd
        public void unregisterIpcWakeupEventListener(IIpcWakeupUnsolicitedEventListener listener) throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements INetBoosterd {
        static final int TRANSACTION_getFreezeNetCtrl = 2;
        static final int TRANSACTION_isAlive = 1;
        static final int TRANSACTION_registerIpcWakeupEventListener = 5;
        static final int TRANSACTION_registerUnsolicitedEventListener = 3;
        static final int TRANSACTION_unregisterIpcWakeupEventListener = 6;
        static final int TRANSACTION_unregisterUnsolicitedEventListener = 4;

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
                case 2:
                    IBinder _result2 = getFreezeNetCtrl();
                    reply.writeNoException();
                    reply.writeStrongBinder(_result2);
                    return true;
                case 3:
                    INetBoosterdUnsolicitedEventListener _arg0 = INetBoosterdUnsolicitedEventListener.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    registerUnsolicitedEventListener(_arg0);
                    reply.writeNoException();
                    return true;
                case 4:
                    INetBoosterdUnsolicitedEventListener _arg02 = INetBoosterdUnsolicitedEventListener.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    unregisterUnsolicitedEventListener(_arg02);
                    reply.writeNoException();
                    return true;
                case 5:
                    IIpcWakeupUnsolicitedEventListener _arg03 = IIpcWakeupUnsolicitedEventListener.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    registerIpcWakeupEventListener(_arg03);
                    reply.writeNoException();
                    return true;
                case 6:
                    IIpcWakeupUnsolicitedEventListener _arg04 = IIpcWakeupUnsolicitedEventListener.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    unregisterIpcWakeupEventListener(_arg04);
                    reply.writeNoException();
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

            @Override // android.netboosterd.INetBoosterd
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

            @Override // android.netboosterd.INetBoosterd
            public IBinder getFreezeNetCtrl() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(INetBoosterd.DESCRIPTOR);
                    this.mRemote.transact(2, _data, _reply, 0);
                    _reply.readException();
                    IBinder _result = _reply.readStrongBinder();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // android.netboosterd.INetBoosterd
            public void registerUnsolicitedEventListener(INetBoosterdUnsolicitedEventListener listener) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(INetBoosterd.DESCRIPTOR);
                    _data.writeStrongInterface(listener);
                    this.mRemote.transact(3, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // android.netboosterd.INetBoosterd
            public void unregisterUnsolicitedEventListener(INetBoosterdUnsolicitedEventListener listener) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(INetBoosterd.DESCRIPTOR);
                    _data.writeStrongInterface(listener);
                    this.mRemote.transact(4, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // android.netboosterd.INetBoosterd
            public void registerIpcWakeupEventListener(IIpcWakeupUnsolicitedEventListener listener) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(INetBoosterd.DESCRIPTOR);
                    _data.writeStrongInterface(listener);
                    this.mRemote.transact(5, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // android.netboosterd.INetBoosterd
            public void unregisterIpcWakeupEventListener(IIpcWakeupUnsolicitedEventListener listener) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(INetBoosterd.DESCRIPTOR);
                    _data.writeStrongInterface(listener);
                    this.mRemote.transact(6, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }
        }
    }
}
