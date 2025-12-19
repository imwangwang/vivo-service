package vendor.vivo.hardware.vgnss;

import android.os.BadParcelableException;
import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.RemoteException;
import vendor.vivo.hardware.vgnss.IVgnssCallback;

/* loaded from: classes.dex */
public interface IVgnss extends IInterface {
    public static final String DESCRIPTOR = "vendor$vivo$hardware$vgnss$IVgnss".replace('$', '.');
    public static final String HASH = "5582f59de97f6a7eb3e2c977b3e739688d8bbf59";
    public static final int VERSION = 1;

    void clearGeofenceAll() throws RemoteException;

    void clearGeofenceCycle(int i) throws RemoteException;

    void clearGeofencePolygon(int i) throws RemoteException;

    void clearGeofenceWifi(int i) throws RemoteException;

    int cors_dispatch_account(String str, String str2, String str3, String str4, String str5) throws RemoteException;

    String cors_get_account() throws RemoteException;

    String cors_get_decrypt_account() throws RemoteException;

    String cors_get_qxwz_did() throws RemoteException;

    void cors_set_did(String str) throws RemoteException;

    int cors_update_account(String str, String str2, String str3, String str4, String str5) throws RemoteException;

    String getInterfaceHash() throws RemoteException;

    int getInterfaceVersion() throws RemoteException;

    int get_garage_process(VendorGarageUtil vendorGarageUtil) throws RemoteException;

    int reinitAgps() throws RemoteException;

    void requestDramUpdate() throws RemoteException;

    void requestScpUpdateVCode() throws RemoteException;

    void sendApLocation(int i, double d, double d2, int i2) throws RemoteException;

    void sendApScanWifiList(ApScanWifiResult apScanWifiResult) throws RemoteException;

    void sendUtcTimeToScp(long j) throws RemoteException;

    int setAgpsEnable(int i) throws RemoteException;

    int setCurrentSuplProfile(String str, String str2, String str3, String str4) throws RemoteException;

    void setDebugCmd(int i) throws RemoteException;

    void setGeofenceCallback(IVgnssCallback iVgnssCallback) throws RemoteException;

    void setGeofenceCycle(GeofencePoint geofencePoint) throws RemoteException;

    void setGeofencePolygon(GeofencePolygon geofencePolygon) throws RemoteException;

    void setGeofenceWifi(GeofenceWifiList geofenceWifiList) throws RemoteException;

    void setInitialEncryptLocation(double d, double d2) throws RemoteException;

    void setLoopLopEnable(int i) throws RemoteException;

    void setReportLocEnable(int i) throws RemoteException;

    void setScanEnableStatus(int i) throws RemoteException;

    int setSuplProfile(String str, String str2, String str3, String str4) throws RemoteException;

    void updateDramFinish() throws RemoteException;

