package com.android.server.policy.motion;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.ServiceManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.MotionEvent;
import android.view.WindowManagerPolicyConstants;
import com.android.server.LocalServices;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.input.InputManagerInternal;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.ActivityTaskManagerInternal;
import com.android.server.wm.WindowManagerService;
import com.vivo.common.utils.VLog;
import com.vivo.framework.configuration.ConfigurationManager;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.ContentValuesList;

/* loaded from: classes.dex */
public class FoldAccidentallyTouch implements InputManagerInternal.LidSwitchCallback, WindowManagerPolicyConstants.PointerEventListener {
    private static final String CLEAR_RECORD_ACION = "com.vivo.CLEAR_COUNT_DATA";
    private static final int DEFAULT_CHECK_INTERVAL = 100;
    private static final int DEFAULT_MIN_ANGEL_CHANGE = 10;
    private static final String EVENT_ID_RECORD_FOLD = "F773|10005";
    private static final String EVENT_ID_TRIGGER_PILFER = "F721|10001";
    private static final String FOLD_TOUCH_POLICY_CONFIG_FILE = "/data/bbkcore/InputSystem_FoldAccidentallyTouchPolicy_1.0.xml";
    private static final String INPUT_MANAGER_MODULE_NAME = "F721";
    private static final String INPUT_MANAGER_RECORD_FOLE = "F773";
    private static final String IS_GAME_MODE = "is_game_mode";
    private static final int MSG_INIT_POLICY_CONFIG = 2;
    private static final int MSG_PILFER_POINTER = 1;
    private static final String SWITCH_OFF = "off";
    private static final String SWITCH_ON = "on";
    private static final String TAG = "FoldAccidentallyTouch";
    private static final String TAG_ITEM_ABS_MIN_ANGLE_CHANGE = "abs_min_angle_change";
    private static final String TAG_ITEM_CHECK_INTERVAL = "check_interval";
    private static final String TAG_ITEM_SWITCH_DISABLE_IN_GAMEMODE = "disable_in_gamemode";
    private static final String TAG_ITEM_SWITCH_DISABLE_IN_HOVER = "disable_in_hover";
    private static final String TAG_ITEM_SWITCH_DISABLE_IN_LIDCLOSE = "disable_in_lidclose";
    private static final String TAG_LIST_FOLD_TOUCH_POLICY = "fold_touch_policy";
    private static int mCollectDataLimit = 30;
    ActivityTaskManagerInternal mActivityTaskManagerInternal;
    private AbsConfigurationManager mConfigurationManager;
    private Context mContext;
    private Sensor mFoldStatusSensor;
    private Handler mHandler;
    private boolean mIsGameMode;
    private ContentValuesList mPolicyConfig;
    private boolean mScreenOn;
    private SensorManager mSensorManager;
    private ActivityRecord mTopApp;
    String pointerA_X;
    String pointerA_Y;
    String pointerB_X;
    String pointerB_Y;
    private boolean mFoldSensorRegisted = false;
    private boolean mIsActionDown = false;
    private boolean mStartAngleChecking = false;
    private boolean mIsTriggerPilfer = false;
    private boolean mIsLidOpen = false;
    private int mStartAngle = 0;
    private long mStartCheckTime = 0;
    private boolean mDisableInHover = true;
    private boolean mDisableInLidClose = true;
    private boolean mDisableInGameMode = true;
    private int mCheckInterval = 100;
    private int mCheckMinAngleChange = 10;
    private boolean mSensorFirstChange = false;
    private int mFoldFirstAngle = 0;
    private long mFoldStartCheckTime = 0;
    private List<String> mRecordParams = new ArrayList();
    private int mFoldCheckInterval = 3000;
    private int mFoldAngle = 0;
    private long mFoldAngleCurrentTime = 0;
    private int mCollectDataCount = 0;
    private SensorEventListener mFoldStatusSensorListener = new SensorEventListener() { // from class: com.android.server.policy.motion.FoldAccidentallyTouch.4
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            int angle = (int) event.values[0];
            boolean isHover = ((int) event.values[2]) == 1;
            if (!FoldAccidentallyTouch.this.mSensorFirstChange) {
                FoldAccidentallyTouch.this.mSensorFirstChange = true;
                FoldAccidentallyTouch.this.mFoldFirstAngle = angle;
                FoldAccidentallyTouch.this.mFoldStartCheckTime = System.currentTimeMillis();
                FoldAccidentallyTouch.this.mRecordParams.add(Integer.toString(FoldAccidentallyTouch.this.mFoldFirstAngle) + "_" + Long.toString(FoldAccidentallyTouch.this.mFoldStartCheckTime));
                FoldAccidentallyTouch.this.mHandler.removeCallbacks(FoldAccidentallyTouch.this.mFoldCheckAngleTimeoutRunnable);
                FoldAccidentallyTouch.this.mHandler.postDelayed(FoldAccidentallyTouch.this.mFoldCheckAngleTimeoutRunnable, FoldAccidentallyTouch.this.mFoldCheckInterval);
            } else {
                FoldAccidentallyTouch.this.mFoldAngle = angle;
                FoldAccidentallyTouch.this.mFoldAngleCurrentTime = System.currentTimeMillis();
                FoldAccidentallyTouch.this.mRecordParams.add(Integer.toString(FoldAccidentallyTouch.this.mFoldAngle) + "_" + Long.toString(FoldAccidentallyTouch.this.mFoldAngleCurrentTime));
                FoldAccidentallyTouch.this.mHandler.removeCallbacks(FoldAccidentallyTouch.this.mFoldCheckAngleTimeoutRunnable);
                FoldAccidentallyTouch.this.mHandler.postDelayed(FoldAccidentallyTouch.this.mFoldCheckAngleTimeoutRunnable, FoldAccidentallyTouch.this.mFoldCheckInterval);
            }
            if (!FoldAccidentallyTouch.this.mStartAngleChecking) {
                boolean isNeedCheck = FoldAccidentallyTouch.this.mIsActionDown && FoldAccidentallyTouch.this.checkHover(isHover) && FoldAccidentallyTouch.this.checkLid(FoldAccidentallyTouch.this.mIsLidOpen) && FoldAccidentallyTouch.this.checkGameMode(FoldAccidentallyTouch.this.mIsGameMode);
                boolean isInValidParams = FoldAccidentallyTouch.this.mCheckInterval <= 0 || FoldAccidentallyTouch.this.mCheckMinAngleChange <= 0;
                if (isInValidParams) {
                    isNeedCheck = false;
                }
                if (isNeedCheck) {
                    VLog.d(FoldAccidentallyTouch.TAG, "start check angle:" + angle);
                    FoldAccidentallyTouch.this.mStartAngleChecking = true;
                    FoldAccidentallyTouch.this.mIsTriggerPilfer = false;
                    FoldAccidentallyTouch.this.mStartAngle = angle;
                    FoldAccidentallyTouch.this.mStartCheckTime = SystemClock.uptimeMillis();
                    FoldAccidentallyTouch.this.mHandler.removeCallbacks(FoldAccidentallyTouch.this.mCheckAngleTimeoutRunnable);
                    FoldAccidentallyTouch.this.mHandler.postDelayed(FoldAccidentallyTouch.this.mCheckAngleTimeoutRunnable, FoldAccidentallyTouch.this.mCheckInterval);
                    return;
                }
                return;
            }
            int delta = angle - FoldAccidentallyTouch.this.mStartAngle;
            if (Math.abs(delta) > FoldAccidentallyTouch.this.mCheckMinAngleChange) {
                if (!FoldAccidentallyTouch.this.mIsTriggerPilfer) {
                    VLog.d(FoldAccidentallyTouch.TAG, "trigger , try to cancel touch");
                    FoldAccidentallyTouch.this.mIsTriggerPilfer = true;
                    FoldAccidentallyTouch.this.mHandler.obtainMessage(1).sendToTarget();
                    FoldAccidentallyTouch.this.recordForTriggerPilfer(FoldAccidentallyTouch.this.mStartAngle, SystemClock.uptimeMillis() - FoldAccidentallyTouch.this.mStartCheckTime, delta);
                }
                FoldAccidentallyTouch.this.mStartAngle = angle;
                FoldAccidentallyTouch.this.mHandler.removeCallbacks(FoldAccidentallyTouch.this.mCheckAngleTimeoutRunnable);
                FoldAccidentallyTouch.this.mHandler.postDelayed(FoldAccidentallyTouch.this.mCheckAngleTimeoutRunnable, FoldAccidentallyTouch.this.mCheckInterval);
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    };
    private Runnable mCheckAngleTimeoutRunnable = new Runnable() { // from class: com.android.server.policy.motion.FoldAccidentallyTouch.5
        @Override // java.lang.Runnable
        public void run() {
            FoldAccidentallyTouch.this.mStartAngleChecking = false;
        }
    };
    private Runnable mFoldCheckAngleTimeoutRunnable = new Runnable() { // from class: com.android.server.policy.motion.FoldAccidentallyTouch.6
        @Override // java.lang.Runnable
        public void run() {
            FoldAccidentallyTouch.this.mTopApp = FoldAccidentallyTouch.this.mActivityTaskManagerInternal.getTopActivityRecord();
            String pointerA = FoldAccidentallyTouch.this.pointerA_X + "_" + FoldAccidentallyTouch.this.pointerA_Y;
            String pointerB = FoldAccidentallyTouch.this.pointerB_X + "_" + FoldAccidentallyTouch.this.pointerB_Y;
            String[] parts = ((String) FoldAccidentallyTouch.this.mRecordParams.get(FoldAccidentallyTouch.this.mRecordParams.size() - 1)).split("_");
            if (FoldAccidentallyTouch.this.mFoldFirstAngle > Integer.parseInt(parts[0])) {
                FoldAccidentallyTouch.this.collectFoldData(FoldAccidentallyTouch.this.mFoldFirstAngle, parts[0], FoldAccidentallyTouch.this.mFoldStartCheckTime, parts[1], FoldAccidentallyTouch.this.mRecordParams, pointerA, pointerB, FoldAccidentallyTouch.this.mTopApp);
            }
            FoldAccidentallyTouch.this.mRecordParams.clear();
            FoldAccidentallyTouch foldAccidentallyTouch = FoldAccidentallyTouch.this;
            FoldAccidentallyTouch foldAccidentallyTouch2 = FoldAccidentallyTouch.this;
            FoldAccidentallyTouch foldAccidentallyTouch3 = FoldAccidentallyTouch.this;
            FoldAccidentallyTouch.this.pointerB_Y = "";
            foldAccidentallyTouch3.pointerB_X = "";
            foldAccidentallyTouch2.pointerA_Y = "";
            foldAccidentallyTouch.pointerA_X = "";
            FoldAccidentallyTouch.this.mSensorFirstChange = false;
        }
    };
    private BroadcastReceiver mClearCountReceiver = new BroadcastReceiver() { // from class: com.android.server.policy.motion.FoldAccidentallyTouch.7
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            char c;
            String action = intent.getAction();
            switch (action.hashCode()) {
                case 1002899105:
                    if (action.equals(FoldAccidentallyTouch.CLEAR_RECORD_ACION)) {
                        c = 0;
                        break;
                    }
                default:
                    c = 65535;
                    break;
            }
            switch (c) {
                case 0:
                    FoldAccidentallyTouch.this.mCollectDataCount = 0;
                    break;
            }
        }
    };

