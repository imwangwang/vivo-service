package com.vivo.services.rms.display;

import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.Trace;
import android.text.TextUtils;
import android.view.WindowManager;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.android.server.wm.WindowState;
import com.vivo.common.utils.VLog;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.RMWms;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.display.DataCollector;
import com.vivo.services.rms.display.scene.AnimationScene;
import com.vivo.statistics.sdk.perf.PerfDataReporter;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.SortedMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.function.BiConsumer;
import java.util.function.Function;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class DataCollector {
    public static final int FLAG_ANOMALY_REQUEST_HIGH_FRAME_RATE = 4;
    public static final int FLAG_ANOMALY_REQUEST_LAYOUTPARAM = 2;
    public static final int FLAG_ANOMALY_REQUEST_LOW_FRAME_RATE = 8;
    public static final int FLAG_ANOMALY_REQUEST_TIMEOUT_NO_RELEASE = 1;
    public static final int FLAG_ANOMALY_REQUEST_VERIFY_CONFIG_FLAG = 32;
    public static final int FLAG_ANOMALY_REQUEST_XML_CONFIG_ERROR = 16;
    public static final int FLAG_INTERACTION_STATE_GAME_MODE = 8;
    public static final int FLAG_INTERACTION_STATE_LOW_BRIGHTNESS = 4;
    public static final int FLAG_INTERACTION_STATE_LOW_POWER_MODE = 16;
    public static final int FLAG_INTERACTION_STATE_SCREEN_STATE = 1;
    public static final int FLAG_INTERACTION_STATE_USER_TOUCH = 2;
    private static final String FRAME_STATS_GATHER_TAG = "frm_data";
    private static final int REFRESH_RATE_CODE_VERSION = 1;
    private static final String TAG = "RefreshRateBD";
    private static final String mType = "rms";
    private ActiveRequest mCurActiveRequest;
    private AnimationTimes mCurAnimation;
    private WindowInteractionState mCurWindowInteractionState;
    private PhysicalDisplay mdisplay;
    public static int sDurationThreshold = 100;
    private static boolean sBbkLogOn = false;
    private static boolean sDebug = false;
    private ConcurrentSkipListMap<Long, ActiveRequest> mActiveRequestLists = new ConcurrentSkipListMap<>();
    private ConcurrentSkipListMap<Long, WindowInteractionState> mWindowInteractionStateLists = new ConcurrentSkipListMap<>();
    private AnomalyRequest mAnomalyRequestLists = new AnomalyRequest();
    private long lastReportTime = 0;
    private int[] mDurationList = new int[12];
    private boolean mIsActiveModeChange = false;
    private long mActiveModeChangeTime = 0;
    private int mAnimationCount = Integer.MAX_VALUE;
    private AnimationTimes mSystemAnimation = new AnimationTimes();
    private Map<String, AnimationTimes> mActivityAnimationList = Collections.synchronizedMap(new HashMap());
    private boolean isScreenOn = false;
    private boolean mHasAnomaly = false;

    public DataCollector(PhysicalDisplay display) {
        this.mdisplay = display;
    }

    public static void updateBbkLogStatus() {
        sBbkLogOn = "yes".equals(SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL));
    }

    public static boolean isBbkLogOn() {
        return sBbkLogOn;
    }

    public void onAnimationStart(String reason) {
        boolean isActivityAnimation = reason.contains(AnimationScene.ACTIVITY_IN_TASK_ANIMATION_NAME) || reason.contains(AnimationScene.WINDOW_ANIMATION_NAME) || reason.contains(AnimationScene.INSETS_CONTROLLER_ANIMATION_NAME);
        long now = SystemClock.uptimeMillis();
        if (this.mAnimationCount == Integer.MAX_VALUE) {
            this.mAnimationCount = 1;
        }
        if (this.mCurAnimation == null) {
            this.mCurAnimation = new AnimationTimes();
        }
        if (this.mCurWindowInteractionState != null) {
            this.mCurAnimation.pkgName = this.mCurWindowInteractionState.focusPkgName;
        }
        this.mCurAnimation.isActivityAnimation = isActivityAnimation;
        this.mCurAnimation.startTime = now;
        this.mCurAnimation.tag = (int) now;
        Trace.asyncTraceForTrackBegin(32L, TAG, "RRD_Animation", this.mCurAnimation.tag);
    }

    public void onAnimationEnd() {
        if (this.mCurAnimation == null) {
            return;
        }
        if (this.mAnimationCount < 0) {
            this.mCurAnimation.frameRateTransitionCount++;
            this.mHasAnomaly = true;
            VLog.d(TAG, "The frame rate switches while the animation is running; AnimationCount=" + this.mAnimationCount);
        }
        this.mAnimationCount = Integer.MAX_VALUE;
        long duration = SystemClock.uptimeMillis() - this.mCurAnimation.startTime;
        boolean isScreenOn = false;
        if (this.mCurWindowInteractionState != null) {
            isScreenOn = (this.mCurWindowInteractionState.stateFlag & 1) != 0;
        }
        if (duration > 0 && duration < 50 && isScreenOn) {
            this.mCurAnimation.animationErrorCount++;
            this.mHasAnomaly = true;
            VLog.d(TAG, "onAnimation error; duration[" + duration + "]");
        }
        if (this.mCurAnimation.isActivityAnimation) {
            if (this.mCurAnimation.pkgName == "unknow") {
                this.mCurAnimation = null;
                return;
            }
            synchronized (this.mActivityAnimationList) {
                AnimationTimes activityAnimation = this.mActivityAnimationList.computeIfAbsent(this.mCurAnimation.pkgName, new Function() { // from class: com.vivo.services.rms.display.DataCollector$$ExternalSyntheticLambda6
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return this.f$0.lambda$onAnimationEnd$0((String) obj);
                    }
                });
                activityAnimation.animationCount++;
                activityAnimation.frameRateTransitionCount += this.mCurAnimation.frameRateTransitionCount;
                activityAnimation.animationErrorCount += this.mCurAnimation.animationErrorCount;
            }
        } else {
            this.mSystemAnimation.animationCount++;
            this.mSystemAnimation.frameRateTransitionCount += this.mCurAnimation.frameRateTransitionCount;
            this.mSystemAnimation.animationErrorCount += this.mCurAnimation.animationErrorCount;
        }
        if (this.mHasAnomaly) {
            reportBigData(System.currentTimeMillis());
        }
        Trace.asyncTraceForTrackEnd(32L, TAG, this.mCurAnimation.tag);
        this.mCurAnimation.reset();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ AnimationTimes lambda$onAnimationEnd$0(String k) {
        return new AnimationTimes();
    }

    public void onAnimationDelay() {
        if (this.mCurAnimation != null) {
            this.mCurAnimation.animationDelay = true;
        }
    }

    class AnimationTimes {
        private int tag = 0;
        private int animationCount = 0;
        private int frameRateTransitionCount = 0;
        private int animationErrorCount = 0;
        private String pkgName = "unknow";
        private boolean isActivityAnimation = false;
        private long startTime = 0;
        private boolean animationDelay = false;

        AnimationTimes() {
        }

        public String toString() {
            return String.format("%d,%d,%d", Integer.valueOf(this.animationCount), Integer.valueOf(this.frameRateTransitionCount), Integer.valueOf(this.animationErrorCount));
        }

        public int[] getIntList() {
            return new int[]{this.animationCount, this.frameRateTransitionCount, this.animationErrorCount};
        }

        public void reset() {
            this.animationErrorCount = 0;
            this.frameRateTransitionCount = 0;
            this.animationCount = 0;
            this.tag = 0;
            this.startTime = 0L;
            this.pkgName = "unknow";
            this.animationDelay = false;
            this.isActivityAnimation = false;
        }
    }

    public void onModeChanged(int inConfigId, DisplayConfig displayConfig) {
        if (this.mCurWindowInteractionState == null) {
            this.mCurWindowInteractionState = new WindowInteractionState();
        }
        int displayFps = displayConfig.fps;
        int configBits = displayConfig.configBits;
        if (this.mAnimationCount != Integer.MAX_VALUE) {
            this.mAnimationCount--;
        }
        if (this.mCurWindowInteractionState.displayFps != displayFps || this.mCurWindowInteractionState.configBits != configBits) {
            this.mCurWindowInteractionState.displayFps = displayFps;
            this.mCurWindowInteractionState.configBits = configBits;
            VLog.d(TAG, "onModeChanged displayFps: " + displayFps);
            onWindowInteractionStateChanged(false);
        }
        if (this.mIsActiveModeChange && this.mActiveModeChangeTime != 0) {
            int duration = (int) (SystemClock.uptimeMillis() - this.mActiveModeChangeTime);
            this.mIsActiveModeChange = false;
            this.mActiveModeChangeTime = 0L;
            boolean isScreenOn = (this.mCurWindowInteractionState.stateFlag & 1) != 0;
            if (duration < 0 || duration > 500 || !isScreenOn) {
                return;
            }
            if (duration / 10 < 10) {
                int[] iArr = this.mDurationList;
                int i = duration / 10;
                iArr[i] = iArr[i] + 1;
            } else if (duration / 10 >= 10) {
                int[] iArr2 = this.mDurationList;
                iArr2[10] = iArr2[10] + 1;
            }
            if (duration > sDurationThreshold) {
                int[] iArr3 = this.mDurationList;
                iArr3[11] = iArr3[11] + 1;
                VLog.d(TAG, "onModeChanged anomaly: SystemTime[" + SystemClock.uptimeMillis() + "], activeModeChangeTime[" + this.mActiveModeChangeTime + "], duration[" + duration + "], ConfigId[" + inConfigId + "]");
                this.mHasAnomaly = true;
            }
            Trace.asyncTraceForTrackEnd(32L, TAG, (int) this.mActiveModeChangeTime);
            if (this.mHasAnomaly) {
                reportBigData(System.currentTimeMillis());
                return;
            }
            return;
        }
        VLog.d(TAG, "onModeChanged error: Can not find ConfigId:" + inConfigId);
    }

    public void modeChange(int configId) {
        long now = SystemClock.uptimeMillis();
        this.mIsActiveModeChange = true;
        this.mActiveModeChangeTime = now;
        Trace.asyncTraceForTrackBegin(32L, TAG, "RRD_onModeChanged configId :" + configId, (int) this.mActiveModeChangeTime);
    }

    public void onActiveRequestChanged(RefreshRateRequest request, int verifyConfigTimes, int verifyConfigFlag) {
        Long maxKey;
        String handle = request == null ? "NULL" : request.handle;
        long now = System.currentTimeMillis();
        if (this.mCurActiveRequest == null) {
            this.mCurActiveRequest = new ActiveRequest();
        }
        if (this.mCurActiveRequest.handle != handle) {
            if (handle != "NULL") {
                this.mCurActiveRequest.handle = handle;
                this.mCurActiveRequest.sceneName = request.owner.getName();
                this.mCurActiveRequest.reason = request.reason;
                this.mCurActiveRequest.reqFps = request.reqFps;
                this.mCurActiveRequest.realFps = request.realFps;
                this.mCurActiveRequest.priority = request.priority;
                this.mCurActiveRequest.duration = SystemClock.uptimeMillis() - request.createTime;
                this.mCurActiveRequest.clientPkg = request.client != null ? request.client.mPkgName : "NULL";
                this.mCurActiveRequest.callerPkg = request.caller != null ? request.caller.mPkgName : "NULL";
                this.mCurActiveRequest.flags = request.flags;
                this.mCurActiveRequest.arg1 = request.arg1;
                this.mCurActiveRequest.arg2 = request.arg2;
                this.mCurActiveRequest.createTime = request.createTime;
                if (verifyConfigTimes > 64) {
                    this.mCurActiveRequest.verifyConfigFlag = verifyConfigFlag;
                }
            } else {
                this.mCurActiveRequest.handle = "NULL";
                this.mCurActiveRequest.reset();
            }
            synchronized (this.mActiveRequestLists) {
                if (!this.mActiveRequestLists.isEmpty() && (maxKey = this.mActiveRequestLists.lastKey()) != null && this.mActiveRequestLists.get(maxKey) != null) {
                    ActiveRequest lastActiveRequest = this.mActiveRequestLists.get(maxKey);
                    lastActiveRequest.duration = SystemClock.uptimeMillis() - lastActiveRequest.createTime;
                    lastActiveRequest.endTime = now;
                }
                this.mActiveRequestLists.put(Long.valueOf(now), new ActiveRequest(this.mCurActiveRequest));
            }
        }
    }

    public void checkWindowInteractionState(final long startTime, final long endTime) {
        long tempTime;
        if (endTime - startTime < 70) {
            return;
        }
        Long higherKey = this.mActiveRequestLists.higherKey(Long.valueOf(startTime));
        Long lowerKey = this.mActiveRequestLists.lowerKey(Long.valueOf(startTime));
        long tempTime2 = lowerKey != null ? lowerKey.longValue() : startTime;
        if (higherKey != null && higherKey.longValue() - startTime < 10) {
            tempTime = startTime;
        } else {
            tempTime = tempTime2;
        }
        final long beginTime = tempTime;
        synchronized (this.mActiveRequestLists) {
            SortedMap<Long, ActiveRequest> subMap = this.mActiveRequestLists.subMap((boolean) Long.valueOf(beginTime), true, (boolean) Long.valueOf(endTime), false);
            subMap.forEach(new BiConsumer() { // from class: com.vivo.services.rms.display.DataCollector$$ExternalSyntheticLambda0
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    DataCollector.lambda$checkWindowInteractionState$1(beginTime, endTime, startTime, (Long) obj, (DataCollector.ActiveRequest) obj2);
                }
            });
        }
    }

    static /* synthetic */ void lambda$checkWindowInteractionState$1(long beginTime, long endTime, long startTime, Long k, ActiveRequest v) {
        if (k.longValue() >= beginTime && k.longValue() < endTime) {
            v.checkRequest(startTime, k.longValue(), endTime);
        }
    }

    public class ActiveRequest {
        public int arg1;
        public int arg2;
        public String callerPkg;
        public String clientPkg;
        public long createTime;
        public long duration;
        public long endTime;
        public int flags;
        public String handle;
        public int priority;
        public int realFps;
        public String reason;
        public int reqFps;
        public String sceneName;
        public int verifyConfigFlag;

        public ActiveRequest() {
            this.handle = "NULL";
            this.sceneName = "NULL";
            this.reason = "NULL";
            this.reqFps = 0;
            this.realFps = 0;
            this.priority = 0;
            this.duration = 0L;
            this.clientPkg = "NULL";
            this.callerPkg = "NULL";
            this.flags = 0;
            this.arg1 = 0;
            this.arg2 = 0;
            this.createTime = 0L;
            this.verifyConfigFlag = 0;
            this.endTime = 0L;
        }

        public ActiveRequest(ActiveRequest other) {
            this.handle = "NULL";
            this.sceneName = "NULL";
            this.reason = "NULL";
            this.reqFps = 0;
            this.realFps = 0;
            this.priority = 0;
            this.duration = 0L;
            this.clientPkg = "NULL";
            this.callerPkg = "NULL";
            this.flags = 0;
            this.arg1 = 0;
            this.arg2 = 0;
            this.createTime = 0L;
            this.verifyConfigFlag = 0;
            this.endTime = 0L;
            this.handle = other.handle;
            this.sceneName = other.sceneName;
            this.reason = other.reason;
            this.duration = other.duration;
            this.reqFps = other.reqFps;
            this.priority = other.priority;
            this.clientPkg = other.clientPkg;
            this.callerPkg = other.callerPkg;
            this.realFps = other.realFps;
            this.flags = other.flags;
            this.arg1 = other.arg1;
            this.arg2 = other.arg2;
            this.createTime = other.createTime;
            this.verifyConfigFlag = other.verifyConfigFlag;
            this.endTime = other.endTime;
        }

        public void reset() {
            this.reason = "NULL";
            this.sceneName = "NULL";
            this.clientPkg = "NULL";
            this.callerPkg = "NULL";
            this.verifyConfigFlag = 0;
            this.arg2 = 0;
            this.arg1 = 0;
            this.flags = 0;
            this.priority = 0;
            this.realFps = 0;
            this.reqFps = 0;
            this.endTime = 0L;
            this.duration = 0L;
            this.createTime = 0L;
        }

        public void checkRequest(long startTime, long markTime, long endTime) {
            boolean istouch;
            if (PhysicalDisplayManager.getInstance().isRespectAppRequestedMode() || "NULL".equals(this.handle)) {
                return;
            }
            synchronized (DataCollector.this.mWindowInteractionStateLists) {
                if (DataCollector.this.mWindowInteractionStateLists.containsKey(Long.valueOf(startTime))) {
                    WindowInteractionState windowInteractionState = (WindowInteractionState) DataCollector.this.mWindowInteractionStateLists.get(Long.valueOf(startTime));
                    if (!windowInteractionState.focusWinTitle.equals(windowInteractionState.winTitle)) {
                        return;
                    }
                    if (this.endTime == 0) {
                        this.endTime = endTime;
                        this.duration = endTime - markTime;
                    }
                    boolean isTouchRequest = this.priority == 70030 || this.priority == 80000;
                    Boolean isGameMode = Boolean.valueOf((windowInteractionState.stateFlag & 8) != 0);
                    boolean istouch2 = (windowInteractionState.stateFlag & 2) != 0;
                    int userSettingMode = windowInteractionState.userSettingMode;
                    boolean isBaseRequest = this.priority == 70020 || this.priority == 70010 || this.priority == 70000;
                    boolean isLayoutParamRequest = this.priority == 80010;
                    boolean isNormalRequest = this.priority < 99900;
                    int anomaly = 0;
                    if (isBaseRequest) {
                        istouch = istouch2;
                    } else {
                        istouch = istouch2;
                        if (this.duration > 1800000) {
                            if (!isSpecialPkg(1, windowInteractionState.focusPkgName, windowInteractionState.focusWinTitle) && !isSpecialReason(1, this.reason)) {
                                long requestCreateTime = markTime - this.duration;
                                Long tempWindowInteractionStateTime = (Long) DataCollector.this.mWindowInteractionStateLists.lowerKey(Long.valueOf(requestCreateTime));
                                long windowChangedTimes = 0;
                                if (tempWindowInteractionStateTime != null) {
                                    windowChangedTimes = windowInteractionState.windowChangedTimes - ((WindowInteractionState) DataCollector.this.mWindowInteractionStateLists.get(tempWindowInteractionStateTime)).windowChangedTimes;
                                }
                                if (windowChangedTimes > 10) {
                                    anomaly = 0 | 1;
                                }
                            }
                            return;
                        }
                    }
                    if (isLayoutParamRequest && !isGameMode.booleanValue()) {
                        if (!isSpecialPkg(2, windowInteractionState.focusPkgName, windowInteractionState.focusWinTitle) && !isSpecialReason(2, this.reason)) {
                            anomaly |= windowInteractionState.displayFps != windowInteractionState.windowDesiredFps ? 2 : 0;
                        }
                        return;
                    }
                    if (istouch && userSettingMode == 60 && isNormalRequest && !isGameMode.booleanValue()) {
                        int i = 4;
                        if (!isSpecialPkg(4, windowInteractionState.focusPkgName, windowInteractionState.focusWinTitle) && !isSpecialReason(4, this.reason)) {
                            if (windowInteractionState.displayFps <= 60) {
                                i = 0;
                            }
                            anomaly |= i;
                        }
                        return;
                    }
                    if (istouch && userSettingMode != 60 && isNormalRequest && !isBaseRequest && !isGameMode.booleanValue() && !isTouchRequest) {
                        int i2 = 8;
                        if (!isSpecialPkg(8, windowInteractionState.focusPkgName, windowInteractionState.focusWinTitle) && !isSpecialReason(8, this.reason)) {
                            if (windowInteractionState.displayFps != 60 || windowInteractionState.displayFps >= windowInteractionState.windowDesiredFps) {
                                i2 = 0;
                            }
                            anomaly |= i2;
                        }
                        return;
                    }
                    if (istouch && userSettingMode != 60) {
                        int i3 = 16;
                        if (isSpecialPkg(16, windowInteractionState.focusPkgName, windowInteractionState.focusWinTitle) && !isSpecialReason(16, this.reason)) {
                            if (windowInteractionState.displayFps != 60) {
                                i3 = 0;
                            }
                            anomaly |= i3;
                        }
                        return;
                    }
                    if (this.verifyConfigFlag != 0) {
                        anomaly |= 32;
                    }
                    if (anomaly != 0) {
                        VLog.d(DataCollector.TAG, "checkRequest anomaly:" + anomaly + "handle: " + this.handle);
                        windowInteractionState.anomaly = anomaly;
                        DataCollector.this.mAnomalyRequestLists.activeRequestLists.put(Long.valueOf(markTime), DataCollector.this.new ActiveRequest(this));
                        DataCollector.this.mAnomalyRequestLists.windowInteractionStateLists.put(Long.valueOf(startTime), DataCollector.this.new WindowInteractionState(windowInteractionState));
                        DataCollector.this.mHasAnomaly = true;
                    }
                }
            }
        }

        public boolean isSpecialPkg(int anomalyFlag, String focusPkgName, String focusWinTitle) {
            ArrayList<String> specialPaks = GlobalConfigs.NEED_DATA_COLLECTOR_SPECIAL_PAKS.get(Integer.valueOf(anomalyFlag));
            if (specialPaks == null) {
                return false;
            }
            return specialPaks.contains(focusPkgName) || specialPaks.contains(focusWinTitle);
        }

        public boolean isSpecialReason(int anomalyFlag, String reason) {
            ArrayList<String> specialReasons = GlobalConfigs.NEED_DATA_COLLECTOR_SPECIAL_REASON.get(Integer.valueOf(anomalyFlag));
            if (specialReasons != null && reason != null) {
                Iterator<String> it = specialReasons.iterator();
                if (it.hasNext()) {
                    String item = it.next();
                    return reason.contains(item);
                }
                return false;
            }
            return false;
        }

        public boolean equals(Object obj) {
            if (obj == null) {
                return false;
            }
            ActiveRequest that = (ActiveRequest) obj;
            return that.handle == this.handle;
        }

        public String toString() {
            return "[" + this.handle + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.reason + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.clientPkg + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.callerPkg + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.reqFps + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.realFps + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.priority + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.duration + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.flags + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.arg1 + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.arg2 + "]";
        }

        public String getKey() {
            StringBuilder result = new StringBuilder();
            result.append(this.reason).append("#").append(this.clientPkg).append("#").append(this.callerPkg);
            return result.toString();
        }

        public String getStateList(long startTime) {
            return String.format("%d,%s,%d,%d,%d,%d,%d,%d,%d", Long.valueOf(startTime), this.handle, Integer.valueOf(this.reqFps), Integer.valueOf(this.realFps), Integer.valueOf(this.priority), Long.valueOf(this.duration), Integer.valueOf(this.flags), Integer.valueOf(this.arg1), Integer.valueOf(this.arg2), Integer.valueOf(this.verifyConfigFlag));
        }

        public String getAnomalyStateList(long startTime) {
            return String.format("%d,%d,%s,%d,%d,%d,%d,%d,%d,%d", Long.valueOf(startTime), Long.valueOf(this.endTime), this.handle, Integer.valueOf(this.reqFps), Integer.valueOf(this.realFps), Integer.valueOf(this.priority), Long.valueOf(this.duration), Integer.valueOf(this.flags), Integer.valueOf(this.arg1), Integer.valueOf(this.arg2), Integer.valueOf(this.verifyConfigFlag));
        }
    }

    public void onWindowInteractionStateChanged(boolean check) {
        Long maxKey;
        WindowInteractionState lastWindowInteractionState;
        long now = System.currentTimeMillis();
        long lastWindowInteractionStateChangedTime = 0;
        synchronized (this.mWindowInteractionStateLists) {
            if (!this.mWindowInteractionStateLists.isEmpty() && (maxKey = this.mWindowInteractionStateLists.lastKey()) != null && (lastWindowInteractionState = this.mWindowInteractionStateLists.get(maxKey)) != null) {
                lastWindowInteractionState.endTime = now;
                lastWindowInteractionStateChangedTime = maxKey.longValue();
            }
            this.mWindowInteractionStateLists.put(Long.valueOf(now), new WindowInteractionState(this.mCurWindowInteractionState));
        }
        if (lastWindowInteractionStateChangedTime != 0 && check) {
            checkWindowInteractionState(lastWindowInteractionStateChangedTime, now);
        }
        reportBigData(now);
    }

    public void onWindowRequestChanged(String winTitle, String pkgName) {
        if (this.mCurWindowInteractionState == null) {
            this.mCurWindowInteractionState = new WindowInteractionState();
        }
        int fps = this.mdisplay.getWindowReqFps();
        int fps2 = fps == 0 ? this.mdisplay.getWindowMaxFps() : fps;
        int fps3 = fps2 > this.mdisplay.getMaxRefreshRate() ? this.mdisplay.getMaxRefreshRate() : fps2;
        int fps4 = fps3 < this.mdisplay.getMinRefreshRate() ? this.mdisplay.getMinRefreshRate() : fps3;
        if (this.mCurWindowInteractionState.windowDesiredFps != fps4 || this.mCurWindowInteractionState.winTitle != winTitle) {
            this.mCurWindowInteractionState.windowDesiredFps = fps4;
            this.mCurWindowInteractionState.winTitle = winTitle;
            onWindowInteractionStateChanged(false);
        }
    }

    public void onFocusWindowRequestChanged(WindowState focusWindow) {
        int pid;
        if (this.mCurWindowInteractionState == null) {
            this.mCurWindowInteractionState = new WindowInteractionState();
        }
        if (focusWindow != null && focusWindow != null && (pid = RMWms.getInstance().getOwnerPid(focusWindow)) > 0) {
            ProcessInfo proc = AppManager.getInstance().getProcessInfo(pid);
            String focusWinTitle = getTitle(focusWindow);
            if (proc != null) {
                if (this.mCurWindowInteractionState.focusWinTitle != focusWinTitle || this.mCurWindowInteractionState.focusPkgName != proc.mProcName) {
                    this.mCurWindowInteractionState.focusWinTitle = focusWinTitle;
                    this.mCurWindowInteractionState.focusPkgName = proc.mProcName;
                    this.mCurWindowInteractionState.windowChangedTimes++;
                    onWindowInteractionStateChanged((this.mCurWindowInteractionState.stateFlag & 1) != 0);
                }
            }
        }
    }

    public void onUserSetting() {
        if (this.mCurWindowInteractionState == null) {
            this.mCurWindowInteractionState = new WindowInteractionState();
        }
        int userSettingMode = GlobalConfigs.getUserSettingRefreshRateMode();
        if (this.mCurWindowInteractionState.userSettingMode != userSettingMode) {
            this.mCurWindowInteractionState.userSettingMode = GlobalConfigs.getUserSettingRefreshRateMode();
            onWindowInteractionStateChanged(true);
        }
    }

    public void onUserTouchEvent(boolean touch) {
        if (this.mCurWindowInteractionState == null) {
            this.mCurWindowInteractionState = new WindowInteractionState();
        }
        if (this.mCurWindowInteractionState.stateFlag == -1) {
            this.mCurWindowInteractionState.stateFlag = 0;
        }
        boolean idle = GlobalConfigs.enableAdjustFpsTouchIdleState() && GlobalConfigs.isSfIdleState() && !GlobalConfigs.enableAdjustFpsTouchIdleState();
        boolean isUserTouch = !idle && touch;
        boolean oldUserTouchState = (this.mCurWindowInteractionState.stateFlag & 2) != 0;
        if (oldUserTouchState != isUserTouch) {
            if (isUserTouch) {
                this.mCurWindowInteractionState.stateFlag |= 2;
            } else {
                this.mCurWindowInteractionState.stateFlag &= -3;
            }
            onWindowInteractionStateChanged(true);
        }
    }

    public void onIdleEvent() {
        if (this.mCurWindowInteractionState == null) {
            this.mCurWindowInteractionState = new WindowInteractionState();
        }
        onUserTouchEvent((this.mCurWindowInteractionState.stateFlag & 2) != 0);
    }

    public void onBrightnessChanged() {
        if (this.mCurWindowInteractionState == null) {
            this.mCurWindowInteractionState = new WindowInteractionState();
        }
        if (this.mCurWindowInteractionState.stateFlag == -1) {
            this.mCurWindowInteractionState.stateFlag = 0;
        }
        boolean isIgnoreInput = GlobalConfigs.isIgnoreInput(this.mdisplay);
        boolean oldBrightnessState = (this.mCurWindowInteractionState.stateFlag & 4) != 0;
        if (oldBrightnessState != isIgnoreInput) {
            if (isIgnoreInput) {
                this.mCurWindowInteractionState.stateFlag |= 4;
            } else {
                this.mCurWindowInteractionState.stateFlag &= -5;
            }
            onWindowInteractionStateChanged(false);
        }
    }

    public void onPowerStateChanged(boolean isScreenOn) {
        if (this.mCurWindowInteractionState == null) {
            this.mCurWindowInteractionState = new WindowInteractionState();
        }
        if (this.mCurWindowInteractionState.stateFlag == -1) {
            this.mCurWindowInteractionState.stateFlag = 0;
        }
        boolean oldScreenState = (this.mCurWindowInteractionState.stateFlag & 1) != 0;
        if (oldScreenState != isScreenOn) {
            if (isScreenOn) {
                this.mCurWindowInteractionState.stateFlag |= 1;
            } else {
                this.mCurWindowInteractionState.stateFlag &= -2;
            }
            this.mCurWindowInteractionState.windowChangedTimes++;
            onWindowInteractionStateChanged(true);
        }
    }

    public void onGameModeStateChanged(boolean isGameMode) {
        if (this.mCurWindowInteractionState == null) {
            this.mCurWindowInteractionState = new WindowInteractionState();
        }
        if (this.mCurWindowInteractionState.stateFlag == -1) {
            this.mCurWindowInteractionState.stateFlag = 0;
        }
        boolean oldGameMode = (this.mCurWindowInteractionState.stateFlag & 8) != 0;
        if (oldGameMode != isGameMode) {
            if (isGameMode) {
                this.mCurWindowInteractionState.stateFlag |= 8;
            } else {
                this.mCurWindowInteractionState.stateFlag &= -9;
            }
            onWindowInteractionStateChanged(false);
        }
    }

    public void onLowPowerModeChanged(boolean isLowPowerMode) {
        if (this.mCurWindowInteractionState == null) {
            this.mCurWindowInteractionState = new WindowInteractionState();
        }
        if (this.mCurWindowInteractionState.stateFlag == -1) {
            this.mCurWindowInteractionState.stateFlag = 0;
        }
        boolean oldLowPowerMode = (this.mCurWindowInteractionState.stateFlag & 16) != 0;
        if (oldLowPowerMode != isLowPowerMode) {
            if (isLowPowerMode) {
                this.mCurWindowInteractionState.stateFlag |= 16;
            } else {
                this.mCurWindowInteractionState.stateFlag &= -17;
            }
            onWindowInteractionStateChanged(true);
        }
    }

    public class WindowInteractionState {
        public int anomaly;
        public int configBits;
        public int displayFps;
        public long endTime;
        public String focusPkgName;
        public String focusWinTitle;
        public int stateFlag;
        public int userSettingMode;
        public String winTitle;
        public long windowChangedTimes;
        public int windowDesiredFps;

        public WindowInteractionState() {
            this.windowDesiredFps = 0;
            this.winTitle = "unknow";
            this.focusWinTitle = "unknow";
            this.focusPkgName = "unknow";
            this.userSettingMode = 1;
            this.windowChangedTimes = 0L;
            this.displayFps = 0;
            this.configBits = -1;
            this.stateFlag = -1;
            this.endTime = 0L;
            this.anomaly = 0;
        }

        public WindowInteractionState(WindowInteractionState other) {
            this.windowDesiredFps = 0;
            this.winTitle = "unknow";
            this.focusWinTitle = "unknow";
            this.focusPkgName = "unknow";
            this.userSettingMode = 1;
            this.windowChangedTimes = 0L;
            this.displayFps = 0;
            this.configBits = -1;
            this.stateFlag = -1;
            this.endTime = 0L;
            this.anomaly = 0;
            this.windowDesiredFps = other.windowDesiredFps;
            this.winTitle = other.winTitle;
            this.focusWinTitle = other.focusWinTitle;
            this.focusPkgName = other.focusPkgName;
            this.userSettingMode = other.userSettingMode;
            this.windowChangedTimes = other.windowChangedTimes;
            this.displayFps = other.displayFps;
            this.configBits = other.configBits;
            this.stateFlag = other.stateFlag;
            this.endTime = other.endTime;
            this.anomaly = other.anomaly;
        }

        public boolean equals(Object obj) {
            if (obj == null) {
                return false;
            }
            WindowInteractionState that = (WindowInteractionState) obj;
            return that.windowDesiredFps == this.windowDesiredFps && that.winTitle == this.winTitle && that.focusWinTitle == this.focusWinTitle && that.focusPkgName == this.focusPkgName && that.userSettingMode == this.userSettingMode && that.displayFps == this.displayFps && that.configBits == this.configBits && that.stateFlag == this.stateFlag && that.endTime == this.endTime && that.anomaly == this.anomaly;
        }

        public String toString() {
            return String.format("winTitle=%s,focusWinTitle=%s,focusPkgName=%s,[%d,%d,%d,%d,%d,%d,%d,%d]", this.winTitle, this.focusWinTitle, this.focusPkgName, Long.valueOf(this.endTime), Integer.valueOf(this.displayFps), Integer.valueOf(this.windowDesiredFps), Integer.valueOf(this.userSettingMode), Integer.valueOf(this.configBits), Integer.valueOf(this.stateFlag), Long.valueOf(this.windowChangedTimes), Integer.valueOf(this.anomaly));
        }

        public String getKey() {
            StringBuilder result = new StringBuilder();
            int index = this.focusWinTitle.indexOf("/");
            if (index != -1) {
                String part1 = this.focusWinTitle.substring(0, index);
                this.focusWinTitle.substring(index + 1);
                if (this.focusPkgName.equals(part1)) {
                    result.append("#").append(this.focusWinTitle);
                } else {
                    result.append(this.focusPkgName).append("#").append(this.focusWinTitle);
                }
            } else {
                result.append(this.focusPkgName).append("#").append(this.focusWinTitle);
            }
            result.append("#");
            if (!this.focusWinTitle.equals(this.winTitle)) {
                result.append(this.winTitle);
            }
            return result.toString();
        }

        public String getStateList(long startTime) {
            return String.format("%d,%d,%d,%d,%d,%d,%d", Long.valueOf(startTime), Integer.valueOf(this.displayFps), Integer.valueOf(this.windowDesiredFps), Integer.valueOf(this.userSettingMode), Integer.valueOf(this.configBits), Integer.valueOf(this.stateFlag), Integer.valueOf(this.anomaly));
        }

        public String getAnomalyStateList(long startTime) {
            return String.format("%d,%d,%d,%d,%d,%d,%d,%d", Long.valueOf(startTime), Long.valueOf(this.endTime), Integer.valueOf(this.displayFps), Integer.valueOf(this.windowDesiredFps), Integer.valueOf(this.userSettingMode), Integer.valueOf(this.configBits), Integer.valueOf(this.stateFlag), Integer.valueOf(this.anomaly));
        }
    }

    public class AnomalyRequest {
        public ConcurrentSkipListMap<Long, ActiveRequest> activeRequestLists = new ConcurrentSkipListMap<>();
        public ConcurrentSkipListMap<Long, WindowInteractionState> windowInteractionStateLists = new ConcurrentSkipListMap<>();

        public AnomalyRequest() {
        }

        public void clear() {
            this.activeRequestLists.clear();
            this.windowInteractionStateLists.clear();
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:22:0x0035 A[Catch: all -> 0x0107, TryCatch #1 {, blocks: (B:4:0x0005, B:6:0x000d, B:9:0x0011, B:11:0x0017, B:15:0x0021, B:20:0x0029, B:22:0x0035, B:25:0x003b, B:27:0x007a, B:28:0x008a, B:29:0x008e, B:34:0x00a7, B:35:0x00a9, B:40:0x00c4, B:41:0x00cb, B:47:0x00db, B:50:0x00f9, B:54:0x00fe, B:57:0x0101, B:60:0x0104, B:30:0x008f, B:32:0x0093, B:33:0x00a6, B:43:0x00cd, B:45:0x00d2, B:46:0x00da, B:36:0x00aa, B:38:0x00ae, B:39:0x00c3), top: B:68:0x0005, inners: #0, #2, #3 }] */
    /* JADX WARN: Removed duplicated region for block: B:27:0x007a A[Catch: all -> 0x0107, TryCatch #1 {, blocks: (B:4:0x0005, B:6:0x000d, B:9:0x0011, B:11:0x0017, B:15:0x0021, B:20:0x0029, B:22:0x0035, B:25:0x003b, B:27:0x007a, B:28:0x008a, B:29:0x008e, B:34:0x00a7, B:35:0x00a9, B:40:0x00c4, B:41:0x00cb, B:47:0x00db, B:50:0x00f9, B:54:0x00fe, B:57:0x0101, B:60:0x0104, B:30:0x008f, B:32:0x0093, B:33:0x00a6, B:43:0x00cd, B:45:0x00d2, B:46:0x00da, B:36:0x00aa, B:38:0x00ae, B:39:0x00c3), top: B:68:0x0005, inners: #0, #2, #3 }] */
    /* JADX WARN: Removed duplicated region for block: B:66:0x008f A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public synchronized void reportBigData(long r19) {
        /*
            Method dump skipped, instructions count: 266
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.rms.display.DataCollector.reportBigData(long):void");
    }

    static /* synthetic */ void lambda$reportBigData$2(int displayIdx, boolean hasAnomaly, String activeRequestList, String windowInteractionStateList, String anomalyActiveRequestList, String anomalyWindowInteractionStateList, int[] systemAnimation, String activityAnimationList, int[] durationList) {
        Trace.traceBegin(8L, FRAME_STATS_GATHER_TAG);
        PerfDataReporter.getInstance().reportOnce(FRAME_STATS_GATHER_TAG, 1, new Object[]{"rms", Integer.valueOf(displayIdx), Boolean.valueOf(hasAnomaly), activeRequestList, windowInteractionStateList, anomalyActiveRequestList, anomalyWindowInteractionStateList, systemAnimation, activityAnimationList, durationList});
        Trace.traceEnd(8L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ WindowInteractionState lambda$reportBigData$3(Long k) {
        return new WindowInteractionState(this.mCurWindowInteractionState);
    }

    public String activityAnimationListToString() {
        final Map<String, ArrayList<String>> activityAnimationMap = new HashMap<>();
        synchronized (this.mActivityAnimationList) {
            this.mActivityAnimationList.forEach(new BiConsumer() { // from class: com.vivo.services.rms.display.DataCollector$$ExternalSyntheticLambda8
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    DataCollector.lambda$activityAnimationListToString$5(activityAnimationMap, (String) obj, (DataCollector.AnimationTimes) obj2);
                }
            });
        }
        JSONObject activityAnimationJson = new JSONObject(activityAnimationMap);
        return activityAnimationJson.toString();
    }

    static /* synthetic */ ArrayList lambda$activityAnimationListToString$4(String k) {
        return new ArrayList();
    }

    static /* synthetic */ void lambda$activityAnimationListToString$5(Map activityAnimationMap, String pkgName, AnimationTimes value) {
        ArrayList<String> list = (ArrayList) activityAnimationMap.computeIfAbsent(pkgName, new Function() { // from class: com.vivo.services.rms.display.DataCollector$$ExternalSyntheticLambda10
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return DataCollector.lambda$activityAnimationListToString$4((String) obj);
            }
        });
        list.add(value.toString());
    }

    public String activeRequestListsToString(ConcurrentSkipListMap<Long, ActiveRequest> activeRequestLists, final boolean isAnomaly) {
        if (isBbkLogOn() && !isAnomaly) {
            return "";
        }
        final Map<String, ArrayList<String>> activeRequestMap = new HashMap<>();
        activeRequestLists.forEach(new BiConsumer() { // from class: com.vivo.services.rms.display.DataCollector$$ExternalSyntheticLambda7
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                DataCollector.lambda$activeRequestListsToString$7(activeRequestMap, isAnomaly, (Long) obj, (DataCollector.ActiveRequest) obj2);
            }
        });
        JSONObject activeRequestJson = new JSONObject(activeRequestMap);
        return activeRequestJson.toString();
    }

    static /* synthetic */ ArrayList lambda$activeRequestListsToString$6(String k) {
        return new ArrayList();
    }

    static /* synthetic */ void lambda$activeRequestListsToString$7(Map activeRequestMap, boolean isAnomaly, Long time, ActiveRequest value) {
        ArrayList<String> list = (ArrayList) activeRequestMap.computeIfAbsent(value.getKey(), new Function() { // from class: com.vivo.services.rms.display.DataCollector$$ExternalSyntheticLambda11
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return DataCollector.lambda$activeRequestListsToString$6((String) obj);
            }
        });
        if (!isAnomaly) {
            list.add(value.getStateList(time.longValue()));
        } else {
            list.add(value.getAnomalyStateList(time.longValue()));
        }
    }

    public String windowInteractionStateToString(ConcurrentSkipListMap<Long, WindowInteractionState> windowInteractionStateLists, final boolean isAnomaly) {
        if (isBbkLogOn() && !isAnomaly) {
            return "";
        }
        final Map<String, ArrayList<String>> windowInteractionStateMap = new HashMap<>();
        windowInteractionStateLists.forEach(new BiConsumer() { // from class: com.vivo.services.rms.display.DataCollector$$ExternalSyntheticLambda5
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                DataCollector.lambda$windowInteractionStateToString$9(windowInteractionStateMap, isAnomaly, (Long) obj, (DataCollector.WindowInteractionState) obj2);
            }
        });
        JSONObject windowInteractionStateJson = new JSONObject(windowInteractionStateMap);
        return windowInteractionStateJson.toString();
    }

    static /* synthetic */ ArrayList lambda$windowInteractionStateToString$8(String k) {
        return new ArrayList();
    }

    static /* synthetic */ void lambda$windowInteractionStateToString$9(Map windowInteractionStateMap, boolean isAnomaly, Long time, WindowInteractionState value) {
        ArrayList<String> list = (ArrayList) windowInteractionStateMap.computeIfAbsent(value.getKey(), new Function() { // from class: com.vivo.services.rms.display.DataCollector$$ExternalSyntheticLambda9
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return DataCollector.lambda$windowInteractionStateToString$8((String) obj);
            }
        });
        if (!isAnomaly) {
            list.add(value.getStateList(time.longValue()));
        } else {
            list.add(value.getAnomalyStateList(time.longValue()));
        }
    }

    public void dump(final PrintWriter pw) {
        pw.println("displayName :" + this.mdisplay.getIdx());
        pw.println("durationThreshold :" + sDurationThreshold);
        pw.println("NEED_DATA_COLLECTOR_SPECIAL_PAKS :" + GlobalConfigs.NEED_DATA_COLLECTOR_SPECIAL_PAKS.toString());
        pw.println("NEED_DATA_COLLECTOR_SPECIAL_REASON :" + GlobalConfigs.NEED_DATA_COLLECTOR_SPECIAL_REASON.toString());
        pw.println("    ");
        pw.println("# animation :");
        pw.println("## mActivityAnimationTimes:");
        pw.println("### " + activityAnimationListToString());
        pw.println("##  mSystemAnimationTimes:");
        pw.println("### " + this.mSystemAnimation.toString());
        pw.println("# durationList :");
        pw.println("## duration :" + Arrays.toString(this.mDurationList));
        pw.println("    ");
        pw.println("# ActiveRequestLists :");
        this.mActiveRequestLists.forEach(new BiConsumer() { // from class: com.vivo.services.rms.display.DataCollector$$ExternalSyntheticLambda3
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                DataCollector.lambda$dump$10(pw, (Long) obj, (DataCollector.ActiveRequest) obj2);
            }
        });
        pw.println("    ");
        pw.println("# WindowInteractionStateLists :");
        this.mWindowInteractionStateLists.forEach(new BiConsumer() { // from class: com.vivo.services.rms.display.DataCollector$$ExternalSyntheticLambda4
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                DataCollector.lambda$dump$11(pw, (Long) obj, (DataCollector.WindowInteractionState) obj2);
            }
        });
        pw.println("    ");
        pw.println("# AnomalyRequestLists :");
        pw.println("## " + activeRequestListsToString(this.mAnomalyRequestLists.activeRequestLists, true));
        pw.println("## " + windowInteractionStateToString(this.mAnomalyRequestLists.windowInteractionStateLists, true));
    }

    static /* synthetic */ void lambda$dump$10(PrintWriter pw, Long k, ActiveRequest v) {
        pw.println("  time[" + k + "-" + v.endTime + "] :");
        pw.println("  ActiveRequest :" + v);
    }

    static /* synthetic */ void lambda$dump$11(PrintWriter pw, Long k, WindowInteractionState v) {
        pw.println("  time[" + k + "-" + v.endTime + "] :");
        pw.println("  WindowInteractionState :" + v);
    }

    private static String getTitle(WindowState win) {
        WindowManager.LayoutParams lp = RMWms.getInstance().getAttrs(win);
        return getTitle(lp);
    }

    private static String getTitle(WindowManager.LayoutParams lp) {
        String title = lp.getTitle().toString();
        if (TextUtils.isEmpty(title)) {
            title = "null";
        }
        if (title.indexOf("/") == -1) {
            return lp.packageName + "/" + title;
        }
        return title;
    }
}
