package com.android.server.display.color.displayenhance;

import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.os.SystemProperties;
import android.provider.Settings;
import android.view.Display;
import android.view.WindowManager;
import com.android.server.display.color.displayenhance.MemcHdrWhiteList;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.ApplicationPackageObserver;
import com.vivo.services.rms.display.RefreshRateAdjuster;
import com.vivo.services.rms.display.SceneManager;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class MemcDisplayEnhanceController extends DisplayEnhanceController implements DisplayEnhanceListener, PowerTemperatureListener {
    private static final String APPS_MEMC_TOAST_STATUS = "apps_memc_toast_status";
    public static final int DUAL_CHANNEL = 2;
    private static final String KEY_USER_SETTING_RESOLUTION = "vivo_screen_resolution";
    private static final String MEMC_APPS_SWITCH_SETTING = "memc_apps_switch_setting";
    private static final String MEMC_MAIN_SWITCH_SETTING = "memc_main_switch_setting";
    private static final int MEMC_MSG_AT_ONECE = 0;
    private static final int MEMC_MSG_DELAY_TIME_100 = 100;
    private static final int MEMC_REQURIED_FPS_60 = 60;
    private static final String MEMC_USER_SWITCH_SETTING = "memc_user_switch_setting";
    private static final int MSG_ACQUIRE_REFRESH_RATE = 3;
    private static final int MSG_INIT_APP_LIST = 0;
    private static final int MSG_SET_MEMC_STATE = 2;
    private static final int MSG_UPDATE_APP_LIST = 1;
    private static final int MSG_UPDATE_ORIENTATION = 4;
    public static final int SINGLE_CHANNEL = 1;
    static final String TAG = "MemcDisplayEnhanceController";
    private boolean DBG;
    private ApplicationPackageObserver mAppObserver;
    private final BroadcastReceiver mBroadcastReceiver;
    private ContentObserver mContentObserver;
    private Context mContext;
    private DisplayEnhanceIrisConfig mDisplayEnhanceConfig;
    private DisplayEnhanceToast mDisplayEnhanceToast;
    private long mHandle;
    private Handler mHandler;
    private IntentFilter mIntentFilter;
    private MemcHdrWhiteList mMemcHdrWhiteList;
    private HandlerThread mMemcThread;
    private int mMemcWhiteListFunctionState;
    private boolean mMemcWindowEnable;
    private final Object mPackageWhiteListLock;
    private volatile HashMap<String, HashMap<String, String>> mPackageWhiteListMap;
    private volatile int mPhysicalWidth;
    private volatile int mResolutionWidth;
    private static volatile MemcDisplayEnhanceController mMemcController = null;
    private static boolean mLandscapeState = false;

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceController
    public /* bridge */ /* synthetic */ boolean checkLowPowerStatus(int i) {
        return super.checkLowPowerStatus(i);
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceController
    public /* bridge */ /* synthetic */ boolean checkTemperature(int i) {
        return super.checkTemperature(i);
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceController
    public /* bridge */ /* synthetic */ int getHighTempSetting() {
        return super.getHighTempSetting();
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceController
    public /* bridge */ /* synthetic */ int getPackageSettingState(String str) {
        return super.getPackageSettingState(str);
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceController
    public /* bridge */ /* synthetic */ List getSupportAppList() {
        return super.getSupportAppList();
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceController
    public /* bridge */ /* synthetic */ void initAppSwitch(String str) {
        super.initAppSwitch(str);
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceController
    public /* bridge */ /* synthetic */ boolean isMainSwitchOpen() {
        return super.isMainSwitchOpen();
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceController
    public /* bridge */ /* synthetic */ void putHighTempSetting(int i) {
        super.putHighTempSetting(i);
    }

    private MemcDisplayEnhanceController(Context context) {
        super(context);
        this.mHandle = -1L;
        this.DBG = SystemProperties.getBoolean(LcmProperty.DISPLAY_ENHANCE_DEBUG, false);
        this.mMemcWindowEnable = SystemProperties.getBoolean(LcmProperty.MEMC_WINDOW_ENABLE, false);
        this.mPackageWhiteListMap = null;
        this.mPackageWhiteListLock = new Object();
        this.mAppObserver = null;
        this.mDisplayEnhanceConfig = null;
        this.mDisplayEnhanceToast = null;
        this.mMemcHdrWhiteList = null;
        this.mMemcWhiteListFunctionState = 0;
        this.mBroadcastReceiver = new MemcBroadcastReceiver();
        this.mResolutionWidth = 1080;
        this.mPhysicalWidth = 1260;
        this.mContext = context.getApplicationContext();
        this.mMemcThread = new HandlerThread(TAG);
        if (this.mMemcThread != null) {
            this.mMemcThread.start();
            this.mHandler = new MemcHandler(this.mMemcThread.getLooper());
        }
        this.mAppObserver = ApplicationPackageObserver.getInstance(context);
        this.mDisplayEnhanceConfig = DisplayEnhanceIrisConfig.getInstance(context);
        this.mDisplayEnhanceToast = DisplayEnhanceToast.getInstance(context);
        this.mMemcHdrWhiteList = MemcHdrWhiteList.getInstance(context);
        this.mMemcHdrWhiteList.setWhiteListUpdataeListener(new MemcHdrWhiteList.WhiteListUpdataeListener() { // from class: com.android.server.display.color.displayenhance.MemcDisplayEnhanceController.1
            @Override // com.android.server.display.color.displayenhance.MemcHdrWhiteList.WhiteListUpdataeListener
            public void updateWhiteList(HashMap<String, HashMap<String, String>> hashMap) {
                Message msg = MemcDisplayEnhanceController.this.mHandler.obtainMessage();
                msg.what = 1;
                msg.obj = hashMap;
                MemcDisplayEnhanceController.this.mHandler.sendMessage(msg);
            }
        });
        this.mHandler.sendEmptyMessage(0);
        VivoDisplayEnhanceManagerService.registerPowerTempListener(this);
        this.isUserMainSwitchOpen = getUserSwitchSetting() == 1;
        this.isMainSwitchOpen = getMainSwitchSetting() == 1;
        if (this.isMainSwitchOpen) {
            VivoDisplayEnhanceManagerService.registerDisplayEnhanceListener(this);
        }
        if (this.mMemcWindowEnable) {
            this.mDisplayEnhanceConfig.setMemcWindowEnable(true);
        }
        registerBroadCast();
        getEventObserver();
        if (LcmFeature.mSupportApScaling) {
            getDefaultScreenResulotionInfo();
            onUserSettingsResolutionChanged();
        }
        VSlog.d(TAG, "AP scale state " + LcmFeature.mSupportApScaling);
    }

    public static MemcDisplayEnhanceController getInstance(Context context) {
        if (mMemcController == null) {
            synchronized (MemcDisplayEnhanceController.class) {
                if (mMemcController == null) {
                    mMemcController = new MemcDisplayEnhanceController(context);
                }
            }
        }
        return mMemcController;
    }

    public static MemcDisplayEnhanceController getExistInstance() {
        return mMemcController;
    }

    private void getEventObserver() {
        ContentResolver cr = this.mContext.getContentResolver();
        this.mContentObserver = new ContentObserver(null) { // from class: com.android.server.display.color.displayenhance.MemcDisplayEnhanceController.2
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange, Uri uri) {
                char c;
                super.onChange(selfChange, uri);
                String setting = uri == null ? null : uri.getLastPathSegment();
                VSlog.d(MemcDisplayEnhanceController.TAG, "setting " + setting + " changed");
                if (setting != null) {
                    switch (setting.hashCode()) {
                        case -244275828:
                            if (setting.equals("vivo_screen_resolution")) {
                                c = 0;
                                break;
                            }
                        default:
                            c = 65535;
                            break;
                    }
                    switch (c) {
                        case 0:
                            MemcDisplayEnhanceController.this.onUserSettingsResolutionChanged();
                            break;
                    }
                }
            }
        };
        if (this.mContentObserver != null && LcmFeature.mSupportApScaling) {
            cr.registerContentObserver(Settings.System.getUriFor("vivo_screen_resolution"), false, this.mContentObserver, -2);
        }
    }

    private int getWidthFromResolution(String resolution, int widthValue) {
        int width = widthValue;
        if (resolution != null) {
            try {
                if (!resolution.equals("null")) {
                    int index = resolution.indexOf("x");
                    width = Integer.valueOf(resolution.substring(0, index)).intValue();
                }
            } catch (Exception e) {
                VSlog.e(TAG, "Failed to get screen width info, exception: " + e);
                return -1;
            }
        }
        VSlog.i(TAG, "resolution: " + resolution + ", w " + width);
        return width;
    }

    private void getDefaultScreenResulotionInfo() {
        this.mResolutionWidth = getWidthFromResolution(LcmFeature.mDefaultResolution, this.mResolutionWidth);
    }

    private void getPhysicalResulotionInfo() {
        try {
            Display display = ((WindowManager) this.mContext.getSystemService("window")).getDefaultDisplay();
            this.mPhysicalWidth = display.getMode().getPhysicalWidth();
        } catch (Exception e) {
            VSlog.e(TAG, "Failed to get physical width info, exception: " + e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onUserSettingsResolutionChanged() {
        String resolution = Settings.System.getStringForUser(this.mContext.getContentResolver(), "vivo_screen_resolution", -2);
        this.mResolutionWidth = getWidthFromResolution(resolution, this.mResolutionWidth);
        getPhysicalResulotionInfo();
    }

    private final class MemcHandler extends Handler {
        public MemcHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 0:
                    synchronized (MemcDisplayEnhanceController.this.mPackageWhiteListLock) {
                        MemcDisplayEnhanceController.this.mPackageWhiteListMap = MemcDisplayEnhanceController.this.mMemcHdrWhiteList.parserAppInfo();
                        break;
                    }
                case 1:
                    break;
                case 2:
                    if (msg.arg1 != 0) {
                        int fps = MemcDisplayEnhanceController.this.getRefreshRate();
                        if (fps == 60 && MemcDisplayEnhanceController.mLandscapeState) {
                            MemcDisplayEnhanceController.this.mDisplayEnhanceConfig.setIrisStateMachine(1, msg.arg1);
                            String packageName = MemcDisplayEnhanceController.this.mAppObserver.getForegroundAppPackageName();
                            if (MemcDisplayEnhanceController.this.mDisplayEnhanceToast.getPackageToastStatus(packageName) == 0) {
                                MemcDisplayEnhanceController.this.mDisplayEnhanceToast.showCommonActivatedToast();
                                MemcDisplayEnhanceController.this.mDisplayEnhanceToast.setPackageToastStatus(packageName, 1);
                                return;
                            }
                            return;
                        }
                        VSlog.e(MemcDisplayEnhanceController.TAG, "memc fail: current refresh rate is " + fps + " , landscape state " + MemcDisplayEnhanceController.mLandscapeState);
                        return;
                    }
                    MemcDisplayEnhanceController.this.releaseRefreshRate();
                    MemcDisplayEnhanceController.this.mDisplayEnhanceConfig.setIrisStateMachine(1, 0);
                    return;
                case 3:
                    MemcDisplayEnhanceController.this.acquireRefreshRate(msg.arg1);
                    MemcDisplayEnhanceController.this.sendSetMemcStateMsg(msg.arg2, 100);
                    return;
                default:
                    return;
            }
            if (msg.obj != null) {
                synchronized (MemcDisplayEnhanceController.this.mPackageWhiteListLock) {
                    MemcDisplayEnhanceController.this.mPackageWhiteListMap = (HashMap) msg.obj;
                }
            }
            MemcDisplayEnhanceController.this.initAppSwitch((HashMap<String, HashMap<String, String>>) MemcDisplayEnhanceController.this.mPackageWhiteListMap);
            MemcDisplayEnhanceController.this.mDisplayEnhanceToast.initToastStatus(MemcDisplayEnhanceController.this.mPackageWhiteListMap);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void acquireRefreshRate(int rate) {
        if (this.mHandle < 0) {
            Process.myPid();
            VSlog.d(TAG, "acquire refresh rate to " + rate);
            this.mHandle = RefreshRateAdjuster.getInstance().acquireRefreshRate(SceneManager.FIX_RATE_SCENE, "MemcDisplayEnhance", -1, 0, rate, 0, 0, 0, 100, 0, 0, Process.myPid(), 0);
            if (this.mHandle < 0) {
                VSlog.e(TAG, "acquireRefreshRate fail");
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void releaseRefreshRate() {
        if (this.mHandle > 0) {
            VSlog.d(TAG, "releaseRefreshRate from memc");
            RefreshRateAdjuster.getInstance().releaseRefreshRate(this.mHandle);
            this.mHandle = -1L;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int getRefreshRate() {
        DisplayManager dm = (DisplayManager) this.mContext.getSystemService("display");
        Display display = dm.getDisplay(0);
        return (int) display.getRefreshRate();
    }

    private void sendAcquireRefreshRateMsg(int rate, int memcChanel, int delay) {
        Message msg = this.mHandler.obtainMessage();
        msg.what = 3;
        msg.arg1 = rate;
        msg.arg2 = memcChanel;
        if (this.mHandler.hasMessages(3)) {
            VSlog.d(TAG, "Has msg acquire refresh rate,remove it!");
            this.mHandler.removeMessages(3);
        }
        if (this.mHandler.hasMessages(2)) {
            VSlog.d(TAG, "Has msg set memc state,remove it!");
            this.mHandler.removeMessages(2);
        }
        this.mHandler.sendMessageDelayed(msg, delay);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendSetMemcStateMsg(int state, int delay) {
        Message msg = this.mHandler.obtainMessage();
        msg.what = 2;
        msg.arg1 = state;
        if (this.mHandler.hasMessages(3)) {
            VSlog.d(TAG, "Has msg acquire refresh rate,remove it!");
            this.mHandler.removeMessages(3);
        }
        if (this.mHandler.hasMessages(2)) {
            VSlog.d(TAG, "Has msg set memc state,remove it!");
            this.mHandler.removeMessages(2);
        }
        this.mHandler.sendMessageDelayed(msg, delay);
    }

    private void updateMemcState(int state, int delay) {
        if (state == 0) {
            sendSetMemcStateMsg(state, 0);
        } else if (mLandscapeState) {
            sendAcquireRefreshRateMsg(60, state, delay);
        } else {
            VSlog.d(TAG, "landscape state " + mLandscapeState + ", skip it");
        }
    }

    private void setMemcState(int state, int delay) {
        VSlog.d(TAG, "record memc state=" + state + " delay " + delay);
        this.mMemcWhiteListFunctionState = state;
        updateMemcState(state, delay);
    }

    private void putMainSwitchSetting(int value) {
        VSlog.d(TAG, "putMainSwitchSetting: " + value);
        if (value == 1) {
            VivoDisplayEnhanceManagerService.registerDisplayEnhanceListener(this);
        } else {
            VivoDisplayEnhanceManagerService.unregisterDisplayEnhanceListener(this);
        }
        Settings.System.putIntForUser(this.mContext.getContentResolver(), MEMC_MAIN_SWITCH_SETTING, value, -2);
    }

    private int getMainSwitchSetting() {
        int value = Settings.System.getIntForUser(this.mContext.getContentResolver(), MEMC_MAIN_SWITCH_SETTING, 0, -2);
        return value;
    }

    private void putUserSwitchSetting(int value) {
        VSlog.d(TAG, "putUserSwitchSetting: " + value);
        Settings.System.putIntForUser(this.mContext.getContentResolver(), MEMC_USER_SWITCH_SETTING, value, -2);
    }

    public int getUserSwitchSetting() {
        int value = Settings.System.getIntForUser(this.mContext.getContentResolver(), MEMC_USER_SWITCH_SETTING, 0, -2);
        return value;
    }

    private void putAppSwitchSetting() {
        try {
            synchronized (this.mAppSwitchLock) {
                JSONObject object = new JSONObject(this.mAppSwitch);
                VSlog.d(TAG, "putAppSwitchSetting:  json = " + object.toString());
                Settings.System.putStringForUser(this.mContext.getContentResolver(), MEMC_APPS_SWITCH_SETTING, object.toString(), -2);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "putAppSwitchSetting: json exception ");
        }
    }

    private String getAppSwitchSetting() {
        return Settings.System.getStringForUser(this.mContext.getContentResolver(), MEMC_APPS_SWITCH_SETTING, -2);
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void onScreenStateChanged(int state) {
        if (this.mHandler == null) {
            VSlog.d(TAG, "Init is not ready.");
        } else if (state == VivoDisplayEnhanceManagerService.SCREEN_OFF) {
            VSlog.d(TAG, "Screen Off");
            setMemcState(0, 0);
        }
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void onForegroundPackageChanged(String name) {
        HashMap<String, String> activityWhiteListMap;
        String memcChannel;
        VSlog.d(TAG, "onForegroundPackageChanged to " + name + ", AP scale state " + LcmFeature.mSupportApScaling + ", screen width " + this.mResolutionWidth + ", physical width " + this.mPhysicalWidth);
        synchronized (this.mPackageWhiteListLock) {
            activityWhiteListMap = this.mPackageWhiteListMap.get(name);
        }
        if (this.mAppObserver.isLauncher(name) || name == null) {
            setMemcState(0, 0);
        } else if (activityWhiteListMap != null && getPackageSettingState(name) == 1 && (memcChannel = activityWhiteListMap.get(this.mAppObserver.getForegroundActivityName())) != null) {
            setMemcState(getMemcMode(memcChannel), 1000);
        }
    }

    private int getMemcMode(String name) {
        return "dual-channel".equals(name) ? (this.mResolutionWidth == this.mPhysicalWidth || !LcmFeature.mSupportApScaling) ? 2 : 1 : "single-channel".equals(name) ? 1 : -1;
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void onForegroundActivityChanged(String name, int state) {
        HashMap<String, String> activityWhiteListMap;
        String packageName = this.mAppObserver.getForegroundAppPackageName();
        synchronized (this.mPackageWhiteListLock) {
            activityWhiteListMap = this.mPackageWhiteListMap.get(packageName);
        }
        if (activityWhiteListMap != null && getPackageSettingState(packageName) == 1 && activityWhiteListMap.containsKey(name)) {
            if (state == 1) {
                String memcChannel = activityWhiteListMap.get(name);
                if (memcChannel != null) {
                    String preActivityName = this.mAppObserver.getForegroundActivityName();
                    if (preActivityName == null || !preActivityName.contains("Launcher")) {
                        setMemcState(getMemcMode(memcChannel), 0);
                        return;
                    } else {
                        setMemcState(getMemcMode(memcChannel), 1000);
                        return;
                    }
                }
                return;
            }
            setMemcState(0, 0);
        }
    }

    @Override // com.android.server.display.color.displayenhance.PowerTemperatureListener
    public boolean onTemperatureChanged(int temperature) {
        HashMap<String, String> activityWhiteListMap;
        String memcChannel;
        synchronized (this.mMainSwitchLock) {
            boolean needUpdate = super.checkTemperature(temperature);
            if (needUpdate) {
                boolean memcEnable = true;
                putMainSwitchSetting(this.isMainSwitchOpen ? 1 : 0);
                String packageName = this.mAppObserver.getForegroundAppPackageName();
                String activityName = this.mAppObserver.getForegroundActivityName();
                if (getPackageSettingState(packageName) == 1 && activityName != null) {
                    synchronized (this.mPackageWhiteListLock) {
                        activityWhiteListMap = this.mPackageWhiteListMap.get(packageName);
                    }
                    if (activityWhiteListMap != null && (memcChannel = activityWhiteListMap.get(activityName)) != null) {
                        if (this.mDisplayEnhanceConfig.getMemcMode() == 0) {
                            memcEnable = false;
                        }
                        if (!this.isMainSwitchOpen && memcEnable) {
                            setMemcState(0, 0);
                        } else if (this.isMainSwitchOpen && !memcEnable) {
                            setMemcState(getMemcMode(memcChannel), 0);
                        }
                    }
                }
            }
        }
        return this.isHighTemp;
    }

    @Override // com.android.server.display.color.displayenhance.PowerTemperatureListener
    public boolean onPowerStateChanged(int state) {
        boolean needUpdate;
        synchronized (this.mMainSwitchLock) {
            needUpdate = super.checkLowPowerStatus(state);
            if (needUpdate) {
                putMainSwitchSetting(this.isMainSwitchOpen ? 1 : 0);
            }
        }
        return needUpdate;
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void dump(PrintWriter pw) {
        HashMap<String, String> activityWhiteListMap;
        pw.println("Memc display enhance:");
        for (String key : this.mPackageWhiteListMap.keySet()) {
            synchronized (this.mPackageWhiteListLock) {
                activityWhiteListMap = this.mPackageWhiteListMap.get(key);
            }
            Integer state = this.mAppSwitch.get(key);
            int appSwitchState = state != null ? state.intValue() : 0;
            pw.println("    Package: " + key + ", " + appSwitchState);
            if (activityWhiteListMap != null && !activityWhiteListMap.isEmpty()) {
                for (Map.Entry<String, String> entry : activityWhiteListMap.entrySet()) {
                    pw.println("        Activity: " + entry.getKey() + ", " + entry.getValue());
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initAppSwitch(HashMap<String, HashMap<String, String>> packageMap) {
        synchronized (this.mAppSwitchLock) {
            for (String key : packageMap.keySet()) {
                this.mAppSwitch.put(key, 1);
                this.mAppPackageList.add(key);
            }
        }
        String appSwitch = getAppSwitchSetting();
        if (appSwitch != null) {
            super.initAppSwitch(appSwitch);
        }
        putAppSwitchSetting();
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceController
    public void setDisplayEnhanceState(int state) {
        synchronized (this.mMainSwitchLock) {
            putMainSwitchSetting(state);
            putUserSwitchSetting(state);
            super.setDisplayEnhanceState(state);
        }
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceController
    public int getDisplayEnhanceState() {
        return getMainSwitchSetting();
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceController
    public void setPackageSettingState(String name, int state) {
        super.setPackageSettingState(name, state);
        putAppSwitchSetting();
    }

    private boolean isLandscape() {
        return this.mContext != null && this.mContext.getResources().getConfiguration().orientation == 2;
    }

    private void registerBroadCast() {
        this.mIntentFilter = new IntentFilter();
        this.mIntentFilter.addAction("android.intent.action.CONFIGURATION_CHANGED");
        this.mContext.registerReceiver(this.mBroadcastReceiver, this.mIntentFilter, 2);
    }

    private final class MemcBroadcastReceiver extends BroadcastReceiver {
        private MemcBroadcastReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent == null) {
                return;
            }
            String action = intent.getAction();
            if (action.equals("android.intent.action.CONFIGURATION_CHANGED")) {
                MemcDisplayEnhanceController.this.oritationChanged();
            }
        }
    }

    private void clearMessage(int msg) {
        if (this.mHandler.hasMessages(msg)) {
            VSlog.d(TAG, "Has msg " + msg + ", remove it");
            this.mHandler.removeMessages(msg);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void oritationChanged() {
        boolean state = isLandscape();
        if (state != mLandscapeState) {
            mLandscapeState = state;
            int memcState = mLandscapeState ? this.mMemcWhiteListFunctionState : 0;
            VSlog.d(TAG, "onConfigurationChanged, state is changed to " + mLandscapeState + ", set memc state to " + memcState);
            updateMemcState(memcState, 100);
        }
    }
}
