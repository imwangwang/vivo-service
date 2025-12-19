package vendor.vivo.hardware.lcmctl;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface ILcmCtl extends IInterface {
    public static final String DESCRIPTOR = "vendor$vivo$hardware$lcmctl$ILcmCtl".replace('$', '.');
    public static final String HASH = "20edbbc9c87be92caf2ce8dbcab3443e217bd91e";
    public static final int VERSION = 1;

    String getFeatureAttribute(String str, String str2, String str3) throws RemoteException;

    String getFeatureVersion() throws RemoteException;

    String getInterfaceHash() throws RemoteException;

    int getInterfaceVersion() throws RemoteException;

    String getProp(String str, String str2) throws RemoteException;

    String getPropVersion() throws RemoteException;

    boolean hasFeature(String str) throws RemoteException;

    boolean hasProperty(String str) throws RemoteException;

    boolean isFeatureSupport() throws RemoteException;

    boolean isFileExist(String str) throws RemoteException;

    boolean isPropSupport() throws RemoteException;

    String readStringFromFile(String str) throws RemoteException;

    boolean setProp(String str, String str2) throws RemoteException;

    public static class Default implements ILcmCtl {
        @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
        public boolean isFileExist(String path) throws RemoteException {
            return false;
        }

        @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
        public String readStringFromFile(String path) throws RemoteException {
            return null;
        }

        @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
        public boolean isFeatureSupport() throws RemoteException {
            return false;
        }

        @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
        public String getFeatureVersion() throws RemoteException {
            return null;
        }

        @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
        public boolean hasFeature(String name) throws RemoteException {
            return false;
        }

        @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
        public String getFeatureAttribute(String feature, String attr, String defaultValue) throws RemoteException {
            return null;
        }

        @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
        public boolean isPropSupport() throws RemoteException {
            return false;
        }

        @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
        public boolean hasProperty(String name) throws RemoteException {
            return false;
        }

        @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
        public String getPropVersion() throws RemoteException {
            return null;
        }

        @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
        public String getProp(String prop, String defaultValue) throws RemoteException {
            return null;
        }

        @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
        public boolean setProp(String prop, String value) throws RemoteException {
            return false;
        }

        @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
        public int getInterfaceVersion() {
            return 0;
        }

        @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
        public String getInterfaceHash() {
            return "";
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements ILcmCtl {
        static final int TRANSACTION_getFeatureAttribute = 6;
        static final int TRANSACTION_getFeatureVersion = 4;
        static final int TRANSACTION_getInterfaceHash = 16777214;
        static final int TRANSACTION_getInterfaceVersion = 16777215;
        static final int TRANSACTION_getProp = 10;
        static final int TRANSACTION_getPropVersion = 9;
        static final int TRANSACTION_hasFeature = 5;
        static final int TRANSACTION_hasProperty = 8;
        static final int TRANSACTION_isFeatureSupport = 3;
        static final int TRANSACTION_isFileExist = 1;
        static final int TRANSACTION_isPropSupport = 7;
        static final int TRANSACTION_readStringFromFile = 2;
        static final int TRANSACTION_setProp = 11;

        public Stub() {
            markVintfStability();
            attachInterface(this, DESCRIPTOR);
        }

        public static ILcmCtl asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(DESCRIPTOR);
            if (iin != null && (iin instanceof ILcmCtl)) {
                return (ILcmCtl) iin;
            }
            return new Proxy(obj);
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return this;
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
                    String _arg0 = data.readString();
                    data.enforceNoDataAvail();
                    boolean _result = isFileExist(_arg0);
                    reply.writeNoException();
                    reply.writeBoolean(_result);
                    return true;
                case 2:
                    String _arg02 = data.readString();
                    data.enforceNoDataAvail();
                    String _result2 = readStringFromFile(_arg02);
                    reply.writeNoException();
                    reply.writeString(_result2);
                    return true;
                case 3:
                    boolean _result3 = isFeatureSupport();
                    reply.writeNoException();
                    reply.writeBoolean(_result3);
                    return true;
                case 4:
                    String _result4 = getFeatureVersion();
                    reply.writeNoException();
                    reply.writeString(_result4);
                    return true;
                case 5:
                    String _arg03 = data.readString();
                    data.enforceNoDataAvail();
                    boolean _result5 = hasFeature(_arg03);
                    reply.writeNoException();
                    reply.writeBoolean(_result5);
                    return true;
                case 6:
                    String _arg04 = data.readString();
                    String _arg1 = data.readString();
                    String _arg2 = data.readString();
                    data.enforceNoDataAvail();
                    String _result6 = getFeatureAttribute(_arg04, _arg1, _arg2);
                    reply.writeNoException();
                    reply.writeString(_result6);
                    return true;
                case 7:
                    boolean _result7 = isPropSupport();
                    reply.writeNoException();
                    reply.writeBoolean(_result7);
                    return true;
                case 8:
                    String _arg05 = data.readString();
                    data.enforceNoDataAvail();
                    boolean _result8 = hasProperty(_arg05);
                    reply.writeNoException();
                    reply.writeBoolean(_result8);
                    return true;
                case 9:
                    String _result9 = getPropVersion();
                    reply.writeNoException();
                    reply.writeString(_result9);
                    return true;
                case 10:
                    String _arg06 = data.readString();
                    String _arg12 = data.readString();
                    data.enforceNoDataAvail();
                    String _result10 = getProp(_arg06, _arg12);
                    reply.writeNoException();
                    reply.writeString(_result10);
                    return true;
                case 11:
                    String _arg07 = data.readString();
                    String _arg13 = data.readString();
                    data.enforceNoDataAvail();
                    boolean _result11 = setProp(_arg07, _arg13);
                    reply.writeNoException();
                    reply.writeBoolean(_result11);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements ILcmCtl {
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

            @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
            public boolean isFileExist(String path) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(path);
                    boolean _status = this.mRemote.transact(1, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method isFileExist is unimplemented.");
                    }
                    _reply.readException();
                    boolean _result = _reply.readBoolean();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
            public String readStringFromFile(String path) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(path);
                    boolean _status = this.mRemote.transact(2, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method readStringFromFile is unimplemented.");
                    }
                    _reply.readException();
                    String _result = _reply.readString();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
            public boolean isFeatureSupport() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(3, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method isFeatureSupport is unimplemented.");
                    }
                    _reply.readException();
                    boolean _result = _reply.readBoolean();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
            public String getFeatureVersion() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(4, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method getFeatureVersion is unimplemented.");
                    }
                    _reply.readException();
                    String _result = _reply.readString();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
            public boolean hasFeature(String name) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(name);
                    boolean _status = this.mRemote.transact(5, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method hasFeature is unimplemented.");
                    }
                    _reply.readException();
                    boolean _result = _reply.readBoolean();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
            public String getFeatureAttribute(String feature, String attr, String defaultValue) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(feature);
                    _data.writeString(attr);
                    _data.writeString(defaultValue);
                    boolean _status = this.mRemote.transact(6, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method getFeatureAttribute is unimplemented.");
                    }
                    _reply.readException();
                    String _result = _reply.readString();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
            public boolean isPropSupport() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(7, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method isPropSupport is unimplemented.");
                    }
                    _reply.readException();
                    boolean _result = _reply.readBoolean();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
            public boolean hasProperty(String name) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(name);
                    boolean _status = this.mRemote.transact(8, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method hasProperty is unimplemented.");
                    }
                    _reply.readException();
                    boolean _result = _reply.readBoolean();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
            public String getPropVersion() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(9, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method getPropVersion is unimplemented.");
                    }
                    _reply.readException();
                    String _result = _reply.readString();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
            public String getProp(String prop, String defaultValue) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(prop);
                    _data.writeString(defaultValue);
                    boolean _status = this.mRemote.transact(10, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method getProp is unimplemented.");
                    }
                    _reply.readException();
                    String _result = _reply.readString();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
            public boolean setProp(String prop, String value) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(prop);
                    _data.writeString(value);
                    boolean _status = this.mRemote.transact(11, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setProp is unimplemented.");
                    }
                    _reply.readException();
                    boolean _result = _reply.readBoolean();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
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

            @Override // vendor.vivo.hardware.lcmctl.ILcmCtl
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
    }
}
