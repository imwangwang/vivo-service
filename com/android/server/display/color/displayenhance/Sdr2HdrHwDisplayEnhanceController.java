package com.android.server.display.color.displayenhance;

import android.content.Context;
import android.os.FtBuild;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.provider.Settings;
import android.util.FtFeature;
import com.android.server.FgThread;
import com.android.server.display.color.colormanager.VivoColorManagerService;
import com.android.server.display.color.colormanager.VivoColorModeController;
import com.android.server.display.color.displayenhance.MemcHdrWhiteList;
import com.android.server.display.common.utils.ApplicationPackageObserver;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.List;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class Sdr2HdrHwDisplayEnhanceController extends DisplayEnhanceController implements DisplayEnhanceListener, PowerTemperatureListener {
    private static final String APPS_SDR2HDR_HARDWARE_TOAST_STATUS = "apps_sdr2hdr_hardware_toast_status";
    private static final int MSG_INIT_APP_LIST = 0;
    private static final int MSG_UPDATE_APP_LIST = 1;
    private static final String SDR2HDR_HARDWARE_APPS_SWITCH_SETTING = "sdr2hdr_hardware_apps_switch_setting";
    private static final String SDR2HDR_HARDWARE_MAIN_SWITCH_SETTING = "sdr2hdr_main_switch_setting";
    private static final String SDR2HDR_HARDWARE_USER_SWITCH_SETTING = "sdr2hdr_hardware_user_switch_setting";
    private static final String SURFACE_FLINGER = "SurfaceFlinger";
    private static final int SURFACE_FLINGER_SET_3DLUT = 31025;
    static final String TAG = "Sdr2HdrHwDisplayEnhanceController";
    private static final int VIVO_COLOR_LUT_NATIVE = 1024;
    private static final int VIVO_COLOR_LUT_SRGB = 2;
    private static final int VIVO_COLOR_LUT_STD_P3 = 3;
    private ApplicationPackageObserver mAppObserver;
    private Context mContext;
    private DisplayEnhanceIrisConfig mDisplayEnhanceConfig;
    private DisplayEnhanceToast mDisplayEnhanceToast;
    private Handler mHandler;
    private MemcHdrWhiteList mMemcHdrWhiteList;
    private VivoColorManagerService mVivoColorManager;
    private VivoColorModeController mVivoColorModeController;
    private static volatile Sdr2HdrHwDisplayEnhanceController mSdr2HdrHwController = null;
    private static int STATE_ON = 1;
    private static final boolean mUseIrisVideoModeHardware = true ^ "software".equals(FtFeature.getFeatureAttribute("vivo.hardware.video.sdr2hdr", "mode", "hardware"));
    private static boolean mRestoreColorMode = false;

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

    private Sdr2HdrHwDisplayEnhanceController(VivoColorManagerService colorManager, Context context) {
        super(context);
        this.mAppObserver = null;
        this.mDisplayEnhanceConfig = null;
        this.mDisplayEnhanceToast = null;
        this.mMemcHdrWhiteList = null;
        this.mVivoColorModeController = null;
        this.mVivoColorManager = null;
        this.mContext = context;
        this.mVivoColorManager = colorManager;
        this.mHandler = new Sdr2HdrHwHandler(FgThread.get().getLooper());
        this.mAppObserver = ApplicationPackageObserver.getInstance(context);
        this.mDisplayEnhanceConfig = DisplayEnhanceIrisConfig.getInstance(context);
        this.mDisplayEnhanceToast = DisplayEnhanceToast.getInstance(context);
        this.mMemcHdrWhiteList = MemcHdrWhiteList.getInstance(context);
        this.mVivoColorModeController = this.mVivoColorManager.getColorModeControllerInstance();
        this.mMemcHdrWhiteList.setWhiteListUpdataeListener(new MemcHdrWhiteList.WhiteListUpdataeListener() { // from class: com.android.server.display.color.displayenhance.Sdr2HdrHwDisplayEnhanceController.1
            @Override // com.android.server.display.color.displayenhance.MemcHdrWhiteList.WhiteListUpdataeListener
            public void updateWhiteList(HashMap<String, HashMap<String, String>> hashMap) {
                Message msg = Sdr2HdrHwDisplayEnhanceController.this.mHandler.obtainMessage();
                msg.what = 1;
                msg.obj = hashMap;
                Sdr2HdrHwDisplayEnhanceController.this.mHandler.sendMessage(msg);
            }
        });
        this.mHandler.sendEmptyMessage(0);
        VivoDisplayEnhanceManagerService.registerPowerTempListener(this);
        this.isUserMainSwitchOpen = getUserSwitchSetting() == 1;
        this.isMainSwitchOpen = getMainSwitchSetting() == 1;
        if (this.isMainSwitchOpen) {
            VivoDisplayEnhanceManagerService.registerDisplayEnhanceListener(this);
        }
        VSlog.d(TAG, "Use video hardware mode: " + mUseIrisVideoModeHardware);
    }

    public static Sdr2HdrHwDisplayEnhanceController getInstance(VivoColorManagerService colorManager, Context context) {
        if (mSdr2HdrHwController == null) {
            synchronized (Sdr2HdrHwDisplayEnhanceController.class) {
                if (mSdr2HdrHwController == null) {
                    mSdr2HdrHwController = new Sdr2HdrHwDisplayEnhanceController(colorManager, context);
                }
            }
        }
        return mSdr2HdrHwController;
    }

    private final class Sdr2HdrHwHandler extends Handler {
        public Sdr2HdrHwHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            HashMap packageMap = null;
            switch (msg.what) {
                case 0:
                    packageMap = Sdr2HdrHwDisplayEnhanceController.this.mMemcHdrWhiteList.parserAppInfo();
                    break;
                case 1:
                    break;
                default:
                    return;
            }
            if (msg.obj != null) {
                packageMap = (HashMap) msg.obj;
            }
            if (packageMap != null) {
                Sdr2HdrHwDisplayEnhanceController.this.initAppSwitch((HashMap<String, HashMap<String, String>>) packageMap);
                Sdr2HdrHwDisplayEnhanceController.this.mDisplayEnhanceToast.initToastStatus(packageMap);
            }
        }
    }

    private void putMainSwitchSetting(int value) {
        if (value == 1) {
            VSlog.d(TAG, "The main switch is ON");
            VivoDisplayEnhanceManagerService.registerDisplayEnhanceListener(this);
        } else {
            VSlog.d(TAG, "The main switch is OFF");
            VivoDisplayEnhanceManagerService.unregisterDisplayEnhanceListener(this);
        }
        Settings.System.putIntForUser(this.mContext.getContentResolver(), SDR2HDR_HARDWARE_MAIN_SWITCH_SETTING, value, -2);
    }

    private int getMainSwitchSetting() {
        int value = Settings.System.getIntForUser(this.mContext.getContentResolver(), SDR2HDR_HARDWARE_MAIN_SWITCH_SETTING, 0, -2);
        return value;
    }

    private void putUserSwitchSetting(int value) {
        VSlog.d(TAG, "Display enhancement user switch setting status: " + value);
        Settings.System.putIntForUser(this.mContext.getContentResolver(), SDR2HDR_HARDWARE_USER_SWITCH_SETTING, value, -2);
    }

    public int getUserSwitchSetting() {
        int value = Settings.System.getIntForUser(this.mContext.getContentResolver(), SDR2HDR_HARDWARE_USER_SWITCH_SETTING, 0, -2);
        return value;
    }

    private void putAppSwitchSetting() {
        try {
            synchronized (this.mAppSwitchLock) {
                JSONObject object = new JSONObject(this.mAppSwitch);
                VSlog.d(TAG, "App display enhancement switch status:" + object.toString());
                Settings.System.putStringForUser(this.mContext.getContentResolver(), SDR2HDR_HARDWARE_APPS_SWITCH_SETTING, object.toString(), -2);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "putAppSwitchSetting: json exception ");
        }
    }

    private String getAppSwitchSetting() {
        return Settings.System.getStringForUser(this.mContext.getContentResolver(), SDR2HDR_HARDWARE_APPS_SWITCH_SETTING, -2);
    }

    private int getSdr2hdrModeVideo() {
        return mUseIrisVideoModeHardware ? 2 : 4;
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void onScreenStateChanged(int state) {
        String packageName = this.mAppObserver.getForegroundAppPackageName();
        if (getPackageSettingState(packageName) == 1) {
            if (state == VivoDisplayEnhanceManagerService.USER_PRESENT) {
                this.mDisplayEnhanceConfig.setIrisStateMachine(2, getSdr2hdrModeVideo());
                VSlog.d(TAG, "Screen unlock,enable display enhancement");
            } else if (state == VivoDisplayEnhanceManagerService.SCREEN_OFF) {
                this.mDisplayEnhanceConfig.setIrisStateMachine(2, 0);
                reset3DLutForExitVideoHdr();
                VSlog.d(TAG, "Screen lock,disable display enhancement");
            }
        }
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void onForegroundPackageChanged(String name) {
        if (getPackageSettingState(name) == 1) {
            mRestoreColorMode = true;
            this.mDisplayEnhanceConfig.setIrisStateMachine(2, getSdr2hdrModeVideo());
            VSlog.d(TAG, "Enable display enhancement");
            if (this.mDisplayEnhanceToast.getPackageToastStatus(name) == 0) {
                this.mDisplayEnhanceToast.showDisplayEnhanceActivatedToast();
                this.mDisplayEnhanceToast.setPackageToastStatus(name, 1);
                return;
            }
            return;
        }
        if (mRestoreColorMode) {
            mRestoreColorMode = false;
            this.mDisplayEnhanceConfig.setIrisStateMachine(2, 0);
            reset3DLutForExitVideoHdr();
            VSlog.d(TAG, "Disable display enhancement");
        }
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void onForegroundActivityChanged(String name, int state) {
    }

    @Override // com.android.server.display.color.displayenhance.PowerTemperatureListener
    public boolean onTemperatureChanged(int temperature) {
        synchronized (this.mMainSwitchLock) {
            boolean needUpdate = super.checkTemperature(temperature);
            if (needUpdate) {
                boolean hdrEnable = true;
                putMainSwitchSetting(this.isMainSwitchOpen ? 1 : 0);
                String packageName = this.mAppObserver.getForegroundAppPackageName();
                if (getPackageSettingState(packageName) == 1) {
                    if (this.mDisplayEnhanceConfig.getSdr2HdrMode() == 0) {
                        hdrEnable = false;
                    }
                    if (!this.isMainSwitchOpen && hdrEnable) {
                        this.mDisplayEnhanceConfig.setIrisStateMachine(2, 0);
                        reset3DLutForExitVideoHdr();
                    } else if (this.isMainSwitchOpen && !hdrEnable) {
                        this.mDisplayEnhanceConfig.setIrisStateMachine(2, getSdr2hdrModeVideo());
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
                if (!this.isMainSwitchOpen) {
                    reset3DLutForExitVideoHdr();
                }
            }
        }
        return needUpdate;
    }

    private void reset3DLutForExitVideoHdr() {
        if (!FtBuild.isMTKPlatform()) {
            return;
        }
        int lut = 3;
        switch (this.mVivoColorModeController.getUserColorModeSetting()) {
            case 0:
                lut = 3;
                break;
            case 1:
                lut = 2;
                break;
            case 2:
                lut = 1024;
                break;
        }
        IBinder flinger = ServiceManager.getService("SurfaceFlinger");
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            data.writeInt(lut);
            try {
                try {
                    flinger.transact(SURFACE_FLINGER_SET_3DLUT, data, null, 0);
                } catch (RemoteException e) {
                    VSlog.e(TAG, "Failed to reset3DLutForExitVideoHdr");
                }
            } finally {
                data.recycle();
            }
        }
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void dump(PrintWriter pw) {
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
            String packageName = this.mAppObserver.getForegroundAppPackageName();
            if (getPackageSettingState(packageName) == 1) {
                if (state == STATE_ON) {
                    this.mDisplayEnhanceConfig.setIrisStateMachine(2, getSdr2hdrModeVideo());
                    VSlog.d(TAG, "setDisplayEnhanceState, enable display enhancement");
                } else {
                    this.mDisplayEnhanceConfig.setIrisStateMachine(2, 0);
                    reset3DLutForExitVideoHdr();
                    VSlog.d(TAG, "setDisplayEnhanceState, disable display enhancement");
                }
            }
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
}
