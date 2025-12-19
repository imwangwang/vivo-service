package android.netboosterd;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface IFreezeNetCtrlUnsolicitedEventListener extends IInterface {
    public static final String DESCRIPTOR = "android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener";

    void onHbDisconnect(int i, TcpInfoParcel tcpInfoParcel) throws RemoteException;

    void onHbDiscover(int i, TcpInfoParcel tcpInfoParcel) throws RemoteException;

    void onHbRefresh(int i, TcpInfoParcel tcpInfoParcel) throws RemoteException;

    void onNetPacketInput(int i, int i2, TcpInfoParcel tcpInfoParcel) throws RemoteException;

    void onRegistered() throws RemoteException;

    void onSockError(int i, TcpInfoParcel tcpInfoParcel) throws RemoteException;

    void onTcpConnect(TcpInfoParcel tcpInfoParcel) throws RemoteException;

    void onTcpDisConnect(TcpInfoParcel tcpInfoParcel) throws RemoteException;

    public static class Default implements IFreezeNetCtrlUnsolicitedEventListener {
        @Override // android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener
        public void onRegistered() throws RemoteException {
        }

        @Override // android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener
        public void onNetPacketInput(int uid, int flag, TcpInfoParcel tcpInfo) throws RemoteException {
        }

        @Override // android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener
        public void onSockError(int errReason, TcpInfoParcel tcpInfo) throws RemoteException {
        }

        @Override // android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener
        public void onTcpConnect(TcpInfoParcel tcpInfo) throws RemoteException {
        }

        @Override // android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener
        public void onTcpDisConnect(TcpInfoParcel tcpInfo) throws RemoteException {
        }

        @Override // android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener
        public void onHbDiscover(int uid, TcpInfoParcel tcpInfo) throws RemoteException {
        }

        @Override // android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener
        public void onHbDisconnect(int uid, TcpInfoParcel tcpInfo) throws RemoteException {
        }

        @Override // android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener
        public void onHbRefresh(int uid, TcpInfoParcel tcpInfo) throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IFreezeNetCtrlUnsolicitedEventListener {
        static final int TRANSACTION_onHbDisconnect = 7;
        static final int TRANSACTION_onHbDiscover = 6;
        static final int TRANSACTION_onHbRefresh = 8;
        static final int TRANSACTION_onNetPacketInput = 2;
        static final int TRANSACTION_onRegistered = 1;
        static final int TRANSACTION_onSockError = 3;
        static final int TRANSACTION_onTcpConnect = 4;
        static final int TRANSACTION_onTcpDisConnect = 5;

        public Stub() {
            attachInterface(this, IFreezeNetCtrlUnsolicitedEventListener.DESCRIPTOR);
        }

        public static IFreezeNetCtrlUnsolicitedEventListener asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(IFreezeNetCtrlUnsolicitedEventListener.DESCRIPTOR);
            if (iin != null && (iin instanceof IFreezeNetCtrlUnsolicitedEventListener)) {
                return (IFreezeNetCtrlUnsolicitedEventListener) iin;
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
                data.enforceInterface(IFreezeNetCtrlUnsolicitedEventListener.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(IFreezeNetCtrlUnsolicitedEventListener.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    onRegistered();
                    return true;
                case 2:
                    int _arg0 = data.readInt();
                    int _arg1 = data.readInt();
                    TcpInfoParcel _arg2 = (TcpInfoParcel) data.readTypedObject(TcpInfoParcel.CREATOR);
                    data.enforceNoDataAvail();
                    onNetPacketInput(_arg0, _arg1, _arg2);
                    return true;
                case 3:
                    int _arg02 = data.readInt();
                    TcpInfoParcel _arg12 = (TcpInfoParcel) data.readTypedObject(TcpInfoParcel.CREATOR);
                    data.enforceNoDataAvail();
                    onSockError(_arg02, _arg12);
                    return true;
                case 4:
                    TcpInfoParcel _arg03 = (TcpInfoParcel) data.readTypedObject(TcpInfoParcel.CREATOR);
                    data.enforceNoDataAvail();
                    onTcpConnect(_arg03);
                    return true;
                case 5:
                    TcpInfoParcel _arg04 = (TcpInfoParcel) data.readTypedObject(TcpInfoParcel.CREATOR);
                    data.enforceNoDataAvail();
                    onTcpDisConnect(_arg04);
                    return true;
                case 6:
                    int _arg05 = data.readInt();
                    TcpInfoParcel _arg13 = (TcpInfoParcel) data.readTypedObject(TcpInfoParcel.CREATOR);
                    data.enforceNoDataAvail();
                    onHbDiscover(_arg05, _arg13);
                    return true;
                case 7:
                    int _arg06 = data.readInt();
                    TcpInfoParcel _arg14 = (TcpInfoParcel) data.readTypedObject(TcpInfoParcel.CREATOR);
                    data.enforceNoDataAvail();
                    onHbDisconnect(_arg06, _arg14);
                    return true;
                case 8:
                    int _arg07 = data.readInt();
                    TcpInfoParcel _arg15 = (TcpInfoParcel) data.readTypedObject(TcpInfoParcel.CREATOR);
                    data.enforceNoDataAvail();
                    onHbRefresh(_arg07, _arg15);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IFreezeNetCtrlUnsolicitedEventListener {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return IFreezeNetCtrlUnsolicitedEventListener.DESCRIPTOR;
            }

            @Override // android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener
            public void onRegistered() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFreezeNetCtrlUnsolicitedEventListener.DESCRIPTOR);
                    this.mRemote.transact(1, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener
            public void onNetPacketInput(int uid, int flag, TcpInfoParcel tcpInfo) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFreezeNetCtrlUnsolicitedEventListener.DESCRIPTOR);
                    _data.writeInt(uid);
                    _data.writeInt(flag);
                    _data.writeTypedObject(tcpInfo, 0);
                    this.mRemote.transact(2, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener
            public void onSockError(int errReason, TcpInfoParcel tcpInfo) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFreezeNetCtrlUnsolicitedEventListener.DESCRIPTOR);
                    _data.writeInt(errReason);
                    _data.writeTypedObject(tcpInfo, 0);
                    this.mRemote.transact(3, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener
            public void onTcpConnect(TcpInfoParcel tcpInfo) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFreezeNetCtrlUnsolicitedEventListener.DESCRIPTOR);
                    _data.writeTypedObject(tcpInfo, 0);
                    this.mRemote.transact(4, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener
            public void onTcpDisConnect(TcpInfoParcel tcpInfo) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFreezeNetCtrlUnsolicitedEventListener.DESCRIPTOR);
                    _data.writeTypedObject(tcpInfo, 0);
                    this.mRemote.transact(5, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener
            public void onHbDiscover(int uid, TcpInfoParcel tcpInfo) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFreezeNetCtrlUnsolicitedEventListener.DESCRIPTOR);
                    _data.writeInt(uid);
                    _data.writeTypedObject(tcpInfo, 0);
                    this.mRemote.transact(6, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener
            public void onHbDisconnect(int uid, TcpInfoParcel tcpInfo) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFreezeNetCtrlUnsolicitedEventListener.DESCRIPTOR);
                    _data.writeInt(uid);
                    _data.writeTypedObject(tcpInfo, 0);
                    this.mRemote.transact(7, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // android.netboosterd.IFreezeNetCtrlUnsolicitedEventListener
            public void onHbRefresh(int uid, TcpInfoParcel tcpInfo) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFreezeNetCtrlUnsolicitedEventListener.DESCRIPTOR);
                    _data.writeInt(uid);
                    _data.writeTypedObject(tcpInfo, 0);
                    this.mRemote.transact(8, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }
        }
    }
}
