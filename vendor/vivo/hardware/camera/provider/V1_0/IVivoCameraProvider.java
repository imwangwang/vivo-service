package vendor.vivo.hardware.camera.provider.V1_0;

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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Objects;
import vendor.vivo.hardware.camera.jpegencoder.V1_0.IJpegEncoder;
import vendor.vivo.hardware.camera.vif.V1_0.ICameraPAPCallback;
import vendor.vivo.hardware.camera.vif.V1_0.ICameraVIF;
import vendor.vivo.hardware.camera.vif.V1_0.ICameraVIFCallback;
import vendor.vivo.hardware.camera.vif3ainfotransmitter.V1_0.IVIF3AInfoCallback;
import vendor.vivo.hardware.camera.vif3ainfotransmitter.V1_0.IVIF3AInfoCallbackToHAL;
import vendor.vivo.hardware.camera.vivodevice.V1_0.IVivoCameraDevice;
import vendor.vivo.hardware.camera.vivodevice.V1_0.IVivoCameraDeviceCallback;
import vendor.vivo.hardware.camera.vivopostproc.V1_0.IVivoPostProc;
import vendor.vivo.hardware.camera.vivoreprocess.V1_0.IVivoReprocessModule;
import vendor.vivoservices.x.com.google.common.base.Ascii;

/* loaded from: classes.dex */
public interface IVivoCameraProvider extends IBase {
    public static final String kInterfaceName = "vendor.vivo.hardware.camera.provider@1.0::IVivoCameraProvider";

    @FunctionalInterface
    public interface submitCallback {
        void onValues(ArrayList<Byte> arrayList, ArrayList<NativeHandle> arrayList2);
    }

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    IHwBinder asBinder();

    int closeCamera(int i) throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    void debug(NativeHandle nativeHandle, ArrayList<String> arrayList) throws RemoteException;

    String getAttentionResult() throws RemoteException;

    String getBestFaceResult() throws RemoteException;

    ArrayList<Byte> getCameraCaptureData(int i) throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    DebugInfo getDebugInfo() throws RemoteException;

    String getDistanceResult() throws RemoteException;

    eisCrop getEisCropRegion() throws RemoteException;

    String getEyeGazeResult() throws RemoteException;

    String getFatigueResult() throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    ArrayList<byte[]> getHashChain() throws RemoteException;

    IJpegEncoder getJpegInterface_V1_X() throws RemoteException;

    satCrop getSatCropRegion() throws RemoteException;

    IVIF3AInfoCallback getVIF3AInfoCallback() throws RemoteException;

    int getVersion() throws RemoteException;

    ICameraVIF getVifInterface_V1_X(ICameraVIFCallback iCameraVIFCallback) throws RemoteException;

    IVivoCameraDevice getVivoCameraDevice() throws RemoteException;

    ICameraVIF getVivoCameraVIF() throws RemoteException;

    IVivoCameraDevice getVivoDeviceInterface_V1_X(IVivoCameraDeviceCallback iVivoCameraDeviceCallback) throws RemoteException;

    IVivoPostProc getVivoPostProcInterface_V1_X() throws RemoteException;

    IVivoReprocessModule getVivoReprocessModule_V1_X() throws RemoteException;

    String getcameratype(long j) throws RemoteException;

    ois_lens_info_buf getoisdata(int i) throws RemoteException;

    int getparam(int i) throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    ArrayList<String> interfaceChain() throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    String interfaceDescriptor() throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    boolean linkToDeath(IHwBinder.DeathRecipient deathRecipient, long j) throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    void notifySyspropsChanged() throws RemoteException;

    int openCamera(int i, ArrayList<Byte> arrayList) throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    void ping() throws RemoteException;

    void setCameraCaptureData(int i, ArrayList<Byte> arrayList) throws RemoteException;

    int setCameraStatus(int i, int i2) throws RemoteException;

    int setEisCropRegion(eisCrop eiscrop) throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    void setHALInstrumentation() throws RemoteException;

    int setPAPCallback(ICameraPAPCallback iCameraPAPCallback) throws RemoteException;

    int setSatCropRegion(satCrop satcrop) throws RemoteException;

    void setVIF3AInfoCallback(IVIF3AInfoCallback iVIF3AInfoCallback) throws RemoteException;

    void setVIF3AInfoCallbackForHAL(IVIF3AInfoCallbackToHAL iVIF3AInfoCallbackToHAL) throws RemoteException;

    int setcameratype(long j, String str) throws RemoteException;

    int setoisdata(ois_lens_info_buf ois_lens_info_bufVar, int i) throws RemoteException;

    int setparam(int i, int i2) throws RemoteException;

    void submit(ArrayList<Byte> arrayList, ArrayList<Byte> arrayList2, ArrayList<NativeHandle> arrayList3, submitCallback submitcallback) throws RemoteException;

    @Override // com.android.vivoservices.x.android.hidl.base.V1_0.IBase
    boolean unlinkToDeath(IHwBinder.DeathRecipient deathRecipient) throws RemoteException;

