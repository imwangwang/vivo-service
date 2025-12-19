package com.android.server.am;

import android.text.TextUtils;
import com.android.server.LocalServices;
import com.vivo.common.utils.VLog;
import com.vivo.services.autorecover.SystemAutoRecoverManagerInternal;
import com.vivo.services.autorecover.SystemAutoRecoverService;

/* loaded from: classes.dex */
public class VivoAppExitInfoTrackerImpl implements IVivoAppExitInfoTracker {
    private AppCrashRescueUtil mUtil;

    public void notifyAppDied(String pkgName, String processName, int pid, int reason, String description, int user) {
        try {
            if (TextUtils.equals(pkgName, processName)) {
                processName = null;
            } else if (processName != null && pkgName != null && processName.startsWith(pkgName)) {
                processName = processName.substring(pkgName.length());
            }
            ((SystemAutoRecoverManagerInternal) LocalServices.getService(SystemAutoRecoverManagerInternal.class)).notifyAppDied(pkgName + (processName == null ? "" : processName), pid, reason, description, user);
        } catch (Exception e) {
            VLog.d(SystemAutoRecoverService.TAG, "notifyAppDied cause exception:" + e);
        }
    }

    public void noteAppKilled(String packageName, String processName, int reasonCode) {
        if (this.mUtil == null) {
            this.mUtil = AppCrashRescueUtil.getInstance();
        }
        if (this.mUtil != null) {
            this.mUtil.noteAppKilled(packageName, processName, reasonCode);
        }
    }
}
