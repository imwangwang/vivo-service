package com.vivo.face.internal.policy;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;
import android.view.KeyEvent;
import com.vivo.face.internal.policy.IFaceUICallback;

/* loaded from: classes.dex */
public interface IFaceUIService extends IInterface {
    public static final String DESCRIPTOR = "com.vivo.face.internal.policy.IFaceUIService";

    void cancelAuthenticate(IBinder iBinder, String str) throws RemoteException;

    void onAcquired(int i, int i2) throws RemoteException;

    void onAonError(int i) throws RemoteException;

    void onAonFinished() throws RemoteException;

    void onAonMessage(String str, int i) throws RemoteException;

    void onAonResult(int i, int i2, int i3, String str) throws RemoteException;

    void onAonStarted() throws RemoteException;

    void onAuthenticationFailed(int i) throws RemoteException;

    void onAuthenticationSucceeded(int i, int i2) throws RemoteException;

    void onDisplayStateChanged(int i, int i2, int i3) throws RemoteException;

    void onEnrollmentStateChanged(boolean z) throws RemoteException;

    void onError(int i, int i2) throws RemoteException;

    void onFaceAlgorithmResult(int i, int i2, int i3, String str) throws RemoteException;

    void onHidlServiceDied() throws RemoteException;

    void onKeyEvent(KeyEvent keyEvent) throws RemoteException;

    void onKeyguardMsgChanged(String str, String str2, String str3) throws RemoteException;

    void onKeyguardOccluded(boolean z) throws RemoteException;

    void onKeyguardShown(boolean z) throws RemoteException;

    void onRemoved() throws RemoteException;

    void onScreenTurnedOff() throws RemoteException;

    void onScreenTurnedOn() throws RemoteException;

    void onSystemReady() throws RemoteException;

    void onSystemTime(long j, int i) throws RemoteException;

    void reportDeviceUnlockReason(int i) throws RemoteException;

    void sendCommand(int i, int i2, String str) throws RemoteException;

    void setCurrentUser(int i) throws RemoteException;

    void setFaceUICallback(IFaceUICallback iFaceUICallback) throws RemoteException;

    void startAuthenticate(IBinder iBinder, String str) throws RemoteException;

    void wakeUpFromAiKey(long j) throws RemoteException;

    void wakeUpFromPowerKey(long j) throws RemoteException;

    public static class Default implements IFaceUIService {
        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void setFaceUICallback(IFaceUICallback callback) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void startAuthenticate(IBinder token, String opPackageName) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void cancelAuthenticate(IBinder token, String opPackageName) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void onAuthenticationSucceeded(int faceId, int userId) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void onAuthenticationFailed(int failedTimes) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void onAcquired(int acquiredInfo, int vendorCode) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void onError(int error, int vendorCode) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void onRemoved() throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void onFaceAlgorithmResult(int command, int result, int extras, String bundle) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void onHidlServiceDied() throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void sendCommand(int command, int extra, String bundle) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void onEnrollmentStateChanged(boolean started) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void onSystemTime(long elapsedRealtime, int what) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void onAonStarted() throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void onAonFinished() throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void onAonResult(int aonType, int result, int extra, String bundle) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void onAonError(int error) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void onAonMessage(String message, int what) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void setCurrentUser(int currentUser) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void onSystemReady() throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void onKeyguardShown(boolean shown) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void onKeyguardOccluded(boolean occluded) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void onKeyguardMsgChanged(String msgType, String msg, String extra) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void onScreenTurnedOff() throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void onScreenTurnedOn() throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void onKeyEvent(KeyEvent event) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void wakeUpFromPowerKey(long eventTime) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void wakeUpFromAiKey(long eventTime) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void onDisplayStateChanged(int displayId, int state, int backlight) throws RemoteException {
        }

