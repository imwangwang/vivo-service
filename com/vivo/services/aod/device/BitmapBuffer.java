package com.vivo.services.aod.device;

import android.graphics.Bitmap;
import android.os.Trace;
import android.util.Log;
import com.vivo.services.aod.DebugConfig;
import com.vivo.services.aod.graphics.Color;
import com.vivo.services.aod.graphics.ColorBGR;
import com.vivo.services.aod.graphics.Dither;
import com.vivo.services.aod.graphics.Metadata;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.ByteBuffer;

/* loaded from: classes.dex */
public class BitmapBuffer {
    private static final int HEAD_SIZE = 20;
    private static final int NAME_LEN_SIZE = 4;
    private static final int PIXELS_COUNT_SIZE = 4;
    private static final String TAG = "AOD#BitmapBuffer";
    private final ByteBuffer data;
    private Metadata metadata;
    private int nameLength;

    public static int getCapacity(Metadata metadata, Bitmap bitmap) {
        return metadata.paddingName().length + 4 + 20 + 4 + bitmap.getByteCount();
    }

    private int pixels() {
        return this.nameLength + 4 + 20 + 4;
    }

    public BitmapBuffer(ByteBuffer data, Metadata metadata, Bitmap bitmap) {
        this.data = data;
        update(metadata, bitmap);
    }

    public Metadata metadata() {
        return this.metadata;
    }

    public void update(Metadata mdata, Bitmap bitmap) {
        if (mdata == null) {
            Log.w(TAG, "new coming picture is null");
            return;
        }
        if (!mdata.equals(this.metadata) && this.metadata != null) {
            Log.w(TAG, String.format("different picture: old(%s), new(%s)", this.metadata, mdata));
            return;
        }
        this.data.clear();
        if (this.metadata == null) {
            this.metadata = mdata;
            byte[] nameBytes = this.metadata.paddingName();
            this.nameLength = nameBytes.length;
            this.data.putInt(nameBytes.length);
            this.data.put(nameBytes);
        } else {
            this.metadata.union(mdata);
        }
        this.data.position(this.nameLength + 4);
        this.data.putInt(this.metadata.width());
        this.data.putInt(this.metadata.height());
        this.data.putInt(this.metadata.left());
        this.data.putInt(this.metadata.top());
        this.data.putInt(this.metadata.alpha());
        int pixelsCount = this.metadata.pixelsCount();
        this.data.putInt(pixelsCount);
        int[] pixels = new int[pixelsCount];
        bitmap.getPixels(pixels, 0, this.metadata.stride(), 0, 0, this.metadata.width(), this.metadata.height());
        for (int pixel : pixels) {
            this.data.putInt(new Color(pixel).setOpaque(this.metadata.isOpaque()).setPremul(bitmap.isPremultiplied()).multi(this.metadata.brightness()).abgr());
        }
    }

    public void updateBrightness(float brightness, Dither dither) {
        float brightnessRatio = brightness / this.metadata.brightness();
        if (brightnessRatio > 0.0f && brightnessRatio != 1.0f) {
            int addr = pixels();
            switch (dither) {
                case SIMPLE:
                    for (int y = 0; y < this.metadata.height(); y++) {
                        for (int x = 0; x < this.metadata.width(); x++) {
                            int pixel = (((this.metadata.width() * y) + x) * 4) + addr;
                            this.data.putInt(pixel, new ColorBGR(this.data.getInt(pixel)).multi(brightnessRatio).simpleNoise(x, y).value());
                        }
                    }
                    break;
                case FLOYD:
                    int addrMax = this.data.capacity();
                    for (int y2 = 0; y2 < this.metadata.height(); y2++) {
                        for (int x2 = 0; x2 < this.metadata.width(); x2++) {
                            int pixel2 = (((this.metadata.width() * y2) + x2) * 4) + addr;
                            Color color = new ColorBGR(this.data.getInt(pixel2));
                            Color newColor = new ColorBGR(color.value()).multi(brightnessRatio);
                            Color quantErr = color.decrease(newColor);
                            this.data.putInt(pixel2, newColor.value());
                            int pixel3 = ((x2 + 1 + (this.metadata.width() * y2)) * 4) + addr;
                            if (pixel3 >= addr && pixel3 < addrMax) {
                                this.data.putInt(pixel3, new ColorBGR(this.data.getInt(pixel3)).increase(quantErr.multi(0.4375f)).value());
                            }
                            int pixel4 = (((x2 - 1) + (this.metadata.width() * (y2 + 1))) * 4) + addr;
                            if (pixel4 >= addr && pixel4 < addrMax) {
                                this.data.putInt(pixel4, new ColorBGR(this.data.getInt(pixel4)).increase(quantErr.multi(0.1875f)).value());
                            }
                            int pixel5 = (((this.metadata.width() * (y2 + 1)) + x2) * 4) + addr;
                            if (pixel5 >= addr && pixel5 < addrMax) {
                                this.data.putInt(pixel5, new ColorBGR(this.data.getInt(pixel5)).increase(quantErr.multi(0.3125f)).value());
                            }
                            int pixel6 = ((x2 + 1 + (this.metadata.width() * (y2 + 1))) * 4) + addr;
                            if (pixel6 >= addr && pixel6 < addrMax) {
                                this.data.putInt(pixel6, new ColorBGR(this.data.getInt(pixel6)).increase(quantErr.multi(0.0625f)).value());
                            }
                        }
                    }
                    break;
                default:
                    for (int pixel7 = addr; pixel7 < (this.metadata.pixelsCount() * 4) + addr; pixel7 += 4) {
                        this.data.putInt(pixel7, new ColorBGR(this.data.getInt(pixel7)).multi(brightnessRatio).value());
                    }
                    break;
            }
            if (DebugConfig.LOGGABLE) {
                Log.d(TAG, "update brightness, bitmap = " + this.metadata.name() + ", old = " + this.metadata.brightness() + ", new = " + brightness + ", ratio = " + brightnessRatio);
            }
            this.metadata.setBrightness(brightness);
            Trace.endSection();
        }
    }

    private int[] getPixels() {
        this.data.position(pixels());
        int len = this.metadata.pixelsCount();
        int[] pixels = new int[len];
        for (int i = 0; i < len; i++) {
            pixels[i] = this.data.getInt();
        }
        this.data.rewind();
        return pixels;
    }

    public void dump(PrintWriter pw, boolean cacheBitmap) throws IOException {
        pw.println("\n#BitmapBuffer:");
        pw.println(this.metadata);
        if (DebugConfig.CACHE_BITMAP || cacheBitmap) {
            Utils.tryDumpToRaw(getPixels(), this.metadata.name() + ".raw");
        }
    }
}
