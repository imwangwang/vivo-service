package com.vivo.services.aod.device;

import android.graphics.Bitmap;
import android.os.SystemProperties;
import android.util.Log;
import com.vivo.services.aod.Constants;
import com.vivo.services.aod.graphics.Dither;
import com.vivo.services.aod.graphics.Metadata;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.ByteOrder;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/* loaded from: classes.dex */
public class LogicalStorage {
    private static final String TAG = "AOD#LogicalStorage";
    private static volatile LogicalStorage sInstance;
    private int mSize = 0;
    private boolean mInitialed = false;
    private PhysicalStorage mDevNode = null;
    private ConfigsBlock mConfigs = null;
    private BitmapBlock mAodPictures = null;
    private FingerprintBlock mUdPicture = null;

    public static LogicalStorage getInstance() {
        if (sInstance == null) {
            synchronized (LogicalStorage.class) {
                if (sInstance == null) {
                    sInstance = new LogicalStorage();
                }
            }
        }
        return sInstance;
    }

    private void process(Runnable task) {
        if (!this.mInitialed) {
            init();
        }
        if (this.mDevNode == null) {
            Log.e(TAG, "process failed, device is null!");
        } else {
            task.run();
        }
    }

    private void init() {
        try {
            if (this.mDevNode == null) {
                this.mDevNode = new PhysicalStorage(Constants.AOD.DEVICE_NODE, "rw");
            }
            this.mSize = this.mDevNode.getSize();
        } catch (Exception e) {
            e.printStackTrace();
            this.mSize = 0;
        }
        if (this.mSize <= 128) {
            this.mDevNode = null;
            Log.e(TAG, "init magic failed, size = " + this.mSize);
            return;
        }
        if (6040 > this.mSize) {
            Log.e(TAG, String.format("init configs block failed, memory-start:%d, configs-capacity:%d, total-capacity:%d", 128, 5912, Integer.valueOf(this.mSize)));
            this.mDevNode = null;
            return;
        }
        int aodCapacity = ((this.mSize - 2592116) - 5912) - 128;
        if (aodCapacity < 5242880) {
            Log.e(TAG, String.format("init aod pictures block failed, memory-start:%d, configs-capacity:%d, aod-capacity:%d, total-capacity:%d", 128, 5912, Integer.valueOf(aodCapacity), Integer.valueOf(this.mSize)));
            this.mDevNode = null;
            return;
        }
        Log.d(TAG, String.format("init blocks success, memory-start:%d, configs-capacity:%d, aod-capacity:%d, fingerprint-capacity:%d, total-capacity:%d", 128, 5912, Integer.valueOf(aodCapacity), 2592116, Integer.valueOf(this.mSize)));
        try {
            MappedByteBuffer source = this.mDevNode.map(FileChannel.MapMode.READ_WRITE, 0L, this.mSize);
            source.order(ByteOrder.LITTLE_ENDIAN);
            source.clear();
            source.position(128);
            this.mConfigs = new ConfigsBlock(source.position(), Utils.getByteBuffer(source, 5912));
            this.mAodPictures = new BitmapBlock(source.position(), Utils.getByteBuffer(source, aodCapacity));
            this.mUdPicture = new FingerprintBlock(source.position(), Utils.getByteBuffer(source, 2592116));
            this.mInitialed = true;
        } catch (Exception e2) {
            e2.printStackTrace();
            this.mDevNode = null;
        }
    }

    public void dump(PrintWriter pw, String[] args) {
        dump(pw, args, false);
    }