    public FoldAccidentallyTouch(Context context, Looper looper) {
        this.mIsGameMode = false;
        this.mContext = context;
        this.mHandler = new FoldStatusSensorHandler(looper);
        this.mSensorManager = (SensorManager) this.mContext.getSystemService("sensor");
        this.mFoldStatusSensor = this.mSensorManager.getDefaultSensor(36);
        ((InputManagerInternal) LocalServices.getService(InputManagerInternal.class)).registerLidSwitchCallback(this);
        WindowManagerService wms = ServiceManager.getService("window");
        wms.registerPointerEventListener(this, 0);
        ContentObserver co = new ContentObserver(this.mHandler) { // from class: com.android.server.policy.motion.FoldAccidentallyTouch.1
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange) {
                FoldAccidentallyTouch.this.mIsGameMode = Settings.System.getIntForUser(FoldAccidentallyTouch.this.mContext.getContentResolver(), "is_game_mode", 0, -2) == 1;
                VLog.d(FoldAccidentallyTouch.TAG, "isGameMode:" + FoldAccidentallyTouch.this.mIsGameMode);
            }
        };
        ContentResolver resolver = this.mContext.getContentResolver();
        resolver.registerContentObserver(Settings.System.getUriFor("is_game_mode"), false, co, -1);
        this.mIsGameMode = Settings.System.getIntForUser(this.mContext.getContentResolver(), "is_game_mode", 0, -2) == 1;
        this.mConfigurationManager = ConfigurationManager.getInstance();
        this.mHandler.obtainMessage(2).sendToTarget();
        this.mActivityTaskManagerInternal = (ActivityTaskManagerInternal) LocalServices.getService(ActivityTaskManagerInternal.class);
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(CLEAR_RECORD_ACION);
        this.mContext.registerReceiver(this.mClearCountReceiver, intentFilter, null, null, 2);
        setRepeatingAlarm();
    }

    public void onPointerEvent(MotionEvent motionEvent) {
        boolean isLandScape = this.mContext.getResources().getConfiguration().orientation == 2;
        int w = -1;
        int h = -1;
        if (!isLandScape) {
            w = this.mContext.getResources().getDisplayMetrics().widthPixels;
            h = this.mContext.getResources().getDisplayMetrics().heightPixels;
        }
        switch (motionEvent.getActionMasked()) {
            case 0:
                this.pointerA_X = String.format("%.3f", Float.valueOf(motionEvent.getX(motionEvent.getActionIndex()) / w));
                this.pointerA_Y = String.format("%.3f", Float.valueOf(motionEvent.getY(motionEvent.getActionIndex()) / h));
                this.mIsActionDown = true;
                break;
            case 1:
            case 3:
                this.mIsActionDown = false;
                break;
            case 5:
                this.pointerB_X = String.format("%.3f", Float.valueOf(motionEvent.getX(motionEvent.getActionIndex()) / w));
                this.pointerB_Y = String.format("%.3f", Float.valueOf(motionEvent.getY(motionEvent.getActionIndex()) / h));
                break;
        }
    }

    public void notifyLidSwitchChanged(long whenNanos, boolean lidOpen) {
        this.mIsLidOpen = lidOpen;
        VLog.d(TAG, "lidOpen:" + lidOpen);
    }

    public void onScreenTurnOn(int displayId) {
        if (displayId != 0) {
            return;
        }
        VLog.d(TAG, "onScreenTurnOn displayId:" + displayId);
        this.mScreenOn = true;
        this.mHandler.post(new Runnable() { // from class: com.android.server.policy.motion.FoldAccidentallyTouch.2
            @Override // java.lang.Runnable
            public void run() {
                FoldAccidentallyTouch.this.registerFoldSensor(true);
            }
        });
    }

    public void onScreenTurnOff(int displayId) {
        if (displayId != 0) {
            return;
        }
        VLog.d(TAG, "onScreenTurnOff displayId:" + displayId);
        this.mScreenOn = false;
        this.mHandler.post(new Runnable() { // from class: com.android.server.policy.motion.FoldAccidentallyTouch.3
            @Override // java.lang.Runnable
            public void run() {
                FoldAccidentallyTouch.this.registerFoldSensor(false);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerFoldSensor(boolean reg) {
        try {
            VLog.d(TAG, "register fold sensor mFoldSensorRegisted:" + this.mFoldSensorRegisted + " reg:" + reg);
            if (reg && !this.mFoldSensorRegisted) {
                this.mSensorManager.registerListener(this.mFoldStatusSensorListener, this.mFoldStatusSensor, 3, this.mHandler);
                this.mFoldSensorRegisted = true;
            } else if (!reg && this.mFoldSensorRegisted) {
                this.mSensorManager.unregisterListener(this.mFoldStatusSensorListener);
                this.mFoldSensorRegisted = false;
            }
        } catch (Exception e) {
            VLog.e(TAG, " register sensor cause exception", e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean checkHover(boolean isHover) {
        return (this.mDisableInHover && isHover) ? false : true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean checkLid(boolean lidopen) {
        if (this.mDisableInLidClose) {
            return lidopen;
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean checkGameMode(boolean isGameMode) {
        return (this.mDisableInGameMode && isGameMode) ? false : true;
    }

    private class FoldStatusSensorHandler extends Handler {
        public FoldStatusSensorHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws NumberFormatException {
            switch (msg.what) {
                case 1:
                    VLog.d(FoldAccidentallyTouch.TAG, "try to pilferAllPointerEvent");
                    ((InputManagerInternal) LocalServices.getService(InputManagerInternal.class)).pilferAllPointerEvent(0);
                    break;
                case 2:
                    FoldAccidentallyTouch.this.updatePolicyConfig();
                    FoldAccidentallyTouch.this.registerConfigObserver();
                    break;
            }
        }
    }

    private final class PolicyObserver extends ConfigurationObserver {
        private PolicyObserver() {
        }

        public void onConfigChange(String file, String name) throws NumberFormatException {
            VLog.d(FoldAccidentallyTouch.TAG, "onConfigChange file:" + file + " name:" + name);
            FoldAccidentallyTouch.this.updatePolicyConfig();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerConfigObserver() {
        this.mConfigurationManager.registerObserver(this.mPolicyConfig, new PolicyObserver());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updatePolicyConfig() throws NumberFormatException {
        this.mPolicyConfig = this.mConfigurationManager.getContentValuesList(FOLD_TOUCH_POLICY_CONFIG_FILE, TAG_LIST_FOLD_TOUCH_POLICY);
        if (this.mPolicyConfig == null) {
            this.mPolicyConfig = new ContentValuesList(TAG_LIST_FOLD_TOUCH_POLICY, FOLD_TOUCH_POLICY_CONFIG_FILE, true);
        }
        this.mDisableInHover = !"off".equals(this.mPolicyConfig.getValue(TAG_ITEM_SWITCH_DISABLE_IN_HOVER));
        this.mDisableInGameMode = !"off".equals(this.mPolicyConfig.getValue(TAG_ITEM_SWITCH_DISABLE_IN_GAMEMODE));
        this.mDisableInLidClose = !"off".equals(this.mPolicyConfig.getValue(TAG_ITEM_SWITCH_DISABLE_IN_LIDCLOSE));
        int temp = safeInt(this.mPolicyConfig.getValue(TAG_ITEM_CHECK_INTERVAL), 100);
        this.mCheckInterval = temp < 0 ? 0 : temp;
        int temp2 = safeInt(this.mPolicyConfig.getValue(TAG_ITEM_ABS_MIN_ANGLE_CHANGE), 10);
        this.mCheckMinAngleChange = temp2 >= 0 ? temp2 : 0;
        VLog.d(TAG, "updateConfig mDisableInHover:" + this.mDisableInHover + " mDisableInGameMode:" + this.mDisableInGameMode + " mDisableInLidClose:" + this.mDisableInLidClose + " mCheckInterval:" + this.mCheckInterval + " mCheckMinAngleChange:" + this.mCheckMinAngleChange);
    }

    private int safeInt(String value, int def) throws NumberFormatException {
        try {
            int result = Integer.parseInt(value);
            return result;
        } catch (Exception e) {
            return def;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void recordForTriggerPilfer(int startAngle, long interval, int deltaAngle) {
        VLog.d(TAG, "startAngle:" + startAngle + " interval:" + interval + " ms  deltaAngle:" + deltaAngle);
        HashMap<String, String> params = new HashMap<>();
        params.put("start_check_angle", String.valueOf(startAngle));
        params.put("trigger_interval_time", String.valueOf(interval));
        params.put("trigger_delta_angle", String.valueOf(deltaAngle));
        EventTransfer.getInstance().singleEvent(INPUT_MANAGER_MODULE_NAME, EVENT_ID_TRIGGER_PILFER, System.currentTimeMillis(), 0L, params);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void collectFoldData(int startAngle, String endAngle, long startTime, String endTime, List<String> angleInfo, String pointerA, String pointerB, ActivityRecord topApp) {
        if (this.mCollectDataCount < mCollectDataLimit) {
            HashMap<String, String> params = new HashMap<>();
            params.put("start_angle", String.valueOf(startAngle));
            params.put("end_angle", endAngle);
            params.put(VivoMediaMetricsHWContent.ThreadExceptionInfo.STARTTIME, String.valueOf(startTime));
            params.put("ent_time", endTime);
            params.put("angle_time_info", angleInfo.toString());
            params.put("A_location", pointerA);
            params.put("B_location", pointerB);
            params.put("screen", String.valueOf(this.mScreenOn));
            params.put("topApp", topApp != null ? topApp.toString() : "");
            EventTransfer.getInstance().singleEvent(INPUT_MANAGER_RECORD_FOLE, EVENT_ID_RECORD_FOLD, System.currentTimeMillis(), 0L, params);
            this.mCollectDataCount++;
        }
    }

    private void setRepeatingAlarm() {
        AlarmManager alarmManager = (AlarmManager) this.mContext.getSystemService("alarm");
        Intent intent = new Intent(CLEAR_RECORD_ACION);
        PendingIntent alarmIntent = PendingIntent.getBroadcast(this.mContext, 0, intent, VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(System.currentTimeMillis());
        calendar.set(11, 0);
        calendar.set(12, 0);
        calendar.set(13, 0);
        alarmManager.setRepeating(1, calendar.getTimeInMillis(), 86400000L, alarmIntent);
    }
}