    static IVivoCameraProvider asInterface(IHwBinder binder) {
        if (binder == null) {
            return null;
        }
        IHwInterface iface = binder.queryLocalInterface(kInterfaceName);
        if (iface != null && (iface instanceof IVivoCameraProvider)) {
            return (IVivoCameraProvider) iface;
        }
        IVivoCameraProvider proxy = new Proxy(binder);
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

    static IVivoCameraProvider castFrom(IHwInterface iface) {
        if (iface == null) {
            return null;
        }
        return asInterface(iface.asBinder());
    }

    static IVivoCameraProvider getService(String serviceName, boolean retry) throws RemoteException {
        return asInterface(HwBinder.getService(kInterfaceName, serviceName, retry));
    }

    static IVivoCameraProvider getService(boolean retry) throws RemoteException {
        return getService(VivoMultiWindowConfig.KEY_DEFAULT, retry);
    }

    @Deprecated
    static IVivoCameraProvider getService(String serviceName) throws RemoteException {
        return asInterface(HwBinder.getService(kInterfaceName, serviceName));
    }

    @Deprecated
    static IVivoCameraProvider getService() throws RemoteException {
        return getService(VivoMultiWindowConfig.KEY_DEFAULT);
    }

    public static final class ois_lens_info {
        public long fcount = 0;
        public long frame_id = 0;
        public long timestampboot = 0;
        public byte validnum = 0;
        public short[] ic_timecount = new short[11];
        public float[] hallx = new float[11];
        public float[] hally = new float[11];

        public final boolean equals(Object otherObject) {
            if (this == otherObject) {
                return true;
            }
            if (otherObject == null || otherObject.getClass() != ois_lens_info.class) {
                return false;
            }
            ois_lens_info other = (ois_lens_info) otherObject;
            if (this.fcount == other.fcount && this.frame_id == other.frame_id && this.timestampboot == other.timestampboot && this.validnum == other.validnum && HidlSupport.deepEquals(this.ic_timecount, other.ic_timecount) && HidlSupport.deepEquals(this.hallx, other.hallx) && HidlSupport.deepEquals(this.hally, other.hally)) {
                return true;
            }
            return false;
        }

        public final int hashCode() {
            return Objects.hash(Integer.valueOf(HidlSupport.deepHashCode(Long.valueOf(this.fcount))), Integer.valueOf(HidlSupport.deepHashCode(Long.valueOf(this.frame_id))), Integer.valueOf(HidlSupport.deepHashCode(Long.valueOf(this.timestampboot))), Integer.valueOf(HidlSupport.deepHashCode(Byte.valueOf(this.validnum))), Integer.valueOf(HidlSupport.deepHashCode(this.ic_timecount)), Integer.valueOf(HidlSupport.deepHashCode(this.hallx)), Integer.valueOf(HidlSupport.deepHashCode(this.hally)));
        }

        public final String toString() {
            return "{.fcount = " + this.fcount + ", .frame_id = " + this.frame_id + ", .timestampboot = " + this.timestampboot + ", .validnum = " + ((int) this.validnum) + ", .ic_timecount = " + Arrays.toString(this.ic_timecount) + ", .hallx = " + Arrays.toString(this.hallx) + ", .hally = " + Arrays.toString(this.hally) + "}";
        }

        public final void readFromParcel(HwParcel parcel) {
            HwBlob blob = parcel.readBuffer(136L);
            readEmbeddedFromParcel(parcel, blob, 0L);
        }

        public static final ArrayList<ois_lens_info> readVectorFromParcel(HwParcel parcel) {
            ArrayList<ois_lens_info> _hidl_vec = new ArrayList<>();
            HwBlob _hidl_blob = parcel.readBuffer(16L);
            int _hidl_vec_size = _hidl_blob.getInt32(8L);
            HwBlob childBlob = parcel.readEmbeddedBuffer(_hidl_vec_size * 136, _hidl_blob.handle(), 0L, true);
            _hidl_vec.clear();
            for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                ois_lens_info _hidl_vec_element = new ois_lens_info();
                _hidl_vec_element.readEmbeddedFromParcel(parcel, childBlob, _hidl_index_0 * 136);
                _hidl_vec.add(_hidl_vec_element);
            }
            return _hidl_vec;
        }

        public final void readEmbeddedFromParcel(HwParcel parcel, HwBlob _hidl_blob, long _hidl_offset) {
            this.fcount = _hidl_blob.getInt64(0 + _hidl_offset);
            this.frame_id = _hidl_blob.getInt64(8 + _hidl_offset);
            this.timestampboot = _hidl_blob.getInt64(16 + _hidl_offset);
            this.validnum = _hidl_blob.getInt8(24 + _hidl_offset);
            long _hidl_array_offset_0 = 26 + _hidl_offset;
            _hidl_blob.copyToInt16Array(_hidl_array_offset_0, this.ic_timecount, 11);
            long _hidl_array_offset_02 = 48 + _hidl_offset;
            _hidl_blob.copyToFloatArray(_hidl_array_offset_02, this.hallx, 11);
            long _hidl_array_offset_03 = 92 + _hidl_offset;
            _hidl_blob.copyToFloatArray(_hidl_array_offset_03, this.hally, 11);
        }

        public final void writeToParcel(HwParcel parcel) {
            HwBlob _hidl_blob = new HwBlob(136);
            writeEmbeddedToBlob(_hidl_blob, 0L);
            parcel.writeBuffer(_hidl_blob);
        }

        public static final void writeVectorToParcel(HwParcel parcel, ArrayList<ois_lens_info> _hidl_vec) {
            HwBlob _hidl_blob = new HwBlob(16);
            int _hidl_vec_size = _hidl_vec.size();
            _hidl_blob.putInt32(8L, _hidl_vec_size);
            _hidl_blob.putBool(12L, false);
            HwBlob childBlob = new HwBlob(_hidl_vec_size * 136);
            for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                _hidl_vec.get(_hidl_index_0).writeEmbeddedToBlob(childBlob, _hidl_index_0 * 136);
            }
            _hidl_blob.putBlob(0L, childBlob);
            parcel.writeBuffer(_hidl_blob);
        }

