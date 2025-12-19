package vendor.vivo.hardware.vmediametrics;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;
import vendor.vivo.hardware.vmediametrics.IVMediaMetricsCallBack;

/* loaded from: classes.dex */
public interface IVMediaMetrics extends IInterface {
    public static final String DESCRIPTOR = "vendor$vivo$hardware$vmediametrics$IVMediaMetrics".replace('$', '.');
    public static final String HASH = "f04b7089bad5e64f3899b04c5f4fc9ee9a21e05e";
    public static final int VERSION = 1;

    String getInterfaceHash() throws RemoteException;

    int getInterfaceVersion() throws RemoteException;

    void registerCallBack(IVMediaMetricsCallBack iVMediaMetricsCallBack) throws RemoteException;

    void trackMediaMetricsInfo(int i, String str) throws RemoteException;

    void unregisterCallBack(IVMediaMetricsCallBack iVMediaMetricsCallBack) throws RemoteException;

    public static class Default implements IVMediaMetrics {
        @Override // vendor.vivo.hardware.vmediametrics.IVMediaMetrics
        public void trackMediaMetricsInfo(int event_type, String params) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vmediametrics.IVMediaMetrics
        public void registerCallBack(IVMediaMetricsCallBack callback) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vmediametrics.IVMediaMetrics
        public void unregisterCallBack(IVMediaMetricsCallBack callback) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vmediametrics.IVMediaMetrics
        public int getInterfaceVersion() {
            return 0;
        }

        @Override // vendor.vivo.hardware.vmediametrics.IVMediaMetrics
        public String getInterfaceHash() {
            return "";
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IVMediaMetrics {
        static final int TRANSACTION_getInterfaceHash = 16777214;
        static final int TRANSACTION_getInterfaceVersion = 16777215;
        static final int TRANSACTION_registerCallBack = 2;
        static final int TRANSACTION_trackMediaMetricsInfo = 1;
        static final int TRANSACTION_unregisterCallBack = 3;

        public Stub() {
            markVintfStability();
            attachInterface(this, DESCRIPTOR);
        }

        public static IVMediaMetrics asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(DESCRIPTOR);
            if (iin != null && (iin instanceof IVMediaMetrics)) {
                return (IVMediaMetrics) iin;
            }
            return new Proxy(obj);
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return this;
        }

        public static String getDefaultTransactionName(int transactionCode) {
            switch (transactionCode) {
                case 1:
                    return "trackMediaMetricsInfo";
                case 2:
                    return "registerCallBack";
                case 3:
                    return "unregisterCallBack";
                case TRANSACTION_getInterfaceHash /* 16777214 */:
                    return "getInterfaceHash";
                case 16777215:
                    return "getInterfaceVersion";
                default:
                    return null;
            }
        }

        public String getTransactionName(int transactionCode) {
            return getDefaultTransactionName(transactionCode);
        }

        @Override // android.os.Binder
        public boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
            String descriptor = DESCRIPTOR;
            if (code >= 1 && code <= 16777215) {
                data.enforceInterface(descriptor);
            }
            if (code == 1598968902) {
                reply.writeString(descriptor);
                return true;
            }
            if (code == 16777215) {
                reply.writeNoException();
                reply.writeInt(getInterfaceVersion());
                return true;
            }
            if (code == TRANSACTION_getInterfaceHash) {
                reply.writeNoException();
                reply.writeString(getInterfaceHash());
                return true;
            }
            switch (code) {
                case 1:
                    int _arg0 = data.readInt();
                    String _arg1 = data.readString();
                    data.enforceNoDataAvail();
                    trackMediaMetricsInfo(_arg0, _arg1);
                    return true;
                case 2:
                    IVMediaMetricsCallBack _arg02 = IVMediaMetricsCallBack.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    registerCallBack(_arg02);
                    reply.writeNoException();
                    return true;
                case 3:
                    IVMediaMetricsCallBack _arg03 = IVMediaMetricsCallBack.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    unregisterCallBack(_arg03);
                    reply.writeNoException();
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IVMediaMetrics {
            private IBinder mRemote;
            private int mCachedVersion = -1;
            private String mCachedHash = "-1";

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return DESCRIPTOR;
            }

            @Override // vendor.vivo.hardware.vmediametrics.IVMediaMetrics
            public void trackMediaMetricsInfo(int event_type, String params) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(event_type);
                    _data.writeString(params);
                    boolean _status = this.mRemote.transact(1, _data, null, 1);
                    if (!_status) {
                        throw new RemoteException("Method trackMediaMetricsInfo is unimplemented.");
                    }
                } finally {
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vmediametrics.IVMediaMetrics
            public void registerCallBack(IVMediaMetricsCallBack callback) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeStrongInterface(callback);
                    boolean _status = this.mRemote.transact(2, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method registerCallBack is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vmediametrics.IVMediaMetrics
            public void unregisterCallBack(IVMediaMetricsCallBack callback) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeStrongInterface(callback);
                    boolean _status = this.mRemote.transact(3, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method unregisterCallBack is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vmediametrics.IVMediaMetrics
            public int getInterfaceVersion() throws RemoteException {
                if (this.mCachedVersion == -1) {
                    Parcel data = Parcel.obtain(asBinder());
                    Parcel reply = Parcel.obtain();
                    try {
                        data.writeInterfaceToken(DESCRIPTOR);
                        this.mRemote.transact(16777215, data, reply, 0);
                        reply.readException();
                        this.mCachedVersion = reply.readInt();
                    } finally {
                        reply.recycle();
                        data.recycle();
                    }
                }
                return this.mCachedVersion;
            }

            @Override // vendor.vivo.hardware.vmediametrics.IVMediaMetrics
            public synchronized String getInterfaceHash() throws RemoteException {
                if ("-1".equals(this.mCachedHash)) {
                    Parcel data = Parcel.obtain(asBinder());
                    Parcel reply = Parcel.obtain();
                    try {
                        data.writeInterfaceToken(DESCRIPTOR);
                        this.mRemote.transact(Stub.TRANSACTION_getInterfaceHash, data, reply, 0);
                        reply.readException();
                        this.mCachedHash = reply.readString();
                        reply.recycle();
                        data.recycle();
                    } catch (Throwable th) {
                        reply.recycle();
                        data.recycle();
                        throw th;
                    }
                }
                return this.mCachedHash;
            }
        }

        public int getMaxTransactionId() {
            return TRANSACTION_getInterfaceHash;
        }
    }
}
