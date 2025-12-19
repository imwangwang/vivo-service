package com.android.server.am.frozen.policy;

import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.os.SystemProperties;
import android.os.Trace;
import android.os.UserHandle;
import android.util.SparseArray;
import com.android.server.IVivoWorkingState;
import com.android.server.ServiceThread;
import com.android.server.am.FreezeStateHelperImpl;
import com.android.server.am.VivoBroadcastQueueModernImpl;
import com.android.server.am.frozen.FrozenConfig;
import com.android.server.am.frozen.state.SystemState;
import com.android.server.am.frozen.state.WorkingStateManager;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.services.freezer.FreezeRecord;
import com.vivo.services.freezer.FreezeStateListener;
import com.vivo.services.freezer.FreezerHandle;
import com.vivo.services.proxy.ProxyConfigs;
import com.vivo.services.proxy.transact.TransactProxyManager;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.rms.PreloadedAppRecordMgr;
import com.vivo.services.rms.ProcessInfo;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class SceneFreezer implements WorkingStateManager.StateChangeListener, IVivoWorkingState, FreezeStateListener {
    private static final long CAMERA_SCENE_MAX_TIME = 10000;
    private static final long FREEZE_GAP = 500;
    private static final int FROZEN_STATE_MASK = 147775;
    private static final long LEAST_FREEZE_TIME = 1000;
    public static final String REASON_APP_START_DELAY_IDLE = "delay from idle timeout";
    public static final String REASON_APP_START_IDLE = "activity idle";
    public static final String SCENE_APP_START = "AppStartScene";
    public static final String SCENE_CAMERA = "CameraScene";
    public static final String TAG = "SceneFreezer";
    private final FreezeStateHelperImpl mFreezeStateHelper;
    private final FreezerHandle mFreezerHandle;
    private final H mHandler;
    private boolean mHasDelay;
    private final WorkingStateManager mWms;
    private static final long FREEZE_TIMEOUT_MAX = SystemProperties.getInt("persist.qf.timeout.max", 5000);
    private static final boolean PROXY_ASYNC = SystemProperties.getBoolean("persist.qf.proxy_async", true);
    private static final boolean IS_OVERSEAS = "yes".equals(SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL));
    private static final int MY_PID = Process.myPid();
    private final HashMap<String, FrozenRecord> mFrozenRecords = new HashMap<>();
    private final HashMap<String, FrozenAppRecord> mApps = new HashMap<>();
    private final SparseArray<ProcessInfo> mProcs = new SparseArray<>(128);
    private String mExemptedPkgName = null;
    private int mExemptedUid = -1;
    private int mFrozenDex2OatPid = -1;
    private String mActiveScene = null;
    private long mLastThawTimeMillis = 0;
    private long mLastFreezeTimeMillis = 0;
    private long mNowTime = 0;

    protected SceneFreezer() {
        ServiceThread thread = new ServiceThread("SceneFreezer", -2, false);
        thread.start();
        this.mHandler = new H(thread.getLooper());
        this.mFreezerHandle = new FreezerHandle.Builder(FreezerHandle.Owner.SCENE).setListener(this).freezeOnServiceExecuting(true).freezeOnBroadcastReceiving(true).build();
        this.mWms = WorkingStateManager.getInstance();
        this.mWms.registerListener(this);
        this.mFreezeStateHelper = FreezeStateHelperImpl.getInstance();
    }

    private static final class Instance {
        private static final SceneFreezer INSTANCE = new SceneFreezer();

        private Instance() {
        }
    }

    public static SceneFreezer getInstance() {
        return Instance.INSTANCE;
    }

    public boolean onInit() {
        return true;
    }

    public void addProcess(ProcessInfo proc) {
        if (!inSystemAppFrozenWhiteList(proc)) {
            return;
        }
        this.mHandler.sendMessage(this.mHandler.obtainMessage(101, proc));
    }

    private static boolean inSystemAppFrozenWhiteList(ProcessInfo proc) {
        if (IS_OVERSEAS || UserHandle.isIsolated(proc.mUid)) {
            return false;
        }
        FrozenConfig.getInstance();
        return FrozenConfig.isInSystemAppCanFreeze(proc.mPkgName);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleAddProcess(ProcessInfo pi) {
        if (pi.mPid == 0) {
            return;
        }
        synchronized (this.mProcs) {
            this.mProcs.put(pi.mPid, pi);
        }
        if (SystemState.DEBUG) {
            VSlog.d("SceneFreezer", "addAppLocked: procName=" + pi.mProcName);
        }
        synchronized (this.mApps) {
            String key = createKey(pi.mUid, pi.mPkgName);
            FrozenAppRecord appRecord = this.mApps.get(key);
            if (appRecord == null) {
                appRecord = new FrozenAppRecord(pi.mPkgName, pi.mUid, FrozenQuicker.getLooper());
                appRecord.isSystemApp = pi.isSystemApp();
                this.mApps.put(key, appRecord);
            }
            appRecord.addProc(pi);
        }
    }

    public void removeProcess(ProcessInfo proc) {
        if (!inSystemAppFrozenWhiteList(proc)) {
            return;
        }
        synchronized (this.mProcs) {
            this.mProcs.remove(proc.mPid);
        }
        this.mHandler.sendMessage(this.mHandler.obtainMessage(102, proc));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleRemoveApp(ProcessInfo pi) {
        synchronized (this.mApps) {
            String key = createKey(pi.mUid, pi.mPkgName);
            FrozenAppRecord appRecord = this.mApps.get(key);
            if (appRecord != null) {
                appRecord.removeProc(pi);
                if (appRecord.isEmpty()) {
                    this.mApps.remove(key);
                }
            }
        }
    }

    public void setExemptedApp(String pkgName, int uid) {
        this.mExemptedPkgName = pkgName;
        this.mExemptedUid = uid;
    }

    private boolean isExemptedApp(String pkgName, int uid) {
        return pkgName != null && pkgName.equals(this.mExemptedPkgName) && uid != -1 && uid == this.mExemptedUid;
    }

    private boolean maybeCtsPackage(String pkgName) {
        return FrozenConfig.getInstance().isCtsPackage(pkgName);
    }

    private boolean isRmsPreload(String pkgName, int uid) {
        return PreloadedAppRecordMgr.getInstance().isRmsPreload(pkgName, uid);
    }

    public void requestFreeze(String sceneName, String reason, long timeout) {
        FrozenConfig.getInstance();
        if (FrozenConfig.isInSystemAppUnSceneFreezer(this.mExemptedPkgName)) {
            if (SystemState.DEBUG) {
                VSlog.d("SceneFreezer", this.mExemptedPkgName + " not allow requeset scene Freezer !!! ");
            }
        } else {
            FreezeRequest fr = new FreezeRequest(sceneName, reason, timeout);
            this.mHandler.obtainMessage(1, 0, 0, fr).sendToTarget();
        }
    }

    public void requestThaw(String sceneName, String reason) {
        if (this.mActiveScene == null) {
            if (SystemState.DEBUG) {
                VSlog.d("SceneFreezer", this.mExemptedPkgName + " not requestThaw");
                return;
            }
            return;
        }
        FreezeRequest fr = new FreezeRequest(sceneName, reason, 0L);
        if (SCENE_APP_START.equals(sceneName) && BenchMarkMode.getInstance().isInBenchmarkMode()) {
            long delayTime = (this.mLastFreezeTimeMillis + 10000) - System.currentTimeMillis();
            if (delayTime > 0) {
                VSlog.d("SceneFreezer", " BenchmarkMode delay 10s to thaw ");
                this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(2, 0, 0, fr), delayTime);
                return;
            }
        }
        long delayTime2 = getThawTime(this.mExemptedPkgName, sceneName, reason);
        this.mHandler.removeMessages(2);
        this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(2, 0, 0, fr), delayTime2);
    }

    private long nowTime() {
        this.mNowTime = System.currentTimeMillis();
        return this.mNowTime;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleFreeze(FreezeRequest request) {
        long timeOut;
        Iterator<FrozenAppRecord> it;
        ArrayList<FrozenAppRecord> canFreezeThirdApps;
        if (request != null) {
            if (this.mActiveScene == null || SCENE_CAMERA.equals(request.sceneName)) {
                if (this.mLastThawTimeMillis + 500 <= System.currentTimeMillis() || this.mHasDelay) {
                    this.mActiveScene = request.sceneName;
                    if (!this.mHasDelay) {
                        this.mLastFreezeTimeMillis = System.currentTimeMillis();
                    }
                    if (SystemState.DEBUG) {
                        VSlog.d("SceneFreezer", "requestFreeze: reason=" + request.reason + ", sceneName=" + request.sceneName);
                    }
                    ArrayList<FrozenAppRecord> thirdApps = FrozenQuicker.getInstance().getAppList();
                    ArrayList<FrozenAppRecord> systemApps = new ArrayList<>();
                    synchronized (this.mApps) {
                        systemApps.addAll(this.mApps.values());
                    }
                    ArrayList<FrozenAppRecord> canFreezeThirdApps2 = new ArrayList<>();
                    Iterator<FrozenAppRecord> it2 = thirdApps.iterator();
                    while (it2.hasNext()) {
                        FrozenAppRecord app = it2.next();
                        if (isAllowThirdAppFreeze(app)) {
                            canFreezeThirdApps2.add(app);
                        }
                    }
                    ArrayList<FrozenAppRecord> canFreezeSystemApps = new ArrayList<>();
                    Iterator<FrozenAppRecord> it3 = systemApps.iterator();
                    while (it3.hasNext()) {
                        FrozenAppRecord app2 = it3.next();
                        if (!isExemptedApp(app2.pkgName, app2.uid) && !this.mFreezerHandle.isPackageFrozen(app2.uid, app2.pkgName)) {
                            if (app2.isFrozenByAOSP()) {
                                if (SystemState.DEBUG) {
                                    VSlog.d("SceneFreezer", "deal requestFreeze: isFrozenByAOSP = " + request.reason + ", sceneName=" + request.sceneName + " app.uid = " + app2.uid + " app.pkgName = " + app2.pkgName);
                                }
                            } else if (app2.isAllowSceneFrozen() && app2.mWorkingState == 0) {
                                canFreezeSystemApps.add(app2);
                            }
                        }
                    }
                    long now = nowTime();
                    int i = 0;
                    if (!isNeedSetFreezeDuration()) {
                        timeOut = -1;
                    } else {
                        long timeOut2 = request.timeout + 1000;
                        if (SystemState.DEBUG) {
                            VSlog.e("SceneFreezer", String.format("######handleFreeze setTimeout: %d", Long.valueOf(timeOut2)));
                        }
                        timeOut = timeOut2;
                    }
                    Iterator<FrozenAppRecord> it4 = canFreezeThirdApps2.iterator();
                    while (it4.hasNext()) {
                        FrozenAppRecord app3 = it4.next();
                        if (app3.frozen) {
                            canFreezeThirdApps = canFreezeThirdApps2;
                        } else {
                            int i2 = i + 1;
                            if (SystemState.DEBUG) {
                                VSlog.e("SceneFreezer", String.format("######handleFreeze (%d) pkgName=%s freeze reason: %s", Integer.valueOf(i2), app3.pkgName, request.reason));
                            }
                            this.mFreezerHandle.freeze(app3.uid, app3.pkgName, timeOut);
                            canFreezeThirdApps = canFreezeThirdApps2;
                            recordFreeze(app3.uid, app3.pkgName, request, now);
                            proxyEvents(app3.uid, app3.pkgName);
                            i = i2;
                        }
                        canFreezeThirdApps2 = canFreezeThirdApps;
                    }
                    Iterator<FrozenAppRecord> it5 = canFreezeSystemApps.iterator();
                    while (it5.hasNext()) {
                        FrozenAppRecord app4 = it5.next();
                        if (app4.frozen) {
                            it = it5;
                        } else {
                            int i3 = i + 1;
                            if (SystemState.DEBUG) {
                                VSlog.e("SceneFreezer", String.format("######handleFreeze (%d) pkgName=%s freeze reason: %s", Integer.valueOf(i3), app4.pkgName, request.reason));
                            }
                            this.mFreezerHandle.freeze(app4.uid, app4.pkgName, timeOut);
                            it = it5;
                            recordFreeze(app4.uid, app4.pkgName, request, now);
                            proxyEvents(app4.uid, app4.pkgName);
                            i = i3;
                        }
                        it5 = it;
                    }
                    if (SCENE_APP_START.equals(request.sceneName) || SCENE_CAMERA.equals(request.sceneName)) {
                        freezeDex2oat();
                    }
                    this.mHandler.removeMessages(3);
                    if (this.mHasDelay) {
                        this.mHandler.removeMessages(2);
                    }
                    long freezeTimeOut = getFreezeTimeout(request.sceneName);
                    this.mHandler.sendEmptyMessageDelayed(3, freezeTimeOut);
                    return;
                }
                if (SCENE_CAMERA.equals(request.sceneName)) {
                    long delayTime = (this.mLastThawTimeMillis + 500) - System.currentTimeMillis();
                    this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(1, 0, 0, request), delayTime);
                    if (SystemState.DEBUG) {
                        VSlog.d("SceneFreezer", "delay to requestFreeze: reason=" + request.reason + ", sceneName=" + request.sceneName);
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleThaw(FreezeRequest request) {
        if (request == null || this.mActiveScene == null || !this.mActiveScene.equals(request.sceneName)) {
            return;
        }
        if (SCENE_APP_START.equals(request.sceneName) && this.mLastFreezeTimeMillis + 1000 > nowTime()) {
            if (SystemState.DEBUG) {
                VSlog.e("SceneFreezer", "delay to thaw, requestThaw: reason=" + request.reason + ", sceneName=" + request.sceneName);
            }
            this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(2, 0, 0, request), (this.mLastFreezeTimeMillis + 1000) - this.mNowTime);
            return;
        }
        this.mActiveScene = null;
        this.mLastThawTimeMillis = System.currentTimeMillis();
        this.mHandler.removeMessages(3);
        if (SystemState.DEBUG) {
            VSlog.e("SceneFreezer", "requestThaw: reason=" + request.reason + ", sceneName=" + request.sceneName);
        }
        ArrayList<FrozenRecord> apps = new ArrayList<>();
        synchronized (this.mFrozenRecords) {
            apps.addAll(this.mFrozenRecords.values());
        }
        int i = 0;
        Iterator<FrozenRecord> it = apps.iterator();
        while (it.hasNext()) {
            FrozenRecord app = it.next();
            i++;
            if (SystemState.DEBUG) {
                VSlog.e("SceneFreezer", String.format("######handleThaw (%d - %d) pkgName=%s thaw reason: %s", Integer.valueOf(i), Integer.valueOf(apps.size()), app.pkg, request.reason));
            }
            this.mFreezerHandle.thaw(app.uid, app.pkg, request.reason);
            cancelProxyEvents(app.uid, app.pkg);
            removeRecord(app.uid, app.pkg);
        }
        unfreezeDex2oat();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleFreezeTimeoutAll() {
        if (BenchMarkMode.getInstance().isInBenchmarkMode()) {
            return;
        }
        this.mActiveScene = null;
        this.mLastThawTimeMillis = System.currentTimeMillis();
        ArrayList<FrozenRecord> apps = new ArrayList<>();
        synchronized (this.mFrozenRecords) {
            apps.addAll(this.mFrozenRecords.values());
        }
        Iterator<FrozenRecord> it = apps.iterator();
        while (it.hasNext()) {
            FrozenRecord app = it.next();
            if (SystemState.DEBUG) {
                VSlog.e("SceneFreezer", "######freeze timeout to thaw: =" + app.pkg);
            }
            this.mFreezerHandle.thaw(app.uid, app.pkg);
            cancelProxyEvents(app.uid, app.pkg);
            removeRecord(app.uid, app.pkg);
        }
        unfreezeDex2oat();
    }

    private void setFrozenStatus(int uid, String pkg, boolean frozen, int flags) {
        synchronized (this.mApps) {
            FrozenAppRecord appRecord = this.mApps.get(createKey(uid, pkg));
            if (appRecord != null) {
                appRecord.frozen = frozen;
                if (SystemState.DEBUG) {
                    VSlog.d("SceneFreezer", pkg + " flags = " + flags);
                }
                appRecord.callerFlag = flags;
            }
        }
    }

    public ArrayList<FrozenAppRecord> getSystemApp() {
        ArrayList<FrozenAppRecord> systemApps = new ArrayList<>();
        synchronized (this.mApps) {
            systemApps.addAll(this.mApps.values());
        }
        return systemApps;
    }

    @Override // com.android.server.am.frozen.state.WorkingStateManager.StateChangeListener
    public void onStateChanged(int model, int state, int uid) {
        if ((FROZEN_STATE_MASK & model) == 0 || uid < 10000) {
            return;
        }
        synchronized (this.mApps) {
            int count = 0;
            for (Map.Entry<String, FrozenAppRecord> map : this.mApps.entrySet()) {
                FrozenAppRecord value = map.getValue();
                if (value.uid == uid) {
                    value.setWorkingState(state == 1 ? model : 0, model);
                    count++;
                    VSlog.d("SceneFreezer", "onStateChanged 3: uid " + uid + " model:" + FrozenAppRecord.STATES_NAMES.get(model) + " state:" + FrozenAppRecord.ONOFF_NAMES.get(state) + " count= " + count + " app:" + value.pkgName);
                }
            }
        }
    }

    public void dumpSceneFrozenInformation(PrintWriter pw, String[] args, int opti) {
        pw.println("-----scene-freezer inforamtion------");
        pw.println("scene-freezer support: " + SystemState.mSceneFreezerSupport + " support freeze system app: " + SystemState.mFreezeSystemSupport);
        FrozenConfig.getInstance();
        ArrayList<String> pkgList = FrozenConfig.getFreezeSystemAppList();
        pw.println("freeze system app List: " + pkgList.toString());
        synchronized (this.mApps) {
            StringBuilder builderaAllow = new StringBuilder(1024);
            StringBuilder builderNotAllow = new StringBuilder(1024);
            StringBuilder builderFrozen = new StringBuilder(1024);
            int allowSize = 0;
            int notAllowSize = 0;
            int frozenSize = 0;
            for (Map.Entry<String, FrozenAppRecord> map : this.mApps.entrySet()) {
                FrozenAppRecord pkgInfo = map.getValue();
                if (pkgInfo.frozen) {
                    frozenSize++;
                    builderFrozen.append("#frozen ").append(frozenSize).append(" ");
                    builderFrozen.append(pkgInfo.toString());
                } else if (pkgInfo.isAllowFrozen()) {
                    allowSize++;
                    builderaAllow.append("#allow ").append(allowSize).append(" ");
                    builderaAllow.append(pkgInfo.toString());
                } else {
                    notAllowSize++;
                    builderNotAllow.append("#unallow ").append(notAllowSize).append(" ");
                    builderNotAllow.append(pkgInfo.toString());
                }
            }
            pw.println("#frozen -- size " + frozenSize);
            pw.println(builderFrozen.toString());
            pw.println("------------------------------------------\n");
            pw.println("#allow -- size " + allowSize);
            pw.println(builderaAllow.toString());
            pw.println("------------------------------------------\n");
            pw.println("#unallow -- size " + notAllowSize);
            pw.println(builderNotAllow.toString());
        }
    }

    @Override // com.android.server.am.frozen.state.WorkingStateManager.StateChangeListener
    public void onStateChanged(int model, int state, int uid, int pid) {
        ProcessInfo proc;
        if ((model != 16384 && ((FROZEN_STATE_MASK & model) == 0 || uid < 10000)) || pid <= 0) {
            return;
        }
        synchronized (this.mProcs) {
            proc = this.mProcs.get(pid);
        }
        if (proc == null) {
            return;
        }
        synchronized (this.mApps) {
            FrozenAppRecord appRecord = this.mApps.get(createKey(uid, proc.mPkgName));
            if (appRecord == null) {
                return;
            }
            if (SystemState.DEBUG) {
                VSlog.d("SceneFreezer", "onStateChanged : uid " + uid + " model:" + FrozenAppRecord.STATES_NAMES.get(model) + " state: " + FrozenAppRecord.ONOFF_NAMES.get(state) + " pid:" + pid + " proc:" + proc.mProcName);
            }
            appRecord.setWorkingState(state == 1 ? model : 0, model);
        }
    }

    @Override // com.android.server.am.frozen.state.WorkingStateManager.StateChangeListener
    public void onStateChanged(int model, int state, int uid, String pkgName) {
        if ((FROZEN_STATE_MASK & model) == 0 || uid < 10000) {
            return;
        }
        if (SystemState.DEBUG) {
            VSlog.d("SceneFreezer", "onStateChanged  : pkgName " + pkgName + " uid:" + uid + " model:" + FrozenAppRecord.STATES_NAMES.get(model) + " state:" + FrozenAppRecord.ONOFF_NAMES.get(state));
        }
        synchronized (this.mApps) {
            FrozenAppRecord appRecord = this.mApps.get(createKey(uid, pkgName));
            if (appRecord == null) {
                return;
            }
            if (model == 131072 && state == 1) {
                this.mHandler.removeMessages(4, appRecord);
                this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(4, appRecord), 10000L);
                VSlog.d("SceneFreezer", pkgName + ": will cancel request audio focus after 10s");
            }
            appRecord.setWorkingState(state == 1 ? model : 0, model);
        }
    }

    @Override // com.vivo.services.freezer.FreezeStateListener
    public void onFreezeStateChanged(FreezeRecord record) {
        this.mHandler.removeMessages(5, record);
        this.mHandler.sendMessage(this.mHandler.obtainMessage(5, record));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyFreezeStateChanged(FreezeRecord record) {
        setFrozenStatus(record.uid, record.pkgName, record.isFrozen, record.frozenFlag);
        if (record.isFrozen) {
            if ((record.curOwnerFlag & 64) != 0) {
                this.mFreezeStateHelper.skipBroadcastForFrozenPackage(record.pkgName, record.uid);
            }
        } else {
            FrozenRecord fr = getFreezeRecord(record.uid, record.pkgName);
            if (fr != null) {
                cancelProxyEvents(record.uid, record.pkgName);
            }
        }
    }

    public void freezeDex2oat() {
        int uid;
        int pid = SystemProperties.getInt("sys.vivo.dex2oat.pid", 0);
        if (pid <= 0 || pid == MY_PID || (uid = Process.getUidForPid(pid)) <= 0) {
            return;
        }
        this.mFrozenDex2OatPid = pid;
        try {
            Process.setProcessFrozen(pid, uid, true);
        } catch (Exception e) {
            VSlog.e("SceneFreezer", "freezeDex2oat: failed, pid=" + pid + ", uid=" + uid);
        }
        VSlog.d("SceneFreezer", "freezeDex2oat: pid=" + pid + ", uid=" + uid);
    }

    public void unfreezeDex2oat() {
        int pid = SystemProperties.getInt("sys.vivo.dex2oat.pid", 0);
        if (pid > 0 && pid == this.mFrozenDex2OatPid) {
            int uid = Process.getUidForPid(pid);
            try {
                Process.setProcessFrozen(pid, uid, false);
            } catch (Exception e) {
                VSlog.e("SceneFreezer", "unfreezeDex2oat: failed, pid=" + pid + ", uid=" + uid);
            }
            VSlog.d("SceneFreezer", "unfreezeDex2oat: pid=" + pid + ", uid=" + uid);
        }
        this.mFrozenDex2OatPid = -1;
    }

    public boolean isCurrentInputMethod(String pkgName) {
        return SystemState.getInstance().isCurrentInputMethod(pkgName);
    }

    public boolean isWallpaperService(String pkgName) {
        return SystemState.getInstance().isWallpaperService(pkgName);
    }

    public boolean isVpnPackage(String pkgName) {
        return SystemState.getInstance().isVpnPackage(pkgName);
    }

    private void recordFreeze(int uid, String pkgName, FreezeRequest request, long now) {
        synchronized (this.mFrozenRecords) {
            FrozenRecord record = new FrozenRecord(uid, pkgName, request.sceneName, request.reason, now);
            this.mFrozenRecords.put(createKey(uid, pkgName), record);
        }
    }

    private void removeRecord(int uid, String pkgName) {
        synchronized (this.mFrozenRecords) {
            this.mFrozenRecords.remove(createKey(uid, pkgName));
        }
    }

    private FrozenRecord getFreezeRecord(int uid, String pkgName) {
        FrozenRecord frozenRecord;
        synchronized (this.mFrozenRecords) {
            frozenRecord = this.mFrozenRecords.get(createKey(uid, pkgName));
        }
        return frozenRecord;
    }

    public String createKey(int uid, String pkgName) {
        return String.format(Locale.US, "%d_%s", Integer.valueOf(uid), pkgName);
    }

    private boolean isNeedSetFreezeDuration() {
        return ((SCENE_APP_START.equals(this.mActiveScene) && "com.android.camera".equals(this.mExemptedPkgName)) || SCENE_CAMERA.equals(this.mActiveScene) || BenchMarkMode.getInstance().isInBenchmarkMode()) ? false : true;
    }

    private long getFreezeTimeout(String sceneName) {
        if (SCENE_CAMERA.equals(sceneName) && this.mHasDelay) {
            long remainTimeToMaxTime = (this.mLastFreezeTimeMillis + 10000) - System.currentTimeMillis();
            long result = Math.min(remainTimeToMaxTime, FREEZE_TIMEOUT_MAX);
            if (SystemState.DEBUG) {
                Trace.asyncTraceBegin(64L, "camera setFreezeTimeout " + result, System.identityHashCode(this));
                VSlog.d("SceneFreezer", "getFreezeTimeout: sceneName is " + sceneName + " mLastFreezeTimeMillis = " + this.mLastFreezeTimeMillis + " mHasDelay = " + this.mHasDelay + " currentTimeMillis = " + System.currentTimeMillis() + " remainTimeToMaxTime = " + remainTimeToMaxTime);
                Trace.asyncTraceEnd(64L, "camera setFreezeTimeout " + result, System.identityHashCode(this));
            }
            return result;
        }
        if (BenchMarkMode.getInstance().isInBenchmarkMode()) {
            return 10000L;
        }
        return FREEZE_TIMEOUT_MAX;
    }

    private boolean isAllowThirdAppFreeze(FrozenAppRecord app) {
        if (app.frozen || !app.allowFreeze || app.mWorkingState != 0 || app.isVisible() || isExemptedApp(app.pkgName, app.uid) || maybeCtsPackage(app.pkgName) || isRmsPreload(app.pkgName, app.uid) || isCurrentInputMethod(app.pkgName) || isWallpaperService(app.pkgName) || isVpnPackage(app.pkgName) || FrozenConfig.isInThirdPartyAppBlackList(app.pkgName)) {
            if (SystemState.DEBUG) {
                String unfreezeReason = app.pkgName + "unfreezeReason: frozen = " + app.frozen + ", allowFreeze = " + app.allowFreeze + ", mWorkingState = " + app.mWorkingState + ", isVisible = " + app.isVisible + ", isExemptedApp = " + isExemptedApp(app.pkgName, app.uid) + ", maybeCtsPackage = " + maybeCtsPackage(app.pkgName) + ", isRmsPreload = " + isRmsPreload(app.pkgName, app.uid) + ", isCurrentInputMethod = " + isCurrentInputMethod(app.pkgName) + ", isWallpaperService = " + isWallpaperService(app.pkgName) + ", isVpnPackage = " + isVpnPackage(app.pkgName) + ", isInThirdPartyAppBlackList = " + FrozenConfig.isInThirdPartyAppBlackList(app.pkgName);
                Trace.asyncTraceBegin(64L, "unfreezeReason " + unfreezeReason, System.identityHashCode(this));
                Trace.asyncTraceEnd(64L, "unfreezeReason " + unfreezeReason, System.identityHashCode(this));
            }
            return false;
        }
        if (this.mFreezerHandle.isPackageFrozen(app.uid, app.pkgName) || app.isFrozenByAOSP()) {
            if (SystemState.DEBUG) {
                String unfreezeReason2 = app.pkgName + " has frozen";
                Trace.asyncTraceBegin(64L, "unfreezeReason " + unfreezeReason2, System.identityHashCode(this));
                Trace.asyncTraceEnd(64L, "unfreezeReason " + unfreezeReason2, System.identityHashCode(this));
            }
            return false;
        }
        return true;
    }

    private long getThawTime(String packageName, String sceneName, String reason) {
        long currentTime = System.currentTimeMillis();
        if (SCENE_APP_START.equals(sceneName) && ((REASON_APP_START_IDLE.equals(reason) || REASON_APP_START_DELAY_IDLE.equals(reason)) && "com.android.camera".equals(packageName))) {
            long delayTime = (this.mLastFreezeTimeMillis + 3000) - currentTime;
            if (SystemState.DEBUG) {
                VSlog.d("SceneFreezer", "requestThaw: reason " + reason + " delayTime is " + delayTime + " mLastFreezeTimeMillis = " + this.mLastFreezeTimeMillis + " currentTime = " + currentTime);
            }
            return delayTime;
        }
        if (SCENE_CAMERA.equals(sceneName)) {
            long remainTimeToMaxTime = (this.mLastFreezeTimeMillis + 10000) - currentTime;
            if (SystemState.DEBUG) {
                VSlog.d("SceneFreezer", "requestThaw: camera delay thaw, mExemptedPkgName is " + this.mExemptedPkgName + " remainTimeToMaxTime = " + remainTimeToMaxTime + " mLastFreezeTimeMillis = " + this.mLastFreezeTimeMillis + " currentTime = " + currentTime);
            }
            if (remainTimeToMaxTime >= 1000) {
                this.mHasDelay = true;
                return 1000L;
            }
            if (remainTimeToMaxTime >= 500) {
                this.mHasDelay = true;
                return remainTimeToMaxTime;
            }
        }
        if (FrozenConfig.getInstance().isGamePackage(packageName)) {
            return (this.mLastFreezeTimeMillis + 10000) - System.currentTimeMillis();
        }
        return 0L;
    }

    private void proxyEvents(int uid, String pkgName) {
        VivoBroadcastQueueModernImpl.getInstance().onFrozenPackage(true, uid);
        TransactProxyManager.proxyPackage(pkgName, UserHandle.getUserId(uid), true, ProxyConfigs.CTRL_MODULE_FROZEN);
    }

    private void cancelProxyEvents(int uid, String pkgName) {
        VivoBroadcastQueueModernImpl.getInstance().onFrozenPackage(false, uid);
        TransactProxyManager.proxyPackage(pkgName, UserHandle.getUserId(uid), false, ProxyConfigs.CTRL_MODULE_FROZEN);
    }

    public static class FrozenRecord {
        public long lastFreezeTime;
        public final String pkg;
        public String reason;
        public String sceneName;
        public final int uid;

        public FrozenRecord(int uid, String pkg, String sceneName, String reason, long freezeTime) {
            this.uid = uid;
            this.pkg = pkg;
            this.sceneName = sceneName;
            this.reason = reason;
            this.lastFreezeTime = freezeTime;
        }
    }

    public static class FreezeRequest {
        public String reason;
        public String sceneName;
        public long timeout;

        public FreezeRequest(String sceneName, String reason, long timeout) {
            this.sceneName = sceneName;
            this.reason = reason;
            this.timeout = timeout;
        }
    }

    private class H extends Handler {
        private static final int WHAT_CANCEL_REQUEST_AUDIO_FOCUS = 4;
        private static final int WHAT_FREEZE = 1;
        private static final int WHAT_FREEZE_STATE_CHANGE = 5;
        private static final int WHAT_FREEZE_TIMEOUT_ALL = 3;
        private static final int WHAT_PROC_ADD = 101;
        private static final int WHAT_PROC_REMOVE = 102;
        private static final int WHAT_THAW = 2;

        public H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    SceneFreezer.this.handleFreeze((FreezeRequest) msg.obj);
                    break;
                case 2:
                    SceneFreezer.this.mHasDelay = false;
                    SceneFreezer.this.handleThaw((FreezeRequest) msg.obj);
                    break;
                case 3:
                    SceneFreezer.this.mHasDelay = false;
                    SceneFreezer.this.handleFreezeTimeoutAll();
                    break;
                case 4:
                    FrozenAppRecord appRecord = (FrozenAppRecord) msg.obj;
                    SceneFreezer.this.onStateChanged(131072, 0, appRecord.uid, appRecord.pkgName);
                    break;
                case 5:
                    SceneFreezer.this.notifyFreezeStateChanged((FreezeRecord) msg.obj);
                    break;
                case 101:
                    ProcessInfo pi = (ProcessInfo) msg.obj;
                    SceneFreezer.this.handleAddProcess(pi);
                    break;
                case 102:
                    ProcessInfo pi2 = (ProcessInfo) msg.obj;
                    SceneFreezer.this.handleRemoveApp(pi2);
                    break;
            }
        }
    }
}
