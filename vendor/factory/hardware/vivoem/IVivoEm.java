package vendor.factory.hardware.vivoem;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;
import vendor.factory.hardware.vivoem.IEmCallback;

/* loaded from: classes.dex */
public interface IVivoEm extends IInterface {
    public static final String DESCRIPTOR = "vendor$factory$hardware$vivoem$IVivoEm".replace('$', '.');
    public static final String HASH = "919783009aa3176cb3d0ba3290260faa5360535a";
    public static final int VERSION = 1;

    boolean checkCallback(String str) throws RemoteException;

    String command(String str) throws RemoteException;

    String commandAT(String str) throws RemoteException;

    int fwrite_data_file(String str, String str2, byte[] bArr, int i) throws RemoteException;

    String getInterfaceHash() throws RemoteException;

    int getInterfaceVersion() throws RemoteException;

    String sendToEngineerMode(String str) throws RemoteException;

    boolean sendToServerCallback(String str, String str2, String str3, String str4) throws RemoteException;

    String sendToUserEngineerMode(String str) throws RemoteException;

    boolean setServerCallback(IEmCallback iEmCallback, String str) throws RemoteException;

    String test_mic_echo(int i) throws RemoteException;

    public static class Default implements IVivoEm {
        @Override // vendor.factory.hardware.vivoem.IVivoEm
        public boolean checkCallback(String data) throws RemoteException {
            return false;
        }

        @Override // vendor.factory.hardware.vivoem.IVivoEm
        public String command(String cmd) throws RemoteException {
            return null;
        }

        @Override // vendor.factory.hardware.vivoem.IVivoEm
        public String commandAT(String cmd) throws RemoteException {
            return null;
        }

        @Override // vendor.factory.hardware.vivoem.IVivoEm
        public int fwrite_data_file(String file_path, String mode, byte[] data, int size) throws RemoteException {
            return 0;
        }

        @Override // vendor.factory.hardware.vivoem.IVivoEm
        public String sendToEngineerMode(String data) throws RemoteException {
            return null;
        }

        @Override // vendor.factory.hardware.vivoem.IVivoEm
        public boolean sendToServerCallback(String data, String name, String action, String extra) throws RemoteException {
            return false;
        }

        @Override // vendor.factory.hardware.vivoem.IVivoEm
        public String sendToUserEngineerMode(String data) throws RemoteException {
            return null;
        }

        @Override // vendor.factory.hardware.vivoem.IVivoEm
        public boolean setServerCallback(IEmCallback callback, String ret) throws RemoteException {
            return false;
        }

        @Override // vendor.factory.hardware.vivoem.IVivoEm
        public String test_mic_echo(int type) throws RemoteException {
            return null;
        }

        @Override // vendor.factory.hardware.vivoem.IVivoEm
        public int getInterfaceVersion() {
            return 0;
        }

