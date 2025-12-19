package com.android.server.am;

import android.content.Intent;
import android.os.SystemProperties;
import com.android.server.IVivoProcFrozenManager;
import com.android.server.am.frozen.FrozenInjectorImpl;
import com.vivo.services.freezer.FreezeResourceManager;
import java.util.ArrayList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class ProcessFreezeManager implements IVivoProcFrozenManager {
    public static final String TAG = "ActivityManager";
    private static ProcessFreezeManager sManager;
    private ActivityManagerService mAm;
    private FrozenInjectorImpl mFrozenInjector;
    private FreezeStateHelperImpl vivoFreezeState = FreezeStateHelperImpl.getInstance();
    public static boolean DEBUG = SystemProperties.getBoolean("persist.sys.ams_frozen.debug", false);
    private static boolean isFrozenEnable = SystemProperties.get("persist.sys.quickfrozen.enable", "yes").equals("yes");

    public static ProcessFreezeManager getInstance(ActivityManagerService ams) {
        if (sManager == null) {
            sManager = new ProcessFreezeManager(ams);
        }
        return sManager;
    }

    ProcessFreezeManager(ActivityManagerService ams) {
        this.mFrozenInjector = null;
        this.mFrozenInjector = FrozenInjectorImpl.getInstance();
        this.mAm = ams;
    }

    public void addFreezeFlags(ProcessRecord r, int flags) {
        if (!isFrozenEnable) {
            return;
        }
        VSlog.d(TAG, "addFreezeFlags r: " + r + " flags: " + flags);
        r.mFreezeFlags |= flags;
    }

    public void removeFreezeFlags(ProcessRecord r, int flags) {
        if (!isFrozenEnable) {
            return;
        }
        VSlog.d(TAG, "removeFreezeFlags r: " + r + " flags: " + flags);
        r.mFreezeFlags &= ~flags;
        if (flags == 1 || flags == 2) {
            reportFrozenEventIfNeed(r, r.mState.getCurProcState());
        }
    }

    public boolean hasFreezeFlags(ProcessRecord r, int flags) {
        return (r.mFreezeFlags & flags) != 0;
    }

    private boolean permitFreezeFromProcState(ProcessRecord app, int procState) {
        if (procState <= 3 || app.mState.hasOverlayUi() || (app.mFreezeFlags & 2) != 0) {
            return false;
        }
        return 0 == 0 || (app.mFreezeFlags & 1) == 0;
    }

    public void reportFrozenEventIfNeed(ProcessRecord r, int newProcState) {
        if (!isFrozenEnable) {
            return;
        }
        if (!r.firstAllowFreeze && r.allowFreeze) {
            r.firstAllowFreeze = true;
        }
        if (r.isFrozen()) {
            if (!permitFreezeFromProcState(r, newProcState) && checkProcState(r)) {
                this.vivoFreezeState.isKeepFrozen(r.info.packageName, r.info.uid, null, -1, 100, true, "processState = " + newProcState);
                r.allowFreeze = false;
                this.mFrozenInjector.reportFreezeStatus(r.uid, r.processName, r.mPid, false, newProcState);
                return;
            } else {
                if (!r.allowFreeze) {
                    r.allowFreeze = true;
                    this.mFrozenInjector.reportFreezeStatus(r.uid, r.processName, r.mPid, true, newProcState);
                    return;
                }
                return;
            }
        }
        if (r.allowFreeze) {
            if (!permitFreezeFromProcState(r, newProcState)) {
                r.allowFreeze = false;
                this.mFrozenInjector.reportFreezeStatus(r.uid, r.processName, r.mPid, r.allowFreeze, newProcState);
                return;
            }
            return;
        }
        if (permitFreezeFromProcState(r, newProcState) && !r.forbidFreezeForImportantClientBind) {
            r.allowFreeze = true;
            this.mFrozenInjector.reportFreezeStatus(r.uid, r.processName, r.mPid, r.allowFreeze, newProcState);
        }
    }

    private boolean checkProcState(ProcessRecord app) {
        String pkgName = (app == null || app.info == null) ? null : app.info.packageName;
        if (this.mFrozenInjector.isWallpaperService(pkgName) || this.mFrozenInjector.isCurrentInputMethod(pkgName)) {
            return false;
        }
        return true;
    }

    private void reportFreezeStatus(ProcessRecord r, boolean allowFreeze, String reason) {
        if (!allowFreeze && r.isFrozen()) {
            this.vivoFreezeState.isKeepFrozen(r.info.packageName, r.info.uid, null, -1, 100, true, reason);
        }
        if (!r.isSystemApp) {
            this.mFrozenInjector.reportFreezeStatus(r.uid, r.processName, r.mPid, allowFreeze, r.mState.getCurProcState());
        }
    }

    public boolean checkSystemBind(Intent intent, int clientPid, ProcessRecord app, int flag) {
        if (!isFrozenEnable || clientPid != ActivityManagerService.MY_PID || app == null) {
            return false;
        }
        app.forbidFreezeForImportantClientBind = true;
        addFreezeFlags(app, flag);
        return true;
    }

    public void forbitFreezeByClient(ProcessRecord client, ProcessRecord server, int flag) {
        if (isFrozenEnable && server != null && !client.allowFreeze && !server.info.packageName.equals(client.info.packageName)) {
            server.forbidFreezeForImportantClientBind = true;
            addFreezeFlags(server, flag);
            if (server.allowFreeze) {
                if (DEBUG) {
                    VSlog.d(TAG, " set " + server + " freeze no for bind client =" + client + " flag = " + flag);
                }
                reportFreezeStatus(server, false, "client foreground to unfreeze process flag = " + flag);
            }
            server.allowFreeze = false;
        }
    }

    public boolean initTryUnFreeze(ProcessRecord app) {
        return isFrozenEnable && permitFreezeFromProcState(app, app.mState.getCurProcState()) && app.forbidFreezeForImportantClientBind;
    }

    public boolean continueTryUnFreeze(boolean tryUnFreeze, ProcessRecord client, ProcessRecord server, int flag) {
        if (!isFrozenEnable) {
            return false;
        }
        if (tryUnFreeze && !server.info.packageName.equals(client.info.packageName) && checkProcState(server)) {
            if (client.mPid == ActivityManagerService.MY_PID) {
                server.forbidFreezeForImportantClientBind = true;
                addFreezeFlags(server, flag);
                if (!server.allowFreeze) {
                    return false;
                }
                server.allowFreeze = false;
                if (DEBUG) {
                    VSlog.d(TAG, " No need to unfreeze " + server + " beacause system_server bind flag = " + flag);
                }
                reportFreezeStatus(server, false, "client system_server bind flag = " + flag);
                return false;
            }
            if (!permitFreezeFromProcState(client, client.mState.getCurProcState())) {
                return false;
            }
            return tryUnFreeze;
        }
        return tryUnFreeze;
    }

    public void resetFrozenStatusLocked(ArrayList<ProcessRecord> list, boolean enableFrozen) {
        if (enableFrozen == isFrozenEnable) {
            return;
        }
        isFrozenEnable = enableFrozen;
        if (!isFrozenEnable) {
            return;
        }
        for (int i = list.size() - 1; i >= 0; i--) {
            ProcessRecord app = list.get(i);
            app.mFreezeFlags = 0;
            app.allowFreeze = false;
            app.forbidFreezeForImportantClientBind = false;
            app.firstAllowFreeze = true;
        }
    }

    public void TryUnFreezeIfNeed(boolean tryUnFreeze, ProcessRecord app) {
        if (isFrozenEnable && tryUnFreeze && !app.allowFreeze) {
            if (DEBUG) {
                VSlog.d(TAG, " set " + app + " UnFreeze yes for not bind");
            }
            app.forbidFreezeForImportantClientBind = false;
            app.allowFreeze = true;
            reportFreezeStatus(app, true, "no bind yet");
        }
    }

    public void reportFrozenEventIfNeed(ProcessRecord app, int prevProcState, int procState) {
        if (!isFrozenEnable) {
            return;
        }
        if (prevProcState != procState || !app.firstAllowFreeze) {
            reportFrozenEventIfNeed(app, procState);
            FreezeResourceManager.getInstance().reportProcStateAsync(app, procState);
        }
    }
}
