package vendor.pixelworks.hardware.display;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface IIrisCallback extends IInterface {
    public static final String DESCRIPTOR = "vendor$pixelworks$hardware$display$IIrisCallback".replace('$', '.');
    public static final String HASH = "02c8c5526cbde39f502b3bf8cccaf196c81de25f";
    public static final int VERSION = 1;

    String getInterfaceHash() throws RemoteException;

    int getInterfaceVersion() throws RemoteException;

    int onCalibratePatternChanged(long j, int i) throws RemoteException;

    ContentSamples onContentSamplingRequested(long j, int i, long j2) throws RemoteException;

    void onDisplayPowerChanged(long j, int i) throws RemoteException;

    void onFeatureChanged(int i, int[] iArr) throws RemoteException;

    void onRefreshRequested(long j) throws RemoteException;

    public static class Default implements IIrisCallback {
        @Override // vendor.pixelworks.hardware.display.IIrisCallback
        public void onFeatureChanged(int type, int[] values) throws RemoteException {
        }

        @Override // vendor.pixelworks.hardware.display.IIrisCallback
        public void onRefreshRequested(long display) throws RemoteException {
        }

        @Override // vendor.pixelworks.hardware.display.IIrisCallback
        public int onCalibratePatternChanged(long display, int pattern) throws RemoteException {
            return 0;
        }

        @Override // vendor.pixelworks.hardware.display.IIrisCallback
        public void onDisplayPowerChanged(long display, int mode) throws RemoteException {
        }

        @Override // vendor.pixelworks.hardware.display.IIrisCallback
        public ContentSamples onContentSamplingRequested(long display, int action, long maxFrames) throws RemoteException {
            return null;
        }

        @Override // vendor.pixelworks.hardware.display.IIrisCallback
        public int getInterfaceVersion() {
            return 0;
        }

        @Override // vendor.pixelworks.hardware.display.IIrisCallback
        public String getInterfaceHash() {
            return "";
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IIrisCallback {
        static final int TRANSACTION_getInterfaceHash = 16777214;
        static final int TRANSACTION_getInterfaceVersion = 16777215;
        static final int TRANSACTION_onCalibratePatternChanged = 3;
        static final int TRANSACTION_onContentSamplingRequested = 5;
        static final int TRANSACTION_onDisplayPowerChanged = 4;
        static final int TRANSACTION_onFeatureChanged = 1;
        static final int TRANSACTION_onRefreshRequested = 2;

        public Stub() {
            markVintfStability();
            attachInterface(this, DESCRIPTOR);
        }

        public static IIrisCallback asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(DESCRIPTOR);
            if (iin != null && (iin instanceof IIrisCallback)) {
                return (IIrisCallback) iin;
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
                    return "onFeatureChanged";
                case 2:
                    return "onRefreshRequested";
                case 3:
                    return "onCalibratePatternChanged";
                case 4:
                    return "onDisplayPowerChanged";
                case 5:
                    return "onContentSamplingRequested";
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
                    int[] _arg1 = data.createIntArray();
                    data.enforceNoDataAvail();
                    onFeatureChanged(_arg0, _arg1);
                    reply.writeNoException();
                    return true;
                case 2:
                    long _arg02 = data.readLong();
                    data.enforceNoDataAvail();
                    onRefreshRequested(_arg02);
                    reply.writeNoException();
                    return true;
                case 3:
                    long _arg03 = data.readLong();
                    int _arg12 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result = onCalibratePatternChanged(_arg03, _arg12);
                    reply.writeNoException();
                    reply.writeInt(_result);
                    return true;
                case 4:
                    long _arg04 = data.readLong();
                    int _arg13 = data.readInt();
                    data.enforceNoDataAvail();
                    onDisplayPowerChanged(_arg04, _arg13);
                    reply.writeNoException();
                    return true;
                case 5:
                    long _arg05 = data.readLong();
                    int _arg14 = data.readInt();
                    long _arg2 = data.readLong();
                    data.enforceNoDataAvail();
                    ContentSamples _result2 = onContentSamplingRequested(_arg05, _arg14, _arg2);
                    reply.writeNoException();
                    reply.writeTypedObject(_result2, 1);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IIrisCallback {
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

            @Override // vendor.pixelworks.hardware.display.IIrisCallback
            public void onFeatureChanged(int type, int[] values) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(type);
                    _data.writeIntArray(values);
                    boolean _status = this.mRemote.transact(1, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method onFeatureChanged is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.pixelworks.hardware.display.IIrisCallback
            public void onRefreshRequested(long display) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeLong(display);
                    boolean _status = this.mRemote.transact(2, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method onRefreshRequested is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.pixelworks.hardware.display.IIrisCallback
            public int onCalibratePatternChanged(long display, int pattern) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeLong(display);
                    _data.writeInt(pattern);
                    boolean _status = this.mRemote.transact(3, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method onCalibratePatternChanged is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.pixelworks.hardware.display.IIrisCallback
            public void onDisplayPowerChanged(long display, int mode) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeLong(display);
                    _data.writeInt(mode);
                    boolean _status = this.mRemote.transact(4, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method onDisplayPowerChanged is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.pixelworks.hardware.display.IIrisCallback
            public ContentSamples onContentSamplingRequested(long display, int action, long maxFrames) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeLong(display);
                    _data.writeInt(action);
                    _data.writeLong(maxFrames);
                    boolean _status = this.mRemote.transact(5, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method onContentSamplingRequested is unimplemented.");
                    }
                    _reply.readException();
                    ContentSamples _result = (ContentSamples) _reply.readTypedObject(ContentSamples.CREATOR);
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.pixelworks.hardware.display.IIrisCallback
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

            @Override // vendor.pixelworks.hardware.display.IIrisCallback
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