        @Override // vendor.factory.hardware.vivoem.IVivoEm
        public String getInterfaceHash() {
            return "";
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IVivoEm {
        static final int TRANSACTION_checkCallback = 1;
        static final int TRANSACTION_command = 2;
        static final int TRANSACTION_commandAT = 3;
        static final int TRANSACTION_fwrite_data_file = 4;
        static final int TRANSACTION_getInterfaceHash = 16777214;
        static final int TRANSACTION_getInterfaceVersion = 16777215;
        static final int TRANSACTION_sendToEngineerMode = 5;
        static final int TRANSACTION_sendToServerCallback = 6;
        static final int TRANSACTION_sendToUserEngineerMode = 7;
        static final int TRANSACTION_setServerCallback = 8;
        static final int TRANSACTION_test_mic_echo = 9;

        public Stub() {
            markVintfStability();
            attachInterface(this, DESCRIPTOR);
        }

        public static IVivoEm asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(DESCRIPTOR);
            if (iin != null && (iin instanceof IVivoEm)) {
                return (IVivoEm) iin;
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
                    boolean _result = checkCallback(_arg0);
                    reply.writeNoException();
                    reply.writeBoolean(_result);
                    return true;
                case 2:
                    String _arg02 = data.readString();
                    data.enforceNoDataAvail();
                    String _result2 = command(_arg02);
                    reply.writeNoException();
                    reply.writeString(_result2);
                    return true;
                case 3:
                    String _arg03 = data.readString();
                    data.enforceNoDataAvail();
                    String _result3 = commandAT(_arg03);
                    reply.writeNoException();
                    reply.writeString(_result3);
                    return true;
                case 4:
                    String _arg04 = data.readString();
                    String _arg1 = data.readString();
                    byte[] _arg2 = data.createByteArray();
                    int _arg3 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result4 = fwrite_data_file(_arg04, _arg1, _arg2, _arg3);
                    reply.writeNoException();
                    reply.writeInt(_result4);
                    return true;
                case 5:
                    String _arg05 = data.readString();
                    data.enforceNoDataAvail();
                    String _result5 = sendToEngineerMode(_arg05);
                    reply.writeNoException();
                    reply.writeString(_result5);
                    return true;
                case 6:
                    String _arg06 = data.readString();
                    String _arg12 = data.readString();
                    String _arg22 = data.readString();
                    String _arg32 = data.readString();
                    data.enforceNoDataAvail();
                    boolean _result6 = sendToServerCallback(_arg06, _arg12, _arg22, _arg32);
                    reply.writeNoException();
                    reply.writeBoolean(_result6);
                    return true;
                case 7:
                    String _arg07 = data.readString();
                    data.enforceNoDataAvail();
                    String _result7 = sendToUserEngineerMode(_arg07);
                    reply.writeNoException();
                    reply.writeString(_result7);
                    return true;
                case 8:
                    IEmCallback _arg08 = IEmCallback.Stub.asInterface(data.readStrongBinder());
                    String _arg13 = data.readString();
                    data.enforceNoDataAvail();
                    boolean _result8 = setServerCallback(_arg08, _arg13);
                    reply.writeNoException();
                    reply.writeBoolean(_result8);
                    return true;
                case 9:
                    int _arg09 = data.readInt();
                    data.enforceNoDataAvail();
                    String _result9 = test_mic_echo(_arg09);
                    reply.writeNoException();
                    reply.writeString(_result9);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IVivoEm {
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

            @Override // vendor.factory.hardware.vivoem.IVivoEm
            public boolean checkCallback(String data) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(data);
                    boolean _status = this.mRemote.transact(1, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method checkCallback is unimplemented.");
                    }
                    _reply.readException();
                    boolean _result = _reply.readBoolean();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.factory.hardware.vivoem.IVivoEm
            public String command(String cmd) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(cmd);
                    boolean _status = this.mRemote.transact(2, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method command is unimplemented.");
                    }
                    _reply.readException();
                    String _result = _reply.readString();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.factory.hardware.vivoem.IVivoEm
            public String commandAT(String cmd) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(cmd);
                    boolean _status = this.mRemote.transact(3, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method commandAT is unimplemented.");
                    }
                    _reply.readException();
                    String _result = _reply.readString();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.factory.hardware.vivoem.IVivoEm
            public int fwrite_data_file(String file_path, String mode, byte[] data, int size) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(file_path);
                    _data.writeString(mode);
                    _data.writeByteArray(data);
                    _data.writeInt(size);
                    boolean _status = this.mRemote.transact(4, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method fwrite_data_file is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.factory.hardware.vivoem.IVivoEm
            public String sendToEngineerMode(String data) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(data);
                    boolean _status = this.mRemote.transact(5, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method sendToEngineerMode is unimplemented.");
                    }
                    _reply.readException();
                    String _result = _reply.readString();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.factory.hardware.vivoem.IVivoEm
            public boolean sendToServerCallback(String data, String name, String action, String extra) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(data);
                    _data.writeString(name);
                    _data.writeString(action);
                    _data.writeString(extra);
                    boolean _status = this.mRemote.transact(6, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method sendToServerCallback is unimplemented.");
                    }
                    _reply.readException();
                    boolean _result = _reply.readBoolean();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.factory.hardware.vivoem.IVivoEm
            public String sendToUserEngineerMode(String data) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(data);
                    boolean _status = this.mRemote.transact(7, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method sendToUserEngineerMode is unimplemented.");
                    }
                    _reply.readException();
                    String _result = _reply.readString();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.factory.hardware.vivoem.IVivoEm
            public boolean setServerCallback(IEmCallback callback, String ret) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeStrongInterface(callback);
                    _data.writeString(ret);
                    boolean _status = this.mRemote.transact(8, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setServerCallback is unimplemented.");
                    }
                    _reply.readException();
                    boolean _result = _reply.readBoolean();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.factory.hardware.vivoem.IVivoEm
            public String test_mic_echo(int type) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(type);
                    boolean _status = this.mRemote.transact(9, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method test_mic_echo is unimplemented.");
                    }
                    _reply.readException();
                    String _result = _reply.readString();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.factory.hardware.vivoem.IVivoEm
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

            @Override // vendor.factory.hardware.vivoem.IVivoEm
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
