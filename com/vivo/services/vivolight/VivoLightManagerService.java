package com.vivo.services.vivolight;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.hardware.camera2.CameraManager;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.PowerManager;
import android.os.RemoteException;
import android.os.SystemClock;
import android.os.UserHandle;
import android.provider.Settings;
import android.util.SparseArray;
import com.android.internal.notification.SystemNotificationChannels;
import com.android.server.LocalServices;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.vivo.services.rms.ProcessList;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.NoSuchElementException;
import vendor.pixelworks.hardware.display.VendorConfig;
import vendor.vivo.hardware.vlight.VlightMultiState;
import vendor.vivo.hardware.vlight.VlightState;
import vivo.app.vivolight.ConstantDurSegment;
import vivo.app.vivolight.FlowingSegment;
import vivo.app.vivolight.ILightChangeCallback;
import vivo.app.vivolight.IVivoLightManager;
import vivo.app.vivolight.MarqueeSegment;
import vivo.app.vivolight.ParamsSegment;
import vivo.app.vivolight.PrebakeSegment;
import vivo.app.vivolight.SegmentBase;
import vivo.app.vivolight.VivoLightRecord;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoLightManagerService extends IVivoLightManager.Stub {
    private static final String ANIMATION_CUSTOM_PATH_PREFIX = "/vendor/etc/vlight_custom_";
    private static final String ANIMATION_DEFAULT_PATH_PREFIX = "/vendor/etc/vlight_default_";
    private static final String ANIMATION_PATH_SUFFIX = ".json";
    private static final int MSG_UPDATE = 1;
    private static final int MSG_UPDATE_DELAY = 2;
    public static final String TAG = "DynamicLight-VivoLightManagerService";
    private static VivoLightManagerService sInstance;
    private int lastId;
    private Context mContext;
    private int mEndWayButtonFlag;
    private int mEndWayUnlockFlag;
    private final Handler mHandler;
    private ILightCreator mLightCreator;
    private final LightHandler mLightHandler;
    private final HandlerThread mLightHandlerThread;
    private MusicLightPlayer mMusicLightPlayer;
    private SavePowerUtil mSavePowerUtil;
    private SettingCommonHandler mSettingManagerUtil;
    private VivoLightInfoParse mVivoLightInfoParse;
    private boolean mVlightServiceReady;
    private final PowerManager.WakeLock mWakeLock;
    private long vcdStartTime;
    private final Object mLock = new Object();
    private PlayRecorder mPlayRecorder = new PlayRecorder();
    private final List<VivoLightRecord> mPlayLightInfos = new ArrayList();
    private final SparseArray<CallbackRecord> mCallbacks = new SparseArray<>();
    private final HashMap<Integer, ProcessObserver> mProcessObservers = new HashMap<>();
    private boolean mIsLockFlag = false;
    private boolean mScreenOffLockStatus = false;
    private boolean mIsScreenOff = false;
    private boolean mCameraOn = false;
    private volatile int mCurrentMediaVol = 10;
    private final VivoLightManagerInternal mInternalService = new VivoLightManagerInternal() { // from class: com.vivo.services.vivolight.VivoLightManagerService.1
        @Override // com.vivo.services.vivolight.VivoLightManagerInternal
        public int displayUnlockCallback(boolean flag) {
            VSlog.d(VivoLightManagerService.TAG, "displayUnlockCallback, flag=" + flag);
            VivoLightManagerService.this.mIsLockFlag = flag;
            if (!flag) {
                VivoLightManagerService.this.mEndWayUnlockFlag = 1;
                VivoLightManagerService.this.stopLightByLightType(400, null);
                VivoLightManagerService.this.stopLightByLightType(512, null);
                if (VivoLightManagerService.this.mSavePowerUtil != null) {
                    VivoLightManagerService.this.mSavePowerUtil.cancleLowPowerForUnlock();
                    return 0;
                }
                return 0;
            }
            return 0;
        }

        @Override // com.vivo.services.vivolight.VivoLightManagerInternal
        public int physicalButtonCallback() {
            VSlog.d(VivoLightManagerService.TAG, "physicalButtonCallback");
            VivoLightManagerService.this.mEndWayButtonFlag = 1;
            VivoLightManagerService.this.stopLightByLightType(300, null);
            return 0;
        }
    };
    private final CameraManager.TorchCallback mTorchCallback = new CameraManager.TorchCallback() { // from class: com.vivo.services.vivolight.VivoLightManagerService.2
        @Override // android.hardware.camera2.CameraManager.TorchCallback
        public void onTorchModeUnavailable(String cameraId) {
            VSlog.e(VivoLightManagerService.TAG, "Open camera, onTorchModeUnavailable cameraId:" + cameraId);
            if ("0".equals(cameraId)) {
                VivoLightManagerService.this.mCameraOn = true;
                VivoLightManagerService.this.flushLightStatus();
            }
        }

        @Override // android.hardware.camera2.CameraManager.TorchCallback
        public void onTorchStrengthLevelChanged(String cameraId, int newStrengthLevel) {
            VSlog.e(VivoLightManagerService.TAG, "onTorchStrengthLevelChanged cameraId:" + cameraId + " newStrengthLevel:" + newStrengthLevel);
        }

        @Override // android.hardware.camera2.CameraManager.TorchCallback
        public void onTorchModeChanged(String cameraId, boolean enable) {
            VSlog.e(VivoLightManagerService.TAG, "onTorchModeChange cameraId:" + cameraId + " enable:" + enable);
            if ("0".equals(cameraId) && !enable) {
                VivoLightManagerService.this.mCameraOn = false;
                VivoLightManagerService.this.flushLightStatus();
            } else if ("0".equals(cameraId) && enable && FeatureConfig.IS_SHARE_TORCH) {
                VivoLightManagerService.this.mCameraOn = true;
                VivoLightManagerService.this.flushLightStatus();
            }
        }
    };
    private BroadcastReceiver mIntentReceiver = new BroadcastReceiver() { // from class: com.vivo.services.vivolight.VivoLightManagerService.3
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent.getAction().equals("android.intent.action.SCREEN_OFF")) {
                if (VivoLightManagerService.this.mSavePowerUtil != null) {
                    VivoLightManagerService.this.mSavePowerUtil.triggerLowPowerLight();
                }
                VivoLightManagerService.this.mIsScreenOff = true;
                VivoLightManagerService.this.mScreenOffLockStatus = VivoLightManagerService.this.mIsLockFlag;
                if (VivoLightManagerService.this.mSettingManagerUtil.getBreathingLightOpenMode() == 1) {
                    VivoLightManagerService.this.mSettingManagerUtil.resetTimelimitStatus();
                }
                VSlog.d(VivoLightManagerService.TAG, "Screen OFF");
                return;
            }
            if (intent.getAction().equals("android.intent.action.SCREEN_ON")) {
                VivoLightManagerService.this.mIsScreenOff = false;
                VSlog.d(VivoLightManagerService.TAG, "Screen ON");
                if (VivoLightManagerService.this.mIsLockFlag == VivoLightManagerService.this.mScreenOffLockStatus && !VivoLightManagerService.this.mIsLockFlag) {
                    VivoLightManagerService.this.mEndWayUnlockFlag = 1;
                    VivoLightManagerService.this.stopLightByLightType(400, null);
                    return;
                }
                return;
            }
            if (intent.getAction().equals("android.intent.action.USER_SWITCHED")) {
                int currentUserId = intent.getIntExtra("android.intent.extra.user_handle", 0);
                VivoLightManagerService.this.stopLightByLightType(502, null);
                VivoLightManagerService.this.mSettingManagerUtil.userChangeHandler(currentUserId);
                VSlog.d(VivoLightManagerService.TAG, "User change " + currentUserId);
                return;
            }
            if (intent.getAction().equals("com.vivo.MOOD_VLIGHT_DATA_CH")) {
                VSlog.d(VivoLightManagerService.TAG, "Mood light close++++++++");
                VivoLightManagerService.this.stopLightByLightType(502, null);
                VivoLightManagerService.this.handleMoodLightNotification(false);
                Settings.Secure.putIntForUser(VivoLightManagerService.this.mContext.getContentResolver(), "vivo_rear_atmosphere_light_effect_toggle_state", 0, -2);
            }
        }
    };

    private class PlayRecorder {
        public int lightId = -1;
        public int lightType = 0;
        public int playSegIdx = -1;
        public int brightness = 0;
        public int identity = 0;
        public boolean followAudioFlag = false;

        PlayRecorder() {
        }

        public void updatePlayRecorder(int lightId, int lightType, int idx, int brightness, int identity, boolean followAudioFlag) {
            this.lightId = lightId;
            this.lightType = lightType;
            this.playSegIdx = idx;
            this.brightness = brightness;
            this.identity = identity;
            this.followAudioFlag = followAudioFlag;
        }

        public void clearPlayRecorder() {
            this.lightId = -1;
            this.lightType = 0;
            this.playSegIdx = -1;
            this.brightness = 0;
            this.identity = 0;
            this.followAudioFlag = false;
        }
    }

    private class LightHandler extends Handler {
        LightHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            int what = msg.what;
            VSlog.d(VivoLightManagerService.TAG, "receive message what=" + what);
            switch (what) {
                case 1:
                case 2:
                    VivoLightManagerService.this.updateLight();
                    break;
            }
        }
    }

    private final class DisplayLockCameraContentObserver extends ContentObserver {
        DisplayLockCameraContentObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            int value = Settings.System.getIntForUser(VivoLightManagerService.this.mContext.getContentResolver(), "keyguard_launch_camera_state", -1, -2);
            VSlog.d(VivoLightManagerService.TAG, "DisplayLockCameraContentObserver self:" + selfChange + " value: " + value);
            if (VivoLightManagerService.this.mIsLockFlag && value == 1) {
                VivoLightManagerService.this.mEndWayUnlockFlag = 1;
                VivoLightManagerService.this.stopLightByLightType(400, null);
            }
        }
    }

    public static synchronized VivoLightManagerService getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new VivoLightManagerService(context);
        }
        return sInstance;
    }

    private void notifyUpdateLight() {
        if (this.mLightHandler == null) {
            VSlog.e(TAG, "Light handler not init");
            return;
        }
        this.mLightHandler.removeMessages(1);
        this.mLightHandler.removeMessages(2);
        this.mLightHandler.sendEmptyMessage(1);
    }

    private void notifyUpdateLight(long time) {
        this.mLightHandler.removeMessages(2);
        this.mLightHandler.sendEmptyMessageDelayed(2, time);
    }

    private VivoLightManagerService(Context context) {
        this.mVlightServiceReady = false;
        VSlog.d(TAG, "vlight construct");
        this.mContext = context;
        this.mHandler = new Handler(Looper.myLooper());
        PowerManager pm = (PowerManager) context.getSystemService(PowerManager.class);
        this.mWakeLock = pm.newWakeLock(1, "blight");
        this.mSettingManagerUtil = new SettingCommonHandler(this.mContext, this.mHandler, this);
        this.mVivoLightInfoParse = new VivoLightInfoParse();
        if (FeatureConfig.LIGHT_CASE == 6) {
            if (FeatureConfig.IS_EX_PROJECT) {
                this.mLightCreator = new LightEffectCreatorFx(context, this.mSettingManagerUtil);
            } else {
                this.mLightCreator = new LightEffectCreator(context, this.mSettingManagerUtil);
            }
        } else if (FeatureConfig.LIGHT_CASE == 5) {
            this.mLightCreator = new LightEffectV5Creator(context, this.mSettingManagerUtil);
        } else if (FeatureConfig.LIGHT_CASE == 7) {
            this.mLightCreator = new LightEffectV7Creator(context, this.mSettingManagerUtil);
        } else {
            this.mLightCreator = new LightEffectV3Creator(context, this.mSettingManagerUtil);
        }
        this.mLightHandlerThread = new HandlerThread(TAG);
        this.mLightHandlerThread.start();
        this.mLightHandler = new LightHandler(this.mLightHandlerThread.getLooper());
        this.mSavePowerUtil = new SavePowerUtil(this.mContext, this);
        CameraManager mCameraManager = (CameraManager) this.mContext.getSystemService("camera");
        if (mCameraManager != null) {
            mCameraManager.registerTorchCallback(this.mTorchCallback, (Handler) null);
        }
        IntentFilter filter = new IntentFilter();
        filter.addAction("android.intent.action.SCREEN_OFF");
        filter.addAction("android.intent.action.SCREEN_ON");
        filter.addAction("android.intent.action.USER_SWITCHED");
        if (FeatureConfig.supportMoodLight()) {
            filter.addAction("com.vivo.MOOD_VLIGHT_DATA_CH");
        }
        this.mContext.registerReceiver(this.mIntentReceiver, filter, 2);
        this.mMusicLightPlayer = new MusicLightPlayer(this.mContext, this);
        LocalServices.addService(VivoLightManagerInternal.class, this.mInternalService);
        this.mVlightServiceReady = true;
    }

    public boolean isCancelLowPowerForUnlockAndScreenOff() {
        return (this.mIsLockFlag || this.mIsScreenOff) ? false : true;
    }

    public void setMediaVol(int vol) {
        this.mCurrentMediaVol = vol;
    }

    public void flushLightStatus(int lightType) {
        synchronized (this.mLock) {
            int idx = findVivoLightRecordLocked(lightType, null);
            if (idx >= 0) {
                notifyUpdateLight();
            }
        }
    }

    public void flushLightStatus() {
        notifyUpdateLight();
    }

    public void updateChargeLight(int change) {
        int chargeId;
        VSlog.d(TAG, "Charge follow level toggle change, flag=" + change);
        if (this.mSavePowerUtil == null || this.mLightCreator == null) {
            VSlog.e(TAG, "mSavePowerUtil or mLightCreator null");
            return;
        }
        if (FeatureConfig.supportChargeLightType() == 2) {
            chargeId = VendorConfig.TYPE_MAX;
        } else {
            chargeId = ProcessList.SERVICE_B_ADJ;
        }
        synchronized (this.mLock) {
            int numListeners = this.mPlayLightInfos.size();
            for (int i = 0; i < numListeners; i++) {
                VivoLightRecord vivoLightRecord = this.mPlayLightInfos.get(i);
                if (vivoLightRecord.getLightType() == chargeId && !vivoLightRecord.getPreviewFlag()) {
                    this.mLightCreator.updateChargeSegments(vivoLightRecord, this.mSavePowerUtil.getCurrentPowerLevel());
                }
            }
        }
        notifyUpdateLight();
    }

    public void updateMoodRecord(int change) {
        VSlog.d(TAG, "updateMoodRecord, change=" + change);
        if (this.mLightCreator == null) {
            VSlog.e(TAG, "mLightCreator null");
            return;
        }
        synchronized (this.mLock) {
            int numListeners = this.mPlayLightInfos.size();
            for (int i = 0; i < numListeners; i++) {
                VivoLightRecord vivoLightRecord = this.mPlayLightInfos.get(i);
                if (vivoLightRecord.getLightType() == 502 && !vivoLightRecord.getPreviewFlag()) {
                    this.mLightCreator.updateMoodSegments(vivoLightRecord);
                }
            }
        }
        notifyUpdateLight();
    }

    public int playMusicLight(IBinder binder, String pkg, int uid, int pid) {
        if (this.mLightCreator == null) {
            VSlog.e(TAG, "mLightCreator null");
            return -1;
        }
        VivoLightRecord record = new VivoLightRecord(FeatureConfig.LIGHT_CASE, uid, pkg, 710, false, false, 0);
        this.mLightCreator.setMusicSegments(record, false);
        record.setIncomingAudioFollowFlag(true);
        record.setActualCallerPid(pid);
        int lightId = startLight(binder, record);
        return lightId;
    }

    public void updateMediaRecord(int change) {
        VSlog.d(TAG, "updateMediaRecord, change=" + change);
        if (this.mLightCreator == null) {
            VSlog.e(TAG, "mLightCreator null");
            return;
        }
        synchronized (this.mLock) {
            int numListeners = this.mPlayLightInfos.size();
            for (int i = 0; i < numListeners; i++) {
                VivoLightRecord vivoLightRecord = this.mPlayLightInfos.get(i);
                if (vivoLightRecord.getLightType() == 710 && !vivoLightRecord.getPreviewFlag()) {
                    this.mLightCreator.setMusicSegments(vivoLightRecord, true);
                }
            }
        }
        notifyUpdateLight();
    }

    /* JADX WARN: Multi-variable type inference failed */
    public int playChargeLightFx(int type) {
        int ret;
        switch (type) {
            case 0:
                VivoLightRecord record = new VivoLightRecord(FeatureConfig.LIGHT_CASE, "com.vivo.charge", VendorConfig.TYPE_MAX, false, false, 0);
                startLight(this, record);
                return 0;
            case 1:
                synchronized (this.mLock) {
                    ret = findVivoLightRecordLocked(512, "com.vivo.charge");
                }
                if (ret < 0) {
                    VivoLightRecord record2 = new VivoLightRecord(FeatureConfig.LIGHT_CASE, "com.vivo.charge", 512, false, false, 300000);
                    startLight(this, record2);
                    return 0;
                }
                return 0;
            case 2:
                VivoLightRecord record3 = new VivoLightRecord(FeatureConfig.LIGHT_CASE, "com.vivo.charge", 513, false, true, 2);
                startLight(this, record3);
                return 0;
            case 3:
                VivoLightRecord record4 = new VivoLightRecord(FeatureConfig.LIGHT_CASE, "com.vivo.charge", 514, false, true, 2);
                startLight(this, record4);
                return 0;
            default:
                return 0;
        }
    }

    public boolean checkAndUpdateMusicAppSingleVol(String pkg, int vol) {
        if (this.mSettingManagerUtil == null) {
            VSlog.d(TAG, "mSettingManagerUtil null");
            return false;
        }
        return this.mSettingManagerUtil.checkAndUpdateMusicAppSingleVol(pkg, vol);
    }

    public void changeMainToggleForSaveMode(int type, boolean flag) {
        if (this.mSettingManagerUtil == null) {
            VSlog.d(TAG, "mSettingManagerUtil null");
        } else {
            this.mSettingManagerUtil.saveModeChangeMainToggleStatus(type, flag);
        }
    }

    public void handleMoodLightNotification(boolean flag) {
        if (!FeatureConfig.supportMoodLight()) {
            return;
        }
        VSlog.d(TAG, "handleMoodLightNotification +++ " + flag);
        if (flag) {
            NotificationManager notificationManager = (NotificationManager) this.mContext.getSystemService(NotificationManager.class);
            if (notificationManager == null) {
                VSlog.e(TAG, "Notification service null");
                return;
            }
            long identity = Binder.clearCallingIdentity();
            try {
                Intent jumpIntent = new Intent();
                jumpIntent.setAction("android.intent.action.MAIN");
                ComponentName component = new ComponentName("com.android.settings", "com.android.settings.SubSettings");
                jumpIntent.setComponent(component);
                jumpIntent.putExtra(":settings:show_fragment", "com.vivo.settings.accessibility.rear.VivoAtmosphereEffectsSettings");
                Intent mMoodIntent = new Intent("com.vivo.MOOD_VLIGHT_DATA_CH");
                PendingIntent mPendingIntent = PendingIntent.getBroadcast(this.mContext, 0, mMoodIntent, VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
                String channel = SystemNotificationChannels.SYSTEM_LIGHT_ATOMOSPHERE_CHANNEL;
                Notification.Builder builder = new Notification.Builder(this.mContext, channel);
                builder.setSmallIcon(50465288).setContentTitle(getAtomosphereNotificationString()).setOngoing(true).setContentIntent(PendingIntent.getActivityAsUser(this.mContext, 0, jumpIntent, 201326592, null, UserHandle.CURRENT)).addAction(50465289, this.mContext.getResources().getString(51249549), mPendingIntent);
                notificationManager.notifyAsUser("VLIGHT_MOOD", 24081104, builder.build(), UserHandle.CURRENT);
                return;
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }
        NotificationManager notificationManager2 = (NotificationManager) this.mContext.getSystemService(NotificationManager.class);
        if (notificationManager2 == null) {
            VSlog.e(TAG, "Notification service null");
        } else {
            VSlog.d(TAG, "handleMoodLightNotification xxxxx + " + flag);
            notificationManager2.cancelAsUser("VLIGHT_MOOD", 24081104, UserHandle.CURRENT);
        }
    }

    private String getAtomosphereNotificationString() throws Resources.NotFoundException, PackageManager.NameNotFoundException {
        int resourceId;
        PackageManager pm = this.mContext.getPackageManager();
        if (pm == null) {
            return "氛围灯效已开启";
        }
        String retName = "氛围灯效已开启";
        try {
            Resources res = pm.getResourcesForApplication("com.android.settings");
            if (res == null || (resourceId = res.getIdentifier("vivo_rear_lighting_effect_atmosphere_lighting_effects", "string", "com.android.settings")) == 0) {
                return "氛围灯效已开启";
            }
            retName = res.getString(resourceId);
            VSlog.d(TAG, "str= " + retName);
            return retName;
        } catch (Exception e) {
            VSlog.e(TAG, "got error: " + e);
            return retName;
        }
    }

    private boolean isSupportLight() {
        return FeatureConfig.LIGHT_CASE > 0;
    }

    private boolean isTimeLimitActivate() {
        if (this.mSettingManagerUtil == null) {
            VSlog.d(TAG, "mSettingManagerUtil null");
            return false;
        }
        return this.mSettingManagerUtil.getTimelimitStatus();
    }

    private boolean shouldIgnoreVlightBefore(VivoLightRecord record) {
        int offFlag = record.getOffFlag();
        if ((offFlag & 1) != 0 && !this.mIsLockFlag) {
            if ((offFlag & 4) != 0) {
                if (!this.mIsScreenOff && record.getSpecialScreenOnTrigger() == 0) {
                    VSlog.e(TAG, "Ignore for display no lock and Screen on");
                    return true;
                }
            } else {
                VSlog.e(TAG, "Ignore for display unlock");
                return true;
            }
        }
        if ((offFlag & 32) != 0 && !this.mSettingManagerUtil.getMainToggleStatus()) {
            VSlog.d(TAG, "Ignore for main toggle close");
            return true;
        }
        if ((offFlag & 128) != 0) {
            if (this.mSettingManagerUtil.getIncomingToggleStatus()) {
                Bundle extra = record.getExtra();
                if (extra != null) {
                    String str = extra.getString("vlight_phone_number");
                    VSlog.e(TAG, "Phone ---> " + str);
                    if (str != null) {
                        if (this.mSettingManagerUtil.shouldIgnoreIncoming(str)) {
                            VSlog.e(TAG, "Ignore for invalid phone number -" + str);
                            return true;
                        }
                    } else {
                        VSlog.e(TAG, "Ignore for null phone number 2");
                        return true;
                    }
                } else {
                    VSlog.e(TAG, "Ignore for null phone number 1");
                    return true;
                }
            } else {
                VSlog.d(TAG, "Ignore for incoming toggle close");
                return true;
            }
        }
        if ((offFlag & 256) != 0) {
            if (this.mSettingManagerUtil.getNotificationToggleStatus()) {
                if (!this.mSettingManagerUtil.checkNotificationSupport(record.getPackageName())) {
                    VSlog.d(TAG, "Ignore for notification pkg not include");
                    return true;
                }
            } else {
                VSlog.d(TAG, "Ignore for notification toggle close");
                return true;
            }
        }
        if ((offFlag & 1024) != 0 && !this.mSettingManagerUtil.getChargeToggleStatus()) {
            VSlog.d(TAG, "Ignore for charge toggle close");
            return true;
        }
        if ((offFlag & 8) != 0 && !isTimeLimitActivate()) {
            VSlog.d(TAG, "Ignore light for time limit");
            return true;
        }
        if ((32768 & offFlag) != 0 && this.mSettingManagerUtil.getGameModeStatus()) {
            VSlog.d(TAG, "Ignore light for game mode");
            return true;
        }
        if ((131072 & offFlag) != 0 && !this.mSettingManagerUtil.getChargeLowPowerToggleStatus()) {
            VSlog.d(TAG, "Ignore light for charge low power toggle close");
            return true;
        }
        if ((262144 & offFlag) != 0 && !this.mSettingManagerUtil.getChargeFullToggleStatus()) {
            VSlog.d(TAG, "Ignore light for charge full  toggle close");
            return true;
        }
        if ((1048576 & offFlag) != 0 && !this.mSettingManagerUtil.getAtmosphereToggleStatus()) {
            VSlog.d(TAG, "Ignore light for atmosphere toggle close");
            return true;
        }
        return false;
    }

    private boolean shouldSkipVlightLast(VivoLightRecord record) {
        int offFlag = record.getOffFlag();
        if ((offFlag & 64) != 0 && !this.mSettingManagerUtil.getMainToggleStatus()) {
            VSlog.d(TAG, "Skip Running main toggle close");
            return true;
        }
        if ((offFlag & 2048) != 0 && !this.mSettingManagerUtil.getChargeToggleStatus()) {
            VSlog.d(TAG, "Skip for charge toggle close");
            return true;
        }
        if ((offFlag & 512) != 0) {
            if (!this.mSettingManagerUtil.getMediaToggleStatus()) {
                VSlog.d(TAG, "Skip Running media toggle close");
                return true;
            }
            if (!this.mSettingManagerUtil.checkMediaSupport(record.getPackageName(), record.getUid())) {
                VSlog.d(TAG, "Skip Running pack not support skip");
                return true;
            }
        }
        if ((offFlag & 16) != 0 && !isTimeLimitActivate()) {
            VSlog.d(TAG, "Skip Running time limit skip");
            return true;
        }
        if ((offFlag & 4096) != 0 && this.mCurrentMediaVol <= 0) {
            VSlog.d(TAG, "Skip Running music level zero skip");
            return true;
        }
        if ((65536 & offFlag) != 0 && this.mSettingManagerUtil.getGameModeStatus()) {
            VSlog.d(TAG, "Skip music for game mode");
            return true;
        }
        if ((offFlag & 24576) != 0 && this.mCameraOn) {
            VSlog.d(TAG, "Skip light for camera on");
            return true;
        }
        if ((524288 & offFlag) != 0 && !this.mSettingManagerUtil.getChargeFullToggleStatus()) {
            VSlog.d(TAG, "Skip light for charge full  toggle close");
            return true;
        }
        if (record.getLightType() == 710) {
            int vol = this.mSettingManagerUtil.getMusicAppVol(record.getPackageName());
            if (vol == 0) {
                VSlog.d(TAG, "Skip light for app vol zero");
                return true;
            }
            if (this.mMusicLightPlayer != null && !record.getPreviewFlag()) {
                boolean isAlive = this.mMusicLightPlayer.updateMediaRecordAliveStatus(record.getActualCallerPid(), record.getPackageName());
                if (!isAlive) {
                    VSlog.d(TAG, "Skip light for died music record");
                    return true;
                }
                return false;
            }
            return false;
        }
        return false;
    }

    private int combinedEffectParse(VivoLightRecord record) {
        List<SegmentBase> list;
        List<SegmentBase> list2 = record.getSegments();
        int len = list2.size();
        int i = -1;
        if (len <= 0) {
            VSlog.d(TAG, "No segment error");
            return -1;
        }
        int repeate = record.getRepeatIdx();
        long l = SystemClock.elapsedRealtime();
        record.setBeginTime(l);
        int timeMs = record.getDuration();
        if (!record.getCycleFlag()) {
            if (timeMs == 0) {
                record.setAbsEndTime(0L);
                return 0;
            }
            if (timeMs > 0) {
                record.setAbsEndTime(record.getBeginTime() + timeMs);
                return 0;
            }
        }
        if (len == 1) {
            if (repeate >= 0) {
                VSlog.e(TAG, "Single segment not allow repeate");
                return -1;
            }
            SegmentBase segmentBase = list2.get(0);
            int durMs = segmentBase.getDuration();
            int cycle = segmentBase.getCycle();
            segmentBase.getMode();
            if ((segmentBase instanceof PrebakeSegment) && cycle > 0) {
                PrebakeSegment pseg = (PrebakeSegment) segmentBase;
                int dur = (DualLightHalWrapper.getLightEffectPeriod(pseg.getEffectId()) * cycle) + 0;
                if (dur <= 0) {
                    VSlog.e(TAG, "Get cycle period faile, len=" + dur);
                    return -1;
                }
                pseg.setDuration(dur);
                durMs = dur;
            }
            if (durMs <= 0) {
                record.setAbsEndTime(0L);
            } else {
                VSlog.e(TAG, "zxd add time=" + durMs);
                record.setAbsEndTime(record.getBeginTime() + durMs);
            }
            return 0;
        }
        if (len > 1) {
            long relative = 0;
            int i2 = 0;
            while (i2 < list2.size()) {
                SegmentBase segmentBase2 = list2.get(i2);
                int durMs2 = segmentBase2.getDuration();
                int cycle2 = segmentBase2.getCycle();
                segmentBase2.getMode();
                if (durMs2 == 0) {
                    VSlog.e(TAG, "Combined effect neverallow infinite segment");
                    return i;
                }
                if (durMs2 >= 0) {
                    list = list2;
                } else if (segmentBase2 instanceof PrebakeSegment) {
                    if (cycle2 <= 0) {
                        list = list2;
                    } else {
                        PrebakeSegment pseg2 = (PrebakeSegment) segmentBase2;
                        list = list2;
                        int dur2 = (DualLightHalWrapper.getLightEffectPeriod(pseg2.getEffectId()) * cycle2) + 0;
                        if (dur2 <= 0) {
                            VSlog.e(TAG, "Get cycle period faile, len=" + dur2);
                            return -1;
                        }
                        pseg2.setDuration(dur2);
                        durMs2 = dur2;
                    }
                } else {
                    VSlog.e(TAG, "Invalid segment durMs" + durMs2);
                    return -1;
                }
                relative += durMs2;
                i2++;
                list2 = list;
                i = -1;
            }
            if (repeate >= 0) {
                record.setAbsEndTime(record.getBeginTime() + (record.getRepeatCount() * relative));
                return 0;
            }
            record.setAbsEndTime(record.getBeginTime() + relative);
            return 0;
        }
        VSlog.e(TAG, "segment size error");
        return -1;
    }

    public boolean hasLight() {
        for (int i = 0; i < FeatureConfig.OLD_LIGHT_CASE.length; i++) {
            if (FeatureConfig.OLD_LIGHT_CASE[i] == FeatureConfig.LIGHT_CASE) {
                return true;
            }
        }
        return false;
    }

    public int getLightCase() {
        return FeatureConfig.LIGHT_CASE;
    }

    public int getLightType() {
        VSlog.d(TAG, "getLightType=" + this.mPlayRecorder.lightType);
        return this.mPlayRecorder.lightType;
    }

    public void setBreathingLightOpenMode(int mode) {
        if (!isSupportLight()) {
            return;
        }
        this.mSettingManagerUtil.setBreathingLightOpenMode(mode);
    }

    public int getBreathingLightOpenMode() {
        if (!isSupportLight()) {
            return -1;
        }
        return this.mSettingManagerUtil.getBreathingLightOpenMode();
    }

    public void setEffectiveStartTime(int hour, int min) {
        if (!isSupportLight()) {
            return;
        }
        this.mSettingManagerUtil.setEffectiveStartTime(hour, min);
    }

    public int[] getEffectiveStartTime() {
        if (!isSupportLight()) {
            return new int[0];
        }
        return this.mSettingManagerUtil.getEffectiveStartTime();
    }

    public void setEffectiveEndTime(int hour, int min) {
        if (!isSupportLight()) {
            return;
        }
        this.mSettingManagerUtil.setEffectiveEndTime(hour, min);
    }

    public int[] getEffectiveEndTime() {
        if (!isSupportLight()) {
            return new int[0];
        }
        return this.mSettingManagerUtil.getEffectiveEndTime();
    }

    public void setContactGroups(long[] groups) {
        if (!isSupportLight()) {
            return;
        }
        this.mSettingManagerUtil.setTelecomGroupId(groups);
    }

    public long[] getContactGroups() {
        if (!isSupportLight()) {
            return new long[0];
        }
        return this.mSettingManagerUtil.getTelecomGroupId();
    }

    public void setNotificationAppList(int flag, List<String> appList) {
        if (!isSupportLight()) {
            return;
        }
        this.mSettingManagerUtil.setNotificationAppList(flag, appList);
    }

    public int getNotificationAppListFlag() {
        if (!isSupportLight()) {
            return -1;
        }
        return this.mSettingManagerUtil.getNotificationAppListFlag();
    }

    public List<String> getNotificationAppList() {
        if (!isSupportLight()) {
            return null;
        }
        return this.mSettingManagerUtil.getNotificationAppList();
    }

    public void setMediaAppList(int flag, List<String> appList) {
        if (!isSupportLight()) {
            return;
        }
        this.mSettingManagerUtil.setMediaAppList(flag, appList);
    }

    public int getMediaAppListFlag() {
        if (!isSupportLight()) {
            return -1;
        }
        return this.mSettingManagerUtil.getMediaAppListFlag();
    }

    public List<String> getMediaAppList() {
        if (!isSupportLight()) {
            return null;
        }
        return this.mSettingManagerUtil.getMediaAppList();
    }

    public void setMediaLightStyle(int level) {
        if (!isSupportLight()) {
            return;
        }
        this.mSettingManagerUtil.setMediaLightStyle(level);
    }

    public int getCurrentMediaLightStyle() {
        if (!isSupportLight()) {
            return -1;
        }
        return this.mSettingManagerUtil.getCurrentMediaLightStyle();
    }

    public List<String> getMediaAllSupportAppList() {
        if (!isSupportLight()) {
            return null;
        }
        return this.mSettingManagerUtil.getMediaAllSupportAppList();
    }

    public String getAnimationInfo(int type) {
        int currentNightMode = this.mContext.getResources().getConfiguration().uiMode & 48;
        boolean dark = currentNightMode == 32;
        VSlog.d(TAG, "getAnimationInfo dark mode -> " + dark);
        if (type == 1000) {
            return JsonParseUtil.readJson("/vendor/etc/vlight_backgroud_ui.svg");
        }
        if (FeatureConfig.LIGHT_CASE == 6 || FeatureConfig.LIGHT_CASE == 7) {
            switch (type) {
                case 0:
                    return JsonParseUtil.readJson("/vendor/etc/vlight_game_ui_segment_maichong.json");
                case 1:
                    return JsonParseUtil.readJson("/vendor/etc/vlight_game_ui_segment_yuedong.json");
                case 2:
                    return JsonParseUtil.readJson("/vendor/etc/vlight_game_ui_segment_liuguang.json");
                case 3:
                    return JsonParseUtil.readJson("/vendor/etc/vlight_game_ui_segment_huxi.json");
                case 4:
                    return JsonParseUtil.readJson("/vendor/etc/vlight_game_ui_segment_xintiao.json");
                case 5:
                    return JsonParseUtil.readJson("/vendor/etc/vlight_game_ui_segment_feilun.json");
                case 50200:
                    return JsonParseUtil.readJson("/vendor/etc/vlight_mood_ui_segment_50200.json");
                case 50201:
                    return JsonParseUtil.readJson("/vendor/etc/vlight_mood_ui_segment_50201.json");
                case 50202:
                    return JsonParseUtil.readJson("/vendor/etc/vlight_mood_ui_segment_50202.json");
                case 50210:
                    return JsonParseUtil.readJson("/vendor/etc/vlight_mood_ui_segment_50210.json");
                case 50211:
                    return JsonParseUtil.readJson("/vendor/etc/vlight_mood_ui_segment_50211.json");
                case 50212:
                    return JsonParseUtil.readJson("/vendor/etc/vlight_mood_ui_segment_50212.json");
                case 50220:
                    return JsonParseUtil.readJson("/vendor/etc/vlight_mood_ui_segment_50220.json");
                case 50221:
                    return JsonParseUtil.readJson("/vendor/etc/vlight_mood_ui_segment_50221.json");
                case 50222:
                    return JsonParseUtil.readJson("/vendor/etc/vlight_mood_ui_segment_50222.json");
                case 50230:
                    return JsonParseUtil.readJson("/vendor/etc/vlight_mood_ui_segment_50230.json");
                case 50231:
                    return JsonParseUtil.readJson("/vendor/etc/vlight_mood_ui_segment_50231.json");
                case 50232:
                    return JsonParseUtil.readJson("/vendor/etc/vlight_mood_ui_segment_50232.json");
                default:
                    return null;
            }
        }
        if (type == 600) {
            if (dark) {
                return JsonParseUtil.readJson("/vendor/etc/light_animation_breathe_dark.json");
            }
            return JsonParseUtil.readJson("/vendor/etc/light_animation_breathe.json");
        }
        if (type == 601) {
            if (dark) {
                return JsonParseUtil.readJson("/vendor/etc/light_animation_flash_dark.json");
            }
            return JsonParseUtil.readJson("/vendor/etc/light_animation_flash.json");
        }
        if (type == 700) {
            return JsonParseUtil.readJson("/vendor/etc/light_animation_music_soothing.json");
        }
        if (type == 701) {
            return JsonParseUtil.readJson("/vendor/etc/light_animation_music_rhythm.json");
        }
        if (type == 702) {
            return JsonParseUtil.readJson("/vendor/etc/light_animation_music_dynamic.json");
        }
        if (type == 602) {
            return JsonParseUtil.readJson("/vendor/etc/light_animation_charge_plugin.json");
        }
        if (type == 603) {
            return JsonParseUtil.readJson("/vendor/etc/light_animation_low_power.json");
        }
        return null;
    }

    public String getDefaultLightConfigForAnimation(int lightType, int type, int subType) {
        VSlog.d(TAG, "getDefaultLightConfigForAnimation, lightType=" + lightType + " type=" + type + " subType=" + subType);
        if (FeatureConfig.LIGHT_CASE >= 6 && this.mLightCreator != null) {
            return this.mLightCreator.getSceneDefaultConfig(lightType, type, subType);
        }
        return null;
    }

    private String getPathPartSubtypeString(int sceneId, int subType) {
        if (sceneId != 710) {
            return null;
        }
        if (FeatureConfig.LIGHT_CASE == 6) {
            switch (subType) {
            }
            return null;
        }
        switch (subType) {
        }
        return null;
    }

    private String getPathPartColorString(int sceneId, int colorIndex) {
        if (FeatureConfig.LIGHT_CASE == 7) {
            if (colorIndex >= 6 || sceneId == 710) {
                return "dualColor";
            }
            return null;
        }
        switch (colorIndex) {
            case 0:
                return "white";
            case 1:
                return "orange";
            case 2:
                return "yellow";
            case 3:
                return "red";
            case 4:
                return "green";
            case 5:
                return "cyan";
            case 6:
                return "blue";
            case 7:
                return "purple";
            case 8:
                return "pink";
            case 9:
                return "duose1";
            case 10:
                return "duose2";
            case 11:
                return "duose3";
            case 12:
                return "mixColor";
            default:
                return null;
        }
    }

    public String getSpecialAnimationInfo(int sceneId, int type, int subtype, int colorIndex) {
        String part;
        String path;
        String path2;
        String color = getPathPartColorString(sceneId, colorIndex);
        if (sceneId == 300 && this.mSettingManagerUtil != null && this.mSettingManagerUtil.queryIncomingFollowAudioToggleStatus()) {
            String part2 = getPathPartSubtypeString(710, 1);
            if (part2 == null) {
                return null;
            }
            if (color != null) {
                path2 = ANIMATION_CUSTOM_PATH_PREFIX + part2 + "_" + color + ANIMATION_PATH_SUFFIX;
            } else {
                path2 = ANIMATION_CUSTOM_PATH_PREFIX + part2 + ANIMATION_PATH_SUFFIX;
            }
            VSlog.d(TAG, "*TEMP* getSpecialAnimationInfo audio incoming - " + path2);
            return JsonParseUtil.readJson(path2);
        }
        if (type == 0) {
            path = color != null ? ANIMATION_DEFAULT_PATH_PREFIX + sceneId + "_" + color + ANIMATION_PATH_SUFFIX : ANIMATION_DEFAULT_PATH_PREFIX + sceneId + ANIMATION_PATH_SUFFIX;
        } else {
            if (type != 1 || (part = getPathPartSubtypeString(sceneId, subtype)) == null) {
                return null;
            }
            if (color == null) {
                path = ANIMATION_CUSTOM_PATH_PREFIX + part + ANIMATION_PATH_SUFFIX;
            } else {
                path = ANIMATION_CUSTOM_PATH_PREFIX + part + "_" + color + ANIMATION_PATH_SUFFIX;
            }
        }
        VSlog.d(TAG, "getSpecialAnimationInfo --- " + path);
        return JsonParseUtil.readJson(path);
    }

    public int[] getSceneSupportColors(int lightType, int type, int subType) {
        if (!isSupportLight()) {
            return new int[0];
        }
        return this.mSettingManagerUtil.getSceneSupportColors(lightType, type, subType);
    }

    public int getSceneEffectType(int lightType) {
        if (!isSupportLight()) {
            return -1;
        }
        return this.mSettingManagerUtil.getSceneEffectType(lightType);
    }

    public int getSceneEffectSubType(int lightType, int type) {
        if (!isSupportLight()) {
            return -1;
        }
        return this.mSettingManagerUtil.getSceneEffectSubType(lightType, type);
    }

    public int getSceneSelectColor(int lightType, int type, int subType) {
        if (!isSupportLight()) {
            return -1;
        }
        return this.mSettingManagerUtil.getSceneSelectColor(lightType, type, subType);
    }

    public void setEffectType(int lightType, int type) {
        if (!isSupportLight()) {
            return;
        }
        this.mSettingManagerUtil.setEffectType(lightType, type);
    }

    public void setEffectSubType(int lightType, int type, int subType) {
        if (!isSupportLight()) {
            return;
        }
        this.mSettingManagerUtil.setEffectSubType(lightType, type, subType);
    }

    public void setSceneCollectColor(int lightType, int type, int subType, int colorIndex) {
        if (!isSupportLight()) {
            return;
        }
        this.mSettingManagerUtil.setSceneCollectColor(lightType, type, subType, colorIndex);
    }

    public boolean updateBrightnessById(int lightId, int brightness) {
        VSlog.d(TAG, "updateBrightnessById=" + lightId + "----" + brightness);
        if (!isSupportLight() || lightId < 0 || brightness < 0 || brightness > 100) {
            return false;
        }
        synchronized (this.mLock) {
            int index = findVivoLightRecordLocked(lightId);
            return index >= 0;
        }
    }

    public void stopLightById(int lightId) {
        if (!isSupportLight()) {
            return;
        }
        boolean cancleFlagDo = false;
        VSlog.d(TAG, "stopLightById, lightId:" + lightId);
        synchronized (this.mLock) {
            int index = findVivoLightRecordLocked(lightId);
            if (index != -1) {
                removeItemLocked(index, true);
                cancleFlagDo = true;
            }
        }
        if (cancleFlagDo) {
            notifyUpdateLight();
        }
    }

    public void stopLightByLightType(int lightType, String pkg) {
        if (!isSupportLight()) {
            return;
        }
        boolean cancleFlagDo = false;
        VSlog.d(TAG, "stopLightByLightType, lightType:" + lightType + " pkg:" + (pkg == null ? "null" : pkg));
        synchronized (this.mLock) {
            while (true) {
                int idx = findVivoLightRecordLocked(lightType, pkg);
                if (idx < 0) {
                    break;
                }
                removeItemLocked(idx, true);
                cancleFlagDo = true;
            }
            if (this.mPlayRecorder.lightType == lightType) {
                cancleFlagDo = true;
            }
        }
        if (cancleFlagDo) {
            notifyUpdateLight();
        }
    }

    public void stopLightAll() {
        if (!isSupportLight()) {
            return;
        }
        VSlog.d(TAG, "stopLightAll");
        synchronized (this.mLock) {
            this.mPlayLightInfos.clear();
        }
        notifyUpdateLight();
    }

    public int startLightJson(IBinder token, String pkg, String jsonStr) {
        VSlog.d(TAG, "Start begins+++, pkg=" + pkg + " details=" + jsonStr);
        VivoLightRecord r = ILightCreator.createJsonVivoLightRecord(pkg, jsonStr);
        return startLight(token, r);
    }

    public int startLight(IBinder binder, VivoLightRecord record) {
        int chargeId;
        if (!isSupportLight()) {
            return -1;
        }
        if (!this.mVlightServiceReady) {
            VSlog.d(TAG, "Vlight system not ready +++");
            return -1;
        }
        if (record == null) {
            VSlog.e(TAG, "start light record is null, do nothing");
            return -1;
        }
        VSlog.d(TAG, "Start begin+++ " + record.getLightType());
        if (shouldIgnoreVlightBefore(record)) {
            return -1;
        }
        if (this.mLightCreator.updateConfigRecordInfo(record) < 0) {
            VSlog.e(TAG, "Record update failed");
            return -1;
        }
        if (combinedEffectParse(record) != 0) {
            return -1;
        }
        try {
            record.validate();
            synchronized (this.mLock) {
                int callingPid = Binder.getCallingPid();
                record.setPid(callingPid);
                if (!this.mProcessObservers.containsKey(Integer.valueOf(callingPid))) {
                    ProcessObserver observer = new ProcessObserver(callingPid, binder);
                    try {
                        binder.linkToDeath(observer, 0);
                        this.mProcessObservers.put(Integer.valueOf(callingPid), observer);
                    } catch (RemoteException e) {
                        VSlog.w(TAG, "The calling process has already died");
                        return -1;
                    }
                }
                if (record.getAbsEndTime() == 0) {
                    for (int i = this.mPlayLightInfos.size() - 1; i >= 0; i--) {
                        VivoLightRecord vivoLightRecord = this.mPlayLightInfos.get(i);
                        if (vivoLightRecord.getAbsEndTime() == 0 && record.getPackageName().equals(vivoLightRecord.getPackageName()) && record.getPriority() == vivoLightRecord.getPriority() && record.getPid() == vivoLightRecord.getPid() && record.getActualCallerPid() == vivoLightRecord.getActualCallerPid()) {
                            removeItemLocked(i, false);
                        }
                    }
                }
                int newLightId = createNewLightIdLocked();
                record.setLightId(newLightId);
                this.mPlayLightInfos.add(0, record);
                if (record.getLightType() == 810) {
                    for (int i2 = this.mPlayLightInfos.size() - 1; i2 >= 0; i2--) {
                        VivoLightRecord vivoLightRecord2 = this.mPlayLightInfos.get(i2);
                        if (FeatureConfig.supportChargeLightType() == 2) {
                            chargeId = VendorConfig.TYPE_MAX;
                        } else {
                            chargeId = ProcessList.SERVICE_B_ADJ;
                        }
                        if (vivoLightRecord2.getLightType() == 710 || vivoLightRecord2.getLightType() == chargeId) {
                            List<SegmentBase> segs = vivoLightRecord2.getSegments();
                            for (int j = 0; j < segs.size(); j++) {
                                int level = this.mSettingManagerUtil.queryBrightnessBarLevel();
                                VSlog.d(TAG, " setting level change +++++++++ " + level);
                                segs.get(j).seetScaleFactor(level);
                            }
                        }
                    }
                }
            }
            if (record.getLightType() == 502) {
                handleMoodLightNotification(true);
            }
            VSlog.d(TAG, "Ibinder:" + binder.toString() + " startLight=" + record);
            notifyUpdateLight();
            return record.getLightId();
        } catch (Exception e2) {
            VSlog.wtf(TAG, "Encountered issue when verifying CombinedVibrationEffect.", e2);
            return -1;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateLight() {
        synchronized (this.mLock) {
            int oldSize = this.mPlayLightInfos.size();
            for (int i = this.mPlayLightInfos.size() - 1; i >= 0; i--) {
                VivoLightRecord vivoLightRecord = this.mPlayLightInfos.get(i);
                List<SegmentBase> segs = vivoLightRecord.getSegments();
                long l = SystemClock.elapsedRealtime();
                if (vivoLightRecord.playSegIndex >= segs.size()) {
                    VSlog.d(TAG, " record playIdx over range, remove");
                    removeItemLocked(i, true);
                } else if (vivoLightRecord.getAbsEndTime() == 0) {
                    VSlog.d(TAG, "Infinite record, skip");
                } else if (vivoLightRecord.getAbsEndTime() <= l) {
                    VSlog.d(TAG, "Timeout record, remove");
                    removeItemLocked(i, true);
                }
            }
            VSlog.e(TAG, "mPlayLightInfos.oldSize=" + oldSize + ", newSize=" + this.mPlayLightInfos.size());
            if (!this.mPlayLightInfos.isEmpty()) {
                this.mPlayLightInfos.sort(new Comparator<VivoLightRecord>() { // from class: com.vivo.services.vivolight.VivoLightManagerService.4
                    @Override // java.util.Comparator
                    public int compare(VivoLightRecord v1, VivoLightRecord v2) {
                        if (v1 == v2) {
                            return 0;
                        }
                        if (v1.getRealtimeFlag() == v2.getRealtimeFlag()) {
                            int compare = Integer.compare(v2.getPriority(), v1.getPriority());
                            if (compare == 0) {
                                return Integer.compare(v2.getLightId(), v1.getLightId());
                            }
                            return compare;
                        }
                        if (v1.getRealtimeFlag()) {
                            return -1;
                        }
                        return 1;
                    }
                });
                VivoLightRecord updateInfo = null;
                int doneIndex = -1;
                int k = 0;
                while (true) {
                    if (k >= this.mPlayLightInfos.size()) {
                        break;
                    }
                    VivoLightRecord playLightInfo = this.mPlayLightInfos.get(k);
                    if (!shouldSkipVlightLast(playLightInfo) && playLightInfo != null) {
                        updateInfo = playLightInfo;
                        updateInfo.setRealtimeFlag(false);
                        doneIndex = k;
                        break;
                    }
                    k++;
                }
                List<VivoLightRecord> toRemove = new ArrayList<>();
                for (int p = this.mPlayLightInfos.size() - 1; p >= 0; p--) {
                    VivoLightRecord playLightInfo2 = this.mPlayLightInfos.get(p);
                    if (playLightInfo2.getContinueFlag() == 0 && p != doneIndex) {
                        toRemove.add(playLightInfo2);
                    }
                }
                int p2 = toRemove.size();
                if (p2 > 0) {
                    this.mPlayLightInfos.removeAll(toRemove);
                }
                if (updateInfo == null) {
                    VSlog.d(TAG, "updateInfo null");
                    if (this.mPlayRecorder.lightType != 0) {
                        stopLightInternalLocked();
                    }
                } else {
                    List<SegmentBase> segs2 = updateInfo.getSegments();
                    int count = segs2.size();
                    long l2 = SystemClock.elapsedRealtime();
                    SegmentBase tseg = segs2.get(updateInfo.playSegIndex);
                    if (tseg.getSegEndTime() <= 0) {
                        tseg.setSegStartAndEndTime(l2);
                    } else if (tseg.getSegEndTime() <= 0 || l2 < tseg.getSegEndTime()) {
                        if (tseg.getSegEndTime() > 0 && l2 < tseg.getSegEndTime()) {
                            VSlog.d(TAG, "Current segment running, No goto next segment");
                        }
                    } else if (updateInfo.getRepeatIdx() >= 0) {
                        VSlog.d(TAG, "Loop increasing idx, time:" + tseg.getSegEndTime());
                        int i2 = updateInfo.playSegIndex + 1;
                        updateInfo.playSegIndex = i2;
                        if (i2 > count) {
                            int i3 = updateInfo.repeatCount - 1;
                            updateInfo.repeatCount = i3;
                            if (i3 <= 0) {
                                VSlog.d(TAG, "Running over repeat, repeat=" + updateInfo.repeatCount);
                                this.mLightHandler.sendEmptyMessage(1);
                                return;
                            }
                        }
                        updateInfo.playSegIndex %= count;
                        tseg = segs2.get(updateInfo.playSegIndex);
                        tseg.setSegStartAndEndTime(l2);
                    } else {
                        VSlog.d(TAG, "No loop increasing idx, time:" + tseg.getSegEndTime());
                        int i4 = updateInfo.playSegIndex + 1;
                        updateInfo.playSegIndex = i4;
                        if (i4 >= count) {
                            VSlog.d(TAG, "Running over segments, size=" + updateInfo.playSegIndex);
                            this.mLightHandler.sendEmptyMessage(1);
                            return;
                        } else {
                            tseg = segs2.get(updateInfo.playSegIndex);
                            tseg.setSegStartAndEndTime(l2);
                        }
                    }
                    VSlog.d(TAG, "updateInfo play, count=" + count + " idx=" + updateInfo.playSegIndex + " time:" + tseg.getSegEndTime());
                    if (tseg.getSegEndTime() > 0) {
                        VSlog.d(TAG, "Delay " + (tseg.getSegEndTime() - SystemClock.elapsedRealtime()));
                        this.mLightHandler.sendEmptyMessageDelayed(2, tseg.getSegEndTime() - SystemClock.elapsedRealtime());
                    }
                    if (updateInfo.getRestartFlag() != 1 && !tseg.needRestart()) {
                        if (tseg.getIdentity() != this.mPlayRecorder.identity) {
                            VSlog.d(TAG, "restart segmet");
                            startLightInternalLocked(updateInfo);
                        } else if (updateInfo.getRestartFlag() == 0 && updateInfo.getLightType() == this.mPlayRecorder.lightType && updateInfo.getLightId() == this.mPlayRecorder.lightId) {
                            VSlog.d(TAG, "No need restart segment for not restart flag");
                        } else {
                            VSlog.d(TAG, "No need restart segment");
                        }
                    } else {
                        VSlog.d(TAG, "restart flag");
                        startLightInternalLocked(updateInfo);
                    }
                }
            } else if (this.mPlayRecorder.lightType != 0) {
                stopLightInternalLocked();
            }
        }
    }

    private void startLightInternalLocked(VivoLightRecord record) {
        int[] colorList;
        byte mode;
        int time;
        byte mode2;
        int time2;
        byte mode3;
        int time3;
        if ((FeatureConfig.LIGHT_CASE == 4 || (FeatureConfig.LIGHT_CASE == 6 && record.getLightType() != 513)) && this.mWakeLock.isHeld()) {
            this.mWakeLock.release();
        }
        if ((FeatureConfig.LIGHT_CASE == 4 || (FeatureConfig.LIGHT_CASE == 6 && record.getLightType() == 513)) && !this.mWakeLock.isHeld()) {
            this.mWakeLock.acquire();
        }
        VSlog.d(TAG, "startLightInternalocked=" + record);
        int lightType = record.getLightType();
        this.mMusicLightPlayer.startAudioParams(lightType, record.getIncomingAudioFollowFlag());
        notifyLocked(lightType);
        List<SegmentBase> segs = record.getSegments();
        SegmentBase segmentBase = segs.get(record.playSegIndex);
        this.mPlayRecorder.updatePlayRecorder(record.getLightId(), record.getLightType(), record.playSegIndex, record.getLightBrightness(), segmentBase.getIdentity(), record.getIncomingAudioFollowFlag());
        this.vcdStartTime = 0L;
        this.mEndWayUnlockFlag = 0;
        this.mEndWayButtonFlag = 0;
        switch (segmentBase.getMode()) {
            case 1:
                this.vcdStartTime = SystemClock.uptimeMillis();
                PrebakeSegment pseg = (PrebakeSegment) segmentBase;
                SparseArray<Integer> list = pseg.getColors();
                if (list.size() == 0) {
                    colorList = new int[]{11184810};
                } else {
                    colorList = new int[list.size()];
                    for (int i = 0; i < list.size(); i++) {
                        colorList[i] = list.valueAt(i).intValue();
                    }
                }
                int i2 = FeatureConfig.LIGHT_CASE;
                if (i2 == 6) {
                    if (pseg.getCycle() > 0) {
                        DualLightHalWrapper.setColorLightEffectAndCycle(pseg.getEffectId(), pseg.getSceleFactor(), colorList, pseg.getCycle());
                        break;
                    } else {
                        DualLightHalWrapper.setColorLightEffectAndTime(pseg.getEffectId(), pseg.getSceleFactor(), colorList, pseg.getDuration());
                        break;
                    }
                } else if (pseg.getCycle() > 0) {
                    DualLightHalWrapper.setLightEffectAndCycle(pseg.getEffectId(), pseg.getSceleFactor(), pseg.getCycle());
                    break;
                } else {
                    DualLightHalWrapper.setLightEffectAndTime(pseg.getEffectId(), pseg.getSceleFactor(), pseg.getDuration());
                    break;
                }
            case 2:
                ParamsSegment pseg2 = (ParamsSegment) segmentBase;
                if (pseg2.getCycle() > 0) {
                    mode = 4;
                    time = pseg2.getCycle();
                } else {
                    mode = 1;
                    time = pseg2.getDuration();
                }
                VlightState state = DualLightHalWrapper.createVlightState(mode, pseg2.getColorArgb(), pseg2.getEffectParams(), time, pseg2.getSceleFactor(), pseg2.getFallback());
                if (state == null) {
                    VSlog.e(TAG, "ParamsSegment params null");
                    break;
                } else {
                    DualLightHalWrapper.setLightEffect(state);
                    break;
                }
            case 3:
                ConstantDurSegment pseg3 = (ConstantDurSegment) segmentBase;
                VlightState state2 = DualLightHalWrapper.createConstantVlightState((byte) 2, pseg3.getColorArgb(), pseg3.getDuration(), pseg3.getSceleFactor(), -1);
                if (state2 == null) {
                    VSlog.e(TAG, "ConstantDurSegment params null");
                    break;
                } else {
                    DualLightHalWrapper.setLightEffect(state2);
                    break;
                }
            case 4:
                MarqueeSegment pseg4 = (MarqueeSegment) segmentBase;
                if (pseg4.getCycle() > 0) {
                    mode2 = 6;
                    time2 = pseg4.getCycle();
                } else {
                    mode2 = 5;
                    time2 = pseg4.getDuration();
                }
                VlightMultiState state3 = DualLightHalWrapper.createVlightMultiStateForDynamic(mode2, pseg4.getLeds(), false, time2, pseg4.getSceleFactor(), pseg4.getFallback());
                if (state3 == null) {
                    VSlog.e(TAG, "MarqueeSegment params null");
                    break;
                } else {
                    DualLightHalWrapper.setLightEffect(state3);
                    break;
                }
            case 5:
                FlowingSegment pseg5 = (FlowingSegment) segmentBase;
                if (pseg5.getCycle() > 0) {
                    mode3 = 8;
                    time3 = pseg5.getCycle();
                } else {
                    mode3 = 7;
                    time3 = pseg5.getDuration();
                }
                VlightMultiState state4 = DualLightHalWrapper.createVlightMultiStateForDynamic(mode3, pseg5.getLeds(), false, time3, pseg5.getSceleFactor(), pseg5.getFallback());
                if (state4 == null) {
                    VSlog.e(TAG, "FlowingSegment params null");
                    break;
                } else {
                    DualLightHalWrapper.setLightEffect(state4);
                    break;
                }
            default:
                VSlog.e(TAG, "Invalid segment type");
                break;
        }
    }

    private void stopLightInternalLocked() {
        VSlog.d(TAG, "stopLightInternalLocked");
        this.mMusicLightPlayer.stopAudioParams(this.mPlayRecorder.lightType, this.mPlayRecorder.followAudioFlag);
        switch (this.mPlayRecorder.lightType) {
            case 300:
                if (this.vcdStartTime != 0) {
                    long deltaMs = SystemClock.uptimeMillis() - this.vcdStartTime;
                    this.mVivoLightInfoParse.systemToSendMessage(VivoLightInfoParse.createIncomigHashMap(this.mEndWayButtonFlag == 1 ? 1 : 2, deltaMs), 1);
                    break;
                }
                break;
            case 400:
                if (this.vcdStartTime != 0) {
                    long deltaMs2 = SystemClock.uptimeMillis() - this.vcdStartTime;
                    this.mVivoLightInfoParse.systemToSendMessage(VivoLightInfoParse.createIncomigHashMap(this.mEndWayUnlockFlag != 1 ? 2 : 1, deltaMs2), 2);
                    break;
                }
                break;
        }
        this.mPlayRecorder.clearPlayRecorder();
        notifyLocked(0);
        DualLightHalWrapper.stopLight();
        if ((FeatureConfig.LIGHT_CASE == 4 || FeatureConfig.LIGHT_CASE == 6) && this.mWakeLock.isHeld()) {
            this.mWakeLock.release();
        }
    }

    private void notifyLocked(int lightType) {
        VSlog.d(TAG, "notify lightType=" + lightType + ", mCallbacks=" + this.mCallbacks.size());
        for (int i = 0; i < this.mCallbacks.size(); i++) {
            CallbackRecord record = this.mCallbacks.valueAt(i);
            record.onLightStateChange(lightType);
        }
    }

    private int createNewLightIdLocked() {
        if (this.lastId == Integer.MAX_VALUE) {
            VSlog.w(TAG, "lightId out of Integer range");
            this.lastId = 0;
            this.mPlayLightInfos.clear();
        }
        int i = this.lastId + 1;
        this.lastId = i;
        return i;
    }

    private void removeItemLocked(int index, boolean removeObserver) {
        VivoLightRecord remove = this.mPlayLightInfos.remove(index);
        if (removeObserver) {
            int pid = remove.getPid();
            if (!findVivoLightRecordByPidLocked(pid)) {
                ProcessObserver processObserver = this.mProcessObservers.remove(Integer.valueOf(pid));
                if (processObserver != null) {
                    processObserver.unLinkToDeath();
                } else {
                    VSlog.e(TAG, "processObserver can't be null");
                }
            }
        }
    }

    private boolean findVivoLightRecordByPidLocked(int pid) {
        int numListeners = this.mPlayLightInfos.size();
        for (int i = 0; i < numListeners; i++) {
            VivoLightRecord vivoLightRecord = this.mPlayLightInfos.get(i);
            if (vivoLightRecord.getPid() == pid) {
                return true;
            }
        }
        return false;
    }

    private int findVivoLightRecordLocked(int lightId) {
        int numListeners = this.mPlayLightInfos.size();
        for (int i = 0; i < numListeners; i++) {
            VivoLightRecord vivoLightRecord = this.mPlayLightInfos.get(i);
            if (vivoLightRecord.getLightId() == lightId) {
                return i;
            }
        }
        return -1;
    }

    private int findVivoLightRecordLocked(int lightType, String pkg) {
        int numListeners = this.mPlayLightInfos.size();
        for (int i = 0; i < numListeners; i++) {
            VivoLightRecord vivoLightRecord = this.mPlayLightInfos.get(i);
            if (pkg != null) {
                if (vivoLightRecord.getLightType() == lightType && pkg.equals(vivoLightRecord.getPackageName())) {
                    return i;
                }
            } else if (vivoLightRecord.getLightType() == lightType) {
                return i;
            }
        }
        return -1;
    }

    public void registerLightChangeCallback(ILightChangeCallback callback) {
        if (!isSupportLight()) {
            return;
        }
        VSlog.d(TAG, "registerLightChangeCallback");
        if (callback == null) {
            VSlog.e(TAG, "ILightChangeCallback is null");
            return;
        }
        int callingPid = Binder.getCallingPid();
        long token = Binder.clearCallingIdentity();
        try {
            registerLightChangeCallbackInternal(callback, callingPid);
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private void registerLightChangeCallbackInternal(ILightChangeCallback callback, int callingPid) {
        synchronized (this.mLock) {
            if (this.mCallbacks.get(callingPid) != null) {
                VSlog.e(TAG, "The calling process has already registered an ICircleLightManagerCallback.");
                return;
            }
            CallbackRecord record = new CallbackRecord(callingPid, callback);
            try {
                IBinder binder = callback.asBinder();
                binder.linkToDeath(record, 0);
                this.mCallbacks.put(callingPid, record);
            } catch (RemoteException e) {
                VSlog.w(TAG, "The calling process has already died");
            }
        }
    }

    public void unregisterLightChangeCallback(ILightChangeCallback callback) {
        if (!isSupportLight()) {
            return;
        }
        VSlog.d(TAG, "unregisterLightChangeCallback");
        if (callback == null) {
            VSlog.w(TAG, "unregisterLightChangeCallback param is null");
        } else {
            int callingPid = Binder.getCallingPid();
            removeCallBack(callingPid);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void removeCallBack(int pid) {
        synchronized (this.mLock) {
            this.mCallbacks.remove(pid);
        }
    }

    private final class CallbackRecord implements IBinder.DeathRecipient {
        private final ILightChangeCallback mCallback;
        public final int mPid;

        public CallbackRecord(int pid, ILightChangeCallback callback) {
            this.mPid = pid;
            this.mCallback = callback;
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            VSlog.d(VivoLightManagerService.TAG, "Light CallbackRecord listener for pid " + this.mPid + " died.");
            VivoLightManagerService.this.removeCallBack(this.mPid);
            try {
                IBinder binder = this.mCallback.asBinder();
                binder.unlinkToDeath(this, 0);
            } catch (NoSuchElementException e) {
                VSlog.wtf(VivoLightManagerService.TAG, "Failed to unlink token", e);
            }
        }

        public void onLightStateChange(int type) {
            try {
                VSlog.d(VivoLightManagerService.TAG, "isMusicActive callback");
                this.mCallback.onLightStateChange(type);
            } catch (RemoteException ex) {
                VSlog.w(VivoLightManagerService.TAG, "Failed to notify process " + this.mPid + " that circle light changed, assuming it died.", ex);
                binderDied();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void removeVivoLightRecord(int pid) {
        boolean isRemove = false;
        synchronized (this.mLock) {
            for (int i = this.mPlayLightInfos.size() - 1; i >= 0; i--) {
                if (this.mPlayLightInfos.get(i).getPid() == pid && (!"com.android.settings".equals(this.mPlayLightInfos.get(i).getPackageName()) || this.mPlayLightInfos.get(i).getLightType() != 502)) {
                    VSlog.d(TAG, "onProcessDied pid=" + pid + ", remove");
                    isRemove = true;
                    this.mPlayLightInfos.remove(i);
                }
            }
        }
        if (isRemove) {
            notifyUpdateLight();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void removeProcessObServer(int pid) {
        synchronized (this.mLock) {
            ProcessObserver processObserver = this.mProcessObservers.remove(Integer.valueOf(pid));
            if (processObserver != null) {
                processObserver.unLinkToDeath();
            } else {
                VSlog.e(TAG, "processObserver remove can't be null");
            }
        }
    }

    private final class ProcessObserver implements IBinder.DeathRecipient {
        private final IBinder binder;
        private final int pid;

        private ProcessObserver(int pid, IBinder binder) {
            this.pid = pid;
            this.binder = binder;
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            VSlog.d(VivoLightManagerService.TAG, "Light Process listener for pid " + this.pid + " died.");
            VivoLightManagerService.this.removeVivoLightRecord(this.pid);
            VivoLightManagerService.this.removeProcessObServer(this.pid);
        }

        public void unLinkToDeath() {
            try {
                this.binder.unlinkToDeath(this, 0);
            } catch (NoSuchElementException e) {
                VSlog.wtf(VivoLightManagerService.TAG, "Failed to unlink token", e);
            }
        }
    }
}
