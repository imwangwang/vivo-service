package com.android.server.display.color.displayenhance;

import android.content.Context;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.os.Handler;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.provider.Settings;
import com.android.internal.os.BackgroundThread;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.display.color.AppBlurControl;
import com.android.server.display.color.colormanager.VivoColorManagerService;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.ApplicationPackageObserver;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.List;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParserException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class MTKSdr2HdrDisplayEnhanceController extends DisplayEnhanceController implements DisplayEnhanceListener, PowerTemperatureListener {
    private static final String SDR2HDR_SOFTWARE_APPS_SWITCH_SETTING = "sdr2hdr_software_apps_switch_setting";
    private static final String SDR2HDR_SOFTWARE_MAIN_SWITCH_SETTING = "sdr2hdr_main_switch_setting";
    private static final String SDR2HDR_SOFTWARE_USER_SWITCH_SETTING = "sdr2hdr_software_user_switch_setting";
    private static final String SURFACE_FLINGER = "SurfaceFlinger";
    private static final int SURFACE_FLINGER_TRANSACTION_MTK_SDR2HDR = 31026;
    static final String TAG = "MTKSdr2HdrDisplayEnhanceController";
    private final HashMap<String, String> mActicityMap;
    private AppBlurControl mAppBlurControl;
    private ApplicationPackageObserver mAppObserver;
    private Context mContext;
    private DisplayEnhanceToast mDisplayEnhanceToast;
    private boolean mHDRactivated;
    private Handler mHandler;
    private final HashMap<String, String> mPackageMap;
    private long mTimeStartHdr;
    private VivoColorManagerService mVivoColorManager;
    private static boolean DBG = SystemProperties.getBoolean(LcmProperty.DISPLAY_ENHANCE_DEBUG, false);
    private static volatile MTKSdr2HdrDisplayEnhanceController mMTKSdr2HdrController = null;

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

    private MTKSdr2HdrDisplayEnhanceController(VivoColorManagerService colorManager, Context context) {
        super(context);
        this.mHDRactivated = false;
        this.mTimeStartHdr = 0L;
        this.mPackageMap = new HashMap<>();
        this.mActicityMap = new HashMap<>();
        this.mAppObserver = null;
        this.mVivoColorManager = null;
        this.mDisplayEnhanceToast = null;
        this.mAppBlurControl = null;
        this.mContext = context;
        this.mVivoColorManager = colorManager;
        this.mHandler = new Handler(BackgroundThread.get().getLooper());
        this.mAppObserver = ApplicationPackageObserver.getInstance(context);
        this.mDisplayEnhanceToast = DisplayEnhanceToast.getInstance(context);
        this.mHandler.post(new Runnable() { // from class: com.android.server.display.color.displayenhance.MTKSdr2HdrDisplayEnhanceController.1
            @Override // java.lang.Runnable
            public void run() throws Resources.NotFoundException {
                MTKSdr2HdrDisplayEnhanceController.this.parserAppInfo();
            }
        });
        VivoDisplayEnhanceManagerService.registerPowerTempListener(this);
        this.isUserMainSwitchOpen = getUserSwitchSetting() == 1;
        this.isMainSwitchOpen = getMainSwitchSetting() == 1;
        if (this.isMainSwitchOpen) {
            VivoDisplayEnhanceManagerService.registerDisplayEnhanceListener(this);
        }
        this.mAppBlurControl = AppBlurControl.getInstance(this.mContext);
    }

    public static MTKSdr2HdrDisplayEnhanceController getInstance(VivoColorManagerService colorManager, Context context) {
        if (mMTKSdr2HdrController == null) {
            synchronized (MTKSdr2HdrDisplayEnhanceController.class) {
                if (mMTKSdr2HdrController == null) {
                    mMTKSdr2HdrController = new MTKSdr2HdrDisplayEnhanceController(colorManager, context);
                }
            }
        }
        return mMTKSdr2HdrController;
    }

    private void putMainSwitchSetting(int value) {
        if (value == 1) {
            VSlog.d(TAG, "The main switch is ON");
            VivoDisplayEnhanceManagerService.registerDisplayEnhanceListener(this);
        } else {
            VSlog.d(TAG, "The main switch is OFF");
            VivoDisplayEnhanceManagerService.unregisterDisplayEnhanceListener(this);
        }
        Settings.System.putIntForUser(this.mContext.getContentResolver(), SDR2HDR_SOFTWARE_MAIN_SWITCH_SETTING, value, -2);
    }

    private int getMainSwitchSetting() {
        int value = Settings.System.getIntForUser(this.mContext.getContentResolver(), SDR2HDR_SOFTWARE_MAIN_SWITCH_SETTING, 0, -2);
        return value;
    }

    private void putAppSwitchSetting() {
        try {
            JSONObject object = new JSONObject(this.mAppSwitch);
            VSlog.d(TAG, "App display enhancement switch status:" + object.toString());
            Settings.System.putStringForUser(this.mContext.getContentResolver(), SDR2HDR_SOFTWARE_APPS_SWITCH_SETTING, object.toString(), -2);
        } catch (Exception e) {
            VSlog.e(TAG, "putAppSwitchSetting: json exception ");
        }
    }

    private String getAppSwitchSetting() {
        return Settings.System.getStringForUser(this.mContext.getContentResolver(), SDR2HDR_SOFTWARE_APPS_SWITCH_SETTING, -2);
    }

    private void putUserSwitchSetting(int value) {
        VSlog.d(TAG, "Display enhancement user switch setting status: " + value);
        Settings.System.putIntForUser(this.mContext.getContentResolver(), SDR2HDR_SOFTWARE_USER_SWITCH_SETTING, value, -2);
    }

    public int getUserSwitchSetting() {
        int value = Settings.System.getIntForUser(this.mContext.getContentResolver(), SDR2HDR_SOFTWARE_USER_SWITCH_SETTING, 0, -2);
        return value;
    }

    private boolean isInForeground(String activity) {
        if (this.mActicityMap.get(activity) == null) {
            return false;
        }
        return true;
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void onScreenStateChanged(int state) {
        if (DBG) {
            VSlog.d(TAG, "onScreenStateChanged  state:" + state);
        }
        if (state == VivoDisplayEnhanceManagerService.SCREEN_OFF && this.mHDRactivated) {
            stopHDRFeature();
        }
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void onForegroundPackageChanged(String name) {
        if (getPackageSettingState(name) == 1 && this.mDisplayEnhanceToast.getPackageToastStatus(name) == 0) {
            this.mDisplayEnhanceToast.showDisplayEnhanceActivatedToast();
            this.mDisplayEnhanceToast.setPackageToastStatus(name, 1);
        }
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void onForegroundActivityChanged(String name, int state) {
        String layer;
        if (state == 1) {
            String packageName = this.mPackageMap.get(name);
            if (this.mHDRactivated) {
                if (!isInForeground(name) || getPackageSettingState(packageName) != 1) {
                    stopHDRFeature();
                    return;
                }
                return;
            }
            if (isInForeground(name) && getPackageSettingState(packageName) == 1 && (layer = this.mActicityMap.get(name)) != null) {
                startHDRFeature(layer, packageName);
            }
        }
    }

    private void startHDRFeature(String layer, String name) {
        VSlog.d(TAG, "Enable display enhancement,startHDRFeature  layer: " + layer + " name: " + name);
        if (this.mDisplayEnhanceToast.getPackageToastStatus(name) == 0) {
            this.mDisplayEnhanceToast.showDisplayEnhanceActivatedToast();
            this.mDisplayEnhanceToast.setPackageToastStatus(name, 1);
        }
        int hint = 0;
        if (layer.contains(PivotConstant.PKG_QQ_LIVE)) {
            hint = 1;
        }
        this.mTimeStartHdr = System.currentTimeMillis();
        IBinder flinger = ServiceManager.getService("SurfaceFlinger");
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            data.writeInt(1);
            data.writeString(layer);
            data.writeInt(hint);
            try {
                try {
                    flinger.transact(SURFACE_FLINGER_TRANSACTION_MTK_SDR2HDR, data, null, 1);
                    this.mHDRactivated = true;
                } catch (RemoteException e) {
                    VSlog.e(TAG, "Failed to startHDRFeature");
                }
            } finally {
                data.recycle();
            }
        }
        if (this.mAppBlurControl != null) {
            this.mAppBlurControl.setBitValue(0, true);
        }
    }

    private void stopHDRFeature() {
        VSlog.d(TAG, "Disable display enhancement");
        long cost = System.currentTimeMillis() - this.mTimeStartHdr;
        if (cost > 0) {
            long last = SystemProperties.getLong(LcmProperty.SDR2HDR_ACCU_TIME, 0L);
            long total = last + cost;
            SystemProperties.set(LcmProperty.SDR2HDR_ACCU_TIME, Long.toString(total));
            if (DBG) {
                VSlog.d(TAG, "mtk sdr2hdr run duration: total=" + total + ", this=" + cost + ", last=" + last);
            }
        }
        IBinder flinger = ServiceManager.getService("SurfaceFlinger");
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            data.writeInt(0);
            try {
                try {
                    flinger.transact(SURFACE_FLINGER_TRANSACTION_MTK_SDR2HDR, data, null, 1);
                    this.mHDRactivated = false;
                } catch (RemoteException e) {
                    VSlog.e(TAG, "Failed to stopHDRFeature");
                }
            } finally {
                data.recycle();
            }
        }
        if (this.mAppBlurControl != null) {
            this.mAppBlurControl.setBitValue(0, false);
        }
    }

    private void checkMainSwitchState() {
        String layer;
        if (this.isMainSwitchOpen) {
            String packageName = this.mAppObserver.getForegroundAppPackageName();
            String activityName = this.mAppObserver.getForegroundActivityName();
            if (isInForeground(activityName) && getPackageSettingState(packageName) == 1 && (layer = this.mActicityMap.get(activityName)) != null) {
                startHDRFeature(layer, packageName);
                return;
            }
            return;
        }
        stopHDRFeature();
    }

    @Override // com.android.server.display.color.displayenhance.PowerTemperatureListener
    public boolean onTemperatureChanged(int temperature) {
        if (DBG) {
            VSlog.d(TAG, "onTemperatureChanged: " + temperature);
        }
        synchronized (this.mMainSwitchLock) {
            boolean needUpdate = super.checkTemperature(temperature);
            if (needUpdate) {
                putMainSwitchSetting(this.isMainSwitchOpen ? 1 : 0);
                checkMainSwitchState();
            }
        }
        return this.isHighTemp;
    }

    @Override // com.android.server.display.color.displayenhance.PowerTemperatureListener
    public boolean onPowerStateChanged(int state) {
        boolean needUpdate;
        if (DBG) {
            VSlog.d(TAG, "onPowerStateChanged: " + state);
        }
        synchronized (this.mMainSwitchLock) {
            needUpdate = super.checkLowPowerStatus(state);
            if (needUpdate) {
                putMainSwitchSetting(this.isMainSwitchOpen ? 1 : 0);
                checkMainSwitchState();
            }
        }
        return needUpdate;
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void dump(PrintWriter pw) {
        pw.println("Sdr2HdrMtk display enhance:");
        for (String pkg : this.mAppPackageList) {
            Integer state = this.mAppSwitch.get(pkg);
            int appSwitchState = state != null ? state.intValue() : 0;
            pw.println("    Package: " + pkg + " , state: " + appSwitchState);
        }
        for (String key : this.mActicityMap.keySet()) {
            String layer = this.mActicityMap.get(key);
            pw.println("  Activity:  " + key + ", Layer:" + layer);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void parserAppInfo() throws Resources.NotFoundException {
        Resources res = this.mContext.getResources();
        if (res == null) {
            return;
        }
        try {
            XmlResourceParser xmlParser = res.getXml(51576839);
            try {
                String pkg = null;
                String activity = null;
                if (DBG) {
                    VSlog.d(TAG, "paser PackageSdr2HdrMtk start");
                }
                for (int event = xmlParser.getEventType(); event != 1; event = xmlParser.next()) {
                    switch (event) {
                        case 2:
                            if ("package".equals(xmlParser.getName())) {
                                pkg = xmlParser.getAttributeValue(0);
                                if (DBG) {
                                    VSlog.d(TAG, "<<<== package : " + pkg + " ==>>>");
                                }
                                this.mAppPackageList.add(pkg);
                                this.mAppSwitch.put(pkg, 1);
                                break;
                            } else if (VivoFirewall.TYPE_ACTIVITY.equals(xmlParser.getName())) {
                                activity = xmlParser.getAttributeValue(0);
                                if (DBG) {
                                    VSlog.d(TAG, "<<<== activity : " + activity + " ==>>>");
                                }
                                this.mPackageMap.put(activity, pkg);
                                break;
                            } else if ("layer".equals(xmlParser.getName())) {
                                String layer = xmlParser.getAttributeValue(0);
                                if (DBG) {
                                    VSlog.d(TAG, "<<<== layer : " + layer + " ==>>>");
                                }
                                this.mActicityMap.put(activity, layer);
                                break;
                            } else {
                                break;
                            }
                    }
                }
                if (DBG) {
                    VSlog.d(TAG, "paser PackageSdr2HdrMtk end");
                }
                initAppSwitch();
                this.mDisplayEnhanceToast.initToastStatus(this.mAppSwitch);
            } catch (XmlPullParserException e) {
                VivoLcmUtils.printStackTrace(e);
            }
        } catch (Resources.NotFoundException e2) {
            VivoLcmUtils.printStackTrace(e2);
        } catch (IOException e3) {
            VivoLcmUtils.printStackTrace(e3);
        }
    }

    private void initAppSwitch() {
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
            checkMainSwitchState();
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
