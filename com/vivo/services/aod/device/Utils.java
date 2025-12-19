package com.vivo.services.aod.device;

import com.vivo.services.aod.DebugConfig;
import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/* loaded from: classes.dex */
public abstract class Utils {
    static final /* synthetic */ boolean $assertionsDisabled = false;
    public static final int MEMORY_START = 128;

    public static byte[] getMD5String(final ByteBuffer buffer) throws NoSuchAlgorithmException {
        try {
            final MessageDigest md = MessageDigest.getInstance("MD5");
            new DebugConfig.Tracer("Utils", "getMD5String", new Runnable() { // from class: com.vivo.services.aod.device.Utils$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    md.update(buffer);
                }
            });
            return md.digest();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static ByteBuffer getByteBuffer(ByteBuffer source, int capacity) throws BufferUnderflowException {
        if (capacity < 0) {
            throw new IllegalArgumentException("capacity: " + capacity);
        }
        int originalLimit = source.limit();
        int position = source.position();
        int limit = position + capacity;
        if (limit < position || limit > originalLimit) {
            throw new BufferUnderflowException();
        }
        source.limit(limit);
        try {
            ByteBuffer result = source.slice();
            result.order(source.order());
            source.position(limit);
            return result;
        } finally {
            source.limit(originalLimit);
        }
    }

    public static byte[] padding(byte[] src) {
        if (src == null || src.length == 0) {
            return src;
        }
        int len = src.length;
        int mod = len % 4;
        int newLen = (mod == 0 ? 0 : 4 - mod) + len;
        byte[] buf = new byte[newLen];
        System.arraycopy(src, 0, buf, 0, len);
        return buf;
    }

    public static byte[] noPadding(byte[] src) {
        if (src == null || src.length == 0) {
            return src;
        }
        int endIndex = src.length - 1;
        int i = 0;
        while (true) {
            if (i >= src.length) {
                break;
            }
            if (src[i] != 0) {
                i++;
            } else {
                endIndex = i;
                break;
            }
        }
        byte[] buf = new byte[endIndex];
        System.arraycopy(src, 0, buf, 0, buf.length);
        return buf;
    }

    public static byte[] int2Bytes(int color) {
        return new byte[]{(byte) ((color >> 24) & 255), (byte) ((color >> 16) & 255), (byte) ((color >> 8) & 255), (byte) (color & 255)};
    }

    public static int parseInt(String str) {
        try {
            return Integer.parseInt(str);
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }

    public static void tryDumpToRaw(int[] pixels, String filename) throws IOException {
        if (pixels == null) {
            return;
        }
        FileOutputStream fos = null;
        BufferedOutputStream bos = null;
        DataOutputStream dos = null;
        try {
            try {
                try {
                    File file = new File(DebugConfig.CACHE_PATH);
                    if (!file.exists()) {
                        file.mkdirs();
                    }
                    String filepath = DebugConfig.CACHE_PATH + File.separator + filename;
                    fos = new FileOutputStream(filepath);
                    bos = new BufferedOutputStream(fos);
                    dos = new DataOutputStream(bos);
                    for (int pixel : pixels) {
                        dos.write(int2Bytes(pixel));
                    }
                    dos.close();
                    bos.close();
                    dos.close();
                    bos.close();
                    fos.close();
                } catch (Throwable th) {
                    try {
                        dos.close();
                        bos.close();
                        fos.close();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                    throw th;
                }
            } catch (IOException e2) {
                e2.printStackTrace();
                dos.close();
                bos.close();
                fos.close();
            }
        } catch (IOException e3) {
            e3.printStackTrace();
        }
    }
}
