package vendor.vivo.hardware.camera.provider.V1_0;

import android.os.HidlSupport;
import android.os.HwBlob;
import android.os.HwParcel;
import java.util.ArrayList;
import java.util.Objects;

/* loaded from: classes.dex */
public final class EyeGazeResult {
    public int ret = 0;
    public float yaw = 0.0f;
    public float pitch = 0.0f;
    public float leftEyeLeft = 0.0f;
    public float leftEyeTop = 0.0f;
    public float leftEyeRight = 0.0f;
    public float leftEyeBottom = 0.0f;
    public float rightEyeLeft = 0.0f;
    public float rightEyeTop = 0.0f;
    public float rightEyeRight = 0.0f;
    public float rightEyeBottom = 0.0f;
    public float leftPupilX = 0.0f;
    public float leftPupilY = 0.0f;
    public float rightPupilX = 0.0f;
    public float rightPupilY = 0.0f;

    public final boolean equals(Object otherObject) {
        if (this == otherObject) {
            return true;
        }
        if (otherObject == null || otherObject.getClass() != EyeGazeResult.class) {
            return false;
        }
        EyeGazeResult other = (EyeGazeResult) otherObject;
        if (this.ret == other.ret && this.yaw == other.yaw && this.pitch == other.pitch && this.leftEyeLeft == other.leftEyeLeft && this.leftEyeTop == other.leftEyeTop && this.leftEyeRight == other.leftEyeRight && this.leftEyeBottom == other.leftEyeBottom && this.rightEyeLeft == other.rightEyeLeft && this.rightEyeTop == other.rightEyeTop && this.rightEyeRight == other.rightEyeRight && this.rightEyeBottom == other.rightEyeBottom && this.leftPupilX == other.leftPupilX && this.leftPupilY == other.leftPupilY && this.rightPupilX == other.rightPupilX && this.rightPupilY == other.rightPupilY) {
            return true;
        }
        return false;
    }

