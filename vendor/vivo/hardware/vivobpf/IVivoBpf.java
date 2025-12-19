package vendor.vivo.hardware.vivobpf;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.ParcelFileDescriptor;
import android.os.RemoteException;
import vendor.vivo.hardware.vivobpf.IVivoBpfCallback;

/* loaded from: classes.dex */
public interface IVivoBpf extends IInterface {
    public static final String DESCRIPTOR = "vendor$vivo$hardware$vivobpf$IVivoBpf".replace('$', '.');
    public static final String HASH = "44736d6ee1fe2649649f6ca67e0b71c93a52f5ce";
    public static final int VERSION = 1;

    String getInterfaceHash() throws RemoteException;

    int getInterfaceVersion() throws RemoteException;

    byte[] vbpfReadCloudBpfProg(String str) throws RemoteException;

    byte[] vbpfReadCloudConfig() throws RemoteException;

    byte[] vbpfReadCloudProgNames() throws RemoteException;

    byte[] vbpfReadSysNode(String str) throws RemoteException;

    byte[] vbpfReadVendorFileNames(String str) throws RemoteException;

    int vbpfReadVendorFiles(String str, ParcelFileDescriptor parcelFileDescriptor) throws RemoteException;

    int vbpfSendMsgToServer(String str) throws RemoteException;

    boolean vbpfSetServerCallback(IVivoBpfCallback iVivoBpfCallback, String str) throws RemoteException;

    public static class Default implements IVivoBpf {
        @Override // vendor.vivo.hardware.vivobpf.IVivoBpf
        public int vbpfReadVendorFiles(String path, ParcelFileDescriptor aidl_fd) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vivobpf.IVivoBpf
        public byte[] vbpfReadVendorFileNames(String path) throws RemoteException {
            return null;
        }

        @Override // vendor.vivo.hardware.vivobpf.IVivoBpf
        public boolean vbpfSetServerCallback(IVivoBpfCallback callback, String tag) throws RemoteException {
            return false;
        }

        @Override // vendor.vivo.hardware.vivobpf.IVivoBpf
        public int vbpfSendMsgToServer(String msg) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vivobpf.IVivoBpf
        public byte[] vbpfReadCloudBpfProg(String name) throws RemoteException {
            return null;
        }

        @Override // vendor.vivo.hardware.vivobpf.IVivoBpf
        public byte[] vbpfReadCloudProgNames() throws RemoteException {
            return null;
        }

        @Override // vendor.vivo.hardware.vivobpf.IVivoBpf
        public byte[] vbpfReadCloudConfig() throws RemoteException {
            return null;
        }

        @Override // vendor.vivo.hardware.vivobpf.IVivoBpf
        public byte[] vbpfReadSysNode(String path) throws RemoteException {
            return null;
        }

        @Override // vendor.vivo.hardware.vivobpf.IVivoBpf
        public int getInterfaceVersion() {
            return 0;
        }

