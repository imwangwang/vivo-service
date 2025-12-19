package vendor.vivo.hardware.vcode;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface IEventTransfer extends IInterface {
    public static final String DESCRIPTOR = "vendor$vivo$hardware$vcode$IEventTransfer".replace('$', '.');
    public static final String HASH = "69e74343cccf5db912f3c6fd09038e29312c128b";
    public static final int VERSION = 1;

    String getInterfaceHash() throws RemoteException;

    int getInterfaceVersion() throws RemoteException;

    void trackEvent(String str, String str2, String str3) throws RemoteException;

    void trackEventData(String str, String str2, String str3, byte[] bArr, int i) throws RemoteException;

    public static class Default implements IEventTransfer {
        @Override // vendor.vivo.hardware.vcode.IEventTransfer
        public void trackEvent(String moduleId, String eventId, String params) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vcode.IEventTransfer
        public void trackEventData(String moduleId, String eventId, String fn, byte[] data, int size) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vcode.IEventTransfer
        public int getInterfaceVersion() {
            return 0;
        }

        @Override // vendor.vivo.hardware.vcode.IEventTransfer
        public String getInterfaceHash() {
            return "";
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IEventTransfer {
        static final int TRANSACTION_getInterfaceHash = 16777214;
        static final int TRANSACTION_getInterfaceVersion = 16777215;
        static final int TRANSACTION_trackEvent = 1;
        static final int TRANSACTION_trackEventData = 2;

        public Stub() {
            markVintfStability();
            attachInterface(this, DESCRIPTOR);
        }

        public static IEventTransfer asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(DESCRIPTOR);
            if (iin != null && (iin instanceof IEventTransfer)) {
                return (IEventTransfer) iin;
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
                    return "trackEvent";
                case 2:
                    return "trackEventData";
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
            if (code != 16777215) {
                if (code == TRANSACTION_getInterfaceHash) {
                    reply.writeNoException();
                    reply.writeString(getInterfaceHash());
                    return true;
                }
                switch (code) {
                    case 1:
                        String _arg0 = data.readString();
                        String _arg1 = data.readString();
                        String _arg2 = data.readString();
                        data.enforceNoDataAvail();
                        trackEvent(_arg0, _arg1, _arg2);
                        reply.writeNoException();
                        return true;
                    case 2:
                        String _arg02 = data.readString();
                        String _arg12 = data.readString();
                        String _arg22 = data.readString();
                        byte[] _arg3 = data.createByteArray();
                        int _arg4 = data.readInt();
                        data.enforceNoDataAvail();
                        trackEventData(_arg02, _arg12, _arg22, _arg3, _arg4);
                        reply.writeNoException();
                        return true;
                    default:
                        return super.onTransact(code, data, reply, flags);
                }
            }
            reply.writeNoException();
            reply.writeInt(getInterfaceVersion());
            return true;
        }

        private static class Proxy implements IEventTransfer {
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

            @Override // vendor.vivo.hardware.vcode.IEventTransfer
            public void trackEvent(String moduleId, String eventId, String params) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(moduleId);
                    _data.writeString(eventId);
                    _data.writeString(params);
                    boolean _status = this.mRemote.transact(1, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method trackEvent is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vcode.IEventTransfer
            public void trackEventData(String moduleId, String eventId, String fn, byte[] data, int size) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(moduleId);
                    _data.writeString(eventId);
                    _data.writeString(fn);
                    _data.writeByteArray(data);
                    _data.writeInt(size);
                    boolean _status = this.mRemote.transact(2, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method trackEventData is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vcode.IEventTransfer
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

            @Override // vendor.vivo.hardware.vcode.IEventTransfer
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
