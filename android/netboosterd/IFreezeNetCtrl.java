package android.netboosterd;

import android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener;
import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface IFreezeNetCtrl extends IInterface {
    public static final String DESCRIPTOR = "android.netboosterd.IFreezeNetCtrl";

    void destroySocket(int i, int i2) throws RemoteException;

    TcpKeyInfoParcel getKeyTcpInfo(int i) throws RemoteException;

    void registerUnsolicitedEventListener(IFreezeNetCtrlUnsolicitedEventListener iFreezeNetCtrlUnsolicitedEventListener) throws RemoteException;

    void setNatInfo(int i) throws RemoteException;

    void setProcessFreezeState(int i, boolean z) throws RemoteException;

    void startTrackerUid(int i) throws RemoteException;

    void stopTrackerUid(int i) throws RemoteException;

    void unregisterUnsolicitedEventListener(IFreezeNetCtrlUnsolicitedEventListener iFreezeNetCtrlUnsolicitedEventListener) throws RemoteException;

    public static class Default implements IFreezeNetCtrl {
        @Override // android.netboosterd.IFreezeNetCtrl
        public void registerUnsolicitedEventListener(IFreezeNetCtrlUnsolicitedEventListener listener) throws RemoteException {
        }

        @Override // android.netboosterd.IFreezeNetCtrl
        public void unregisterUnsolicitedEventListener(IFreezeNetCtrlUnsolicitedEventListener listener) throws RemoteException {
        }

        @Override // android.netboosterd.IFreezeNetCtrl
        public void startTrackerUid(int uid) throws RemoteException {
        }

        @Override // android.netboosterd.IFreezeNetCtrl
        public void stopTrackerUid(int uid) throws RemoteException {
        }

        @Override // android.netboosterd.IFreezeNetCtrl
        public void setProcessFreezeState(int uid, boolean frozen) throws RemoteException {
        }

        @Override // android.netboosterd.IFreezeNetCtrl
        public void setNatInfo(int second) throws RemoteException {
        }

        @Override // android.netboosterd.IFreezeNetCtrl
        public TcpKeyInfoParcel getKeyTcpInfo(int uid) throws RemoteException {
            return null;
        }

        @Override // android.netboosterd.IFreezeNetCtrl
        public void destroySocket(int uid, int pid) throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IFreezeNetCtrl {
        static final int TRANSACTION_destroySocket = 8;
        static final int TRANSACTION_getKeyTcpInfo = 7;
        static final int TRANSACTION_registerUnsolicitedEventListener = 1;
        static final int TRANSACTION_setNatInfo = 6;
        static final int TRANSACTION_setProcessFreezeState = 5;
        static final int TRANSACTION_startTrackerUid = 3;
        static final int TRANSACTION_stopTrackerUid = 4;
        static final int TRANSACTION_unregisterUnsolicitedEventListener = 2;

        public Stub() {
            attachInterface(this, IFreezeNetCtrl.DESCRIPTOR);
        }

        public static IFreezeNetCtrl asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(IFreezeNetCtrl.DESCRIPTOR);
            if (iin != null && (iin instanceof IFreezeNetCtrl)) {
                return (IFreezeNetCtrl) iin;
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
                data.enforceInterface(IFreezeNetCtrl.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(IFreezeNetCtrl.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    IFreezeNetCtrlUnsolicitedEventListener _arg0 = IFreezeNetCtrlUnsolicitedEventListener.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    registerUnsolicitedEventListener(_arg0);
                    reply.writeNoException();
                    return true;
                case 2:
                    IFreezeNetCtrlUnsolicitedEventListener _arg02 = IFreezeNetCtrlUnsolicitedEventListener.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    unregisterUnsolicitedEventListener(_arg02);
                    reply.writeNoException();
                    return true;
                case 3:
                    int _arg03 = data.readInt();
                    data.enforceNoDataAvail();
                    startTrackerUid(_arg03);
                    reply.writeNoException();
                    return true;
                case 4:
                    int _arg04 = data.readInt();
                    data.enforceNoDataAvail();
                    stopTrackerUid(_arg04);
                    reply.writeNoException();
                    return true;
                case 5:
                    int _arg05 = data.readInt();
                    boolean _arg1 = data.readBoolean();
                    data.enforceNoDataAvail();
                    setProcessFreezeState(_arg05, _arg1);
                    reply.writeNoException();
                    return true;
                case 6:
                    int _arg06 = data.readInt();
                    data.enforceNoDataAvail();
                    setNatInfo(_arg06);
                    reply.writeNoException();
                    return true;
                case 7:
                    int _arg07 = data.readInt();
                    data.enforceNoDataAvail();
                    TcpKeyInfoParcel _result = getKeyTcpInfo(_arg07);
                    reply.writeNoException();
                    reply.writeTypedObject(_result, 1);
                    return true;
                case 8:
                    int _arg08 = data.readInt();
                    int _arg12 = data.readInt();
                    data.enforceNoDataAvail();
                    destroySocket(_arg08, _arg12);
                    reply.writeNoException();
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IFreezeNetCtrl {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return IFreezeNetCtrl.DESCRIPTOR;
            }

            @Override // android.netboosterd.IFreezeNetCtrl
            public void registerUnsolicitedEventListener(IFreezeNetCtrlUnsolicitedEventListener listener) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IFreezeNetCtrl.DESCRIPTOR);
                    _data.writeStrongInterface(listener);
                    this.mRemote.transact(1, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // android.netboosterd.IFreezeNetCtrl
            public void unregisterUnsolicitedEventListener(IFreezeNetCtrlUnsolicitedEventListener listener) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IFreezeNetCtrl.DESCRIPTOR);
                    _data.writeStrongInterface(listener);
                    this.mRemote.transact(2, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // android.netboosterd.IFreezeNetCtrl
            public void startTrackerUid(int uid) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IFreezeNetCtrl.DESCRIPTOR);
                    _data.writeInt(uid);
                    this.mRemote.transact(3, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // android.netboosterd.IFreezeNetCtrl
            public void stopTrackerUid(int uid) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IFreezeNetCtrl.DESCRIPTOR);
                    _data.writeInt(uid);
                    this.mRemote.transact(4, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // android.netboosterd.IFreezeNetCtrl
            public void setProcessFreezeState(int uid, boolean frozen) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IFreezeNetCtrl.DESCRIPTOR);
                    _data.writeInt(uid);
                    _data.writeBoolean(frozen);
                    this.mRemote.transact(5, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // android.netboosterd.IFreezeNetCtrl
            public void setNatInfo(int second) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IFreezeNetCtrl.DESCRIPTOR);
                    _data.writeInt(second);
                    this.mRemote.transact(6, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // android.netboosterd.IFreezeNetCtrl
            public TcpKeyInfoParcel getKeyTcpInfo(int uid) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IFreezeNetCtrl.DESCRIPTOR);
                    _data.writeInt(uid);
                    this.mRemote.transact(7, _data, _reply, 0);
                    _reply.readException();
                    TcpKeyInfoParcel _result = (TcpKeyInfoParcel) _reply.readTypedObject(TcpKeyInfoParcel.CREATOR);
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // android.netboosterd.IFreezeNetCtrl
            public void destroySocket(int uid, int pid) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IFreezeNetCtrl.DESCRIPTOR);
                    _data.writeInt(uid);
                    _data.writeInt(pid);
                    this.mRemote.transact(8, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }
        }
    }
}
