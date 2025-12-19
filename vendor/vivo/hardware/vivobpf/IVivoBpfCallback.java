package vendor.vivo.hardware.vivobpf;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface IVivoBpfCallback extends IInterface {
    public static final String DESCRIPTOR = "vendor$vivo$hardware$vivobpf$IVivoBpfCallback".replace('$', '.');
    public static final String HASH = "44736d6ee1fe2649649f6ca67e0b71c93a52f5ce";
    public static final int VERSION = 1;

    String getInterfaceHash() throws RemoteException;

    int getInterfaceVersion() throws RemoteException;

    int vbpfCallbackToClient(String str) throws RemoteException;

    byte[] vbpfSendBpfProgToCient(String str) throws RemoteException;

    byte[] vbpfSendConfigToClient() throws RemoteException;

    byte[] vbpfSendProgNamesToClient() throws RemoteException;

    public static class Default implements IVivoBpfCallback {
        @Override // vendor.vivo.hardware.vivobpf.IVivoBpfCallback
        public int vbpfCallbackToClient(String data) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vivobpf.IVivoBpfCallback
        public byte[] vbpfSendBpfProgToCient(String path) throws RemoteException {
            return null;
        }

        @Override // vendor.vivo.hardware.vivobpf.IVivoBpfCallback
        public byte[] vbpfSendProgNamesToClient() throws RemoteException {
            return null;
        }

        @Override // vendor.vivo.hardware.vivobpf.IVivoBpfCallback
        public byte[] vbpfSendConfigToClient() throws RemoteException {
            return null;
        }

        @Override // vendor.vivo.hardware.vivobpf.IVivoBpfCallback
        public int getInterfaceVersion() {
            return 0;
        }

        @Override // vendor.vivo.hardware.vivobpf.IVivoBpfCallback
        public String getInterfaceHash() {
            return "";
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IVivoBpfCallback {
        static final int TRANSACTION_getInterfaceHash = 16777214;
        static final int TRANSACTION_getInterfaceVersion = 16777215;
        static final int TRANSACTION_vbpfCallbackToClient = 1;
        static final int TRANSACTION_vbpfSendBpfProgToCient = 2;
        static final int TRANSACTION_vbpfSendConfigToClient = 4;
        static final int TRANSACTION_vbpfSendProgNamesToClient = 3;

        public Stub() {
            markVintfStability();
            attachInterface(this, DESCRIPTOR);
        }

        public static IVivoBpfCallback asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(DESCRIPTOR);
            if (iin != null && (iin instanceof IVivoBpfCallback)) {
                return (IVivoBpfCallback) iin;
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
                    int _result = vbpfCallbackToClient(_arg0);
                    reply.writeNoException();
                    reply.writeInt(_result);
                    return true;
                case 2:
                    String _arg02 = data.readString();
                    data.enforceNoDataAvail();
                    byte[] _result2 = vbpfSendBpfProgToCient(_arg02);
                    reply.writeNoException();
                    reply.writeByteArray(_result2);
                    return true;
                case 3:
                    byte[] _result3 = vbpfSendProgNamesToClient();
                    reply.writeNoException();
                    reply.writeByteArray(_result3);
                    return true;
                case 4:
                    byte[] _result4 = vbpfSendConfigToClient();
                    reply.writeNoException();
                    reply.writeByteArray(_result4);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IVivoBpfCallback {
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

            @Override // vendor.vivo.hardware.vivobpf.IVivoBpfCallback
            public int vbpfCallbackToClient(String data) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(data);
                    boolean _status = this.mRemote.transact(1, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method vbpfCallbackToClient is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivobpf.IVivoBpfCallback
            public byte[] vbpfSendBpfProgToCient(String path) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(path);
                    boolean _status = this.mRemote.transact(2, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method vbpfSendBpfProgToCient is unimplemented.");
                    }
                    _reply.readException();
                    byte[] _result = _reply.createByteArray();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivobpf.IVivoBpfCallback
            public byte[] vbpfSendProgNamesToClient() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(3, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method vbpfSendProgNamesToClient is unimplemented.");
                    }
                    _reply.readException();
                    byte[] _result = _reply.createByteArray();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivobpf.IVivoBpfCallback
            public byte[] vbpfSendConfigToClient() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(4, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method vbpfSendConfigToClient is unimplemented.");
                    }
                    _reply.readException();
                    byte[] _result = _reply.createByteArray();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivobpf.IVivoBpfCallback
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

            @Override // vendor.vivo.hardware.vivobpf.IVivoBpfCallback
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