        @Override // com.vivo.face.internal.policy.IFaceUIService
        public void reportDeviceUnlockReason(int reason) throws RemoteException {
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IFaceUIService {
        static final int TRANSACTION_cancelAuthenticate = 3;
        static final int TRANSACTION_onAcquired = 6;
        static final int TRANSACTION_onAonError = 17;
        static final int TRANSACTION_onAonFinished = 15;
        static final int TRANSACTION_onAonMessage = 18;
        static final int TRANSACTION_onAonResult = 16;
        static final int TRANSACTION_onAonStarted = 14;
        static final int TRANSACTION_onAuthenticationFailed = 5;
        static final int TRANSACTION_onAuthenticationSucceeded = 4;
        static final int TRANSACTION_onDisplayStateChanged = 29;
        static final int TRANSACTION_onEnrollmentStateChanged = 12;
        static final int TRANSACTION_onError = 7;
        static final int TRANSACTION_onFaceAlgorithmResult = 9;
        static final int TRANSACTION_onHidlServiceDied = 10;
        static final int TRANSACTION_onKeyEvent = 26;
        static final int TRANSACTION_onKeyguardMsgChanged = 23;
        static final int TRANSACTION_onKeyguardOccluded = 22;
        static final int TRANSACTION_onKeyguardShown = 21;
        static final int TRANSACTION_onRemoved = 8;
        static final int TRANSACTION_onScreenTurnedOff = 24;
        static final int TRANSACTION_onScreenTurnedOn = 25;
        static final int TRANSACTION_onSystemReady = 20;
        static final int TRANSACTION_onSystemTime = 13;
        static final int TRANSACTION_reportDeviceUnlockReason = 30;
        static final int TRANSACTION_sendCommand = 11;
        static final int TRANSACTION_setCurrentUser = 19;
        static final int TRANSACTION_setFaceUICallback = 1;
        static final int TRANSACTION_startAuthenticate = 2;
        static final int TRANSACTION_wakeUpFromAiKey = 28;
        static final int TRANSACTION_wakeUpFromPowerKey = 27;

        public Stub() {
            attachInterface(this, IFaceUIService.DESCRIPTOR);
        }

        public static IFaceUIService asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(IFaceUIService.DESCRIPTOR);
            if (iin != null && (iin instanceof IFaceUIService)) {
                return (IFaceUIService) iin;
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
                data.enforceInterface(IFaceUIService.DESCRIPTOR);
            }
            if (code == 1598968902) {
                reply.writeString(IFaceUIService.DESCRIPTOR);
                return true;
            }
            switch (code) {
                case 1:
                    IBinder _arg0 = data.readStrongBinder();
                    IFaceUICallback _arg02 = IFaceUICallback.Stub.asInterface(_arg0);
                    data.enforceNoDataAvail();
                    setFaceUICallback(_arg02);
                    return true;
                case 2:
                    IBinder _arg03 = data.readStrongBinder();
                    String _arg1 = data.readString();
                    data.enforceNoDataAvail();
                    startAuthenticate(_arg03, _arg1);
                    return true;
                case 3:
                    IBinder _arg04 = data.readStrongBinder();
                    String _arg12 = data.readString();
                    data.enforceNoDataAvail();
                    cancelAuthenticate(_arg04, _arg12);
                    return true;
                case 4:
                    int _arg05 = data.readInt();
                    int _arg13 = data.readInt();
                    data.enforceNoDataAvail();
                    onAuthenticationSucceeded(_arg05, _arg13);
                    return true;
                case 5:
                    int _arg06 = data.readInt();
                    data.enforceNoDataAvail();
                    onAuthenticationFailed(_arg06);
                    return true;
                case 6:
                    int _arg07 = data.readInt();
                    int _arg14 = data.readInt();
                    data.enforceNoDataAvail();
                    onAcquired(_arg07, _arg14);
                    return true;
                case 7:
                    int _arg08 = data.readInt();
                    int _arg15 = data.readInt();
                    data.enforceNoDataAvail();
                    onError(_arg08, _arg15);
                    return true;
                case 8:
                    onRemoved();
                    return true;
                case 9:
                    int _arg09 = data.readInt();
                    int _arg16 = data.readInt();
                    int _arg2 = data.readInt();
                    String _arg3 = data.readString();
                    data.enforceNoDataAvail();
                    onFaceAlgorithmResult(_arg09, _arg16, _arg2, _arg3);
                    return true;
                case 10:
                    onHidlServiceDied();
                    return true;
                case 11:
                    int _arg010 = data.readInt();
                    int _arg17 = data.readInt();
                    String _arg22 = data.readString();
                    data.enforceNoDataAvail();
                    sendCommand(_arg010, _arg17, _arg22);
                    return true;
                case 12:
                    boolean _arg011 = data.readBoolean();
                    data.enforceNoDataAvail();
                    onEnrollmentStateChanged(_arg011);
                    return true;
                case 13:
                    long _arg012 = data.readLong();
                    int _arg18 = data.readInt();
                    data.enforceNoDataAvail();
                    onSystemTime(_arg012, _arg18);
                    return true;
                case 14:
                    onAonStarted();
                    return true;
                case 15:
                    onAonFinished();
                    return true;
                case 16:
                    int _arg013 = data.readInt();
                    int _arg19 = data.readInt();
                    int _arg23 = data.readInt();
                    String _arg32 = data.readString();
                    data.enforceNoDataAvail();
                    onAonResult(_arg013, _arg19, _arg23, _arg32);
                    return true;
                case 17:
                    int _arg014 = data.readInt();
                    data.enforceNoDataAvail();
                    onAonError(_arg014);
                    return true;
                case 18:
                    String _arg015 = data.readString();
                    int _arg110 = data.readInt();
                    data.enforceNoDataAvail();
                    onAonMessage(_arg015, _arg110);
                    return true;
                case 19:
                    int _arg016 = data.readInt();
                    data.enforceNoDataAvail();
                    setCurrentUser(_arg016);
                    return true;
                case 20:
                    onSystemReady();
                    return true;
                case 21:
                    boolean _arg017 = data.readBoolean();
                    data.enforceNoDataAvail();
                    onKeyguardShown(_arg017);
                    return true;
                case 22:
                    boolean _arg018 = data.readBoolean();
                    data.enforceNoDataAvail();
                    onKeyguardOccluded(_arg018);
                    return true;
                case 23:
                    String _arg019 = data.readString();
                    String _arg111 = data.readString();
                    String _arg24 = data.readString();
                    data.enforceNoDataAvail();
                    onKeyguardMsgChanged(_arg019, _arg111, _arg24);
                    return true;
                case 24:
                    onScreenTurnedOff();
                    return true;
                case 25:
                    onScreenTurnedOn();
                    return true;
                case 26:
                    KeyEvent _arg020 = (KeyEvent) data.readTypedObject(KeyEvent.CREATOR);
                    data.enforceNoDataAvail();
                    onKeyEvent(_arg020);
                    return true;
                case 27:
                    long _arg021 = data.readLong();
                    data.enforceNoDataAvail();
                    wakeUpFromPowerKey(_arg021);
                    return true;
                case 28:
                    long _arg022 = data.readLong();
                    data.enforceNoDataAvail();
                    wakeUpFromAiKey(_arg022);
                    return true;
                case 29:
                    int _arg023 = data.readInt();
                    int _arg112 = data.readInt();
                    int _arg25 = data.readInt();
                    data.enforceNoDataAvail();
                    onDisplayStateChanged(_arg023, _arg112, _arg25);
                    return true;
                case 30:
                    int _arg024 = data.readInt();
                    data.enforceNoDataAvail();
                    reportDeviceUnlockReason(_arg024);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IFaceUIService {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return IFaceUIService.DESCRIPTOR;
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void setFaceUICallback(IFaceUICallback callback) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    _data.writeStrongInterface(callback);
                    this.mRemote.transact(1, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void startAuthenticate(IBinder token, String opPackageName) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    _data.writeStrongBinder(token);
                    _data.writeString(opPackageName);
                    this.mRemote.transact(2, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void cancelAuthenticate(IBinder token, String opPackageName) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    _data.writeStrongBinder(token);
                    _data.writeString(opPackageName);
                    this.mRemote.transact(3, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void onAuthenticationSucceeded(int faceId, int userId) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    _data.writeInt(faceId);
                    _data.writeInt(userId);
                    this.mRemote.transact(4, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void onAuthenticationFailed(int failedTimes) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    _data.writeInt(failedTimes);
                    this.mRemote.transact(5, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void onAcquired(int acquiredInfo, int vendorCode) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    _data.writeInt(acquiredInfo);
                    _data.writeInt(vendorCode);
                    this.mRemote.transact(6, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void onError(int error, int vendorCode) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    _data.writeInt(error);
                    _data.writeInt(vendorCode);
                    this.mRemote.transact(7, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void onRemoved() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    this.mRemote.transact(8, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void onFaceAlgorithmResult(int command, int result, int extras, String bundle) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    _data.writeInt(command);
                    _data.writeInt(result);
                    _data.writeInt(extras);
                    _data.writeString(bundle);
                    this.mRemote.transact(9, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void onHidlServiceDied() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    this.mRemote.transact(10, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void sendCommand(int command, int extra, String bundle) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    _data.writeInt(command);
                    _data.writeInt(extra);
                    _data.writeString(bundle);
                    this.mRemote.transact(11, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void onEnrollmentStateChanged(boolean started) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    _data.writeBoolean(started);
                    this.mRemote.transact(12, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void onSystemTime(long elapsedRealtime, int what) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    _data.writeLong(elapsedRealtime);
                    _data.writeInt(what);
                    this.mRemote.transact(13, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void onAonStarted() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    this.mRemote.transact(14, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void onAonFinished() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    this.mRemote.transact(15, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void onAonResult(int aonType, int result, int extra, String bundle) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    _data.writeInt(aonType);
                    _data.writeInt(result);
                    _data.writeInt(extra);
                    _data.writeString(bundle);
                    this.mRemote.transact(16, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void onAonError(int error) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    _data.writeInt(error);
                    this.mRemote.transact(17, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void onAonMessage(String message, int what) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    _data.writeString(message);
                    _data.writeInt(what);
                    this.mRemote.transact(18, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void setCurrentUser(int currentUser) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    _data.writeInt(currentUser);
                    this.mRemote.transact(19, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void onSystemReady() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    this.mRemote.transact(20, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void onKeyguardShown(boolean shown) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    _data.writeBoolean(shown);
                    this.mRemote.transact(21, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void onKeyguardOccluded(boolean occluded) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    _data.writeBoolean(occluded);
                    this.mRemote.transact(22, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void onKeyguardMsgChanged(String msgType, String msg, String extra) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    _data.writeString(msgType);
                    _data.writeString(msg);
                    _data.writeString(extra);
                    this.mRemote.transact(23, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void onScreenTurnedOff() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    this.mRemote.transact(24, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void onScreenTurnedOn() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    this.mRemote.transact(25, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void onKeyEvent(KeyEvent event) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    _data.writeTypedObject(event, 0);
                    this.mRemote.transact(26, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void wakeUpFromPowerKey(long eventTime) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    _data.writeLong(eventTime);
                    this.mRemote.transact(27, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void wakeUpFromAiKey(long eventTime) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    _data.writeLong(eventTime);
                    this.mRemote.transact(28, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void onDisplayStateChanged(int displayId, int state, int backlight) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    _data.writeInt(displayId);
                    _data.writeInt(state);
                    _data.writeInt(backlight);
                    this.mRemote.transact(29, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }

            @Override // com.vivo.face.internal.policy.IFaceUIService
            public void reportDeviceUnlockReason(int reason) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(IFaceUIService.DESCRIPTOR);
                    _data.writeInt(reason);
                    this.mRemote.transact(30, _data, null, 1);
                } finally {
                    _data.recycle();
                }
            }
        }
    }
}
