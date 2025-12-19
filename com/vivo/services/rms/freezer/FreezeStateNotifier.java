package com.vivo.services.rms.freezer;

import com.vivo.services.rms.RMServer;

/* loaded from: classes.dex */
public class FreezeStateNotifier {

    private static final class Instance {
        private static final FreezeStateNotifier INSTANCE = new FreezeStateNotifier();

        private Instance() {
        }
    }

    private FreezeStateNotifier() {
    }

    public static FreezeStateNotifier getInstance() {
        return Instance.INSTANCE;
    }

    public void notifyPackageFrozen(String pkgName, int uid, int[] pids, int curOwnerFlag, int lastOwnerFlag, long stateChangedUpTime, long duration, String reason) {
        RMServer.getInstance().onPackageFreezeStateChanged(true, pkgName, uid, pids, curOwnerFlag, lastOwnerFlag, stateChangedUpTime, duration, reason);
    }

    public void notifyPackageThawed(String pkgName, int uid, int[] pids, int curOwnerFlag, int lastOwnerFlag, long stateChangedUpTime, long duration, String reason) {
        RMServer.getInstance().onPackageFreezeStateChanged(false, pkgName, uid, pids, curOwnerFlag, lastOwnerFlag, stateChangedUpTime, duration, reason);
    }
}