    public synchronized void dump(final PrintWriter pw, String[] args, final boolean cacheBitmap) {
        String[] params;
        String arg = null;
        if (args.length != 0) {
            arg = args[0];
        }
        if (arg == null) {
            pw.println("blocks dump args err, abort!");
            return;
        }
        if (args.length > 1) {
            params = new String[args.length - 1];
            System.arraycopy(args, 1, params, 0, args.length - 1);
        } else {
            params = new String[]{"-a"};
        }
        final String cmd = arg.toLowerCase();
        final String[] strArr = params;
        process(new Runnable() { // from class: com.vivo.services.aod.device.LogicalStorage$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() throws IOException {
                this.f$0.lambda$dump$0(cmd, pw, strArr, cacheBitmap);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:29:0x0058  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public /* synthetic */ void lambda$dump$0(java.lang.String r4, java.io.PrintWriter r5, java.lang.String[] r6, boolean r7) throws java.io.IOException {
        /*
            r3 = this;
            int r0 = r4.hashCode()
            java.lang.String r1 = "-a"
            switch(r0) {
                case -180412604: goto L4e;
                case 1492: goto L46;
                case 1493: goto L3c;
                case 1494: goto L32;
                case 1497: goto L28;
                case 42995713: goto L1e;
                case 1011236559: goto L14;
                case 1045221602: goto La;
                default: goto L9;
            }
        L9:
            goto L58
        La:
            java.lang.String r0 = "--config"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto L9
            r0 = 3
            goto L59
        L14:
            java.lang.String r0 = "--bitmap"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto L9
            r0 = 1
            goto L59
        L1e:
            java.lang.String r0 = "--all"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto L9
            r0 = 7
            goto L59
        L28:
            java.lang.String r0 = "-f"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto L9
            r0 = 4
            goto L59
        L32:
            java.lang.String r0 = "-c"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto L9
            r0 = 2
            goto L59
        L3c:
            java.lang.String r0 = "-b"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto L9
            r0 = 0
            goto L59
        L46:
            boolean r0 = r4.equals(r1)
            if (r0 == 0) goto L9
            r0 = 6
            goto L59
        L4e:
            java.lang.String r0 = "--fingerprint"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto L9
            r0 = 5
            goto L59
        L58:
            r0 = -1
        L59:
            switch(r0) {
                case 0: goto L85;
                case 1: goto L85;
                case 2: goto L7f;
                case 3: goto L7f;
                case 4: goto L79;
                case 5: goto L79;
                case 6: goto L5d;
                case 7: goto L5d;
                default: goto L5c;
            }
        L5c:
            goto L8b
        L5d:
            com.vivo.services.aod.device.ConfigsBlock r0 = r3.mConfigs
            java.lang.String[] r2 = new java.lang.String[]{r1}
            r0.dump(r5, r2)
            com.vivo.services.aod.device.BitmapBlock r0 = r3.mAodPictures
            java.lang.String[] r2 = new java.lang.String[]{r1}
            r0.dump(r5, r2, r7)
            com.vivo.services.aod.device.FingerprintBlock r0 = r3.mUdPicture
            java.lang.String[] r1 = new java.lang.String[]{r1}
            r0.dump(r5, r1, r7)
            goto L8b
        L79:
            com.vivo.services.aod.device.FingerprintBlock r0 = r3.mUdPicture
            r0.dump(r5, r6)
            goto L8b
        L7f:
            com.vivo.services.aod.device.ConfigsBlock r0 = r3.mConfigs
            r0.dump(r5, r6)
            goto L8b
        L85:
            com.vivo.services.aod.device.BitmapBlock r0 = r3.mAodPictures
            r0.dump(r5, r6)
        L8b:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.aod.device.LogicalStorage.lambda$dump$0(java.lang.String, java.io.PrintWriter, java.lang.String[], boolean):void");
    }

    public synchronized List<Integer> getValue(final String key) {
        final List<Integer> value;
        value = new ArrayList<>();
        process(new Runnable() { // from class: com.vivo.services.aod.device.LogicalStorage$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$getValue$1(key, value);
            }
        });
        return value;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$getValue$1(String key, List value) {
        int[] val = this.mConfigs.getValue(key);
        if (val != null && val.length > 0) {
            for (int v : val) {
                value.add(Integer.valueOf(v));
            }
        }
    }

    public synchronized int updateConfig(final String key, final int[] valueArray) {
        final AtomicInteger res;
        res = new AtomicInteger();
        process(new Runnable() { // from class: com.vivo.services.aod.device.LogicalStorage$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$updateConfig$2(res, key, valueArray);
            }
        });
        return res.get();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateConfig$2(AtomicInteger res, String key, int[] valueArray) {
        res.set(this.mConfigs.update(key, valueArray));
    }

    public synchronized int updateBitmap(final Metadata metadata, final Bitmap bitmap) {
        final AtomicInteger res;
        res = new AtomicInteger();
        process(new Runnable() { // from class: com.vivo.services.aod.device.LogicalStorage$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$updateBitmap$3(res, metadata, bitmap);
            }
        });
        return res.get();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateBitmap$3(AtomicInteger res, Metadata metadata, Bitmap bitmap) {
        res.set(this.mAodPictures.update(metadata, bitmap));
    }

    public synchronized int setUdBitmap(final Metadata metadata, final Bitmap bitmap) {
        final AtomicInteger res;
        res = new AtomicInteger();
        process(new Runnable() { // from class: com.vivo.services.aod.device.LogicalStorage$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$setUdBitmap$4(res, metadata, bitmap);
            }
        });
        return res.get();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setUdBitmap$4(AtomicInteger res, Metadata metadata, Bitmap bitmap) {
        res.set(this.mUdPicture.set(metadata, bitmap));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$clearConfigs$5() {
        this.mConfigs.reset();
    }

    public synchronized void clearConfigs() {
        process(new Runnable() { // from class: com.vivo.services.aod.device.LogicalStorage$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$clearConfigs$5();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$clearBitmaps$6() {
        this.mAodPictures.reset();
    }

    public synchronized void clearBitmaps() {
        process(new Runnable() { // from class: com.vivo.services.aod.device.LogicalStorage$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$clearBitmaps$6();
            }
        });
    }

    public synchronized void updateBrightness(final float brightness) {
        process(new Runnable() { // from class: com.vivo.services.aod.device.LogicalStorage$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$updateBrightness$7(brightness);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateBrightness$7(float brightness) {
        this.mUdPicture.updateBrightness(brightness, Dither.NULL);
        this.mAodPictures.updateBrightness(brightness, Dither.NULL, false);
    }

    public synchronized void setEnabled(final boolean enable) {
        process(new Runnable() { // from class: com.vivo.services.aod.device.LogicalStorage$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$setEnabled$8(enable);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setEnabled$8(boolean enable) {
        writeNode(Constants.AOD.ENABLE_NODE, enable ? "1" : "0");
        SystemProperties.set(Constants.Property.ENABLED, enable ? "1" : "0");
    }

    public synchronized String readNode(final String node) {
        final AtomicReference<String> res;
        res = new AtomicReference<>("-1");
        process(new Runnable() { // from class: com.vivo.services.aod.device.LogicalStorage$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$readNode$9(res, node);
            }
        });
        return res.get();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$readNode$9(AtomicReference res, String node) {
        res.set(this.mDevNode.readNode(node));
    }

    public synchronized boolean writeNode(final String node, final String value) {
        final AtomicBoolean res;
        res = new AtomicBoolean(false);
        process(new Runnable() { // from class: com.vivo.services.aod.device.LogicalStorage$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$writeNode$10(res, node, value);
            }
        });
        return res.get();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$writeNode$10(AtomicBoolean res, String node, String value) {
        res.set(this.mDevNode.writeNode(node, value));
    }
}
