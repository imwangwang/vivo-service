package vendor.vivo.hardware.vlight;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface IVlight extends IInterface {
    public static final String DESCRIPTOR = "vendor$vivo$hardware$vlight$IVlight".replace('$', '.');
    public static final String HASH = "db1f673e884d02a2b0f3f1351b7c3d5e4554315d";
    public static final int VERSION = 2;

    int getEffectPeriod(int i) throws RemoteException;

    String getInterfaceHash() throws RemoteException;

    int getInterfaceVersion() throws RemoteException;

    VlightInfo getlight() throws RemoteException;

    int hasLight() throws RemoteException;

    int setBrightness(int i) throws RemoteException;

    int setColorLightEffectAndCycle(int i, int i2, int[] iArr, int i3) throws RemoteException;

    int setColorLightEffectAndTime(int i, int i2, int[] iArr, int i3) throws RemoteException;

    int setLightEffect(VlightState vlightState) throws RemoteException;

    int setLightEffectAndCycle(int i, int i2, int i3) throws RemoteException;

    int setLightEffectAndTime(int i, int i2, int i3) throws RemoteException;

    int setMutiLightEffect(VlightMultiState vlightMultiState) throws RemoteException;

    void stopLight() throws RemoteException;

    public static class Default implements IVlight {
        @Override // vendor.vivo.hardware.vlight.IVlight
        public int hasLight() throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vlight.IVlight
        public int setLightEffect(VlightState state) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vlight.IVlight
        public int setLightEffectAndTime(int id, int brightness, int duration) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vlight.IVlight
        public int setLightEffectAndCycle(int id, int brightness, int repeat) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vlight.IVlight
        public int setBrightness(int level) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vlight.IVlight
        public void stopLight() throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vlight.IVlight
        public VlightInfo getlight() throws RemoteException {
            return null;
        }

        @Override // vendor.vivo.hardware.vlight.IVlight
        public int getEffectPeriod(int id) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vlight.IVlight
        public int setMutiLightEffect(VlightMultiState state) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vlight.IVlight
        public int setColorLightEffectAndTime(int id, int brightness, int[] colors, int duration) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vlight.IVlight
        public int setColorLightEffectAndCycle(int id, int brightness, int[] colors, int repeat) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vlight.IVlight
        public int getInterfaceVersion() {
            return 0;
        }

        @Override // vendor.vivo.hardware.vlight.IVlight
        public String getInterfaceHash() {
            return "";
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IVlight {
        static final int TRANSACTION_getEffectPeriod = 8;
        static final int TRANSACTION_getInterfaceHash = 16777214;
        static final int TRANSACTION_getInterfaceVersion = 16777215;
        static final int TRANSACTION_getlight = 7;
        static final int TRANSACTION_hasLight = 1;
        static final int TRANSACTION_setBrightness = 5;
        static final int TRANSACTION_setColorLightEffectAndCycle = 11;
        static final int TRANSACTION_setColorLightEffectAndTime = 10;
        static final int TRANSACTION_setLightEffect = 2;
        static final int TRANSACTION_setLightEffectAndCycle = 4;
        static final int TRANSACTION_setLightEffectAndTime = 3;
        static final int TRANSACTION_setMutiLightEffect = 9;
        static final int TRANSACTION_stopLight = 6;

        public Stub() {
            markVintfStability();
            attachInterface(this, DESCRIPTOR);
        }

        public static IVlight asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(DESCRIPTOR);
            if (iin != null && (iin instanceof IVlight)) {
                return (IVlight) iin;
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
                    return "hasLight";
                case 2:
                    return "setLightEffect";
                case 3:
                    return "setLightEffectAndTime";
                case 4:
                    return "setLightEffectAndCycle";
                case 5:
                    return "setBrightness";
                case 6:
                    return "stopLight";
                case 7:
                    return "getlight";
                case 8:
                    return "getEffectPeriod";
                case 9:
                    return "setMutiLightEffect";
                case 10:
                    return "setColorLightEffectAndTime";
                case 11:
                    return "setColorLightEffectAndCycle";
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
                    int _result = hasLight();
                    reply.writeNoException();
                    reply.writeInt(_result);
                    return true;
                case 2:
                    VlightState _arg0 = (VlightState) data.readTypedObject(VlightState.CREATOR);
                    data.enforceNoDataAvail();
                    int _result2 = setLightEffect(_arg0);
                    reply.writeNoException();
                    reply.writeInt(_result2);
                    return true;
                case 3:
                    int _arg02 = data.readInt();
                    int _arg1 = data.readInt();
                    int _arg2 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result3 = setLightEffectAndTime(_arg02, _arg1, _arg2);
                    reply.writeNoException();
                    reply.writeInt(_result3);
                    return true;
                case 4:
                    int _arg03 = data.readInt();
                    int _arg12 = data.readInt();
                    int _arg22 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result4 = setLightEffectAndCycle(_arg03, _arg12, _arg22);
                    reply.writeNoException();
                    reply.writeInt(_result4);
                    return true;
                case 5:
                    int _arg04 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result5 = setBrightness(_arg04);
                    reply.writeNoException();
                    reply.writeInt(_result5);
                    return true;
                case 6:
                    stopLight();
                    reply.writeNoException();
                    return true;
                case 7:
                    VlightInfo _result6 = getlight();
                    reply.writeNoException();
                    reply.writeTypedObject(_result6, 1);
                    return true;
                case 8:
                    int _arg05 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result7 = getEffectPeriod(_arg05);
                    reply.writeNoException();
                    reply.writeInt(_result7);
                    return true;
                case 9:
                    VlightMultiState _arg06 = (VlightMultiState) data.readTypedObject(VlightMultiState.CREATOR);
                    data.enforceNoDataAvail();
                    int _result8 = setMutiLightEffect(_arg06);
                    reply.writeNoException();
                    reply.writeInt(_result8);
                    return true;
                case 10:
                    int _arg07 = data.readInt();
                    int _arg13 = data.readInt();
                    int[] _arg23 = data.createIntArray();
                    int _arg3 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result9 = setColorLightEffectAndTime(_arg07, _arg13, _arg23, _arg3);
                    reply.writeNoException();
                    reply.writeInt(_result9);
                    return true;
                case 11:
                    int _arg08 = data.readInt();
                    int _arg14 = data.readInt();
                    int[] _arg24 = data.createIntArray();
                    int _arg32 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result10 = setColorLightEffectAndCycle(_arg08, _arg14, _arg24, _arg32);
                    reply.writeNoException();
                    reply.writeInt(_result10);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IVlight {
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

            @Override // vendor.vivo.hardware.vlight.IVlight
            public int hasLight() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(1, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method hasLight is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vlight.IVlight
            public int setLightEffect(VlightState state) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeTypedObject(state, 0);
                    boolean _status = this.mRemote.transact(2, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setLightEffect is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vlight.IVlight
            public int setLightEffectAndTime(int id, int brightness, int duration) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(id);
                    _data.writeInt(brightness);
                    _data.writeInt(duration);
                    boolean _status = this.mRemote.transact(3, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setLightEffectAndTime is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vlight.IVlight
            public int setLightEffectAndCycle(int id, int brightness, int repeat) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(id);
                    _data.writeInt(brightness);
                    _data.writeInt(repeat);
                    boolean _status = this.mRemote.transact(4, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setLightEffectAndCycle is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vlight.IVlight
            public int setBrightness(int level) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(level);
                    boolean _status = this.mRemote.transact(5, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setBrightness is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vlight.IVlight
            public void stopLight() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(6, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method stopLight is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vlight.IVlight
            public VlightInfo getlight() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(7, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method getlight is unimplemented.");
                    }
                    _reply.readException();
                    VlightInfo _result = (VlightInfo) _reply.readTypedObject(VlightInfo.CREATOR);
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vlight.IVlight
            public int getEffectPeriod(int id) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(id);
                    boolean _status = this.mRemote.transact(8, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method getEffectPeriod is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vlight.IVlight
            public int setMutiLightEffect(VlightMultiState state) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeTypedObject(state, 0);
                    boolean _status = this.mRemote.transact(9, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setMutiLightEffect is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vlight.IVlight
            public int setColorLightEffectAndTime(int id, int brightness, int[] colors, int duration) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(id);
                    _data.writeInt(brightness);
                    _data.writeIntArray(colors);
                    _data.writeInt(duration);
                    boolean _status = this.mRemote.transact(10, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setColorLightEffectAndTime is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vlight.IVlight
            public int setColorLightEffectAndCycle(int id, int brightness, int[] colors, int repeat) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(id);
                    _data.writeInt(brightness);
                    _data.writeIntArray(colors);
                    _data.writeInt(repeat);
                    boolean _status = this.mRemote.transact(11, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setColorLightEffectAndCycle is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vlight.IVlight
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

            @Override // vendor.vivo.hardware.vlight.IVlight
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
