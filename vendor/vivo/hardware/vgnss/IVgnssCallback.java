package vendor.vivo.hardware.vgnss;

import android.os.BadParcelableException;
import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.RemoteException;

/* loaded from: classes.dex */
public interface IVgnssCallback extends IInterface {
    public static final String DESCRIPTOR = "vendor$vivo$hardware$vgnss$IVgnssCallback".replace('$', '.');
    public static final String HASH = "5582f59de97f6a7eb3e2c977b3e739688d8bbf59";
    public static final int VERSION = 1;

    void dramReady(int i) throws RemoteException;

    void geofencePolygonCb(int i, int i2, double d, double d2) throws RemoteException;

    void geofenceRoundCb(int i, int i2, double d, double d2) throws RemoteException;

    void geofenceWifiCb(CallbackWifiList callbackWifiList) throws RemoteException;

    String getInterfaceHash() throws RemoteException;

    int getInterfaceVersion() throws RemoteException;

    void reportScpLocation(int i, int i2, double d, double d2) throws RemoteException;

    void reportScpResetStatus(int i) throws RemoteException;

    void scpLocFailRequestUpdate(int i) throws RemoteException;

    void scpReportVCodeDram(long j, int i, int i2) throws RemoteException;

    void scpReportVCodeException(long j, int i, int i2) throws RemoteException;

    void scpReportVCodeScan(ScpVCodeScanData scpVCodeScanData) throws RemoteException;

    void scpRequestUpdate(int i, int i2, int i3, int i4, int i5, int i6) throws RemoteException;

    void scpRerpotVCodeTrigger(long j, int i, int i2, int i3, int i4) throws RemoteException;

    public static class Default implements IVgnssCallback {
        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public void dramReady(int ready) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public void geofencePolygonCb(int id, int state, double lat, double lon) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public void geofenceRoundCb(int id, int state, double lat, double lon) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public void geofenceWifiCb(CallbackWifiList callback_list) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public void reportScpLocation(int age, int type, double lat, double lon) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public void reportScpResetStatus(int state) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public void scpLocFailRequestUpdate(int fail_request_reason) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public void scpReportVCodeDram(long timestamp, int op, int write_status) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public void scpReportVCodeException(long timestamp, int ext_type, int ext_cause) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public void scpReportVCodeScan(ScpVCodeScanData scan_data) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public void scpRequestUpdate(int row, int col, int zoom, int row2, int col2, int zoom2) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public void scpRerpotVCodeTrigger(long timestamp, int fence_type, int trigger_type, int loc_source, int wifi_source) throws RemoteException {
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public int getInterfaceVersion() {
            return 0;
        }

        @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
        public String getInterfaceHash() {
            return "";
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return null;
        }
    }

    public static abstract class Stub extends Binder implements IVgnssCallback {
        static final int TRANSACTION_dramReady = 1;
        static final int TRANSACTION_geofencePolygonCb = 2;
        static final int TRANSACTION_geofenceRoundCb = 3;
        static final int TRANSACTION_geofenceWifiCb = 4;
        static final int TRANSACTION_getInterfaceHash = 16777214;
        static final int TRANSACTION_getInterfaceVersion = 16777215;
        static final int TRANSACTION_reportScpLocation = 5;
        static final int TRANSACTION_reportScpResetStatus = 6;
        static final int TRANSACTION_scpLocFailRequestUpdate = 7;
        static final int TRANSACTION_scpReportVCodeDram = 8;
        static final int TRANSACTION_scpReportVCodeException = 9;
        static final int TRANSACTION_scpReportVCodeScan = 10;
        static final int TRANSACTION_scpRequestUpdate = 11;
        static final int TRANSACTION_scpRerpotVCodeTrigger = 12;

        public Stub() {
            markVintfStability();
            attachInterface(this, DESCRIPTOR);
        }

