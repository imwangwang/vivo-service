package com.samsung.slsi.telephony.aidl;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;
import com.samsung.slsi.telephony.aidl.ISarServiceCallback;

/* loaded from: classes.dex */
public interface ISarService extends IInterface {
    public static final String DESCRIPTOR = "com.samsung.slsi.telephony.aidl.ISarService";

    void getState(int i) throws RemoteException;

    void registerCallback(ISarServiceCallback iSarServiceCallback) throws RemoteException;

    void setState(int i, int i2) throws RemoteException;

    public static class Default implements ISarService {
        @Override // com.samsung.slsi.telephony.aidl.ISarService
        public void registerCallback(ISarServiceCallback cb) throws RemoteException {
        }

        @Override // com.samsung.slsi.telephony.aidl.ISarService
        public void setState(int state, int phoneId) throws RemoteException {
        }

        @Override // com.samsung.slsi.telephony.aidl.ISarService
        public void getState(int phoneId) throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements ISarService {
        static final int TRANSACTION_getState = 3;
        static final int TRANSACTION_registerCallback = 1;
        static final int TRANSACTION_setState = 2;

        public Stub() {
            attachInterface(this, ISarService.DESCRIPTOR);
        }

        public static ISarService asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(ISarService.DESCRIPTOR);
            if (iin != null && (iin instanceof ISarService)) {
                return (ISarService) iin;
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
                data.enforceInterface(ISarService.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(ISarService.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    ISarServiceCallback _arg0 = ISarServiceCallback.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    registerCallback(_arg0);
                    return true;
                case 2:
                    int _arg02 = data.readInt();
                    int _arg1 = data.readInt();
                    data.enforceNoDataAvail();
                    setState(_arg02, _arg1);
                    return true;
                case 3:
                    int _arg03 = data.readInt();
                    data.enforceNoDataAvail();
                    getState(_arg03);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements ISarService {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return ISarService.DESCRIPTOR;
            }

            @Override // com.samsung.slsi.telephony.aidl.ISarService
            public void registerCallback(ISarServiceCallback cb) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(ISarService.DESCRIPTOR);
                    _data.writeStrongInterface(cb);
                    this.mRemote.transact(1, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.samsung.slsi.telephony.aidl.ISarService
            public void setState(int state, int phoneId) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(ISarService.DESCRIPTOR);
                    _data.writeInt(state);
                    _data.writeInt(phoneId);
                    this.mRemote.transact(2, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.samsung.slsi.telephony.aidl.ISarService
            public void getState(int phoneId) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(ISarService.DESCRIPTOR);
                    _data.writeInt(phoneId);
                    this.mRemote.transact(3, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }
        }
    }
}