        public final void writeEmbeddedToBlob(HwBlob _hidl_blob, long _hidl_offset) {
            _hidl_blob.putInt64(0 + _hidl_offset, this.fcount);
            _hidl_blob.putInt64(8 + _hidl_offset, this.frame_id);
            _hidl_blob.putInt64(16 + _hidl_offset, this.timestampboot);
            _hidl_blob.putInt8(24 + _hidl_offset, this.validnum);
            long _hidl_array_offset_0 = 26 + _hidl_offset;
            short[] _hidl_array_item_0 = this.ic_timecount;
            if (_hidl_array_item_0 == null || _hidl_array_item_0.length != 11) {
                throw new IllegalArgumentException("Array element is not of the expected length");
            }
            _hidl_blob.putInt16Array(_hidl_array_offset_0, _hidl_array_item_0);
            long _hidl_array_offset_02 = 48 + _hidl_offset;
            float[] _hidl_array_item_02 = this.hallx;
            if (_hidl_array_item_02 == null || _hidl_array_item_02.length != 11) {
                throw new IllegalArgumentException("Array element is not of the expected length");
            }
            _hidl_blob.putFloatArray(_hidl_array_offset_02, _hidl_array_item_02);
            long _hidl_array_offset_03 = 92 + _hidl_offset;
            float[] _hidl_array_item_03 = this.hally;
            if (_hidl_array_item_03 == null || _hidl_array_item_03.length != 11) {
                throw new IllegalArgumentException("Array element is not of the expected length");
            }
            _hidl_blob.putFloatArray(_hidl_array_offset_03, _hidl_array_item_03);
        }
    }

    public static final class ois_lens_info_buf {
        public byte insertidx = 0;
        public ois_lens_info[] buf = new ois_lens_info[8];

        public final boolean equals(Object otherObject) {
            if (this == otherObject) {
                return true;
            }
            if (otherObject == null || otherObject.getClass() != ois_lens_info_buf.class) {
                return false;
            }
            ois_lens_info_buf other = (ois_lens_info_buf) otherObject;
            if (this.insertidx == other.insertidx && HidlSupport.deepEquals(this.buf, other.buf)) {
                return true;
            }
            return false;
        }

        public final int hashCode() {
            return Objects.hash(Integer.valueOf(HidlSupport.deepHashCode(Byte.valueOf(this.insertidx))), Integer.valueOf(HidlSupport.deepHashCode(this.buf)));
        }

        public final String toString() {
            return "{.insertidx = " + ((int) this.insertidx) + ", .buf = " + Arrays.toString(this.buf) + "}";
        }

        public final void readFromParcel(HwParcel parcel) {
            HwBlob blob = parcel.readBuffer(1096L);
            readEmbeddedFromParcel(parcel, blob, 0L);
        }

        public static final ArrayList<ois_lens_info_buf> readVectorFromParcel(HwParcel parcel) {
            ArrayList<ois_lens_info_buf> _hidl_vec = new ArrayList<>();
            HwBlob _hidl_blob = parcel.readBuffer(16L);
            int _hidl_vec_size = _hidl_blob.getInt32(8L);
            HwBlob childBlob = parcel.readEmbeddedBuffer(_hidl_vec_size * 1096, _hidl_blob.handle(), 0L, true);
            _hidl_vec.clear();
            for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                ois_lens_info_buf _hidl_vec_element = new ois_lens_info_buf();
                _hidl_vec_element.readEmbeddedFromParcel(parcel, childBlob, _hidl_index_0 * 1096);
                _hidl_vec.add(_hidl_vec_element);
            }
            return _hidl_vec;
        }

        public final void readEmbeddedFromParcel(HwParcel parcel, HwBlob _hidl_blob, long _hidl_offset) {
            this.insertidx = _hidl_blob.getInt8(0 + _hidl_offset);
            long _hidl_array_offset_0 = 8 + _hidl_offset;
            for (int _hidl_index_0_0 = 0; _hidl_index_0_0 < 8; _hidl_index_0_0++) {
                this.buf[_hidl_index_0_0] = new ois_lens_info();
                this.buf[_hidl_index_0_0].readEmbeddedFromParcel(parcel, _hidl_blob, _hidl_array_offset_0);
                _hidl_array_offset_0 += 136;
            }
        }

        public final void writeToParcel(HwParcel parcel) {
            HwBlob _hidl_blob = new HwBlob(1096);
            writeEmbeddedToBlob(_hidl_blob, 0L);
            parcel.writeBuffer(_hidl_blob);
        }

        public static final void writeVectorToParcel(HwParcel parcel, ArrayList<ois_lens_info_buf> _hidl_vec) {
            HwBlob _hidl_blob = new HwBlob(16);
            int _hidl_vec_size = _hidl_vec.size();
            _hidl_blob.putInt32(8L, _hidl_vec_size);
            _hidl_blob.putBool(12L, false);
            HwBlob childBlob = new HwBlob(_hidl_vec_size * 1096);
            for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                _hidl_vec.get(_hidl_index_0).writeEmbeddedToBlob(childBlob, _hidl_index_0 * 1096);
            }
            _hidl_blob.putBlob(0L, childBlob);
            parcel.writeBuffer(_hidl_blob);
        }

        public final void writeEmbeddedToBlob(HwBlob _hidl_blob, long _hidl_offset) {
            _hidl_blob.putInt8(0 + _hidl_offset, this.insertidx);
            long _hidl_array_offset_0 = 8 + _hidl_offset;
            for (int _hidl_index_0_0 = 0; _hidl_index_0_0 < 8; _hidl_index_0_0++) {
                this.buf[_hidl_index_0_0].writeEmbeddedToBlob(_hidl_blob, _hidl_array_offset_0);
                _hidl_array_offset_0 += 136;
            }
        }
    }

    public static final class eisCrop {
        public int left = 0;
        public int top = 0;
        public int width = 0;
        public int height = 0;
        public int eisInputSizeW = 0;
        public int eisInputSizeH = 0;

        public final boolean equals(Object otherObject) {
            if (this == otherObject) {
                return true;
            }
            if (otherObject == null || otherObject.getClass() != eisCrop.class) {
                return false;
            }
            eisCrop other = (eisCrop) otherObject;
            if (this.left == other.left && this.top == other.top && this.width == other.width && this.height == other.height && this.eisInputSizeW == other.eisInputSizeW && this.eisInputSizeH == other.eisInputSizeH) {
                return true;
            }
            return false;
        }

        public final int hashCode() {
            return Objects.hash(Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.left))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.top))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.width))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.height))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.eisInputSizeW))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.eisInputSizeH))));
        }

        public final String toString() {
            return "{.left = " + this.left + ", .top = " + this.top + ", .width = " + this.width + ", .height = " + this.height + ", .eisInputSizeW = " + this.eisInputSizeW + ", .eisInputSizeH = " + this.eisInputSizeH + "}";
        }

        public final void readFromParcel(HwParcel parcel) {
            HwBlob blob = parcel.readBuffer(24L);
            readEmbeddedFromParcel(parcel, blob, 0L);
        }

        public static final ArrayList<eisCrop> readVectorFromParcel(HwParcel parcel) {
            ArrayList<eisCrop> _hidl_vec = new ArrayList<>();
            HwBlob _hidl_blob = parcel.readBuffer(16L);
            int _hidl_vec_size = _hidl_blob.getInt32(8L);
            HwBlob childBlob = parcel.readEmbeddedBuffer(_hidl_vec_size * 24, _hidl_blob.handle(), 0L, true);
            _hidl_vec.clear();
            for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                eisCrop _hidl_vec_element = new eisCrop();
                _hidl_vec_element.readEmbeddedFromParcel(parcel, childBlob, _hidl_index_0 * 24);
                _hidl_vec.add(_hidl_vec_element);
            }
            return _hidl_vec;
        }

        public final void readEmbeddedFromParcel(HwParcel parcel, HwBlob _hidl_blob, long _hidl_offset) {
            this.left = _hidl_blob.getInt32(0 + _hidl_offset);
            this.top = _hidl_blob.getInt32(4 + _hidl_offset);
            this.width = _hidl_blob.getInt32(8 + _hidl_offset);
            this.height = _hidl_blob.getInt32(12 + _hidl_offset);
            this.eisInputSizeW = _hidl_blob.getInt32(16 + _hidl_offset);
            this.eisInputSizeH = _hidl_blob.getInt32(20 + _hidl_offset);
        }

        public final void writeToParcel(HwParcel parcel) {
            HwBlob _hidl_blob = new HwBlob(24);
            writeEmbeddedToBlob(_hidl_blob, 0L);
            parcel.writeBuffer(_hidl_blob);
        }

        public static final void writeVectorToParcel(HwParcel parcel, ArrayList<eisCrop> _hidl_vec) {
            HwBlob _hidl_blob = new HwBlob(16);
            int _hidl_vec_size = _hidl_vec.size();
            _hidl_blob.putInt32(8L, _hidl_vec_size);
            _hidl_blob.putBool(12L, false);
            HwBlob childBlob = new HwBlob(_hidl_vec_size * 24);
            for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                _hidl_vec.get(_hidl_index_0).writeEmbeddedToBlob(childBlob, _hidl_index_0 * 24);
            }
            _hidl_blob.putBlob(0L, childBlob);
            parcel.writeBuffer(_hidl_blob);
        }

        public final void writeEmbeddedToBlob(HwBlob _hidl_blob, long _hidl_offset) {
            _hidl_blob.putInt32(0 + _hidl_offset, this.left);
            _hidl_blob.putInt32(4 + _hidl_offset, this.top);
            _hidl_blob.putInt32(8 + _hidl_offset, this.width);
            _hidl_blob.putInt32(12 + _hidl_offset, this.height);
            _hidl_blob.putInt32(16 + _hidl_offset, this.eisInputSizeW);
            _hidl_blob.putInt32(20 + _hidl_offset, this.eisInputSizeH);
        }
    }

    public static final class satCrop {
        public int left = 0;
        public int top = 0;
        public int width = 0;
        public int height = 0;
        public int shiftX = 0;
        public int shiftY = 0;

        public final boolean equals(Object otherObject) {
            if (this == otherObject) {
                return true;
            }
            if (otherObject == null || otherObject.getClass() != satCrop.class) {
                return false;
            }
            satCrop other = (satCrop) otherObject;
            if (this.left == other.left && this.top == other.top && this.width == other.width && this.height == other.height && this.shiftX == other.shiftX && this.shiftY == other.shiftY) {
                return true;
            }
            return false;
        }

        public final int hashCode() {
            return Objects.hash(Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.left))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.top))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.width))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.height))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.shiftX))), Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.shiftY))));
        }

        public final String toString() {
            return "{.left = " + this.left + ", .top = " + this.top + ", .width = " + this.width + ", .height = " + this.height + ", .shiftX = " + this.shiftX + ", .shiftY = " + this.shiftY + "}";
        }

        public final void readFromParcel(HwParcel parcel) {
            HwBlob blob = parcel.readBuffer(24L);
            readEmbeddedFromParcel(parcel, blob, 0L);
        }

        public static final ArrayList<satCrop> readVectorFromParcel(HwParcel parcel) {
            ArrayList<satCrop> _hidl_vec = new ArrayList<>();
            HwBlob _hidl_blob = parcel.readBuffer(16L);
            int _hidl_vec_size = _hidl_blob.getInt32(8L);
            HwBlob childBlob = parcel.readEmbeddedBuffer(_hidl_vec_size * 24, _hidl_blob.handle(), 0L, true);
            _hidl_vec.clear();
            for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                satCrop _hidl_vec_element = new satCrop();
                _hidl_vec_element.readEmbeddedFromParcel(parcel, childBlob, _hidl_index_0 * 24);
                _hidl_vec.add(_hidl_vec_element);
            }
            return _hidl_vec;
        }

        public final void readEmbeddedFromParcel(HwParcel parcel, HwBlob _hidl_blob, long _hidl_offset) {
            this.left = _hidl_blob.getInt32(0 + _hidl_offset);
            this.top = _hidl_blob.getInt32(4 + _hidl_offset);
            this.width = _hidl_blob.getInt32(8 + _hidl_offset);
            this.height = _hidl_blob.getInt32(12 + _hidl_offset);
            this.shiftX = _hidl_blob.getInt32(16 + _hidl_offset);
            this.shiftY = _hidl_blob.getInt32(20 + _hidl_offset);
        }

        public final void writeToParcel(HwParcel parcel) {
            HwBlob _hidl_blob = new HwBlob(24);
            writeEmbeddedToBlob(_hidl_blob, 0L);
            parcel.writeBuffer(_hidl_blob);
        }

        public static final void writeVectorToParcel(HwParcel parcel, ArrayList<satCrop> _hidl_vec) {
            HwBlob _hidl_blob = new HwBlob(16);
            int _hidl_vec_size = _hidl_vec.size();
            _hidl_blob.putInt32(8L, _hidl_vec_size);
            _hidl_blob.putBool(12L, false);
            HwBlob childBlob = new HwBlob(_hidl_vec_size * 24);
            for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
                _hidl_vec.get(_hidl_index_0).writeEmbeddedToBlob(childBlob, _hidl_index_0 * 24);
            }
            _hidl_blob.putBlob(0L, childBlob);
            parcel.writeBuffer(_hidl_blob);
        }

        public final void writeEmbeddedToBlob(HwBlob _hidl_blob, long _hidl_offset) {
            _hidl_blob.putInt32(0 + _hidl_offset, this.left);
            _hidl_blob.putInt32(4 + _hidl_offset, this.top);
            _hidl_blob.putInt32(8 + _hidl_offset, this.width);
            _hidl_blob.putInt32(12 + _hidl_offset, this.height);
            _hidl_blob.putInt32(16 + _hidl_offset, this.shiftX);
            _hidl_blob.putInt32(20 + _hidl_offset, this.shiftY);
        }
    }

    public static final class Proxy implements IVivoCameraProvider {
        private IHwBinder mRemote;

        public Proxy(IHwBinder remote) {
            this.mRemote = (IHwBinder) Objects.requireNonNull(remote);
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public IHwBinder asBinder() {
            return this.mRemote;
        }

        public String toString() {
            try {
                return interfaceDescriptor() + "@Proxy";
            } catch (RemoteException e) {
                return "[class or subclass of vendor.vivo.hardware.camera.provider@1.0::IVivoCameraProvider]@Proxy";
            }
        }

        public final boolean equals(Object other) {
            return HidlSupport.interfacesEqual(this, other);
        }

        public final int hashCode() {
            return asBinder().hashCode();
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public int getVersion() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(1, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_version = _hidl_reply.readInt32();
                return _hidl_out_version;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public ICameraVIF getVifInterface_V1_X(ICameraVIFCallback callback) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            _hidl_request.writeStrongBinder(callback == null ? null : callback.asBinder());
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(2, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                ICameraVIF _hidl_out_vif = ICameraVIF.asInterface(_hidl_reply.readStrongBinder());
                return _hidl_out_vif;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public int setPAPCallback(ICameraPAPCallback callback) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            _hidl_request.writeStrongBinder(callback == null ? null : callback.asBinder());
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

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public void submit(ArrayList<Byte> cmd, ArrayList<Byte> data, ArrayList<NativeHandle> nativeHandles, submitCallback _hidl_cb) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            _hidl_request.writeInt8Vector(cmd);
            _hidl_request.writeInt8Vector(data);
            _hidl_request.writeNativeHandleVector(nativeHandles);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(4, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                ArrayList<Byte> _hidl_out_ret = _hidl_reply.readInt8Vector();
                ArrayList<NativeHandle> _hidl_out_resultNativeHandles = _hidl_reply.readNativeHandleVector();
                _hidl_cb.onValues(_hidl_out_ret, _hidl_out_resultNativeHandles);
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public IVivoCameraDevice getVivoDeviceInterface_V1_X(IVivoCameraDeviceCallback callback) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            _hidl_request.writeStrongBinder(callback == null ? null : callback.asBinder());
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(5, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                IVivoCameraDevice _hidl_out_vivodevice = IVivoCameraDevice.asInterface(_hidl_reply.readStrongBinder());
                return _hidl_out_vivodevice;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public ICameraVIF getVivoCameraVIF() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(6, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                ICameraVIF _hidl_out_vif = ICameraVIF.asInterface(_hidl_reply.readStrongBinder());
                return _hidl_out_vif;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public IVivoCameraDevice getVivoCameraDevice() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(7, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                IVivoCameraDevice _hidl_out_vivodevice = IVivoCameraDevice.asInterface(_hidl_reply.readStrongBinder());
                return _hidl_out_vivodevice;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public int setparam(int tag, int param) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            _hidl_request.writeInt32(tag);
            _hidl_request.writeInt32(param);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(8, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_ret = _hidl_reply.readInt32();
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public int getparam(int tag) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            _hidl_request.writeInt32(tag);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(9, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_ret = _hidl_reply.readInt32();
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public int setcameratype(long timestamp, String cameratype) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            _hidl_request.writeInt64(timestamp);
            _hidl_request.writeString(cameratype);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(10, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_ret = _hidl_reply.readInt32();
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public String getcameratype(long timestamp) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            _hidl_request.writeInt64(timestamp);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(11, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                String _hidl_out_ret = _hidl_reply.readString();
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public int setoisdata(ois_lens_info_buf oisdata, int cameraId) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            oisdata.writeToParcel(_hidl_request);
            _hidl_request.writeInt32(cameraId);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(12, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_ret = _hidl_reply.readInt32();
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public ois_lens_info_buf getoisdata(int cameraId) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            _hidl_request.writeInt32(cameraId);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(13, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                ois_lens_info_buf _hidl_out_ret = new ois_lens_info_buf();
                _hidl_out_ret.readFromParcel(_hidl_reply);
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public int setSatCropRegion(satCrop satRect) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            satRect.writeToParcel(_hidl_request);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(14, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_ret = _hidl_reply.readInt32();
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public satCrop getSatCropRegion() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(15, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                satCrop _hidl_out_satRect = new satCrop();
                _hidl_out_satRect.readFromParcel(_hidl_reply);
                return _hidl_out_satRect;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public int setEisCropRegion(eisCrop eisRect) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            eisRect.writeToParcel(_hidl_request);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(16, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_ret = _hidl_reply.readInt32();
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public eisCrop getEisCropRegion() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(17, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                eisCrop _hidl_out_eisRect = new eisCrop();
                _hidl_out_eisRect.readFromParcel(_hidl_reply);
                return _hidl_out_eisRect;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public void setVIF3AInfoCallback(IVIF3AInfoCallback callback) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            _hidl_request.writeStrongBinder(callback == null ? null : callback.asBinder());
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(18, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public IVIF3AInfoCallback getVIF3AInfoCallback() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(19, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                IVIF3AInfoCallback _hidl_out_callback = IVIF3AInfoCallback.asInterface(_hidl_reply.readStrongBinder());
                return _hidl_out_callback;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public void setVIF3AInfoCallbackForHAL(IVIF3AInfoCallbackToHAL callback) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            _hidl_request.writeStrongBinder(callback == null ? null : callback.asBinder());
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(20, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public IVivoReprocessModule getVivoReprocessModule_V1_X() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(21, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                IVivoReprocessModule _hidl_out_reprocessModule = IVivoReprocessModule.asInterface(_hidl_reply.readStrongBinder());
                return _hidl_out_reprocessModule;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public IJpegEncoder getJpegInterface_V1_X() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(22, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                IJpegEncoder _hidl_out_jpegencoder = IJpegEncoder.asInterface(_hidl_reply.readStrongBinder());
                return _hidl_out_jpegencoder;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public IVivoPostProc getVivoPostProcInterface_V1_X() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(23, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                IVivoPostProc _hidl_out_postproc = IVivoPostProc.asInterface(_hidl_reply.readStrongBinder());
                return _hidl_out_postproc;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public String getBestFaceResult() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(24, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                String _hidl_out_ret = _hidl_reply.readString();
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public String getEyeGazeResult() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(25, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                String _hidl_out_ret = _hidl_reply.readString();
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public String getFatigueResult() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(26, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                String _hidl_out_ret = _hidl_reply.readString();
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public String getAttentionResult() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(27, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                String _hidl_out_ret = _hidl_reply.readString();
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public String getDistanceResult() throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(28, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                String _hidl_out_ret = _hidl_reply.readString();
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public int setCameraStatus(int type, int value) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            _hidl_request.writeInt32(type);
            _hidl_request.writeInt32(value);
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

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public void setCameraCaptureData(int key, ArrayList<Byte> cameraCaptureData) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            _hidl_request.writeInt32(key);
            _hidl_request.writeInt8Vector(cameraCaptureData);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(30, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public ArrayList<Byte> getCameraCaptureData(int key) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            _hidl_request.writeInt32(key);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(31, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                ArrayList<Byte> _hidl_out_cameraCaptureData = _hidl_reply.readInt8Vector();
                return _hidl_out_cameraCaptureData;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public int openCamera(int logicalCameraId, ArrayList<Byte> sessionParams) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            _hidl_request.writeInt32(logicalCameraId);
            _hidl_request.writeInt8Vector(sessionParams);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(32, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_ret = _hidl_reply.readInt32();
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider
        public int closeCamera(int logicalCameraId) throws RemoteException {
            HwParcel _hidl_request = new HwParcel();
            _hidl_request.writeInterfaceToken(IVivoCameraProvider.kInterfaceName);
            _hidl_request.writeInt32(logicalCameraId);
            HwParcel _hidl_reply = new HwParcel();
            try {
                this.mRemote.transact(33, _hidl_request, _hidl_reply, 0);
                _hidl_reply.verifySuccess();
                _hidl_request.releaseTemporaryStorage();
                int _hidl_out_ret = _hidl_reply.readInt32();
                return _hidl_out_ret;
            } finally {
                _hidl_reply.release();
            }
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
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

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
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

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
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

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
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

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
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

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public boolean linkToDeath(IHwBinder.DeathRecipient recipient, long cookie) throws RemoteException {
            return this.mRemote.linkToDeath(recipient, cookie);
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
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

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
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

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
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

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public boolean unlinkToDeath(IHwBinder.DeathRecipient recipient) throws RemoteException {
            return this.mRemote.unlinkToDeath(recipient);
        }
    }

    public static abstract class Stub extends HwBinder implements IVivoCameraProvider {
        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public IHwBinder asBinder() {
            return this;
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final ArrayList<String> interfaceChain() {
            return new ArrayList<>(Arrays.asList(IVivoCameraProvider.kInterfaceName, IBase.kInterfaceName));
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public void debug(NativeHandle fd, ArrayList<String> options) {
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final String interfaceDescriptor() {
            return IVivoCameraProvider.kInterfaceName;
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final ArrayList<byte[]> getHashChain() {
            return new ArrayList<>(Arrays.asList(new byte[]{0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}, new byte[]{-20, Ascii.DEL, -41, -98, -48, 45, -6, -123, -68, 73, -108, 38, -83, -82, 62, -66, 35, -17, 5, 36, -13, -51, 105, 87, 19, -109, 36, -72, 59, Ascii.CAN, -54, 76}));
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final void setHALInstrumentation() {
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final boolean linkToDeath(IHwBinder.DeathRecipient recipient, long cookie) {
            return true;
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final void ping() {
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final DebugInfo getDebugInfo() {
            DebugInfo info = new DebugInfo();
            info.pid = HidlSupport.getPidIfSharable();
            info.ptr = 0L;
            info.arch = 0;
            return info;
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final void notifySyspropsChanged() {
            HwBinder.enableInstrumentation();
        }

        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider, com.android.vivoservices.x.android.hidl.base.V1_0.IBase
        public final boolean unlinkToDeath(IHwBinder.DeathRecipient recipient) {
            return true;
        }

        public IHwInterface queryLocalInterface(String descriptor) {
            if (IVivoCameraProvider.kInterfaceName.equals(descriptor)) {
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

        public void onTransact(int _hidl_code, HwParcel _hidl_request, final HwParcel _hidl_reply, int _hidl_flags) throws RemoteException {
            switch (_hidl_code) {
                case 1:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    int _hidl_out_version = getVersion();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_version);
                    _hidl_reply.send();
                    return;
                case 2:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    ICameraVIFCallback callback = ICameraVIFCallback.asInterface(_hidl_request.readStrongBinder());
                    ICameraVIF _hidl_out_vif = getVifInterface_V1_X(callback);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeStrongBinder(_hidl_out_vif != null ? _hidl_out_vif.asBinder() : null);
                    _hidl_reply.send();
                    return;
                case 3:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    ICameraPAPCallback callback2 = ICameraPAPCallback.asInterface(_hidl_request.readStrongBinder());
                    int _hidl_out_ret = setPAPCallback(callback2);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_ret);
                    _hidl_reply.send();
                    return;
                case 4:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    ArrayList<Byte> cmd = _hidl_request.readInt8Vector();
                    ArrayList<Byte> data = _hidl_request.readInt8Vector();
                    ArrayList<NativeHandle> nativeHandles = _hidl_request.readNativeHandleVector();
                    submit(cmd, data, nativeHandles, new submitCallback() { // from class: vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider.Stub.1
                        @Override // vendor.vivo.hardware.camera.provider.V1_0.IVivoCameraProvider.submitCallback
                        public void onValues(ArrayList<Byte> ret, ArrayList<NativeHandle> resultNativeHandles) {
                            _hidl_reply.writeStatus(0);
                            _hidl_reply.writeInt8Vector(ret);
                            _hidl_reply.writeNativeHandleVector(resultNativeHandles);
                            _hidl_reply.send();
                        }
                    });
                    return;
                case 5:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    IVivoCameraDeviceCallback callback3 = IVivoCameraDeviceCallback.asInterface(_hidl_request.readStrongBinder());
                    IVivoCameraDevice _hidl_out_vivodevice = getVivoDeviceInterface_V1_X(callback3);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeStrongBinder(_hidl_out_vivodevice != null ? _hidl_out_vivodevice.asBinder() : null);
                    _hidl_reply.send();
                    return;
                case 6:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    ICameraVIF _hidl_out_vif2 = getVivoCameraVIF();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeStrongBinder(_hidl_out_vif2 != null ? _hidl_out_vif2.asBinder() : null);
                    _hidl_reply.send();
                    return;
                case 7:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    IVivoCameraDevice _hidl_out_vivodevice2 = getVivoCameraDevice();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeStrongBinder(_hidl_out_vivodevice2 != null ? _hidl_out_vivodevice2.asBinder() : null);
                    _hidl_reply.send();
                    return;
                case 8:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    int tag = _hidl_request.readInt32();
                    int param = _hidl_request.readInt32();
                    int _hidl_out_ret2 = setparam(tag, param);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_ret2);
                    _hidl_reply.send();
                    return;
                case 9:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    int tag2 = _hidl_request.readInt32();
                    int _hidl_out_ret3 = getparam(tag2);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_ret3);
                    _hidl_reply.send();
                    return;
                case 10:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    long timestamp = _hidl_request.readInt64();
                    String cameratype = _hidl_request.readString();
                    int _hidl_out_ret4 = setcameratype(timestamp, cameratype);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_ret4);
                    _hidl_reply.send();
                    return;
                case 11:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    long timestamp2 = _hidl_request.readInt64();
                    String _hidl_out_ret5 = getcameratype(timestamp2);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeString(_hidl_out_ret5);
                    _hidl_reply.send();
                    return;
                case 12:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    ois_lens_info_buf oisdata = new ois_lens_info_buf();
                    oisdata.readFromParcel(_hidl_request);
                    int cameraId = _hidl_request.readInt32();
                    int _hidl_out_ret6 = setoisdata(oisdata, cameraId);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_ret6);
                    _hidl_reply.send();
                    return;
                case 13:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    int cameraId2 = _hidl_request.readInt32();
                    ois_lens_info_buf _hidl_out_ret7 = getoisdata(cameraId2);
                    _hidl_reply.writeStatus(0);
                    _hidl_out_ret7.writeToParcel(_hidl_reply);
                    _hidl_reply.send();
                    return;
                case 14:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    satCrop satRect = new satCrop();
                    satRect.readFromParcel(_hidl_request);
                    int _hidl_out_ret8 = setSatCropRegion(satRect);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_ret8);
                    _hidl_reply.send();
                    return;
                case 15:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    satCrop _hidl_out_satRect = getSatCropRegion();
                    _hidl_reply.writeStatus(0);
                    _hidl_out_satRect.writeToParcel(_hidl_reply);
                    _hidl_reply.send();
                    return;
                case 16:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    eisCrop eisRect = new eisCrop();
                    eisRect.readFromParcel(_hidl_request);
                    int _hidl_out_ret9 = setEisCropRegion(eisRect);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_ret9);
                    _hidl_reply.send();
                    return;
                case 17:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    eisCrop _hidl_out_eisRect = getEisCropRegion();
                    _hidl_reply.writeStatus(0);
                    _hidl_out_eisRect.writeToParcel(_hidl_reply);
                    _hidl_reply.send();
                    return;
                case 18:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    IVIF3AInfoCallback callback4 = IVIF3AInfoCallback.asInterface(_hidl_request.readStrongBinder());
                    setVIF3AInfoCallback(callback4);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 19:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    IVIF3AInfoCallback _hidl_out_callback = getVIF3AInfoCallback();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeStrongBinder(_hidl_out_callback != null ? _hidl_out_callback.asBinder() : null);
                    _hidl_reply.send();
                    return;
                case 20:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    IVIF3AInfoCallbackToHAL callback5 = IVIF3AInfoCallbackToHAL.asInterface(_hidl_request.readStrongBinder());
                    setVIF3AInfoCallbackForHAL(callback5);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 21:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    IVivoReprocessModule _hidl_out_reprocessModule = getVivoReprocessModule_V1_X();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeStrongBinder(_hidl_out_reprocessModule != null ? _hidl_out_reprocessModule.asBinder() : null);
                    _hidl_reply.send();
                    return;
                case 22:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    IJpegEncoder _hidl_out_jpegencoder = getJpegInterface_V1_X();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeStrongBinder(_hidl_out_jpegencoder != null ? _hidl_out_jpegencoder.asBinder() : null);
                    _hidl_reply.send();
                    return;
                case 23:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    IVivoPostProc _hidl_out_postproc = getVivoPostProcInterface_V1_X();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeStrongBinder(_hidl_out_postproc != null ? _hidl_out_postproc.asBinder() : null);
                    _hidl_reply.send();
                    return;
                case 24:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    String _hidl_out_ret10 = getBestFaceResult();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeString(_hidl_out_ret10);
                    _hidl_reply.send();
                    return;
                case 25:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    String _hidl_out_ret11 = getEyeGazeResult();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeString(_hidl_out_ret11);
                    _hidl_reply.send();
                    return;
                case 26:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    String _hidl_out_ret12 = getFatigueResult();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeString(_hidl_out_ret12);
                    _hidl_reply.send();
                    return;
                case 27:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    String _hidl_out_ret13 = getAttentionResult();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeString(_hidl_out_ret13);
                    _hidl_reply.send();
                    return;
                case 28:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    String _hidl_out_ret14 = getDistanceResult();
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeString(_hidl_out_ret14);
                    _hidl_reply.send();
                    return;
                case 29:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    int type = _hidl_request.readInt32();
                    int value = _hidl_request.readInt32();
                    int _hidl_out_ret15 = setCameraStatus(type, value);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_ret15);
                    _hidl_reply.send();
                    return;
                case 30:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    int key = _hidl_request.readInt32();
                    ArrayList<Byte> cameraCaptureData = _hidl_request.readInt8Vector();
                    setCameraCaptureData(key, cameraCaptureData);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.send();
                    return;
                case 31:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    int key2 = _hidl_request.readInt32();
                    ArrayList<Byte> _hidl_out_cameraCaptureData = getCameraCaptureData(key2);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt8Vector(_hidl_out_cameraCaptureData);
                    _hidl_reply.send();
                    return;
                case 32:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    int logicalCameraId = _hidl_request.readInt32();
                    ArrayList<Byte> sessionParams = _hidl_request.readInt8Vector();
                    int _hidl_out_ret16 = openCamera(logicalCameraId, sessionParams);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_ret16);
                    _hidl_reply.send();
                    return;
                case 33:
                    _hidl_request.enforceInterface(IVivoCameraProvider.kInterfaceName);
                    int logicalCameraId2 = _hidl_request.readInt32();
                    int _hidl_out_ret17 = closeCamera(logicalCameraId2);
                    _hidl_reply.writeStatus(0);
                    _hidl_reply.writeInt32(_hidl_out_ret17);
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
