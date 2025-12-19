package com.vivo.services.aod.device;

import android.graphics.Bitmap;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.Log;
import com.vivo.services.aod.DebugConfig;
import com.vivo.services.aod.graphics.Dither;
import com.vivo.services.aod.graphics.Metadata;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;

/* loaded from: classes.dex */
public class BitmapBlock extends BaseStorage {
    static final int MIN_CAPACITY = 5242880;
    private static final String TAG = "AOD#BitmapBlock";
    private static final int TIME_OUT_MILLIS = 5;
    private ExecutorService mThreadPool = null;
    private final ArrayMap<String, BitmapBuffer> buffers = new ArrayMap<>();

    public BitmapBlock(int address, ByteBuffer data) {
        this.data = data;
        this.mAddress = address;
        super.reset();
    }

    @Override // com.vivo.services.aod.device.BaseStorage
    public void reset() {
        this.buffers.clear();
        super.reset();
        if (loggable) {
            Log.d(TAG, "onReset");
        }
    }

    public int update(final Metadata metadata, final Bitmap bitmap) {
        if (metadata == null) {
            return 23;
        }
        if (bitmap.getConfig() != Bitmap.Config.ARGB_8888) {
            Log.w(TAG, "unsupported pixel format " + bitmap.getConfig());
            return 25;
        }
        if (!this.buffers.containsKey(metadata.name())) {
            final int size = BitmapBuffer.getCapacity(metadata, bitmap);
            if (size > this.data.remaining()) {
                Log.e(TAG, "memory out of max capacity");
                return 27;
            }
            if (loggable) {
                Log.d(TAG, "addr:" + getAddress() + ", pos:" + this.data.position() + ", Pictures Size:" + getBodySize() + ", wil added Size:" + size);
            }
            addUsedSize(size);
            new DebugConfig.Tracer(TAG, "insert bitmap:" + metadata.name(), new Runnable() { // from class: com.vivo.services.aod.device.BitmapBlock$$ExternalSyntheticLambda6
                @Override // java.lang.Runnable
                public final void run() throws BufferUnderflowException {
                    this.f$0.lambda$update$0(size, metadata, bitmap);
                }
            });
        } else {
            new DebugConfig.Tracer(TAG, "update bitmap:" + metadata.name(), new Runnable() { // from class: com.vivo.services.aod.device.BitmapBlock$$ExternalSyntheticLambda7
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$update$1(metadata, bitmap);
                }
            });
        }
        signature(true);
        return 22;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$update$0(int size, Metadata metadata, Bitmap bitmap) throws BufferUnderflowException {
        signature(false);
        ByteBuffer bufferData = Utils.getByteBuffer(this.data, size);
        this.buffers.put(metadata.name(), new BitmapBuffer(bufferData, metadata, bitmap));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$update$1(Metadata metadata, Bitmap bitmap) {
        signature(false);
        this.buffers.get(metadata.name()).update(metadata, bitmap);
    }

    public void updateBrightness(final float brightness, final Dither dither, boolean sync) {
        if (sync) {
            new DebugConfig.Tracer(TAG, "sync update brightness", new Runnable() { // from class: com.vivo.services.aod.device.BitmapBlock$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$updateBrightness$3(brightness, dither);
                }
            });
        } else {
            new DebugConfig.Tracer(TAG, "async update brightness", new Runnable() { // from class: com.vivo.services.aod.device.BitmapBlock$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$updateBrightness$6(brightness, dither);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateBrightness$3(final float brightness, final Dither dither) {
        signature(false);
        this.buffers.forEach(new BiConsumer() { // from class: com.vivo.services.aod.device.BitmapBlock$$ExternalSyntheticLambda4
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                ((BitmapBuffer) obj2).updateBrightness(brightness, dither);
            }
        });
        signature(true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateBrightness$6(final float brightness, final Dither dither) {
        final CountDownLatch countDownLatch = new CountDownLatch(this.buffers.size());
        signature(false);
        if (this.mThreadPool == null) {
            this.mThreadPool = Executors.newFixedThreadPool(5);
        }
        this.buffers.forEach(new BiConsumer() { // from class: com.vivo.services.aod.device.BitmapBlock$$ExternalSyntheticLambda5
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                this.f$0.lambda$updateBrightness$5(brightness, dither, countDownLatch, (String) obj, (BitmapBuffer) obj2);
            }
        });
        try {
            try {
                boolean success = countDownLatch.await(5L, TimeUnit.SECONDS);
                if (!success) {
                    Log.d(TAG, "async update brightness failed");
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        } finally {
            signature(true);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateBrightness$5(final float brightness, final Dither dither, final CountDownLatch countDownLatch, String bitmap, final BitmapBuffer buffer) {
        this.mThreadPool.execute(new Runnable() { // from class: com.vivo.services.aod.device.BitmapBlock$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                BitmapBlock.lambda$updateBrightness$4(buffer, brightness, dither, countDownLatch);
            }
        });
    }

    static /* synthetic */ void lambda$updateBrightness$4(BitmapBuffer buffer, float brightness, Dither dither, CountDownLatch countDownLatch) {
        buffer.updateBrightness(brightness, dither);
        countDownLatch.countDown();
    }

    @Override // com.vivo.services.aod.device.BaseStorage
    protected void dump(PrintWriter pw, String[] args) {
        dump(pw, args, false);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:26:0x0050  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void dump(java.io.PrintWriter r5, java.lang.String[] r6, boolean r7) {
        /*
            r4 = this;
            java.lang.String r0 = "-a"
            int r1 = r6.length
            r2 = 0
            if (r1 == 0) goto L8
            r0 = r6[r2]
        L8:
            java.lang.String r0 = r0.toLowerCase()
            int r1 = r0.hashCode()
            r3 = 1
            switch(r1) {
                case 1492: goto L47;
                case 1499: goto L3d;
                case 1505: goto L33;
                case 42995713: goto L29;
                case 1333069025: goto L1f;
                case 1333243947: goto L15;
                default: goto L14;
            }
        L14:
            goto L50
        L15:
            java.lang.String r1 = "--name"
            boolean r1 = r0.equals(r1)
            if (r1 == 0) goto L14
            r2 = 3
            goto L51
        L1f:
            java.lang.String r1 = "--help"
            boolean r1 = r0.equals(r1)
            if (r1 == 0) goto L14
            r2 = 5
            goto L51
        L29:
            java.lang.String r1 = "--all"
            boolean r1 = r0.equals(r1)
            if (r1 == 0) goto L14
            r2 = r3
            goto L51
        L33:
            java.lang.String r1 = "-n"
            boolean r1 = r0.equals(r1)
            if (r1 == 0) goto L14
            r2 = 2
            goto L51
        L3d:
            java.lang.String r1 = "-h"
            boolean r1 = r0.equals(r1)
            if (r1 == 0) goto L14
            r2 = 4
            goto L51
        L47:
            java.lang.String r1 = "-a"
            boolean r1 = r0.equals(r1)
            if (r1 == 0) goto L14
            goto L51
        L50:
            r2 = -1
        L51:
            switch(r2) {
                case 0: goto L65;
                case 1: goto L65;
                case 2: goto L59;
                case 3: goto L59;
                case 4: goto L55;
                case 5: goto L55;
                default: goto L54;
            }
        L54:
            goto L6a
        L55:
            r4.dumpHelp(r5)
            goto L6a
        L59:
            java.lang.String r1 = "unknown"
            int r2 = r6.length
            if (r2 <= r3) goto L61
            r1 = r6[r3]
        L61:
            r4.dumpInternal(r5, r1, r7)
            goto L6a
        L65:
            r1 = 0
            r4.dumpInternal(r5, r1, r7)
        L6a:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.aod.device.BitmapBlock.dump(java.io.PrintWriter, java.lang.String[], boolean):void");
    }

    private void dumpInternal(final PrintWriter pw, final String name, final boolean cacheBitmap) {
        final boolean dumpAll = TextUtils.isEmpty(name);
        if (dumpAll) {
            pw.println("\nAOD Pictures:");
        }
        this.buffers.forEach(new BiConsumer() { // from class: com.vivo.services.aod.device.BitmapBlock$$ExternalSyntheticLambda3
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) throws IOException {
                BitmapBlock.lambda$dumpInternal$7(dumpAll, name, pw, cacheBitmap, (String) obj, (BitmapBuffer) obj2);
            }
        });
        if (dumpAll) {
            pw.println(String.format("address(%d),capacity(%d)\nStorage:{\n address-size(%d)\n used-size-size(%d)\n buffers-size(%d)\n signature-size(%d)\n remaining-size(%d)\n}", Integer.valueOf(getAddress()), Integer.valueOf(this.data.capacity()), 4, 4, Integer.valueOf(getBodySize()), 16, Integer.valueOf(this.data.remaining())));
        }
    }

    static /* synthetic */ void lambda$dumpInternal$7(boolean dumpAll, String name, PrintWriter pw, boolean cacheBitmap, String n, BitmapBuffer buffer) throws IOException {
        if (dumpAll || TextUtils.equals(name, n)) {
            buffer.dump(pw, cacheBitmap);
        }
    }

    private void dumpHelp(PrintWriter pw) {
        pw.println("COMMAND: ");
        pw.println("    dumpsys adsp_aod -b [OPTIONS...] \n");
        pw.println("OPTIONS: ");
        pw.println("    [-h|--help] \n    [-n|--name] \"bitmap<String>\" \n    [-a|--all]");
        pw.println();
    }
}
