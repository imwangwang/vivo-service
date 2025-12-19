package vendor.vivo.hardware.camera.provider.V1_0;

import android.os.HidlSupport;
import android.os.HwBlob;
import android.os.HwParcel;
import java.util.ArrayList;
import java.util.Objects;

/* loaded from: classes.dex */
public final class FatigueResult {
    public int ret = 0;
    public float yawnCountTime = 0.0f;
    public float continuousEyeClosureDuration = 0.0f;
    public float perClos = 0.0f;
    public float fps = 0.0f;
    public float eyeStatusTime = 0.0f;
    public float leftEyeState = 0.0f;
    public float rightEyeState = 0.0f;
    public float mouthState = 0.0f;

    public final boolean equals(Object otherObject) {
        if (this == otherObject) {
            return true;
        }
        if (otherObject == null || otherObject.getClass() != FatigueResult.class) {
            return false;
        }
        FatigueResult other = (FatigueResult) otherObject;
        if (this.ret == other.ret && this.yawnCountTime == other.yawnCountTime && this.continuousEyeClosureDuration == other.continuousEyeClosureDuration && this.perClos == other.perClos && this.fps == other.fps && this.eyeStatusTime == other.eyeStatusTime && this.leftEyeState == other.leftEyeState && this.rightEyeState == other.rightEyeState && this.mouthState == other.mouthState) {
            return true;
        }
        return false;
    }

    public final int hashCode() {
        return Objects.hash(Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.ret))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.yawnCountTime))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.continuousEyeClosureDuration))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.perClos))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.fps))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.eyeStatusTime))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.leftEyeState))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.rightEyeState))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.mouthState))));
    }

    public final String toString() {
        return "{.ret = " + this.ret + ", .yawnCountTime = " + this.yawnCountTime + ", .continuousEyeClosureDuration = " + this.continuousEyeClosureDuration + ", .perClos = " + this.perClos + ", .fps = " + this.fps + ", .eyeStatusTime = " + this.eyeStatusTime + ", .leftEyeState = " + this.leftEyeState + ", .rightEyeState = " + this.rightEyeState + ", .mouthState = " + this.mouthState + "}";
    }

    public final void readFromParcel(HwParcel parcel) {
        HwBlob blob = parcel.readBuffer(36L);
        readEmbeddedFromParcel(parcel, blob, 0L);
    }

    public static final ArrayList<FatigueResult> readVectorFromParcel(HwParcel parcel) {
        ArrayList<FatigueResult> _hidl_vec = new ArrayList<>();
        HwBlob _hidl_blob = parcel.readBuffer(16L);
        int _hidl_vec_size = _hidl_blob.getInt32(8L);
        HwBlob childBlob = parcel.readEmbeddedBuffer(_hidl_vec_size * 36, _hidl_blob.handle(), 0L, true);
        _hidl_vec.clear();
        for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
            FatigueResult _hidl_vec_element = new FatigueResult();
            _hidl_vec_element.readEmbeddedFromParcel(parcel, childBlob, _hidl_index_0 * 36);
            _hidl_vec.add(_hidl_vec_element);
        }
        return _hidl_vec;
    }

    public final void readEmbeddedFromParcel(HwParcel parcel, HwBlob _hidl_blob, long _hidl_offset) {
        this.ret = _hidl_blob.getInt32(0 + _hidl_offset);
        this.yawnCountTime = _hidl_blob.getFloat(4 + _hidl_offset);
        this.continuousEyeClosureDuration = _hidl_blob.getFloat(8 + _hidl_offset);
        this.perClos = _hidl_blob.getFloat(12 + _hidl_offset);
        this.fps = _hidl_blob.getFloat(16 + _hidl_offset);
        this.eyeStatusTime = _hidl_blob.getFloat(20 + _hidl_offset);
        this.leftEyeState = _hidl_blob.getFloat(24 + _hidl_offset);
        this.rightEyeState = _hidl_blob.getFloat(28 + _hidl_offset);
        this.mouthState = _hidl_blob.getFloat(32 + _hidl_offset);
    }

    public final void writeToParcel(HwParcel parcel) {
        HwBlob _hidl_blob = new HwBlob(36);
        writeEmbeddedToBlob(_hidl_blob, 0L);
        parcel.writeBuffer(_hidl_blob);
    }

    public static final void writeVectorToParcel(HwParcel parcel, ArrayList<FatigueResult> _hidl_vec) {
        HwBlob _hidl_blob = new HwBlob(16);
        int _hidl_vec_size = _hidl_vec.size();
        _hidl_blob.putInt32(8L, _hidl_vec_size);
        _hidl_blob.putBool(12L, false);
        HwBlob childBlob = new HwBlob(_hidl_vec_size * 36);
        for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
            _hidl_vec.get(_hidl_index_0).writeEmbeddedToBlob(childBlob, _hidl_index_0 * 36);
        }
        _hidl_blob.putBlob(0L, childBlob);
        parcel.writeBuffer(_hidl_blob);
    }

    public final void writeEmbeddedToBlob(HwBlob _hidl_blob, long _hidl_offset) {
        _hidl_blob.putInt32(0 + _hidl_offset, this.ret);
        _hidl_blob.putFloat(4 + _hidl_offset, this.yawnCountTime);
        _hidl_blob.putFloat(8 + _hidl_offset, this.continuousEyeClosureDuration);
        _hidl_blob.putFloat(12 + _hidl_offset, this.perClos);
        _hidl_blob.putFloat(16 + _hidl_offset, this.fps);
        _hidl_blob.putFloat(20 + _hidl_offset, this.eyeStatusTime);
        _hidl_blob.putFloat(24 + _hidl_offset, this.leftEyeState);
        _hidl_blob.putFloat(28 + _hidl_offset, this.rightEyeState);
        _hidl_blob.putFloat(32 + _hidl_offset, this.mouthState);
    }
}
