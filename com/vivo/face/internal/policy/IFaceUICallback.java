package com.vivo.face.internal.policy;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;
import java.io.FileDescriptor;
import java.util.List;

/* loaded from: classes.dex */
public interface IFaceUICallback extends IInterface {
    public static final String DESCRIPTOR = "com.vivo.face.internal.policy.IFaceUICallback";

    void blockScreenOn() throws RemoteException;

    void cacheLog(List<String> list) throws RemoteException;

    int getAuthenticationFailedTimes(int i) throws RemoteException;

    List<String> getBackupLog() throws RemoteException;

    FileDescriptor getMemoryFileDescriptor(int i) throws RemoteException;

    void hideKeyguard() throws RemoteException;

    void openCameraAnimation(String str) throws RemoteException;

    void sendMessageToAon(String str, int i) throws RemoteException;

    void sendMessageToFingerprint(int i, String str, byte[] bArr) throws RemoteException;

    void sendMessageToKeyguard(String str, int i) throws RemoteException;

    void showKeyguard() throws RemoteException;

    void showStatusBar() throws RemoteException;

    void unblockScreenOn() throws RemoteException;

    void unlockKeyguard(boolean z) throws RemoteException;

    public static class Default implements IFaceUICallback {
        @Override // com.vivo.face.internal.policy.IFaceUICallback
        public void hideKeyguard() throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUICallback
        public void showKeyguard() throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUICallback
        public void unlockKeyguard(boolean isNativeUnlock) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUICallback
        public void sendMessageToKeyguard(String message, int extra) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUICallback
        public void blockScreenOn() throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUICallback
        public void unblockScreenOn() throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUICallback
        public void showStatusBar() throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUICallback
        public void sendMessageToFingerprint(int msg, String extra, byte[] array) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUICallback
        public FileDescriptor getMemoryFileDescriptor(int memorySize) throws RemoteException {
            return null;
        }

        @Override // com.vivo.face.internal.policy.IFaceUICallback
        public int getAuthenticationFailedTimes(int userId) throws RemoteException {
            return 0;
        }

        @Override // com.vivo.face.internal.policy.IFaceUICallback
        public void cacheLog(List<String> logList) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUICallback
        public List<String> getBackupLog() throws RemoteException {
            return null;
        }

