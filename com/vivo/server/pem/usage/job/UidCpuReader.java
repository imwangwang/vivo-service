package com.vivo.server.pem.usage.job;

import android.os.Process;
import android.util.SparseLongArray;
import com.android.internal.os.KernelCpuUidTimeReader;
import com.vivo.server.pem.usage.UsageRestrictionManager;

/* loaded from: classes.dex */
class UidCpuReader {
    private static final long DEFAULT_KERNEL_UID_READERS_THROTTLE_TIME = 1000;
    private KernelCpuUidTimeReader.KernelCpuUidUserSysTimeReader mCpuUidUserSysTimeReader;
    private final UsageRestrictionManager mURManager;

    public UidCpuReader(UsageRestrictionManager mgr) {
        this.mURManager = mgr;
        init();
    }

    private void init() {
        this.mCpuUidUserSysTimeReader = new KernelCpuUidTimeReader.KernelCpuUidUserSysTimeReader(true);
        this.mCpuUidUserSysTimeReader.setThrottle(1000L);
    }

    private int mapUid(int uid) {
        if (Process.isSdkSandboxUid(uid)) {
            return Process.getAppUidForSdkSandboxUid(uid);
        }
        return this.mURManager.getOwnerUidOfIsolatedUid(uid);
    }

    void readDeltaUs(final SparseLongArray uidCpuTime) {
        if (uidCpuTime == null) {
            return;
        }
        this.mCpuUidUserSysTimeReader.readDelta(true, new KernelCpuUidTimeReader.Callback() { // from class: com.vivo.server.pem.usage.job.UidCpuReader$$ExternalSyntheticLambda0
            public final void onUidCpuTime(int i, Object obj) {
                this.f$0.lambda$readDeltaUs$0(uidCpuTime, i, (long[]) obj);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$readDeltaUs$0(SparseLongArray uidCpuTime, int uid, long[] timesUs) {
        long cpuTime = timesUs[0] + timesUs[1];
        int ownerUid = mapUid(uid);
        if (Process.isIsolatedUid(ownerUid)) {
            return;
        }
        if (ownerUid == uid) {
            uidCpuTime.put(ownerUid, cpuTime);
        } else {
            uidCpuTime.put(ownerUid, uidCpuTime.get(ownerUid, 0L) + cpuTime);
        }
    }
}
