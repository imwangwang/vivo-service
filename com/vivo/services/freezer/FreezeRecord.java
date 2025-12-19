package com.vivo.services.freezer;

import android.hardware.graphics.common.V1_0.Dataspace;
import android.os.Process;
import android.os.SystemClock;
import android.os.Trace;
import android.os.UserHandle;
import android.util.ArraySet;
import android.util.SparseArray;
import com.android.server.am.FreezeStateHelperImpl;
import com.android.server.am.ProcessRecord;
import com.android.server.am.RMProcHelper;
import com.android.server.am.frozen.policy.BenchMarkMode;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.freezer.FreezerHandle;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.cgrp.CgrpUtils;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class FreezeRecord {
    public int curOwnerFlag;
    public int frozenFlag;
    private boolean hasSetSystemApp;
    public boolean isFrozen;
    public boolean isSystemApp;
    public long lastFreezeTime;
    public int lastOwnerFlag;
    public long lastThawTime;
    public String pkgName;
    public int reasonCode;
    public String thawReason;
    public int uid;
    public int resourceFlag = -1;
    private final SparseArray<Integer> sandboxPidWithUid = new SparseArray<>(6);
    protected final List<FreezeRequest> mRequestList = new ArrayList(4);
    private final ArraySet<Integer> frozenPids = new ArraySet<>(6);
    private final ArraySet<Integer> thawedPids = new ArraySet<>(6);
    private final FreezerManager mMgr = FreezerManager.getInstance();

    protected FreezeRecord(int uid, String pkgName) {
        this.uid = uid;
        this.pkgName = pkgName;
    }

    protected FreezeRecord export() {
        FreezeRecord export = new FreezeRecord(this.uid, this.pkgName);
        export.frozenFlag = this.frozenFlag;
        export.curOwnerFlag = this.curOwnerFlag;
        export.lastOwnerFlag = this.lastOwnerFlag;
        export.isFrozen = this.isFrozen;
        export.isSystemApp = this.isSystemApp;
        export.lastFreezeTime = this.lastFreezeTime;
        export.lastThawTime = this.lastThawTime;
        export.thawReason = this.thawReason;
        export.reasonCode = this.reasonCode;
        export.resourceFlag = this.resourceFlag;
        export.frozenPids.addAll((ArraySet<? extends Integer>) this.frozenPids);
        export.thawedPids.addAll((ArraySet<? extends Integer>) this.thawedPids);
        export.mRequestList.addAll(this.mRequestList);
        return export;
    }

    public int[] getFrozenPids() {
        ArraySet<Integer> frozenPids = new ArraySet<>(this.frozenPids);
        int size = frozenPids.size();
        if (size > 0) {
            int[] ret = new int[size];
            for (int i = 0; i < size; i++) {
                ret[i] = frozenPids.valueAt(i).intValue();
            }
            return ret;
        }
        return null;
    }

    public int[] getThawedPids() {
        ArraySet<Integer> thawedPids = new ArraySet<>(this.thawedPids);
        int size = thawedPids.size();
        if (size > 0) {
            int[] ret = new int[size];
            for (int i = 0; i < size; i++) {
                ret[i] = thawedPids.valueAt(i).intValue();
            }
            return ret;
        }
        return null;
    }

    protected boolean doFreezeIfNeeded(FreezerHandle.Owner owner, FreezerHandle.Params params, long duration, int resFlags) {
        boolean ret = true;
        updateRequest(owner, params, duration, resFlags);
        if (!this.isFrozen && !(ret = doFreeze(getRequest(owner), false))) {
            clearRequest(owner);
        }
        return ret;
    }

    protected boolean doThawIfNeeded(FreezerHandle.Owner owner) {
        return doThawIfNeeded(owner, false);
    }

    protected boolean doThawIfNeeded(FreezerHandle.Owner owner, boolean timeout) {
        if (!checkThawPermission(owner)) {
            VSlog.w(FreezerManager.TAG, this.pkgName + " Has no permssion to thaw for " + owner.getOwner() + ", uid = " + this.uid);
            return false;
        }
        clearRequest(owner);
        if (this.isFrozen && hasNoRequest()) {
            return doThaw(owner, timeout);
        }
        if (owner.getFlag() == this.curOwnerFlag) {
            switchRequestOwner();
            return true;
        }
        return true;
    }

    protected void thawIfTimeout() {
        if (this.isFrozen) {
            long now = SystemClock.uptimeMillis();
            for (FreezeRequest request : this.mRequestList) {
                if (request.isActive() && request.mDuration > 0 && now - request.mRequestTime >= request.mDuration) {
                    doThawIfNeeded(request.mOwner, true);
                }
            }
        }
    }

    protected boolean forceFreeze(FreezerHandle.Owner owner, FreezerHandle.Params params, long duration) {
        if (!checkForceFreezePermission(owner)) {
            return false;
        }
        boolean ret = true;
        updateRequest(owner, params, duration, -1);
        if (!this.isFrozen && !(ret = doFreeze(getRequest(owner), true))) {
            clearRequest(owner);
        }
        return ret;
    }

    protected boolean forceThaw(FreezerHandle.Owner owner) {
        if (!checkForceThawPermission(owner)) {
            return false;
        }
        clearAllRequest();
        return doThaw(owner, false);
    }

    private boolean doFreeze(FreezeRequest request, boolean force) {
        long s2;
        long s3;
        Iterator<Integer> it;
        List<ProcessInfo> procs;
        if (request == null) {
            return false;
        }
        long s1 = FreezerManager.DEBUG_PERF ? System.nanoTime() : 0L;
        List<ProcessInfo> procs2 = AppManager.getInstance().getProcessInfoList(this.uid, this.pkgName);
        List<ProcessInfo> sandboxProcs = AppManager.getInstance().getSandboxProcessInfoList(this.uid, this.pkgName);
        procs2.addAll(sandboxProcs);
        setIsSystemApp(procs2);
        boolean freezable = true;
        long frozenFailedReason = 0;
        if (procs2.isEmpty()) {
            frozenFailedReason = 134217728;
            freezable = false;
        }
        if (!force && freezable) {
            s2 = 0;
            frozenFailedReason = finalCheck(request.mOwner, request.mParams, procs2);
            if (frozenFailedReason != 0) {
                freezable = false;
                VSlog.e(FreezerManager.TAG, "freeze " + this.pkgName + " fail for finalCheck return false");
            }
        } else {
            s2 = 0;
        }
        if (freezable) {
            long jUptimeMillis = SystemClock.uptimeMillis();
            s3 = 0;
            long s32 = this.lastThawTime;
            if (jUptimeMillis - s32 < 1000 && "pem_freezer".equals(request.mOwner.getOwner())) {
                VSlog.d(FreezerManager.TAG, "freeze " + this.pkgName + " fail, because since last thaw is less than 1s");
                freezable = false;
                frozenFailedReason = 34359738368L;
            }
        } else {
            s3 = 0;
        }
        if (!freezable) {
            if (frozenFailedReason == 134217728) {
                VSlog.e(FreezerManager.TAG, "no process found for " + this.pkgName + VivoWmsFoldUiUtil.COLON_SEPARATOR + this.uid);
                return false;
            }
            ProcessInfo info = (ProcessInfo) procs2.getFirst();
            if ((request.mOwner.getFlag() & 58) != 0 && info != null && info.mRecord != null) {
                info.mRecord.updateFrozenFailedReasonIfNeed(frozenFailedReason, null);
                return false;
            }
            return false;
        }
        ArraySet<Integer> pids = getPids(procs2);
        if (FreezerManager.DEBUG_PERF) {
            s2 = System.nanoTime();
        }
        if (pids != null && !pids.isEmpty()) {
            traceFreeze();
            Iterator<Integer> it2 = pids.iterator();
            while (it2.hasNext()) {
                Integer pid = it2.next();
                try {
                    it = it2;
                } catch (Exception e) {
                    exception = e;
                    it = it2;
                }
                try {
                    procs = procs2;
                    try {
                        Process.setProcessFrozen(pid.intValue(), getFixedUid(pid.intValue(), this.uid), true);
                    } catch (Exception e2) {
                        exception = e2;
                        VSlog.e(FreezerManager.TAG, "freeze " + this.pkgName + "(" + this.uid + ") pid:" + pid + " exception: " + exception, exception);
                        setFrozenStatus(pid.intValue(), true, request.mOwner.getFlag());
                        it2 = it;
                        procs2 = procs;
                    }
                } catch (Exception e3) {
                    exception = e3;
                    procs = procs2;
                    VSlog.e(FreezerManager.TAG, "freeze " + this.pkgName + "(" + this.uid + ") pid:" + pid + " exception: " + exception, exception);
                    setFrozenStatus(pid.intValue(), true, request.mOwner.getFlag());
                    it2 = it;
                    procs2 = procs;
                }
                setFrozenStatus(pid.intValue(), true, request.mOwner.getFlag());
                it2 = it;
                procs2 = procs;
            }
            if (FreezerManager.DEBUG_PERF) {
                s3 = System.nanoTime();
            }
            VSlog.d(FreezerManager.TAG, "freeze " + this.pkgName + "(" + this.uid + ") pids:" + pids + " by " + request.mOwner.getOwner() + (FreezerManager.DEBUG_PERF ? " took " + ((s3 - s1) / 1000) + "(" + ((s3 - s2) / 1000) + ")us" : ""));
            this.thawedPids.clear();
            this.frozenPids.addAll((ArraySet<? extends Integer>) pids);
            this.isFrozen = true;
            this.lastFreezeTime = SystemClock.uptimeMillis();
            this.curOwnerFlag = request.mOwner.getFlag();
            this.resourceFlag = request.mResFlags;
            this.mMgr.onFreezeStateChange(export());
            return true;
        }
        return false;
    }

    protected long isPerceptible(FreezerHandle.Owner owner, FreezerHandle.Params params, ProcessInfo proc) {
        if (BenchMarkMode.inBenchmarkMode && !BenchMarkMode.getInstance().isAllocFreezeInBenchMode(proc)) {
            return 536870912L;
        }
        if (proc.isVisible()) {
            VSlog.d(FreezerManager.TAG, "isPerceptible isVisible,  procName " + proc.mProcName);
            return 1073741824L;
        }
        if (proc.mRecord != null && (proc.mRecord.mWorkingState & Dataspace.RANGE_FULL) != 0) {
            VSlog.d(FreezerManager.TAG, "isPerceptible job_running,  procName " + proc.mProcName);
            return 68719476736L;
        }
        long frozenFailedReason = 0;
        ProcessRecord app = proc.mParent;
        if (app == null) {
            return 0L;
        }
        if (!app.isAllowFreeze()) {
            VSlog.e(FreezerManager.TAG, "process " + proc.mProcName + " not allow freeze!");
            int state = RMProcHelper.getInt(app, 2);
            int freezeFlag = RMProcHelper.getInt(app, 15);
            if ((freezeFlag & 1) != 0) {
                frozenFailedReason = 0 | 2;
            }
            if ((freezeFlag & 2) != 0) {
                frozenFailedReason |= 4;
            }
            if (state == 6) {
                frozenFailedReason |= 1;
            }
            if (frozenFailedReason == 0) {
                return 17179869184L;
            }
            return frozenFailedReason;
        }
        boolean publishingProvider = (2 & app.mFreezeFlags) != 0;
        boolean isInFullBackup = app.isInFullBackup();
        boolean isPersistent = app.isPersistent();
        boolean hasJobBinding = (app.mFreezeFlags & 16) != 0;
        if (0 != 0) {
            VSlog.e(FreezerManager.TAG, "process " + proc.mProcName + " hasExecutingService!");
            frozenFailedReason = 0 | 2;
        }
        if (publishingProvider) {
            VSlog.e(FreezerManager.TAG, "process " + proc.mProcName + " isPublishingProvider!");
            frozenFailedReason |= 4;
        }
        if (hasJobBinding) {
            VSlog.e(FreezerManager.TAG, "process " + proc.mProcName + "  has job binding!");
            frozenFailedReason |= 2147483648L;
        }
        if (isInFullBackup) {
            VSlog.e(FreezerManager.TAG, "process " + proc.mProcName + " isInFullBackup!");
            frozenFailedReason |= 4294967296L;
        }
        if (isPersistent) {
            VSlog.e(FreezerManager.TAG, "process " + proc.mProcName + " isPersistent!");
            return frozenFailedReason | 8589934592L;
        }
        return frozenFailedReason;
    }

    protected long finalCheck(FreezerHandle.Owner owner, FreezerHandle.Params params, List<ProcessInfo> procs) {
        if (procs == null || procs.isEmpty()) {
            return 134217728L;
        }
        boolean freezable = true;
        long frozenFailedReason = 0;
        ProcessInfo tmpProc = (ProcessInfo) procs.getFirst();
        int minAdj = tmpProc.mAdj;
        if (tmpProc.hasShownUi() && tmpProc.mAdjType != null && tmpProc.mAdjType.contains("pause")) {
            VSlog.d(FreezerManager.TAG, "final check failed, pkName " + tmpProc.mPkgName + " isPausing");
            freezable = false;
            frozenFailedReason = 268435456;
        }
        if (freezable) {
            frozenFailedReason = isPerceptible(owner, params, tmpProc);
            if (frozenFailedReason != 0) {
                freezable = false;
                VSlog.d(FreezerManager.TAG, "final check failed, pkName " + tmpProc.mPkgName + " not perceptible owner " + owner);
            }
        }
        for (int i = 1; i < procs.size(); i++) {
            ProcessInfo tmpProc2 = procs.get(i);
            if (tmpProc2.mAdj < minAdj) {
                minAdj = tmpProc2.mAdj;
                if (freezable) {
                    freezable = (tmpProc2.hasShownUi() && tmpProc2.mAdjType != null && tmpProc2.mAdjType.contains("pause")) ? false : true;
                    if (FreezerManager.DEBUG && !freezable) {
                        VSlog.d(FreezerManager.TAG, "final check failed, pausing:" + tmpProc2);
                    }
                }
                if (freezable) {
                    frozenFailedReason = isPerceptible(owner, params, tmpProc2);
                    freezable = frozenFailedReason == 0;
                    if (FreezerManager.DEBUG && !freezable) {
                        VSlog.d(FreezerManager.TAG, "final check failed, perceptible:" + tmpProc2);
                    }
                }
            }
        }
        return frozenFailedReason;
    }

    private void setIsSystemApp(List<ProcessInfo> procs) {
        if (this.hasSetSystemApp) {
            return;
        }
        int N = procs != null ? procs.size() : 0;
        if (N > 0) {
            ProcessInfo proc = null;
            for (int index = 0; index < N; index++) {
                ProcessInfo proc2 = procs.get(index);
                proc = proc2;
                if (proc != null && !UserHandle.isIsolated(proc.mUid)) {
                    break;
                }
            }
            if (proc != null) {
                this.isSystemApp = proc.isSystemApp();
                this.hasSetSystemApp = true;
            }
        }
    }

    private boolean doThaw(FreezerHandle.Owner owner, boolean timeout) {
        ArraySet<Integer> newPids = filterDiedPids(this.frozenPids);
        if (newPids != null && newPids.size() > 0) {
            Iterator<Integer> it = newPids.iterator();
            while (it.hasNext()) {
                int pid = it.next().intValue();
                if (checkUidForPid(this.uid, pid)) {
                    try {
                        Process.setProcessFrozen(pid, getFixedUid(pid, this.uid), false);
                    } catch (Exception exception) {
                        VSlog.e(FreezerManager.TAG, "thaw " + this.pkgName + "(" + this.uid + ") pid:" + pid + " exception " + exception, exception);
                    }
                    setFrozenStatus(pid, false, this.curOwnerFlag);
                }
            }
            VSlog.d(FreezerManager.TAG, "thaw " + this.pkgName + "(" + this.uid + ") pids:" + newPids + " by " + owner.getOwner() + (timeout ? " timeout" : " " + this.thawReason));
            this.thawedPids.addAll((ArraySet<? extends Integer>) newPids);
        }
        this.frozenPids.clear();
        this.sandboxPidWithUid.clear();
        this.isFrozen = false;
        this.frozenFlag = 0;
        this.lastOwnerFlag = this.curOwnerFlag;
        this.curOwnerFlag = 0;
        this.resourceFlag = -1;
        this.lastThawTime = SystemClock.uptimeMillis();
        traceThaw();
        this.mMgr.onFreezeStateChange(export());
        return true;
    }

    private int getFixedUid(int pid, int originUid) {
        return this.sandboxPidWithUid.contains(pid) ? this.sandboxPidWithUid.get(pid).intValue() : originUid;
    }

    private void setFrozenStatus(int pid, boolean frozen, int ownerFlag) {
        ProcessInfo proc = AppManager.getInstance().getProcessInfo(pid);
        ProcessRecord app = proc != null ? proc.mParent : null;
        if (app != null) {
            app.setFrozenStatus(frozen);
            if (!frozen && app.getDelayTimeFreezeAppByAosp() != -1) {
                FreezeStateHelperImpl.getInstance().freezeAppByAosp(app, app.getDelayTimeFreezeAppByAosp());
            }
        }
    }

    private void updateRequest(FreezerHandle.Owner owner, FreezerHandle.Params params, long duration, int resFlags) {
        FreezeRequest request = getRequest(owner);
        if (request == null) {
            request = new FreezeRequest(owner, params);
            this.mRequestList.add(request);
        }
        request.makeActive();
        this.frozenFlag |= owner.getFlag();
        request.mRequestTime = SystemClock.uptimeMillis();
        request.mDuration = duration;
        request.mResFlags = resFlags;
    }

    private void clearRequest(FreezerHandle.Owner owner) {
        FreezeRequest request = getRequest(owner);
        if (request != null) {
            request.makeInactive();
            this.frozenFlag &= ~owner.getFlag();
        }
    }

    private void clearAllRequest() {
        for (FreezeRequest request : this.mRequestList) {
            request.makeInactive();
        }
    }

    private void switchRequestOwner() {
        FreezeRequest earlyRequest = null;
        for (FreezeRequest request : this.mRequestList) {
            if (request.isActive()) {
                if (earlyRequest == null) {
                    earlyRequest = request;
                } else if (request.mRequestTime < earlyRequest.mRequestTime) {
                    earlyRequest = request;
                }
            }
        }
        this.lastOwnerFlag = this.curOwnerFlag;
        this.curOwnerFlag = earlyRequest.mOwner.getFlag();
        this.resourceFlag = earlyRequest.mResFlags;
        if (this.frozenPids.size() > 0) {
            Iterator<Integer> it = this.frozenPids.iterator();
            while (it.hasNext()) {
                Integer pid = it.next();
                setFrozenStatus(pid.intValue(), this.isFrozen, this.curOwnerFlag);
            }
        }
        this.mMgr.onFreezeStateChange(export());
    }

    private FreezeRequest getRequest(FreezerHandle.Owner owner) {
        for (FreezeRequest request : this.mRequestList) {
            if (request.mOwner.equals(owner)) {
                return request;
            }
        }
        return null;
    }

    public FreezeRequest getCurRequest() {
        for (FreezeRequest request : this.mRequestList) {
            if (request.mOwner.getFlag() == this.curOwnerFlag) {
                return request;
            }
        }
        return null;
    }

    private boolean checkForceFreezePermission(FreezerHandle.Owner owner) {
        return owner.equals(FreezerHandle.Owner.TEST) || owner.equals(FreezerHandle.Owner.SUPERVISOR) || owner.equals(FreezerHandle.Owner.FAST) || owner.equals(FreezerHandle.Owner.SCENE);
    }

    private boolean checkForceThawPermission(FreezerHandle.Owner owner) {
        return owner.equals(FreezerHandle.Owner.SUPERVISOR) || owner.equals(FreezerHandle.Owner.FAST) || owner.equals(FreezerHandle.Owner.SCENE);
    }

    private boolean checkThawPermission(FreezerHandle.Owner owner) {
        if (owner.equals(FreezerHandle.Owner.SUPERVISOR)) {
            return true;
        }
        for (FreezeRequest request : this.mRequestList) {
            if (request.mOwner.equals(owner) && request.isActive()) {
                return true;
            }
        }
        return false;
    }

    private boolean hasNoRequest() {
        for (FreezeRequest request : this.mRequestList) {
            if (request.isActive()) {
                return false;
            }
        }
        return true;
    }

    private ArraySet<Integer> filterDiedPids(ArraySet<Integer> oldPids) {
        int size = oldPids != null ? oldPids.size() : 0;
        if (size <= 0) {
            return null;
        }
        ArraySet<Integer> newPids = new ArraySet<>(size);
        Iterator<Integer> it = oldPids.iterator();
        while (it.hasNext()) {
            int pid = it.next().intValue();
            if (checkUidForPid(this.uid, pid)) {
                newPids.add(Integer.valueOf(pid));
            }
        }
        return newPids;
    }

    private boolean checkUidForPid(int uid, int pid) {
        return new File(CgrpUtils.getCgroupRoot(uid, pid)).exists() || checkUidAttr(uid, pid) || AppManager.getInstance().getSandboxProcessInfo(pid) != null;
    }

    private boolean checkUidAttr(int uid, int pid) throws IOException {
        try {
            Object attr = Files.getAttribute(Paths.get("/proc/" + pid, new String[0]), "unix:uid", new LinkOption[0]);
            if (attr instanceof Integer) {
                return ((Integer) attr).intValue() == uid;
            }
        } catch (Exception e) {
        }
        return false;
    }

    private ArraySet<Integer> getPids(List<ProcessInfo> procs) {
        try {
            this.sandboxPidWithUid.clear();
            ArraySet<Integer> pids = new ArraySet<>(procs.size());
            for (ProcessInfo info : procs) {
                int pid = info.mPid;
                int uid = info.mUid;
                pids.add(Integer.valueOf(pid));
                if (UserHandle.isIsolated(uid)) {
                    this.sandboxPidWithUid.put(pid, Integer.valueOf(uid));
                }
            }
            return pids;
        } catch (Exception e) {
            VSlog.e(FreezerManager.TAG, "getPids failed!", e);
            return null;
        }
    }

    private int[] getGroupPids(int pid) {
        return Utils.readPids(CgrpUtils.getCgroupProcsPath(this.uid, pid));
    }

    private void traceFreeze() {
        if (Trace.isTagEnabled(64L)) {
            Trace.asyncTraceBegin(64L, "freeze " + this.pkgName + "(" + this.uid + ")", System.identityHashCode(this));
        }
    }

    private void traceThaw() {
        if (Trace.isTagEnabled(64L)) {
            Trace.asyncTraceEnd(64L, "freeze " + this.pkgName + "(" + this.uid + ")", System.identityHashCode(this));
        }
    }
}
