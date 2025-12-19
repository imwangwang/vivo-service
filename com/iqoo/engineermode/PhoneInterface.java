package com.iqoo.engineermode;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;
import com.iqoo.engineermode.PhoneInterfaceCallBack;

/* loaded from: classes.dex */
public interface PhoneInterface extends IInterface {
    public static final String DESCRIPTOR = "com.iqoo.engineermode.PhoneInterface";

    void registerListener(PhoneInterfaceCallBack phoneInterfaceCallBack) throws RemoteException;

    String sendATCommand(String str, int i) throws RemoteException;

    void unregisterListener(PhoneInterfaceCallBack phoneInterfaceCallBack) throws RemoteException;

    public static class Default implements PhoneInterface {
        @Override // com.iqoo.engineermode.PhoneInterface
        public void registerListener(PhoneInterfaceCallBack callBack) throws RemoteException {
        }

        @Override // com.iqoo.engineermode.PhoneInterface
        public void unregisterListener(PhoneInterfaceCallBack callBack) throws RemoteException {
        }

        @Override // com.iqoo.engineermode.PhoneInterface
        public String sendATCommand(String atCommand, int phone) throws RemoteException {
            return null;
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements PhoneInterface {
        static final int TRANSACTION_registerListener = 1;
        static final int TRANSACTION_sendATCommand = 3;
        static final int TRANSACTION_unregisterListener = 2;

        public Stub() {
            attachInterface(this, PhoneInterface.DESCRIPTOR);
        }

        public static PhoneInterface asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(PhoneInterface.DESCRIPTOR);
            if (iin != null && (iin instanceof PhoneInterface)) {
                return (PhoneInterface) iin;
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
                data.enforceInterface(PhoneInterface.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(PhoneInterface.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    PhoneInterfaceCallBack _arg0 = PhoneInterfaceCallBack.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    registerListener(_arg0);
                    reply.writeNoException();
                    return true;
                case 2:
                    PhoneInterfaceCallBack _arg02 = PhoneInterfaceCallBack.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    unregisterListener(_arg02);
                    reply.writeNoException();
                    return true;
                case 3:
                    String _arg03 = data.readString();
                    int _arg1 = data.readInt();
                    data.enforceNoDataAvail();
                    String _result = sendATCommand(_arg03, _arg1);
                    reply.writeNoException();
                    reply.writeString(_result);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements PhoneInterface {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return PhoneInterface.DESCRIPTOR;
            }

            @Override // com.iqoo.engineermode.PhoneInterface
            public void registerListener(PhoneInterfaceCallBack callBack) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(PhoneInterface.DESCRIPTOR);
                    _data.writeStrongInterface(callBack);
                    this.mRemote.transact(1, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.iqoo.engineermode.PhoneInterface
            public void unregisterListener(PhoneInterfaceCallBack callBack) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(PhoneInterface.DESCRIPTOR);
                    _data.writeStrongInterface(callBack);
                    this.mRemote.transact(2, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.iqoo.engineermode.PhoneInterface
            public String sendATCommand(String atCommand, int phone) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(PhoneInterface.DESCRIPTOR);
                    _data.writeString(atCommand);
                    _data.writeInt(phone);
                    this.mRemote.transact(3, _data, _reply, 0);
                    _reply.readException();
                    String _result = _reply.readString();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }
        }
    }
}
