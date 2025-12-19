package com.vivo.services.qos.policy.list;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.telephony.TelephonyManager;
import android.view.MotionEvent;
import com.android.server.am.frozen.state.WorkingStateManager;
import com.android.server.display.color.displayenhance.MTKMFRCController;
import com.android.server.net.watchlist.vivonetevolve.vpn.VivoVpnProtector$$ExternalSyntheticLambda0;
import com.vivo.services.qos.QoSCoreThread;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.policy.list.Dex2oatPolicy;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.scene.SceneStateManager;
import com.vivo.services.qos.scene.list.CompileScene;
import com.vivo.services.qos.util.QoSUtils;
import com.vivo.services.rms.Platform;
import com.vivo.services.vboost.utils.CpuInfoUtils;
import java.io.BufferedReader;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class Dex2oatPolicy extends BasePolicy implements ISceneListener, WorkingStateManager.StateChangeListener {
    public static final int BACKGROUND = 1;
    private static final int CHECK_COUNT = 5;
    public static final String CPUSET_DEX2OAT_BACKGROUND = "/dev/cpuset/dex2oat/background";
    public static final String CPUSET_DEX2OAT_BOOTCOMPLETE = "/dev/cpuset/dex2oat/bootcomplete";
    public static final int FOREGROUND = 4;
    public static final int H_BACKGROUND = 2;
    public static final int L_BACKGROUND = 0;
    public static final int L_FOREGROUND = 3;
    private static final String PHONE_STATE = "android.intent.action.PHONE_STATE";
    private static final int SENSIBLE_SCENES_MASK = 646;
    private static final int SPECIAL_SCENE_ID_APP_TELEPHONE = 128;
    private static final int SPECIAL_SCENE_ID_AUDIO = 2;
    private static final int SPECIAL_SCENE_ID_CAMERA_OPEN = 256;
    private static final int SPECIAL_SCENE_ID_DOWNLOAD = 16;
    private static final int SPECIAL_SCENE_ID_FACE_UNLOCK = 2048;
    private static final int SPECIAL_SCENE_ID_FINGER_UNLOCK = 4096;
    private static final int SPECIAL_SCENE_ID_GAME = 1024;
    private static final int SPECIAL_SCENE_ID_HIGH_CONCURRENCY = 1;
    private static final int SPECIAL_SCENE_ID_MOTION_EVENT = 8192;
    private static final int SPECIAL_SCENE_ID_NAVIGATION = 32;
    private static final int SPECIAL_SCENE_ID_RECORD = 8;
    private static final int SPECIAL_SCENE_ID_SCROLL = 512;
    private static final int SPECIAL_SCENE_ID_TELEPHONE = 64;
    private static final int SPECIAL_SCENE_ID_VIDEO = 4;
    private static final int mPerfDuration = 120000;
    private static int sUserSensitiveSceneMask;
    private boolean isLimitFrequency;
    private final ArrayList<String> mAudioPackageNames;
    private Map<Integer, String> mCGroupToCpus;
    private final Dex2OatCGroup mDex2OatBackgroundPolicy;
    private final Dex2OatCGroup mDex2OatBootCompletePolicy;
    private ArrayList<Dex2OatCGroup> mDex2OatCGroups;
    private final Object mLock;
    private final AbsVivoPerfManager mPerf;
    private PhoneStateReceiver mPhoneStateReceiver;
    private final ArrayList<String> mRecordPackageNames;
    private boolean mScenesRegistered;
    private int mScreenState;
    private TelephonyManager mTelephoneManager;
    private String mTopPkgName;
    private int mUserScenes;
    private final ArrayList<String> mVideoPackageNames;
    private static final long GAP_TIME = SystemProperties.getLong("sys.vivo.dex2oat.time", 1000);
    private static final int[] mPolicyGroup = {1, 2, 4, 5, 6};
    private static final int[] LIMIT_BIG_CORES_MIDDLE_PLATFORM = {MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_1, 1800};
    private static final int[] LIMIT_BIG_CORES_HIGH_PLATFORM = {MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_1, 1500};
    private static final ArrayList<String> mAppTelephoneApp = new ArrayList<>();
    private static int highConcurrencyCount = 0;
    private static long sLastSpecialSceneTime = 0;

    static {
        mAppTelephoneApp.add("com.tencent.mm");
        mAppTelephoneApp.add("com.tencent.mobileqq");
        mAppTelephoneApp.add("com.systec.umeeting");
        mAppTelephoneApp.add("com.alibaba.android.rimet");
        mAppTelephoneApp.add("com.tencent.wework");
        mAppTelephoneApp.add("com.sie.mp");
        sUserSensitiveSceneMask = 8385;
    }

    public Dex2oatPolicy(int policyId, String policyName, Context context) throws IOException {
        super(policyId, policyName, context);
        this.mLock = new Object();
        this.mAudioPackageNames = new ArrayList<>();
        this.mRecordPackageNames = new ArrayList<>();
        this.mVideoPackageNames = new ArrayList<>();
        this.mDex2OatCGroups = new ArrayList<>();
        this.mUserScenes = 0;
        this.mScenesRegistered = false;
        this.isLimitFrequency = false;
        this.mTopPkgName = null;
        this.mScreenState = 2;
        this.mTelephoneManager = null;
        this.mPhoneStateReceiver = null;
        this.mCGroupToCpus = new HashMap();
        setScheduler(new H(QoSCoreThread.getInstance().getLooper()));
        initCgroupConfigs();
        int i = 4;
        this.mDex2OatBootCompletePolicy = new Dex2OatCGroup(3, i, CPUSET_DEX2OAT_BOOTCOMPLETE, "Dex2OatBootCompletePolicy") { // from class: com.vivo.services.qos.policy.list.Dex2oatPolicy.1
            @Override // com.vivo.services.qos.policy.list.Dex2oatPolicy.Dex2OatCGroup
            public void computeMaxMinCGroupPolicy() {
                if (hasState(4096)) {
                    this.mMaxPolicy = 4;
                    this.mMinPolicy = 4;
                    return;
                }
                if (hasState(512)) {
                    this.mMaxPolicy = 4;
                    this.mMinPolicy = 4;
                } else if (hasState(6)) {
                    this.mMaxPolicy = 4;
                    this.mMinPolicy = 3;
                } else if (hasState(128)) {
                    this.mMaxPolicy = 4;
                    this.mMinPolicy = 1;
                } else {
                    this.mMaxPolicy = 4;
                    this.mMinPolicy = 3;
                }
            }
        };
        this.mDex2OatBackgroundPolicy = new Dex2OatCGroup(1, i, CPUSET_DEX2OAT_BACKGROUND, "Dex2OatBackgroundPolicy") { // from class: com.vivo.services.qos.policy.list.Dex2oatPolicy.2
            @Override // com.vivo.services.qos.policy.list.Dex2oatPolicy.Dex2OatCGroup
            public void computeMaxMinCGroupPolicy() {
                if (hasState(16384)) {
                    this.mMaxPolicy = 4;
                    this.mMinPolicy = 1;
                    return;
                }
                if (hasState(128)) {
                    this.mMaxPolicy = 4;
                    this.mMinPolicy = 1;
                    return;
                }
                if (hasState(256)) {
                    this.mMaxPolicy = 3;
                    this.mMinPolicy = 1;
                } else if (hasState(16)) {
                    this.mMaxPolicy = 3;
                    this.mMinPolicy = 0;
                } else if (hasState(8192)) {
                    this.mMaxPolicy = 1;
                    this.mMinPolicy = 0;
                } else {
                    this.mMaxPolicy = 4;
                    this.mMinPolicy = 1;
                }
            }
        };
        this.mDex2OatCGroups.add(this.mDex2OatBootCompletePolicy);
        this.mDex2OatCGroups.add(this.mDex2OatBackgroundPolicy);
        this.mPerf = ((VivoFrameworkFactory) Objects.requireNonNull(VivoFrameworkFactory.getFrameworkFactoryImpl())).getVivoPerfManager((Context) null);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        this.mTelephoneManager = (TelephonyManager) this.mContext.getSystemService("phone");
        setUserScene(2, SceneStateManager.getInstance().hasState(6));
        setUserScene(4, SceneStateManager.getInstance().hasState(7));
        setUserScene(8, SceneStateManager.getInstance().hasState(16));
        setUserScene(32, SceneStateManager.getInstance().hasState(11));
        if (QoSConfigManager.DEBUG) {
            registerScenesAndReceivers();
        }
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
        unregisterScenesAndReceivers();
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        pw.println("Dex2oat Scene Information:");
        pw.println("SceneRegistered=" + this.mScenesRegistered);
        pw.println("compiling=" + isCompiling());
        pw.println("mDex2OatCGroups={\n" + ((String) this.mDex2OatCGroups.stream().map(new Function() { // from class: com.vivo.services.qos.policy.list.Dex2oatPolicy$$ExternalSyntheticLambda0
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return ((Dex2oatPolicy.Dex2OatCGroup) obj).toString();
            }
        }).collect(Collectors.joining("\n"))) + "}");
        pw.println("compileScenes=" + ((String) this.mDex2OatCGroups.stream().map(new Function() { // from class: com.vivo.services.qos.policy.list.Dex2oatPolicy$$ExternalSyntheticLambda1
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return ((Dex2oatPolicy.Dex2OatCGroup) obj).getCurrentScenes();
            }
        }).collect(Collectors.joining(", "))));
        pw.println("mTopPkgName=" + this.mTopPkgName);
        pw.println("isLimitFrequency=" + this.isLimitFrequency);
        pw.println("screen=" + (this.mScreenState == 2 ? "ON" : "OFF"));
        pw.println("camera=" + (hasUserScene(256) ? "ON" : "OFF"));
        pw.println("userScenes=" + getUserSceneString(this.mUserScenes));
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int qosSceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, " scene change qosSceneId = " + qosSceneId + " begin = " + begin + " pkgName = " + pkgName);
        }
        if (qosSceneId == 6) {
            if ("audio".equals(reason)) {
                notifyAudioSceneChange(pkgName, begin);
                return;
            } else {
                notifyRecordSceneChange(pkgName, begin);
                return;
            }
        }
        if (qosSceneId == 7) {
            notifyVideoSceneChange(pkgName, begin);
            return;
        }
        if (qosSceneId == 11) {
            notifyNavigationSceneChange(begin);
        } else {
            if (qosSceneId == 2 && type == 0) {
                return;
            }
            notifyHighConcurrencySceneChange(qosSceneId, begin, type);
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }

    @Override // com.android.server.am.frozen.state.WorkingStateManager.StateChangeListener
    public void onStateChanged(int model, int state, int uid) {
    }

    @Override // com.android.server.am.frozen.state.WorkingStateManager.StateChangeListener
    public void onStateChanged(int model, int state, int uid, int pid) {
    }

    @Override // com.android.server.am.frozen.state.WorkingStateManager.StateChangeListener
    public void onStateChanged(final int model, final int state, int uid, String pkgName) {
        this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.policy.list.Dex2oatPolicy$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$onStateChanged$2(model, state);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onStateChanged$2(int model, int state) {
        if (model == 8) {
            notifyDownloadSceneChange(state == 1);
        }
    }

    public void notifyDex2oatScene(int optId, boolean start) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, "notifyDex2oatScene  optId:" + getToString(optId) + "  start:" + start);
        }
        if (start) {
            this.mScheduler.removeMessages(3);
            registerScenesAndReceivers();
        }
        int priority = getPriorityClassForScene(optId);
        if (priority <= 40) {
            this.mDex2OatBackgroundPolicy.notifyDex2oatScene(optId, start);
        } else {
            this.mDex2OatBootCompletePolicy.notifyDex2oatScene(optId, start);
        }
        if (start) {
            tryLimitFrequencyOrRelease();
            if (!this.mScheduler.hasMessages(2)) {
                this.mScheduler.sendMessageDelayed(this.mScheduler.obtainMessage(2), 1500L);
                return;
            } else {
                VSlog.d(this.TAG, "already has MSG_TRY_QOS_SPEEDUP, skip");
                return;
            }
        }
        if (!isCompiling()) {
            this.mScheduler.removeMessages(1);
            this.mScheduler.removeMessages(2);
            this.mScheduler.sendMessageDelayed(this.mScheduler.obtainMessage(3), 3000L);
        }
    }

    public void notifyTopAppChangeIfNeed(String pkgName) {
        if (pkgName != null && !pkgName.equals(this.mTopPkgName)) {
            this.mTopPkgName = pkgName;
        }
    }

    public void notifyScreenState(int state) {
        if (this.mScreenState == state) {
            return;
        }
        this.mScreenState = state;
        if (this.mScreenState == 2 && this.isLimitFrequency) {
            this.mPerf.perfLockRelease();
            this.isLimitFrequency = false;
        }
    }

    public void notifyInputEvent(MotionEvent ev) {
        boolean enter = ev.getAction() == 0;
        setUserScene(8192, enter);
        notifySpecialSceneChange(8192, enter);
    }

    public void notifyCompileState(boolean start) {
        VSlog.w(this.TAG, "notifyCompileState deprecated");
    }

    public void notifyChangeMaxMinPolicy(int optId, int maxPolicy, int minPolicy) {
        int priority = getPriorityClassForScene(optId);
        VSlog.v(this.TAG, "changeMaxMinPolicy " + getToString(optId) + " priority = " + priority + " maxPolicy = " + maxPolicy + " minPolicy = " + minPolicy);
        if (priority <= 40) {
            this.mDex2OatBackgroundPolicy.setMinMaxPolicy(minPolicy, maxPolicy);
        } else {
            this.mDex2OatBootCompletePolicy.setMinMaxPolicy(minPolicy, maxPolicy);
        }
    }

    private boolean onlyHasDexoptScene(final int dexoptSceneId) {
        return this.mDex2OatCGroups.stream().map(new Function() { // from class: com.vivo.services.qos.policy.list.Dex2oatPolicy$$ExternalSyntheticLambda2
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return Boolean.valueOf(((Dex2oatPolicy.Dex2OatCGroup) obj).hasState(dexoptSceneId));
            }
        }).anyMatch(new Predicate() { // from class: com.vivo.services.qos.policy.list.Dex2oatPolicy$$ExternalSyntheticLambda3
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return ((Boolean) obj).booleanValue();
            }
        }) && this.mDex2OatCGroups.stream().map(new Function() { // from class: com.vivo.services.qos.policy.list.Dex2oatPolicy$$ExternalSyntheticLambda4
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return Boolean.valueOf(((Dex2oatPolicy.Dex2OatCGroup) obj).hasState(~dexoptSceneId));
            }
        }).noneMatch(new Predicate() { // from class: com.vivo.services.qos.policy.list.Dex2oatPolicy$$ExternalSyntheticLambda5
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return ((Boolean) obj).booleanValue();
            }
        });
    }

    private void tryLimitFrequencyOrRelease() {
        if (this.mDex2OatCGroups.stream().map(new Function() { // from class: com.vivo.services.qos.policy.list.Dex2oatPolicy$$ExternalSyntheticLambda8
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return Boolean.valueOf(((Dex2oatPolicy.Dex2OatCGroup) obj).hasSensibleDexoptScenes());
            }
        }).anyMatch(new Predicate() { // from class: com.vivo.services.qos.policy.list.Dex2oatPolicy$$ExternalSyntheticLambda9
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return ((Boolean) obj).booleanValue();
            }
        })) {
            if (this.isLimitFrequency) {
                this.mPerf.perfLockRelease();
                this.isLimitFrequency = false;
                return;
            }
            return;
        }
        if (this.mScreenState == 1 && onlyHasDexoptScene(257)) {
            if (!this.isLimitFrequency) {
                if (Platform.isHighPerfDevice()) {
                    this.mPerf.perfLockAcquireAsync(mPerfDuration, LIMIT_BIG_CORES_HIGH_PLATFORM);
                    this.isLimitFrequency = true;
                    return;
                } else {
                    if (Platform.isMiddlePerfDevice()) {
                        this.mPerf.perfLockAcquireAsync(mPerfDuration, LIMIT_BIG_CORES_MIDDLE_PLATFORM);
                        this.isLimitFrequency = true;
                        return;
                    }
                    return;
                }
            }
            return;
        }
        if (this.isLimitFrequency) {
            this.mPerf.perfLockRelease();
            this.isLimitFrequency = false;
        }
    }

    public static int getPriorityClassForScene(int optId) {
        switch (optId) {
            case 1:
            case 8:
            case 16:
            case 32:
            case 64:
            case 128:
            case 256:
            case 1024:
            case 8192:
            case 16384:
                return 40;
            case 2:
            case 4:
            case 512:
            case 2048:
                return 60;
            case 4096:
                return 100;
            default:
                return -1;
        }
    }

    private boolean computeAppTelephoneScene() {
        boolean audioTelephone = false;
        boolean videoTelephone = false;
        boolean lastTelephone = hasUserScene(128);
        synchronized (this.mLock) {
            if (hasUserScene(2)) {
                Iterator<String> it = mAppTelephoneApp.iterator();
                while (it.hasNext()) {
                    String pkgName = it.next();
                    if (this.mAudioPackageNames.contains(pkgName) && (this.mRecordPackageNames.contains(pkgName) || hasUserScene(8))) {
                        audioTelephone = true;
                        break;
                    }
                }
            }
            if (hasUserScene(4)) {
                Iterator<String> it2 = mAppTelephoneApp.iterator();
                while (it2.hasNext()) {
                    String pkgName2 = it2.next();
                    if (this.mVideoPackageNames.contains(pkgName2) && hasUserScene(256) && (this.mRecordPackageNames.contains(pkgName2) || hasUserScene(8))) {
                        videoTelephone = true;
                        break;
                    }
                }
            }
        }
        setUserScene(128, audioTelephone || videoTelephone);
        return lastTelephone == hasUserScene(128);
    }

    private void computeTelephoneScene() {
        if (this.mTelephoneManager != null) {
            switch (this.mTelephoneManager.getCallState()) {
                case 0:
                    setUserScene(64, false);
                    break;
                case 1:
                case 2:
                    setUserScene(64, true);
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyTelephoneSceneChange(boolean enter) {
        setUserScene(64, enter);
        notifySpecialSceneChange(64, enter);
    }

    private void notifyAudioSceneChange(String pkgName, boolean enter) {
        if (pkgName == null) {
            return;
        }
        boolean lastAudioScene = hasUserScene(2);
        synchronized (this.mLock) {
            if (this.mAudioPackageNames.contains(pkgName) == enter) {
                return;
            }
            if (enter) {
                this.mAudioPackageNames.add(pkgName);
            } else {
                this.mAudioPackageNames.remove(pkgName);
            }
            setUserScene(2, !this.mAudioPackageNames.isEmpty());
            boolean isAudioSceneChange = lastAudioScene != hasUserScene(2);
            boolean isTelephoneSceneChange = computeAppTelephoneScene();
            if (isAudioSceneChange || isTelephoneSceneChange) {
                int changeSceneId = (isAudioSceneChange ? 2 : 0) | (isTelephoneSceneChange ? 64 : 0);
                notifySpecialSceneChange(changeSceneId, enter);
            }
        }
    }

    private void notifyRecordSceneChange(String pkgName, boolean enter) {
        if (pkgName == null) {
            return;
        }
        synchronized (this.mLock) {
            setUserScene(8, enter);
            if (this.mRecordPackageNames.contains(pkgName) == enter) {
                return;
            }
            if (enter) {
                this.mRecordPackageNames.add(pkgName);
            } else {
                this.mRecordPackageNames.remove(pkgName);
            }
            boolean isTelephoneSceneChange = computeAppTelephoneScene();
            if (isTelephoneSceneChange) {
                notifySpecialSceneChange(64, enter);
            }
        }
    }

    private void notifyVideoSceneChange(String pkgName, boolean enter) {
        if (pkgName == null) {
            return;
        }
        boolean lastVideoScene = hasUserScene(4);
        synchronized (this.mLock) {
            if (this.mVideoPackageNames.contains(pkgName) == enter) {
                return;
            }
            if (enter) {
                this.mVideoPackageNames.add(pkgName);
            } else {
                this.mVideoPackageNames.remove(pkgName);
            }
            setUserScene(4, !this.mVideoPackageNames.isEmpty());
            boolean isVideoSceneChange = lastVideoScene != hasUserScene(4);
            boolean isTelephoneSceneChange = computeAppTelephoneScene();
            if (isVideoSceneChange || isTelephoneSceneChange) {
                int changeSceneId = (isVideoSceneChange ? 4 : 0) | (isTelephoneSceneChange ? 64 : 0);
                notifySpecialSceneChange(changeSceneId, enter);
            }
        }
    }

    private void notifyNavigationSceneChange(boolean enter) {
        if (hasUserScene(32) == enter) {
            return;
        }
        setUserScene(32, enter);
        notifySpecialSceneChange(32, enter);
    }

    private void notifyHighConcurrencySceneChange(int qosSceneId, boolean enter, int type) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, "notifyHighConcurrencySceneChange, scene = " + qosSceneId + ", enter = " + enter + " highConcurrencyCount = " + highConcurrencyCount + ", Compiling = " + isCompiling());
        }
        if (qosSceneId == 8 && type == 0) {
            if (hasUserScene(256) == enter) {
                return;
            } else {
                setUserScene(256, enter);
            }
        }
        if (qosSceneId == 2) {
            if (hasUserScene(512) == enter) {
                return;
            } else {
                setUserScene(512, enter);
            }
        }
        if (enter) {
            highConcurrencyCount++;
        } else {
            highConcurrencyCount--;
        }
        setUserScene(1, highConcurrencyCount > 0);
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, "notifyHighConcurrencySceneChange, highConcurrencyCount = " + highConcurrencyCount);
        }
        notifySpecialSceneChange(1, hasUserScene(1));
    }

    private void notifyDownloadSceneChange(boolean enter) {
        if (hasUserScene(16) == enter) {
            return;
        }
        setUserScene(16, enter);
        notifySpecialSceneChange(16, enter);
    }

    private void notifySpecialSceneChange(final int sceneId, final boolean enter) {
        if ((sUserSensitiveSceneMask & sceneId) == 0) {
            if (QoSConfigManager.DEBUG) {
                VSlog.d(this.TAG, "scene " + getUserSceneString(sceneId) + " not in UserSensitiveScenes " + getUserSceneString(sUserSensitiveSceneMask));
            }
        } else {
            sLastSpecialSceneTime = SystemClock.elapsedRealtime();
            this.mDex2OatCGroups.stream().filter(new Predicate() { // from class: com.vivo.services.qos.policy.list.Dex2oatPolicy$$ExternalSyntheticLambda12
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return ((Dex2oatPolicy.Dex2OatCGroup) obj).isActive();
                }
            }).forEach(new Consumer() { // from class: com.vivo.services.qos.policy.list.Dex2oatPolicy$$ExternalSyntheticLambda13
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    ((Dex2oatPolicy.Dex2OatCGroup) obj).notifySpecialSceneChange(sceneId, enter);
                }
            });
        }
    }

    private void setUserScene(int sceneId, boolean val) {
        if (val) {
            this.mUserScenes |= sceneId;
        } else {
            this.mUserScenes &= ~sceneId;
        }
    }

    private boolean hasUserScene(int userScene) {
        return (this.mUserScenes & userScene) != 0;
    }

    private void registerReceivers() {
        try {
            this.mPhoneStateReceiver = new PhoneStateReceiver();
            IntentFilter intentFilter = new IntentFilter();
            intentFilter.addAction(PHONE_STATE);
            this.mContext.registerReceiver(this.mPhoneStateReceiver, intentFilter, 2);
        } catch (Exception e) {
            VSlog.e(this.TAG, "registerReceiver failed!!!", e);
        }
    }

    private void registerScenesAndReceivers() {
        if (this.mScenesRegistered) {
            return;
        }
        setUserScene(2, SceneStateManager.getInstance().hasState(6));
        setUserScene(4, SceneStateManager.getInstance().hasState(7));
        setUserScene(8, SceneStateManager.getInstance().hasState(16));
        boolean hasNavigationScene = SceneStateManager.getInstance().hasState(11);
        setUserScene(32, hasNavigationScene);
        notifyNavigationSceneChange(hasNavigationScene);
        boolean isCameraScene = SceneStateManager.getInstance().hasState(8);
        if (isCameraScene) {
            VSlog.d(this.TAG, "in camera scene, notifyHighConcurrencySceneChange");
            notifyHighConcurrencySceneChange(8, true, -1);
        }
        boolean isGaming = SceneStateManager.getInstance().hasState(4);
        if (isGaming) {
            VSlog.d(this.TAG, "in game scene, notifyHighConcurrencySceneChange");
            notifyHighConcurrencySceneChange(4, true, -1);
        }
        QoSManager.getInstance().registerScene(2, this);
        QoSManager.getInstance().registerScene(4, this);
        QoSManager.getInstance().registerScene(8, this);
        QoSManager.getInstance().registerScene(12, this);
        QoSManager.getInstance().registerScene(13, this);
        QoSManager.getInstance().registerScene(6, this);
        QoSManager.getInstance().registerScene(7, this);
        QoSManager.getInstance().registerScene(11, this);
        WorkingStateManager.getInstance().registerListener(this);
        computeTelephoneScene();
        computeAppTelephoneScene();
        registerReceivers();
        this.mScenesRegistered = true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void unregisterScenesAndReceivers() {
        QoSManager.getInstance().unRegisterScene(2, this);
        QoSManager.getInstance().unRegisterScene(4, this);
        QoSManager.getInstance().unRegisterScene(8, this);
        QoSManager.getInstance().unRegisterScene(12, this);
        QoSManager.getInstance().unRegisterScene(13, this);
        QoSManager.getInstance().unRegisterScene(6, this);
        QoSManager.getInstance().unRegisterScene(7, this);
        QoSManager.getInstance().unRegisterScene(11, this);
        WorkingStateManager.getInstance().unregisterListener(this);
        if (this.mPhoneStateReceiver != null) {
            try {
                this.mContext.unregisterReceiver(this.mPhoneStateReceiver);
            } catch (IllegalArgumentException e) {
                VSlog.e(this.TAG, "already unregistered", e);
            }
            this.mPhoneStateReceiver = null;
        }
        this.mScenesRegistered = false;
    }

    private boolean isCompiling() {
        return this.mDex2OatCGroups.stream().map(new Function() { // from class: com.vivo.services.qos.policy.list.Dex2oatPolicy$$ExternalSyntheticLambda10
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return Boolean.valueOf(((Dex2oatPolicy.Dex2OatCGroup) obj).isActive());
            }
        }).anyMatch(new Predicate() { // from class: com.vivo.services.qos.policy.list.Dex2oatPolicy$$ExternalSyntheticLambda11
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return ((Boolean) obj).booleanValue();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean hasUserSensitiveScene() {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, "scene " + getUserSceneString(this.mUserScenes) + " UserSensitiveScenes " + getUserSceneString(sUserSensitiveSceneMask));
        }
        return (this.mUserScenes & sUserSensitiveSceneMask) != 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean specialSceneInGapTime() {
        if (SystemClock.elapsedRealtime() - sLastSpecialSceneTime < GAP_TIME) {
            return true;
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkSwitchCGroup() {
        this.mDex2OatCGroups.forEach(new Consumer() { // from class: com.vivo.services.qos.policy.list.Dex2oatPolicy$$ExternalSyntheticLambda6
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                ((Dex2oatPolicy.Dex2OatCGroup) obj).checkAndSetDex2oatCGroup();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void tryQoSSpeedUpIfNeed() throws IOException {
        Iterator<Dex2OatCGroup> it = this.mDex2OatCGroups.iterator();
        while (it.hasNext()) {
            Dex2OatCGroup cgroup = it.next();
            if (cgroup.hasSensibleDexoptScenes()) {
                for (int pid : cgroup.readDex2oatCgroupProcs()) {
                    QoSUtils.setQoSNative(pid, 16, 1, 1);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void resetHighConcurrency() {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, "3s without dex2oat,  resetHighConcurrency " + highConcurrencyCount + ", camera= " + hasUserScene(256) + " scroll= " + hasUserScene(512) + " telephone= " + hasUserScene(192));
        }
        highConcurrencyCount = 0;
        setUserScene(this.mUserScenes, false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getToString(int optId) {
        switch (optId) {
            case 1:
            case 64:
                return CompileScene.ReasonMapping.REASON_BG_DEXOPT;
            case 2:
                return CompileScene.ReasonMapping.REASON_INSTALL;
            case 4:
                return "install-replace";
            case 8:
                return "tinker";
            case 16:
                return CompileScene.ReasonMapping.REASON_START_APP;
            case 32:
                return "daytime_upgrade";
            case 128:
                return CompileScene.ReasonMapping.REASON_PRE_REBOOT_DEXOPT;
            case 256:
                return CompileScene.ReasonMapping.REASON_SCREEN_OFF;
            case 512:
                return "install-easyshare";
            case 1024:
                return "boot";
            case 2048:
                return "background_silence";
            case 4096:
                return CompileScene.ReasonMapping.REASON_BOOT_AFTER_OTA;
            case 8192:
                return CompileScene.ReasonMapping.REASON_DEXOPT_AFTER_EASY_SHARE;
            case 16384:
                return CompileScene.ReasonMapping.REASON_ON_DEMAND;
            default:
                return "unknown";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getUserSceneString(int scene) {
        StringBuilder userSceneStrings = new StringBuilder(32);
        if ((scene & 1) != 0) {
            userSceneStrings.append("HighConcurrency ");
        }
        if ((scene & 2) != 0) {
            userSceneStrings.append("AudioScene ");
        }
        if ((scene & 4) != 0) {
            userSceneStrings.append("VideoScene ");
        }
        if ((scene & 8) != 0) {
            userSceneStrings.append("Record ");
        }
        if ((scene & 32) != 0) {
            userSceneStrings.append("NavigationScene ");
        }
        if ((scene & 64) != 0) {
            userSceneStrings.append("TelephoneScene ");
        }
        if ((scene & 128) != 0) {
            userSceneStrings.append("AppTelephoneScene ");
        }
        if ((scene & 16) != 0) {
            userSceneStrings.append("DownloadScene ");
        }
        if ((scene & 8192) != 0) {
            userSceneStrings.append("MotionEvent ");
        }
        if ((scene & 4096) != 0) {
            userSceneStrings.append("FingerUnlock ");
        }
        if ((scene & 2048) != 0) {
            userSceneStrings.append("FaceUnlock ");
        }
        if ((scene & 512) != 0) {
            userSceneStrings.append("Scroll ");
        }
        if ((scene & 1024) != 0) {
            userSceneStrings.append("Game ");
        }
        if ((scene & 256) != 0) {
            userSceneStrings.append("Camera ");
        }
        return userSceneStrings.toString();
    }

    private void initCgroupConfigs() throws IOException {
        int[] policies = {0, 1, 2, 3, 4};
        for (int policy : policies) {
            String srcPath = null;
            switch (policy) {
                case 0:
                    srcPath = CpuInfoUtils.CPU_SET_NODE_L_BACKGROUND;
                    break;
                case 1:
                    srcPath = CpuInfoUtils.CPU_SET_NODE_BACKGROUND;
                    break;
                case 2:
                    srcPath = CpuInfoUtils.CPU_SET_NODE_H_BACKGROUND;
                    break;
                case 3:
                    srcPath = CpuInfoUtils.CPU_SET_NODE_L_FOREGROUND;
                    break;
                case 4:
                    srcPath = "/dev/cpuset/foreground/cpus";
                    break;
            }
            if (srcPath != null) {
                try {
                    BufferedReader br = new BufferedReader(new FileReader(srcPath));
                    try {
                        String value = br.readLine();
                        this.mCGroupToCpus.put(Integer.valueOf(policy), value);
                        br.close();
                    } catch (Throwable th) {
                        try {
                            br.close();
                        } catch (Throwable th2) {
                            th.addSuppressed(th2);
                        }
                        throw th;
                    }
                } catch (IOException e) {
                    VSlog.e(this.TAG, "Failed to read " + srcPath, e);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    final class PhoneStateReceiver extends BroadcastReceiver {
        private PhoneStateReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent != null) {
                Dex2oatPolicy.this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.policy.list.Dex2oatPolicy$PhoneStateReceiver$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$onReceive$0();
                    }
                });
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onReceive$0() {
            if (Dex2oatPolicy.this.mTelephoneManager != null) {
                switch (Dex2oatPolicy.this.mTelephoneManager.getCallState()) {
                    case 0:
                        Dex2oatPolicy.this.notifyTelephoneSceneChange(false);
                        break;
                    case 1:
                    case 2:
                        Dex2oatPolicy.this.notifyTelephoneSceneChange(true);
                        break;
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    abstract class Dex2OatCGroup {
        protected final String mCgroupCpusPath;
        protected final String mCgroupPath;
        protected final String mId;
        protected int mLastPolicy;
        protected int mMaxPolicy;
        protected int mMinPolicy;
        protected int mScenes = 0;
        protected Map<Integer, Integer> mScenesCount = new HashMap();

        public abstract void computeMaxMinCGroupPolicy();

        public Dex2OatCGroup(int minPolicy, int maxPolicy, String cgroupPath, String id) {
            checkPolicy(minPolicy);
            checkPolicy(maxPolicy);
            this.mMinPolicy = minPolicy;
            this.mMaxPolicy = maxPolicy;
            this.mLastPolicy = maxPolicy;
            this.mCgroupPath = cgroupPath;
            this.mCgroupCpusPath = cgroupPath + "/cpus";
            this.mId = id;
        }

        public void notifySpecialSceneChange(int sceneId, boolean enter) {
            VSlog.d(Dex2oatPolicy.this.TAG, getId() + " notifySpecialSceneChange: " + Dex2oatPolicy.this.getUserSceneString(sceneId) + " enter: " + enter + " Active: " + isActive());
            if (!isActive()) {
                return;
            }
            if (!enter) {
                Dex2oatPolicy.this.mScheduler.removeMessages(1);
                Dex2oatPolicy.this.mScheduler.sendMessageDelayed(Dex2oatPolicy.this.mScheduler.obtainMessage(1), Dex2oatPolicy.GAP_TIME);
            } else {
                checkAndSetDex2oatCGroup();
            }
        }

        public void notifyDex2oatScene(int optId, boolean start) {
            int curCount = this.mScenesCount.getOrDefault(Integer.valueOf(optId), 0).intValue() + (start ? 1 : -1);
            if (curCount < 0) {
                VSlog.e(Dex2oatPolicy.this.TAG, "Failed to notifyDex2oatScene " + Dex2oatPolicy.this.getToString(optId) + " not started");
                return;
            }
            this.mScenesCount.put(Integer.valueOf(optId), Integer.valueOf(curCount));
            this.mScenes = (this.mScenes & (~optId)) | (curCount > 0 ? optId : 0);
            if (start) {
                computeMaxMinCGroupPolicy();
                checkAndSetDex2oatCGroup();
            }
        }

        public void checkAndSetDex2oatCGroup() {
            if (!Dex2oatPolicy.this.hasUserSensitiveScene() && !Dex2oatPolicy.this.specialSceneInGapTime()) {
                setDex2oatCgroupWithPolicy(this.mMaxPolicy);
                return;
            }
            setDex2oatCgroupWithPolicy(this.mMinPolicy);
            Dex2oatPolicy.this.mScheduler.removeMessages(1);
            Dex2oatPolicy.this.mScheduler.sendMessageDelayed(Dex2oatPolicy.this.mScheduler.obtainMessage(1), Dex2oatPolicy.GAP_TIME);
        }

        public boolean setDex2oatCgroupWithPolicy(int policy) {
            int policy2 = policy <= this.mMinPolicy ? this.mMinPolicy : Math.min(policy, this.mMaxPolicy);
            if (this.mLastPolicy == policy2) {
                VSlog.d(Dex2oatPolicy.this.TAG, "set policy " + lambda$checkPolicy$1(policy2) + " is same, return");
                return true;
            }
            String cgroupCpus = (String) Dex2oatPolicy.this.mCGroupToCpus.get(Integer.valueOf(policy2));
            if (cgroupCpus == null) {
                VSlog.d(Dex2oatPolicy.this.TAG, "setDex2oatCgroupWithPolicy failed. Unknown policy: " + lambda$checkPolicy$1(policy2) + ". Support: " + ((String) Dex2oatPolicy.this.mCGroupToCpus.keySet().stream().map(new Function() { // from class: com.vivo.services.qos.policy.list.Dex2oatPolicy$Dex2OatCGroup$$ExternalSyntheticLambda1
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return this.f$0.lambda$setDex2oatCgroupWithPolicy$0((Integer) obj);
                    }
                }).collect(Collectors.joining(", "))));
                return false;
            }
            if (!writeDex2oatCgroupCpus(cgroupCpus, this.mCgroupCpusPath)) {
                return false;
            }
            this.mLastPolicy = policy2;
            return true;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ String lambda$setDex2oatCgroupWithPolicy$0(Integer p) {
            return lambda$checkPolicy$1(p.intValue());
        }

        public boolean writeDex2oatCgroupCpus(String cgroupCpus, String dstPath) {
            try {
                PrintWriter pw = new PrintWriter(new FileOutputStream(dstPath));
                try {
                    pw.write(cgroupCpus);
                    pw.flush();
                    pw.close();
                    return true;
                } finally {
                }
            } catch (IOException e) {
                VSlog.e(Dex2oatPolicy.this.TAG, "setDex2oatCgroupInternal failed!!!", e);
                return false;
            }
        }

        public int[] readDex2oatCgroupProcs() throws IOException {
            String dex2oatCgroupProcsPath = this.mCgroupPath + "/cgroup.procs";
            List<Integer> pidList = new ArrayList<>();
            try {
                BufferedReader br = new BufferedReader(new FileReader(dex2oatCgroupProcsPath));
                while (true) {
                    try {
                        String pidStr = br.readLine();
                        if (pidStr == null || pidStr.isEmpty()) {
                            break;
                        }
                        pidList.add(Integer.valueOf(Integer.parseInt(pidStr)));
                    } catch (Throwable th) {
                        try {
                            br.close();
                        } catch (Throwable th2) {
                            th.addSuppressed(th2);
                        }
                        throw th;
                    }
                }
                br.close();
            } catch (IOException | NumberFormatException e) {
                VSlog.e(Dex2oatPolicy.this.TAG, "readDex2oatCgroupProcs failed!!!", e);
            }
            return pidList.stream().mapToInt(new VivoVpnProtector$$ExternalSyntheticLambda0()).toArray();
        }

        private boolean checkPolicy(int policy) {
            switch (policy) {
                case 0:
                case 1:
                case 2:
                case 3:
                case 4:
                    return true;
                default:
                    throw new IllegalArgumentException("Invalid policy: " + lambda$checkPolicy$1(policy) + ". Support: " + ((String) Arrays.stream(Dex2oatPolicy.mPolicyGroup).mapToObj(new IntFunction() { // from class: com.vivo.services.qos.policy.list.Dex2oatPolicy$Dex2OatCGroup$$ExternalSyntheticLambda0
                        @Override // java.util.function.IntFunction
                        public final Object apply(int i) {
                            return this.f$0.lambda$checkPolicy$1(i);
                        }
                    }).collect(Collectors.joining(", "))));
            }
        }

        public String getId() {
            return this.mId;
        }

        public boolean hasState(int optId) {
            return (this.mScenes & optId) != 0;
        }

        public boolean isActive() {
            return this.mScenes != 0;
        }

        public boolean hasSensibleDexoptScenes() {
            return (this.mScenes & Dex2oatPolicy.SENSIBLE_SCENES_MASK) != 0;
        }

        public boolean hasNonSensibleDexoptScenes() {
            return (this.mScenes & (-647)) != 0;
        }

        public synchronized void setMinMaxPolicy(int minPolicy, int maxPolicy) {
            checkPolicy(minPolicy);
            checkPolicy(maxPolicy);
            this.mMinPolicy = minPolicy;
            this.mMaxPolicy = maxPolicy;
            checkAndSetDex2oatCGroup();
        }

        public String toString() {
            return "Dex2OatCGroup{mCgroupCpusPath='" + this.mCgroupCpusPath + "', mId='" + this.mId + "', mMinPolicy=" + this.mMinPolicy + ", mMaxPolicy=" + this.mMaxPolicy + ", mLastPolicy=" + this.mLastPolicy + ", mScenes=" + getCurrentScenes() + ", Active=" + isActive() + '}';
        }

        public String getCurrentScenes() {
            if (this.mScenes == 0) {
                return "{ }";
            }
            int temp = 1;
            StringBuilder tempScenes = new StringBuilder(32);
            tempScenes.append("{");
            do {
                if (hasState(temp)) {
                    tempScenes.append(Dex2oatPolicy.this.getToString(temp)).append("(" + this.mScenesCount.get(Integer.valueOf(temp)) + ") ");
                }
                temp <<= 1;
            } while (temp != 0);
            tempScenes.append("}");
            return tempScenes.toString();
        }

        /* renamed from: getPolicyToString, reason: merged with bridge method [inline-methods] */
        public String lambda$checkPolicy$1(int policy) {
            switch (policy) {
                case 0:
                    return "L_BACKGROUND(" + policy + ")";
                case 1:
                    return "BACKGROUND(" + policy + ")";
                case 2:
                    return "H_BACKGROUND(" + policy + ")";
                case 3:
                    return "L_FOREGROUND(" + policy + ")";
                case 4:
                    return "FOREGROUND(" + policy + ")";
                default:
                    return "unknown(" + policy + ")";
            }
        }
    }

    private class H extends Handler {
        public static final int MSG_CHECK_SWITCH_CGROUP = 1;
        public static final int MSG_CLEAR_REGISTERS_AND_LIMITS = 3;
        public static final int MSG_TRY_QOS_SPEEDUP = 2;

        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws IOException {
            switch (msg.what) {
                case 1:
                    Dex2oatPolicy.this.checkSwitchCGroup();
                    break;
                case 2:
                    Dex2oatPolicy.this.tryQoSSpeedUpIfNeed();
                    break;
                case 3:
                    if (QoSConfigManager.DEBUG) {
                        VSlog.d(Dex2oatPolicy.this.TAG, "skip clear_registers_and_limits in debug mode");
                        break;
                    } else {
                        Dex2oatPolicy.this.unregisterScenesAndReceivers();
                        if (Dex2oatPolicy.this.isLimitFrequency) {
                            Dex2oatPolicy.this.mPerf.perfLockRelease();
                            Dex2oatPolicy.this.isLimitFrequency = false;
                        }
                        Dex2oatPolicy.this.resetHighConcurrency();
                        break;
                    }
            }
        }
    }
}
