package vendor.vivo.hardware.camera.provider.V1_0;

import android.os.HidlSupport;
import android.os.HwBlob;
import android.os.HwParcel;
import java.util.ArrayList;
import java.util.Objects;

/* loaded from: classes.dex */
public final class BestFaceResult {
    public int ret = 0;
    public float left = 0.0f;
    public float top = 0.0f;
    public float right = 0.0f;
    public float bottom = 0.0f;

    public final boolean equals(Object otherObject) {
        if (this == otherObject) {
            return true;
        }
        if (otherObject == null || otherObject.getClass() != BestFaceResult.class) {
            return false;
        }
        BestFaceResult other = (BestFaceResult) otherObject;
        if (this.ret == other.ret && this.left == other.left && this.top == other.top && this.right == other.right && this.bottom == other.bottom) {
            return true;
        }
        return false;
    }

    public final int hashCode() {
        return Objects.hash(Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.ret))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.left))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.top))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.right))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.bottom))));
    }

    public final String toString() {
        return "{.ret = " + this.ret + ", .left = " + this.left + ", .top = " + this.top + ", .right = " + this.right + ", .bottom = " + this.bottom + "}";
    }

    public final void readFromParcel(HwParcel parcel) {
        HwBlob blob = parcel.readBuffer(20L);
        readEmbeddedFromParcel(parcel, blob, 0L);
    }

    public static final ArrayList<BestFaceResult> readVectorFromParcel(HwParcel parcel) {
        ArrayList<BestFaceResult> _hidl_vec = new ArrayList<>();
        HwBlob _hidl_blob = parcel.readBuffer(16L);
        int _hidl_vec_size = _hidl_blob.getInt32(8L);
        HwBlob childBlob = parcel.readEmbeddedBuffer(_hidl_vec_size * 20, _hidl_blob.handle(), 0L, true);
        _hidl_vec.clear();
        for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
            BestFaceResult _hidl_vec_element = new BestFaceResult();
            _hidl_vec_element.readEmbeddedFromParcel(parcel, childBlob, _hidl_index_0 * 20);
            _hidl_vec.add(_hidl_vec_element);
        }
        return _hidl_vec;
    }

    public final void readEmbeddedFromParcel(HwParcel parcel, HwBlob _hidl_blob, long _hidl_offset) {
        this.ret = _hidl_blob.getInt32(0 + _hidl_offset);
        this.left = _hidl_blob.getFloat(4 + _hidl_offset);
        this.top = _hidl_blob.getFloat(8 + _hidl_offset);
        this.right = _hidl_blob.getFloat(12 + _hidl_offset);
        this.bottom = _hidl_blob.getFloat(16 + _hidl_offset);
    }

    public final void writeToParcel(HwParcel parcel) {
        HwBlob _hidl_blob = new HwBlob(20);
        writeEmbeddedToBlob(_hidl_blob, 0L);
        parcel.writeBuffer(_hidl_blob);
    }

    public static final void writeVectorToParcel(HwParcel parcel, ArrayList<BestFaceResult> _hidl_vec) {
        HwBlob _hidl_blob = new HwBlob(16);
        int _hidl_vec_size = _hidl_vec.size();
        _hidl_blob.putInt32(8L, _hidl_vec_size);
        _hidl_blob.putBool(12L, false);
        HwBlob childBlob = new HwBlob(_hidl_vec_size * 20);
        for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
            _hidl_vec.get(_hidl_index_0).writeEmbeddedToBlob(childBlob, _hidl_index_0 * 20);
        }
        _hidl_blob.putBlob(0L, childBlob);
        parcel.writeBuffer(_hidl_blob);
    }

    public final void writeEmbeddedToBlob(HwBlob _hidl_blob, long _hidl_offset) {
        _hidl_blob.putInt32(0 + _hidl_offset, this.ret);
        _hidl_blob.putFloat(4 + _hidl_offset, this.left);
        _hidl_blob.putFloat(8 + _hidl_offset, this.top);
        _hidl_blob.putFloat(12 + _hidl_offset, this.right);
        _hidl_blob.putFloat(16 + _hidl_offset, this.bottom);
    }
}
