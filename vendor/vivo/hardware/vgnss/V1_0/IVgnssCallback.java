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

/* loaded from: classes.dex */
public interface IVgnssCallback extends IBase {
    public static final String kInterfaceName = "vendor.vivo.hardware.vgnss@1.0::IVgnssCallback";

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    IHwBinder asBinder();

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    void debug(NativeHandle nativeHandle, ArrayList<String> arrayList) throws RemoteException;

    void dramReady(int i) throws RemoteException;

    void geofencePolygonCb(int i, int i2, double d, double d2) throws RemoteException;

    void geofenceRoundCb(int i, int i2, double d, double d2) throws RemoteException;

    void geofenceWifiCb(CallbackWifiList callbackWifiList) throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    DebugInfo getDebugInfo() throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    ArrayList<byte[]> getHashChain() throws RemoteException;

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

    void reportScpLocation(int i, int i2, double d, double d2) throws RemoteException;

    void reportScpResetStatus(int i) throws RemoteException;

    void scpLocFailRequestUpdate(int i) throws RemoteException;

    void scpReportVCodeDram(long j, int i, int i2) throws RemoteException;

    void scpReportVCodeException(long j, int i, int i2) throws RemoteException;

    void scpReportVCodeScan(ScpVCodeScanData scpVCodeScanData) throws RemoteException;

    void scpRequestUpdate(int i, int i2, int i3, int i4, int i5, int i6) throws RemoteException;

    void scpRerpotVCodeTrigger(long j, int i, int i2, int i3, int i4) throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    void setHALInstrumentation() throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    boolean unlinkToDeath(IHwBinder.DeathRecipient deathRecipient) throws RemoteException;

