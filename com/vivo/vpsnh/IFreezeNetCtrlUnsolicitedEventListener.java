package com.vivo.vpsnh;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface IFreezeNetCtrlUnsolicitedEventListener extends IInterface {
    public static final String DESCRIPTOR = "com.vivo.vpsnh.IFreezeNetCtrlUnsolicitedEventListener";

    void onRegistered() throws RemoteException;

    void onTcpConnect(TcpInfoParcel tcpInfoParcel) throws RemoteException;

    void onTcpDisConnect(TcpInfoParcel tcpInfoParcel) throws RemoteException;

    void onTcpError(int i, TcpInfoParcel tcpInfoParcel) throws RemoteException;

    void onTcpPacketInput(int i, TcpInfoParcel tcpInfoParcel, TcpPacketParcel tcpPacketParcel) throws RemoteException;

    public static class Default implements IFreezeNetCtrlUnsolicitedEventListener {
        @Override // com.vivo.vpsnh.IFreezeNetCtrlUnsolicitedEventListener
        public void onRegistered() throws RemoteException {
        }

        @Override // com.vivo.vpsnh.IFreezeNetCtrlUnsolicitedEventListener
        public void onTcpPacketInput(int uid, TcpInfoParcel tcpInfo, TcpPacketParcel tcpPacket) throws RemoteException {
        }

        @Override // com.vivo.vpsnh.IFreezeNetCtrlUnsolicitedEventListener
        public void onTcpError(int errReason, TcpInfoParcel tcpInfo) throws RemoteException {
        }

        @Override // com.vivo.vpsnh.IFreezeNetCtrlUnsolicitedEventListener
        public void onTcpConnect(TcpInfoParcel tcpInfo) throws RemoteException {
        }

        @Override // com.vivo.vpsnh.IFreezeNetCtrlUnsolicitedEventListener
        public void onTcpDisConnect(TcpInfoParcel tcpInfo) throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IFreezeNetCtrlUnsolicitedEventListener {
        static final int TRANSACTION_onRegistered = 1;
        static final int TRANSACTION_onTcpConnect = 4;
        static final int TRANSACTION_onTcpDisConnect = 5;
        static final int TRANSACTION_onTcpError = 3;
        static final int TRANSACTION_onTcpPacketInput = 2;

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
                    TcpInfoParcel _arg1 = (TcpInfoParcel) data.readTypedObject(TcpInfoParcel.CREATOR);
                    TcpPacketParcel _arg2 = (TcpPacketParcel) data.readTypedObject(TcpPacketParcel.CREATOR);
                    data.enforceNoDataAvail();
                    onTcpPacketInput(_arg0, _arg1, _arg2);
                    return true;
                case 3:
                    int _arg02 = data.readInt();
                    TcpInfoParcel _arg12 = (TcpInfoParcel) data.readTypedObject(TcpInfoParcel.CREATOR);
                    data.enforceNoDataAvail();
                    onTcpError(_arg02, _arg12);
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

            @Override // com.vivo.vpsnh.IFreezeNetCtrlUnsolicitedEventListener
            public void onRegistered() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFreezeNetCtrlUnsolicitedEventListener.DESCRIPTOR);
                    this.mRemote.transact(1, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.vpsnh.IFreezeNetCtrlUnsolicitedEventListener
            public void onTcpPacketInput(int uid, TcpInfoParcel tcpInfo, TcpPacketParcel tcpPacket) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFreezeNetCtrlUnsolicitedEventListener.DESCRIPTOR);
                    _data.writeInt(uid);
                    _data.writeTypedObject(tcpInfo, 0);
                    _data.writeTypedObject(tcpPacket, 0);
                    this.mRemote.transact(2, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.vpsnh.IFreezeNetCtrlUnsolicitedEventListener
            public void onTcpError(int errReason, TcpInfoParcel tcpInfo) throws RemoteException {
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

            @Override // com.vivo.vpsnh.IFreezeNetCtrlUnsolicitedEventListener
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

            @Override // com.vivo.vpsnh.IFreezeNetCtrlUnsolicitedEventListener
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
        }
    }
}