    public static class Default implements IVgnss {
        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public void clearGeofenceAll() throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public void clearGeofenceCycle(int id) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public void clearGeofencePolygon(int id) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public void clearGeofenceWifi(int id) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public int cors_dispatch_account(String account, String passwd, String hash, String accountEncrypted, String passwdEncrypt) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public String cors_get_account() throws RemoteException {
            return null;
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public String cors_get_decrypt_account() throws RemoteException {
            return null;
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public String cors_get_qxwz_did() throws RemoteException {
            return null;
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public void cors_set_did(String did) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public int cors_update_account(String account, String passwd, String hash, String accountEncrypted, String passwdEncrypt) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public int get_garage_process(VendorGarageUtil mVivoGarageUtil) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public int reinitAgps() throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public void requestDramUpdate() throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public void requestScpUpdateVCode() throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public void sendApLocation(int age, double lat, double lng, int type) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public void sendApScanWifiList(ApScanWifiResult results) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public void sendUtcTimeToScp(long timestamp) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public int setAgpsEnable(int enable) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public int setCurrentSuplProfile(String name, String suplHost, String suplPort, String tls) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public void setDebugCmd(int cmd) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public void setGeofenceCallback(IVgnssCallback callback) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public void setGeofenceCycle(GeofencePoint fence) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public void setGeofencePolygon(GeofencePolygon fence) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public void setGeofenceWifi(GeofenceWifiList wifiLists) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public void setInitialEncryptLocation(double lat, double lng) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public void setLoopLopEnable(int enable) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public void setReportLocEnable(int enable) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public void setScanEnableStatus(int status) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public int setSuplProfile(String name, String suplHost, String suplPort, String tls) throws RemoteException {
            return 0;
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public void updateDramFinish() throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public int getInterfaceVersion() {
            return 0;
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnss
        public String getInterfaceHash() {
            return "";
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IVgnss {
        static final int TRANSACTION_clearGeofenceAll = 1;
        static final int TRANSACTION_clearGeofenceCycle = 2;
        static final int TRANSACTION_clearGeofencePolygon = 3;
        static final int TRANSACTION_clearGeofenceWifi = 4;
        static final int TRANSACTION_cors_dispatch_account = 5;
        static final int TRANSACTION_cors_get_account = 6;
        static final int TRANSACTION_cors_get_decrypt_account = 7;
        static final int TRANSACTION_cors_get_qxwz_did = 8;
        static final int TRANSACTION_cors_set_did = 9;
        static final int TRANSACTION_cors_update_account = 10;
        static final int TRANSACTION_getInterfaceHash = 16777214;
        static final int TRANSACTION_getInterfaceVersion = 16777215;
        static final int TRANSACTION_get_garage_process = 11;
        static final int TRANSACTION_reinitAgps = 12;
        static final int TRANSACTION_requestDramUpdate = 13;
        static final int TRANSACTION_requestScpUpdateVCode = 14;
        static final int TRANSACTION_sendApLocation = 15;
        static final int TRANSACTION_sendApScanWifiList = 16;
        static final int TRANSACTION_sendUtcTimeToScp = 17;
        static final int TRANSACTION_setAgpsEnable = 18;
        static final int TRANSACTION_setCurrentSuplProfile = 19;
        static final int TRANSACTION_setDebugCmd = 20;
        static final int TRANSACTION_setGeofenceCallback = 21;
        static final int TRANSACTION_setGeofenceCycle = 22;
        static final int TRANSACTION_setGeofencePolygon = 23;
        static final int TRANSACTION_setGeofenceWifi = 24;
        static final int TRANSACTION_setInitialEncryptLocation = 25;
        static final int TRANSACTION_setLoopLopEnable = 26;
        static final int TRANSACTION_setReportLocEnable = 27;
        static final int TRANSACTION_setScanEnableStatus = 28;
        static final int TRANSACTION_setSuplProfile = 29;
        static final int TRANSACTION_updateDramFinish = 30;

        public Stub() {
            markVintfStability();
            attachInterface(this, DESCRIPTOR);
        }

        public static IVgnss asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(DESCRIPTOR);
            if (iin != null && (iin instanceof IVgnss)) {
                return (IVgnss) iin;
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
                    clearGeofenceAll();
                    reply.writeNoException();
                    return true;
                case 2:
                    int _arg0 = data.readInt();
                    data.enforceNoDataAvail();
                    clearGeofenceCycle(_arg0);
                    reply.writeNoException();
                    return true;
                case 3:
                    int _arg02 = data.readInt();
                    data.enforceNoDataAvail();
                    clearGeofencePolygon(_arg02);
                    reply.writeNoException();
                    return true;
                case 4:
                    int _arg03 = data.readInt();
                    data.enforceNoDataAvail();
                    clearGeofenceWifi(_arg03);
                    reply.writeNoException();
                    return true;
                case 5:
                    String _arg04 = data.readString();
                    String _arg1 = data.readString();
                    String _arg2 = data.readString();
                    String _arg3 = data.readString();
                    String _arg4 = data.readString();
                    data.enforceNoDataAvail();
                    int _result = cors_dispatch_account(_arg04, _arg1, _arg2, _arg3, _arg4);
                    reply.writeNoException();
                    reply.writeInt(_result);
                    return true;
                case 6:
                    String _result2 = cors_get_account();
                    reply.writeNoException();
                    reply.writeString(_result2);
                    return true;
                case 7:
                    String _result3 = cors_get_decrypt_account();
                    reply.writeNoException();
                    reply.writeString(_result3);
                    return true;
                case 8:
                    String _result4 = cors_get_qxwz_did();
                    reply.writeNoException();
                    reply.writeString(_result4);
                    return true;
                case 9:
                    String _arg05 = data.readString();
                    data.enforceNoDataAvail();
                    cors_set_did(_arg05);
                    reply.writeNoException();
                    return true;
                case 10:
                    String _arg06 = data.readString();
                    String _arg12 = data.readString();
                    String _arg22 = data.readString();
                    String _arg32 = data.readString();
                    String _arg42 = data.readString();
                    data.enforceNoDataAvail();
                    int _result5 = cors_update_account(_arg06, _arg12, _arg22, _arg32, _arg42);
                    reply.writeNoException();
                    reply.writeInt(_result5);
                    return true;
                case 11:
                    VendorGarageUtil _arg07 = (VendorGarageUtil) data.readTypedObject(VendorGarageUtil.CREATOR);
                    data.enforceNoDataAvail();
                    int _result6 = get_garage_process(_arg07);
                    reply.writeNoException();
                    reply.writeInt(_result6);
                    return true;
                case 12:
                    int _result7 = reinitAgps();
                    reply.writeNoException();
                    reply.writeInt(_result7);
                    return true;
                case 13:
                    requestDramUpdate();
                    reply.writeNoException();
                    return true;
                case 14:
                    requestScpUpdateVCode();
                    reply.writeNoException();
                    return true;
                case 15:
                    int _arg08 = data.readInt();
                    double _arg13 = data.readDouble();
                    double _arg23 = data.readDouble();
                    int _arg33 = data.readInt();
                    data.enforceNoDataAvail();
                    sendApLocation(_arg08, _arg13, _arg23, _arg33);
                    reply.writeNoException();
                    return true;
                case 16:
                    ApScanWifiResult _arg09 = (ApScanWifiResult) data.readTypedObject(ApScanWifiResult.CREATOR);
                    data.enforceNoDataAvail();
                    sendApScanWifiList(_arg09);
                    reply.writeNoException();
                    return true;
                case 17:
                    long _arg010 = data.readLong();
                    data.enforceNoDataAvail();
                    sendUtcTimeToScp(_arg010);
                    reply.writeNoException();
                    return true;
                case 18:
                    int _arg011 = data.readInt();
                    data.enforceNoDataAvail();
                    int _result8 = setAgpsEnable(_arg011);
                    reply.writeNoException();
                    reply.writeInt(_result8);
                    return true;
                case 19:
                    String _arg012 = data.readString();
                    String _arg14 = data.readString();
                    String _arg24 = data.readString();
                    String _arg34 = data.readString();
                    data.enforceNoDataAvail();
                    int _result9 = setCurrentSuplProfile(_arg012, _arg14, _arg24, _arg34);
                    reply.writeNoException();
                    reply.writeInt(_result9);
                    return true;
                case 20:
                    int _arg013 = data.readInt();
                    data.enforceNoDataAvail();
                    setDebugCmd(_arg013);
                    reply.writeNoException();
                    return true;
                case 21:
                    IVgnssCallback _arg014 = IVgnssCallback.Stub.asInterface(data.readStrongBinder());
                    data.enforceNoDataAvail();
                    setGeofenceCallback(_arg014);
                    reply.writeNoException();
                    return true;
                case 22:
                    GeofencePoint _arg015 = (GeofencePoint) data.readTypedObject(GeofencePoint.CREATOR);
                    data.enforceNoDataAvail();
                    setGeofenceCycle(_arg015);
                    reply.writeNoException();
                    return true;
                case 23:
                    GeofencePolygon _arg016 = (GeofencePolygon) data.readTypedObject(GeofencePolygon.CREATOR);
                    data.enforceNoDataAvail();
                    setGeofencePolygon(_arg016);
                    reply.writeNoException();
                    return true;
                case 24:
                    GeofenceWifiList _arg017 = (GeofenceWifiList) data.readTypedObject(GeofenceWifiList.CREATOR);
                    data.enforceNoDataAvail();
                    setGeofenceWifi(_arg017);
                    reply.writeNoException();
                    return true;
                case 25:
                    double _arg018 = data.readDouble();
                    double _arg15 = data.readDouble();
                    data.enforceNoDataAvail();
                    setInitialEncryptLocation(_arg018, _arg15);
                    reply.writeNoException();
                    return true;
                case 26:
                    int _arg019 = data.readInt();
                    data.enforceNoDataAvail();
                    setLoopLopEnable(_arg019);
                    reply.writeNoException();
                    return true;
                case 27:
                    int _arg020 = data.readInt();
                    data.enforceNoDataAvail();
                    setReportLocEnable(_arg020);
                    reply.writeNoException();
                    return true;
                case 28:
                    int _arg021 = data.readInt();
                    data.enforceNoDataAvail();
                    setScanEnableStatus(_arg021);
                    reply.writeNoException();
                    return true;
                case 29:
                    String _arg022 = data.readString();
                    String _arg16 = data.readString();
                    String _arg25 = data.readString();
                    String _arg35 = data.readString();
                    data.enforceNoDataAvail();
                    int _result10 = setSuplProfile(_arg022, _arg16, _arg25, _arg35);
                    reply.writeNoException();
                    reply.writeInt(_result10);
                    return true;
                case 30:
                    updateDramFinish();
                    reply.writeNoException();
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IVgnss {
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

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public void clearGeofenceAll() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(1, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method clearGeofenceAll is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public void clearGeofenceCycle(int id) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(id);
                    boolean _status = this.mRemote.transact(2, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method clearGeofenceCycle is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public void clearGeofencePolygon(int id) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(id);
                    boolean _status = this.mRemote.transact(3, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method clearGeofencePolygon is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public void clearGeofenceWifi(int id) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(id);
                    boolean _status = this.mRemote.transact(4, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method clearGeofenceWifi is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public int cors_dispatch_account(String account, String passwd, String hash, String accountEncrypted, String passwdEncrypt) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(account);
                    _data.writeString(passwd);
                    _data.writeString(hash);
                    _data.writeString(accountEncrypted);
                    _data.writeString(passwdEncrypt);
                    boolean _status = this.mRemote.transact(5, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method cors_dispatch_account is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public String cors_get_account() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(6, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method cors_get_account is unimplemented.");
                    }
                    _reply.readException();
                    String _result = _reply.readString();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public String cors_get_decrypt_account() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(7, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method cors_get_decrypt_account is unimplemented.");
                    }
                    _reply.readException();
                    String _result = _reply.readString();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public String cors_get_qxwz_did() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(8, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method cors_get_qxwz_did is unimplemented.");
                    }
                    _reply.readException();
                    String _result = _reply.readString();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public void cors_set_did(String did) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(did);
                    boolean _status = this.mRemote.transact(9, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method cors_set_did is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public int cors_update_account(String account, String passwd, String hash, String accountEncrypted, String passwdEncrypt) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(account);
                    _data.writeString(passwd);
                    _data.writeString(hash);
                    _data.writeString(accountEncrypted);
                    _data.writeString(passwdEncrypt);
                    boolean _status = this.mRemote.transact(10, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method cors_update_account is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public int get_garage_process(VendorGarageUtil mVivoGarageUtil) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeTypedObject(mVivoGarageUtil, 0);
                    boolean _status = this.mRemote.transact(11, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method get_garage_process is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public int reinitAgps() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(12, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method reinitAgps is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public void requestDramUpdate() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(13, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method requestDramUpdate is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public void requestScpUpdateVCode() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(14, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method requestScpUpdateVCode is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public void sendApLocation(int age, double lat, double lng, int type) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(age);
                    _data.writeDouble(lat);
                    _data.writeDouble(lng);
                    _data.writeInt(type);
                    boolean _status = this.mRemote.transact(15, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method sendApLocation is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public void sendApScanWifiList(ApScanWifiResult results) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeTypedObject(results, 0);
                    boolean _status = this.mRemote.transact(16, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method sendApScanWifiList is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public void sendUtcTimeToScp(long timestamp) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeLong(timestamp);
                    boolean _status = this.mRemote.transact(17, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method sendUtcTimeToScp is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public int setAgpsEnable(int enable) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(enable);
                    boolean _status = this.mRemote.transact(18, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setAgpsEnable is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public int setCurrentSuplProfile(String name, String suplHost, String suplPort, String tls) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(name);
                    _data.writeString(suplHost);
                    _data.writeString(suplPort);
                    _data.writeString(tls);
                    boolean _status = this.mRemote.transact(19, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setCurrentSuplProfile is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public void setDebugCmd(int cmd) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(cmd);
                    boolean _status = this.mRemote.transact(20, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setDebugCmd is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public void setGeofenceCallback(IVgnssCallback callback) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeStrongInterface(callback);
                    boolean _status = this.mRemote.transact(21, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setGeofenceCallback is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public void setGeofenceCycle(GeofencePoint fence) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeTypedObject(fence, 0);
                    boolean _status = this.mRemote.transact(22, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setGeofenceCycle is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public void setGeofencePolygon(GeofencePolygon fence) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeTypedObject(fence, 0);
                    boolean _status = this.mRemote.transact(23, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setGeofencePolygon is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public void setGeofenceWifi(GeofenceWifiList wifiLists) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeTypedObject(wifiLists, 0);
                    boolean _status = this.mRemote.transact(24, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setGeofenceWifi is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public void setInitialEncryptLocation(double lat, double lng) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeDouble(lat);
                    _data.writeDouble(lng);
                    boolean _status = this.mRemote.transact(25, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setInitialEncryptLocation is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public void setLoopLopEnable(int enable) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(enable);
                    boolean _status = this.mRemote.transact(26, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setLoopLopEnable is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public void setReportLocEnable(int enable) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(enable);
                    boolean _status = this.mRemote.transact(27, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setReportLocEnable is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public void setScanEnableStatus(int status) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(status);
                    boolean _status = this.mRemote.transact(28, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setScanEnableStatus is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public int setSuplProfile(String name, String suplHost, String suplPort, String tls) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(name);
                    _data.writeString(suplHost);
                    _data.writeString(suplPort);
                    _data.writeString(tls);
                    boolean _status = this.mRemote.transact(29, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method setSuplProfile is unimplemented.");
                    }
                    _reply.readException();
                    int _result = _reply.readInt();
                    return _result;
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
            public void updateDramFinish() throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    boolean _status = this.mRemote.transact(30, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method updateDramFinish is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnss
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

            @Override // vendor.vivo.hardware.vgnss.IVgnss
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

    public static class ApScanWifiResult implements Parcelable {
        public static final Parcelable.Creator<ApScanWifiResult> CREATOR = new Parcelable.Creator<ApScanWifiResult>() { // from class: vendor.vivo.hardware.vgnss.IVgnss.ApScanWifiResult.1
            @Override // android.os.Parcelable.Creator
            public ApScanWifiResult createFromParcel(Parcel _aidl_source) {
                ApScanWifiResult _aidl_out = new ApScanWifiResult();
                _aidl_out.readFromParcel(_aidl_source);
                return _aidl_out;
            }

            @Override // android.os.Parcelable.Creator
            public ApScanWifiResult[] newArray(int _aidl_size) {
                return new ApScanWifiResult[_aidl_size];
            }
        };
        public int[] age;
        public int[][] bssid;
        public int count = 0;
        public int[] rssi;

        public final int getStability() {
            return 1;
        }

        @Override // android.os.Parcelable
        public final void writeToParcel(Parcel _aidl_parcel, int _aidl_flag) {
            int _aidl_start_pos = _aidl_parcel.dataPosition();
            _aidl_parcel.writeInt(0);
            _aidl_parcel.writeInt(this.count);
            _aidl_parcel.writeFixedArray(this.bssid, _aidl_flag, 64, 6);
            _aidl_parcel.writeFixedArray(this.rssi, _aidl_flag, 64);
            _aidl_parcel.writeFixedArray(this.age, _aidl_flag, 64);
            int _aidl_end_pos = _aidl_parcel.dataPosition();
            _aidl_parcel.setDataPosition(_aidl_start_pos);
            _aidl_parcel.writeInt(_aidl_end_pos - _aidl_start_pos);
            _aidl_parcel.setDataPosition(_aidl_end_pos);
        }

        public final void readFromParcel(Parcel _aidl_parcel) {
            int _aidl_start_pos = _aidl_parcel.dataPosition();
            int _aidl_parcelable_size = _aidl_parcel.readInt();
            try {
                if (_aidl_parcelable_size < 4) {
                    throw new BadParcelableException("Parcelable too small");
                }
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.count = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.bssid = (int[][]) _aidl_parcel.createFixedArray(int[][].class, 64, 6);
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.rssi = (int[]) _aidl_parcel.createFixedArray(int[].class, 64);
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                } else {
                    this.age = (int[]) _aidl_parcel.createFixedArray(int[].class, 64);
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                }
            } catch (Throwable th) {
                if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                    throw new BadParcelableException("Overflow in the size of parcelable");
                }
                _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                throw th;
            }
        }

        @Override // android.os.Parcelable
        public int describeContents() {
            return 0;
        }
    }

    public static class GeofencePoint implements Parcelable {
        public static final Parcelable.Creator<GeofencePoint> CREATOR = new Parcelable.Creator<GeofencePoint>() { // from class: vendor.vivo.hardware.vgnss.IVgnss.GeofencePoint.1
            @Override // android.os.Parcelable.Creator
            public GeofencePoint createFromParcel(Parcel _aidl_source) {
                GeofencePoint _aidl_out = new GeofencePoint();
                _aidl_out.readFromParcel(_aidl_source);
                return _aidl_out;
            }

            @Override // android.os.Parcelable.Creator
            public GeofencePoint[] newArray(int _aidl_size) {
                return new GeofencePoint[_aidl_size];
            }
        };
        public int id = 0;
        public double lat = 0.0d;
        public double lng = 0.0d;
        public float radius = 0.0f;

        public final int getStability() {
            return 1;
        }

        @Override // android.os.Parcelable
        public final void writeToParcel(Parcel _aidl_parcel, int _aidl_flag) {
            int _aidl_start_pos = _aidl_parcel.dataPosition();
            _aidl_parcel.writeInt(0);
            _aidl_parcel.writeInt(this.id);
            _aidl_parcel.writeDouble(this.lat);
            _aidl_parcel.writeDouble(this.lng);
            _aidl_parcel.writeFloat(this.radius);
            int _aidl_end_pos = _aidl_parcel.dataPosition();
            _aidl_parcel.setDataPosition(_aidl_start_pos);
            _aidl_parcel.writeInt(_aidl_end_pos - _aidl_start_pos);
            _aidl_parcel.setDataPosition(_aidl_end_pos);
        }

        public final void readFromParcel(Parcel _aidl_parcel) {
            int _aidl_start_pos = _aidl_parcel.dataPosition();
            int _aidl_parcelable_size = _aidl_parcel.readInt();
            try {
                if (_aidl_parcelable_size < 4) {
                    throw new BadParcelableException("Parcelable too small");
                }
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.id = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.lat = _aidl_parcel.readDouble();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.lng = _aidl_parcel.readDouble();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                } else {
                    this.radius = _aidl_parcel.readFloat();
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                }
            } catch (Throwable th) {
                if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                    throw new BadParcelableException("Overflow in the size of parcelable");
                }
                _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                throw th;
            }
        }

        @Override // android.os.Parcelable
        public int describeContents() {
            return 0;
        }
    }

    public static class GeofencePolygon implements Parcelable {
        public static final Parcelable.Creator<GeofencePolygon> CREATOR = new Parcelable.Creator<GeofencePolygon>() { // from class: vendor.vivo.hardware.vgnss.IVgnss.GeofencePolygon.1
            @Override // android.os.Parcelable.Creator
            public GeofencePolygon createFromParcel(Parcel _aidl_source) {
                GeofencePolygon _aidl_out = new GeofencePolygon();
                _aidl_out.readFromParcel(_aidl_source);
                return _aidl_out;
            }

            @Override // android.os.Parcelable.Creator
            public GeofencePolygon[] newArray(int _aidl_size) {
                return new GeofencePolygon[_aidl_size];
            }
        };
        public int id = 0;
        public int pointCount = 0;
        public GeofencePoint[] pointLists;

        public final int getStability() {
            return 1;
        }

        @Override // android.os.Parcelable
        public final void writeToParcel(Parcel _aidl_parcel, int _aidl_flag) {
            int _aidl_start_pos = _aidl_parcel.dataPosition();
            _aidl_parcel.writeInt(0);
            _aidl_parcel.writeInt(this.id);
            _aidl_parcel.writeInt(this.pointCount);
            _aidl_parcel.writeFixedArray(this.pointLists, _aidl_flag, 50);
            int _aidl_end_pos = _aidl_parcel.dataPosition();
            _aidl_parcel.setDataPosition(_aidl_start_pos);
            _aidl_parcel.writeInt(_aidl_end_pos - _aidl_start_pos);
            _aidl_parcel.setDataPosition(_aidl_end_pos);
        }

        public final void readFromParcel(Parcel _aidl_parcel) {
            int _aidl_start_pos = _aidl_parcel.dataPosition();
            int _aidl_parcelable_size = _aidl_parcel.readInt();
            try {
                if (_aidl_parcelable_size < 4) {
                    throw new BadParcelableException("Parcelable too small");
                }
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.id = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.pointCount = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                } else {
                    this.pointLists = (GeofencePoint[]) _aidl_parcel.createFixedArray(GeofencePoint[].class, GeofencePoint.CREATOR, 50);
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                }
            } catch (Throwable th) {
                if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                    throw new BadParcelableException("Overflow in the size of parcelable");
                }
                _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                throw th;
            }
        }

        @Override // android.os.Parcelable
        public int describeContents() {
            int _mask = 0 | describeContents(this.pointLists);
            return _mask;
        }

        private int describeContents(Object _v) {
            if (_v == null) {
                return 0;
            }
            if (_v instanceof Object[]) {
                int _mask = 0;
                for (Object o : (Object[]) _v) {
                    _mask |= describeContents(o);
                }
                return _mask;
            }
            if (!(_v instanceof Parcelable)) {
                return 0;
            }
            return ((Parcelable) _v).describeContents();
        }
    }

    public static class GeofenceWifiList implements Parcelable {
        public static final Parcelable.Creator<GeofenceWifiList> CREATOR = new Parcelable.Creator<GeofenceWifiList>() { // from class: vendor.vivo.hardware.vgnss.IVgnss.GeofenceWifiList.1
            @Override // android.os.Parcelable.Creator
            public GeofenceWifiList createFromParcel(Parcel _aidl_source) {
                GeofenceWifiList _aidl_out = new GeofenceWifiList();
                _aidl_out.readFromParcel(_aidl_source);
                return _aidl_out;
            }

            @Override // android.os.Parcelable.Creator
            public GeofenceWifiList[] newArray(int _aidl_size) {
                return new GeofenceWifiList[_aidl_size];
            }
        };
        public int[] level;
        public int[][] wifiLists;
        public int id = 0;
        public int count = 0;

        public final int getStability() {
            return 1;
        }

        @Override // android.os.Parcelable
        public final void writeToParcel(Parcel _aidl_parcel, int _aidl_flag) {
            int _aidl_start_pos = _aidl_parcel.dataPosition();
            _aidl_parcel.writeInt(0);
            _aidl_parcel.writeInt(this.id);
            _aidl_parcel.writeInt(this.count);
            _aidl_parcel.writeFixedArray(this.level, _aidl_flag, 64);
            _aidl_parcel.writeFixedArray(this.wifiLists, _aidl_flag, 64, 6);
            int _aidl_end_pos = _aidl_parcel.dataPosition();
            _aidl_parcel.setDataPosition(_aidl_start_pos);
            _aidl_parcel.writeInt(_aidl_end_pos - _aidl_start_pos);
            _aidl_parcel.setDataPosition(_aidl_end_pos);
        }

        public final void readFromParcel(Parcel _aidl_parcel) {
            int _aidl_start_pos = _aidl_parcel.dataPosition();
            int _aidl_parcelable_size = _aidl_parcel.readInt();
            try {
                if (_aidl_parcelable_size < 4) {
                    throw new BadParcelableException("Parcelable too small");
                }
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.id = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.count = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.level = (int[]) _aidl_parcel.createFixedArray(int[].class, 64);
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                } else {
                    this.wifiLists = (int[][]) _aidl_parcel.createFixedArray(int[][].class, 64, 6);
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                }
            } catch (Throwable th) {
                if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                    throw new BadParcelableException("Overflow in the size of parcelable");
                }
                _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                throw th;
            }
        }

        @Override // android.os.Parcelable
        public int describeContents() {
            return 0;
        }
    }

    public static class VendorGarageUtil implements Parcelable {
        public static final Parcelable.Creator<VendorGarageUtil> CREATOR = new Parcelable.Creator<VendorGarageUtil>() { // from class: vendor.vivo.hardware.vgnss.IVgnss.VendorGarageUtil.1
            @Override // android.os.Parcelable.Creator
            public VendorGarageUtil createFromParcel(Parcel _aidl_source) {
                VendorGarageUtil _aidl_out = new VendorGarageUtil();
                _aidl_out.readFromParcel(_aidl_source);
                return _aidl_out;
            }

            @Override // android.os.Parcelable.Creator
            public VendorGarageUtil[] newArray(int _aidl_size) {
                return new VendorGarageUtil[_aidl_size];
            }
        };
        public String mBluetoothMac;
        public double[] mCn0Avg;
        public String mLastGNSSLocation;
        public String mNewNetLocation;
        public boolean valid = false;
        public boolean mIsSensorRegistered = false;
        public long mCurrentTime = 0;
        public int mInGarage = 0;
        public long mInGarageTime = 0;
        public boolean mIsMapRequested = false;
        public int mGNSSIsLow = 0;
        public long mMapRequestedTime = 0;
        public long mLastGNSSLocationTime = 0;
        public long mNewNetLocationTime = 0;
        public boolean mCn0AvgEnough = false;
        public boolean mIsLowCn0 = false;
        public int mCn0AvgCount = 0;
        public long mIsNotLowCn0StopTime = 0;
        public int newScanCount = 0;
        public int scanCountForNew = 0;
        public int scanCountForOld = 0;
        public int startNewScan = 0;
        public int wifiScanIsSame = 0;
        public boolean startOldScan = false;
        public boolean wifiOldScanStart = false;
        public boolean wifiNewScanStart = false;
        public boolean wifiSavedEnough = false;
        public boolean mBluetoothConnected = false;
        public long mBluetoothConnectedTime = 0;
        public int mBluetoothType = 0;
        public boolean mStepDetected = false;
        public long mStepDetectedTime = 0;
        public int mStepDetectArrayListSize = 0;

        public final int getStability() {
            return 1;
        }

        @Override // android.os.Parcelable
        public final void writeToParcel(Parcel _aidl_parcel, int _aidl_flag) {
            int _aidl_start_pos = _aidl_parcel.dataPosition();
            _aidl_parcel.writeInt(0);
            _aidl_parcel.writeBoolean(this.valid);
            _aidl_parcel.writeBoolean(this.mIsSensorRegistered);
            _aidl_parcel.writeLong(this.mCurrentTime);
            _aidl_parcel.writeInt(this.mInGarage);
            _aidl_parcel.writeLong(this.mInGarageTime);
            _aidl_parcel.writeBoolean(this.mIsMapRequested);
            _aidl_parcel.writeInt(this.mGNSSIsLow);
            _aidl_parcel.writeLong(this.mMapRequestedTime);
            _aidl_parcel.writeLong(this.mLastGNSSLocationTime);
            _aidl_parcel.writeLong(this.mNewNetLocationTime);
            _aidl_parcel.writeString(this.mLastGNSSLocation);
            _aidl_parcel.writeString(this.mNewNetLocation);
            _aidl_parcel.writeBoolean(this.mCn0AvgEnough);
            _aidl_parcel.writeBoolean(this.mIsLowCn0);
            _aidl_parcel.writeInt(this.mCn0AvgCount);
            _aidl_parcel.writeLong(this.mIsNotLowCn0StopTime);
            _aidl_parcel.writeFixedArray(this.mCn0Avg, _aidl_flag, 10);
            _aidl_parcel.writeInt(this.newScanCount);
            _aidl_parcel.writeInt(this.scanCountForNew);
            _aidl_parcel.writeInt(this.scanCountForOld);
            _aidl_parcel.writeInt(this.startNewScan);
            _aidl_parcel.writeInt(this.wifiScanIsSame);
            _aidl_parcel.writeBoolean(this.startOldScan);
            _aidl_parcel.writeBoolean(this.wifiOldScanStart);
            _aidl_parcel.writeBoolean(this.wifiNewScanStart);
            _aidl_parcel.writeBoolean(this.wifiSavedEnough);
            _aidl_parcel.writeBoolean(this.mBluetoothConnected);
            _aidl_parcel.writeLong(this.mBluetoothConnectedTime);
            _aidl_parcel.writeInt(this.mBluetoothType);
            _aidl_parcel.writeString(this.mBluetoothMac);
            _aidl_parcel.writeBoolean(this.mStepDetected);
            _aidl_parcel.writeLong(this.mStepDetectedTime);
            _aidl_parcel.writeInt(this.mStepDetectArrayListSize);
            int _aidl_end_pos = _aidl_parcel.dataPosition();
            _aidl_parcel.setDataPosition(_aidl_start_pos);
            _aidl_parcel.writeInt(_aidl_end_pos - _aidl_start_pos);
            _aidl_parcel.setDataPosition(_aidl_end_pos);
        }

        public final void readFromParcel(Parcel _aidl_parcel) {
            int _aidl_start_pos = _aidl_parcel.dataPosition();
            int _aidl_parcelable_size = _aidl_parcel.readInt();
            try {
                if (_aidl_parcelable_size < 4) {
                    throw new BadParcelableException("Parcelable too small");
                }
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.valid = _aidl_parcel.readBoolean();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.mIsSensorRegistered = _aidl_parcel.readBoolean();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.mCurrentTime = _aidl_parcel.readLong();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.mInGarage = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.mInGarageTime = _aidl_parcel.readLong();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.mIsMapRequested = _aidl_parcel.readBoolean();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.mGNSSIsLow = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.mMapRequestedTime = _aidl_parcel.readLong();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.mLastGNSSLocationTime = _aidl_parcel.readLong();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.mNewNetLocationTime = _aidl_parcel.readLong();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.mLastGNSSLocation = _aidl_parcel.readString();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.mNewNetLocation = _aidl_parcel.readString();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.mCn0AvgEnough = _aidl_parcel.readBoolean();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.mIsLowCn0 = _aidl_parcel.readBoolean();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.mCn0AvgCount = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.mIsNotLowCn0StopTime = _aidl_parcel.readLong();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.mCn0Avg = (double[]) _aidl_parcel.createFixedArray(double[].class, 10);
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.newScanCount = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.scanCountForNew = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.scanCountForOld = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.startNewScan = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.wifiScanIsSame = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.startOldScan = _aidl_parcel.readBoolean();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.wifiOldScanStart = _aidl_parcel.readBoolean();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.wifiNewScanStart = _aidl_parcel.readBoolean();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.wifiSavedEnough = _aidl_parcel.readBoolean();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.mBluetoothConnected = _aidl_parcel.readBoolean();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.mBluetoothConnectedTime = _aidl_parcel.readLong();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.mBluetoothType = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.mBluetoothMac = _aidl_parcel.readString();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.mStepDetected = _aidl_parcel.readBoolean();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.mStepDetectedTime = _aidl_parcel.readLong();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                } else {
                    this.mStepDetectArrayListSize = _aidl_parcel.readInt();
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                }
            } catch (Throwable th) {
                if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                    throw new BadParcelableException("Overflow in the size of parcelable");
                }
                _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                throw th;
            }
        }

        @Override // android.os.Parcelable
        public int describeContents() {
            return 0;
        }
    }
}
