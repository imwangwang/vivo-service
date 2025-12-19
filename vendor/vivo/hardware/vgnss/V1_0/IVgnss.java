package vendor.vivo.hardware.vgnss.V1_0;

import android.os.HidlSupport;
import android.os.HwBinder;
import android.os.HwBlob;
import android.os.HwParcel;
import android.os.IHwBinder;
import android.os.IHwInterface;
import android.os.NativeHandle;
import android.os.RemoteException;
import com.android.server.wm.VivoMultiWindowConfig;
import com.android.vivoservices.x.android.hidl.base.V1_0.DebugInfo;
import com.android.vivoservices.x.android.hidl.base.V1_0.IBase;
import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Objects;
import vendor.vivoservices.x.com.google.common.base.Ascii;
import vendor.vivoservices.x.com.google.common.primitives.UnsignedBytes;

/* loaded from: classes.dex */
public interface IVgnss extends IBase {
    public static final String kInterfaceName = "vendor.vivo.hardware.vgnss@1.0::IVgnss";

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    IHwBinder asBinder();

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

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    void debug(NativeHandle nativeHandle, ArrayList<String> arrayList) throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    DebugInfo getDebugInfo() throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    ArrayList<byte[]> getHashChain() throws RemoteException;

    int get_garage_process(VendorGarageUtil vendorGarageUtil) throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    ArrayList<String> interfaceChain() throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    String interfaceDescriptor() throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    boolean linkToDeath(IHwBinder.DeathRecipient deathRecipient, long j) throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    void notifySyspropsChanged() throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    void ping() throws RemoteException;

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

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    void setHALInstrumentation() throws RemoteException;

    void setInitialEncryptLocation(double d, double d2) throws RemoteException;

    void setLoopLopEnable(int i) throws RemoteException;

    void setReportLocEnable(int i) throws RemoteException;

    void setScanEnableStatus(int i) throws RemoteException;

    int setSuplProfile(String str, String str2, String str3, String str4) throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    boolean unlinkToDeath(IHwBinder.DeathRecipient deathRecipient) throws RemoteException;

    void updateDramFinish() throws RemoteException;

    static IVgnss asInterface(IHwBinder binder) {
        if (binder == null) {
            return null;
        }
        IHwInterface iface = binder.queryLocalInterface(kInterfaceName);
        if (iface != null && (iface instanceof IVgnss)) {
            return (IVgnss) iface;
        }
        IVgnss proxy = new Proxy(binder);
        try {
            Iterator<String> it = proxy.interfaceChain().iterator();
            while (it.hasNext()) {
                String descriptor = it.next();
                if (descriptor.equals(kInterfaceName)) {
                    return proxy;
                }
            }
        } catch (RemoteException e) {
        }
        return null;
    }

    static IVgnss castFrom(IHwInterface iface) {
        if (iface == null) {
            return null;
        }
        return asInterface(iface.asBinder());
    }

    static IVgnss getService(String serviceName, boolean retry) throws RemoteException {
        return asInterface(HwBinder.getService(kInterfaceName, serviceName, retry));
    }

    static IVgnss getService(boolean retry) throws RemoteException {
        return getService(VivoMultiWindowConfig.KEY_DEFAULT, retry);
    }

    @Deprecated
    static IVgnss getService(String serviceName) throws RemoteException {
        return asInterface(HwBinder.getService(kInterfaceName, serviceName));
    }

    @Deprecated
    static IVgnss getService() throws RemoteException {
        return getService(VivoMultiWindowConfig.KEY_DEFAULT);
    }

    public static final class GeofencePoint {
        public int id = 0;
        public double lat = 0.0d;
        public double lng = 0.0d;
        public float radius = 0.0f;

        public final boolean equals(Object otherObject) {
            if (this == otherObject) {
                return true;
            }
            if (otherObject == null || otherObject.getClass() != GeofencePoint.class) {
                return false;
            }
            GeofencePoint other = (GeofencePoint) otherObject;
            if (this.id == other.id && this.lat == other.lat && this.lng == other.lng && this.radius == other.radius) {
                return true;
            }
            return false;
        }

