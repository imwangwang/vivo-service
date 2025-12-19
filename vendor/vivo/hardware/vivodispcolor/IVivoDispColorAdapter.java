package vendor.vivo.hardware.vivodispcolor;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;
import vendor.vivo.hardware.vivodispcolor.ISttDataCallback;

/* loaded from: classes.dex */
public interface IVivoDispColorAdapter extends IInterface {
    public static final String DESCRIPTOR = "vendor$vivo$hardware$vivodispcolor$IVivoDispColorAdapter".replace('$', '.');
    public static final String HASH = "5a58d632d3e1bd46426122cd8036bc6fba0a998b";
    public static final int VERSION = 1;

    float[] getBlueLightRatio() throws RemoteException;

    double[] getColorTempareture() throws RemoteException;

    String getInterfaceHash() throws RemoteException;

    int getInterfaceVersion() throws RemoteException;

    float[] getSBDCcorrColorMatrix() throws RemoteException;

    int getVersion() throws RemoteException;

    void parseLutJsonFile() throws RemoteException;

    void performDBI(int i, int[] iArr) throws RemoteException;

    void registerSttDataCallback(ISttDataCallback iSttDataCallback) throws RemoteException;

    void set3DLut(int i) throws RemoteException;

    void set3DLutNode(int i, int i2, int i3, int i4) throws RemoteException;

    void setBrightnessStateForLut(int i, int i2) throws RemoteException;

    void setColorCorrection(int i, float f) throws RemoteException;

    void setColorTemperature(boolean z, int i, double d, double d2) throws RemoteException;

    void setColorTemperatureV2(boolean z, int i, double d, double d2, int i2) throws RemoteException;

    void setColorTransformLinear(float[] fArr, int i) throws RemoteException;

    void setDispOddmr(int i) throws RemoteException;

    void setDitherLevel(int i, int i2) throws RemoteException;

    void setFeatureSwitchToPq(int i, int i2) throws RemoteException;

    void setLayerColor(String str, boolean z) throws RemoteException;

    void setMatrix2BlueLightRatio(float[] fArr, int i) throws RemoteException;

    int setMatrix2BlueLightRatioEnable(boolean z) throws RemoteException;

    void setPartialUpdateEnable(int i) throws RemoteException;

    void setPartialUpdateEnableAsync(int i, int i2) throws RemoteException;

    int setPartialUpdateEnableSync(int i, int i2) throws RemoteException;

    int setSBDEnable(boolean z) throws RemoteException;

    int setSBDEnableStepStrength(int i, int i2, int i3) throws RemoteException;

    void setSharpnessAndPartialUpdate(int i, int i2) throws RemoteException;

    int testFunc(int i) throws RemoteException;

    void unRegisterSttDataCallback() throws RemoteException;

    void updateLowGrayscaleVisualCompensation(int i, int i2, int i3) throws RemoteException;

