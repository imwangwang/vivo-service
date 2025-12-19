package com.android.server.am;

import android.content.Intent;
import java.util.ArrayList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFcmGoldPassSupervisor {
    private final Object mFcmLock;
    private boolean mUseUnfreeze;
    private ArrayList<String> sFcmGoldPassActions;
    private ArrayList<String> sFcmGoldPassBackList;

    private VivoFcmGoldPassSupervisor() {
        this.sFcmGoldPassActions = new ArrayList<>();
        this.sFcmGoldPassBackList = new ArrayList<>();
        this.mFcmLock = new Object();
    }

    private static class Instance {
        private static final VivoFcmGoldPassSupervisor INSTANCE = new VivoFcmGoldPassSupervisor();

        private Instance() {
        }
    }

    public static VivoFcmGoldPassSupervisor getInstance() {
        return Instance.INSTANCE;
    }

    public void updateFcmPolicy(boolean useUnfreeze, ArrayList<String> fcmActionLists, ArrayList<String> fcmBlackLists) {
        synchronized (this.mFcmLock) {
            this.sFcmGoldPassActions.clear();
            this.sFcmGoldPassBackList.clear();
            this.sFcmGoldPassActions = (ArrayList) fcmActionLists.clone();
            this.sFcmGoldPassBackList = (ArrayList) fcmBlackLists.clone();
            this.mUseUnfreeze = useUnfreeze;
            VSlog.i("RMS-FCM", "Fcm gold pass supervisor get fcm policy. useUnfreeze: " + this.mUseUnfreeze + ", sFcmGoldPassActions: " + this.sFcmGoldPassActions.toString() + ", sFcmGoldPassBackList: " + this.sFcmGoldPassBackList.toString());
        }
    }

    public boolean isUseUnfreeze() {
        return this.mUseUnfreeze;
    }

    /* JADX WARN: Removed duplicated region for block: B:12:0x001d  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean allowDeliverFcmBroadcast(android.content.Intent r4, java.lang.String r5) {
        /*
            r3 = this;
            java.lang.Object r0 = r3.mFcmLock
            monitor-enter(r0)
            if (r4 == 0) goto L1d
            java.util.ArrayList<java.lang.String> r1 = r3.sFcmGoldPassActions     // Catch: java.lang.Throwable -> L1b
            java.lang.String r2 = r4.getAction()     // Catch: java.lang.Throwable -> L1b
            boolean r1 = r1.contains(r2)     // Catch: java.lang.Throwable -> L1b
            if (r1 == 0) goto L1d
            java.util.ArrayList<java.lang.String> r1 = r3.sFcmGoldPassBackList     // Catch: java.lang.Throwable -> L1b
            boolean r1 = r1.contains(r5)     // Catch: java.lang.Throwable -> L1b
            if (r1 != 0) goto L1d
            r1 = 1
            goto L1e
        L1b:
            r1 = move-exception
            goto L20
        L1d:
            r1 = 0
        L1e:
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L1b
            return r1
        L20:
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L1b
            throw r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.VivoFcmGoldPassSupervisor.allowDeliverFcmBroadcast(android.content.Intent, java.lang.String):boolean");
    }

    public boolean needAddIncludeStoppedFlag(Intent intent, String targetPkgName) {
        return (intent.getFlags() & 32) == 0 && allowDeliverFcmBroadcast(intent, targetPkgName);
    }
}