        @Override // vendor.vivo.hardware.vivobpf.IVivoBpf
        public String getInterfaceHash() {
            return "";
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IVivoBpf {
        static final int TRANSACTION_getInterfaceHash = 16777214;
        static final int TRANSACTION_getInterfaceVersion = 16777215;
        static final int TRANSACTION_vbpfReadCloudBpfProg = 5;
        static final int TRANSACTION_vbpfReadCloudConfig = 7;
        static final int TRANSACTION_vbpfReadCloudProgNames = 6;
        static final int TRANSACTION_vbpfReadSysNode = 8;
        static final int TRANSACTION_vbpfReadVendorFileNames = 2;
        static final int TRANSACTION_vbpfReadVendorFiles = 1;
        static final int TRANSACTION_vbpfSendMsgToServer = 4;
        static final int TRANSACTION_vbpfSetServerCallback = 3;

        public Stub() {
            markVintfStability();
            attachInterface(this, DESCRIPTOR);
        }

        public static IVivoBpf asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(DESCRIPTOR);
            if (iin != null && (iin instanceof IVivoBpf)) {
                return (IVivoBpf) iin;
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
                    ParcelFileDescriptor _arg1 = (ParcelFileDescriptor) data.readTypedObject(ParcelFileDescriptor.CREATOR);
                    data.enforceNoDataAvail();
                    int _result = vbpfReadVendorFiles(_arg0, _arg1);
                    reply.writeNoException();
                    reply.writeInt(_result);
                    return true;
                case 2:
                    String _arg02 = data.readString();
                    data.enforceNoDataAvail();
                    byte[] _result2 = vbpfReadVendorFileNames(_arg02);
                    reply.writeNoException();
                    reply.writeByteArray(_result2);
                    return true;
                case 3:
                    IVivoBpfCallback _arg03 = IVivoBpfCallback.Stub.asInterface(data.readStrongBinder());
                    String _arg12 = data.readString();
                    data.enforceNoDataAvail();
                    boolean _result3 = vbpfSetServerCallback(_arg03, _arg12);
                    reply.writeNoException();
                    reply.writeBoolean(_result3);
                    return true;
                case 4:
                    String _arg04 = data.readString();
                    data.enforceNoDataAvail();
                    int _result4 = vbpfSendMsgToServer(_arg04);
                    reply.writeNoException();
                    reply.writeInt(_result4);
                    return true;
                case 5:
                    String _arg05 = data.readString();
                    data.enforceNoDataAvail();
                    byte[] _result5 = vbpfReadCloudBpfProg(_arg05);
                    reply.writeNoException();
                    reply.writeByteArray(_result5);
                    return true;
                case 6:
                    byte[] _result6 = vbpfReadCloudProgNames();
                    reply.writeNoException();
                    reply.writeByteArray(_result6);
                    return true;
                case 7:
                    byte[] _result7 = vbpfReadCloudConfig();
                    reply.writeNoException();
                    reply.writeByteArray(_result7);
                    return true;
                case 8:
                    String _arg06 = data.readString();
                    data.enforceNoDataAvail();
                    byte[] _result8 = vbpfReadSysNode(_arg06);
                    reply.writeNoException();
                    reply.writeByteArray(_result8);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IVivoBpf {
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

            @Override // vendor.vivo.hardware.vivobpf.IVivoBpf
            public int vbpfReadVendorFiles(String path, ParcelFileDescriptor aidl_fd) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(path);
                    _data.writeTypedObject(aidl_fd, 0);
                    boolean _status = this.mRemote.transact(1, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method vbpfReadVendorFiles is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivobpf.IVivoBpf
            public byte[] vbpfReadVendorFileNames(String path) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(path);
                    boolean _status = this.mRemote.transact(2, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method vbpfReadVendorFileNames is unimplemented.");
                    }
                    _reply.readException();
                    byte[] _result = _reply.createByteArray();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivobpf.IVivoBpf
            public boolean vbpfSetServerCallback(IVivoBpfCallback callback, String tag) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeStrongInterface(callback);
                    _data.writeString(tag);
                    boolean _status = this.mRemote.transact(3, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method vbpfSetServerCallback is unimplemented.");
                    }
                    _reply.readException();
                    boolean _result = _reply.readBoolean();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivobpf.IVivoBpf
            public int vbpfSendMsgToServer(String msg) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(msg);
                    boolean _status = this.mRemote.transact(4, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method vbpfSendMsgToServer is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivobpf.IVivoBpf
            public byte[] vbpfReadCloudBpfProg(String name) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(name);
                    boolean _status = this.mRemote.transact(5, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method vbpfReadCloudBpfProg is unimplemented.");
                    }
                    _reply.readException();
                    byte[] _result = _reply.createByteArray();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivobpf.IVivoBpf
            public byte[] vbpfReadCloudProgNames() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(6, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method vbpfReadCloudProgNames is unimplemented.");
                    }
                    _reply.readException();
                    byte[] _result = _reply.createByteArray();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivobpf.IVivoBpf
            public byte[] vbpfReadCloudConfig() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(7, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method vbpfReadCloudConfig is unimplemented.");
                    }
                    _reply.readException();
                    byte[] _result = _reply.createByteArray();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivobpf.IVivoBpf
            public byte[] vbpfReadSysNode(String path) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(path);
                    boolean _status = this.mRemote.transact(8, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method vbpfReadSysNode is unimplemented.");
                    }
                    _reply.readException();
                    byte[] _result = _reply.createByteArray();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivobpf.IVivoBpf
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

            @Override // vendor.vivo.hardware.vivobpf.IVivoBpf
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
