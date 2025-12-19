package com.vivo.dr;

import android.location.Location;
import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface IDRClient extends IInterface {
    public static final String DESCRIPTOR = "com.vivo.dr.IDRClient";

    void onReportLocation(Location location, boolean z) throws RemoteException;

    public static class Default implements IDRClient {
        @Override // com.vivo.dr.IDRClient
        public void onReportLocation(Location location, boolean trueGps) throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IDRClient {
        static final int TRANSACTION_onReportLocation = 1;

        public Stub() {
            attachInterface(this, IDRClient.DESCRIPTOR);
        }

        public static IDRClient asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(IDRClient.DESCRIPTOR);
            if (iin != null && (iin instanceof IDRClient)) {
                return (IDRClient) iin;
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
                data.enforceInterface(IDRClient.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(IDRClient.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    Location _arg0 = (Location) data.readTypedObject(Location.CREATOR);
                    boolean _arg1 = data.readBoolean();
                    data.enforceNoDataAvail();
                    onReportLocation(_arg0, _arg1);
                    reply.writeNoException();
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IDRClient {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return IDRClient.DESCRIPTOR;
            }

            @Override // com.vivo.dr.IDRClient
            public void onReportLocation(Location location, boolean trueGps) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IDRClient.DESCRIPTOR);
                    _data.writeTypedObject(location, 0);
                    _data.writeBoolean(trueGps);
                    this.mRemote.transact(1, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }
        }
    }
}
