package vendor.mediatek.hardware.gpuserv;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;
import vendor.mediatek.hardware.gpuserv.IGpuClient;
import vendor.mediatek.hardware.gpuserv.IGpuServiceCallback;

/* loaded from: classes.dex */
public interface IGpuService extends IInterface {
    public static final String DESCRIPTOR = "vendor$mediatek$hardware$gpuserv$IGpuService".replace('$', '.');
    public static final int FeatureVersion = 0;
    public static final String HASH = "7c4ba80d84b06fa23f7d1839f603495c94d391de";
    public static final int ProtocolVersion = 1;
    public static final int VERSION = 2;

    int DisableFeature(String str, int i, int i2) throws RemoteException;

    int EnableFeature(String str, int i, int i2) throws RemoteException;

    int GetFeatureStatus(String str, int i, int i2) throws RemoteException;

    int GetMetaInfoFloat(String str, int i, int i2, int i3, float[] fArr) throws RemoteException;

    int GetMetaInfoInt(String str, int i, int i2, int i3, int[] iArr) throws RemoteException;

    int Init(SystemInit systemInit) throws RemoteException;

    int NotifyAppState(String str, String str2, int i, int i2, int i3, int i4) throws RemoteException;

    void NotifyStatusChange(String str, int i, int i2, int i3) throws RemoteException;

    void PerfSettingReset(String str, int i) throws RemoteException;

    void PerfSettingUpdate(String str, int i, int[] iArr, int i2) throws RemoteException;

    int QueryServiceSupportStatus(String str, String str2) throws RemoteException;

    int QueryServiceVersion(int i) throws RemoteException;

    int[] QuerySupportedMetaInfo(String str, int i, int i2) throws RemoteException;

    int RegisterCallback(String str, int i, IGpuServiceCallback iGpuServiceCallback) throws RemoteException;

    int RegisterClient(String str, IGpuClient iGpuClient) throws RemoteException;

    void Release(String str, int i) throws RemoteException;

    int SetMetaInfoFloat(String str, int i, int i2, int i3, float f) throws RemoteException;

    int SetMetaInfoInt(String str, int i, int i2, int i3, int i4) throws RemoteException;

    int SetTargetFPS(String str, int i, int i2) throws RemoteException;

    int StartService(String str, int i) throws RemoteException;

    int StopService(String str, int i) throws RemoteException;

    int UnregisterCallback(String str, int i, IGpuServiceCallback iGpuServiceCallback) throws RemoteException;

    int UnregisterClient(String str, IGpuClient iGpuClient) throws RemoteException;

    String getInterfaceHash() throws RemoteException;

    int getInterfaceVersion() throws RemoteException;

