package com.android.server.location.sdk;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;
import com.android.server.location.sdk.IVivoLocationGeofenceListenerCallback;
import java.util.List;

/* loaded from: classes.dex */
public interface IVivoLocationGeofenceCallback extends IInterface {
    public static final String DESCRIPTOR = "com.android.server.location.sdk.IVivoLocationGeofenceCallback";

    void onGeofenceChange(String str, int i, double d, double d2, IVivoLocationGeofenceListenerCallback iVivoLocationGeofenceListenerCallback) throws RemoteException;

    void onWifiFenceChange(String str, List<String> list, IVivoLocationGeofenceListenerCallback iVivoLocationGeofenceListenerCallback) throws RemoteException;

    public static class Default implements IVivoLocationGeofenceCallback {
        @Override // com.android.server.location.sdk.IVivoLocationGeofenceCallback
        public void onGeofenceChange(String id, int state, double lat, double lng, IVivoLocationGeofenceListenerCallback onCompleteCallback) throws RemoteException {
        }

        @Override // com.android.server.location.sdk.IVivoLocationGeofenceCallback
        public void onWifiFenceChange(String id, List<String> matchWifiLists, IVivoLocationGeofenceListenerCallback onCompleteCallback) throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IVivoLocationGeofenceCallback {
        static final int TRANSACTION_onGeofenceChange = 1;
        static final int TRANSACTION_onWifiFenceChange = 2;

        public Stub() {
            attachInterface(this, IVivoLocationGeofenceCallback.DESCRIPTOR);
        }

        public static IVivoLocationGeofenceCallback asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(IVivoLocationGeofenceCallback.DESCRIPTOR);
            if (iin != null && (iin instanceof IVivoLocationGeofenceCallback)) {
                return (IVivoLocationGeofenceCallback) iin;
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
                data.enforceInterface(IVivoLocationGeofenceCallback.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(IVivoLocationGeofenceCallback.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    String _arg0 = data.readString();
                    int _arg1 = data.readInt();
                    double _arg2 = data.readDouble();
                    double _arg3 = data.readDouble();
                    IVivoLocationGeofenceListenerCallback _arg4 = IVivoLocationGeofenceListenerCallback.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    onGeofenceChange(_arg0, _arg1, _arg2, _arg3, _arg4);
                    reply.writeNoException();
                    return true;
                case 2:
                    String _arg02 = data.readString();
                    List<String> _arg12 = data.createStringArrayList();
                    IVivoLocationGeofenceListenerCallback _arg22 = IVivoLocationGeofenceListenerCallback.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    onWifiFenceChange(_arg02, _arg12, _arg22);
                    reply.writeNoException();
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IVivoLocationGeofenceCallback {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return IVivoLocationGeofenceCallback.DESCRIPTOR;
            }

            @Override // com.android.server.location.sdk.IVivoLocationGeofenceCallback
            public void onGeofenceChange(String id, int state, double lat, double lng, IVivoLocationGeofenceListenerCallback onCompleteCallback) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IVivoLocationGeofenceCallback.DESCRIPTOR);
                    _data.writeString(id);
                    _data.writeInt(state);
                    _data.writeDouble(lat);
                    _data.writeDouble(lng);
                    _data.writeStrongInterface(onCompleteCallback);
                    this.mRemote.transact(1, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.android.server.location.sdk.IVivoLocationGeofenceCallback
            public void onWifiFenceChange(String id, List<String> matchWifiLists, IVivoLocationGeofenceListenerCallback onCompleteCallback) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IVivoLocationGeofenceCallback.DESCRIPTOR);
                    _data.writeString(id);
                    _data.writeStringList(matchWifiLists);
                    _data.writeStrongInterface(onCompleteCallback);
                    this.mRemote.transact(2, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }
        }
    }
}