        public final int hashCode() {
            return Objects.hash(Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.id))), Integer.valueOf(HidlSupport.deepHashCode(Double.valueOf(this.lat))), Integer.valueOf(HidlSupport.deepHashCode(Double.valueOf(this.lng))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.radius))));
        }

        public final String toString() {
            return "{.id = " + this.id + ", .lat = " + this.lat + ", .lng = " + this.lng + ", .radius = " + this.radius + "}";
        }

        public final void readFromParcel(HwParcel parcel) {
            HwBlob blob = parcel.readBuffer(32L);
            readEmbeddedFromParcel(parcel, blob, 0L);
        }

        public static final ArrayList<GeofencePoint> readVectorFromParcel(HwParcel parcel) {
            ArrayList<GeofencePoint> _hidl_vec = new ArrayList<>();
            HwBlob _hidl_blob = parcel.readBuffer(16L);
            int _hidl_vec_size = _hidl_blob.getInt32(8L);
            HwBlob childBlob = parcel.readEmbeddedBuffer(_hidl_vec_size * 32, _hidl_blob.handle(), 0L, true);
            _hidl_vec.clear();
            for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                GeofencePoint _hidl_vec_element = new GeofencePoint();
                _hidl_vec_element.readEmbeddedFromParcel(parcel, childBlob, _hidl_index_0 * 32);
                _hidl_vec.add(_hidl_vec_element);
            }
            return _hidl_vec;
        }

        public final void readEmbeddedFromParcel(HwParcel parcel, HwBlob _hidl_blob, long _hidl_offset) {
            this.id = _hidl_blob.getInt32(0 + _hidl_offset);
            this.lat = _hidl_blob.getDouble(8 + _hidl_offset);
            this.lng = _hidl_blob.getDouble(16 + _hidl_offset);
            this.radius = _hidl_blob.getFloat(24 + _hidl_offset);
        }

        public final void writeToParcel(HwParcel parcel) {
            HwBlob _hidl_blob = new HwBlob(32);
            writeEmbeddedToBlob(_hidl_blob, 0L);
            parcel.writeBuffer(_hidl_blob);
        }

        public static final void writeVectorToParcel(HwParcel parcel, ArrayList<GeofencePoint> _hidl_vec) {
            HwBlob _hidl_blob = new HwBlob(16);
            int _hidl_vec_size = _hidl_vec.size();
            _hidl_blob.putInt32(8L, _hidl_vec_size);
            _hidl_blob.putBool(12L, false);
            HwBlob childBlob = new HwBlob(_hidl_vec_size * 32);
            for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                _hidl_vec.get(_hidl_index_0).writeEmbeddedToBlob(childBlob, _hidl_index_0 * 32);
            }
            _hidl_blob.putBlob(0L, childBlob);
            parcel.writeBuffer(_hidl_blob);
        }

        public final void writeEmbeddedToBlob(HwBlob _hidl_blob, long _hidl_offset) {
            _hidl_blob.putInt32(0 + _hidl_offset, this.id);
            _hidl_blob.putDouble(8 + _hidl_offset, this.lat);
            _hidl_blob.putDouble(16 + _hidl_offset, this.lng);
            _hidl_blob.putFloat(24 + _hidl_offset, this.radius);
        }
    }

    public static final class GeofencePolygon {
        public int id = 0;
        public int pointCount = 0;
        public GeofencePoint[] pointLists = new GeofencePoint[50];

        public final boolean equals(Object otherObject) {
            if (this == otherObject) {
                return true;
            }
            if (otherObject == null || otherObject.getClass() != GeofencePolygon.class) {
                return false;
            }
            GeofencePolygon other = (GeofencePolygon) otherObject;
            if (this.id == other.id && this.pointCount == other.pointCount && HidlSupport.deepEquals(this.pointLists, other.pointLists)) {
                return true;
            }
            return false;
        }

        public final int hashCode() {
            return Objects.hash(Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.id))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.pointCount))), Integer.valueOf(HidlSupport.deepHashCode(this.pointLists)));
        }

        public final String toString() {
            return "{.id = " + this.id + ", .pointCount = " + this.pointCount + ", .pointLists = " + Arrays.toString(this.pointLists) + "}";
        }

        public final void readFromParcel(HwParcel parcel) {
            HwBlob blob = parcel.readBuffer(1608L);
            readEmbeddedFromParcel(parcel, blob, 0L);
        }

        public static final ArrayList<GeofencePolygon> readVectorFromParcel(HwParcel parcel) {
            ArrayList<GeofencePolygon> _hidl_vec = new ArrayList<>();
            HwBlob _hidl_blob = parcel.readBuffer(16L);
            int _hidl_vec_size = _hidl_blob.getInt32(8L);
            HwBlob childBlob = parcel.readEmbeddedBuffer(_hidl_vec_size * 1608, _hidl_blob.handle(), 0L, true);
            _hidl_vec.clear();
            for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                GeofencePolygon _hidl_vec_element = new GeofencePolygon();
                _hidl_vec_element.readEmbeddedFromParcel(parcel, childBlob, _hidl_index_0 * 1608);
                _hidl_vec.add(_hidl_vec_element);
            }
            return _hidl_vec;
        }

        public final void readEmbeddedFromParcel(HwParcel parcel, HwBlob _hidl_blob, long _hidl_offset) {
            this.id = _hidl_blob.getInt32(0 + _hidl_offset);
            this.pointCount = _hidl_blob.getInt32(4 + _hidl_offset);
            long _hidl_array_offset_0 = 8 + _hidl_offset;
            for (int _hidl_index_0_0 = 0; _hidl_index_0_0 < 50; _hidl_index_0_0++) {
                this.pointLists[_hidl_index_0_0] = new GeofencePoint();
                this.pointLists[_hidl_index_0_0].readEmbeddedFromParcel(parcel, _hidl_blob, _hidl_array_offset_0);
                _hidl_array_offset_0 += 32;
            }
        }

        public final void writeToParcel(HwParcel parcel) {
            HwBlob _hidl_blob = new HwBlob(1608);
            writeEmbeddedToBlob(_hidl_blob, 0L);
            parcel.writeBuffer(_hidl_blob);
        }

        public static final void writeVectorToParcel(HwParcel parcel, ArrayList<GeofencePolygon> _hidl_vec) {
            HwBlob _hidl_blob = new HwBlob(16);
            int _hidl_vec_size = _hidl_vec.size();
            _hidl_blob.putInt32(8L, _hidl_vec_size);
            _hidl_blob.putBool(12L, false);
            HwBlob childBlob = new HwBlob(_hidl_vec_size * 1608);
            for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                _hidl_vec.get(_hidl_index_0).writeEmbeddedToBlob(childBlob, _hidl_index_0 * 1608);
            }
            _hidl_blob.putBlob(0L, childBlob);
            parcel.writeBuffer(_hidl_blob);
        }

        public final void writeEmbeddedToBlob(HwBlob _hidl_blob, long _hidl_offset) {
            _hidl_blob.putInt32(0 + _hidl_offset, this.id);
            _hidl_blob.putInt32(4 + _hidl_offset, this.pointCount);
            long _hidl_array_offset_0 = 8 + _hidl_offset;
            for (int _hidl_index_0_0 = 0; _hidl_index_0_0 < 50; _hidl_index_0_0++) {
                this.pointLists[_hidl_index_0_0].writeEmbeddedToBlob(_hidl_blob, _hidl_array_offset_0);
                _hidl_array_offset_0 += 32;
            }
        }
    }

    public static final class GeofenceWifiList {
        public int id = 0;
        public int count = 0;
        public int[] level = new int[64];
        public int[][] wifiLists = (int[][]) Array.newInstance((Class<?>) Integer.TYPE, 64, 6);

        public final boolean equals(Object otherObject) {
            if (this == otherObject) {
                return true;
            }
            if (otherObject == null || otherObject.getClass() != GeofenceWifiList.class) {
                return false;
            }
            GeofenceWifiList other = (GeofenceWifiList) otherObject;
            if (this.id == other.id && this.count == other.count && HidlSupport.deepEquals(this.level, other.level) && HidlSupport.deepEquals(this.wifiLists, other.wifiLists)) {
                return true;
            }
            return false;
        }

        public final int hashCode() {
            return Objects.hash(Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.id))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.count))), Integer.valueOf(HidlSupport.deepHashCode(this.level)), Integer.valueOf(HidlSupport.deepHashCode(this.wifiLists)));
        }

        public final String toString() {
            return "{.id = " + this.id + ", .count = " + this.count + ", .level = " + Arrays.toString(this.level) + ", .wifiLists = " + Arrays.deepToString(this.wifiLists) + "}";
        }

        public final void readFromParcel(HwParcel parcel) {
            HwBlob blob = parcel.readBuffer(1800L);
            readEmbeddedFromParcel(parcel, blob, 0L);
        }

        public static final ArrayList<GeofenceWifiList> readVectorFromParcel(HwParcel parcel) {
            ArrayList<GeofenceWifiList> _hidl_vec = new ArrayList<>();
            HwBlob _hidl_blob = parcel.readBuffer(16L);
            int _hidl_vec_size = _hidl_blob.getInt32(8L);
            HwBlob childBlob = parcel.readEmbeddedBuffer(_hidl_vec_size * 1800, _hidl_blob.handle(), 0L, true);
            _hidl_vec.clear();
            for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                GeofenceWifiList _hidl_vec_element = new GeofenceWifiList();
                _hidl_vec_element.readEmbeddedFromParcel(parcel, childBlob, _hidl_index_0 * 1800);
                _hidl_vec.add(_hidl_vec_element);
            }
            return _hidl_vec;
        }

        public final void readEmbeddedFromParcel(HwParcel parcel, HwBlob _hidl_blob, long _hidl_offset) {
            this.id = _hidl_blob.getInt32(0 + _hidl_offset);
            this.count = _hidl_blob.getInt32(4 + _hidl_offset);
            long _hidl_array_offset_0 = 8 + _hidl_offset;
            _hidl_blob.copyToInt32Array(_hidl_array_offset_0, this.level, 64);
            long _hidl_array_offset_02 = 264 + _hidl_offset;
            for (int _hidl_index_0_0 = 0; _hidl_index_0_0 < 64; _hidl_index_0_0++) {
                _hidl_blob.copyToInt32Array(_hidl_array_offset_02, this.wifiLists[_hidl_index_0_0], 6);
                _hidl_array_offset_02 += 24;
            }
        }

        public final void writeToParcel(HwParcel parcel) {
            HwBlob _hidl_blob = new HwBlob(1800);
            writeEmbeddedToBlob(_hidl_blob, 0L);
            parcel.writeBuffer(_hidl_blob);
        }

        public static final void writeVectorToParcel(HwParcel parcel, ArrayList<GeofenceWifiList> _hidl_vec) {
            HwBlob _hidl_blob = new HwBlob(16);
            int _hidl_vec_size = _hidl_vec.size();
            _hidl_blob.putInt32(8L, _hidl_vec_size);
            _hidl_blob.putBool(12L, false);
            HwBlob childBlob = new HwBlob(_hidl_vec_size * 1800);
            for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                _hidl_vec.get(_hidl_index_0).writeEmbeddedToBlob(childBlob, _hidl_index_0 * 1800);
            }
            _hidl_blob.putBlob(0L, childBlob);
            parcel.writeBuffer(_hidl_blob);
        }

        public final void writeEmbeddedToBlob(HwBlob _hidl_blob, long _hidl_offset) {
            _hidl_blob.putInt32(0 + _hidl_offset, this.id);
            _hidl_blob.putInt32(4 + _hidl_offset, this.count);
            long _hidl_array_offset_0 = 8 + _hidl_offset;
            int[] _hidl_array_item_0 = this.level;
            if (_hidl_array_item_0 == null || _hidl_array_item_0.length != 64) {
                throw new IllegalArgumentException("Array element is not of the expected length");
            }
            _hidl_blob.putInt32Array(_hidl_array_offset_0, _hidl_array_item_0);
            long _hidl_array_offset_02 = 264 + _hidl_offset;
            for (int _hidl_index_0_0 = 0; _hidl_index_0_0 < 64; _hidl_index_0_0++) {
                int[] _hidl_array_item_02 = this.wifiLists[_hidl_index_0_0];
                if (_hidl_array_item_02 == null || _hidl_array_item_02.length != 6) {
                    throw new IllegalArgumentException("Array element is not of the expected length");
                }
                _hidl_blob.putInt32Array(_hidl_array_offset_02, _hidl_array_item_02);
                _hidl_array_offset_02 += 24;
            }
        }
    }

    public static final class ApScanWifiResult {
        public int count = 0;
        public int[][] bssid = (int[][]) Array.newInstance((Class<?>) Integer.TYPE, 64, 6);
        public int[] rssi = new int[64];
        public int[] age = new int[64];

        public final boolean equals(Object otherObject) {
            if (this == otherObject) {
                return true;
            }
            if (otherObject == null || otherObject.getClass() != ApScanWifiResult.class) {
                return false;
            }
            ApScanWifiResult other = (ApScanWifiResult) otherObject;
            if (this.count == other.count && HidlSupport.deepEquals(this.bssid, other.bssid) && HidlSupport.deepEquals(this.rssi, other.rssi) && HidlSupport.deepEquals(this.age, other.age)) {
                return true;
            }
            return false;
        }

        public final int hashCode() {
            return Objects.hash(Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.count))), Integer.valueOf(HidlSupport.deepHashCode(this.bssid)), Integer.valueOf(HidlSupport.deepHashCode(this.rssi)), Integer.valueOf(HidlSupport.deepHashCode(this.age)));
        }

        public final String toString() {
            return "{.count = " + this.count + ", .bssid = " + Arrays.deepToString(this.bssid) + ", .rssi = " + Arrays.toString(this.rssi) + ", .age = " + Arrays.toString(this.age) + "}";
        }

        public final void readFromParcel(HwParcel parcel) {
            HwBlob blob = parcel.readBuffer(2052L);
            readEmbeddedFromParcel(parcel, blob, 0L);
        }

        public static final ArrayList<ApScanWifiResult> readVectorFromParcel(HwParcel parcel) {
            ArrayList<ApScanWifiResult> _hidl_vec = new ArrayList<>();
            HwBlob _hidl_blob = parcel.readBuffer(16L);
            int _hidl_vec_size = _hidl_blob.getInt32(8L);
            HwBlob childBlob = parcel.readEmbeddedBuffer(_hidl_vec_size * 2052, _hidl_blob.handle(), 0L, true);
            _hidl_vec.clear();
            for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                ApScanWifiResult _hidl_vec_element = new ApScanWifiResult();
                _hidl_vec_element.readEmbeddedFromParcel(parcel, childBlob, _hidl_index_0 * 2052);
                _hidl_vec.add(_hidl_vec_element);
            }
            return _hidl_vec;
        }

        public final void readEmbeddedFromParcel(HwParcel parcel, HwBlob _hidl_blob, long _hidl_offset) {
            this.count = _hidl_blob.getInt32(0 + _hidl_offset);
            long _hidl_array_offset_0 = 4 + _hidl_offset;
            for (int _hidl_index_0_0 = 0; _hidl_index_0_0 < 64; _hidl_index_0_0++) {
                _hidl_blob.copyToInt32Array(_hidl_array_offset_0, this.bssid[_hidl_index_0_0], 6);
                _hidl_array_offset_0 += 24;
            }
            long _hidl_array_offset_02 = 1540 + _hidl_offset;
            _hidl_blob.copyToInt32Array(_hidl_array_offset_02, this.rssi, 64);
            long _hidl_array_offset_03 = 1796 + _hidl_offset;
            _hidl_blob.copyToInt32Array(_hidl_array_offset_03, this.age, 64);
        }

        public final void writeToParcel(HwParcel parcel) {
            HwBlob _hidl_blob = new HwBlob(2052);
            writeEmbeddedToBlob(_hidl_blob, 0L);
            parcel.writeBuffer(_hidl_blob);
        }

        public static final void writeVectorToParcel(HwParcel parcel, ArrayList<ApScanWifiResult> _hidl_vec) {
            HwBlob _hidl_blob = new HwBlob(16);
            int _hidl_vec_size = _hidl_vec.size();
            _hidl_blob.putInt32(8L, _hidl_vec_size);
            _hidl_blob.putBool(12L, false);
            HwBlob childBlob = new HwBlob(_hidl_vec_size * 2052);
            for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                _hidl_vec.get(_hidl_index_0).writeEmbeddedToBlob(childBlob, _hidl_index_0 * 2052);
            }
            _hidl_blob.putBlob(0L, childBlob);
            parcel.writeBuffer(_hidl_blob);
        }

        public final void writeEmbeddedToBlob(HwBlob _hidl_blob, long _hidl_offset) {
            _hidl_blob.putInt32(0 + _hidl_offset, this.count);
            long _hidl_array_offset_0 = 4 + _hidl_offset;
            for (int _hidl_index_0_0 = 0; _hidl_index_0_0 < 64; _hidl_index_0_0++) {
                int[] _hidl_array_item_0 = this.bssid[_hidl_index_0_0];
                if (_hidl_array_item_0 == null || _hidl_array_item_0.length != 6) {
                    throw new IllegalArgumentException("Array element is not of the expected length");
                }
                _hidl_blob.putInt32Array(_hidl_array_offset_0, _hidl_array_item_0);
                _hidl_array_offset_0 += 24;
            }
            long _hidl_array_offset_02 = 1540 + _hidl_offset;
            int[] _hidl_array_item_02 = this.rssi;
            if (_hidl_array_item_02 == null || _hidl_array_item_02.length != 64) {
                throw new IllegalArgumentException("Array element is not of the expected length");
            }
            _hidl_blob.putInt32Array(_hidl_array_offset_02, _hidl_array_item_02);
            long _hidl_array_offset_03 = 1796 + _hidl_offset;
            int[] _hidl_array_item_03 = this.age;
            if (_hidl_array_item_03 == null || _hidl_array_item_03.length != 64) {
                throw new IllegalArgumentException("Array element is not of the expected length");
            }
            _hidl_blob.putInt32Array(_hidl_array_offset_03, _hidl_array_item_03);
        }
    }

    public static final class VendorGarageUtil {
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
        public String mLastGNSSLocation = new String();
        public String mNewNetLocation = new String();
        public boolean mCn0AvgEnough = false;
        public boolean mIsLowCn0 = false;
        public int mCn0AvgCount = 0;
        public long mIsNotLowCn0StopTime = 0;
        public double[] mCn0Avg = new double[10];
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
        public String mBluetoothMac = new String();
        public boolean mStepDetected = false;
        public long mStepDetectedTime = 0;
        public int mStepDetectArrayListSize = 0;

        public final boolean equals(Object otherObject) {
            if (this == otherObject) {
                return true;
            }
            if (otherObject == null || otherObject.getClass() != VendorGarageUtil.class) {
                return false;
            }
            VendorGarageUtil other = (VendorGarageUtil) otherObject;
            if (this.valid == other.valid && this.mIsSensorRegistered == other.mIsSensorRegistered && this.mCurrentTime == other.mCurrentTime && this.mInGarage == other.mInGarage && this.mInGarageTime == other.mInGarageTime && this.mIsMapRequested == other.mIsMapRequested && this.mGNSSIsLow == other.mGNSSIsLow && this.mMapRequestedTime == other.mMapRequestedTime && this.mLastGNSSLocationTime == other.mLastGNSSLocationTime && this.mNewNetLocationTime == other.mNewNetLocationTime && HidlSupport.deepEquals(this.mLastGNSSLocation, other.mLastGNSSLocation) && HidlSupport.deepEquals(this.mNewNetLocation, other.mNewNetLocation) && this.mCn0AvgEnough == other.mCn0AvgEnough && this.mIsLowCn0 == other.mIsLowCn0 && this.mCn0AvgCount == other.mCn0AvgCount && this.mIsNotLowCn0StopTime == other.mIsNotLowCn0StopTime && HidlSupport.deepEquals(this.mCn0Avg, other.mCn0Avg) && this.newScanCount == other.newScanCount && this.scanCountForNew == other.scanCountForNew && this.scanCountForOld == other.scanCountForOld && this.startNewScan == other.startNewScan && this.wifiScanIsSame == other.wifiScanIsSame && this.startOldScan == other.startOldScan && this.wifiOldScanStart == other.wifiOldScanStart && this.wifiNewScanStart == other.wifiNewScanStart && this.wifiSavedEnough == other.wifiSavedEnough && this.mBluetoothConnected == other.mBluetoothConnected && this.mBluetoothConnectedTime == other.mBluetoothConnectedTime && this.mBluetoothType == other.mBluetoothType && HidlSupport.deepEquals(this.mBluetoothMac, other.mBluetoothMac) && this.mStepDetected == other.mStepDetected && this.mStepDetectedTime == other.mStepDetectedTime && this.mStepDetectArrayListSize == other.mStepDetectArrayListSize) {
                return true;
            }
            return false;
        }

        public final int hashCode() {
            return Objects.hash(Integer.valueOf(HidlSupport.deepHashCode(Boolean.valueOf(this.valid))), Integer.valueOf(HidlSupport.deepHashCode(Boolean.valueOf(this.mIsSensorRegistered))), Integer.valueOf(HidlSupport.deepHashCode(Long.valueOf(this.mCurrentTime))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.mInGarage))), Integer.valueOf(HidlSupport.deepHashCode(Long.valueOf(this.mInGarageTime))), Integer.valueOf(HidlSupport.deepHashCode(Boolean.valueOf(this.mIsMapRequested))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.mGNSSIsLow))), Integer.valueOf(HidlSupport.deepHashCode(Long.valueOf(this.mMapRequestedTime))), Integer.valueOf(HidlSupport.deepHashCode(Long.valueOf(this.mLastGNSSLocationTime))), Integer.valueOf(HidlSupport.deepHashCode(Long.valueOf(this.mNewNetLocationTime))), Integer.valueOf(HidlSupport.deepHashCode(this.mLastGNSSLocation)), Integer.valueOf(HidlSupport.deepHashCode(this.mNewNetLocation)), Integer.valueOf(HidlSupport.deepHashCode(Boolean.valueOf(this.mCn0AvgEnough))), Integer.valueOf(HidlSupport.deepHashCode(Boolean.valueOf(this.mIsLowCn0))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.mCn0AvgCount))), Integer.valueOf(HidlSupport.deepHashCode(Long.valueOf(this.mIsNotLowCn0StopTime))), Integer.valueOf(HidlSupport.deepHashCode(this.mCn0Avg)), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.newScanCount))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.scanCountForNew))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.scanCountForOld))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.startNewScan))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.wifiScanIsSame))), Integer.valueOf(HidlSupport.deepHashCode(Boolean.valueOf(this.startOldScan))), Integer.valueOf(HidlSupport.deepHashCode(Boolean.valueOf(this.wifiOldScanStart))), Integer.valueOf(HidlSupport.deepHashCode(Boolean.valueOf(this.wifiNewScanStart))), Integer.valueOf(HidlSupport.deepHashCode(Boolean.valueOf(this.wifiSavedEnough))), Integer.valueOf(HidlSupport.deepHashCode(Boolean.valueOf(this.mBluetoothConnected))), Integer.valueOf(HidlSupport.deepHashCode(Long.valueOf(this.mBluetoothConnectedTime))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.mBluetoothType))), Integer.valueOf(HidlSupport.deepHashCode(this.mBluetoothMac)), Integer.valueOf(HidlSupport.deepHashCode(Boolean.valueOf(this.mStepDetected))), Integer.valueOf(HidlSupport.deepHashCode(Long.valueOf(this.mStepDetectedTime))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.mStepDetectArrayListSize))));
        }

        public final String toString() {
            return "{.valid = " + this.valid + ", .mIsSensorRegistered = " + this.mIsSensorRegistered + ", .mCurrentTime = " + this.mCurrentTime + ", .mInGarage = " + this.mInGarage + ", .mInGarageTime = " + this.mInGarageTime + ", .mIsMapRequested = " + this.mIsMapRequested + ", .mGNSSIsLow = " + this.mGNSSIsLow + ", .mMapRequestedTime = " + this.mMapRequestedTime + ", .mLastGNSSLocationTime = " + this.mLastGNSSLocationTime + ", .mNewNetLocationTime = " + this.mNewNetLocationTime + ", .mLastGNSSLocation = " + this.mLastGNSSLocation + ", .mNewNetLocation = " + this.mNewNetLocation + ", .mCn0AvgEnough = " + this.mCn0AvgEnough + ", .mIsLowCn0 = " + this.mIsLowCn0 + ", .mCn0AvgCount = " + this.mCn0AvgCount + ", .mIsNotLowCn0StopTime = " + this.mIsNotLowCn0StopTime + ", .mCn0Avg = " + Arrays.toString(this.mCn0Avg) + ", .newScanCount = " + this.newScanCount + ", .scanCountForNew = " + this.scanCountForNew + ", .scanCountForOld = " + this.scanCountForOld + ", .startNewScan = " + this.startNewScan + ", .wifiScanIsSame = " + this.wifiScanIsSame + ", .startOldScan = " + this.startOldScan + ", .wifiOldScanStart = " + this.wifiOldScanStart + ", .wifiNewScanStart = " + this.wifiNewScanStart + ", .wifiSavedEnough = " + this.wifiSavedEnough + ", .mBluetoothConnected = " + this.mBluetoothConnected + ", .mBluetoothConnectedTime = " + this.mBluetoothConnectedTime + ", .mBluetoothType = " + this.mBluetoothType + ", .mBluetoothMac = " + this.mBluetoothMac + ", .mStepDetected = " + this.mStepDetected + ", .mStepDetectedTime = " + this.mStepDetectedTime + ", .mStepDetectArrayListSize = " + this.mStepDetectArrayListSize + "}";
        }

        public final void readFromParcel(HwParcel parcel) {
            HwBlob blob = parcel.readBuffer(280L);
            readEmbeddedFromParcel(parcel, blob, 0L);
        }

        public static final ArrayList<VendorGarageUtil> readVectorFromParcel(HwParcel parcel) {
            ArrayList<VendorGarageUtil> _hidl_vec = new ArrayList<>();
            HwBlob _hidl_blob = parcel.readBuffer(16L);
            int _hidl_vec_size = _hidl_blob.getInt32(8L);
            HwBlob childBlob = parcel.readEmbeddedBuffer(_hidl_vec_size * 280, _hidl_blob.handle(), 0L, true);
            _hidl_vec.clear();
            for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                VendorGarageUtil _hidl_vec_element = new VendorGarageUtil();
                _hidl_vec_element.readEmbeddedFromParcel(parcel, childBlob, _hidl_index_0 * 280);
                _hidl_vec.add(_hidl_vec_element);
            }
            return _hidl_vec;
        }

        public final void readEmbeddedFromParcel(HwParcel parcel, HwBlob _hidl_blob, long _hidl_offset) {
            this.valid = _hidl_blob.getBool(_hidl_offset + 0);
            this.mIsSensorRegistered = _hidl_blob.getBool(_hidl_offset + 1);
            this.mCurrentTime = _hidl_blob.getInt64(_hidl_offset + 8);
            this.mInGarage = _hidl_blob.getInt32(_hidl_offset + 16);
            this.mInGarageTime = _hidl_blob.getInt64(_hidl_offset + 24);
            this.mIsMapRequested = _hidl_blob.getBool(_hidl_offset + 32);
            this.mGNSSIsLow = _hidl_blob.getInt32(_hidl_offset + 36);
            this.mMapRequestedTime = _hidl_blob.getInt64(_hidl_offset + 40);
            this.mLastGNSSLocationTime = _hidl_blob.getInt64(_hidl_offset + 48);
            this.mNewNetLocationTime = _hidl_blob.getInt64(_hidl_offset + 56);
            this.mLastGNSSLocation = _hidl_blob.getString(_hidl_offset + 64);
            parcel.readEmbeddedBuffer(this.mLastGNSSLocation.getBytes().length + 1, _hidl_blob.handle(), _hidl_offset + 64 + 0, false);
            this.mNewNetLocation = _hidl_blob.getString(_hidl_offset + 80);
            parcel.readEmbeddedBuffer(this.mNewNetLocation.getBytes().length + 1, _hidl_blob.handle(), _hidl_offset + 80 + 0, false);
            this.mCn0AvgEnough = _hidl_blob.getBool(_hidl_offset + 96);
            this.mIsLowCn0 = _hidl_blob.getBool(_hidl_offset + 97);
            this.mCn0AvgCount = _hidl_blob.getInt32(_hidl_offset + 100);
            this.mIsNotLowCn0StopTime = _hidl_blob.getInt64(_hidl_offset + 104);
            long _hidl_array_offset_0 = _hidl_offset + 112;
            _hidl_blob.copyToDoubleArray(_hidl_array_offset_0, this.mCn0Avg, 10);
            this.newScanCount = _hidl_blob.getInt32(_hidl_offset + 192);
            this.scanCountForNew = _hidl_blob.getInt32(_hidl_offset + 196);
            this.scanCountForOld = _hidl_blob.getInt32(_hidl_offset + 200);
            this.startNewScan = _hidl_blob.getInt32(_hidl_offset + 204);
            this.wifiScanIsSame = _hidl_blob.getInt32(_hidl_offset + 208);
            this.startOldScan = _hidl_blob.getBool(_hidl_offset + 212);
            this.wifiOldScanStart = _hidl_blob.getBool(_hidl_offset + 213);
            this.wifiNewScanStart = _hidl_blob.getBool(_hidl_offset + 214);
            this.wifiSavedEnough = _hidl_blob.getBool(_hidl_offset + 215);
            this.mBluetoothConnected = _hidl_blob.getBool(_hidl_offset + 216);
            this.mBluetoothConnectedTime = _hidl_blob.getInt64(_hidl_offset + 224);
            this.mBluetoothType = _hidl_blob.getInt32(_hidl_offset + 232);
            this.mBluetoothMac = _hidl_blob.getString(_hidl_offset + 240);
            parcel.readEmbeddedBuffer(this.mBluetoothMac.getBytes().length + 1, _hidl_blob.handle(), _hidl_offset + 240 + 0, false);
            this.mStepDetected = _hidl_blob.getBool(_hidl_offset + 256);
            this.mStepDetectedTime = _hidl_blob.getInt64(_hidl_offset + 264);
            this.mStepDetectArrayListSize = _hidl_blob.getInt32(_hidl_offset + 272);
        }

        public final void writeToParcel(HwParcel parcel) {
            HwBlob _hidl_blob = new HwBlob(280);
            writeEmbeddedToBlob(_hidl_blob, 0L);
            parcel.writeBuffer(_hidl_blob);
        }

        public static final void writeVectorToParcel(HwParcel parcel, ArrayList<VendorGarageUtil> _hidl_vec) {
            HwBlob _hidl_blob = new HwBlob(16);
            int _hidl_vec_size = _hidl_vec.size();
            _hidl_blob.putInt32(8L, _hidl_vec_size);
            _hidl_blob.putBool(12L, false);
            HwBlob childBlob = new HwBlob(_hidl_vec_size * 280);
            for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                _hidl_vec.get(_hidl_index_0).writeEmbeddedToBlob(childBlob, _hidl_index_0 * 280);
            }
            _hidl_blob.putBlob(0L, childBlob);
            parcel.writeBuffer(_hidl_blob);
        }

        public final void writeEmbeddedToBlob(HwBlob _hidl_blob, long _hidl_offset) {
            _hidl_blob.putBool(0 + _hidl_offset, this.valid);
            _hidl_blob.putBool(1 + _hidl_offset, this.mIsSensorRegistered);
            _hidl_blob.putInt64(8 + _hidl_offset, this.mCurrentTime);
            _hidl_blob.putInt32(16 + _hidl_offset, this.mInGarage);
            _hidl_blob.putInt64(24 + _hidl_offset, this.mInGarageTime);
            _hidl_blob.putBool(32 + _hidl_offset, this.mIsMapRequested);
            _hidl_blob.putInt32(36 + _hidl_offset, this.mGNSSIsLow);
            _hidl_blob.putInt64(40 + _hidl_offset, this.mMapRequestedTime);
            _hidl_blob.putInt64(48 + _hidl_offset, this.mLastGNSSLocationTime);
            _hidl_blob.putInt64(56 + _hidl_offset, this.mNewNetLocationTime);
            _hidl_blob.putString(64 + _hidl_offset, this.mLastGNSSLocation);
            _hidl_blob.putString(80 + _hidl_offset, this.mNewNetLocation);
            _hidl_blob.putBool(96 + _hidl_offset, this.mCn0AvgEnough);
            _hidl_blob.putBool(97 + _hidl_offset, this.mIsLowCn0);
            _hidl_blob.putInt32(100 + _hidl_offset, this.mCn0AvgCount);
            _hidl_blob.putInt64(104 + _hidl_offset, this.mIsNotLowCn0StopTime);
            long _hidl_array_offset_0 = 112 + _hidl_offset;
            double[] _hidl_array_item_0 = this.mCn0Avg;
            if (_hidl_array_item_0 == null || _hidl_array_item_0.length != 10) {
                throw new IllegalArgumentException("Array element is not of the expected length");
            }
            _hidl_blob.putDoubleArray(_hidl_array_offset_0, _hidl_array_item_0);
            _hidl_blob.putInt32(192 + _hidl_offset, this.newScanCount);
            _hidl_blob.putInt32(196 + _hidl_offset, this.scanCountForNew);
            _hidl_blob.putInt32(200 + _hidl_offset, this.scanCountForOld);
            _hidl_blob.putInt32(204 + _hidl_offset, this.startNewScan);
            _hidl_blob.putInt32(208 + _hidl_offset, this.wifiScanIsSame);
            _hidl_blob.putBool(212 + _hidl_offset, this.startOldScan);
            _hidl_blob.putBool(213 + _hidl_offset, this.wifiOldScanStart);
            _hidl_blob.putBool(214 + _hidl_offset, this.wifiNewScanStart);
            _hidl_blob.putBool(215 + _hidl_offset, this.wifiSavedEnough);
            _hidl_blob.putBool(216 + _hidl_offset, this.mBluetoothConnected);
            _hidl_blob.putInt64(224 + _hidl_offset, this.mBluetoothConnectedTime);
            _hidl_blob.putInt32(232 + _hidl_offset, this.mBluetoothType);
            _hidl_blob.putString(240 + _hidl_offset, this.mBluetoothMac);
            _hidl_blob.putBool(256 + _hidl_offset, this.mStepDetected);
            _hidl_blob.putInt64(264 + _hidl_offset, this.mStepDetectedTime);
            _hidl_blob.putInt32(272 + _hidl_offset, this.mStepDetectArrayListSize);
        }
    }

    public static final class Proxy implements IVgnss {
        private IHwBinder mRemote;

        public Proxy(IHwBinder remote) {
            this.mRemote = (IHwBinder) Objects.requireNonNull(remote);
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public IHwBinder asBinder() {
            return this.mRemote;
        }

        public String toString() {
            try {
                return interfaceDescriptor() + "@Proxy";
            } catch (RemoteException e) {
                return "[class or subclass of vendor.vivo.hardware.vgnss@1.0::IVgnss]@Proxy";
            }
        }

        public final boolean equals(Object other) {
            return HidlSupport.interfacesEqual(this, other);
        }

        public final int hashCode() {
            return asBinder().hashCode();
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public int setAgpsEnable(int enable) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            _hidl_request.writeInt32(enable);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(1, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_ret = _hidl_reply.readInt32();
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public int setCurrentSuplProfile(String name, String suplHost, String suplPort, String tls) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            _hidl_request.writeString(name);
            _hidl_request.writeString(suplHost);
            _hidl_request.writeString(suplPort);
            _hidl_request.writeString(tls);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(2, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_ret = _hidl_reply.readInt32();
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public int setSuplProfile(String name, String suplHost, String suplPort, String tls) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            _hidl_request.writeString(name);
            _hidl_request.writeString(suplHost);
            _hidl_request.writeString(suplPort);
            _hidl_request.writeString(tls);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(3, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_ret = _hidl_reply.readInt32();
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public int reinitAgps() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(4, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_ret = _hidl_reply.readInt32();
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public int cors_dispatch_account(String account, String passwd, String hash, String accountEncrypted, String passwdEncrypt) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            _hidl_request.writeString(account);
            _hidl_request.writeString(passwd);
            _hidl_request.writeString(hash);
            _hidl_request.writeString(accountEncrypted);
            _hidl_request.writeString(passwdEncrypt);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(5, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_ret = _hidl_reply.readInt32();
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public int cors_update_account(String account, String passwd, String hash, String accountEncrypted, String passwdEncrypt) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            _hidl_request.writeString(account);
            _hidl_request.writeString(passwd);
            _hidl_request.writeString(hash);
            _hidl_request.writeString(accountEncrypted);
            _hidl_request.writeString(passwdEncrypt);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(6, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_ret = _hidl_reply.readInt32();
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public String cors_get_account() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(7, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                String _hidl_out_ret = _hidl_reply.readString();
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public String cors_get_decrypt_account() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(8, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                String _hidl_out_ret = _hidl_reply.readString();
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public String cors_get_qxwz_did() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(9, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                String _hidl_out_ret = _hidl_reply.readString();
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public void cors_set_did(String did) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            _hidl_request.writeString(did);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(10, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public void setGeofenceCallback(IVgnssCallback callback) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            _hidl_request.writeStrongBinder(callback == null ? null : callback.asBinder());
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(11, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public void setGeofenceCycle(GeofencePoint fence) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            fence.writeToParcel(_hidl_request);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(12, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public void setGeofencePolygon(GeofencePolygon fence) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            fence.writeToParcel(_hidl_request);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(13, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public void setGeofenceWifi(GeofenceWifiList wifiLists) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            wifiLists.writeToParcel(_hidl_request);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(14, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public void clearGeofenceCycle(int id) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            _hidl_request.writeInt32(id);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(15, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public void clearGeofencePolygon(int id) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            _hidl_request.writeInt32(id);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(16, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public void clearGeofenceWifi(int id) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            _hidl_request.writeInt32(id);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(17, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public void clearGeofenceAll() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(18, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public void requestDramUpdate() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(19, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public void updateDramFinish() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(20, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public void sendApScanWifiList(ApScanWifiResult results) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            results.writeToParcel(_hidl_request);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(21, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public void sendApLocation(int age, double lat, double lng, int type) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            _hidl_request.writeInt32(age);
            _hidl_request.writeDouble(lat);
            _hidl_request.writeDouble(lng);
            _hidl_request.writeInt32(type);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(22, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public void setScanEnableStatus(int status) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            _hidl_request.writeInt32(status);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(23, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public void setInitialEncryptLocation(double lat, double lng) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            _hidl_request.writeDouble(lat);
            _hidl_request.writeDouble(lng);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(24, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public void setReportLocEnable(int enable) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            _hidl_request.writeInt32(enable);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(25, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public void setDebugCmd(int cmd) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            _hidl_request.writeInt32(cmd);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(26, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public void requestScpUpdateVCode() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(27, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public void sendUtcTimeToScp(long timestamp) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            _hidl_request.writeInt64(timestamp);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(28, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public int get_garage_process(VendorGarageUtil mVivoGarageUtil) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            mVivoGarageUtil.writeToParcel(_hidl_request);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(29, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_ret = _hidl_reply.readInt32();
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss
        public void setLoopLopEnable(int enable) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnss.kInterfaceName);
            _hidl_request.writeInt32(enable);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(30, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public ArrayList<String> interfaceChain() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IBase.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(256067662, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                ArrayList<String> _hidl_out_descriptors = _hidl_reply.readStringVector();
                return _hidl_out_descriptors;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public void debug(NativeHandle fd, ArrayList<String> options) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IBase.kInterfaceName);
            _hidl_request.writeNativeHandle(fd);
            _hidl_request.writeStringVector(options);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(256131655, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public String interfaceDescriptor() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IBase.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(256136003, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                String _hidl_out_descriptor = _hidl_reply.readString();
                return _hidl_out_descriptor;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public ArrayList<byte[]> getHashChain() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IBase.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(256398152, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                ArrayList<byte[]> _hidl_out_hashchain = new ArrayList<>();
                HwBlob _hidl_blob = _hidl_reply.readBuffer(16L);
                int _hidl_vec_size = _hidl_blob.getInt32(8L);
                HwBlob childBlob = _hidl_reply.readEmbeddedBuffer(_hidl_vec_size * 32, _hidl_blob.handle(), 0L, true);
                _hidl_out_hashchain.clear();
                for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                    byte[] _hidl_vec_element = new byte[32];
                    long _hidl_array_offset_1 = _hidl_index_0 * 32;
                    childBlob.copyToInt8Array(_hidl_array_offset_1, _hidl_vec_element, 32);
                    _hidl_out_hashchain.add(_hidl_vec_element);
                }
                return _hidl_out_hashchain;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public void setHALInstrumentation() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IBase.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(256462420, _hidl_request, _hidl_reply, 1);
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public boolean linkToDeath(IHwBinder.DeathRecipient recipient, long cookie) throws RemoteException {
            return this.mRemote.linkToDeath(recipient, cookie);
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public void ping() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IBase.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(256921159, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public DebugInfo getDebugInfo() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IBase.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(257049926, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                DebugInfo _hidl_out_info = new DebugInfo();
                _hidl_out_info.readFromParcel(_hidl_reply);
                return _hidl_out_info;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public void notifySyspropsChanged() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IBase.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(257120595, _hidl_request, _hidl_reply, 1);
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public boolean unlinkToDeath(IHwBinder.DeathRecipient recipient) throws RemoteException {
            return this.mRemote.unlinkToDeath(recipient);
        }
    }

    public static abstract class Stub extends HwBinder implements IVgnss {
        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public IHwBinder asBinder() {
            return this;
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final ArrayList<String> interfaceChain() {
            return new ArrayList<>(Arrays.asList(IVgnss.kInterfaceName, IBase.kInterfaceName));
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public void debug(NativeHandle fd, ArrayList<String> options) {
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final String interfaceDescriptor() {
            return IVgnss.kInterfaceName;
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final ArrayList<byte[]> getHashChain() {
            return new ArrayList<>(Arrays.asList(new byte[]{-76, -115, -12, -34, -40, 102, -30, 66, 56, UnsignedBytes.MAX_POWER_OF_TWO, -34, -114, 75, -9, -42, 92, 44, -106, -117, 38, -91, -22, -123, -65, 103, -38, -101, 115, -21, -114, 99, -68}, new byte[]{-20, Ascii.DEL, -41, -98, -48, 45, -6, -123, -68, 73, -108, 38, -83, -82, 62, -66, 35, -17, 5, 36, -13, -51, 105, 87, 19, -109, 36, -72, 59, Ascii.CAN, -54, 76}));
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final void setHALInstrumentation() {
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final boolean linkToDeath(IHwBinder.DeathRecipient recipient, long cookie) {
            return true;
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final void ping() {
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final DebugInfo getDebugInfo() {
            DebugInfo info = new DebugInfo();
            info.pid = HidlSupport.getPidIfSharable();
            info.ptr = 0L;
            info.arch = 0;
            return info;
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final void notifySyspropsChanged() {
            HwBinder.enableInstrumentation();
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnss, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final boolean unlinkToDeath(IHwBinder.DeathRecipient recipient) {
            return true;
        }

        public IHwInterface queryLocalInterface(String descriptor) {
            if (IVgnss.kInterfaceName.equals(descriptor)) {
                return this;
            }
            return null;
        }

        public void registerAsService(String serviceName) throws RemoteException {
            registerService(serviceName);
        }

        public String toString() {
            return interfaceDescriptor() + "@Stub";
        }

        public void onTransact(int _hidl_code, HwParcel _hidl_request, HwParcel _hidl_reply, int _hidl_flags) throws RemoteException {
            switch (_hidl_code) {
                case 1:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    int enable = _hidl_request.readInt32();
                    int _hidl_out_ret = setAgpsEnable(enable);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_ret);
                    _hidl_reply.send();
                    return;
                case 2:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    String name = _hidl_request.readString();
                    String suplHost = _hidl_request.readString();
                    String suplPort = _hidl_request.readString();
                    String tls = _hidl_request.readString();
                    int _hidl_out_ret2 = setCurrentSuplProfile(name, suplHost, suplPort, tls);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_ret2);
                    _hidl_reply.send();
                    return;
                case 3:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    String name2 = _hidl_request.readString();
                    String suplHost2 = _hidl_request.readString();
                    String suplPort2 = _hidl_request.readString();
                    String tls2 = _hidl_request.readString();
                    int _hidl_out_ret3 = setSuplProfile(name2, suplHost2, suplPort2, tls2);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_ret3);
                    _hidl_reply.send();
                    return;
                case 4:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    int _hidl_out_ret4 = reinitAgps();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_ret4);
                    _hidl_reply.send();
                    return;
                case 5:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    String account = _hidl_request.readString();
                    String passwd = _hidl_request.readString();
                    String hash = _hidl_request.readString();
                    String accountEncrypted = _hidl_request.readString();
                    String passwdEncrypt = _hidl_request.readString();
                    int _hidl_out_ret5 = cors_dispatch_account(account, passwd, hash, accountEncrypted, passwdEncrypt);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_ret5);
                    _hidl_reply.send();
                    return;
                case 6:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    String account2 = _hidl_request.readString();
                    String passwd2 = _hidl_request.readString();
                    String hash2 = _hidl_request.readString();
                    String accountEncrypted2 = _hidl_request.readString();
                    String passwdEncrypt2 = _hidl_request.readString();
                    int _hidl_out_ret6 = cors_update_account(account2, passwd2, hash2, accountEncrypted2, passwdEncrypt2);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_ret6);
                    _hidl_reply.send();
                    return;
                case 7:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    String _hidl_out_ret7 = cors_get_account();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeString(_hidl_out_ret7);
                    _hidl_reply.send();
                    return;
                case 8:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    String _hidl_out_ret8 = cors_get_decrypt_account();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeString(_hidl_out_ret8);
                    _hidl_reply.send();
                    return;
                case 9:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    String _hidl_out_ret9 = cors_get_qxwz_did();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeString(_hidl_out_ret9);
                    _hidl_reply.send();
                    return;
                case 10:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    String did = _hidl_request.readString();
                    cors_set_did(did);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 11:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    IVgnssCallback callback = IVgnssCallback.asInterface(_hidl_request.readStrongBinder());
                    setGeofenceCallback(callback);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 12:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    GeofencePoint fence = new GeofencePoint();
                    fence.readFromParcel(_hidl_request);
                    setGeofenceCycle(fence);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 13:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    GeofencePolygon fence2 = new GeofencePolygon();
                    fence2.readFromParcel(_hidl_request);
                    setGeofencePolygon(fence2);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 14:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    GeofenceWifiList wifiLists = new GeofenceWifiList();
                    wifiLists.readFromParcel(_hidl_request);
                    setGeofenceWifi(wifiLists);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 15:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    int id = _hidl_request.readInt32();
                    clearGeofenceCycle(id);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 16:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    int id2 = _hidl_request.readInt32();
                    clearGeofencePolygon(id2);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 17:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    int id3 = _hidl_request.readInt32();
                    clearGeofenceWifi(id3);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 18:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    clearGeofenceAll();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 19:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    requestDramUpdate();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 20:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    updateDramFinish();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 21:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    ApScanWifiResult results = new ApScanWifiResult();
                    results.readFromParcel(_hidl_request);
                    sendApScanWifiList(results);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 22:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    int age = _hidl_request.readInt32();
                    double lat = _hidl_request.readDouble();
                    double lng = _hidl_request.readDouble();
                    int type = _hidl_request.readInt32();
                    sendApLocation(age, lat, lng, type);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 23:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    int status = _hidl_request.readInt32();
                    setScanEnableStatus(status);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 24:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    double lat2 = _hidl_request.readDouble();
                    double lng2 = _hidl_request.readDouble();
                    setInitialEncryptLocation(lat2, lng2);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 25:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    int enable2 = _hidl_request.readInt32();
                    setReportLocEnable(enable2);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 26:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    int cmd = _hidl_request.readInt32();
                    setDebugCmd(cmd);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 27:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    requestScpUpdateVCode();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 28:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    long timestamp = _hidl_request.readInt64();
                    sendUtcTimeToScp(timestamp);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 29:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    VendorGarageUtil mVivoGarageUtil = new VendorGarageUtil();
                    mVivoGarageUtil.readFromParcel(_hidl_request);
                    int _hidl_out_ret10 = get_garage_process(mVivoGarageUtil);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_ret10);
                    _hidl_reply.send();
                    return;
                case 30:
                    _hidl_request.enforceInterface(IVgnss.kInterfaceName);
                    int enable3 = _hidl_request.readInt32();
                    setLoopLopEnable(enable3);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 256067662:
                    _hidl_request.enforceInterface(IBase.kInterfaceName);
                    ArrayList<String> _hidl_out_descriptors = interfaceChain();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeStringVector(_hidl_out_descriptors);
                    _hidl_reply.send();
                    return;
                case 256131655:
                    _hidl_request.enforceInterface(IBase.kInterfaceName);
                    NativeHandle fd = _hidl_request.readNativeHandle();
                    ArrayList<String> options = _hidl_request.readStringVector();
                    debug(fd, options);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 256136003:
                    _hidl_request.enforceInterface(IBase.kInterfaceName);
                    String _hidl_out_descriptor = interfaceDescriptor();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeString(_hidl_out_descriptor);
                    _hidl_reply.send();
                    return;
                case 256398152:
                    _hidl_request.enforceInterface(IBase.kInterfaceName);
                    ArrayList<byte[]> _hidl_out_hashchain = getHashChain();
                    _hidl_reply.writeStatus(0);
                    HwBlob _hidl_blob = new HwBlob(16);
                    int _hidl_vec_size = _hidl_out_hashchain.size();
                    _hidl_blob.putInt32(8L, _hidl_vec_size);
                    _hidl_blob.putBool(12L, false);
                    HwBlob childBlob = new HwBlob(_hidl_vec_size * 32);
                    for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                        long _hidl_array_offset_1 = _hidl_index_0 * 32;
                        byte[] _hidl_array_item_1 = _hidl_out_hashchain.get(_hidl_index_0);
                        if (_hidl_array_item_1 == null || _hidl_array_item_1.length != 32) {
                            throw new IllegalArgumentException("Array element is not of the expected length");
                        }
                        childBlob.putInt8Array(_hidl_array_offset_1, _hidl_array_item_1);
                    }
                    _hidl_blob.putBlob(0L, childBlob);
                    _hidl_reply.writeBuffer(_hidl_blob);
                    _hidl_reply.send();
                    return;
                case 256462420:
                    _hidl_request.enforceInterface(IBase.kInterfaceName);
                    setHALInstrumentation();
                    return;
                case 256660548:
                default:
                    return;
                case 256921159:
                    _hidl_request.enforceInterface(IBase.kInterfaceName);
                    ping();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 257049926:
                    _hidl_request.enforceInterface(IBase.kInterfaceName);
                    DebugInfo _hidl_out_info = getDebugInfo();
                    _hidl_reply.writeStatus(0);
                    _hidl_out_info.writeToParcel(_hidl_reply);
                    _hidl_reply.send();
                    return;
                case 257120595:
                    _hidl_request.enforceInterface(IBase.kInterfaceName);
                    notifySyspropsChanged();
                    return;
            }
        }
    }
}
