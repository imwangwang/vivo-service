package com.android.server.am.frozen.policy;

import android.hardware.graphics.common.V1_0.BufferUsage;
import android.hardware.graphics.common.V1_0.Dataspace;
import android.os.FtBuild;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.os.UserHandle;
import android.util.SparseArray;
import com.android.server.IVivoWorkingState;
import com.android.server.am.ProcessRecord;
import com.android.server.am.RMProcHelper;
import com.android.server.am.frozen.FrozenConfig;
import com.android.server.am.frozen.FrozenUtils;
import com.android.server.am.frozen.netdata.FrozenDataInfo;
import com.android.server.am.frozen.state.SystemState;
import com.android.server.am.frozen.state.WorkingStateManager;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.vivo.services.autorecover.SystemAutoRecoverService;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.freezer.FreezeAppType;
import com.vivo.services.freezer.FreezerHandle;
import com.vivo.services.qos.event.VBoostEventConstants;
import com.vivo.services.rms.PackageInfo;
import com.vivo.services.rms.PreloadedAppRecordMgr;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.sdk.RmsSceneType;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.Iterator;
import java.util.Locale;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class FrozenAppRecord implements ProcessInfo.StateChangeListener, IVivoWorkingState {
    private static final int ACTIVE_MASKS = 1033;
    private static final double DEFAULT_KILL_PERIOD_IN_MINUTES = 30.0d;
    private static final long DEFAULT_NOT_ALLOW_PERIODS = 259200;
    private static final long DEFAULT_PERIODS_IN_DAY = 86400;
    public static final int FROZEN_ROLE_DEFAULE_DIALER = 2;
    public static final int FROZEN_ROLE_DEFAULE_SMS = 4;
    public static final int FROZEN_ROLE_DEVICE_ADMIN = 1;
    private static final double MAX_PERIOD_IN_MINUTES = 240.0d;
    private static final double MIN_PERIOD_IN_MINUTES = 30.0d;
    public static final SparseArray<String> ONOFF_NAMES;
    private static final String TAG = "quickfrozen";
    private static H mHandler = null;
    private static volatile Looper mLooper = null;
    public String bleMacAdd;
    public int caller;
    public int callerFlag;
    public long enterBgTime;
    long freezeUnfreezeTime;
    public boolean isAppWidgetAdd;
    public boolean isInPemBlackList;
    public boolean isInPemWhiteList;
    public boolean isKeepAlive;
    public boolean isVisible;
    public String lastThawReason;
    private int mFloatingWindowCount;
    public FreezerHandle mFreezerHandle;
    private final FrozenDataInfo mFrozenDataInfo;
    private boolean mHasFgActivity;
    public long mLastMsgClickTime;
    public long mLastReceiveMsgTime;
    private long mLastStateChangeDelayTime;
    PackageInfo mOwner;
    public String pkgName;
    public long requestFrozenTime;
    public int retryFznCnt;
    public int[] secondTypeId;
    public int typeId;
    public int uid;
    public int unfreezeDelayTime;
    public int unfreezeReason;
    int virtualDisplaySize;
    private static final SimpleDateFormat TIME_FORMAT = new SimpleDateFormat("yyyy-MM-dd E a HH:mm:ss");
    private static final double mPowerPeriodInMinutes = 0.5d;
    private static final double MAX_POWER_PERIOD_IN_MINUTES = 3.0d;
    private static final double[] DEFAULT_PERIODS_IN_MINUTES = {0.25d, mPowerPeriodInMinutes, 1.0d, 2.0d, MAX_POWER_PERIOD_IN_MINUTES, 4.0d, 5.0d, 10.0d, 20.0d, 30.0d};
    public static final SparseArray<String> STATES_NAMES = new SparseArray<>();
    private int runningJobCount = 0;
    public final ArrayList<ProcessInfo> mProcs = new ArrayList<>();
    public int mWorkingState = 0;
    public boolean isSystemApp = false;
    public boolean isManagedSystemApp = false;
    public double[] mPeriodsInMinutes = DEFAULT_PERIODS_IN_MINUTES;
    public boolean allowUnFreezePeriod = true;
    private double mPeriodUnfreezeDefaultInMinutes = 60.0d;
    public int mPeriodIndex = 0;
    public double mLastPeriodTime = 0.0d;
    public double mLastPowerPeriodTime = 0.0d;
    public boolean mEverForeground = false;
    public boolean mhasReportFail = false;
    public int mSyncBinderCnt = 0;
    public double mKillPeriodInMinutes = 30.0d;
    public int mbenchMarkModeFrozenTimes = 0;
    public int bleConnectStats = -1;
    public boolean castStatus = false;
    public boolean isGameApp = false;
    public long mLastVisibleTime = 0;
    public long mLastVisibleDuration = 0;
    public long mEnterInvisibleTime = 0;
    public boolean frozen = false;
    boolean allowFreeze = false;
    private boolean mIsCreatedByRMS = false;
    public boolean isSharedName = false;
    public int role = 0;
    private boolean mPlayingSilently = false;
    private boolean mHasBeenVisible = false;
    private boolean mHasIntegratedVPush = false;
    private boolean mNonFreezableInCall = false;
    private boolean mPlayingOnTTS = false;
    private int mTTSServiceUid = -1;
    public String mKey = generateKey();
    private final long mUidRunningTime = SystemClock.elapsedRealtime();

    static {
        STATES_NAMES.put(1, "record");
        STATES_NAMES.put(2, "audio");
        STATES_NAMES.put(4, WorkingStateManager.FLOAT_WINDOW_NAME);
        STATES_NAMES.put(8, "download");
        STATES_NAMES.put(16, "bluetooth");
        STATES_NAMES.put(32, "navigation");
        STATES_NAMES.put(16384, "bg_game");
        STATES_NAMES.put(256, "camera");
        STATES_NAMES.put(65536, "virtualdisplay");
        STATES_NAMES.put(131072, FrozenConfig.PACKAGE_LIST_TYPE_REQUEST_AUDIO_FOCUS);
        STATES_NAMES.put(262144, "bluetooth_start_app");
        STATES_NAMES.put(524288, "bluetooth_connect_status");
        STATES_NAMES.put(4194304, "rms_dump");
        STATES_NAMES.put(8388608, "vpn");
        STATES_NAMES.put(16777216, "sensor_accelerometer");
        STATES_NAMES.put(33554432, "backing_up");
        STATES_NAMES.put(VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ, "foreground_service");
        STATES_NAMES.put(Dataspace.RANGE_FULL, "job_running");
        STATES_NAMES.put(268435456, "tts");
        STATES_NAMES.put(VivoLcmBrightnessController.SCENE_GESTURE_END, "dumping");
        STATES_NAMES.put(1073741824, "accessibility");
        STATES_NAMES.put(Integer.MIN_VALUE, "mute_audio");
        STATES_NAMES.put(2097152, "access_secure_element");
        STATES_NAMES.put(4096, "media_session_buffering");
        STATES_NAMES.put(1048576, "tts_client");
        ONOFF_NAMES = new SparseArray<>();
        ONOFF_NAMES.put(0, SystemAutoRecoverService.VALUE_SWITCH_OFF);
        ONOFF_NAMES.put(1, "on");
    }

    public FrozenAppRecord(String pkgName, int uid, Looper looper) {
        this.pkgName = pkgName;
        this.uid = uid;
        this.mFrozenDataInfo = new FrozenDataInfo(uid, pkgName, -1, 0);
        if (mLooper == null) {
            synchronized (FrozenConfig.class) {
                if (mLooper == null) {
                    mLooper = looper;
                    mHandler = new H(looper);
                }
            }
        }
    }

    public void setWorkingState(int state, int mask) {
        int oldWorkingState = this.mWorkingState;
        if (refreshStateCounter(state, mask)) {
            return;
        }
        if (mask == 4 && state != 0) {
            this.mHasBeenVisible = true;
            if ((oldWorkingState & mask) == 0) {
                beginCheckDownloadStatus();
            }
        }
        this.mWorkingState = (this.mWorkingState & (~mask)) | (state & mask);
        if (SystemState.DEBUG) {
            VSlog.d("quickfrozen", "setWorkingState :" + this.pkgName + " mWorkingState " + getName(this.mWorkingState) + " mWorkingStateValue = " + this.mWorkingState + " oldWorkingState " + getName(oldWorkingState) + " oldWorkingStateValue " + oldWorkingState + " uid = " + this.uid);
        }
        if (!SystemState.getInstance().inNormalMode()) {
            if (FrozenUtils.UNFREEZE_REASON_MEDIA_KEYCODE_CONTROL.equals(this.lastThawReason)) {
                this.mWorkingState &= -41;
            } else {
                this.mWorkingState &= -43;
            }
        }
    }

    private boolean refreshStateCounter(int state, int mask) {
        if (mask == 134217728) {
            if (state == 0) {
                if (this.runningJobCount <= 0) {
                    return false;
                }
                int i = this.runningJobCount - 1;
                this.runningJobCount = i;
                return i != 0;
            }
            int i2 = this.runningJobCount + 1;
            this.runningJobCount = i2;
            return i2 != 1;
        }
        if (mask != 4) {
            return false;
        }
        if (state == 0) {
            if (this.mFloatingWindowCount <= 0) {
                return false;
            }
            int i3 = this.mFloatingWindowCount - 1;
            this.mFloatingWindowCount = i3;
            return i3 != 0;
        }
        int i4 = this.mFloatingWindowCount + 1;
        this.mFloatingWindowCount = i4;
        return i4 != 1;
    }

    void beginCheckDownloadStatus() {
        if (!isNeedToCheckDownload() || !FrozenConfig.isFeatureSupport) {
            return;
        }
        mHandler.sendMessage(mHandler.obtainMessage(5, this));
    }

    void stopCheckDownloadStatus() {
        FrozenQuicker.getInstance().checkDownloadStateFor(this.pkgName, this.uid, hasFgService(), false);
    }

    public void resetWorkingState() {
        this.mWorkingState = 0;
    }

    private void setBgTime() {
        this.enterBgTime = SystemClock.elapsedRealtime();
    }

    public void setFrozenTime() {
        this.requestFrozenTime = System.currentTimeMillis();
    }

    public void clearBgTime() {
        this.enterBgTime = 0L;
    }

    public long needToDelayTime(long delayMillis) {
        long result;
        long currentTime = SystemClock.elapsedRealtime();
        if (this.mLastStateChangeDelayTime == 0 || this.mEnterInvisibleTime == 0 || currentTime + delayMillis >= this.mLastStateChangeDelayTime) {
            long result2 = currentTime + delayMillis;
            this.mLastStateChangeDelayTime = result2;
            result = delayMillis;
        } else {
            result = this.mLastStateChangeDelayTime - currentTime;
        }
        if (SystemState.DEBUG) {
            VSlog.d("quickfrozen", "needToDelayTime pkgName = " + this.pkgName + " delayMillis " + result + " currentTime " + currentTime + " mLastStateChangeDelayTime = " + this.mLastStateChangeDelayTime + " mEnterInvisibleTime = " + this.mEnterInvisibleTime);
        }
        return result;
    }

    public void addProc(ProcessInfo proc) {
        synchronized (this.mProcs) {
            this.mProcs.add(proc);
        }
        proc.addStateChangedListener(this);
    }

    public void removeStateChangedListener() {
        synchronized (this.mProcs) {
            Iterator<ProcessInfo> it = this.mProcs.iterator();
            while (it.hasNext()) {
                ProcessInfo r = it.next();
                r.removeStateChangedListener(this);
            }
        }
    }

    public void computeFreezeStatus() {
        boolean allow = true;
        synchronized (this.mProcs) {
            Iterator<ProcessInfo> it = this.mProcs.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                ProcessInfo r = it.next();
                if (!UserHandle.isIsolated(r.mUid) && !r.allowFreeze) {
                    if (SystemState.DEBUG) {
                        VSlog.d("quickfrozen", "computeFreezeStatus not allow frozen = " + this.pkgName + " r = " + r.mProcName);
                    }
                    allow = false;
                }
            }
        }
        this.allowFreeze = allow;
    }

    public boolean hasFgService() {
        boolean hasFgService = false;
        synchronized (this.mProcs) {
            Iterator<ProcessInfo> it = this.mProcs.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                ProcessInfo r = it.next();
                if (r.hasFgService()) {
                    hasFgService = true;
                    break;
                }
            }
        }
        return hasFgService;
    }

    public boolean hasFgActivity() {
        boolean hasFgActivity = false;
        synchronized (this.mProcs) {
            Iterator<ProcessInfo> it = this.mProcs.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                ProcessInfo r = it.next();
                if (r.isFgActivity()) {
                    hasFgActivity = true;
                    break;
                }
            }
        }
        return hasFgActivity;
    }

    public void ComputeVisible() {
        boolean visible = false;
        synchronized (this.mProcs) {
            Iterator<ProcessInfo> it = this.mProcs.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                ProcessInfo r = it.next();
                if (r.isVisible()) {
                    visible = true;
                    break;
                }
            }
        }
        VSlog.i("BenchMarkMode", this.pkgName + " readyToFrozen visible = " + visible + " isVisible = " + this.isVisible);
        if ((BenchMarkMode.inBenchmarkMode || BenchMarkMode.inContinousStart) && !visible && !this.isVisible) {
            VSlog.i("BenchMarkMode", this.pkgName + " readyToFrozen");
            BenchMarkMode.getInstance().readyToFrozen(this);
            this.isVisible = visible;
            setBgTime();
            return;
        }
        if (isAppInFrozenList()) {
            if (!visible && isVisible()) {
                setBgTime();
                this.mEnterInvisibleTime = SystemClock.elapsedRealtime();
                this.mLastVisibleDuration = this.mEnterInvisibleTime - this.mLastVisibleTime;
            } else if (visible && !isVisible()) {
                clearBgTime();
                this.mLastVisibleTime = SystemClock.elapsedRealtime();
                if (hasWindowInBuiltInDisplay()) {
                    this.mPeriodIndex = 0;
                    this.mEverForeground = true;
                    VSlog.i("quickfrozen", this.pkgName + ", uid[" + this.uid + "] ever enter foreground.");
                }
            }
            if (this.mFreezerHandle != null && !visible && !isVisible() && !this.frozen && !mHandler.hasMessages(1, this)) {
                mHandler.sendMessage(mHandler.obtainMessage(1, this));
            }
        }
        this.isVisible = visible;
    }

    private boolean isNeedToCheckDownload() {
        if (FrozenConfig.getInstance().isInConfigList("download", this.pkgName)) {
            VSlog.i("quickfrozen", this.pkgName + " in download config list, return false");
            return false;
        }
        if (SystemState.getInstance().isNetWorkDisConnect()) {
            VSlog.i("quickfrozen", "no need to check download state because of network disconnected");
            return false;
        }
        if (isPersistentStateNotFreezable(false) != 0) {
            VSlog.i("quickfrozen", this.pkgName + " isNeedToCheckDownload not freezable return false");
            return false;
        }
        VSlog.i("quickfrozen", this.pkgName + " isNeedToCheckDownload return true");
        return true;
    }

    private boolean hasWindowInBuiltInDisplay() {
        if (this.mEverForeground) {
            return true;
        }
        synchronized (this.mProcs) {
            Iterator<ProcessInfo> it = this.mProcs.iterator();
            while (it.hasNext()) {
                ProcessInfo r = it.next();
                if (r.hasWindowInBuiltInDisplayLocked()) {
                    return true;
                }
            }
            return false;
        }
    }

    public void setPeriods(double[] periods) {
        if (periods != null && periods.length > 0) {
            this.mPeriodIndex = 0;
            this.mPeriodsInMinutes = periods;
            this.mPeriodUnfreezeDefaultInMinutes = this.mPeriodsInMinutes[periods.length - 1];
        }
    }

    public long getNextPeriod(boolean isPlugged) {
        double nextPeriod;
        if (this.mPeriodIndex < 0) {
            this.mPeriodIndex = 0;
        } else if (this.mPeriodIndex >= this.mPeriodsInMinutes.length) {
            this.mPeriodIndex = this.mPeriodsInMinutes.length - 1;
        }
        if (isPlugged) {
            nextPeriod = mPowerPeriodInMinutes;
            this.mLastPeriodTime = 0.0d;
        } else {
            if (this.mLastPeriodTime != 0.0d) {
                nextPeriod = this.mLastPeriodTime;
            } else {
                double[] dArr = this.mPeriodsInMinutes;
                int i = this.mPeriodIndex;
                this.mPeriodIndex = i + 1;
                nextPeriod = dArr[i];
            }
            this.mLastPowerPeriodTime = 0.0d;
        }
        return (long) (60.0d * updatePeriod(nextPeriod, isPlugged) * 1000.0d);
    }

    private double updatePeriod(double nextPeriod, boolean isPlugged) {
        if (this.mLastVisibleDuration != 0 || FrozenUtils.UNFREEZE_REASON_NOTIFICATION_EXPAND.equals(this.lastThawReason)) {
            if (!isPlugged) {
                VSlog.i("quickfrozen", "updatePeriod: mLastPeriodTime = " + this.mLastPeriodTime + " pkgName = " + this.pkgName);
                if (this.mLastPeriodTime != 0.0d) {
                    double nextPeriod2 = this.mLastPeriodTime - 10.0d;
                    nextPeriod = nextPeriod2 < 30.0d ? 30.0d : nextPeriod2;
                    if (nextPeriod > this.mPeriodUnfreezeDefaultInMinutes) {
                        nextPeriod = this.mPeriodUnfreezeDefaultInMinutes;
                    }
                }
                this.mLastPeriodTime = nextPeriod;
            } else {
                this.mLastPowerPeriodTime = nextPeriod;
            }
        } else if (isPlugged) {
            if (this.mLastPowerPeriodTime != 0.0d) {
                nextPeriod = this.mLastPowerPeriodTime + mPowerPeriodInMinutes;
                if (nextPeriod > MAX_POWER_PERIOD_IN_MINUTES) {
                    nextPeriod = MAX_POWER_PERIOD_IN_MINUTES;
                }
            }
            this.mLastPowerPeriodTime = nextPeriod;
        } else if (System.currentTimeMillis() - this.mLastMsgClickTime > 86400000 && System.currentTimeMillis() - this.mLastVisibleTime > 86400000) {
            nextPeriod += this.mPeriodUnfreezeDefaultInMinutes;
            if (nextPeriod > MAX_PERIOD_IN_MINUTES) {
                nextPeriod = MAX_PERIOD_IN_MINUTES;
            }
            this.mLastPeriodTime = nextPeriod;
        }
        return nextPeriod;
    }

    public boolean isAllowUnFreezePeriod() {
        if (SystemClock.elapsedRealtime() - this.mLastMsgClickTime > 259200000 && SystemClock.elapsedRealtime() - this.mLastVisibleTime > 259200000) {
            VSlog.i("quickfrozen", this.pkgName + " currentTimeMillis = " + System.currentTimeMillis() + " mLastMsgClickTime = " + this.mLastMsgClickTime + " mLastVisibleTime = " + this.mLastVisibleTime);
            this.allowUnFreezePeriod = false;
            this.mLastPeriodTime = 0.0d;
            this.mLastPowerPeriodTime = 0.0d;
        }
        return this.allowUnFreezePeriod;
    }

    public void resetAllowUnFreezePeriod() {
        if (!this.allowUnFreezePeriod) {
            this.allowUnFreezePeriod = true;
        }
    }

    public long getKillPeriod() {
        if (this.mKillPeriodInMinutes <= 0.0d) {
            this.mKillPeriodInMinutes = 30.0d;
        }
        return (long) (this.mKillPeriodInMinutes * 60.0d * 1000.0d);
    }

    public boolean isAudioOn() {
        return (this.mWorkingState & 2) != 0;
    }

    public void onScreenStateChanged() {
        if (mHandler.hasMessages(1, this)) {
            mHandler.removeMessages(1, this);
        }
        mHandler.sendMessage(mHandler.obtainMessage(1, this));
    }

    public void setHasFgActivity(boolean hasFgActivity) {
        this.mHasFgActivity = hasFgActivity;
        if (this.mHasFgActivity) {
            this.mFrozenDataInfo.resetFrozenFailedReason();
        }
    }

    public void updateFrozenFailedReasonIfNeed(long reason, String workingState) {
        if (!this.mHasFgActivity) {
            this.mFrozenDataInfo.updateFrozenFailedReason(reason, workingState);
        }
    }

    public boolean isAllocProcState() {
        if (FrozenConfig.isFeatureSupport) {
            return this.allowFreeze;
        }
        synchronized (this.mProcs) {
            Iterator<ProcessInfo> it = this.mProcs.iterator();
            while (it.hasNext()) {
                ProcessInfo r = it.next();
                int proState = RMProcHelper.getInt(r.mParent, 2);
                if (proState > 3 && (2 & r.mParent.mFreezeFlags) == 0 && proState != 11) {
                }
                VSlog.d("SceneFreezer", "isAllocProcState  return false ,    procName " + r.mProcName + " procState " + proState + " mFreezeFlags " + r.mParent.mFreezeFlags);
                return false;
            }
            return true;
        }
    }

    public boolean isAppInFrozenList() {
        if (FrozenConfig.isFeatureSupport) {
            return !FrozenConfig.isWhiteListFromPem || this.isInPemWhiteList;
        }
        return false;
    }

    public boolean isAllowFrozen() {
        return this.allowFreeze && isStateFreezable(this.mWorkingState) && !this.frozen;
    }

    public boolean isAllowSceneFrozen() {
        boolean isAllowProcState = false;
        synchronized (this.mProcs) {
            Iterator<ProcessInfo> it = this.mProcs.iterator();
            while (it.hasNext()) {
                ProcessInfo r = it.next();
                ProcessRecord proc = r != null ? r.mParent : null;
                if (proc == null) {
                    return false;
                }
                if (proc.uid == this.uid) {
                    int procState = RMProcHelper.getInt(proc, 2);
                    if (procState <= 3 || (2 & proc.mFreezeFlags) != 0) {
                        VSlog.d("quickfrozen", "isAllowProcState: return false, procName=" + proc.processName + ", procState=" + procState + ", mFreezeFlags=" + proc.mFreezeFlags);
                        isAllowProcState = false;
                    } else {
                        isAllowProcState = true;
                    }
                }
            }
            return !this.frozen || (this.mWorkingState == 0 && isAllowProcState);
        }
    }

    public void removeProc(ProcessInfo proc) {
        synchronized (this.mProcs) {
            this.mProcs.remove(proc);
            proc.removeStateChangedListener(this);
        }
    }

    public ProcessInfo findProcess(int pid) {
        synchronized (this.mProcs) {
            Iterator<ProcessInfo> it = this.mProcs.iterator();
            while (it.hasNext()) {
                ProcessInfo r = it.next();
                if (r.mPid == pid) {
                    return r;
                }
            }
            return null;
        }
    }

    public ArrayList<ProcessInfo> getAllProcesses() {
        ArrayList<ProcessInfo> processlist = new ArrayList<>();
        synchronized (this.mProcs) {
            processlist.addAll(this.mProcs);
        }
        return processlist;
    }

    public boolean isNeedReportFailReason() {
        int state;
        if (isVisible()) {
            return false;
        }
        if (this.isInPemBlackList && FrozenConfig.isBlackListFromPem) {
            return false;
        }
        if (FrozenConfig.isWhiteListFromPem && !this.isInPemWhiteList) {
            return false;
        }
        synchronized (this.mProcs) {
            Iterator<ProcessInfo> it = this.mProcs.iterator();
            while (it.hasNext()) {
                ProcessInfo r = it.next();
                if (!UserHandle.isIsolated(r.mUid)) {
                    if (!r.allowFreeze && ((state = RMProcHelper.getInt(r.mParent, 2)) == 6 || state < 4)) {
                        return false;
                    }
                }
            }
            return true;
        }
    }

    public void setNonFreezeInCall(boolean nonFreezableInCall) {
        if (SystemState.DEBUG) {
            VSlog.d("quickfrozen", "In call state changed to " + nonFreezableInCall + " for pkg: " + this.pkgName);
        }
        if (this.mNonFreezableInCall && !nonFreezableInCall) {
            mHandler.sendMessageDelayed(mHandler.obtainMessage(1, this), needToDelayTime(VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL));
        }
        this.mNonFreezableInCall = nonFreezableInCall;
    }

    private void setUnfreezeInfo() {
        this.enterBgTime = 0L;
        this.frozen = false;
        this.freezeUnfreezeTime = SystemClock.elapsedRealtime();
        this.retryFznCnt = 0;
        this.mSyncBinderCnt = 0;
        this.mPlayingSilently = false;
        synchronized (this.mProcs) {
            Iterator<ProcessInfo> it = this.mProcs.iterator();
            while (it.hasNext()) {
                ProcessInfo r = it.next();
                r.syncBinderCnt = 0;
            }
        }
        if (!isVisible()) {
            this.mEnterInvisibleTime = this.freezeUnfreezeTime;
            this.mLastVisibleDuration = 0L;
        }
        VSlog.i("quickfrozen", "frozen " + this.pkgName + " for " + ((this.freezeUnfreezeTime - this.requestFrozenTime) / 1000) + " s to thaw");
    }

    private void setFrozenInfo() {
        this.frozen = true;
        this.requestFrozenTime = SystemClock.elapsedRealtime();
        this.mhasReportFail = false;
        this.mLastStateChangeDelayTime = 0L;
        this.unfreezeDelayTime = 0;
        this.mHasBeenVisible = false;
        if (this.mEnterInvisibleTime != 0) {
            VSlog.i("quickfrozen", "freeze " + this.pkgName + " enter bg took " + (this.requestFrozenTime - this.mEnterInvisibleTime) + " ms to frozen");
        } else {
            VSlog.i("quickfrozen", "freeze " + this.pkgName + " enter bg took " + (this.requestFrozenTime - this.mUidRunningTime) + " ms to frozen");
        }
    }

    @Override // com.vivo.services.rms.ProcessInfo.StateChangeListener
    public void onStateChanged(int mask, boolean visable, ProcessInfo processInfo) {
        if ((!this.isSystemApp || this.isManagedSystemApp) && (mask & ACTIVE_MASKS) != 0) {
            ComputeVisible();
        }
    }

    public boolean isVisible() {
        return this.isVisible;
    }

    public boolean isHome(int pid) {
        synchronized (this.mProcs) {
            Iterator<ProcessInfo> it = this.mProcs.iterator();
            while (it.hasNext()) {
                ProcessInfo r = it.next();
                if (r.mPid == pid) {
                    return true;
                }
            }
            return false;
        }
    }

    public ProcessInfo findProc(String procName) {
        synchronized (this.mProcs) {
            Iterator<ProcessInfo> it = this.mProcs.iterator();
            while (it.hasNext()) {
                ProcessInfo r = it.next();
                if (r.mProcName.equals(procName)) {
                    return r;
                }
            }
            return null;
        }
    }

    public boolean isEmpty() {
        boolean zIsEmpty;
        synchronized (this.mProcs) {
            zIsEmpty = this.mProcs.isEmpty();
        }
        return zIsEmpty;
    }

    public String generateKey() {
        return String.format(Locale.US, "%d_%s", Integer.valueOf(this.uid), this.pkgName);
    }

    String convertCaller(int caller) {
        if (caller == 0) {
            return "pem";
        }
        if (caller == 1) {
            return "rms";
        }
        if (caller == 2) {
            return "fast";
        }
        if (caller == 4) {
            return VBoostEventConstants.BUNDLE_KEY_TEST;
        }
        return "unknown";
    }

    public String getBinderInfo() {
        StringBuilder sb = new StringBuilder(512);
        sb.append(this.pkgName).append(" uid[").append(this.uid + "]");
        int cnt = 0;
        synchronized (this.mProcs) {
            Iterator<ProcessInfo> it = this.mProcs.iterator();
            while (it.hasNext()) {
                ProcessInfo r = it.next();
                cnt += r.syncBinderCnt;
                sb.append("\t  ").append(" mProcName ").append(r.mProcName).append(" syncBinderCnt ").append(r.syncBinderCnt);
            }
        }
        sb.append("\n");
        if (cnt != this.mSyncBinderCnt) {
            this.mSyncBinderCnt = cnt;
        }
        return sb.toString();
    }

    public String toString() {
        StringBuilder sb = new StringBuilder(512);
        sb.append("[").append(this.pkgName).append(", ").append(this.uid).append(", ").append(FrozenQuicker.getInstance().getApplicationName(this.pkgName)).append("],");
        sb.append(" everFg:[").append(this.mEverForeground).append("],");
        sb.append(" visible:[").append(this.isVisible).append("],");
        sb.append(" allowFreeze:[").append(this.allowFreeze).append("],");
        sb.append(" workingState:[").append(getName(this.mWorkingState)).append("],");
        sb.append(" VDSize:[").append(this.virtualDisplaySize).append("],");
        sb.append(" frozen:[").append(this.frozen).append("],");
        sb.append(" retryFznCnt:[").append(this.retryFznCnt).append("],");
        sb.append(" syncBinderCnt:[").append(this.mSyncBinderCnt).append("]");
        sb.append(" appType:[").append(this.typeId).append("]").append("secondType:[").append(this.secondTypeId != null ? Arrays.toString(this.secondTypeId) : "").append("]");
        sb.append(" hasIntegratedPush:[").append(this.mHasIntegratedVPush).append("],");
        if (this.frozen) {
            sb.append(", caller:[").append(convertCaller(this.caller)).append("]");
        }
        sb.append("\n\t      enterBgTime: [").append(fromatTime(this.enterBgTime)).append("], requestFrozenTime: [").append(fromatTime(this.requestFrozenTime)).append("], now: [").append(fromatTime(SystemClock.elapsedRealtime())).append("], isInWhite: [").append(this.isInPemWhiteList).append("], isInBlack: [").append(this.isInPemBlackList).append("], isSystemApp: [").append(this.isSystemApp).append("]\n");
        synchronized (this.mProcs) {
            Iterator<ProcessInfo> it = this.mProcs.iterator();
            while (it.hasNext()) {
                ProcessInfo r = it.next();
                sb.append("\n\t  ").append(r.toString()).append("\n\t    processState: ").append(RMProcHelper.getInt(r.mParent, 2)).append(" freezeflag ").append(RMProcHelper.getInt(r.mParent, 15)).append(" allowfreeze ").append(r.allowFreeze).append(" mRecord:").append(r.mRecord == null ? null : r.mRecord.generateKey()).append(" syncBinderCnt ").append(r.syncBinderCnt).append("\n");
            }
        }
        sb.append("\n");
        return sb.toString();
    }

    public String getName(int state) {
        if (state == 0) {
            return "no state";
        }
        StringBuilder builder = new StringBuilder(48);
        for (int i = 0; i < STATES_NAMES.size(); i++) {
            if ((STATES_NAMES.keyAt(i) & state) != 0) {
                builder.append(STATES_NAMES.valueAt(i));
                builder.append(" ");
            }
        }
        int i2 = builder.length();
        if (i2 > 1) {
            return builder.substring(0, builder.length() - 1);
        }
        return "";
    }

    public String fromatTime(long time) {
        if (time > 0) {
            long fixTime = System.currentTimeMillis() - (SystemClock.elapsedRealtime() - time);
            return TIME_FORMAT.format(new Date(fixTime));
        }
        return " ";
    }

    public FrozenAppRecord obtain(String pkgName, int uid, Looper looper) {
        this.pkgName = pkgName;
        this.uid = uid;
        mLooper = looper;
        return this;
    }

    /* renamed from: clone, reason: merged with bridge method [inline-methods] */
    public FrozenAppRecord m339clone() {
        return new FrozenAppRecord(this.pkgName, this.uid, mLooper);
    }

    public boolean isCreatedByRMS() {
        if (this.mIsCreatedByRMS && PreloadedAppRecordMgr.getInstance().isRmsPreload(this.pkgName, this.uid)) {
            return true;
        }
        synchronized (this.mProcs) {
            Iterator<ProcessInfo> it = this.mProcs.iterator();
            while (it.hasNext()) {
                ProcessInfo r = it.next();
                if (r.mCreateReason != null && r.mCreateReason.startsWith("rms") && PreloadedAppRecordMgr.getInstance().isRmsPreload(this.pkgName, this.uid)) {
                    this.mIsCreatedByRMS = true;
                    return true;
                }
            }
            return false;
        }
    }

    public boolean isFrozenByAOSP() {
        synchronized (this.mProcs) {
            Iterator<ProcessInfo> it = this.mProcs.iterator();
            while (it.hasNext()) {
                ProcessInfo pi = it.next();
                if (pi != null && pi.mParent != null && pi.mParent.isFrozenByAOSP()) {
                    return true;
                }
            }
            return false;
        }
    }

    private boolean delayFrozenForSomeReason(String thawReason) {
        return isBinderFullThaw(thawReason) || isDeliverBroadcastThaw(thawReason) || isUnFreezePeriodThaw(thawReason);
    }

    private boolean isBinderFullThaw(String thawReason) {
        return "binder full".equals(thawReason);
    }

    private boolean isMediaKeyThaw(String thawReason) {
        return FrozenUtils.UNFREEZE_REASON_MEDIA_KEYCODE_CONTROL.equals(thawReason);
    }

    private boolean isAudioFocusChangeThaw(String thawReason) {
        return "audio focus change".equals(thawReason);
    }

    private boolean isBindServiceThaw(String thawReason) {
        return "bind service".equals(thawReason);
    }

    private boolean isDeliverBroadcastThaw(String thawReason) {
        return "deliver Broadcast".equals(thawReason);
    }

    private boolean isUnFreezePeriodThaw(String thawReason) {
        return FrozenUtils.UNFREEZE_REASON_UNFREEZE_SNS.equals(thawReason) || FrozenUtils.UNFREEZE_REASON_POWER_CONNECT.equals(thawReason);
    }

    public void handleMediaKeyCodeControl() {
        mHandler.removeMessages(3, this);
        mHandler.sendMessageDelayed(mHandler.obtainMessage(3, 1, -1, this), 500L);
        if (mHandler.hasMessages(1, this)) {
            mHandler.removeMessages(1, this);
            long delayMillis = needToDelayTime(10000L);
            if (SystemState.DEBUG) {
                VSlog.i("quickfrozen", "MediaKeyCode Control delay to check frozen, delayMillis = " + delayMillis);
            }
            mHandler.sendMessageDelayed(mHandler.obtainMessage(1, this), delayMillis);
        }
    }

    public boolean canFreezeBlackList() {
        boolean canBeFrozen = false;
        if (BenchMarkMode.getInstance().isInBenchmarkMode()) {
            if (SystemState.getInstance().isWallpaperService(this.pkgName) || SystemState.getInstance().isCurrentInputMethod(this.pkgName)) {
                if (SystemState.DEBUG) {
                    VSlog.i("quickfrozen", "checkCanBeFrozen: [" + this.pkgName + ", " + this.uid + "] is wallpaperService or currentInputMethod.");
                    return false;
                }
                return false;
            }
            if (SystemState.DEBUG) {
                VSlog.i("quickfrozen", "checkCanBeFrozen: [" + this.pkgName + ", " + this.uid + "] is in BenchmarkMode.");
                return true;
            }
            return true;
        }
        if (!this.mEverForeground && FrozenConfig.getInstance().isInConfigList(FrozenConfig.PACKAGE_LIST_TYPE_IGNORE_BLACK, this.pkgName) && isCreatedByRMS()) {
            if (SystemState.DEBUG) {
                VSlog.i("quickfrozen", "checkCanBeFrozen: [" + this.pkgName + ", " + this.uid + "] is never opened after preload.");
            }
            canBeFrozen = true;
        }
        if (!canBeFrozen && SystemState.getInstance().canFreezeWhileOffline(this.pkgName)) {
            if (SystemState.DEBUG) {
                VSlog.i("quickfrozen", "checkCanBeFrozen: [" + this.pkgName + ", " + this.uid + "] is offline.");
            }
            return true;
        }
        return canBeFrozen;
    }

    public void onFreezeStateChange(boolean freeze) {
        if (freeze) {
            setFrozenInfo();
            stopCheckDownloadStatus();
            if (this.mPlayingSilently) {
                WorkingStateManager.getInstance().setCheckMuteAudioBigData(this.pkgName);
            }
            mHandler.removeMessages(1, this);
        } else {
            setUnfreezeInfo();
            VSlog.d("quickfrozen", "onFreezeStateChange isAllowFrozen = " + isAllowFrozen() + " pkg = " + this.pkgName);
            if (isAllowFrozen()) {
                mHandler.removeMessages(0, this);
                mHandler.removeMessages(1, this);
                long delayMillis = needToDelayTime(VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                if (this.unfreezeDelayTime != 0) {
                    VSlog.d("quickfrozen", "unFreezeAppLocked: delayTime = " + this.unfreezeDelayTime + " pkgName = " + this.pkgName);
                    delayMillis = this.unfreezeDelayTime;
                } else if (FrozenConfig.getInstance().isImApp(this.pkgName)) {
                    delayMillis = 12000;
                } else if (this.lastThawReason.equals(FrozenDataInfo.convertUnfrozenReason(9))) {
                    delayMillis = needToDelayTime(60000L);
                } else if (SystemState.getInstance().isInteractive() && (isBinderFullThaw(this.lastThawReason) || isBindServiceThaw(this.lastThawReason))) {
                    delayMillis = 10000;
                } else if (SystemState.getInstance().isInteractive() || SystemState.getInstance().isPlugged() || FrozenConfig.getInstance().inUnfreezePeriodList(this.pkgName) || delayFrozenForSomeReason(this.lastThawReason)) {
                    delayMillis = VivoBackupCommonUtil.RETRY_BIND_INTERVAL;
                } else if (isMediaKeyThaw(this.lastThawReason) || isAudioFocusChangeThaw(this.lastThawReason)) {
                    delayMillis = 10000;
                }
                mHandler.sendMessageDelayed(mHandler.obtainMessage(1, this), delayMillis);
            }
        }
        this.mFrozenDataInfo.onFreezeStateChanged(this.caller, freeze, freeze ? null : this.lastThawReason);
    }

    public void onWorkingStateChange(int model, int state) {
        long delayMillis = getDelayedTimeMillisWhenStateChanged(model, state);
        mHandler.removeMessages(1, this);
        mHandler.sendMessageDelayed(mHandler.obtainMessage(1, this), delayMillis);
    }

    private long getDelayedTimeMillisWhenStateChanged(int model, int state) {
        if (model == 2 && this.mPlayingSilently) {
            return 500L;
        }
        if (model == 524288 && state == 0 && this.bleMacAdd != null) {
            return needToDelayTime(60000L);
        }
        if ((model == 134217728 || model == 8) && state == 0 && SystemState.IS_OVERSEAS) {
            return 8000L;
        }
        return FrozenUtils.FREEZE_DELAY_COMMON;
    }

    public void onProcessStateChange() {
        long delayMillis = FrozenUtils.FREEZE_DELAY_COMMON;
        if (FrozenConfig.getInstance().isImApp(this.pkgName)) {
            delayMillis = needToDelayTime(12000L);
        } else if (isMediaKeyThaw(this.lastThawReason) || isAudioFocusChangeThaw(this.lastThawReason)) {
            delayMillis = needToDelayTime(10000L);
        }
        VSlog.d("quickfrozen", "onProcessStateChange: delayMillis = " + delayMillis + " allowFreeze = " + this.allowFreeze);
        if (this.allowFreeze) {
            mHandler.sendMessageDelayed(mHandler.obtainMessage(1, this), delayMillis);
        } else {
            mHandler.removeMessages(1, this);
        }
    }

    public void delayToHandleStateChange(long delayMillis, boolean needSend) {
        mHandler.removeMessages(1, this);
        if (needSend) {
            mHandler.sendMessageDelayed(mHandler.obtainMessage(1, this), needToDelayTime(delayMillis));
        }
    }

    public void removeAllMessageForPackageDied() {
        mHandler.removeCallbacksAndMessages(this);
    }

    private boolean isStateFreezable(int workingState) {
        if (SystemState.IS_OVERSEAS) {
            if ((16777216 & workingState) != 0 && (workingState & VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ) != 0) {
                return false;
            }
            if (workingState == 67108864) {
                VSlog.d("quickfrozen", "pkg: " + this.pkgName + " only has fgs, screen state: " + SystemState.sScreenOn);
                return !SystemState.sScreenOn;
            }
            workingState &= -16777217;
        }
        if (workingState == 0) {
            return true;
        }
        if (((~1048578) & workingState) != 0) {
            return false;
        }
        boolean isAudioStateFreezable = (workingState & 2) == 0 || ((workingState & 2) != 0 && (this.mPlayingSilently || this.isGameApp));
        boolean isTTSClientFreezable = (workingState & 1048576) == 0 || !((1048576 & workingState) == 0 || this.mPlayingOnTTS);
        return isAudioStateFreezable && isTTSClientFreezable;
    }

    private boolean preCheckFreezable() {
        long frozenFailReason = isPersistentStateNotFreezable(true);
        boolean freezable = frozenFailReason == 0;
        long delayMillis = 0;
        if (this.isGameApp || FreezeAppType.getInstance().isGameApp(this.typeId) || FrozenConfig.getInstance().isGamePackage(this.pkgName)) {
            this.isGameApp = true;
            long enterBgDuration = SystemClock.elapsedRealtime() - this.enterBgTime;
            if (!SystemState.getInstance().isInteractive()) {
                delayMillis = VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL - enterBgDuration;
            } else {
                delayMillis = 60000 - enterBgDuration;
            }
            if (SystemState.DEBUG && delayMillis > 0) {
                VSlog.d("quickfrozen", "Delay " + delayMillis + "ms to frozen game:" + this.pkgName);
            }
        }
        if (delayMillis > 0) {
            mHandler.removeMessages(1, this);
            mHandler.sendMessageDelayed(mHandler.obtainMessage(1, this), delayMillis);
            return false;
        }
        if (this.mLastStateChangeDelayTime != 0) {
            long diff = this.mLastStateChangeDelayTime - SystemClock.elapsedRealtime();
            if (diff > 0) {
                mHandler.removeMessages(1, this);
                mHandler.sendMessageDelayed(mHandler.obtainMessage(1, this), diff);
                return false;
            }
        }
        if (freezable) {
            computeFreezeStatus();
            synchronized (this.mProcs) {
                Iterator<ProcessInfo> it = this.mProcs.iterator();
                while (it.hasNext()) {
                    ProcessInfo r = it.next();
                    if (!UserHandle.isIsolated(r.mUid)) {
                        if (!r.allowFreeze) {
                            int state = RMProcHelper.getInt(r.mParent, 2);
                            int freezeFlag = RMProcHelper.getInt(r.mParent, 15);
                            if ((freezeFlag & 1) != 0) {
                                frozenFailReason |= 2;
                            }
                            if ((freezeFlag & 2) != 0) {
                                frozenFailReason |= 4;
                            }
                            if (state == 6) {
                                frozenFailReason |= 1;
                            }
                            if (frozenFailReason == 0) {
                                frozenFailReason = 17179869184L;
                            }
                            freezable = false;
                        }
                    }
                }
            }
        }
        String workingStateName = null;
        if (freezable && !isStateFreezable(this.mWorkingState)) {
            freezable = false;
            frozenFailReason = 8;
            workingStateName = getName(this.mWorkingState);
        }
        if (freezable && this.mNonFreezableInCall) {
            freezable = false;
            frozenFailReason = 137438953472L;
        }
        if (!freezable) {
            updateFrozenFailedReasonIfNeed(frozenFailReason, workingStateName);
        }
        return freezable;
    }

    public void handleStateChange() {
        if (SystemState.DEBUG) {
            VSlog.d("quickfrozen", "handleWorkingStateLocked :" + this.pkgName + " allowFreeze " + this.allowFreeze + " mWorkingState " + getName(this.mWorkingState) + " this.frozen = " + this.frozen + " uid = " + this.uid);
        }
        if (!this.frozen && preCheckFreezable()) {
            mHandler.removeMessages(0, this);
            mHandler.removeMessages(6, this);
            mHandler.sendMessageDelayed(mHandler.obtainMessage(0, this), 500L);
            return;
        }
        mHandler.removeMessages(0, this);
        if ((this.mWorkingState & VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ) != 0 && this.frozen && !isStateFreezable(this.mWorkingState)) {
            if (mHandler.hasMessages(6, this)) {
                mHandler.removeMessages(6, this);
            }
            mHandler.sendMessageDelayed(mHandler.obtainMessage(6, this), 500L);
        }
    }

    private long isPersistentStateNotFreezable(boolean loggable) {
        if (!FrozenConfig.isFeatureSupport || SystemState.isQuickFrozenPause) {
            if (SystemState.DEBUG && loggable) {
                VSlog.d("quickfrozen", "frozen feature off");
                return 16L;
            }
            return 16L;
        }
        if (FtBuild.isOverSeas()) {
            if (this.isSharedName) {
                if (SystemState.DEBUG && loggable) {
                    VSlog.d("quickfrozen", "frozenAppLocked: return because shared uid " + this.pkgName);
                    return 32L;
                }
                return 32L;
            }
            if (this.role != 0) {
                if (SystemState.DEBUG && loggable) {
                    VSlog.d("quickfrozen", "frozenAppLocked: return because special role " + this.pkgName + " role: " + this.role);
                    return 64L;
                }
                return 64L;
            }
        }
        if (this.isInPemBlackList && SystemState.getInstance().inNormalMode() && (!FrozenConfig.getInstance().isImApp(this.pkgName) || !FrozenImApp.getInstance().getImFrozenSupport())) {
            boolean canBeFrozen = canFreezeBlackList();
            if (!canBeFrozen) {
                if (SystemState.DEBUG && loggable) {
                    VSlog.d("quickfrozen", "frozenAppLocked: return because in blacklist " + this.pkgName);
                    return RmsSceneType.TYPE_RMS_FLING;
                }
                return RmsSceneType.TYPE_RMS_FLING;
            }
        }
        if (FrozenConfig.getInstance().isInConfigList(FrozenConfig.PACKAGE_LIST_TYPE_REQUEST_DPMS_PERSISTENT, this.pkgName)) {
            if (SystemState.DEBUG && loggable) {
                VSlog.d("quickfrozen", "frozenAppLocked: return because in customized machine blacklist " + this.pkgName);
                return 4096L;
            }
            return 4096L;
        }
        if (FrozenConfig.isWhiteListFromPem && !this.isInPemWhiteList) {
            if (SystemState.DEBUG && loggable) {
                VSlog.d("quickfrozen", "frozenAppLocked: return because not  in whitelist " + this.pkgName);
                return 2048L;
            }
            return 2048L;
        }
        if (this.isSystemApp && !this.isManagedSystemApp) {
            if (SystemState.DEBUG && loggable) {
                VSlog.d("quickfrozen", "frozenAppLocked: return because in isSystemApp " + this.pkgName);
                return RmsSceneType.TYPE_RMS_FLOAT_WINDOW;
            }
            return RmsSceneType.TYPE_RMS_FLOAT_WINDOW;
        }
        if (SystemState.getInstance().skipPackageForCts(this.pkgName)) {
            if (SystemState.DEBUG && loggable) {
                VSlog.e("quickfrozen", "frozenAppLocked: [" + this.pkgName + ", " + this.uid + "] skipPackageForCts");
                return 16384L;
            }
            return 16384L;
        }
        return 0L;
    }

    public void frozenApplication() {
        long frozenFailReason = 0;
        boolean freezable = true;
        if (SystemState.getInstance().checkIsBootPhase()) {
            mHandler.removeMessages(1, this);
            mHandler.sendMessageDelayed(mHandler.obtainMessage(1, this), 60000L);
            return;
        }
        if (FrozenConfig.getInstance().isAppInVgcFrozenExemptList(this.pkgName)) {
            if (SystemState.DEBUG) {
                VSlog.d("quickfrozen", "is vgc package return " + this.pkgName + " " + this.allowFreeze + " " + this.mWorkingState + " " + this.frozen);
                return;
            }
            return;
        }
        if (!SystemState.screenOffFrozenEnable && hasFgActivity()) {
            if (SystemState.DEBUG) {
                VSlog.d("quickfrozen", "frozenAppLocked: [" + this.pkgName + ", " + this.uid + "] has foreground activities. screen off frozen disabled.");
            }
            freezable = false;
            frozenFailReason = BufferUsage.COMPOSER_CURSOR;
        }
        if (freezable && SystemState.getInstance().isInteractive() && hasFgActivity()) {
            if (SystemState.DEBUG) {
                VSlog.e("quickfrozen", "frozenAppLocked: [" + this.pkgName + ", " + this.uid + "] has foreground activities. isInteractive");
            }
            freezable = false;
            frozenFailReason = BufferUsage.VIDEO_ENCODER;
        }
        if (freezable && FrozenQuicker.getInstance().hasNotificationWithin30(this) && (FreezeAppType.getInstance().isSocialCommunication(this) || FreezeAppType.getInstance().isShortVideo(this))) {
            if (SystemState.DEBUG) {
                VSlog.e("quickfrozen", "frozenAppLocked: [" + this.pkgName + ", " + this.uid + "] has sent notification within 30s");
            }
            mHandler.removeMessages(1, this);
            mHandler.sendMessageDelayed(mHandler.obtainMessage(1, this), VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
            freezable = false;
            frozenFailReason = BufferUsage.CAMERA_OUTPUT;
        }
        if (freezable && FreezeAppType.getInstance().isFinance(this) && this.isAppWidgetAdd && FrozenQuicker.getInstance().isHomeVisible()) {
            if (SystemState.DEBUG) {
                VSlog.d("quickfrozen", "frozenAppLocked: [" + this.pkgName + ", " + this.uid + "] has appwidget");
            }
            freezable = false;
            frozenFailReason = BufferUsage.CAMERA_INPUT;
        }
        if (freezable && this.isKeepAlive) {
            VSlog.d("quickfrozen", "frozenAppLocked: [" + this.pkgName + ", " + this.uid + "]  for isKeepAlive to prevent");
            freezable = false;
            frozenFailReason = 524288;
        }
        if (freezable && FrozenConfig.getInstance().isCasting(this)) {
            if (SystemState.DEBUG) {
                VSlog.e("quickfrozen", "frozenAppLocked: [" + this.pkgName + ", " + this.uid + "] is casting");
            }
            freezable = false;
            frozenFailReason = 524288;
        }
        if (freezable && FrozenConfig.getInstance().isImApp(this.pkgName)) {
            frozenFailReason = FrozenImApp.getInstance().isAllowFrozen(this);
            if (frozenFailReason != 0) {
                if (SystemState.DEBUG) {
                    VSlog.e("quickfrozen", "frozenAppLocked: [" + this.pkgName + ", " + this.uid + "] not allow frozen IM !!");
                }
                freezable = false;
                long delayMillis = 0;
                if (frozenFailReason == BufferUsage.VIDEO_DECODER || frozenFailReason == BufferUsage.SENSOR_DIRECT_DATA) {
                    delayMillis = 10000;
                } else if (frozenFailReason == BufferUsage.GPU_DATA_BUFFER) {
                    delayMillis = 12000;
                } else if (frozenFailReason == 33554432) {
                    delayMillis = 3000;
                }
                if (delayMillis > 0) {
                    mHandler.sendMessageDelayed(mHandler.obtainMessage(1, this), needToDelayTime(delayMillis));
                }
            }
        }
        if (freezable && !this.mEverForeground && BenchMarkMode.getInstance().isInBenchmarkMode() && isCreatedByRMS()) {
            if (SystemState.DEBUG) {
                VSlog.e("quickfrozen", "ContinousStart: [" + this.pkgName + ", " + this.uid + "] is created by rms, not allow frozen !!");
            }
            freezable = false;
            frozenFailReason = 67108864;
        }
        if (!freezable) {
            updateFrozenFailedReasonIfNeed(frozenFailReason, null);
            return;
        }
        if (this.mPlayingSilently) {
            SystemState.getInstance().acquireWakeLock(3000L);
        } else {
            SystemState.getInstance().acquireWakeLock(1000L);
        }
        doFreeze();
    }

    public void addWindow() {
        mHandler.removeMessages(3, this);
        mHandler.sendMessageDelayed(mHandler.obtainMessage(3, 2, -1, this), 500L);
    }

    public void addVirtualDisplayChange(boolean z) {
        mHandler.removeMessages(4, this);
        mHandler.sendMessage(mHandler.obtainMessage(4, z ? 1 : 0, -1, this));
    }

    public void handleVirtualDisplayChange(boolean add) {
        if (add) {
            this.virtualDisplaySize++;
            if (SystemState.DEBUG) {
                VSlog.d("quickfrozen", "addVirtualDisplayLocked :" + this.pkgName + " size " + this.virtualDisplaySize);
                return;
            }
            return;
        }
        this.virtualDisplaySize--;
        if (SystemState.DEBUG) {
            VSlog.d("quickfrozen", "removeVirtualDisplayLocked :" + this.pkgName + " size " + this.virtualDisplaySize);
        }
    }

    public boolean hasVirtualDisplay() {
        return this.virtualDisplaySize > 0;
    }

    public void handleThaw(String reason) {
        this.mFreezerHandle.forceThaw(this.uid, this.pkgName, reason);
    }

    public void handleFreeze() {
        mHandler.removeMessages(0, this);
        mHandler.sendMessageDelayed(mHandler.obtainMessage(0, this), 500L);
    }

    public void doFreeze() {
        if (SystemState.DEBUG) {
            VSlog.d("quickfrozen", "frozenAppLocked: " + this.pkgName + " " + this.allowFreeze + " " + this.mWorkingState + " " + this.frozen);
        }
        if (preCheckFreezable()) {
            this.mFreezerHandle.freeze(this.uid, this.pkgName);
            this.requestFrozenTime = SystemClock.elapsedRealtime();
            this.retryFznCnt++;
            if (SystemState.DEBUG) {
                VSlog.d("quickfrozen", "requestFrozen :" + this.pkgName);
            }
        }
    }

    public void onPlayingSilently(boolean playingSilently) {
        if (playingSilently != this.mPlayingSilently) {
            if (SystemState.DEBUG) {
                VSlog.w("quickfrozen", "pkg: " + this.pkgName + " uid " + this.uid + " playingSilently: " + playingSilently + " current: " + this.mPlayingSilently);
            }
            this.mPlayingSilently = playingSilently;
            mHandler.sendMessage(mHandler.obtainMessage(1, this));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleKeepFreezeAwayFor(int reason) {
        if (reason == 31) {
            mHandler.removeMessages(3, this);
            mHandler.sendMessageDelayed(mHandler.obtainMessage(3, 1, -1, this), 500L);
        }
        if (reason == 32) {
            mHandler.removeMessages(3, this);
            mHandler.sendMessageDelayed(mHandler.obtainMessage(3, 3, -1, this), 500L);
        }
        if (mHandler.hasMessages(0, this)) {
            mHandler.removeMessages(0, this);
        }
        if (mHandler.hasMessages(1, this)) {
            mHandler.removeMessages(1, this);
        }
        long delayMillis = needToDelayTime(10000L);
        mHandler.sendMessageDelayed(mHandler.obtainMessage(1, this), delayMillis);
    }

    public void keepFreezeAwayFor(int reason) {
        if (SystemState.DEBUG) {
            VSlog.i("quickfrozen", "[" + this.pkgName + ", " + this.uid + "] keep freeze away for " + FrozenDataInfo.convertUnfrozenReason(reason));
        }
        mHandler.removeMessages(7, this);
        mHandler.sendMessage(mHandler.obtainMessage(7, reason, -1, this));
    }

    public boolean modeRecorded(int model, int state) {
        return (state == 1) == ((this.mWorkingState & model) != 0);
    }

    public void setHasIntegratedVPush(boolean hasIntegrated) {
        this.mHasIntegratedVPush = hasIntegrated;
    }

    public boolean hasIntegratedVPush() {
        return this.mHasIntegratedVPush;
    }

    public void setPlayingOnTTS(boolean playingOnTTS) {
        if (playingOnTTS != this.mPlayingOnTTS) {
            if (SystemState.DEBUG) {
                VSlog.d("quickfrozen", "pkg: " + this.pkgName + " 's state of playing on TTS is " + playingOnTTS);
            }
            this.mPlayingOnTTS = playingOnTTS;
            mHandler.obtainMessage(1, this).sendToTarget();
        }
    }

    public void setBindTTSServiceUid(int ttsServiceUid) {
        this.mTTSServiceUid = ttsServiceUid;
        if (ttsServiceUid == -1) {
            this.mPlayingOnTTS = false;
        }
    }

    public boolean isTTSServiceUidMatched(int playingUid) {
        return this.mTTSServiceUid != -1 && this.mTTSServiceUid == playingUid;
    }

    private static class H extends Handler {
        private static final int MSG_ID_CHECK_DOWNLOAD_STATUS = 5;
        private static final int MSG_ID_CHECK_IS_ALLOW_FROZEN = 3;
        public static final int MSG_ID_DO_FROZEN = 0;
        private static final int MSG_ID_KEEP_FREEZE_AWAY = 7;
        private static final int MSG_ID_SCREEN_ON_THAW = 6;
        public static final int MSG_ID_STATE_CHANGE = 1;
        private static final int MSG_ID_VIRTUAL_DISPLAY_CHANGE = 4;

        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 0:
                    FrozenAppRecord pi = (FrozenAppRecord) msg.obj;
                    pi.frozenApplication();
                    break;
                case 1:
                    FrozenAppRecord piStateChange = (FrozenAppRecord) msg.obj;
                    piStateChange.handleStateChange();
                    break;
                case 3:
                    FrozenAppRecord allowFrozenAppRecord = (FrozenAppRecord) msg.obj;
                    String reason = "";
                    if (msg.arg1 == 1) {
                        reason = FrozenUtils.UNFREEZE_REASON_MEDIA_KEYCODE_CONTROL;
                    } else if (msg.arg1 == 2) {
                        reason = FrozenUtils.UNFREEZE_REASON_ADD_WINDOW;
                    } else if (msg.arg1 == 3) {
                        reason = FrozenUtils.UNFREEZE_REASON_THAW_REQ_BY_SYSTEM_APP;
                    }
                    if (allowFrozenAppRecord.frozen) {
                        allowFrozenAppRecord.handleThaw(reason);
                        break;
                    }
                    break;
                case 4:
                    FrozenAppRecord virtualDisplayAppRecord = (FrozenAppRecord) msg.obj;
                    boolean add = msg.arg1 == 1;
                    virtualDisplayAppRecord.handleVirtualDisplayChange(add);
                    break;
                case 5:
                    FrozenAppRecord appRecord = (FrozenAppRecord) msg.obj;
                    FrozenQuicker.getInstance().checkDownloadStateFor(appRecord.pkgName, appRecord.uid, appRecord.hasFgService(), true);
                    break;
                case 6:
                    FrozenAppRecord r = (FrozenAppRecord) msg.obj;
                    if (r.frozen) {
                        r.handleThaw("screen_on_fgs");
                        break;
                    }
                    break;
                case 7:
                    FrozenAppRecord keepFreezeAwayAppRecord = (FrozenAppRecord) msg.obj;
                    keepFreezeAwayAppRecord.handleKeepFreezeAwayFor(msg.arg1);
                    break;
            }
        }
    }
}