        public static IVgnssCallback asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            IInterface iin = obj.queryLocalInterface(DESCRIPTOR);
            if (iin != null && (iin instanceof IVgnssCallback)) {
                return (IVgnssCallback) iin;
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
                    int _arg0 = data.readInt();
                    data.enforceNoDataAvail();
                    dramReady(_arg0);
                    reply.writeNoException();
                    return true;
                case 2:
                    int _arg02 = data.readInt();
                    int _arg1 = data.readInt();
                    double _arg2 = data.readDouble();
                    double _arg3 = data.readDouble();
                    data.enforceNoDataAvail();
                    geofencePolygonCb(_arg02, _arg1, _arg2, _arg3);
                    reply.writeNoException();
                    return true;
                case 3:
                    int _arg03 = data.readInt();
                    int _arg12 = data.readInt();
                    double _arg22 = data.readDouble();
                    double _arg32 = data.readDouble();
                    data.enforceNoDataAvail();
                    geofenceRoundCb(_arg03, _arg12, _arg22, _arg32);
                    reply.writeNoException();
                    return true;
                case 4:
                    CallbackWifiList _arg04 = (CallbackWifiList) data.readTypedObject(CallbackWifiList.CREATOR);
                    data.enforceNoDataAvail();
                    geofenceWifiCb(_arg04);
                    reply.writeNoException();
                    return true;
                case 5:
                    int _arg05 = data.readInt();
                    int _arg13 = data.readInt();
                    double _arg23 = data.readDouble();
                    double _arg33 = data.readDouble();
                    data.enforceNoDataAvail();
                    reportScpLocation(_arg05, _arg13, _arg23, _arg33);
                    reply.writeNoException();
                    return true;
                case 6:
                    int _arg06 = data.readInt();
                    data.enforceNoDataAvail();
                    reportScpResetStatus(_arg06);
                    reply.writeNoException();
                    return true;
                case 7:
                    int _arg07 = data.readInt();
                    data.enforceNoDataAvail();
                    scpLocFailRequestUpdate(_arg07);
                    reply.writeNoException();
                    return true;
                case 8:
                    long _arg08 = data.readLong();
                    int _arg14 = data.readInt();
                    int _arg24 = data.readInt();
                    data.enforceNoDataAvail();
                    scpReportVCodeDram(_arg08, _arg14, _arg24);
                    reply.writeNoException();
                    return true;
                case 9:
                    long _arg09 = data.readLong();
                    int _arg15 = data.readInt();
                    int _arg25 = data.readInt();
                    data.enforceNoDataAvail();
                    scpReportVCodeException(_arg09, _arg15, _arg25);
                    reply.writeNoException();
                    return true;
                case 10:
                    ScpVCodeScanData _arg010 = (ScpVCodeScanData) data.readTypedObject(ScpVCodeScanData.CREATOR);
                    data.enforceNoDataAvail();
                    scpReportVCodeScan(_arg010);
                    reply.writeNoException();
                    return true;
                case 11:
                    int _arg011 = data.readInt();
                    int _arg16 = data.readInt();
                    int _arg26 = data.readInt();
                    int _arg34 = data.readInt();
                    int _arg4 = data.readInt();
                    int _arg5 = data.readInt();
                    data.enforceNoDataAvail();
                    scpRequestUpdate(_arg011, _arg16, _arg26, _arg34, _arg4, _arg5);
                    reply.writeNoException();
                    return true;
                case 12:
                    long _arg012 = data.readLong();
                    int _arg17 = data.readInt();
                    int _arg27 = data.readInt();
                    int _arg35 = data.readInt();
                    int _arg42 = data.readInt();
                    data.enforceNoDataAvail();
                    scpRerpotVCodeTrigger(_arg012, _arg17, _arg27, _arg35, _arg42);
                    reply.writeNoException();
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements IVgnssCallback {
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

            @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
            public void dramReady(int ready) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(ready);
                    boolean _status = this.mRemote.transact(1, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method dramReady is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
            public void geofencePolygonCb(int id, int state, double lat, double lon) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(id);
                    _data.writeInt(state);
                    _data.writeDouble(lat);
                    _data.writeDouble(lon);
                    boolean _status = this.mRemote.transact(2, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method geofencePolygonCb is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
            public void geofenceRoundCb(int id, int state, double lat, double lon) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(id);
                    _data.writeInt(state);
                    _data.writeDouble(lat);
                    _data.writeDouble(lon);
                    boolean _status = this.mRemote.transact(3, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method geofenceRoundCb is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
            public void geofenceWifiCb(CallbackWifiList callback_list) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeTypedObject(callback_list, 0);
                    boolean _status = this.mRemote.transact(4, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method geofenceWifiCb is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
            public void reportScpLocation(int age, int type, double lat, double lon) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(age);
                    _data.writeInt(type);
                    _data.writeDouble(lat);
                    _data.writeDouble(lon);
                    boolean _status = this.mRemote.transact(5, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method reportScpLocation is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
            public void reportScpResetStatus(int state) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(state);
                    boolean _status = this.mRemote.transact(6, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method reportScpResetStatus is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
            public void scpLocFailRequestUpdate(int fail_request_reason) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(fail_request_reason);
                    boolean _status = this.mRemote.transact(7, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method scpLocFailRequestUpdate is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
            public void scpReportVCodeDram(long timestamp, int op, int write_status) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeLong(timestamp);
                    _data.writeInt(op);
                    _data.writeInt(write_status);
                    boolean _status = this.mRemote.transact(8, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method scpReportVCodeDram is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
            public void scpReportVCodeException(long timestamp, int ext_type, int ext_cause) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeLong(timestamp);
                    _data.writeInt(ext_type);
                    _data.writeInt(ext_cause);
                    boolean _status = this.mRemote.transact(9, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method scpReportVCodeException is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
            public void scpReportVCodeScan(ScpVCodeScanData scan_data) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeTypedObject(scan_data, 0);
                    boolean _status = this.mRemote.transact(10, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method scpReportVCodeScan is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
            public void scpRequestUpdate(int row, int col, int zoom, int row2, int col2, int zoom2) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(row);
                    _data.writeInt(col);
                    _data.writeInt(zoom);
                    _data.writeInt(row2);
                    _data.writeInt(col2);
                    _data.writeInt(zoom2);
                    boolean _status = this.mRemote.transact(11, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method scpRequestUpdate is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
            public void scpRerpotVCodeTrigger(long timestamp, int fence_type, int trigger_type, int loc_source, int wifi_source) throws RemoteException {
                Parcel _data = Parcel.obtain(asBinder());
                Parcel _reply = Parcel.obtain();
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeLong(timestamp);
                    _data.writeInt(fence_type);
                    _data.writeInt(trigger_type);
                    _data.writeInt(loc_source);
                    _data.writeInt(wifi_source);
                    boolean _status = this.mRemote.transact(12, _data, _reply, 0);
                    if (!_status) {
                        throw new RemoteException("Method scpRerpotVCodeTrigger is unimplemented.");
                    }
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }
            }

            @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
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

            @Override // vendor.vivo.hardware.vgnss.IVgnssCallback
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

    public static class CallbackWifiList implements Parcelable {
        public static final Parcelable.Creator<CallbackWifiList> CREATOR = new Parcelable.Creator<CallbackWifiList>() { // from class: vendor.vivo.hardware.vgnss.IVgnssCallback.CallbackWifiList.1
            @Override // android.os.Parcelable.Creator
            public CallbackWifiList createFromParcel(Parcel _aidl_source) {
                CallbackWifiList _aidl_out = new CallbackWifiList();
                _aidl_out.readFromParcel(_aidl_source);
                return _aidl_out;
            }

            @Override // android.os.Parcelable.Creator
            public CallbackWifiList[] newArray(int _aidl_size) {
                return new CallbackWifiList[_aidl_size];
            }
        };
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

    public static class ScpVCodeScanData implements Parcelable {
        public static final Parcelable.Creator<ScpVCodeScanData> CREATOR = new Parcelable.Creator<ScpVCodeScanData>() { // from class: vendor.vivo.hardware.vgnss.IVgnssCallback.ScpVCodeScanData.1
            @Override // android.os.Parcelable.Creator
            public ScpVCodeScanData createFromParcel(Parcel _aidl_source) {
                ScpVCodeScanData _aidl_out = new ScpVCodeScanData();
                _aidl_out.readFromParcel(_aidl_source);
                return _aidl_out;
            }

            @Override // android.os.Parcelable.Creator
            public ScpVCodeScanData[] newArray(int _aidl_size) {
                return new ScpVCodeScanData[_aidl_size];
            }
        };
        public int[] pos_cnt_per_hour;
        public int[] pos_suc_cnt_per_hour;
        public int[] scan_cnt_per_hour;
        public int scan_reuse_cnt = 0;
        public int scan_time_total = 0;
        public int scan_result_total = 0;
        public int scan_result_max = 0;
        public int gps_pos_resue_cnt = 0;
        public int wifi_pos_reuse_cnt = 0;
        public int static_time_total = 0;
        public int move_time_total = 0;
        public int static_cnt = 0;
        public int static_time_max = 0;
        public int power_save_mode_cnt = 0;
        public int power_save_mode_time = 0;

        public final int getStability() {
            return 1;
        }

        @Override // android.os.Parcelable
        public final void writeToParcel(Parcel _aidl_parcel, int _aidl_flag) {
            int _aidl_start_pos = _aidl_parcel.dataPosition();
            _aidl_parcel.writeInt(0);
            _aidl_parcel.writeFixedArray(this.scan_cnt_per_hour, _aidl_flag, 24);
            _aidl_parcel.writeInt(this.scan_reuse_cnt);
            _aidl_parcel.writeInt(this.scan_time_total);
            _aidl_parcel.writeInt(this.scan_result_total);
            _aidl_parcel.writeInt(this.scan_result_max);
            _aidl_parcel.writeFixedArray(this.pos_cnt_per_hour, _aidl_flag, 24);
            _aidl_parcel.writeFixedArray(this.pos_suc_cnt_per_hour, _aidl_flag, 24);
            _aidl_parcel.writeInt(this.gps_pos_resue_cnt);
            _aidl_parcel.writeInt(this.wifi_pos_reuse_cnt);
            _aidl_parcel.writeInt(this.static_time_total);
            _aidl_parcel.writeInt(this.move_time_total);
            _aidl_parcel.writeInt(this.static_cnt);
            _aidl_parcel.writeInt(this.static_time_max);
            _aidl_parcel.writeInt(this.power_save_mode_cnt);
            _aidl_parcel.writeInt(this.power_save_mode_time);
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
                this.scan_cnt_per_hour = (int[]) _aidl_parcel.createFixedArray(int[].class, 24);
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.scan_reuse_cnt = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.scan_time_total = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.scan_result_total = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.scan_result_max = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.pos_cnt_per_hour = (int[]) _aidl_parcel.createFixedArray(int[].class, 24);
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.pos_suc_cnt_per_hour = (int[]) _aidl_parcel.createFixedArray(int[].class, 24);
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.gps_pos_resue_cnt = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.wifi_pos_reuse_cnt = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.static_time_total = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.move_time_total = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.static_cnt = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.static_time_max = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                    return;
                }
                this.power_save_mode_cnt = _aidl_parcel.readInt();
                if (_aidl_parcel.dataPosition() - _aidl_start_pos >= _aidl_parcelable_size) {
                    if (_aidl_start_pos > Integer.MAX_VALUE - _aidl_parcelable_size) {
                        throw new BadParcelableException("Overflow in the size of parcelable");
                    }
                    _aidl_parcel.setDataPosition(_aidl_start_pos + _aidl_parcelable_size);
                } else {
                    this.power_save_mode_time = _aidl_parcel.readInt();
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
