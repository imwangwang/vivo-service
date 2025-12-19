package com.android.server.am;

import android.app.AppGlobals;
import android.app.IVivoProcessObserver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.os.Message;
import android.os.Process;
import android.os.RemoteException;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.util.SparseBooleanArray;
import com.android.internal.os.ProcessCpuTracker;
import com.android.internal.os.anr.AnrLatencyTracker;
import com.android.server.am.ActivityManagerService;
import com.android.server.am.frozen.FrozenUtils;
import com.android.server.location.scenedetect.VivoWeakSigSceneDetector;
import com.android.server.wm.VivoSoftwareLock;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.pem.VivoEventService;
import com.vivo.services.proxy.ProxyConfigs;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.rms.cgrp.CgrpController;
import com.vivo.services.rms.display.SceneManager;
import com.vivo.services.rms.sdk.RmsSceneType;
import com.vivo.services.rms.sp.SpManagerImpl;
import com.vivo.services.security.server.VivoPermissionUtils;
import com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor;
import java.io.StringWriter;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Future;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoProcessListImpl implements IVivoProcessList {
    private static final ArrayList<String> SKIP_START_TYPE;
    static final String TAG = "VivoProcessListImpl";
    private ProcessList mProcessList;
    public static AbsVivoPerfManager mPerfServiceStartHint = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
    public static final int[] OOM_ADJ_OVERRIDE = {0, 100, 200, 300, 501, ProcessList.CACHED_APP_MIN_ADJ};
    public static final int[][] OOM_MINFREE_OVERRIDE = {new int[]{30000, 50000, FrozenUtils.ONE_MIN, SceneManager.INTERACTION_PRIORITY, SceneManager.POWER_PRIORITY, SceneManager.ANIMATION_PRIORITY}, new int[]{VivoWeakSigSceneDetector.AMAP_WEAK_SIG_CHECK_TIME, FrozenUtils.ONE_MIN, SceneManager.INTERACTION_PRIORITY, SceneManager.POWER_PRIORITY, SceneManager.FIX_RATE_PRIORITY, 125000}, new int[]{50000, 65000, SceneManager.APP_REQUEST_PRIORITY, SceneManager.ANIMATION_PRIORITY, 120000, 150000}, new int[]{50000, SceneManager.INTERACTION_PRIORITY, SceneManager.POWER_PRIORITY, 110000, 140000, 175000}, new int[]{FrozenUtils.ONE_MIN, SceneManager.APP_REQUEST_PRIORITY, SceneManager.ANIMATION_PRIORITY, 120000, 150000, 200000}, new int[]{FrozenUtils.ONE_MIN, SceneManager.APP_REQUEST_PRIORITY, SceneManager.ANIMATION_PRIORITY, 120000, 150000, 200000}, new int[]{SceneManager.APP_REQUEST_PRIORITY, SceneManager.ANIMATION_PRIORITY, 120000, 150000, 200000, 250000}};
    private static final long[] OOM_MEMORY_INDEX_MAP = {2048, 3072, 4096, 6144, RmsSceneType.TYPE_RMS_FLOAT_WINDOW, 10240};
    private static HashMap<String, ArrayList<Integer>> sPkgGidsPairs = new HashMap<>();

    static {
        HashMap<String, ArrayList<Integer>> map = sPkgGidsPairs;
        Integer numValueOf = Integer.valueOf(VtsVcdMonitor.VTS_NL_VCODE_VENDOR_CFG_REPORT);
        map.put("com.vivo.abe", new ArrayList<>(Arrays.asList(numValueOf)));
        sPkgGidsPairs.put(ProxyConfigs.CTRL_MODULE_PEM, new ArrayList<>(Arrays.asList(numValueOf)));
        sPkgGidsPairs.put("com.vivo.epm", new ArrayList<>(Arrays.asList(numValueOf)));
        sPkgGidsPairs.put("com.vivo.gamewatch", new ArrayList<>(Arrays.asList(numValueOf)));
        sPkgGidsPairs.put("com.vivo.sps", new ArrayList<>(Arrays.asList(numValueOf)));
        SKIP_START_TYPE = new ArrayList<>();
        SKIP_START_TYPE.add("service");
        SKIP_START_TYPE.add("broadcast");
        SKIP_START_TYPE.add("content provider");
    }

    public VivoProcessListImpl(ProcessList processList) {
        if (processList == null) {
            VSlog.i(TAG, "container is " + processList);
        }
        this.mProcessList = processList;
    }

    /* JADX WARN: Code restructure failed: missing block: B:108:0x029c, code lost:
    
        r11 = r19;
     */
    /* JADX WARN: Code restructure failed: missing block: B:49:0x00d5, code lost:
    
        if (com.android.server.am.ActivityManagerDebugConfig.DEBUG_PROCESS_OBSERVERS == false) goto L54;
     */
    /* JADX WARN: Code restructure failed: missing block: B:50:0x00d7, code lost:
    
        vivo.util.VSlog.i(com.android.server.am.ProcessList.TAG_PROCESS_OBSERVERS, "VIVO ACTIVITIES CHANGED pid=" + r13.pid + r11 + r13.uid + r12 + r13.foregroundActivities);
     */
    /* JADX WARN: Code restructure failed: missing block: B:53:0x0105, code lost:
    
        r20 = r9;
        r11 = r19;
     */
    /* JADX WARN: Code restructure failed: missing block: B:55:0x0116, code lost:
    
        r20 = r9;
     */
    /* JADX WARN: Code restructure failed: missing block: B:59:0x011e, code lost:
    
        r7 = r11;
        r4 = r12;
        r6 = r13;
        r9 = r15;
     */
    /* JADX WARN: Code restructure failed: missing block: B:60:0x012d, code lost:
    
        r5.onForegroundActivitiesChanged(r13.pid, r13.uid, r13.foregroundActivities, r13.packageName, r13.processName, r17);
     */
    /* JADX WARN: Code restructure failed: missing block: B:62:0x0133, code lost:
    
        r11 = r19;
     */
    /* JADX WARN: Code restructure failed: missing block: B:64:0x013e, code lost:
    
        r11 = r19;
     */
    /* JADX WARN: Unreachable blocks removed: 2, instructions: 5 */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void dispatchProcessesChanged(int r23, com.android.server.am.ActivityManagerService.ProcessChangeItem[] r24) {
        /*
            Method dump skipped, instructions count: 753
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.VivoProcessListImpl.dispatchProcessesChanged(int, com.android.server.am.ActivityManagerService$ProcessChangeItem[]):void");
    }

    public void dispatchProcessDied(int pid, int uid, String packageName, String processName) {
        int i = this.mProcessList.mVivoProcessObservers.beginBroadcast();
        while (i > 0) {
            i--;
            IVivoProcessObserver observer = this.mProcessList.mVivoProcessObservers.getBroadcastItem(i);
            ActivityManagerService.VivoProcessArgs vargs = (ActivityManagerService.VivoProcessArgs) this.mProcessList.mVivoProcessObservers.getBroadcastCookie(i);
            int type = vargs.type;
            String[] pkgs = vargs.pkgs;
            if (observer != null && (type & 4) != 0) {
                if (pkgs != null) {
                    try {
                        if (pkgs.length > 0) {
                            int k = 0;
                            while (true) {
                                if (k < pkgs.length) {
                                    if (packageName == null || !packageName.equals(pkgs[k])) {
                                        k++;
                                    } else {
                                        observer.onProcessDied(pid, uid, packageName, processName);
                                        break;
                                    }
                                } else {
                                    break;
                                }
                            }
                        }
                    } catch (RemoteException e) {
                    }
                }
                observer.onProcessDied(pid, uid, packageName, processName);
            }
        }
        this.mProcessList.mVivoProcessObservers.finishBroadcast();
    }

    public void dispatchProcessCreated(int pid, int uid, String packageName, String processName) {
        int i = this.mProcessList.mVivoProcessObservers.beginBroadcast();
        while (i > 0) {
            i--;
            IVivoProcessObserver observer = this.mProcessList.mVivoProcessObservers.getBroadcastItem(i);
            ActivityManagerService.VivoProcessArgs vargs = (ActivityManagerService.VivoProcessArgs) this.mProcessList.mVivoProcessObservers.getBroadcastCookie(i);
            int type = vargs.type;
            String[] pkgs = vargs.pkgs;
            if (observer != null && (type & 8) != 0) {
                if (pkgs != null) {
                    try {
                        if (pkgs.length > 0) {
                            int k = 0;
                            while (true) {
                                if (k < pkgs.length) {
                                    if (packageName == null || !packageName.equals(pkgs[k])) {
                                        k++;
                                    } else {
                                        observer.onProcessCreated(pid, uid, packageName, processName);
                                        break;
                                    }
                                } else {
                                    break;
                                }
                            }
                        }
                    } catch (RemoteException e) {
                    }
                }
                observer.onProcessCreated(pid, uid, packageName, processName);
            }
        }
        this.mProcessList.mVivoProcessObservers.finishBroadcast();
    }

    void checkTime(long startTime, String where, IVivoProcessObserver vpob, ActivityManagerService.VivoProcessArgs vargs) {
        long now = SystemClock.uptimeMillis();
        if (now - startTime > 200) {
            VSlog.w(TAG, "Slow operation: " + (now - startTime) + "ms so far, now at " + where + VivoWmsFoldUiUtil.COLON_SEPARATOR + vpob.asBinder() + ",pid:" + vargs.pid + ",uid:" + vargs.uid);
        }
    }

    public void logSameProcessCallbacks(IVivoProcessObserver observer, final ActivityManagerService.VivoProcessArgs vargs) {
        this.mProcessList.mService.mUiHandler.post(new Runnable() { // from class: com.android.server.am.VivoProcessListImpl.1
            @Override // java.lang.Runnable
            public void run() {
                try {
                    int totalCount = VivoProcessListImpl.this.mProcessList.mVivoProcessObservers.getRegisteredCallbackCount();
                    int count = 0;
                    if (totalCount >= 200 && vargs != null && vargs.pid != ActivityManagerService.MY_PID) {
                        int j = VivoProcessListImpl.this.mProcessList.mVivoProcessObservers.beginBroadcast();
                        while (j > 0) {
                            j--;
                            ActivityManagerService.VivoProcessArgs jvargs = (ActivityManagerService.VivoProcessArgs) VivoProcessListImpl.this.mProcessList.mVivoProcessObservers.getBroadcastCookie(j);
                            if (jvargs != null && jvargs.pid == vargs.pid) {
                                count++;
                            }
                        }
                        VivoProcessListImpl.this.mProcessList.mVivoProcessObservers.finishBroadcast();
                        if (count > 1) {
                            VSlog.i(VivoProcessListImpl.TAG, "**** too many:" + count + " mVivoProcessObservers registered from:" + vargs.pid + ",uid:" + vargs.uid);
                        }
                    }
                } catch (Exception e) {
                }
            }
        });
    }

    public void overrideRmsLmkParams(long memoryInMb, int reserve) {
        updateOomLevels(OOM_MINFREE_OVERRIDE[myMinFreeIndex(memoryInMb)], OOM_ADJ_OVERRIDE);
        SystemProperties.set("sys.sysctl.extra_free_kbytes", Integer.toString(reserve));
    }

    public void updateOomLevels(int[] minFrees, int[] oomAdjs) {
        if (minFrees == null || oomAdjs == null || minFrees.length != oomAdjs.length || minFrees.length <= 0) {
            VSlog.e("rms", "failed to updateOomLevels! fress:" + minFrees + " adjs:" + oomAdjs);
            return;
        }
        ByteBuffer buf = ByteBuffer.allocate(((oomAdjs.length * 2) + 1) * 4);
        buf.putInt(0);
        for (int i = 0; i < oomAdjs.length; i++) {
            buf.putInt(minFrees[i]);
            buf.putInt(oomAdjs[i]);
        }
        boolean ret = this.mProcessList.writeLmkdByRms(buf);
        if (!ret) {
            VSlog.e("rms", "failed to updateOomLevels!");
        }
    }

    public void restoreOomLevels(long memroyInMb) {
        updateOomLevels(OOM_MINFREE_OVERRIDE[myMinFreeIndex(memroyInMb)], OOM_ADJ_OVERRIDE);
    }

    public static int myMinFreeIndex(long memoryInMb) {
        int size = OOM_MEMORY_INDEX_MAP.length;
        for (int i = 0; i < size; i++) {
            if (memoryInMb < OOM_MEMORY_INDEX_MAP[i]) {
                return i;
            }
        }
        return size;
    }

    public int[] appendGids(ProcessRecord app, int[] gids) {
        ArrayList<Integer> toAppend;
        if (app != null && app.info != null && (toAppend = sPkgGidsPairs.get(app.info.packageName)) != null && toAppend.size() > 0) {
            int toAppendSize = toAppend.size();
            int oldSize = gids == null ? 0 : gids.length;
            int[] newGids = new int[oldSize + toAppendSize];
            if (oldSize > 0) {
                System.arraycopy(gids, 0, newGids, 0, oldSize);
            }
            for (int i = 0; i < toAppendSize; i++) {
                newGids[oldSize + i] = toAppend.get(i).intValue();
            }
            return newGids;
        }
        return gids;
    }

    public void startPersistentAppsForSps(int matchFlags) {
        if (!this.mProcessList.mService.mSpsReady) {
            this.mProcessList.mService.mSpsReady = true;
            return;
        }
        try {
            List<ApplicationInfo> apps = AppGlobals.getPackageManager().getPersistentApplications(matchFlags | 1024).getList();
            VSlog.i(TAG, "startPersistentAppsForSps apps:" + apps);
            for (final ApplicationInfo appInfo : apps) {
                if (!VivoPermissionUtils.OS_PKG.equals(appInfo.packageName) && !"com.vivo.sps".equals(appInfo.packageName) && "com.vivo.sps".equals(appInfo.spsProcessName) && SpManagerImpl.getInstance().canStartOnSuperProcess(appInfo.packageName, appInfo.uid)) {
                    VSlog.i(TAG, "startPersistentAppsForSps add PERSISTENT_SERVICE for:" + appInfo);
                    this.mProcessList.mService.mHandler.post(new Runnable() { // from class: com.android.server.am.VivoProcessListImpl.2
                        @Override // java.lang.Runnable
                        public void run() {
                            Intent intent = new Intent();
                            intent.setAction("com.sp.sdk.PERSISTENT_SERVICE");
                            intent.setPackage(appInfo.packageName);
                            try {
                                VivoProcessListImpl.this.mProcessList.mService.mContext.startService(intent);
                            } catch (Exception e) {
                                VSlog.w(VivoProcessListImpl.TAG, "start sps exp intent:" + intent, e);
                            }
                        }
                    });
                }
            }
        } catch (Exception ex) {
            VSlog.w(TAG, "start sps exp:", ex);
        }
    }

    public void handleActivityControllerTimeout() {
        int controllerPid = VivoSoftwareLock.getControllerPid();
        int controllerUid = VivoSoftwareLock.getControllerUid();
        VSlog.i(TAG, "ControllerPid: " + controllerPid + " ControllerUid:" + controllerUid);
        if (controllerPid <= 0) {
            return;
        }
        VSlog.i(TAG, "kill controller because of timeout : " + controllerPid);
        if (!VivoAmsUtils.ensureCorrectProcess(controllerPid, controllerUid)) {
            return;
        }
        ArrayList<Integer> pids = new ArrayList<>();
        pids.add(Integer.valueOf(controllerPid));
        StackTracesDumpHelper.dumpStackTraces(pids, (ProcessCpuTracker) null, (SparseBooleanArray) null, (Future) null, (StringWriter) null, (Executor) null, (AnrLatencyTracker) null);
        Process.killProcess(controllerPid);
        VivoSoftwareLock.restoreControllerValue();
    }

    public void handleVivoActivityControllerTimeout() {
        int vivoControllerPid = VivoSoftwareLock.getVivoControllerPid();
        int vivoControllerUid = VivoSoftwareLock.getVivoControllerUid();
        VSlog.i(TAG, "VivoControllerPid: " + vivoControllerPid + " VivoControllerUid:" + vivoControllerUid);
        if (vivoControllerPid <= 0) {
            return;
        }
        VSlog.i(TAG, "kill vivo controller because of timeout : " + vivoControllerPid);
        if (!VivoAmsUtils.ensureCorrectProcess(vivoControllerPid, vivoControllerUid)) {
            return;
        }
        ArrayList<Integer> pids = new ArrayList<>();
        pids.add(Integer.valueOf(vivoControllerPid));
        StackTracesDumpHelper.dumpStackTraces(pids, (ProcessCpuTracker) null, (SparseBooleanArray) null, (Future) null, (StringWriter) null, (Executor) null, (AnrLatencyTracker) null);
        Process.killProcess(vivoControllerPid);
        VivoSoftwareLock.restoreVivoControllerValue();
    }

    public void handleAmsDumpTimeout(Message msg) {
        int pid = msg.arg1;
        int uid = msg.arg2;
        if (!VivoAmsUtils.ensureCorrectProcess(pid, uid)) {
            return;
        }
        Process.killProcess(pid);
        VSlog.i(TAG, "AMS kill pid:" + pid + " ,uid:" + uid + " ,reason: do dump take too long time.");
    }

    public boolean shouldSkipStartPlsyStore(String packageName, HostingRecord hostingRecord) {
        boolean hasCnFeature = this.mProcessList.mService.mContext.getPackageManager().hasSystemFeature("cn.google.services");
        return hasCnFeature && AmsConfigManager.getInstance().getCngcoreBlackAppList().contains(packageName) && this.mProcessList.mService.mContext.getPackageManager().getCnGmsAppsEnabledSetting() != 1 && hostingRecord != null && SKIP_START_TYPE.contains(hostingRecord.getType());
    }

    public boolean shouldBlockFrequentlyCrashApp(String packageName, HostingRecord hostingRecord, String processName) {
        AppCrashRescueUtil util = AppCrashRescueUtil.getInstance();
        return util != null && util.shouldBlockProcessStartUp(packageName, processName, true) && hostingRecord != null && SKIP_START_TYPE.contains(hostingRecord.getType());
    }

    public void startProcessBoost(ProcessRecord app, HostingRecord hostingRecord, Process.ProcessStartResult startResult) {
        if (mPerfServiceStartHint != null) {
            if (hostingRecord.getType() != null && ((hostingRecord.getType().equals("next-activity") || hostingRecord.getType().equals("next-top-activity")) && startResult != null)) {
                mPerfServiceStartHint.perfHintAsync(4225, app.processName, startResult.pid, 101);
            }
            if (startResult != null) {
                CgrpController.getInstance().onAttachedApplication(startResult.pid, app.processName, app.info);
            }
            if (startResult != null && app.info != null) {
                VivoEventService.getInstance(this.mProcessList.mService.mContext).notifyProcessStart(startResult.pid, app.info.uid, app.processName, app.info.packageName, app.info.getBaseCodePath(), app.getRequiredAbi());
            }
        }
    }
}
