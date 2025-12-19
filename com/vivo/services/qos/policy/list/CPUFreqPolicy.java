package com.vivo.services.qos.policy.list;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.util.ArraySet;
import com.android.server.display.color.displayenhance.MTKMFRCController;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.scene.SceneStateManager;
import com.vivo.services.qos.util.DeviceUtils;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.rms.appmng.AppManager;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.Objects;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class CPUFreqPolicy extends BasePolicy implements ISceneListener {
    private static final boolean ACTIVE_SWITCH_SUPPORT_LIMIT;
    private static final boolean BOOST_CPU_SF_SUPPORT;
    private static final boolean INPUTMETHOD_SUPPORT_TOUCH_BOOST;
    private static final String KEY_POWER_SAVE_TYPE = "power_save_type";
    private static final int PEM_MONSTER_MODE = 5;
    private static final int PEM_PERFORMANCE_MODE = 6;
    private static final String TOUCH_BOOST_REASON_INPUTMETHOD = "vivo_inputmethod_touch_boost";
    private boolean mBenchMode;
    private final AbsVivoPerfManager mGameSmallWindowScrollPerf;
    private final AbsVivoPerfManager mHotPerf;
    private final ContentResolver mObserver;
    private final AbsVivoPerfManager mPerf;
    private int mPowerSaveType;
    private final PowerTypeObserver mPowerTypeObserver;
    private static final int[] BOOST_PARA_ALL_CORES = {-267386880, 9, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_1, 4095, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_0, 4095, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_2, 4095, 1082130432, 4095, 1082130688, 4095, 1082130944, 4095};
    private static final int[] LIMIT_PARA_ALL_CORES = {-267386880, 9, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_1, 2400, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_0, 2000, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_2, 2400};
    private static final int[] LIMIT_PARA_ALL_CORES_27_29G = {-267386880, 9, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_1, 2700, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_0, 2000, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_2, 2900};
    private static final int[] BOOST_CPU_MAX_FREQ = {MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_1, 4095, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_0, 4095, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_2, 4095};
    private static final int[] BOOST_CPU_SF_FREQ = {-268172288, 3};
    private static AbsVivoPerfManager sCoreControlPerf = null;
    private static final Uri URI_KEY_POWER_SAVE_TYPE = Settings.System.getUriFor("power_save_type");
    private static final String BENCH_MARK_MODE = "bench_mark_mode";
    private static final Uri URI_BENCH_MARK_MODE = Settings.System.getUriFor(BENCH_MARK_MODE);

    static {
        ArraySet<String> platforms = new ArraySet<>();
        platforms.add("MTK6895");
        platforms.add("MTK6896");
        platforms.add("MTK6985");
        platforms.add("MTK6989");
        platforms.add("SM8650");
        INPUTMETHOD_SUPPORT_TOUCH_BOOST = platforms.contains(DeviceUtils.getPlatform());
        ArraySet<String> limitPlatforms = new ArraySet<>();
        limitPlatforms.add("MTK6989");
        ACTIVE_SWITCH_SUPPORT_LIMIT = limitPlatforms.contains(DeviceUtils.getPlatform());
        ArraySet<String> sfLimitPlatforms = new ArraySet<>();
        sfLimitPlatforms.add("MTK6769");
        sfLimitPlatforms.add("SM4375");
        BOOST_CPU_SF_SUPPORT = sfLimitPlatforms.contains(DeviceUtils.getPlatform());
    }

    public CPUFreqPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
        this.mBenchMode = false;
        this.mPowerSaveType = -1;
        this.mObserver = this.mContext.getContentResolver();
        this.mPowerTypeObserver = new PowerTypeObserver(this.mScheduler);
        this.mPerf = ((VivoFrameworkFactory) Objects.requireNonNull(VivoFrameworkFactory.getFrameworkFactoryImpl())).getVivoPerfManager((Context) null);
        this.mGameSmallWindowScrollPerf = ((VivoFrameworkFactory) Objects.requireNonNull(VivoFrameworkFactory.getFrameworkFactoryImpl())).getVivoPerfManager((Context) null);
        sCoreControlPerf = ((VivoFrameworkFactory) Objects.requireNonNull(VivoFrameworkFactory.getFrameworkFactoryImpl())).getVivoPerfManager((Context) null);
        this.mHotPerf = ((VivoFrameworkFactory) Objects.requireNonNull(VivoFrameworkFactory.getFrameworkFactoryImpl())).getVivoPerfManager((Context) null);
        this.mBenchMode = Settings.System.getInt(this.mObserver, BENCH_MARK_MODE, 0) == 1;
        updatePowerSaveType();
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        QoSManager.getInstance().registerScene(2, this);
        QoSManager.getInstance().registerScene(17, this);
        QoSManager.getInstance().registerScene(1, this);
        if (this.mObserver != null && this.mPowerTypeObserver != null) {
            this.mObserver.registerContentObserver(URI_KEY_POWER_SAVE_TYPE, false, this.mPowerTypeObserver);
            this.mObserver.registerContentObserver(URI_BENCH_MARK_MODE, false, this.mPowerTypeObserver);
        }
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
        QoSManager.getInstance().unRegisterScene(2, this);
        QoSManager.getInstance().unRegisterScene(17, this);
        QoSManager.getInstance().unRegisterScene(1, this);
        if (this.mObserver != null && this.mPowerTypeObserver != null) {
            this.mObserver.unregisterContentObserver(this.mPowerTypeObserver);
            this.mObserver.unregisterContentObserver(this.mPowerTypeObserver);
        }
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
        if (sceneId == 1 && begin && QoSConfigManager.sAppStartFreqSupport) {
            VSlog.d(this.TAG, "activity_switch type: " + type + "  SUPPORT_LIMIT:" + ACTIVE_SWITCH_SUPPORT_LIMIT);
            if (type == 4 && ACTIVE_SWITCH_SUPPORT_LIMIT) {
                if (!isPerfStatus()) {
                    this.mPerf.perfLockAcquire(2000, LIMIT_PARA_ALL_CORES);
                    return;
                } else {
                    this.mPerf.perfLockAcquire(ProcessList.PROTECT_SERVICE_ADJ, LIMIT_PARA_ALL_CORES);
                    return;
                }
            }
            if (type == 2) {
                if (BOOST_CPU_SF_SUPPORT) {
                    this.mPerf.perfLockAcquire(ProcessList.PREVIOUS_APP_ADJ, BOOST_CPU_SF_FREQ);
                }
                if (ACTIVE_SWITCH_SUPPORT_LIMIT) {
                    if (!isPerfStatus()) {
                        this.mHotPerf.perfLockAcquire(2000, LIMIT_PARA_ALL_CORES_27_29G);
                        return;
                    } else {
                        this.mHotPerf.perfHintAsync(4227, "QOS", -1, 4);
                        return;
                    }
                }
                return;
            }
            return;
        }
        if (sceneId == 2) {
            if (SceneStateManager.getInstance().hasState(5) && SceneStateManager.getInstance().hasState(4)) {
                VSlog.d(this.TAG, "Game and smallWindow and Scroll begin:" + begin);
                if (begin) {
                    this.mGameSmallWindowScrollPerf.perfLockAcquire(5000, BOOST_CPU_MAX_FREQ);
                } else {
                    this.mGameSmallWindowScrollPerf.perfLockRelease();
                }
            }
            if (ACTIVE_SWITCH_SUPPORT_LIMIT && begin && type == 1 && !isPerfStatus()) {
                this.mPerf.perfLockRelease();
                this.mHotPerf.perfLockRelease();
            }
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(final int sceneId, final Bundle data) {
        if (data == null) {
            return;
        }
        this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.policy.list.CPUFreqPolicy$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$onSceneStateChange$0(sceneId, data);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onSceneStateChange$0(int sceneId, Bundle data) {
        if (sceneId == 17) {
            inputMethodTouchBoost(data);
        }
    }

    public void disableCoreControl(int duration, int[] list) {
        sCoreControlPerf.perfLockAcquireAsync(duration, list);
    }

    public void boostAppForColdOrWarmStart(String callingPackage, String pkgName, int uid) {
        if (callingPackage != null && !callingPackage.equals(pkgName)) {
            ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(uid, pkgName);
            if ((processInfo == null || !processInfo.hasShownUi()) && this.mPerf != null && "com.android.camera".equals(pkgName) && "PD2327F_EX".equals(DeviceUtils.getModel())) {
                this.mPerf.perfHintAsync(4225, "QOS", -1, 40);
            }
        }
    }

    private void inputMethodTouchBoost(Bundle data) {
        if (this.mPerf == null) {
            return;
        }
        int type = data.getInt(QoSConstants.BUNDLE_KEY_START_TYPE);
        boolean begin = data.getBoolean("begin");
        VSlog.d(this.TAG, "inputMethodTouchBoost: begin=" + begin + " type=" + type + " support= " + INPUTMETHOD_SUPPORT_TOUCH_BOOST);
        if (INPUTMETHOD_SUPPORT_TOUCH_BOOST && type == 1) {
            if (begin) {
                this.mPerf.perfHint(4229, TOUCH_BOOST_REASON_INPUTMETHOD, 300000, 11);
            } else {
                this.mPerf.perfLockRelease();
            }
        }
    }

    private boolean isPerfStatus() {
        return this.mPowerSaveType == 5 || this.mPowerSaveType == 6 || this.mBenchMode;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updatePowerSaveType() {
        int power_save_type = Settings.System.getInt(this.mObserver, "power_save_type", -1);
        VSlog.i(this.TAG, "updatePowerSaveType " + power_save_type);
        if (power_save_type != this.mPowerSaveType) {
            this.mPowerSaveType = power_save_type;
        }
    }

    private class PowerTypeObserver extends ContentObserver {
        public PowerTypeObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (CPUFreqPolicy.URI_KEY_POWER_SAVE_TYPE.equals(uri)) {
                CPUFreqPolicy.this.updatePowerSaveType();
            } else if (CPUFreqPolicy.URI_BENCH_MARK_MODE.equals(uri)) {
                CPUFreqPolicy.this.mBenchMode = Settings.System.getInt(CPUFreqPolicy.this.mObserver, CPUFreqPolicy.BENCH_MARK_MODE, 0) == 1;
            }
        }
    }
}
