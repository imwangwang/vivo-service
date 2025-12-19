package com.vivo.dr;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;
import java.util.Map;

/* loaded from: classes.dex */
public interface ILocMonitorCallback extends IInterface {
    public static final String DESCRIPTOR = "com.vivo.dr.ILocMonitorCallback";

    void singleEvent(String str, String str2, long j, long j2, Map map) throws RemoteException;

    public static class Default implements ILocMonitorCallback {
        @Override // com.vivo.dr.ILocMonitorCallback
        public void singleEvent(String moduleId, String eventId, long startTime, long duration, Map content) throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements ILocMonitorCallback {
        static final int TRANSACTION_singleEvent = 1;

        public Stub() {
            attachInterface(this, ILocMonitorCallback.DESCRIPTOR);
        }

        public static ILocMonitorCallback asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(ILocMonitorCallback.DESCRIPTOR);
            if (iin != null && (iin instanceof ILocMonitorCallback)) {
                return (ILocMonitorCallback) iin;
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
                data.enforceInterface(ILocMonitorCallback.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(ILocMonitorCallback.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    String _arg0 = data.readString();
                    String _arg1 = data.readString();
                    long _arg2 = data.readLong();
                    long _arg3 = data.readLong();
                    ClassLoader cl = getClass().getClassLoader();
                    Map _arg4 = data.readHashMap(cl);
                    data.enforceNoDataAvail();
                    singleEvent(_arg0, _arg1, _arg2, _arg3, _arg4);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements ILocMonitorCallback {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return ILocMonitorCallback.DESCRIPTOR;
            }

            @Override // com.vivo.dr.ILocMonitorCallback
            public void singleEvent(String moduleId, String eventId, long startTime, long duration, Map content) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(ILocMonitorCallback.DESCRIPTOR);
                    _data.writeString(moduleId);
                    _data.writeString(eventId);
                    _data.writeLong(startTime);
                    _data.writeLong(duration);
                    _data.writeMap(content);
                    this.mRemote.transact(1, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }
        }
    }
}
