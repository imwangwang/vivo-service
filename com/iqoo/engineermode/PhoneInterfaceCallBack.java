package com.iqoo.engineermode;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface PhoneInterfaceCallBack extends IInterface {
    public static final String DESCRIPTOR = "com.iqoo.engineermode.PhoneInterfaceCallBack";

    int updata(int i, int i2, String str) throws RemoteException;

    public static class Default implements PhoneInterfaceCallBack {
        @Override // com.iqoo.engineermode.PhoneInterfaceCallBack
        public int updata(int type, int ant, String data) throws RemoteException {
            return 0;
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements PhoneInterfaceCallBack {
        static final int TRANSACTION_updata = 1;

        public Stub() {
            attachInterface(this, PhoneInterfaceCallBack.DESCRIPTOR);
        }

        public static PhoneInterfaceCallBack asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(PhoneInterfaceCallBack.DESCRIPTOR);
            if (iin != null && (iin instanceof PhoneInterfaceCallBack)) {
                return (PhoneInterfaceCallBack) iin;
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
                data.enforceInterface(PhoneInterfaceCallBack.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(PhoneInterfaceCallBack.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    int _arg0 = data.readInt();
                    int _arg1 = data.readInt();
                    String _arg2 = data.readString();
                    data.enforceNoDataAvail();
                    int _result = updata(_arg0, _arg1, _arg2);
                    reply.writeNoException();
                    reply.writeInt(_result);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements PhoneInterfaceCallBack {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return PhoneInterfaceCallBack.DESCRIPTOR;
            }

            @Override // com.iqoo.engineermode.PhoneInterfaceCallBack
            public int updata(int type, int ant, String data) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(PhoneInterfaceCallBack.DESCRIPTOR);
                    _data.writeInt(type);
                    _data.writeInt(ant);
                    _data.writeString(data);
                    this.mRemote.transact(1, _data, _reply, 0);
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }
        }
    }
}
