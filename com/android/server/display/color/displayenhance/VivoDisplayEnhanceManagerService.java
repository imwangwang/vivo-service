package com.android.server.display.color.displayenhance;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemProperties;
import com.android.internal.util.DumpUtils;
import com.android.server.display.color.AppHdrController;
import com.android.server.display.color.colormanager.VivoColorManagerService;
import com.android.server.display.common.callback.ILowPowerCallback;
import com.android.server.display.common.callback.ITempCallback;
import com.android.server.display.common.callback.PackageActivityListener;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.ApplicationPackageObserver;
import com.android.server.display.common.utils.VivoLowPower;
import com.android.server.display.common.utils.VivoTemperature;
import com.vivo.services.game.GameInjectorImpl;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import vivo.common.IVivoDisplayEnhanceCallback;
import vivo.common.IVivoDisplayEnhanceManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoDisplayEnhanceManagerService implements ITempCallback, ILowPowerCallback, PackageActivityListener {
    public static final int MSG_FOREGROUND_ACTIVITY_UPDATE = 1;
    public static final int MSG_FOREGROUND_PACKAGE_UPDATE = 0;
    public static final int MSG_SCHEDULE_HIGH_TEMP_CHECK = 2;
    public static final String POWER_SAVE_TYPE = "power_save_type";
    public static final int SETTING_LOW_POWER = 2;
    static final String TAG = "VivoDisplayEnhanceManagerService";
    private ApplicationPackageObserver mAppObserver;
    public BinderService mBinderService;
    private Context mContext;
    private DisplayEnhanceIrisConfig mDisplayEnhanceConfig;
    private DisplayEnhanceToast mDisplayEnhanceToast;
    private Handler mHandler;
    private HawkeyeDisplayEnhanceController mHawkeyeController;
    private MTKSdr2HdrDisplayEnhanceController mMTKSdr2HdrController;
    private MemcDisplayEnhanceController mMemcController;
    private DisplayEnhanceNovaUsecaseController mNovaUsecaseController;
    private int mScreenState = -1;
    private Sdr2HdrHwDisplayEnhanceController mSdr2HdrHwController;
    private Sdr2HdrSwDisplayEnhanceController mSdr2HdrSwController;
    private VivoColorManagerService mVivoColorManager;
    private VivoLowPower mVivoLowPower;
    private VivoTemperature mVivoTemperature;
    public static int TEMPERATURE_MAX = 47;
    private static int CHECK_TEMPERATURE_TIME = 30000;
    public static int SCREEN_OFF = 0;
    public static int USER_PRESENT = 1;
    private static boolean mHightTempTest = LcmProperty.getBoolean(LcmProperty.HIGHT_TEMP_TEST);
    private static final ArrayList<DisplayEnhanceListener> mDisplayEnhanceListeners = new ArrayList<>();
    private static final ArrayList<PowerTemperatureListener> mPowerTempListeners = new ArrayList<>();
    private static volatile VivoDisplayEnhanceManagerService mVivoDisplayEnhanceManager = null;
    private static String mNovaIcVersion = SystemProperties.get(LcmProperty.VIVO_NOVA_DISPLAY_VER, "unknown");

    private VivoDisplayEnhanceManagerService(VivoColorManagerService colorManager, Context context) {
        this.mAppObserver = null;
        this.mSdr2HdrSwController = null;
        this.mSdr2HdrHwController = null;
        this.mMTKSdr2HdrController = null;
        this.mMemcController = null;
        this.mHawkeyeController = null;
        this.mDisplayEnhanceConfig = null;
        this.mDisplayEnhanceToast = null;
        this.mVivoColorManager = null;
        this.mVivoTemperature = null;
        this.mVivoLowPower = null;
        this.mBinderService = null;
        this.mNovaUsecaseController = null;
        this.mContext = context;
        this.mVivoColorManager = colorManager;
        VSlog.d(TAG, "Feature support:  Sdr2HdrSw=" + LcmFeature.mSupportVideoHdrSw + ", Sdr2HdrHw=" + LcmFeature.mSupportIrisVideoSdr2Hdr + ", Memc=" + LcmFeature.mSupportIrisVideoMemc);
        if (LcmFeature.mSupportVideoHdrSw) {
            this.mSdr2HdrSwController = Sdr2HdrSwDisplayEnhanceController.getInstance(colorManager, context);
        } else if (LcmFeature.mSupportMTKSdr2Hdr) {
            this.mMTKSdr2HdrController = MTKSdr2HdrDisplayEnhanceController.getInstance(colorManager, context);
        }
        if (LcmFeature.mSupportIrisVideoSdr2Hdr) {
            this.mSdr2HdrHwController = Sdr2HdrHwDisplayEnhanceController.getInstance(colorManager, context);
        }
        if (LcmFeature.mSupportIrisVideoMemc) {
            this.mMemcController = MemcDisplayEnhanceController.getInstance(context);
        }
        this.mHawkeyeController = HawkeyeDisplayEnhanceController.getInstance(colorManager, context);
        this.mDisplayEnhanceToast = DisplayEnhanceToast.getInstance(context);
        if (isIrisAvailable()) {
            this.mDisplayEnhanceConfig = DisplayEnhanceIrisConfig.getInstance(context);
        }
        this.mBinderService = new BinderService();
        this.mAppObserver = ApplicationPackageObserver.getInstance(context);
        this.mAppObserver.registerListener(this);
        this.mVivoTemperature = VivoTemperature.getInstance(this.mContext);
        VivoTemperature.registerTempListener(this);
        this.mVivoTemperature.scheduleHighTempCheck();
        this.mVivoLowPower = VivoLowPower.getInstance(this.mContext);
        VivoLowPower.registerLowPowerListener(this);
        if (isNovaAvailable()) {
            this.mNovaUsecaseController = DisplayEnhanceNovaUsecaseController.getInstance();
            if (this.mNovaUsecaseController != null) {
                this.mNovaUsecaseController.setVivoColorManager(colorManager);
            }
        }
        if (LcmFeature.mSupportAppHdr || LcmFeature.mSupportXdrPhoto || LcmFeature.mSupportXdrVideo) {
            VSlog.d(TAG, "support AppHdr");
            AppHdrController.getInstance(context, colorManager);
        } else {
            VSlog.d(TAG, "not support AppHdr");
        }
    }

    public static VivoDisplayEnhanceManagerService getInstance(VivoColorManagerService colorManager, Context context) {
        if (mVivoDisplayEnhanceManager == null) {
            synchronized (VivoDisplayEnhanceManagerService.class) {
                if (mVivoDisplayEnhanceManager == null) {
                    mVivoDisplayEnhanceManager = new VivoDisplayEnhanceManagerService(colorManager, context);
                }
            }
        }
        return mVivoDisplayEnhanceManager;
    }

    public static synchronized VivoDisplayEnhanceManagerService getExistInstance() {
        return mVivoDisplayEnhanceManager;
    }

    public void setUp(int userHandle) {
        this.mHawkeyeController.setUp(userHandle);
        if (this.mDisplayEnhanceConfig != null) {
            this.mDisplayEnhanceConfig.setUp(userHandle);
        }
    }

    public void tearDown() {
        this.mHawkeyeController.tearDown();
        if (this.mDisplayEnhanceConfig != null) {
            this.mDisplayEnhanceConfig.tearDown();
        }
    }

    public void onStartUser(int userHandle) {
        this.mHawkeyeController.onStartUser(userHandle);
        if (this.mDisplayEnhanceConfig != null) {
            this.mDisplayEnhanceConfig.onStartUser(userHandle);
        }
    }

    public static boolean isIrisAvailable() {
        if (LcmFeature.mSupportIrisVideoSdr2Hdr || LcmFeature.mSupportIrisVideoMemc || LcmFeature.mSupportIrisGameMemc || LcmFeature.mSupportIrisGameSdr2Hdr) {
            return true;
        }
        return false;
    }

    public void onScreenStatusChanged(Context context, Intent intent) {
        KeyguardManager keyguard = (KeyguardManager) context.getSystemService("keyguard");
        String action = intent.getAction();
        int screenState = -1;
        if ("android.intent.action.SCREEN_OFF".equals(action)) {
            if (keyguard != null && keyguard.isKeyguardLocked()) {
                screenState = SCREEN_OFF;
                this.mScreenState = screenState;
            }
        } else if ("android.intent.action.USER_PRESENT".equals(action) && keyguard != null && !keyguard.isKeyguardLocked()) {
            screenState = USER_PRESENT;
            this.mScreenState = screenState;
        }
        if (screenState != -1) {
            synchronized (mDisplayEnhanceListeners) {
                for (int i = mDisplayEnhanceListeners.size() - 1; i >= 0; i--) {
                    DisplayEnhanceListener listener = mDisplayEnhanceListeners.get(i);
                    listener.onScreenStateChanged(screenState);
                }
            }
        }
    }

    public static void registerDisplayEnhanceListener(DisplayEnhanceListener listener) {
        synchronized (mDisplayEnhanceListeners) {
            if (!mDisplayEnhanceListeners.contains(listener)) {
                mDisplayEnhanceListeners.add(listener);
                VSlog.d(TAG, "registerDisplayEnhanceListener:  " + listener);
            }
        }
    }

    public static void unregisterDisplayEnhanceListener(DisplayEnhanceListener listener) {
        synchronized (mDisplayEnhanceListeners) {
            if (mDisplayEnhanceListeners.contains(listener)) {
                mDisplayEnhanceListeners.remove(listener);
                VSlog.d(TAG, "unregisterDisplayEnhanceListener:  " + listener);
            }
        }
    }

    public static void registerPowerTempListener(PowerTemperatureListener listener) {
        synchronized (mPowerTempListeners) {
            if (!mPowerTempListeners.contains(listener)) {
                mPowerTempListeners.add(listener);
                VSlog.d(TAG, "registerPowerTempListener:  " + listener);
            }
        }
    }

    public static void unregisterPowerTempListener(PowerTemperatureListener listener) {
        synchronized (mPowerTempListeners) {
            if (mPowerTempListeners.contains(listener)) {
                mPowerTempListeners.remove(listener);
                VSlog.d(TAG, "unregisterPowerTempListener:  " + listener);
            }
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundPackageChanged(String name) {
        synchronized (mDisplayEnhanceListeners) {
            for (int i = mDisplayEnhanceListeners.size() - 1; i >= 0; i--) {
                DisplayEnhanceListener listener = mDisplayEnhanceListeners.get(i);
                listener.onForegroundPackageChanged(name);
            }
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundActivityChanged(String name, int state) {
        synchronized (mDisplayEnhanceListeners) {
            for (int i = mDisplayEnhanceListeners.size() - 1; i >= 0; i--) {
                DisplayEnhanceListener listener = mDisplayEnhanceListeners.get(i);
                listener.onForegroundActivityChanged(name, state);
            }
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onSplitModeChanged(boolean isSplitMode) {
    }

    @Override // com.android.server.display.common.callback.ITempCallback
    public void onBoardTemperatureChanged(int temperature) {
        synchronized (mPowerTempListeners) {
            for (int i = mPowerTempListeners.size() - 1; i >= 0; i--) {
                PowerTemperatureListener listener = mPowerTempListeners.get(i);
                listener.onTemperatureChanged(temperature);
            }
        }
    }

    @Override // com.android.server.display.common.callback.ITempCallback
    public void onShellTemperatureChanged(int temperature) {
    }

    @Override // com.android.server.display.common.callback.ITempCallback
    public boolean needCheckTemperature() {
        if (hasDisplayEnhanceOpen()) {
            return true;
        }
        return (!hasHighTemp() || this.mVivoLowPower == null || this.mVivoLowPower.getLowPowerEnable()) ? false : true;
    }

    @Override // com.android.server.display.common.callback.ILowPowerCallback
    public void onLowPowerChanged(int lowPowerLevel) {
        boolean mainSwitchChange = false;
        synchronized (mPowerTempListeners) {
            for (int i = mPowerTempListeners.size() - 1; i >= 0; i--) {
                PowerTemperatureListener listener = mPowerTempListeners.get(i);
                mainSwitchChange |= listener.onPowerStateChanged(lowPowerLevel);
            }
        }
        if (mainSwitchChange) {
            this.mVivoTemperature.scheduleHighTempCheck();
        }
    }

    @Override // com.android.server.display.common.callback.ILowPowerCallback
    public void onBatteryLevelChanged(int batteryLevel) {
    }

    @Override // com.android.server.display.common.callback.ILowPowerCallback
    public void onBatteryTemperatureChanged(int batteryTemperature) {
    }

    private boolean hasDisplayEnhanceOpen() {
        if (this.mMemcController == null || !this.mMemcController.isMainSwitchOpen()) {
            if (this.mSdr2HdrSwController == null || !this.mSdr2HdrSwController.isMainSwitchOpen()) {
                if (this.mSdr2HdrHwController == null || !this.mSdr2HdrHwController.isMainSwitchOpen()) {
                    if (this.mMTKSdr2HdrController != null && this.mMTKSdr2HdrController.isMainSwitchOpen()) {
                        return true;
                    }
                    return false;
                }
                return true;
            }
            return true;
        }
        return true;
    }

    private boolean hasHighTemp() {
        return (this.mMemcController != null && this.mMemcController.getHighTempSetting() == 1) || (this.mSdr2HdrSwController != null && this.mSdr2HdrSwController.getHighTempSetting() == 1) || ((this.mSdr2HdrHwController != null && this.mSdr2HdrHwController.getHighTempSetting() == 1) || (this.mMTKSdr2HdrController != null && this.mMTKSdr2HdrController.getHighTempSetting() == 1));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public DisplayEnhanceController getDisplayEnhanceController(int enhanceType) {
        switch (enhanceType) {
            case 0:
                DisplayEnhanceController controller = this.mMemcController;
                return controller;
            case 1:
                DisplayEnhanceController controller2 = this.mSdr2HdrHwController;
                return controller2;
            case 2:
                DisplayEnhanceController controller3 = this.mSdr2HdrSwController;
                return controller3;
            case 7:
                DisplayEnhanceController controller4 = this.mMTKSdr2HdrController;
                return controller4;
            default:
                return null;
        }
    }

    public static boolean isNovaAvailable() {
        if (LcmFeature.mSupportNovaGameSdr2Hdr || LcmFeature.mSupportNovaGameMemc || !"unknown".equals(mNovaIcVersion)) {
            return true;
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void dumpInternal(PrintWriter pw) {
        pw.println("VIVO DISPLAY ENHANCE MANAGER dumpsys (vivo_display_enhance)");
        synchronized (mDisplayEnhanceListeners) {
            for (int i = mDisplayEnhanceListeners.size() - 1; i >= 0; i--) {
                DisplayEnhanceListener listener = mDisplayEnhanceListeners.get(i);
                listener.dump(pw);
            }
        }
    }

    public class BinderService extends IVivoDisplayEnhanceManager.Stub {
        public static final String serviceName = "vivo_display_enhance";

        public BinderService() {
        }

        public void setDisplayEnhanceState(int type, int state) {
            int uid = Binder.getCallingUid();
            String packageName = VivoDisplayEnhanceManagerService.this.mContext.getPackageManager().getNameForUid(uid);
            if (VivoDisplayEnhanceManagerService.isNovaAvailable() && type != 2 && type != 7) {
                VSlog.e(VivoDisplayEnhanceManagerService.TAG, "setDisplayEnhanceStatetype=" + type + " uid = " + uid + " pid = " + Binder.getCallingPid() + " packageName = " + packageName);
                if (VivoDisplayEnhanceManagerService.this.mContext != null) {
                    VivoDisplayEnhanceManagerService.this.mContext.enforceCallingPermission("android.permission.WRITE_SETTINGS", "setDisplayEnhanceState");
                }
                if (VivoDisplayEnhanceManagerService.this.mNovaUsecaseController != null) {
                    VivoDisplayEnhanceManagerService.this.mNovaUsecaseController.setDisplayEnhanceState(type, state);
                    return;
                }
                return;
            }
            long token = Binder.clearCallingIdentity();
            try {
                DisplayEnhanceController controller = VivoDisplayEnhanceManagerService.this.getDisplayEnhanceController(type);
                if (controller == null) {
                    VSlog.e(VivoDisplayEnhanceManagerService.TAG, "setDisplayEnhanceState fail, type=" + type);
                    return;
                }
                VSlog.d(VivoDisplayEnhanceManagerService.TAG, "setDisplayEnhanceState: type=" + type + ", state=" + state);
                if (controller.isMainSwitchOpen() || state != 1 || !VivoDisplayEnhanceManagerService.this.mVivoTemperature.checkIsHighTemperature()) {
                    controller.setDisplayEnhanceState(state);
                    VivoDisplayEnhanceManagerService.this.mVivoTemperature.scheduleHighTempCheck();
                    return;
                }
                if (type == 0) {
                    VivoDisplayEnhanceManagerService.this.mDisplayEnhanceToast.showHighTemperatureToast(1);
                } else if (type == 1 || type == 2 || type == 7) {
                    VivoDisplayEnhanceManagerService.this.mDisplayEnhanceToast.showHighTemperatureToast(2);
                }
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public int getDisplayEnhanceState(int type) {
            long token = Binder.clearCallingIdentity();
            try {
                if (VivoDisplayEnhanceManagerService.isNovaAvailable() && type != 2 && type != 7 && VivoDisplayEnhanceManagerService.this.mNovaUsecaseController != null) {
                    return VivoDisplayEnhanceManagerService.this.mNovaUsecaseController.getDisplayEnhanceState(type);
                }
                DisplayEnhanceController controller = VivoDisplayEnhanceManagerService.this.getDisplayEnhanceController(type);
                if (controller != null) {
                    return controller.getDisplayEnhanceState();
                }
                VSlog.e(VivoDisplayEnhanceManagerService.TAG, "getDisplayEnhanceState fail, type=" + type);
                Binder.restoreCallingIdentity(token);
                return 0;
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public List<String> getSupportAppList(int type) {
            long token = Binder.clearCallingIdentity();
            try {
                if (VivoDisplayEnhanceManagerService.isNovaAvailable() && type != 2 && type != 7 && VivoDisplayEnhanceManagerService.this.mNovaUsecaseController != null) {
                    return VivoDisplayEnhanceManagerService.this.mNovaUsecaseController.getSupportList(type);
                }
                DisplayEnhanceController controller = VivoDisplayEnhanceManagerService.this.getDisplayEnhanceController(type);
                if (controller != null) {
                    return controller.getSupportAppList();
                }
                VSlog.e(VivoDisplayEnhanceManagerService.TAG, "getSupportAppList fail, type=" + type);
                Binder.restoreCallingIdentity(token);
                return null;
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public int getPackageSettingState(int type, String name) {
            long token = Binder.clearCallingIdentity();
            try {
                if (VivoDisplayEnhanceManagerService.isNovaAvailable() && type != 2 && type != 7 && VivoDisplayEnhanceManagerService.this.mNovaUsecaseController != null) {
                    return VivoDisplayEnhanceManagerService.this.mNovaUsecaseController.getPackageSettingState(type, name);
                }
                DisplayEnhanceController controller = VivoDisplayEnhanceManagerService.this.getDisplayEnhanceController(type);
                if (controller != null) {
                    return controller.getPackageSettingState(name);
                }
                VSlog.e(VivoDisplayEnhanceManagerService.TAG, "getPackageSettingState fail, type=" + type);
                Binder.restoreCallingIdentity(token);
                return 0;
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public void setPackageSettingState(int type, String name, int state) {
            long token = Binder.clearCallingIdentity();
            try {
                if (VivoDisplayEnhanceManagerService.isNovaAvailable() && type != 2 && type != 7) {
                    if (VivoDisplayEnhanceManagerService.this.mNovaUsecaseController != null) {
                        VivoDisplayEnhanceManagerService.this.mNovaUsecaseController.setPackageSettingState(type, name, state);
                    }
                    return;
                }
                DisplayEnhanceController controller = VivoDisplayEnhanceManagerService.this.getDisplayEnhanceController(type);
                if (controller == null) {
                    VSlog.e(VivoDisplayEnhanceManagerService.TAG, "setPackageSettingState fail, type=" + type);
                } else {
                    controller.setPackageSettingState(name, state);
                }
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public int setDisplayEnhanceConfigure(int type, int[] values, int count) {
            long token = Binder.clearCallingIdentity();
            try {
                if (VivoDisplayEnhanceManagerService.isNovaAvailable()) {
                    VSlog.e(VivoDisplayEnhanceManagerService.TAG, "setDisplayEnhanceConfigure, type=" + type + " count = " + count + " isNovaAvailable = " + VivoDisplayEnhanceManagerService.isNovaAvailable());
                    if (VivoDisplayEnhanceManagerService.this.mNovaUsecaseController != null) {
                        return VivoDisplayEnhanceManagerService.this.mNovaUsecaseController.setDisplayEnhanceConfigure(type, values, count);
                    }
                }
                if (VivoDisplayEnhanceManagerService.isIrisAvailable()) {
                    return VivoDisplayEnhanceManagerService.this.mDisplayEnhanceConfig.irisConfigureSet(type, values, count);
                }
                VSlog.e(VivoDisplayEnhanceManagerService.TAG, "Setting operation. Not support IIris");
                Binder.restoreCallingIdentity(token);
                return -1;
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public int setMTKMFRCConfigure(int type, int[] values, int count) {
            long token = Binder.clearCallingIdentity();
            try {
                VSlog.e(VivoDisplayEnhanceManagerService.TAG, "setMTKMFRCConfigure, type=" + type + " count = " + count);
                if (AbsMTKMFRCController.getInstance() == null) {
                    VSlog.e(VivoDisplayEnhanceManagerService.TAG, "AbsMTKMFRCController is null");
                    Binder.restoreCallingIdentity(token);
                    return -1;
                }
                return AbsMTKMFRCController.getInstance().setMTKMFRCConfigure(type, values, count);
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public int getMTKMFRCConfigure(int type, int[] values, int count) {
            long token = Binder.clearCallingIdentity();
            try {
                VSlog.e(VivoDisplayEnhanceManagerService.TAG, "getMTKMFRCConfigure, type=" + type + " count = " + count);
                if (AbsMTKMFRCController.getInstance() == null) {
                    VSlog.e(VivoDisplayEnhanceManagerService.TAG, "AbsMTKMFRCController is null");
                    Binder.restoreCallingIdentity(token);
                    return -1;
                }
                return AbsMTKMFRCController.getInstance().getMTKMFRCConfigure(type, values, count);
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public int getDisplayEnhanceConfigure(int type, int[] values, int count) {
            long token = Binder.clearCallingIdentity();
            try {
                if (VivoDisplayEnhanceManagerService.isNovaAvailable() && VivoDisplayEnhanceManagerService.this.mNovaUsecaseController != null) {
                    return VivoDisplayEnhanceManagerService.this.mNovaUsecaseController.getDisplayEnhanceConfigure(type, values, count);
                }
                if (VivoDisplayEnhanceManagerService.isIrisAvailable()) {
                    return VivoDisplayEnhanceManagerService.this.mDisplayEnhanceConfig.irisConfigureGet(type, values, count);
                }
                VSlog.e(VivoDisplayEnhanceManagerService.TAG, "Inquiring operation. Not support IIris");
                Binder.restoreCallingIdentity(token);
                return -1;
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public void sendCommandToIC(Bundle bundle) {
            String packageName = VivoDisplayEnhanceManagerService.this.mContext.getPackageManager().getNameForUid(Binder.getCallingUid());
            VSlog.e(VivoDisplayEnhanceManagerService.TAG, "sendCommandToIC, bundle = " + bundle + " packageName = " + packageName + " isNovaAvailable = " + VivoDisplayEnhanceManagerService.isNovaAvailable());
            long token = Binder.clearCallingIdentity();
            try {
                if (VivoDisplayEnhanceManagerService.isNovaAvailable() && VivoDisplayEnhanceManagerService.this.mNovaUsecaseController != null) {
                    VivoDisplayEnhanceManagerService.this.mNovaUsecaseController.sendCommandToIC(packageName, bundle);
                }
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public void registerIcStateCallback(IVivoDisplayEnhanceCallback callback) {
            VSlog.e(VivoDisplayEnhanceManagerService.TAG, "registerIcStateCallback, callback = " + callback);
            String packageName = VivoDisplayEnhanceManagerService.this.mContext.getPackageManager().getNameForUid(Binder.getCallingUid());
            long token = Binder.clearCallingIdentity();
            try {
                if (VivoDisplayEnhanceManagerService.isNovaAvailable() && VivoDisplayEnhanceManagerService.this.mNovaUsecaseController != null) {
                    VivoDisplayEnhanceManagerService.this.mNovaUsecaseController.registerIcStateCallback(packageName, callback);
                }
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public void unregisterIcStateCallback(IVivoDisplayEnhanceCallback callback) {
            VSlog.e(VivoDisplayEnhanceManagerService.TAG, "unregisterIcStateCallback, callback = " + callback);
            String packageName = VivoDisplayEnhanceManagerService.this.mContext.getPackageManager().getNameForUid(Binder.getCallingUid());
            long token = Binder.clearCallingIdentity();
            try {
                if (VivoDisplayEnhanceManagerService.isNovaAvailable() && VivoDisplayEnhanceManagerService.this.mNovaUsecaseController != null) {
                    VivoDisplayEnhanceManagerService.this.mNovaUsecaseController.unregisterIcStateCallback(packageName, callback);
                }
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public int getCurrentIcState() {
            String packageName = VivoDisplayEnhanceManagerService.this.mContext.getPackageManager().getNameForUid(Binder.getCallingUid());
            VSlog.e(VivoDisplayEnhanceManagerService.TAG, "getCurrentIcState packageName = " + packageName);
            long token = Binder.clearCallingIdentity();
            try {
                if (VivoDisplayEnhanceManagerService.isNovaAvailable() && VivoDisplayEnhanceManagerService.this.mNovaUsecaseController != null) {
                    return VivoDisplayEnhanceManagerService.this.mNovaUsecaseController.getCurrentIcState();
                }
                Binder.restoreCallingIdentity(token);
                return -1;
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public int setDisplayEnhanceConfigureVGpu(int type, int[] values, int count) {
            long token = Binder.clearCallingIdentity();
            String packageName = VivoDisplayEnhanceManagerService.this.mContext.getPackageManager().getNameForUid(Binder.getCallingUid());
            VSlog.e(VivoDisplayEnhanceManagerService.TAG, "setDisplayEnhanceConfigureVGpu packageName = " + packageName);
            try {
                return GameInjectorImpl.getInstance().setDisplayEnhanceConfigureVGpu(type, values, count);
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public int getDisplayEnhanceMemcFps() {
            long token = Binder.clearCallingIdentity();
            try {
                if (VivoDisplayEnhanceManagerService.isNovaAvailable() && VivoDisplayEnhanceManagerService.this.mNovaUsecaseController != null) {
                    return VivoDisplayEnhanceManagerService.this.mNovaUsecaseController.getDisplayEnhanceMemcFps();
                }
                Binder.restoreCallingIdentity(token);
                return 0;
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public int getDisplayEnhanceStepAllow() {
            long token = Binder.clearCallingIdentity();
            try {
                if (VivoDisplayEnhanceManagerService.isNovaAvailable() && VivoDisplayEnhanceManagerService.this.mNovaUsecaseController != null) {
                    return VivoDisplayEnhanceManagerService.this.mNovaUsecaseController.getDisplayEnhanceStepAllow();
                }
                Binder.restoreCallingIdentity(token);
                return 0;
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
            if (!DumpUtils.checkDumpPermission(VivoDisplayEnhanceManagerService.this.mContext, VivoDisplayEnhanceManagerService.TAG, pw)) {
                return;
            }
            long token = Binder.clearCallingIdentity();
            try {
                VivoDisplayEnhanceManagerService.this.dumpInternal(pw);
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }
    }
}