    public static class Default implements IVivoDispColorAdapter {
        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public int getVersion() throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public int testFunc(int test) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public void setBrightnessStateForLut(int state, int display) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public void setPartialUpdateEnable(int state) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public void setColorCorrection(int state, float value) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public void set3DLutNode(int node, int node_r, int node_g, int node_b) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public void set3DLut(int lut) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public void parseLutJsonFile() throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public int setSBDEnable(boolean enable) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public float[] getSBDCcorrColorMatrix() throws RemoteException {
            return null;
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public void updateLowGrayscaleVisualCompensation(int dbv, int temp, int duration) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public void setSharpnessAndPartialUpdate(int sharpness, int partialUpdate) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public void setColorTemperature(boolean enable, int display, double colortempX, double colortempY) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public double[] getColorTempareture() throws RemoteException {
            return null;
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public void setFeatureSwitchToPq(int pqFeatureId, int value) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public void setDitherLevel(int displayId, int level) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public float[] getBlueLightRatio() throws RemoteException {
            return null;
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public int setMatrix2BlueLightRatioEnable(boolean enable) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public void setMatrix2BlueLightRatio(float[] matrix, int nonLinear) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public void setColorTransformLinear(float[] matrix3x3, int step) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public void setColorTemperatureV2(boolean enable, int display, double colortempX, double colortempY, int lutType) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public void setDispOddmr(int cmd) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public void setPartialUpdateEnableAsync(int state, int display) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public int setPartialUpdateEnableSync(int state, int display) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public void setLayerColor(String layer, boolean enable) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public void registerSttDataCallback(ISttDataCallback callback) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public void unRegisterSttDataCallback() throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public int setSBDEnableStepStrength(int enable, int step, int strength) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public void performDBI(int op_code, int[] inputParams) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public int getInterfaceVersion() {
            return 0;
        }

        @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
        public String getInterfaceHash() {
            return "";
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IVivoDispColorAdapter {
        static final int TRANSACTION_getBlueLightRatio = 17;
        static final int TRANSACTION_getColorTempareture = 14;
        static final int TRANSACTION_getInterfaceHash = 16777214;
        static final int TRANSACTION_getInterfaceVersion = 16777215;
        static final int TRANSACTION_getSBDCcorrColorMatrix = 10;
        static final int TRANSACTION_getVersion = 1;
        static final int TRANSACTION_parseLutJsonFile = 8;
        static final int TRANSACTION_performDBI = 29;
        static final int TRANSACTION_registerSttDataCallback = 26;
        static final int TRANSACTION_set3DLut = 7;
        static final int TRANSACTION_set3DLutNode = 6;
        static final int TRANSACTION_setBrightnessStateForLut = 3;
        static final int TRANSACTION_setColorCorrection = 5;
        static final int TRANSACTION_setColorTemperature = 13;
        static final int TRANSACTION_setColorTemperatureV2 = 21;
        static final int TRANSACTION_setColorTransformLinear = 20;
        static final int TRANSACTION_setDispOddmr = 22;
        static final int TRANSACTION_setDitherLevel = 16;
        static final int TRANSACTION_setFeatureSwitchToPq = 15;
        static final int TRANSACTION_setLayerColor = 25;
        static final int TRANSACTION_setMatrix2BlueLightRatio = 19;
        static final int TRANSACTION_setMatrix2BlueLightRatioEnable = 18;
        static final int TRANSACTION_setPartialUpdateEnable = 4;
        static final int TRANSACTION_setPartialUpdateEnableAsync = 23;
        static final int TRANSACTION_setPartialUpdateEnableSync = 24;
        static final int TRANSACTION_setSBDEnable = 9;
        static final int TRANSACTION_setSBDEnableStepStrength = 28;
        static final int TRANSACTION_setSharpnessAndPartialUpdate = 12;
        static final int TRANSACTION_testFunc = 2;
        static final int TRANSACTION_unRegisterSttDataCallback = 27;
        static final int TRANSACTION_updateLowGrayscaleVisualCompensation = 11;

        public Stub() {
            markVintfStability();
            attachInterface(this, DESCRIPTOR);
        }

        public static IVivoDispColorAdapter asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(DESCRIPTOR);
            if (iin != null && (iin instanceof IVivoDispColorAdapter)) {
                return (IVivoDispColorAdapter) iin;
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
                    int _result = getVersion();
                    reply.writeNoException();
                    reply.writeInt(_result);
                    return true;
                case 2:
                    int _arg0 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result2 = testFunc(_arg0);
                    reply.writeNoException();
                    reply.writeInt(_result2);
                    return true;
                case 3:
                    int _arg02 = data.readInt();
                    int _arg1 = data.readInt();
                    data.enforceNoDataAvail();
                    setBrightnessStateForLut(_arg02, _arg1);
                    return true;
                case 4:
                    int _arg03 = data.readInt();
                    data.enforceNoDataAvail();
                    setPartialUpdateEnable(_arg03);
                    return true;
                case 5:
                    int _arg04 = data.readInt();
                    float _arg12 = data.readFloat();
                    data.enforceNoDataAvail();
                    setColorCorrection(_arg04, _arg12);
                    return true;
                case 6:
                    int _arg05 = data.readInt();
                    int _arg13 = data.readInt();
                    int _arg2 = data.readInt();
                    int _arg3 = data.readInt();
                    data.enforceNoDataAvail();
                    set3DLutNode(_arg05, _arg13, _arg2, _arg3);
                    return true;
                case 7:
                    int _arg06 = data.readInt();
                    data.enforceNoDataAvail();
                    set3DLut(_arg06);
                    return true;
                case 8:
                    parseLutJsonFile();
                    return true;
                case 9:
                    boolean _arg07 = data.readBoolean();
                    data.enforceNoDataAvail();
                    int _result3 = setSBDEnable(_arg07);
                    reply.writeNoException();
                    reply.writeInt(_result3);
                    return true;
                case 10:
                    float[] _result4 = getSBDCcorrColorMatrix();
                    reply.writeNoException();
                    reply.writeFloatArray(_result4);
                    return true;
                case 11:
                    int _arg08 = data.readInt();
                    int _arg14 = data.readInt();
                    int _arg22 = data.readInt();
                    data.enforceNoDataAvail();
                    updateLowGrayscaleVisualCompensation(_arg08, _arg14, _arg22);
                    return true;
                case 12:
                    int _arg09 = data.readInt();
                    int _arg15 = data.readInt();
                    data.enforceNoDataAvail();
                    setSharpnessAndPartialUpdate(_arg09, _arg15);
                    return true;
                case 13:
                    boolean _arg010 = data.readBoolean();
                    int _arg16 = data.readInt();
                    double _arg23 = data.readDouble();
                    double _arg32 = data.readDouble();
                    data.enforceNoDataAvail();
                    setColorTemperature(_arg010, _arg16, _arg23, _arg32);
                    return true;
                case 14:
                    double[] _result5 = getColorTempareture();
                    reply.writeNoException();
                    reply.writeDoubleArray(_result5);
                    return true;
                case 15:
                    int _arg011 = data.readInt();
                    int _arg17 = data.readInt();
                    data.enforceNoDataAvail();
                    setFeatureSwitchToPq(_arg011, _arg17);
                    return true;
                case 16:
                    int _arg012 = data.readInt();
                    int _arg18 = data.readInt();
                    data.enforceNoDataAvail();
                    setDitherLevel(_arg012, _arg18);
                    return true;
                case 17:
                    float[] _result6 = getBlueLightRatio();
                    reply.writeNoException();
                    reply.writeFloatArray(_result6);
                    return true;
                case 18:
                    boolean _arg013 = data.readBoolean();
                    data.enforceNoDataAvail();
                    int _result7 = setMatrix2BlueLightRatioEnable(_arg013);
                    reply.writeNoException();
                    reply.writeInt(_result7);
                    return true;
                case 19:
                    float[] _arg014 = (float[]) data.createFixedArray(float[].class, 6);
                    int _arg19 = data.readInt();
                    data.enforceNoDataAvail();
                    setMatrix2BlueLightRatio(_arg014, _arg19);
                    return true;
                case 20:
                    float[] _arg015 = (float[]) data.createFixedArray(float[].class, 9);
                    int _arg110 = data.readInt();
                    data.enforceNoDataAvail();
                    setColorTransformLinear(_arg015, _arg110);
                    return true;
                case 21:
                    boolean _arg016 = data.readBoolean();
                    int _arg111 = data.readInt();
                    double _arg24 = data.readDouble();
                    double _arg33 = data.readDouble();
                    int _arg4 = data.readInt();
                    data.enforceNoDataAvail();
                    setColorTemperatureV2(_arg016, _arg111, _arg24, _arg33, _arg4);
                    return true;
                case 22:
                    int _arg017 = data.readInt();
                    data.enforceNoDataAvail();
                    setDispOddmr(_arg017);
                    return true;
                case 23:
                    int _arg018 = data.readInt();
                    int _arg112 = data.readInt();
                    data.enforceNoDataAvail();
                    setPartialUpdateEnableAsync(_arg018, _arg112);
                    return true;
                case 24:
                    int _arg019 = data.readInt();
                    int _arg113 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result8 = setPartialUpdateEnableSync(_arg019, _arg113);
                    reply.writeNoException();
                    reply.writeInt(_result8);
                    return true;
                case 25:
                    String _arg020 = data.readString();
                    boolean _arg114 = data.readBoolean();
                    data.enforceNoDataAvail();
                    setLayerColor(_arg020, _arg114);
                    return true;
                case 26:
                    ISttDataCallback _arg021 = ISttDataCallback.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    registerSttDataCallback(_arg021);
                    reply.writeNoException();
                    return true;
                case 27:
                    unRegisterSttDataCallback();
                    reply.writeNoException();
                    return true;
                case 28:
                    int _arg022 = data.readInt();
                    int _arg115 = data.readInt();
                    int _arg25 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result9 = setSBDEnableStepStrength(_arg022, _arg115, _arg25);
                    reply.writeNoException();
                    reply.writeInt(_result9);
                    return true;
                case 29:
                    int _arg023 = data.readInt();
                    int[] _arg116 = data.createIntArray();
                    data.enforceNoDataAvail();
                    performDBI(_arg023, _arg116);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IVivoDispColorAdapter {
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

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public int getVersion() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(1, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method getVersion is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public int testFunc(int test) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(test);
                    boolean _status = this.mRemote.transact(2, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method testFunc is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public void setBrightnessStateForLut(int state, int display) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(state);
                    _data.writeInt(display);
                    boolean _status = this.mRemote.transact(3, _data, null, 1);
                    if (!_status) {
                        throw new RemoteException("Method setBrightnessStateForLut is unimplemented.");
                    }
                } finally {
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public void setPartialUpdateEnable(int state) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(state);
                    boolean _status = this.mRemote.transact(4, _data, null, 1);
                    if (!_status) {
                        throw new RemoteException("Method setPartialUpdateEnable is unimplemented.");
                    }
                } finally {
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public void setColorCorrection(int state, float value) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(state);
                    _data.writeFloat(value);
                    boolean _status = this.mRemote.transact(5, _data, null, 1);
                    if (!_status) {
                        throw new RemoteException("Method setColorCorrection is unimplemented.");
                    }
                } finally {
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public void set3DLutNode(int node, int node_r, int node_g, int node_b) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(node);
                    _data.writeInt(node_r);
                    _data.writeInt(node_g);
                    _data.writeInt(node_b);
                    boolean _status = this.mRemote.transact(6, _data, null, 1);
                    if (!_status) {
                        throw new RemoteException("Method set3DLutNode is unimplemented.");
                    }
                } finally {
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public void set3DLut(int lut) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(lut);
                    boolean _status = this.mRemote.transact(7, _data, null, 1);
                    if (!_status) {
                        throw new RemoteException("Method set3DLut is unimplemented.");
                    }
                } finally {
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public void parseLutJsonFile() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(8, _data, null, 1);
                    if (!_status) {
                        throw new RemoteException("Method parseLutJsonFile is unimplemented.");
                    }
                } finally {
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public int setSBDEnable(boolean enable) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeBoolean(enable);
                    boolean _status = this.mRemote.transact(9, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setSBDEnable is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public float[] getSBDCcorrColorMatrix() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(10, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method getSBDCcorrColorMatrix is unimplemented.");
                    }
                    _reply.readException();
                    float[] _result = _reply.createFloatArray();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public void updateLowGrayscaleVisualCompensation(int dbv, int temp, int duration) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(dbv);
                    _data.writeInt(temp);
                    _data.writeInt(duration);
                    boolean _status = this.mRemote.transact(11, _data, null, 1);
                    if (!_status) {
                        throw new RemoteException("Method updateLowGrayscaleVisualCompensation is unimplemented.");
                    }
                } finally {
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public void setSharpnessAndPartialUpdate(int sharpness, int partialUpdate) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(sharpness);
                    _data.writeInt(partialUpdate);
                    boolean _status = this.mRemote.transact(12, _data, null, 1);
                    if (!_status) {
                        throw new RemoteException("Method setSharpnessAndPartialUpdate is unimplemented.");
                    }
                } finally {
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public void setColorTemperature(boolean enable, int display, double colortempX, double colortempY) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeBoolean(enable);
                    _data.writeInt(display);
                    _data.writeDouble(colortempX);
                    _data.writeDouble(colortempY);
                    boolean _status = this.mRemote.transact(13, _data, null, 1);
                    if (!_status) {
                        throw new RemoteException("Method setColorTemperature is unimplemented.");
                    }
                } finally {
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public double[] getColorTempareture() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(14, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method getColorTempareture is unimplemented.");
                    }
                    _reply.readException();
                    double[] _result = _reply.createDoubleArray();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public void setFeatureSwitchToPq(int pqFeatureId, int value) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(pqFeatureId);
                    _data.writeInt(value);
                    boolean _status = this.mRemote.transact(15, _data, null, 1);
                    if (!_status) {
                        throw new RemoteException("Method setFeatureSwitchToPq is unimplemented.");
                    }
                } finally {
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public void setDitherLevel(int displayId, int level) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(displayId);
                    _data.writeInt(level);
                    boolean _status = this.mRemote.transact(16, _data, null, 1);
                    if (!_status) {
                        throw new RemoteException("Method setDitherLevel is unimplemented.");
                    }
                } finally {
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public float[] getBlueLightRatio() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(17, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method getBlueLightRatio is unimplemented.");
                    }
                    _reply.readException();
                    float[] _result = _reply.createFloatArray();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public int setMatrix2BlueLightRatioEnable(boolean enable) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeBoolean(enable);
                    boolean _status = this.mRemote.transact(18, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setMatrix2BlueLightRatioEnable is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public void setMatrix2BlueLightRatio(float[] matrix, int nonLinear) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeFixedArray(matrix, 0, 6);
                    _data.writeInt(nonLinear);
                    boolean _status = this.mRemote.transact(19, _data, null, 1);
                    if (!_status) {
                        throw new RemoteException("Method setMatrix2BlueLightRatio is unimplemented.");
                    }
                } finally {
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public void setColorTransformLinear(float[] matrix3x3, int step) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeFixedArray(matrix3x3, 0, 9);
                    _data.writeInt(step);
                    boolean _status = this.mRemote.transact(20, _data, null, 1);
                    if (!_status) {
                        throw new RemoteException("Method setColorTransformLinear is unimplemented.");
                    }
                } finally {
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public void setColorTemperatureV2(boolean enable, int display, double colortempX, double colortempY, int lutType) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeBoolean(enable);
                    _data.writeInt(display);
                    _data.writeDouble(colortempX);
                    _data.writeDouble(colortempY);
                    _data.writeInt(lutType);
                    boolean _status = this.mRemote.transact(21, _data, null, 1);
                    if (!_status) {
                        throw new RemoteException("Method setColorTemperatureV2 is unimplemented.");
                    }
                } finally {
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public void setDispOddmr(int cmd) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(cmd);
                    boolean _status = this.mRemote.transact(22, _data, null, 1);
                    if (!_status) {
                        throw new RemoteException("Method setDispOddmr is unimplemented.");
                    }
                } finally {
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public void setPartialUpdateEnableAsync(int state, int display) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(state);
                    _data.writeInt(display);
                    boolean _status = this.mRemote.transact(23, _data, null, 1);
                    if (!_status) {
                        throw new RemoteException("Method setPartialUpdateEnableAsync is unimplemented.");
                    }
                } finally {
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public int setPartialUpdateEnableSync(int state, int display) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(state);
                    _data.writeInt(display);
                    boolean _status = this.mRemote.transact(24, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setPartialUpdateEnableSync is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public void setLayerColor(String layer, boolean enable) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(layer);
                    _data.writeBoolean(enable);
                    boolean _status = this.mRemote.transact(25, _data, null, 1);
                    if (!_status) {
                        throw new RemoteException("Method setLayerColor is unimplemented.");
                    }
                } finally {
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public void registerSttDataCallback(ISttDataCallback callback) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeStrongInterface(callback);
                    boolean _status = this.mRemote.transact(26, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method registerSttDataCallback is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public void unRegisterSttDataCallback() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(27, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method unRegisterSttDataCallback is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public int setSBDEnableStepStrength(int enable, int step, int strength) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(enable);
                    _data.writeInt(step);
                    _data.writeInt(strength);
                    boolean _status = this.mRemote.transact(28, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setSBDEnableStepStrength is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
            public void performDBI(int op_code, int[] inputParams) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(op_code);
                    _data.writeIntArray(inputParams);
                    boolean _status = this.mRemote.transact(29, _data, null, 1);
                    if (!_status) {
                        throw new RemoteException("Method performDBI is unimplemented.");
                    }
                } finally {
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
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

            @Override // vendor.vivo.hardware.vivodispcolor.IVivoDispColorAdapter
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