        @Override // com.vivo.face.internal.policy.IFaceUICallback
        public void sendMessageToAon(String msg, int extra) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUICallback
        public void openCameraAnimation(String bundle) throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IFaceUICallback {
        static final int TRANSACTION_blockScreenOn = 5;
        static final int TRANSACTION_cacheLog = 11;
        static final int TRANSACTION_getAuthenticationFailedTimes = 10;
        static final int TRANSACTION_getBackupLog = 12;
        static final int TRANSACTION_getMemoryFileDescriptor = 9;
        static final int TRANSACTION_hideKeyguard = 1;
        static final int TRANSACTION_openCameraAnimation = 14;
        static final int TRANSACTION_sendMessageToAon = 13;
        static final int TRANSACTION_sendMessageToFingerprint = 8;
        static final int TRANSACTION_sendMessageToKeyguard = 4;
        static final int TRANSACTION_showKeyguard = 2;
        static final int TRANSACTION_showStatusBar = 7;
        static final int TRANSACTION_unblockScreenOn = 6;
        static final int TRANSACTION_unlockKeyguard = 3;

        public Stub() {
            attachInterface(this, IFaceUICallback.DESCRIPTOR);
        }

        public static IFaceUICallback asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(IFaceUICallback.DESCRIPTOR);
            if (iin != null && (iin instanceof IFaceUICallback)) {
                return (IFaceUICallback) iin;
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
                data.enforceInterface(IFaceUICallback.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(IFaceUICallback.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    hideKeyguard();
                    return true;
                case 2:
                    showKeyguard();
                    return true;
                case 3:
                    boolean _arg0 = data.readBoolean();
                    data.enforceNoDataAvail();
                    unlockKeyguard(_arg0);
                    return true;
                case 4:
                    String _arg02 = data.readString();
                    int _arg1 = data.readInt();
                    data.enforceNoDataAvail();
                    sendMessageToKeyguard(_arg02, _arg1);
                    return true;
                case 5:
                    blockScreenOn();
                    return true;
                case 6:
                    unblockScreenOn();
                    return true;
                case 7:
                    showStatusBar();
                    return true;
                case 8:
                    int _arg03 = data.readInt();
                    String _arg12 = data.readString();
                    byte[] _arg2 = data.createByteArray();
                    data.enforceNoDataAvail();
                    sendMessageToFingerprint(_arg03, _arg12, _arg2);
                    return true;
                case 9:
                    int _arg04 = data.readInt();
                    data.enforceNoDataAvail();
                    FileDescriptor _result = getMemoryFileDescriptor(_arg04);
                    reply.writeNoException();
                    reply.writeRawFileDescriptor(_result);
                    return true;
                case 10:
                    int _arg05 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result2 = getAuthenticationFailedTimes(_arg05);
                    reply.writeNoException();
                    reply.writeInt(_result2);
                    return true;
                case 11:
                    List<String> _arg06 = data.createStringArrayList();
                    data.enforceNoDataAvail();
                    cacheLog(_arg06);
                    reply.writeNoException();
                    return true;
                case 12:
                    List<String> _result3 = getBackupLog();
                    reply.writeNoException();
                    reply.writeStringList(_result3);
                    return true;
                case 13:
                    String _arg07 = data.readString();
                    int _arg13 = data.readInt();
                    data.enforceNoDataAvail();
                    sendMessageToAon(_arg07, _arg13);
                    reply.writeNoException();
                    return true;
                case 14:
                    String _arg08 = data.readString();
                    data.enforceNoDataAvail();
                    openCameraAnimation(_arg08);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IFaceUICallback {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return IFaceUICallback.DESCRIPTOR;
            }

            @Override // com.vivo.face.internal.policy.IFaceUICallback
            public void hideKeyguard() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUICallback.DESCRIPTOR);
                    this.mRemote.transact(1, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUICallback
            public void showKeyguard() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUICallback.DESCRIPTOR);
                    this.mRemote.transact(2, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUICallback
            public void unlockKeyguard(boolean isNativeUnlock) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUICallback.DESCRIPTOR);
                    _data.writeBoolean(isNativeUnlock);
                    this.mRemote.transact(3, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUICallback
            public void sendMessageToKeyguard(String message, int extra) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUICallback.DESCRIPTOR);
                    _data.writeString(message);
                    _data.writeInt(extra);
                    this.mRemote.transact(4, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUICallback
            public void blockScreenOn() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUICallback.DESCRIPTOR);
                    this.mRemote.transact(5, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUICallback
            public void unblockScreenOn() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUICallback.DESCRIPTOR);
                    this.mRemote.transact(6, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUICallback
            public void showStatusBar() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUICallback.DESCRIPTOR);
                    this.mRemote.transact(7, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUICallback
            public void sendMessageToFingerprint(int msg, String extra, byte[] array) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUICallback.DESCRIPTOR);
                    _data.writeInt(msg);
                    _data.writeString(extra);
                    _data.writeByteArray(array);
                    this.mRemote.transact(8, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUICallback
            public FileDescriptor getMemoryFileDescriptor(int memorySize) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IFaceUICallback.DESCRIPTOR);
                    _data.writeInt(memorySize);
                    this.mRemote.transact(9, _data, _reply, 0);
                    _reply.readException();
                    FileDescriptor _result = _reply.readRawFileDescriptor();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUICallback
            public int getAuthenticationFailedTimes(int userId) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IFaceUICallback.DESCRIPTOR);
                    _data.writeInt(userId);
                    this.mRemote.transact(10, _data, _reply, 0);
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUICallback
            public void cacheLog(List<String> logList) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IFaceUICallback.DESCRIPTOR);
                    _data.writeStringList(logList);
                    this.mRemote.transact(11, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUICallback
            public List<String> getBackupLog() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IFaceUICallback.DESCRIPTOR);
                    this.mRemote.transact(12, _data, _reply, 0);
                    _reply.readException();
                    List<String> _result = _reply.createStringArrayList();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUICallback
            public void sendMessageToAon(String msg, int extra) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(IFaceUICallback.DESCRIPTOR);
                    _data.writeString(msg);
                    _data.writeInt(extra);
                    this.mRemote.transact(13, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUICallback
            public void openCameraAnimation(String bundle) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUICallback.DESCRIPTOR);
                    _data.writeString(bundle);
                    this.mRemote.transact(14, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }
        }
    }
}
