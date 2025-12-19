package com.samsung.slsi.telephony.aidl;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface ISarServiceCallback extends IInterface {
    public static final String DESCRIPTOR = "com.samsung.slsi.telephony.aidl.ISarServiceCallback";

    void notifyRfConnection(int i, int i2) throws RemoteException;

    public static class Default implements ISarServiceCallback {
        @Override // com.samsung.slsi.telephony.aidl.ISarServiceCallback
        public void notifyRfConnection(int rfstate, int phoneId) throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements ISarServiceCallback {
        static final int TRANSACTION_notifyRfConnection = 1;

        public Stub() {
            attachInterface(this, ISarServiceCallback.DESCRIPTOR);
        }

        public static ISarServiceCallback asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(ISarServiceCallback.DESCRIPTOR);
            if (iin != null && (iin instanceof ISarServiceCallback)) {
                return (ISarServiceCallback) iin;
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
                data.enforceInterface(ISarServiceCallback.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(ISarServiceCallback.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    int _arg0 = data.readInt();
                    int _arg1 = data.readInt();
                    data.enforceNoDataAvail();
                    notifyRfConnection(_arg0, _arg1);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements ISarServiceCallback {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return ISarServiceCallback.DESCRIPTOR;
            }

            @Override // com.samsung.slsi.telephony.aidl.ISarServiceCallback
            public void notifyRfConnection(int rfstate, int phoneId) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(ISarServiceCallback.DESCRIPTOR);
                    _data.writeInt(rfstate);
                    _data.writeInt(phoneId);
                    this.mRemote.transact(1, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }
        }
    }
}