    public static class Default implements IGpuService {
        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public int QueryServiceVersion(int option) throws RemoteException {
            return 0;
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public int QueryServiceSupportStatus(String featureName, String processName) throws RemoteException {
            return 0;
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public int Init(SystemInit init) throws RemoteException {
            return 0;
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public void Release(String cookie, int pid) throws RemoteException {
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public int StartService(String cookie, int service) throws RemoteException {
            return 0;
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public int StopService(String cookie, int service) throws RemoteException {
            return 0;
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public void PerfSettingUpdate(String cookie, int pid, int[] list, int len) throws RemoteException {
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public void PerfSettingReset(String cookie, int pid) throws RemoteException {
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public int EnableFeature(String cookie, int pid, int gpuFeature) throws RemoteException {
            return 0;
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public int DisableFeature(String cookie, int pid, int gpuFeature) throws RemoteException {
            return 0;
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public int RegisterCallback(String cookie, int eventType, IGpuServiceCallback callback) throws RemoteException {
            return 0;
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public int UnregisterCallback(String cookie, int eventType, IGpuServiceCallback callback) throws RemoteException {
            return 0;
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public int SetTargetFPS(String cookie, int pid, int targetFPS) throws RemoteException {
            return 0;
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public void NotifyStatusChange(String cookie, int pid, int gpuFeature, int status) throws RemoteException {
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public int GetFeatureStatus(String cookie, int pid, int gpuFeature) throws RemoteException {
            return 0;
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public int NotifyAppState(String packname, String actname, int pid, int activityId, int status, int uid) throws RemoteException {
            return 0;
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public int RegisterClient(String cookie, IGpuClient client) throws RemoteException {
            return 0;
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public int UnregisterClient(String cookie, IGpuClient client) throws RemoteException {
            return 0;
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public int[] QuerySupportedMetaInfo(String cookie, int pid, int gpuFeature) throws RemoteException {
            return null;
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public int SetMetaInfoInt(String cookie, int pid, int gpuFeature, int infoType, int value) throws RemoteException {
            return 0;
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public int SetMetaInfoFloat(String cookie, int pid, int gpuFeature, int infoType, float value) throws RemoteException {
            return 0;
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public int GetMetaInfoInt(String cookie, int pid, int gpuFeature, int infoType, int[] value) throws RemoteException {
            return 0;
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public int GetMetaInfoFloat(String cookie, int pid, int gpuFeature, int infoType, float[] value) throws RemoteException {
            return 0;
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public int getInterfaceVersion() {
            return 0;
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuService
        public String getInterfaceHash() {
            return "";
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IGpuService {
        static final int TRANSACTION_DisableFeature = 8;
        static final int TRANSACTION_EnableFeature = 7;
        static final int TRANSACTION_GetFeatureStatus = 13;
        static final int TRANSACTION_GetMetaInfoFloat = 21;
        static final int TRANSACTION_GetMetaInfoInt = 20;
        static final int TRANSACTION_Init = 1;
        static final int TRANSACTION_NotifyAppState = 14;
        static final int TRANSACTION_NotifyStatusChange = 12;
        static final int TRANSACTION_PerfSettingReset = 6;
        static final int TRANSACTION_PerfSettingUpdate = 5;
        static final int TRANSACTION_QueryServiceSupportStatus = 9999;
        static final int TRANSACTION_QueryServiceVersion = 10000;
        static final int TRANSACTION_QuerySupportedMetaInfo = 17;
        static final int TRANSACTION_RegisterCallback = 9;
        static final int TRANSACTION_RegisterClient = 15;
        static final int TRANSACTION_Release = 2;
        static final int TRANSACTION_SetMetaInfoFloat = 19;
        static final int TRANSACTION_SetMetaInfoInt = 18;
        static final int TRANSACTION_SetTargetFPS = 11;
        static final int TRANSACTION_StartService = 3;
        static final int TRANSACTION_StopService = 4;
        static final int TRANSACTION_UnregisterCallback = 10;
        static final int TRANSACTION_UnregisterClient = 16;
        static final int TRANSACTION_getInterfaceHash = 16777214;
        static final int TRANSACTION_getInterfaceVersion = 16777215;

        public Stub() {
            markVintfStability();
            attachInterface(this, DESCRIPTOR);
        }

        public static IGpuService asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(DESCRIPTOR);
            if (iin != null && (iin instanceof IGpuService)) {
                return (IGpuService) iin;
            }
            return new Proxy(obj);
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return this;
        }

        @Override // android.os.Binder
        public boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
            int[] _arg4;
            float[] _arg42;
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
                    SystemInit _arg0 = (SystemInit) data.readTypedObject(SystemInit.CREATOR);
                    data.enforceNoDataAvail();
                    int _result = Init(_arg0);
                    reply.writeNoException();
                    reply.writeInt(_result);
                    reply.writeTypedObject(_arg0, 1);
                    return true;
                case 2:
                    String _arg02 = data.readString();
                    int _arg1 = data.readInt();
                    data.enforceNoDataAvail();
                    Release(_arg02, _arg1);
                    reply.writeNoException();
                    return true;
                case 3:
                    String _arg03 = data.readString();
                    int _arg12 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result2 = StartService(_arg03, _arg12);
                    reply.writeNoException();
                    reply.writeInt(_result2);
                    return true;
                case 4:
                    String _arg04 = data.readString();
                    int _arg13 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result3 = StopService(_arg04, _arg13);
                    reply.writeNoException();
                    reply.writeInt(_result3);
                    return true;
                case 5:
                    String _arg05 = data.readString();
                    int _arg14 = data.readInt();
                    int[] _arg2 = data.createIntArray();
                    int _arg3 = data.readInt();
                    data.enforceNoDataAvail();
                    PerfSettingUpdate(_arg05, _arg14, _arg2, _arg3);
                    return true;
                case 6:
                    String _arg06 = data.readString();
                    int _arg15 = data.readInt();
                    data.enforceNoDataAvail();
                    PerfSettingReset(_arg06, _arg15);
                    return true;
                case 7:
                    String _arg07 = data.readString();
                    int _arg16 = data.readInt();
                    int _arg22 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result4 = EnableFeature(_arg07, _arg16, _arg22);
                    reply.writeNoException();
                    reply.writeInt(_result4);
                    return true;
                case 8:
                    String _arg08 = data.readString();
                    int _arg17 = data.readInt();
                    int _arg23 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result5 = DisableFeature(_arg08, _arg17, _arg23);
                    reply.writeNoException();
                    reply.writeInt(_result5);
                    return true;
                case 9:
                    String _arg09 = data.readString();
                    int _arg18 = data.readInt();
                    IGpuServiceCallback _arg24 = IGpuServiceCallback.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    int _result6 = RegisterCallback(_arg09, _arg18, _arg24);
                    reply.writeNoException();
                    reply.writeInt(_result6);
                    return true;
                case 10:
                    String _arg010 = data.readString();
                    int _arg19 = data.readInt();
                    IGpuServiceCallback _arg25 = IGpuServiceCallback.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    int _result7 = UnregisterCallback(_arg010, _arg19, _arg25);
                    reply.writeNoException();
                    reply.writeInt(_result7);
                    return true;
                case 11:
                    String _arg011 = data.readString();
                    int _arg110 = data.readInt();
                    int _arg26 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result8 = SetTargetFPS(_arg011, _arg110, _arg26);
                    reply.writeNoException();
                    reply.writeInt(_result8);
                    return true;
                case 12:
                    String _arg012 = data.readString();
                    int _arg111 = data.readInt();
                    int _arg27 = data.readInt();
                    int _arg32 = data.readInt();
                    data.enforceNoDataAvail();
                    NotifyStatusChange(_arg012, _arg111, _arg27, _arg32);
                    return true;
                case 13:
                    String _arg013 = data.readString();
                    int _arg112 = data.readInt();
                    int _arg28 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result9 = GetFeatureStatus(_arg013, _arg112, _arg28);
                    reply.writeNoException();
                    reply.writeInt(_result9);
                    return true;
                case 14:
                    String _arg014 = data.readString();
                    String _arg113 = data.readString();
                    int _arg29 = data.readInt();
                    int _arg33 = data.readInt();
                    int _arg43 = data.readInt();
                    int _arg5 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result10 = NotifyAppState(_arg014, _arg113, _arg29, _arg33, _arg43, _arg5);
                    reply.writeNoException();
                    reply.writeInt(_result10);
                    return true;
                case 15:
                    String _arg015 = data.readString();
                    IGpuClient _arg114 = IGpuClient.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    int _result11 = RegisterClient(_arg015, _arg114);
                    reply.writeNoException();
                    reply.writeInt(_result11);
                    return true;
                case 16:
                    String _arg016 = data.readString();
                    IGpuClient _arg115 = IGpuClient.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    int _result12 = UnregisterClient(_arg016, _arg115);
                    reply.writeNoException();
                    reply.writeInt(_result12);
                    return true;
                case 17:
                    String _arg017 = data.readString();
                    int _arg116 = data.readInt();
                    int _arg210 = data.readInt();
                    data.enforceNoDataAvail();
                    int[] _result13 = QuerySupportedMetaInfo(_arg017, _arg116, _arg210);
                    reply.writeNoException();
                    reply.writeIntArray(_result13);
                    return true;
                case 18:
                    String _arg018 = data.readString();
                    int _arg117 = data.readInt();
                    int _arg211 = data.readInt();
                    int _arg34 = data.readInt();
                    int _arg44 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result14 = SetMetaInfoInt(_arg018, _arg117, _arg211, _arg34, _arg44);
                    reply.writeNoException();
                    reply.writeInt(_result14);
                    return true;
                case 19:
                    String _arg019 = data.readString();
                    int _arg118 = data.readInt();
                    int _arg212 = data.readInt();
                    int _arg35 = data.readInt();
                    float _arg45 = data.readFloat();
                    data.enforceNoDataAvail();
                    int _result15 = SetMetaInfoFloat(_arg019, _arg118, _arg212, _arg35, _arg45);
                    reply.writeNoException();
                    reply.writeInt(_result15);
                    return true;
                case 20:
                    String _arg020 = data.readString();
                    int _arg119 = data.readInt();
                    int _arg213 = data.readInt();
                    int _arg36 = data.readInt();
                    int _arg4_length = data.readInt();
                    if (_arg4_length < 0) {
                        _arg4 = null;
                    } else {
                        int[] _arg46 = new int[_arg4_length];
                        _arg4 = _arg46;
                    }
                    data.enforceNoDataAvail();
                    int[] _arg47 = _arg4;
                    int _result16 = GetMetaInfoInt(_arg020, _arg119, _arg213, _arg36, _arg47);
                    reply.writeNoException();
                    reply.writeInt(_result16);
                    reply.writeIntArray(_arg47);
                    return true;
                case 21:
                    String _arg021 = data.readString();
                    int _arg120 = data.readInt();
                    int _arg214 = data.readInt();
                    int _arg37 = data.readInt();
                    int _arg4_length2 = data.readInt();
                    if (_arg4_length2 < 0) {
                        _arg42 = null;
                    } else {
                        float[] _arg48 = new float[_arg4_length2];
                        _arg42 = _arg48;
                    }
                    data.enforceNoDataAvail();
                    float[] _arg49 = _arg42;
                    int _result17 = GetMetaInfoFloat(_arg021, _arg120, _arg214, _arg37, _arg49);
                    reply.writeNoException();
                    reply.writeInt(_result17);
                    reply.writeFloatArray(_arg49);
                    return true;
                case TRANSACTION_QueryServiceSupportStatus /* 9999 */:
                    String _arg022 = data.readString();
                    String _arg121 = data.readString();
                    data.enforceNoDataAvail();
                    int _result18 = QueryServiceSupportStatus(_arg022, _arg121);
                    reply.writeNoException();
                    reply.writeInt(_result18);
                    return true;
                case 10000:
                    int _arg023 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result19 = QueryServiceVersion(_arg023);
                    reply.writeNoException();
                    reply.writeInt(_result19);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IGpuService {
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

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
            public int QueryServiceVersion(int option) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(option);
                    boolean _status = this.mRemote.transact(10000, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method QueryServiceVersion is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
            public int QueryServiceSupportStatus(String featureName, String processName) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(featureName);
                    _data.writeString(processName);
                    boolean _status = this.mRemote.transact(Stub.TRANSACTION_QueryServiceSupportStatus, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method QueryServiceSupportStatus is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
            public int Init(SystemInit init) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeTypedObject(init, 0);
                    boolean _status = this.mRemote.transact(1, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method Init is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    if (_reply.readInt() != 0) {
                        init.readFromParcel(_reply);
                    }
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
            public void Release(String cookie, int pid) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(cookie);
                    _data.writeInt(pid);
                    boolean _status = this.mRemote.transact(2, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method Release is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
            public int StartService(String cookie, int service) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(cookie);
                    _data.writeInt(service);
                    boolean _status = this.mRemote.transact(3, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method StartService is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
            public int StopService(String cookie, int service) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(cookie);
                    _data.writeInt(service);
                    boolean _status = this.mRemote.transact(4, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method StopService is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
            public void PerfSettingUpdate(String cookie, int pid, int[] list, int len) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(cookie);
                    _data.writeInt(pid);
                    _data.writeIntArray(list);
                    _data.writeInt(len);
                    boolean _status = this.mRemote.transact(5, _data, null, 1);
                    if (!_status) {
                        throw new RemoteException("Method PerfSettingUpdate is unimplemented.");
                    }
                } finally {
                    _data.recycle();
                }
            }

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
            public void PerfSettingReset(String cookie, int pid) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(cookie);
                    _data.writeInt(pid);
                    boolean _status = this.mRemote.transact(6, _data, null, 1);
                    if (!_status) {
                        throw new RemoteException("Method PerfSettingReset is unimplemented.");
                    }
                } finally {
                    _data.recycle();
                }
            }

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
            public int EnableFeature(String cookie, int pid, int gpuFeature) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(cookie);
                    _data.writeInt(pid);
                    _data.writeInt(gpuFeature);
                    boolean _status = this.mRemote.transact(7, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method EnableFeature is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
            public int DisableFeature(String cookie, int pid, int gpuFeature) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(cookie);
                    _data.writeInt(pid);
                    _data.writeInt(gpuFeature);
                    boolean _status = this.mRemote.transact(8, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method DisableFeature is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
            public int RegisterCallback(String cookie, int eventType, IGpuServiceCallback callback) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(cookie);
                    _data.writeInt(eventType);
                    _data.writeStrongInterface(callback);
                    boolean _status = this.mRemote.transact(9, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method RegisterCallback is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
            public int UnregisterCallback(String cookie, int eventType, IGpuServiceCallback callback) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(cookie);
                    _data.writeInt(eventType);
                    _data.writeStrongInterface(callback);
                    boolean _status = this.mRemote.transact(10, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method UnregisterCallback is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
            public int SetTargetFPS(String cookie, int pid, int targetFPS) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(cookie);
                    _data.writeInt(pid);
                    _data.writeInt(targetFPS);
                    boolean _status = this.mRemote.transact(11, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method SetTargetFPS is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
            public void NotifyStatusChange(String cookie, int pid, int gpuFeature, int status) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(cookie);
                    _data.writeInt(pid);
                    _data.writeInt(gpuFeature);
                    _data.writeInt(status);
                    boolean _status = this.mRemote.transact(12, _data, null, 1);
                    if (!_status) {
                        throw new RemoteException("Method NotifyStatusChange is unimplemented.");
                    }
                } finally {
                    _data.recycle();
                }
            }

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
            public int GetFeatureStatus(String cookie, int pid, int gpuFeature) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(cookie);
                    _data.writeInt(pid);
                    _data.writeInt(gpuFeature);
                    boolean _status = this.mRemote.transact(13, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method GetFeatureStatus is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
            public int NotifyAppState(String packname, String actname, int pid, int activityId, int status, int uid) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(packname);
                    _data.writeString(actname);
                    _data.writeInt(pid);
                    _data.writeInt(activityId);
                    _data.writeInt(status);
                    _data.writeInt(uid);
                    boolean _status = this.mRemote.transact(14, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method NotifyAppState is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
            public int RegisterClient(String cookie, IGpuClient client) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(cookie);
                    _data.writeStrongInterface(client);
                    boolean _status = this.mRemote.transact(15, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method RegisterClient is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
            public int UnregisterClient(String cookie, IGpuClient client) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(cookie);
                    _data.writeStrongInterface(client);
                    boolean _status = this.mRemote.transact(16, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method UnregisterClient is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
            public int[] QuerySupportedMetaInfo(String cookie, int pid, int gpuFeature) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(cookie);
                    _data.writeInt(pid);
                    _data.writeInt(gpuFeature);
                    boolean _status = this.mRemote.transact(17, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method QuerySupportedMetaInfo is unimplemented.");
                    }
                    _reply.readException();
                    int[] _result = _reply.createIntArray();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
            public int SetMetaInfoInt(String cookie, int pid, int gpuFeature, int infoType, int value) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(cookie);
                    _data.writeInt(pid);
                    _data.writeInt(gpuFeature);
                    _data.writeInt(infoType);
                    _data.writeInt(value);
                    boolean _status = this.mRemote.transact(18, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method SetMetaInfoInt is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
            public int SetMetaInfoFloat(String cookie, int pid, int gpuFeature, int infoType, float value) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(cookie);
                    _data.writeInt(pid);
                    _data.writeInt(gpuFeature);
                    _data.writeInt(infoType);
                    _data.writeFloat(value);
                    boolean _status = this.mRemote.transact(19, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method SetMetaInfoFloat is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
            public int GetMetaInfoInt(String cookie, int pid, int gpuFeature, int infoType, int[] value) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(cookie);
                    _data.writeInt(pid);
                    _data.writeInt(gpuFeature);
                    _data.writeInt(infoType);
                    _data.writeInt(value.length);
                    boolean _status = this.mRemote.transact(20, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method GetMetaInfoInt is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    _reply.readIntArray(value);
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
            public int GetMetaInfoFloat(String cookie, int pid, int gpuFeature, int infoType, float[] value) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(cookie);
                    _data.writeInt(pid);
                    _data.writeInt(gpuFeature);
                    _data.writeInt(infoType);
                    _data.writeInt(value.length);
                    boolean _status = this.mRemote.transact(21, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method GetMetaInfoFloat is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    _reply.readFloatArray(value);
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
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

            @Override // vendor.mediatek.hardware.gpuserv.IGpuService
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
