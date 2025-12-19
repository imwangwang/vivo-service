package com.android.server.am;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.am.frozen.FrozenInjectorImpl;
import com.android.server.am.frozen.netdata.FrozenDataInfo;
import com.vivo.framework.vperf.VPerfControl;
import com.vivo.services.perf.bigdata.PerfBigdata;
import com.vivo.services.rms.RmsInjectorImpl;
import com.vivo.services.rms.proxy.VivoBinderProxy;
import com.vivo.services.rms.sp.SpManagerImpl;
import com.vivo.services.security.client.VivoPermissionManager;
import java.io.PrintWriter;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoProcessRecordImpl implements IVivoProcessRecord {
    boolean mColdStartAlreadyNotify = false;
    private final FrozenDataInfo mFrozenDataInfo;
    ProcessRecord mProcessRecord;
    RMProcInfo rmProc;

    public VivoProcessRecordImpl(ProcessRecord _processRecord, ApplicationInfo _info, String _processName, int _uid) {
        this.mProcessRecord = _processRecord;
        this.rmProc = RmsInjectorImpl.getInstance().newProcInfo(_processRecord, _uid, _info.packageName, _info.flags, _processName, _info.primaryCpuAbi);
        this.mFrozenDataInfo = new FrozenDataInfo(_uid, _info.packageName, 7, 0);
        this.mFrozenDataInfo.setProcessName(_processName);
    }

    public void addProcess() {
        if (this.mProcessRecord.getThread() != null) {
            RmsInjectorImpl.getInstance().addProcess(this.rmProc);
            SpManagerImpl.getInstance().identifySuperProcessIfNeed(this.mProcessRecord, this.rmProc);
        }
    }

    public void removeProcess() {
        if (this.mProcessRecord.getThread() != null) {
            RmsInjectorImpl.getInstance().removeProcess(this.rmProc);
            SpManagerImpl.getInstance().clearSuperProcessIfNeed(this.mProcessRecord, this.rmProc);
        }
    }

    public void addDepPkg(String pkg) {
        RmsInjectorImpl.getInstance().addDepPkg(this.rmProc, pkg);
    }

    public void addPkg(String pkg) {
        RmsInjectorImpl.getInstance().addPkg(this.rmProc, pkg);
    }

    public void setDeathReason(String reason) {
        this.rmProc.mKillReason = reason;
    }

    public void setCreateReason(String reason) {
        this.rmProc.mCreateReason = reason;
    }

    public void setPid(int pid) {
        this.rmProc.mPid = pid;
    }

    public void setNeedKeepQuiet(boolean quiet) {
        this.rmProc.needKeepQuiet = quiet;
    }

    public void setRmsPreloaded(boolean preloaded) {
        this.rmProc.rmsPreloaded = preloaded;
    }

    public Object getRMProcInfo() {
        return this.rmProc;
    }

    public void onStartActivity() {
        if (!this.mProcessRecord.mState.hasShownUi() && this.mProcessRecord.mPid > 0) {
            VivoBinderProxy.getInstance().reportHasShownUi(this.mProcessRecord.mPid);
        }
    }

    public void dumpFrozenStatus(PrintWriter pw, String prefix) {
        if (this.mProcessRecord.isFrozen()) {
            pw.print(prefix);
            pw.print("isFrozen=");
            pw.println(this.mProcessRecord.isFrozen());
        }
        if (this.mProcessRecord.mFreezeFlags != 0) {
            pw.print(prefix);
            pw.print("freezeFlags=");
            pw.println(this.mProcessRecord.mFreezeFlags);
        }
        if (this.mProcessRecord.mBoundByTopApp) {
            pw.print(prefix);
            pw.print("boundByTopApp=");
            pw.println(this.mProcessRecord.mBoundByTopApp);
        }
        if (this.mProcessRecord.allowFreeze) {
            pw.print(prefix);
            pw.print("allowFreeze=");
            pw.println(this.mProcessRecord.allowFreeze);
        }
        if (this.mProcessRecord.forbidFreezeForImportantClientBind) {
            pw.print(prefix);
            pw.print("forbidFreezeForImportantClientBind=");
            pw.println(this.mProcessRecord.forbidFreezeForImportantClientBind);
        }
        pw.print(prefix);
        pw.print("isSystemOlated=");
        pw.println(this.mProcessRecord.isSystemOlated);
    }

    public boolean isCheckingPermission(int pid, String processName) {
        if (VivoPermissionManager.isCheckingPermission(pid)) {
            VSlog.d("VPS", "ANR is skiped! processName=" + processName + ";pid=" + pid);
            return true;
        }
        return false;
    }

    public void onProcAnr(String packageName, String processName, String activity, String reason) {
        PerfBigdata.onProcAnr(packageName, processName, activity, reason);
        FrozenInjectorImpl.getInstance().reportAnr(this.rmProc, reason);
    }

    public void processRecordkill(String processName, int pid, boolean mNotResponding, boolean mCrashing) {
        AbsVivoPerfManager ux_perf = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
        if (ux_perf != null && !VivoAmsImpl.mForceStopKill && !mNotResponding && !mCrashing) {
            if (VPerfControl.isLessAndoidT()) {
                ux_perf.perfUXEngine_events(4, 0, processName, 0);
            }
            ux_perf.perfEvent(4243, processName, 2, new int[]{0, pid});
            return;
        }
        VivoAmsImpl.mForceStopKill = false;
    }

    public HostingRecord getHostingRecord() {
        if (this.mProcessRecord != null) {
            return this.mProcessRecord.getHostingRecord();
        }
        return null;
    }

    public boolean getColdStartAlreadyNotify() {
        return this.mColdStartAlreadyNotify;
    }

    public void setColdStartAlreadyNotify(boolean notified) {
        this.mColdStartAlreadyNotify = notified;
    }

    public String getDeathReason() {
        return this.rmProc.mKillReason;
    }

    public void onProcessFrozen() {
        this.mFrozenDataInfo.onFreezeStateChanged(7, true, null);
    }

    public void onProcessUnfrozen(int reason) {
        this.mFrozenDataInfo.onFreezeStateChanged(7, false, convertAmUnfreezeReason(reason));
    }

    private String convertAmUnfreezeReason(int reason) {
        switch (reason) {
            case 1:
                return VivoFirewall.TYPE_ACTIVITY;
            case 2:
                return "finish receiver";
            case 3:
                return "start receiver";
            case 4:
                return "bind service";
            case 5:
                return "unbind service";
            case 6:
                return "start service";
            case 7:
                return "get provider";
            case 8:
                return "remove provider";
            case 9:
                return "ui visibility";
            case 10:
                return "allow list";
            case 11:
                return "process begin";
            case 12:
                return "process end";
            case 13:
                return "trim memory";
            case 14:
            default:
                return "";
            case 15:
                return "ping";
            case 16:
                return "file locks";
            case 17:
                return "file lock check failure";
            case 18:
                return "binder txns";
            case 19:
                return "feature flags";
            case 20:
                return "short fgs timeout";
            case 21:
                return "system init";
            case 22:
                return "backup";
            case 23:
                return "shell";
            case 24:
                return "remove task";
            case 25:
                return "uid idle";
            case 26:
                return "stop service";
            case 27:
                return "executing service";
            case 28:
                return "restriction change";
            case 29:
                return "component disabled";
        }
    }
}