    static IVgnssCallback asInterface(IHwBinder binder) {
        if (binder == null) {
            return null;
        }
        IHwInterface iface = binder.queryLocalInterface(kInterfaceName);
        if (iface != null && (iface instanceof IVgnssCallback)) {
            return (IVgnssCallback) iface;
        }
        IVgnssCallback proxy = new Proxy(binder);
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

    static IVgnssCallback castFrom(IHwInterface iface) {
        if (iface == null) {
            return null;
        }
        return asInterface(iface.asBinder());
    }

    static IVgnssCallback getService(String serviceName, boolean retry) throws RemoteException {
        return asInterface(HwBinder.getService(kInterfaceName, serviceName, retry));
    }

    static IVgnssCallback getService(boolean retry) throws RemoteException {
        return getService(VivoMultiWindowConfig.KEY_DEFAULT, retry);
    }

    @Deprecated
    static IVgnssCallback getService(String serviceName) throws RemoteException {
        return asInterface(HwBinder.getService(kInterfaceName, serviceName));
    }

    @Deprecated
    static IVgnssCallback getService() throws RemoteException {
        return getService(VivoMultiWindowConfig.KEY_DEFAULT);
    }

    public static final class CallbackWifiList {
        public int id = 0;
        public int count = 0;
        public int[][] wifiLists = (int[][]) Array.newInstance((Class<?>) Integer.TYPE, 64, 6);

        public final boolean equals(Object otherObject) {
            if (this == otherObject) {
                return true;
            }
            if (otherObject == null || otherObject.getClass() != CallbackWifiList.class) {
                return false;
            }
            CallbackWifiList other = (CallbackWifiList) otherObject;
            if (this.id == other.id && this.count == other.count && HidlSupport.deepEquals(this.wifiLists, other.wifiLists)) {
                return true;
            }
            return false;
        }

        public final int hashCode() {
            return Objects.hash(Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.id))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.count))), Integer.valueOf(HidlSupport.deepHashCode(this.wifiLists)));
        }

        public final String toString() {
            return "{.id = " + this.id + ", .count = " + this.count + ", .wifiLists = " + Arrays.deepToString(this.wifiLists) + "}";
        }

        public final void readFromParcel(HwParcel parcel) {
            HwBlob blob = parcel.readBuffer(1544L);
            readEmbeddedFromParcel(parcel, blob, 0L);
        }

        public static final ArrayList<CallbackWifiList> readVectorFromParcel(HwParcel parcel) {
            ArrayList<CallbackWifiList> _hidl_vec = new ArrayList<>();
            HwBlob _hidl_blob = parcel.readBuffer(16L);
            int _hidl_vec_size = _hidl_blob.getInt32(8L);
            HwBlob childBlob = parcel.readEmbeddedBuffer(_hidl_vec_size * 1544, _hidl_blob.handle(), 0L, true);
            _hidl_vec.clear();
            for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                CallbackWifiList _hidl_vec_element = new CallbackWifiList();
                _hidl_vec_element.readEmbeddedFromParcel(parcel, childBlob, _hidl_index_0 * 1544);
                _hidl_vec.add(_hidl_vec_element);
            }
            return _hidl_vec;
        }

        public final void readEmbeddedFromParcel(HwParcel parcel, HwBlob _hidl_blob, long _hidl_offset) {
            this.id = _hidl_blob.getInt32(0 + _hidl_offset);
            this.count = _hidl_blob.getInt32(4 + _hidl_offset);
            long _hidl_array_offset_0 = 8 + _hidl_offset;
            for (int _hidl_index_0_0 = 0; _hidl_index_0_0 < 64; _hidl_index_0_0++) {
                _hidl_blob.copyToInt32Array(_hidl_array_offset_0, this.wifiLists[_hidl_index_0_0], 6);
                _hidl_array_offset_0 += 24;
            }
        }

        public final void writeToParcel(HwParcel parcel) {
            HwBlob _hidl_blob = new HwBlob(1544);
            writeEmbeddedToBlob(_hidl_blob, 0L);
            parcel.writeBuffer(_hidl_blob);
        }

        public static final void writeVectorToParcel(HwParcel parcel, ArrayList<CallbackWifiList> _hidl_vec) {
            HwBlob _hidl_blob = new HwBlob(16);
            int _hidl_vec_size = _hidl_vec.size();
            _hidl_blob.putInt32(8L, _hidl_vec_size);
            _hidl_blob.putBool(12L, false);
            HwBlob childBlob = new HwBlob(_hidl_vec_size * 1544);
            for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                _hidl_vec.get(_hidl_index_0).writeEmbeddedToBlob(childBlob, _hidl_index_0 * 1544);
            }
            _hidl_blob.putBlob(0L, childBlob);
            parcel.writeBuffer(_hidl_blob);
        }

        public final void writeEmbeddedToBlob(HwBlob _hidl_blob, long _hidl_offset) {
            _hidl_blob.putInt32(0 + _hidl_offset, this.id);
            _hidl_blob.putInt32(4 + _hidl_offset, this.count);
            long _hidl_array_offset_0 = 8 + _hidl_offset;
            for (int _hidl_index_0_0 = 0; _hidl_index_0_0 < 64; _hidl_index_0_0++) {
                int[] _hidl_array_item_0 = this.wifiLists[_hidl_index_0_0];
                if (_hidl_array_item_0 == null || _hidl_array_item_0.length != 6) {
                    throw new IllegalArgumentException("Array element is not of the expected length");
                }
                _hidl_blob.putInt32Array(_hidl_array_offset_0, _hidl_array_item_0);
                _hidl_array_offset_0 += 24;
            }
        }
    }

    public static final class ScpVCodeScanData {
        public int[] scan_cnt_per_hour = new int[24];
        public int scan_reuse_cnt = 0;
        public int scan_time_total = 0;
        public int scan_result_total = 0;
        public int scan_result_max = 0;
        public int[] pos_cnt_per_hour = new int[24];
        public int[] pos_suc_cnt_per_hour = new int[24];
        public int gps_pos_resue_cnt = 0;
        public int wifi_pos_reuse_cnt = 0;
        public int static_time_total = 0;
        public int move_time_total = 0;
        public int static_cnt = 0;
        public int static_time_max = 0;
        public int power_save_mode_cnt = 0;
        public int power_save_mode_time = 0;

        public final boolean equals(Object otherObject) {
            if (this == otherObject) {
                return true;
            }
            if (otherObject == null || otherObject.getClass() != ScpVCodeScanData.class) {
                return false;
            }
            ScpVCodeScanData other = (ScpVCodeScanData) otherObject;
            if (HidlSupport.deepEquals(this.scan_cnt_per_hour, other.scan_cnt_per_hour) && this.scan_reuse_cnt == other.scan_reuse_cnt && this.scan_time_total == other.scan_time_total && this.scan_result_total == other.scan_result_total && this.scan_result_max == other.scan_result_max && HidlSupport.deepEquals(this.pos_cnt_per_hour, other.pos_cnt_per_hour) && HidlSupport.deepEquals(this.pos_suc_cnt_per_hour, other.pos_suc_cnt_per_hour) && this.gps_pos_resue_cnt == other.gps_pos_resue_cnt && this.wifi_pos_reuse_cnt == other.wifi_pos_reuse_cnt && this.static_time_total == other.static_time_total && this.move_time_total == other.move_time_total && this.static_cnt == other.static_cnt && this.static_time_max == other.static_time_max && this.power_save_mode_cnt == other.power_save_mode_cnt && this.power_save_mode_time == other.power_save_mode_time) {
                return true;
            }
            return false;
        }

        public final int hashCode() {
            return Objects.hash(Integer.valueOf(HidlSupport.deepHashCode(this.scan_cnt_per_hour)), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.scan_reuse_cnt))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.scan_time_total))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.scan_result_total))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.scan_result_max))), Integer.valueOf(HidlSupport.deepHashCode(this.pos_cnt_per_hour)), Integer.valueOf(HidlSupport.deepHashCode(this.pos_suc_cnt_per_hour)), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.gps_pos_resue_cnt))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.wifi_pos_reuse_cnt))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.static_time_total))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.move_time_total))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.static_cnt))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.static_time_max))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.power_save_mode_cnt))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.power_save_mode_time))));
        }

        public final String toString() {
            return "{.scan_cnt_per_hour = " + Arrays.toString(this.scan_cnt_per_hour) + ", .scan_reuse_cnt = " + this.scan_reuse_cnt + ", .scan_time_total = " + this.scan_time_total + ", .scan_result_total = " + this.scan_result_total + ", .scan_result_max = " + this.scan_result_max + ", .pos_cnt_per_hour = " + Arrays.toString(this.pos_cnt_per_hour) + ", .pos_suc_cnt_per_hour = " + Arrays.toString(this.pos_suc_cnt_per_hour) + ", .gps_pos_resue_cnt = " + this.gps_pos_resue_cnt + ", .wifi_pos_reuse_cnt = " + this.wifi_pos_reuse_cnt + ", .static_time_total = " + this.static_time_total + ", .move_time_total = " + this.move_time_total + ", .static_cnt = " + this.static_cnt + ", .static_time_max = " + this.static_time_max + ", .power_save_mode_cnt = " + this.power_save_mode_cnt + ", .power_save_mode_time = " + this.power_save_mode_time + "}";
        }

        public final void readFromParcel(HwParcel parcel) {
            HwBlob blob = parcel.readBuffer(336L);
            readEmbeddedFromParcel(parcel, blob, 0L);
        }

        public static final ArrayList<ScpVCodeScanData> readVectorFromParcel(HwParcel parcel) {
            ArrayList<ScpVCodeScanData> _hidl_vec = new ArrayList<>();
            HwBlob _hidl_blob = parcel.readBuffer(16L);
            int _hidl_vec_size = _hidl_blob.getInt32(8L);
            HwBlob childBlob = parcel.readEmbeddedBuffer(_hidl_vec_size * 336, _hidl_blob.handle(), 0L, true);
            _hidl_vec.clear();
            for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                ScpVCodeScanData _hidl_vec_element = new ScpVCodeScanData();
                _hidl_vec_element.readEmbeddedFromParcel(parcel, childBlob, _hidl_index_0 * 336);
                _hidl_vec.add(_hidl_vec_element);
            }
            return _hidl_vec;
        }

        public final void readEmbeddedFromParcel(HwParcel parcel, HwBlob _hidl_blob, long _hidl_offset) {
            long _hidl_array_offset_0 = 0 + _hidl_offset;
            _hidl_blob.copyToInt32Array(_hidl_array_offset_0, this.scan_cnt_per_hour, 24);
            this.scan_reuse_cnt = _hidl_blob.getInt32(96 + _hidl_offset);
            this.scan_time_total = _hidl_blob.getInt32(100 + _hidl_offset);
            this.scan_result_total = _hidl_blob.getInt32(104 + _hidl_offset);
            this.scan_result_max = _hidl_blob.getInt32(108 + _hidl_offset);
            long _hidl_array_offset_02 = 112 + _hidl_offset;
            _hidl_blob.copyToInt32Array(_hidl_array_offset_02, this.pos_cnt_per_hour, 24);
            long _hidl_array_offset_03 = 208 + _hidl_offset;
            _hidl_blob.copyToInt32Array(_hidl_array_offset_03, this.pos_suc_cnt_per_hour, 24);
            this.gps_pos_resue_cnt = _hidl_blob.getInt32(304 + _hidl_offset);
            this.wifi_pos_reuse_cnt = _hidl_blob.getInt32(308 + _hidl_offset);
            this.static_time_total = _hidl_blob.getInt32(312 + _hidl_offset);
            this.move_time_total = _hidl_blob.getInt32(316 + _hidl_offset);
            this.static_cnt = _hidl_blob.getInt32(320 + _hidl_offset);
            this.static_time_max = _hidl_blob.getInt32(324 + _hidl_offset);
            this.power_save_mode_cnt = _hidl_blob.getInt32(328 + _hidl_offset);
            this.power_save_mode_time = _hidl_blob.getInt32(332 + _hidl_offset);
        }

        public final void writeToParcel(HwParcel parcel) {
            HwBlob _hidl_blob = new HwBlob(336);
            writeEmbeddedToBlob(_hidl_blob, 0L);
            parcel.writeBuffer(_hidl_blob);
        }

        public static final void writeVectorToParcel(HwParcel parcel, ArrayList<ScpVCodeScanData> _hidl_vec) {
            HwBlob _hidl_blob = new HwBlob(16);
            int _hidl_vec_size = _hidl_vec.size();
            _hidl_blob.putInt32(8L, _hidl_vec_size);
            _hidl_blob.putBool(12L, false);
            HwBlob childBlob = new HwBlob(_hidl_vec_size * 336);
            for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                _hidl_vec.get(_hidl_index_0).writeEmbeddedToBlob(childBlob, _hidl_index_0 * 336);
            }
            _hidl_blob.putBlob(0L, childBlob);
            parcel.writeBuffer(_hidl_blob);
        }

        public final void writeEmbeddedToBlob(HwBlob _hidl_blob, long _hidl_offset) {
            long _hidl_array_offset_0 = 0 + _hidl_offset;
            int[] _hidl_array_item_0 = this.scan_cnt_per_hour;
            if (_hidl_array_item_0 == null || _hidl_array_item_0.length != 24) {
                throw new IllegalArgumentException("Array element is not of the expected length");
            }
            _hidl_blob.putInt32Array(_hidl_array_offset_0, _hidl_array_item_0);
            _hidl_blob.putInt32(96 + _hidl_offset, this.scan_reuse_cnt);
            _hidl_blob.putInt32(100 + _hidl_offset, this.scan_time_total);
            _hidl_blob.putInt32(104 + _hidl_offset, this.scan_result_total);
            _hidl_blob.putInt32(108 + _hidl_offset, this.scan_result_max);
            long _hidl_array_offset_02 = 112 + _hidl_offset;
            int[] _hidl_array_item_02 = this.pos_cnt_per_hour;
            if (_hidl_array_item_02 == null || _hidl_array_item_02.length != 24) {
                throw new IllegalArgumentException("Array element is not of the expected length");
            }
            _hidl_blob.putInt32Array(_hidl_array_offset_02, _hidl_array_item_02);
            long _hidl_array_offset_03 = 208 + _hidl_offset;
            int[] _hidl_array_item_03 = this.pos_suc_cnt_per_hour;
            if (_hidl_array_item_03 == null || _hidl_array_item_03.length != 24) {
                throw new IllegalArgumentException("Array element is not of the expected length");
            }
            _hidl_blob.putInt32Array(_hidl_array_offset_03, _hidl_array_item_03);
            _hidl_blob.putInt32(304 + _hidl_offset, this.gps_pos_resue_cnt);
            _hidl_blob.putInt32(308 + _hidl_offset, this.wifi_pos_reuse_cnt);
            _hidl_blob.putInt32(312 + _hidl_offset, this.static_time_total);
            _hidl_blob.putInt32(316 + _hidl_offset, this.move_time_total);
            _hidl_blob.putInt32(320 + _hidl_offset, this.static_cnt);
            _hidl_blob.putInt32(324 + _hidl_offset, this.static_time_max);
            _hidl_blob.putInt32(328 + _hidl_offset, this.power_save_mode_cnt);
            _hidl_blob.putInt32(332 + _hidl_offset, this.power_save_mode_time);
        }
    }

    public static final class Proxy implements IVgnssCallback {
        private IHwBinder mRemote;

        public Proxy(IHwBinder remote) {
            this.mRemote = (IHwBinder) Objects.requireNonNull(remote);
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public IHwBinder asBinder() {
            return this.mRemote;
        }

        public String toString() {
            try {
                return interfaceDescriptor() + "@Proxy";
            } catch (RemoteException e) {
                return "[class or subclass of vendor.vivo.hardware.vgnss@1.0::IVgnssCallback]@Proxy";
            }
        }

        public final boolean equals(Object other) {
            return HidlSupport.interfacesEqual(this, other);
        }

        public final int hashCode() {
            return asBinder().hashCode();
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback
        public void geofenceRoundCb(int id, int state, double lat, double lon) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnssCallback.kInterfaceName);
            _hidl_request.writeInt32(id);
            _hidl_request.writeInt32(state);
            _hidl_request.writeDouble(lat);
            _hidl_request.writeDouble(lon);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(1, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback
        public void geofencePolygonCb(int id, int state, double lat, double lon) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnssCallback.kInterfaceName);
            _hidl_request.writeInt32(id);
            _hidl_request.writeInt32(state);
            _hidl_request.writeDouble(lat);
            _hidl_request.writeDouble(lon);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(2, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback
        public void geofenceWifiCb(CallbackWifiList callback_list) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnssCallback.kInterfaceName);
            callback_list.writeToParcel(_hidl_request);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(3, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback
        public void scpRequestUpdate(int row, int col, int zoom, int row2, int col2, int zoom2) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnssCallback.kInterfaceName);
            _hidl_request.writeInt32(row);
            _hidl_request.writeInt32(col);
            _hidl_request.writeInt32(zoom);
            _hidl_request.writeInt32(row2);
            _hidl_request.writeInt32(col2);
            _hidl_request.writeInt32(zoom2);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(4, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback
        public void scpLocFailRequestUpdate(int fail_request_reason) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnssCallback.kInterfaceName);
            _hidl_request.writeInt32(fail_request_reason);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(5, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback
        public void dramReady(int ready) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnssCallback.kInterfaceName);
            _hidl_request.writeInt32(ready);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(6, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback
        public void reportScpLocation(int age, int type, double lat, double lon) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnssCallback.kInterfaceName);
            _hidl_request.writeInt32(age);
            _hidl_request.writeInt32(type);
            _hidl_request.writeDouble(lat);
            _hidl_request.writeDouble(lon);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(7, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback
        public void reportScpResetStatus(int state) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnssCallback.kInterfaceName);
            _hidl_request.writeInt32(state);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(8, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback
        public void scpReportVCodeException(long timestamp, int ext_type, int ext_cause) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnssCallback.kInterfaceName);
            _hidl_request.writeInt64(timestamp);
            _hidl_request.writeInt32(ext_type);
            _hidl_request.writeInt32(ext_cause);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(9, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback
        public void scpReportVCodeScan(ScpVCodeScanData scan_data) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnssCallback.kInterfaceName);
            scan_data.writeToParcel(_hidl_request);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(10, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback
        public void scpReportVCodeDram(long timestamp, int op, int write_status) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnssCallback.kInterfaceName);
            _hidl_request.writeInt64(timestamp);
            _hidl_request.writeInt32(op);
            _hidl_request.writeInt32(write_status);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(11, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback
        public void scpRerpotVCodeTrigger(long timestamp, int fence_type, int trigger_type, int loc_source, int wifi_source) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVgnssCallback.kInterfaceName);
            _hidl_request.writeInt64(timestamp);
            _hidl_request.writeInt32(fence_type);
            _hidl_request.writeInt32(trigger_type);
            _hidl_request.writeInt32(loc_source);
            _hidl_request.writeInt32(wifi_source);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(12, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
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

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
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

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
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

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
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

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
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

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public boolean linkToDeath(IHwBinder.DeathRecipient recipient, long cookie) throws RemoteException {
            return this.mRemote.linkToDeath(recipient, cookie);
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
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

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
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

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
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

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public boolean unlinkToDeath(IHwBinder.DeathRecipient recipient) throws RemoteException {
            return this.mRemote.unlinkToDeath(recipient);
        }
    }

    public static abstract class Stub extends HwBinder implements IVgnssCallback {
        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public IHwBinder asBinder() {
            return this;
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final ArrayList<String> interfaceChain() {
            return new ArrayList<>(Arrays.asList(IVgnssCallback.kInterfaceName, IBase.kInterfaceName));
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public void debug(NativeHandle fd, ArrayList<String> options) {
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final String interfaceDescriptor() {
            return IVgnssCallback.kInterfaceName;
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final ArrayList<byte[]> getHashChain() {
            return new ArrayList<>(Arrays.asList(new byte[]{44, -72, -66, -90, Ascii.ETB, 77, Ascii.SI, -45, -80, -14, -51, 88, -62, Ascii.EM, 71, -59, -72, -53, 68, -81, -68, 87, -42, 95, 48, -6, -34, -65, -104, 91, 45, -37}, new byte[]{-20, Ascii.DEL, -41, -98, -48, 45, -6, -123, -68, 73, -108, 38, -83, -82, 62, -66, 35, -17, 5, 36, -13, -51, 105, 87, 19, -109, 36, -72, 59, Ascii.CAN, -54, 76}));
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final void setHALInstrumentation() {
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final boolean linkToDeath(IHwBinder.DeathRecipient recipient, long cookie) {
            return true;
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final void ping() {
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final DebugInfo getDebugInfo() {
            DebugInfo info = new DebugInfo();
            info.pid = HidlSupport.getPidIfSharable();
            info.ptr = 0L;
            info.arch = 0;
            return info;
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final void notifySyspropsChanged() {
            HwBinder.enableInstrumentation();
        }

        @Override // vendor.vivo.hardware.vgnss.V1_0.IVgnssCallback, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final boolean unlinkToDeath(IHwBinder.DeathRecipient recipient) {
            return true;
        }

        public IHwInterface queryLocalInterface(String descriptor) {
            if (IVgnssCallback.kInterfaceName.equals(descriptor)) {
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
                    _hidl_request.enforceInterface(IVgnssCallback.kInterfaceName);
                    int id = _hidl_request.readInt32();
                    int state = _hidl_request.readInt32();
                    double lat = _hidl_request.readDouble();
                    double lon = _hidl_request.readDouble();
                    geofenceRoundCb(id, state, lat, lon);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 2:
                    _hidl_request.enforceInterface(IVgnssCallback.kInterfaceName);
                    int id2 = _hidl_request.readInt32();
                    int state2 = _hidl_request.readInt32();
                    double lat2 = _hidl_request.readDouble();
                    double lon2 = _hidl_request.readDouble();
                    geofencePolygonCb(id2, state2, lat2, lon2);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 3:
                    _hidl_request.enforceInterface(IVgnssCallback.kInterfaceName);
                    CallbackWifiList callback_list = new CallbackWifiList();
                    callback_list.readFromParcel(_hidl_request);
                    geofenceWifiCb(callback_list);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 4:
                    _hidl_request.enforceInterface(IVgnssCallback.kInterfaceName);
                    int row = _hidl_request.readInt32();
                    int col = _hidl_request.readInt32();
                    int zoom = _hidl_request.readInt32();
                    int row2 = _hidl_request.readInt32();
                    int col2 = _hidl_request.readInt32();
                    int zoom2 = _hidl_request.readInt32();
                    scpRequestUpdate(row, col, zoom, row2, col2, zoom2);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 5:
                    _hidl_request.enforceInterface(IVgnssCallback.kInterfaceName);
                    int fail_request_reason = _hidl_request.readInt32();
                    scpLocFailRequestUpdate(fail_request_reason);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 6:
                    _hidl_request.enforceInterface(IVgnssCallback.kInterfaceName);
                    int ready = _hidl_request.readInt32();
                    dramReady(ready);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 7:
                    _hidl_request.enforceInterface(IVgnssCallback.kInterfaceName);
                    int age = _hidl_request.readInt32();
                    int type = _hidl_request.readInt32();
                    double lat3 = _hidl_request.readDouble();
                    double lon3 = _hidl_request.readDouble();
                    reportScpLocation(age, type, lat3, lon3);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 8:
                    _hidl_request.enforceInterface(IVgnssCallback.kInterfaceName);
                    int state3 = _hidl_request.readInt32();
                    reportScpResetStatus(state3);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 9:
                    _hidl_request.enforceInterface(IVgnssCallback.kInterfaceName);
                    long timestamp = _hidl_request.readInt64();
                    int ext_type = _hidl_request.readInt32();
                    int ext_cause = _hidl_request.readInt32();
                    scpReportVCodeException(timestamp, ext_type, ext_cause);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 10:
                    _hidl_request.enforceInterface(IVgnssCallback.kInterfaceName);
                    ScpVCodeScanData scan_data = new ScpVCodeScanData();
                    scan_data.readFromParcel(_hidl_request);
                    scpReportVCodeScan(scan_data);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 11:
                    _hidl_request.enforceInterface(IVgnssCallback.kInterfaceName);
                    long timestamp2 = _hidl_request.readInt64();
                    int op = _hidl_request.readInt32();
                    int write_status = _hidl_request.readInt32();
                    scpReportVCodeDram(timestamp2, op, write_status);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 12:
                    _hidl_request.enforceInterface(IVgnssCallback.kInterfaceName);
                    long timestamp3 = _hidl_request.readInt64();
                    int fence_type = _hidl_request.readInt32();
                    int trigger_type = _hidl_request.readInt32();
                    int loc_source = _hidl_request.readInt32();
                    int wifi_source = _hidl_request.readInt32();
                    scpRerpotVCodeTrigger(timestamp3, fence_type, trigger_type, loc_source, wifi_source);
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
