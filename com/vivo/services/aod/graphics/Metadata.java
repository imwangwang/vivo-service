package com.vivo.services.aod.graphics;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.aod.Constants;
import com.vivo.services.aod.device.Utils;

/* loaded from: classes.dex */
public class Metadata {
    private static final int NAME_MAX_SIZE = 64;
    private static final int PIXELS_MAX_COUNT = 4608000;
    private static final String TAG = "AOD#Metadata";
    private float brightness = 1.0f;
    private int height;
    private int left;
    private String name;
    private boolean opaque;
    private int pixelsCount;
    private int stride;
    private int top;
    private int width;

    public static Metadata create(Bundle head, Bitmap bitmap) {
        if (bitmap == null) {
            Log.e(TAG, "set bit failed because of null");
            return null;
        }
        if (bitmap.getByteCount() / 4 > PIXELS_MAX_COUNT) {
            Log.e(TAG, "out of max pixels count");
            return null;
        }
        String name = head.getString("name");
        if (TextUtils.isEmpty(name)) {
            Log.e(TAG, "set bit failed because of empty name");
            return null;
        }
        if (Utils.padding(name.getBytes()).length > 64) {
            Log.e(TAG, "out of max name len (64), name = " + name);
            return null;
        }
        return new Metadata(head, bitmap);
    }

    private Metadata(Bundle info, Bitmap bitmap) {
        this.name = info.getString("name");
        this.width = info.getInt(Constants.BitmapInfo.WIDTH, bitmap.getWidth());
        this.height = info.getInt(Constants.BitmapInfo.HEIGHT, bitmap.getHeight());
        this.left = info.getInt(Constants.BitmapInfo.LEFT, 0);
        this.top = info.getInt(Constants.BitmapInfo.TOP, 0);
        this.opaque = info.getInt(Constants.BitmapInfo.OPAQUE, 0) == 1;
        this.pixelsCount = bitmap.getByteCount() / 4;
        this.stride = bitmap.getRowBytes() / 4;
    }

    public boolean equals(Object o) {
        if (!(o instanceof Metadata)) {
            return false;
        }
        Metadata rhs = (Metadata) o;
        return TextUtils.equals(this.name, rhs.name) && this.width == rhs.width && this.height == rhs.height && pixelsCount() == rhs.pixelsCount();
    }

    public void setBrightness(float brightness) {
        this.brightness = brightness;
    }

    public String name() {
        return this.name;
    }

    public byte[] paddingName() {
        return Utils.padding(this.name.getBytes());
    }

    public int pixelsCount() {
        return this.pixelsCount;
    }

    public int stride() {
        return this.stride;
    }

    public int width() {
        return this.width;
    }

    public int height() {
        return this.height;
    }

    public int left() {
        return this.left;
    }

    public int top() {
        return this.top;
    }

    public boolean isOpaque() {
        return this.opaque;
    }

    public String toString() {
        return "MetaData:{\n  name:" + this.name + "\n  size:" + this.width + "x" + this.height + "\n  stride:" + this.stride + "\n  position:(" + this.left + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.top + ")\n  opaque:" + this.opaque + "\n  alpha:" + alpha() + "\n  pixelsCount:" + this.pixelsCount + "\n}";
    }

    public float brightness() {
        return this.brightness;
    }

    public int alpha() {
        return ((int) (this.brightness * 255.0f)) & 255;
    }

    public void union(Metadata o) {
        if (o.left != this.left) {
            this.left = o.left;
        }
        if (o.top != this.top) {
            this.top = o.top;
        }
    }
}