    public final int hashCode() {
        return Objects.hash(Integer.valueOf(HidlSupport.deepHashCode(Integer.valueOf(this.ret))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.yaw))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.pitch))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.leftEyeLeft))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.leftEyeTop))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.leftEyeRight))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.leftEyeBottom))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.rightEyeLeft))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.rightEyeTop))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.rightEyeRight))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.rightEyeBottom))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.leftPupilX))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.leftPupilY))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.rightPupilX))), Integer.valueOf(HidlSupport.deepHashCode(Float.valueOf(this.rightPupilY))));
    }

    public final String toString() {
        return "{.ret = " + this.ret + ", .yaw = " + this.yaw + ", .pitch = " + this.pitch + ", .leftEyeLeft = " + this.leftEyeLeft + ", .leftEyeTop = " + this.leftEyeTop + ", .leftEyeRight = " + this.leftEyeRight + ", .leftEyeBottom = " + this.leftEyeBottom + ", .rightEyeLeft = " + this.rightEyeLeft + ", .rightEyeTop = " + this.rightEyeTop + ", .rightEyeRight = " + this.rightEyeRight + ", .rightEyeBottom = " + this.rightEyeBottom + ", .leftPupilX = " + this.leftPupilX + ", .leftPupilY = " + this.leftPupilY + ", .rightPupilX = " + this.rightPupilX + ", .rightPupilY = " + this.rightPupilY + "}";
    }

    public final void readFromParcel(HwParcel parcel) {
        HwBlob blob = parcel.readBuffer(60L);
        readEmbeddedFromParcel(parcel, blob, 0L);
    }

    public static final ArrayList<EyeGazeResult> readVectorFromParcel(HwParcel parcel) {
        ArrayList<EyeGazeResult> _hidl_vec = new ArrayList<>();
        HwBlob _hidl_blob = parcel.readBuffer(16L);
        int _hidl_vec_size = _hidl_blob.getInt32(8L);
        HwBlob childBlob = parcel.readEmbeddedBuffer(_hidl_vec_size * 60, _hidl_blob.handle(), 0L, true);
        _hidl_vec.clear();
        for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
            EyeGazeResult _hidl_vec_element = new EyeGazeResult();
            _hidl_vec_element.readEmbeddedFromParcel(parcel, childBlob, _hidl_index_0 * 60);
            _hidl_vec.add(_hidl_vec_element);
        }
        return _hidl_vec;
    }

    public final void readEmbeddedFromParcel(HwParcel parcel, HwBlob _hidl_blob, long _hidl_offset) {
        this.ret = _hidl_blob.getInt32(0 + _hidl_offset);
        this.yaw = _hidl_blob.getFloat(4 + _hidl_offset);
        this.pitch = _hidl_blob.getFloat(8 + _hidl_offset);
        this.leftEyeLeft = _hidl_blob.getFloat(12 + _hidl_offset);
        this.leftEyeTop = _hidl_blob.getFloat(16 + _hidl_offset);
        this.leftEyeRight = _hidl_blob.getFloat(20 + _hidl_offset);
        this.leftEyeBottom = _hidl_blob.getFloat(24 + _hidl_offset);
        this.rightEyeLeft = _hidl_blob.getFloat(28 + _hidl_offset);
        this.rightEyeTop = _hidl_blob.getFloat(32 + _hidl_offset);
        this.rightEyeRight = _hidl_blob.getFloat(36 + _hidl_offset);
        this.rightEyeBottom = _hidl_blob.getFloat(40 + _hidl_offset);
        this.leftPupilX = _hidl_blob.getFloat(44 + _hidl_offset);
        this.leftPupilY = _hidl_blob.getFloat(48 + _hidl_offset);
        this.rightPupilX = _hidl_blob.getFloat(52 + _hidl_offset);
        this.rightPupilY = _hidl_blob.getFloat(56 + _hidl_offset);
    }

    public final void writeToParcel(HwParcel parcel) {
        HwBlob _hidl_blob = new HwBlob(60);
        writeEmbeddedToBlob(_hidl_blob, 0L);
        parcel.writeBuffer(_hidl_blob);
    }

    public static final void writeVectorToParcel(HwParcel parcel, ArrayList<EyeGazeResult> _hidl_vec) {
        HwBlob _hidl_blob = new HwBlob(16);
        int _hidl_vec_size = _hidl_vec.size();
        _hidl_blob.putInt32(8L, _hidl_vec_size);
        _hidl_blob.putBool(12L, false);
        HwBlob childBlob = new HwBlob(_hidl_vec_size * 60);
        for (int _hidl_index_0 = 0; _hidl_index_0 < _hidl_vec_size; _hidl_index_0++) {
            _hidl_vec.get(_hidl_index_0).writeEmbeddedToBlob(childBlob, _hidl_index_0 * 60);
        }
        _hidl_blob.putBlob(0L, childBlob);
        parcel.writeBuffer(_hidl_blob);
    }

    public final void writeEmbeddedToBlob(HwBlob _hidl_blob, long _hidl_offset) {
        _hidl_blob.putInt32(0 + _hidl_offset, this.ret);
        _hidl_blob.putFloat(4 + _hidl_offset, this.yaw);
        _hidl_blob.putFloat(8 + _hidl_offset, this.pitch);
        _hidl_blob.putFloat(12 + _hidl_offset, this.leftEyeLeft);
        _hidl_blob.putFloat(16 + _hidl_offset, this.leftEyeTop);
        _hidl_blob.putFloat(20 + _hidl_offset, this.leftEyeRight);
        _hidl_blob.putFloat(24 + _hidl_offset, this.leftEyeBottom);
        _hidl_blob.putFloat(28 + _hidl_offset, this.rightEyeLeft);
        _hidl_blob.putFloat(32 + _hidl_offset, this.rightEyeTop);
        _hidl_blob.putFloat(36 + _hidl_offset, this.rightEyeRight);
        _hidl_blob.putFloat(40 + _hidl_offset, this.rightEyeBottom);
        _hidl_blob.putFloat(44 + _hidl_offset, this.leftPupilX);
        _hidl_blob.putFloat(48 + _hidl_offset, this.leftPupilY);
        _hidl_blob.putFloat(52 + _hidl_offset, this.rightPupilX);
        _hidl_blob.putFloat(56 + _hidl_offset, this.rightPupilY);
    }
}
