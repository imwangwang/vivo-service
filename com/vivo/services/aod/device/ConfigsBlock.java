package com.vivo.services.aod.device;

import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.Log;
import java.io.PrintWriter;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.function.BiConsumer;

/* loaded from: classes.dex */
public class ConfigsBlock extends BaseStorage {
    static final int DESIRED_CAPACITY = 5912;
    private static final int KEY_LEN_SIZE = 4;
    private static final int KEY_MAX_SIZE = 64;
    private static final int MAX_KEYS_NUM = 64;
    private static final String TAG = "AOD#ConfigsBlock";
    private static final int VALUE_LEN_MAX = 5;
    private static final int VALUE_LEN_SIZE = 4;
    private static final int VALUE_MAX_SIZE = 20;
    private final ArrayMap<String, Integer> configs = new ArrayMap<>();

    public ConfigsBlock(int address, ByteBuffer data) {
        this.data = data;
        this.mAddress = address;
        super.reset();
    }

    @Override // com.vivo.services.aod.device.BaseStorage
    public void reset() {
        this.configs.clear();
        super.reset();
        if (loggable) {
            Log.d(TAG, "onReset");
        }
    }

    public int update(String key, int[] values) {
        if (TextUtils.isEmpty(key)) {
            Log.e(TAG, "empty key");
            return 13;
        }
        if (!this.configs.containsKey(key)) {
            byte[] keyBytes = Utils.padding(key.getBytes());
            int keyLen = keyBytes.length;
            if (keyLen > 64) {
                Log.e(TAG, "out of max key len (64), or key len = 0");
                return 14;
            }
            int valLen = values.length;
            if (valLen > 5) {
                Log.e(TAG, "out of max value len (5)");
                return 15;
            }
            int size = keyLen + 4 + 4 + (valLen * 4);
            if (size > this.data.remaining()) {
                Log.e(TAG, "memory out of max capacity");
                return 16;
            }
            if (loggable) {
                Log.d(TAG, "addr:" + getAddress() + ", pos:" + this.data.position() + ", Configs Size:" + getBodySize() + ", wil added Size:" + size);
            }
            addUsedSize(size);
            signature(false);
            this.data.putInt(keyLen);
            this.data.put(keyBytes);
            this.configs.put(key, Integer.valueOf(this.data.position()));
            if (loggable) {
                Log.d(TAG, "add key(" + (this.configs.size() - 1) + "):" + key + ", pos:" + this.data.position());
            }
            this.data.putInt(valLen);
            for (int i : values) {
                this.data.putInt(i);
            }
            signature(true);
            return 12;
        }
        int position = this.configs.get(key).intValue();
        int len = this.data.getInt(position);
        int valLen2 = values.length;
        if (len != valLen2) {
            Log.e(TAG, String.format("value array size changed %d -> %d", Integer.valueOf(len), Integer.valueOf(valLen2)));
            return 17;
        }
        if (loggable) {
            Log.d(TAG, "update key(" + this.configs.indexOfKey(key) + "):" + key + ", values = " + Arrays.toString(values));
        }
        signature(false);
        for (int i2 = 0; i2 < values.length; i2++) {
            this.data.putInt(((i2 + 1) * 4) + position, values[i2]);
        }
        signature(true);
        return 12;
    }

    public int[] getValue(String key) {
        if (this.configs.containsKey(key)) {
            int mark = this.data.position();
            this.data.position(this.configs.get(key).intValue());
            int len = this.data.getInt();
            int[] values = new int[len];
            for (int i = 0; i < len; i++) {
                values[i] = this.data.getInt();
            }
            Log.d(TAG, "get key:" + key + ", valLen = " + len + ", values = " + Arrays.toString(values));
            this.data.position(mark);
            return values;
        }
        return null;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:26:0x0050  */
    @Override // com.vivo.services.aod.device.BaseStorage
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    protected void dump(java.io.PrintWriter r5, java.lang.String[] r6) {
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
                case 1502: goto L33;
                case 42995713: goto L29;
                case 43005119: goto L1f;
                case 1333069025: goto L15;
                default: goto L14;
            }
        L14:
            goto L50
        L15:
            java.lang.String r1 = "--help"
            boolean r1 = r0.equals(r1)
            if (r1 == 0) goto L14
            r2 = 5
            goto L51
        L1f:
            java.lang.String r1 = "--key"
            boolean r1 = r0.equals(r1)
            if (r1 == 0) goto L14
            r2 = 3
            goto L51
        L29:
            java.lang.String r1 = "--all"
            boolean r1 = r0.equals(r1)
            if (r1 == 0) goto L14
            r2 = r3
            goto L51
        L33:
            java.lang.String r1 = "-k"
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
            r4.dumpInternal(r5, r1)
            goto L6a
        L65:
            r1 = 0
            r4.dumpInternal(r5, r1)
        L6a:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.aod.device.ConfigsBlock.dump(java.io.PrintWriter, java.lang.String[]):void");
    }

    private void dumpInternal(final PrintWriter pw, final String key) {
        final boolean dumpAll = TextUtils.isEmpty(key);
        if (dumpAll) {
            pw.println("\nAOD Configs:");
        } else {
            pw.println(String.format("Config(%s):", key));
        }
        this.configs.forEach(new BiConsumer() { // from class: com.vivo.services.aod.device.ConfigsBlock$$ExternalSyntheticLambda0
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                this.f$0.lambda$dumpInternal$0(dumpAll, key, pw, (String) obj, (Integer) obj2);
            }
        });
        if (dumpAll) {
            pw.println(String.format("address(%d),capacity(%d)\nStorage:{\n address-size(%d)\n used-size-size(%d)\n key-values-size(%d)\n signature-size(%d)\n remaining-size(%d)\n}", Integer.valueOf(getAddress()), Integer.valueOf(this.data.capacity()), 4, 4, Integer.valueOf(getBodySize()), 16, Integer.valueOf(this.data.remaining())));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$dumpInternal$0(boolean dumpAll, String key, PrintWriter pw, String k, Integer p) {
        if (dumpAll || TextUtils.equals(key, k)) {
            pw.println("key:" + k + ",values:" + Arrays.toString(getValue(k)));
        }
    }

    private void dumpHelp(PrintWriter pw) {
        pw.println("COMMAND: ");
        pw.println("    dumpsys adsp -c [OPTIONS...] \n");
        pw.println("OPTIONS: ");
        pw.println("    [-h|--help] \n    [-k|--key] \"key<String>\" \n    [-a|--all]");
        pw.println();
    }
}
