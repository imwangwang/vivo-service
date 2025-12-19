package com.vivo.services.aod.device;

import android.graphics.Bitmap;
import android.util.Log;
import com.vivo.services.aod.DebugConfig;
import com.vivo.services.aod.graphics.Dither;
import com.vivo.services.aod.graphics.Metadata;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;

/* loaded from: classes.dex */
public class FingerprintBlock extends BaseStorage {
    private static final int BITMAP_MAX_SIZE = 648000;
    static final int DESIRED_CAPACITY = 2592116;
    private static final int NAME_MAX_SIZE = 64;
    private static final String TAG = "AOD#FingerprintBlock";
    private BitmapBuffer buffer;

    public FingerprintBlock(int address, ByteBuffer data) {
        this.data = data;
        this.mAddress = address;
        super.reset();
    }

    @Override // com.vivo.services.aod.device.BaseStorage
    public void reset() {
        this.buffer = null;
        super.reset();
        if (loggable) {
            Log.d(TAG, "onReset");
        }
    }

    public int set(final Metadata metadata, final Bitmap bitmap) {
        if (metadata == null) {
            return 23;
        }
        if (bitmap.getConfig() != Bitmap.Config.ARGB_8888) {
            Log.w(TAG, "unsupported pixel format " + bitmap.getConfig());
            return 25;
        }
        if (this.buffer == null || !metadata.equals(this.buffer.metadata())) {
            if (this.buffer != null) {
                reset();
            }
            final int size = BitmapBuffer.getCapacity(metadata, bitmap);
            if (size > this.data.remaining()) {
                Log.e(TAG, "memory out of max capacity");
                return 27;
            }
            addUsedSize(size);
            new DebugConfig.Tracer(TAG, "ud set:" + metadata.name(), new Runnable() { // from class: com.vivo.services.aod.device.FingerprintBlock$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() throws BufferUnderflowException {
                    this.f$0.lambda$set$0(size, metadata, bitmap);
                }
            });
        } else {
            new DebugConfig.Tracer(TAG, "ud set:" + metadata.name(), new Runnable() { // from class: com.vivo.services.aod.device.FingerprintBlock$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$set$1(metadata, bitmap);
                }
            });
        }
        signature(true);
        return 22;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$set$0(int size, Metadata metadata, Bitmap bitmap) throws BufferUnderflowException {
        signature(false);
        ByteBuffer bufferData = Utils.getByteBuffer(this.data, size);
        this.buffer = new BitmapBuffer(bufferData, metadata, bitmap);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$set$1(Metadata metadata, Bitmap bitmap) {
        signature(false);
        this.buffer.update(metadata, bitmap);
    }

    public void updateBrightness(final float brightness, final Dither dither) {
        if (this.buffer != null) {
            new DebugConfig.Tracer(TAG, "ud update brightness", new Runnable() { // from class: com.vivo.services.aod.device.FingerprintBlock$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$updateBrightness$2(brightness, dither);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateBrightness$2(float brightness, Dither dither) {
        signature(false);
        this.buffer.updateBrightness(brightness, dither);
        signature(true);
    }

    @Override // com.vivo.services.aod.device.BaseStorage
    protected void dump(PrintWriter pw, String[] args) throws IOException {
        dump(pw, args, false);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:20:0x003b  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void dump(java.io.PrintWriter r4, java.lang.String[] r5, boolean r6) throws java.io.IOException {
        /*
            r3 = this;
            java.lang.String r0 = "-a"
            int r1 = r5.length
            r2 = 0
            if (r1 == 0) goto L8
            r0 = r5[r2]
        L8:
            java.lang.String r0 = r0.toLowerCase()
            int r1 = r0.hashCode()
            switch(r1) {
                case 1492: goto L32;
                case 1499: goto L28;
                case 42995713: goto L1e;
                case 1333069025: goto L14;
                default: goto L13;
            }
        L13:
            goto L3b
        L14:
            java.lang.String r1 = "--help"
            boolean r1 = r0.equals(r1)
            if (r1 == 0) goto L13
            r2 = 3
            goto L3c
        L1e:
            java.lang.String r1 = "--all"
            boolean r1 = r0.equals(r1)
            if (r1 == 0) goto L13
            r2 = 1
            goto L3c
        L28:
            java.lang.String r1 = "-h"
            boolean r1 = r0.equals(r1)
            if (r1 == 0) goto L13
            r2 = 2
            goto L3c
        L32:
            java.lang.String r1 = "-a"
            boolean r1 = r0.equals(r1)
            if (r1 == 0) goto L13
            goto L3c
        L3b:
            r2 = -1
        L3c:
            switch(r2) {
                case 0: goto L44;
                case 1: goto L44;
                case 2: goto L40;
                case 3: goto L40;
                default: goto L3f;
            }
        L3f:
            goto L48
        L40:
            r3.dumpHelp(r4)
            goto L48
        L44:
            r3.dumpInternal(r4, r6)
        L48:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.aod.device.FingerprintBlock.dump(java.io.PrintWriter, java.lang.String[], boolean):void");
    }

    private void dumpInternal(PrintWriter pw, boolean cacheBitmap) throws IOException {
        pw.println("\nFingerprintBlock:");
        if (this.buffer != null) {
            this.buffer.dump(pw, cacheBitmap);
        }
        pw.println(String.format("address(%d),capacity(%d)\nStorage:{\n  address-size(%d)\n  used-size-size(%d)\n  buffer-size(%d)\n  signature-size(%d)\n  remaining-size(%d)\n}", Integer.valueOf(getAddress()), Integer.valueOf(this.data.capacity()), 4, 4, Integer.valueOf(getBodySize()), 16, Integer.valueOf(this.data.remaining())));
    }

    private void dumpHelp(PrintWriter pw) {
        pw.println("COMMAND: ");
        pw.println("    dumpsys adsp_aod -f [OPTIONS...] \n");
        pw.println("OPTIONS: ");
        pw.println("    [-h|--help] \n    [-a|--all]");
        pw.println();
    }
}
