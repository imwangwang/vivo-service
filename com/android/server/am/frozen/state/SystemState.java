package com.android.server.am.frozen.state;

import android.app.ActivityManager;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.PackageManagerInternal;
import android.database.ContentObserver;
import android.hardware.display.DisplayManager;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.NetworkRequest;
import android.net.VpnService;
import android.os.BatteryManagerInternal;
import android.os.Binder;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.PowerManager;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArraySet;
import android.util.Pair;
import android.view.Display;
import com.android.server.LocalServices;
import com.android.server.am.FreezeStateHelperImpl;
import com.android.server.am.frozen.FrozenConfig;
import com.android.server.am.frozen.policy.FrozenQuicker;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.policy.DeviceStateProviderImpl;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.cgrp.CgrpController;
import com.vivo.services.rms.proxy.VivoBinderProxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vgc.AbsVivoVgcManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class SystemState {
    private static final String ACTION_BBKLOG_CHANGED = "android.vivo.bbklog.action.CHANGED";
    private static final String ACTION_CBS_UPDATE_RES = "vivo.intent.action.CBS_UPDATE_RES";
    private static final String FACE_UNLOCK_OPEN = "face_unlock_keyguard_enabled";
    private static final String FINGER_UNLOCK_OPEN = "finger_unlock_open";
    private static final String KEY_ADBD = "init.svc.adbd";
    private static final String KEY_VUSBD = "init.svc.vusbd";
    private static final String PEM_IN_SLEEP_MODE = "pem_in_sleepmode";
    private static final String PEM_SLEEP_MODE_SWITCH = "power_sleep_mode_enabled";
    public static final String POWER_SAVE_STATE_TYPE = "sup_power_save_type";
    private static final long SCREEN_OFF_FREEZE_ALL_DELAYED_TIME = 20000;
    private static final String SCREEN_OFF_FROZEN_ENABLE = "screen_off_frozen_enable";
    private static final String STATE_RUNNING = "running";
    private static final String TAG = "quickSystemState";
    private static final int UP_TIME_PERCENT_THRESHOLD = 90;
    public static String mSystemLocales;
    private boolean bInit;
    private BatteryManagerInternal mBatteryManagerInternal;
    private long mBootTime;
    private ConnectivityManager mConnectivityManager;
    private Context mContext;
    private String mCurrentInputMethod;
    private String mCurrentVpnPackage;
    private PendingIntent mFreezeAllIntent;
    private QoSInjectorImpl mQoSInjector;
    public static boolean DEBUG = SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    public static boolean isQuickFrozenPause = false;
    public static boolean screenOffFrozenEnable = true;
    public static final boolean IS_OVERSEAS = "yes".equals(SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL));
    public static int mCtsModeCount = 0;
    public static boolean mUsbConnected = false;
    public static boolean mHeadSetPlug = false;
    public static boolean mFingerUnlockOpen = false;
    public static boolean mFaceUnlockOpen = false;
    public static boolean mSceneFreezerSupport = true;
    public static boolean mFreezeSystemSupport = true;
    public static boolean bSupperPowerState = false;
    public static volatile boolean sScreenOn = true;
    private boolean mInSleepMode = false;
    private boolean mSleepModeSwitchOn = false;
    private NotificationManager mNotificationManager = null;
    private PackageManager mPackageManager = null;
    private PowerManager.WakeLock mWakeLock = null;
    private DisplayManager mDisplayManager = null;
    private Display mDefaultDisplay = null;
    private Display mFlipDisplay = null;
    private int mScreenState = 2;
    private Map<Integer, String> mWaitingFrozenForegroundApp = null;
    private boolean mNetWorkAllowFreeze = false;
    private PowerManager mPowerManager = null;
    private final Set<String> mWallpapers = new ArraySet(4);
    private boolean mBootPhasePass = false;
    private int mCurrentUser = 0;
    private final FrozenNetworkStateCallback mNetworkStateCallback = new FrozenNetworkStateCallback();
    private AbsVivoVgcManager vivoVgcManager = null;
    private boolean mEnableAospFreezerState = true;
    public final SystemStateHandler mSystemStateHandler = new SystemStateHandler(FrozenQuicker.getLooper());

    public static SystemState getInstance() {
        return Instance.INSTANCE;
    }

    public void onUserSwitch(int userIdentifier) {
        this.mCurrentUser = userIdentifier;
        ContentResolver cr = this.mContext.getContentResolver();
        loadDefaultIME(cr);
        this.mInSleepMode = Settings.System.getIntForUser(cr, "pem_in_sleepmode", 0, this.mCurrentUser) == 1;
        this.mSleepModeSwitchOn = Settings.System.getIntForUser(cr, PEM_SLEEP_MODE_SWITCH, 0, this.mCurrentUser) == 1;
        VSlog.e("SleepModeTest", "onUserSwitch mSleepModeSwitchOn: " + this.mSleepModeSwitchOn + " mInSleepMode:" + this.mInSleepMode);
    }

    private static class Instance {
        private static final SystemState INSTANCE = new SystemState();

        private Instance() {
        }
    }

    public void initialize(Context context) {
        this.mContext = context;
    }

    public void systemReady() {
        boolean z;
        boolean z2 = false;
        this.mBootPhasePass = false;
        this.mBootTime = SystemClock.elapsedRealtime();
        SystemProperties.set("persist.vivo.support.freeze_fgapp", String.valueOf(true));
        SystemProperties.set("persist.vivo.support.cgroup_freeze", String.valueOf(true));
        if (VivoFrameworkFactory.getFrameworkFactoryImpl() != null) {
            this.vivoVgcManager = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoVgcManager();
        }
        initListener();
        this.mConnectivityManager = (ConnectivityManager) this.mContext.getSystemService("connectivity");
        NetworkRequest.Builder request = new NetworkRequest.Builder().removeCapability(15).addCapability(12).addTransportType(0).addTransportType(1).addTransportType(4).setUids(null);
        if (!IS_OVERSEAS) {
            request.addTransportType(11);
        }
        this.mConnectivityManager.registerNetworkCallback(request.build(), this.mNetworkStateCallback, this.mSystemStateHandler);
        ContentResolver cr = this.mContext.getContentResolver();
        if (Settings.System.getIntForUser(cr, "pem_in_sleepmode", 0, this.mCurrentUser) != 1) {
            z = false;
        } else {
            z = true;
        }
        this.mInSleepMode = z;
        if (Settings.System.getIntForUser(cr, PEM_SLEEP_MODE_SWITCH, 0, this.mCurrentUser) == 1) {
            z2 = true;
        }
        this.mSleepModeSwitchOn = z2;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initListener() {
        if (this.mContext == null) {
            this.mSystemStateHandler.sendEmptyMessageDelayed(1, 10000L);
            return;
        }
        this.bInit = true;
        registerReceiver();
        registerContentObserver();
        registerDisplayListener();
        updateCtsSettings(this.mContext.getContentResolver());
        loadDefaultIME(this.mContext.getContentResolver());
        setVgcFrozenExemptList();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadDefaultIME(ContentResolver cr) {
        String inputMethodId = Settings.Secure.getStringForUser(cr, "default_input_method", this.mCurrentUser);
        if (!TextUtils.isEmpty(inputMethodId)) {
            try {
                ComponentName cn = ComponentName.unflattenFromString(inputMethodId);
                String newDefaultIME = cn.getPackageName();
                if (!TextUtils.equals(newDefaultIME, this.mCurrentInputMethod)) {
                    VivoBinderProxy.getInstance().updateInputMethod(newDefaultIME);
                    FrozenConfig.getInstance().updateInputMethod(this.mCurrentInputMethod, newDefaultIME);
                    CgrpController.getInstance().setCurrentInputMethod(newDefaultIME);
                    this.mCurrentInputMethod = newDefaultIME;
                }
                if (DEBUG) {
                    VSlog.d(TAG, "Found new input method " + this.mCurrentInputMethod + ", CurrentUser " + this.mCurrentUser);
                }
            } catch (Exception e) {
                VSlog.e(TAG, "Unable to resolve current input method " + inputMethodId);
            }
        }
    }

    private void registerReceiver() {
        try {
            IntentFilter intentFilter = new IntentFilter();
            intentFilter.addAction("android.vivo.bbklog.action.CHANGED");
            intentFilter.addAction("android.hardware.usb.action.USB_STATE");
            intentFilter.addAction("android.intent.action.HEADSET_PLUG");
            intentFilter.addAction(ACTION_CBS_UPDATE_RES);
            this.mContext.registerReceiver(new SystemStateReceiver(), intentFilter, null, this.mSystemStateHandler, 2);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private final class FrozenNetworkStateCallback extends ConnectivityManager.NetworkCallback {
        private final Set<Integer> mAvailableInternet;
        private int mVpnNetworkId;
        private Pair<Integer, String> mVpnPackage;
        private int mWifiNetId;

        private FrozenNetworkStateCallback() {
            this.mAvailableInternet = new ArraySet(4);
            this.mWifiNetId = -1;
            this.mVpnPackage = null;
        }

        public void onAvailable(Network network, NetworkCapabilities networkCapabilities, LinkProperties linkProperties, boolean blocked) {
            if (networkCapabilities.hasTransport(4)) {
                String vpnPackage = resolveVPNPackage(network);
                if (!TextUtils.isEmpty(vpnPackage)) {
                    if (this.mVpnPackage != null && ((String) this.mVpnPackage.second).equals(vpnPackage)) {
                        WorkingStateManager.getInstance().setState(8388608, 1, ((Integer) this.mVpnPackage.first).intValue(), (String) this.mVpnPackage.second);
                        return;
                    }
                    int vpnUid = resolveVPNUid(networkCapabilities, vpnPackage);
                    if (vpnUid != -1) {
                        this.mVpnPackage = new Pair<>(Integer.valueOf(vpnUid), vpnPackage);
                        WorkingStateManager.getInstance().setVPNState(vpnPackage, vpnUid, true, false);
                        if (SystemState.DEBUG) {
                            VSlog.d(SystemState.TAG, "New VPN connection from app: " + this.mVpnPackage);
                        }
                        SystemState.this.mCurrentVpnPackage = vpnPackage;
                        this.mVpnNetworkId = network.getNetId();
                        return;
                    }
                    return;
                }
                return;
            }
            if ((networkCapabilities.hasTransport(1) || networkCapabilities.hasTransport(0) || networkCapabilities.hasTransport(11)) && networkCapabilities.hasCapability(12)) {
                if (this.mAvailableInternet.isEmpty()) {
                    if (SystemState.DEBUG) {
                        VSlog.d(SystemState.TAG, "Network available now.");
                    }
                    SystemState.this.updateAllowNetWorkFreezeStatus(false, false);
                }
                this.mAvailableInternet.add(Integer.valueOf(network.getNetId()));
                if (networkCapabilities.hasTransport(1)) {
                    this.mWifiNetId = network.getNetId();
                }
            }
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onLost(Network network) {
            if (this.mVpnPackage != null && this.mVpnNetworkId == network.getNetId()) {
                if (SystemState.DEBUG) {
                    VSlog.d(SystemState.TAG, "VPN disconnected from app: " + this.mVpnPackage);
                }
                WorkingStateManager.getInstance().setVPNState((String) this.mVpnPackage.second, ((Integer) this.mVpnPackage.first).intValue(), false, false);
                this.mVpnPackage = null;
                this.mVpnNetworkId = -1;
                SystemState.this.mCurrentVpnPackage = null;
            }
            if (this.mAvailableInternet.remove(Integer.valueOf(network.getNetId())) && this.mAvailableInternet.isEmpty()) {
                if (SystemState.DEBUG) {
                    VSlog.d(SystemState.TAG, "Network disconnected, is WiFi lost: " + (network.getNetId() == this.mWifiNetId));
                }
                SystemState.this.updateAllowNetWorkFreezeStatus(true, network.getNetId() == this.mWifiNetId);
            }
        }

        private int resolveVPNUid(NetworkCapabilities networkCapabilities, String vpnPackage) {
            int[] adminsUid = networkCapabilities.getAdministratorUids();
            if (adminsUid.length == 1) {
                int vpnUid = adminsUid[0];
                return vpnUid;
            }
            PackageManagerInternal pmi = (PackageManagerInternal) LocalServices.getService(PackageManagerInternal.class);
            int uid = pmi.getPackageUid(vpnPackage, 131328L, SystemState.this.mCurrentUser);
            if (uid == -1) {
                return -1;
            }
            return uid;
        }

        private String resolveVPNPackage(Network network) {
            int index;
            String vpnPackage = null;
            NetworkInfo info = SystemState.this.mConnectivityManager.getNetworkInfo(network);
            String networkExtraInfo = info.getExtraInfo();
            if (!TextUtils.isEmpty(networkExtraInfo) && (index = networkExtraInfo.indexOf(VivoWmsFoldUiUtil.COLON_SEPARATOR) + 1) < networkExtraInfo.length()) {
                vpnPackage = networkExtraInfo.substring(index);
            }
            if (TextUtils.isEmpty(vpnPackage)) {
                return VpnService.getVpnPackageName();
            }
            return vpnPackage;
        }
    }

    private final class SystemStateReceiver extends BroadcastReceiver {
        private SystemStateReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent == null) {
                return;
            }
            String action = intent.getAction();
            VSlog.i(SystemState.TAG, "onReceive: action = " + action);
            if ("android.vivo.bbklog.action.CHANGED".equals(action)) {
                SystemState.DEBUG = "on".equals(intent.getStringExtra("adblog_status"));
                return;
            }
            if ("android.hardware.usb.action.USB_STATE".equals(action)) {
                SystemState.this.handleUsbStateChanged(intent);
            } else if ("android.intent.action.HEADSET_PLUG".equals(action)) {
                SystemState.this.handleHeadSetPlug(intent);
            } else if (SystemState.ACTION_CBS_UPDATE_RES.equals(action)) {
                SystemState.this.setVgcFrozenExemptList();
            }
        }
    }

    public boolean isVpnPackage(String pkgName) {
        return pkgName != null && pkgName.equals(this.mCurrentVpnPackage);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleUsbStateChanged(Intent intent) {
        boolean connected = intent.getBooleanExtra("connected", false);
        if (mUsbConnected != connected) {
            mUsbConnected = connected;
            VSlog.i(TAG, "usb state changed: connected = " + connected);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleHeadSetPlug(Intent intent) {
        boolean headSetPlug = intent.getIntExtra("state", 0) > 0;
        if (mHeadSetPlug != headSetPlug) {
            mHeadSetPlug = headSetPlug;
            VSlog.i(TAG, "headSetPlug state changed: mHeadSetPlug = " + mHeadSetPlug);
        }
    }

    private void registerContentObserver() {
        try {
            screenOffFrozenEnable = getScreenOffFrozenEnable();
            ContentResolver cr = this.mContext.getContentResolver();
            cr.registerContentObserver(Settings.Global.getUriFor(SCREEN_OFF_FROZEN_ENABLE), false, new ScreenObserver(this.mSystemStateHandler));
            SettingsObserver so = new SettingsObserver(this.mSystemStateHandler);
            cr.registerContentObserver(Settings.System.getUriFor("finger_unlock_open"), false, so);
            cr.registerContentObserver(Settings.Secure.getUriFor("face_unlock_keyguard_enabled"), false, so);
            cr.registerContentObserver(Settings.System.getUriFor("system_locales"), false, so);
            cr.registerContentObserver(Settings.Secure.getUriFor("default_input_method"), false, so, -1);
            cr.registerContentObserver(Settings.System.getUriFor("pem_in_sleepmode"), false, so, -1);
            cr.registerContentObserver(Settings.System.getUriFor(PEM_SLEEP_MODE_SWITCH), false, so, -1);
            cr.registerContentObserver(Settings.Secure.getUriFor(POWER_SAVE_STATE_TYPE), false, new SupperPowerStateObserver(this.mSystemStateHandler));
        } catch (Exception e) {
            VSlog.e(TAG, "Failed to register observer", e);
        }
    }

    private final class ScreenObserver extends ContentObserver {
        public ScreenObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            boolean enable = SystemState.this.getScreenOffFrozenEnable();
            VSlog.i(SystemState.TAG, "onChange, enable = " + enable + ", mScreenOffFrozenEnable = " + SystemState.screenOffFrozenEnable);
            if (enable != SystemState.screenOffFrozenEnable) {
                SystemState.screenOffFrozenEnable = enable;
                if (enable) {
                    return;
                }
                if (SystemState.this.mScreenState == 1 || Display.isDozeState(SystemState.this.mScreenState)) {
                    FrozenQuicker.getInstance().handleScreenOffFrozenDisable();
                }
            }
        }
    }

    private final class SettingsObserver extends ContentObserver {
        public SettingsObserver(Handler handler) {
            super(handler);
        }

        /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
        /* JADX WARN: Removed duplicated region for block: B:27:0x0062  */
        @Override // android.database.ContentObserver
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public void onChange(boolean r12, android.net.Uri r13) {
            /*
                Method dump skipped, instructions count: 444
                To view this dump change 'Code comments level' option to 'DEBUG'
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.frozen.state.SystemState.SettingsObserver.onChange(boolean, android.net.Uri):void");
        }
    }

    private final class SupperPowerStateObserver extends ContentObserver {
        public SupperPowerStateObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            ContentResolver cr = SystemState.this.mContext.getContentResolver();
            SystemState.bSupperPowerState = Settings.Secure.getInt(cr, SystemState.POWER_SAVE_STATE_TYPE, 0) == 1;
            VSlog.i(SystemState.TAG, "SupperPowerStateObserver " + SystemState.bSupperPowerState);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateCtsSettings(ContentResolver cr) {
        if (this.mContext == null) {
            return;
        }
        try {
            mFingerUnlockOpen = Settings.System.getInt(cr, "finger_unlock_open", 0) == 1;
            mFaceUnlockOpen = Settings.Secure.getInt(cr, "face_unlock_keyguard_enabled", 0) == 1;
            mSystemLocales = Settings.System.getString(cr, "system_locales");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public boolean skipPackageForCts(String pkgName) {
        if (mFingerUnlockOpen || mFaceUnlockOpen || TextUtils.isEmpty(pkgName)) {
            return false;
        }
        if (mUsbConnected && !mHeadSetPlug && isEnglish() && !IS_OVERSEAS) {
            VSlog.i(TAG, "skipPackageForCts1: pkgName=" + pkgName);
            return true;
        }
        if ((!isVUSBDRunning() && !isADBDRunning()) || !maybeCtsPackage(pkgName) || !FrozenConfig.getInstance().isCtsPackage(pkgName)) {
            return false;
        }
        VSlog.i(TAG, "skipPackageForCts2: pkgName=" + pkgName);
        return true;
    }

    public boolean maybeInCtsMode() {
        return (mFingerUnlockOpen || mFaceUnlockOpen || !mUsbConnected || mHeadSetPlug || (!IS_OVERSEAS && !isEnglish())) ? false : true;
    }

    private boolean isEnglish() {
        return "en-US".equals(mSystemLocales);
    }

    public boolean isVUSBDRunning() {
        return STATE_RUNNING.equals(SystemProperties.get(KEY_VUSBD));
    }

    public boolean isADBDRunning() {
        return STATE_RUNNING.equals(SystemProperties.get(KEY_ADBD));
    }

    private boolean maybeCtsPackage(String pkgName) {
        if (TextUtils.isEmpty(pkgName)) {
            return false;
        }
        return FreezeStateHelperImpl.getInstance().isCtsPackage(pkgName);
    }

    public boolean inNormalMode() {
        VSlog.d(TAG, "Sleep mode switch: " + this.mSleepModeSwitchOn + ", in sleep mode: " + this.mInSleepMode);
        return (this.mSleepModeSwitchOn && this.mInSleepMode) ? false : true;
    }

    public boolean isCameraScene() {
        if (this.mQoSInjector == null) {
            this.mQoSInjector = QoSInjectorImpl.getInstance();
        }
        return this.mQoSInjector.inSystemCameraScene();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateAllowNetWorkFreezeStatus(boolean z, boolean z2) {
        this.mNetWorkAllowFreeze = z;
        FrozenQuicker.getInstance().handleNetWorkStateChange(this.mNetWorkAllowFreeze, z2 ? 1 : 0);
    }

    public boolean isNetWorkDisConnect() {
        return this.mNetWorkAllowFreeze;
    }

    public boolean canFreezeWhileOffline(String pkgName) {
        return this.mNetWorkAllowFreeze && FrozenConfig.getInstance().isInConfigList(FrozenConfig.PACKAGE_LIST_TYPE_FROZEN_OFFLINE, pkgName);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean getScreenOffFrozenEnable() {
        return this.mContext == null || Settings.Global.getInt(this.mContext.getContentResolver(), SCREEN_OFF_FROZEN_ENABLE, 1) > 0;
    }

    private void registerDisplayListener() {
        try {
            if (this.mDisplayManager == null) {
                this.mDisplayManager = (DisplayManager) this.mContext.getSystemService(DisplayManager.class);
            }
            this.mDisplayManager.registerDisplayListener(new DisplayListenerImpl(), this.mSystemStateHandler);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private final class DisplayListenerImpl implements DisplayManager.DisplayListener {
        private DisplayListenerImpl() {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayAdded(int displayId) {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayRemoved(int displayId) {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayChanged(int displayId) {
            int newState;
            int newState2;
            if (SystemState.DEBUG) {
                VSlog.i(SystemState.TAG, "onDisplayChanged, displayId = " + displayId);
            }
            if (displayId == 0) {
                if (SystemState.this.mDefaultDisplay == null) {
                    SystemState.this.mDefaultDisplay = SystemState.this.mDisplayManager.getDisplay(displayId);
                }
                if (SystemState.this.mDefaultDisplay != null && SystemState.this.mScreenState != (newState2 = SystemState.this.mDefaultDisplay.getState())) {
                    int oldState = SystemState.this.mScreenState;
                    SystemState.this.mScreenState = newState2;
                    SystemState.this.noteScreenState(newState2, oldState);
                    return;
                }
                return;
            }
            if (displayId == 1 && DeviceStateProviderImpl.mIsFlipPhone) {
                if (SystemState.this.mFlipDisplay == null) {
                    SystemState.this.mFlipDisplay = SystemState.this.mDisplayManager.getDisplay(displayId);
                }
                if (SystemState.this.mFlipDisplay != null && SystemState.this.mScreenState != (newState = SystemState.this.mFlipDisplay.getState())) {
                    int oldState2 = SystemState.this.mScreenState;
                    SystemState.this.mScreenState = newState;
                    SystemState.this.noteScreenState(newState, oldState2);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void noteScreenState(int newState, int oldState) {
        if (!FrozenConfig.isFeatureSupport || !screenOffFrozenEnable) {
            return;
        }
        if (DEBUG) {
            VSlog.d(TAG, "noteScreenState : newState " + Display.stateToString(newState) + ", oldState = " + Display.stateToString(oldState));
        }
        if (oldState == 2 && newState == 1) {
            FrozenQuicker.getInstance().handleScreenStateChange(false);
            sScreenOn = false;
        } else if (newState == 2) {
            FrozenQuicker.getInstance().handleScreenStateChange(true);
            sScreenOn = true;
        }
    }

    public int getScreenState() {
        return this.mScreenState;
    }

    public boolean isInteractive() {
        ensurePowerManagerNonNull();
        return this.mPowerManager != null && this.mPowerManager.isInteractive();
    }

    public void ensurePowerManagerNonNull() {
        if (this.mPowerManager == null && this.mContext != null) {
            this.mPowerManager = (PowerManager) this.mContext.getSystemService(PowerManager.class);
        }
    }

    public void acquireWakeLock(long time) {
        ensurePowerManagerNonNull();
        if (this.mPowerManager != null && this.mWakeLock == null) {
            this.mWakeLock = this.mPowerManager.newWakeLock(1, TAG);
        }
        if (this.mWakeLock != null && !this.mWakeLock.isHeld()) {
            this.mWakeLock.acquire(time);
        }
    }

    private void releaseWakeLock() {
        if (this.mWakeLock != null && this.mWakeLock.isHeld()) {
            this.mWakeLock.release();
        }
    }

    public boolean isPlugged() {
        if (this.mBatteryManagerInternal == null) {
            this.mBatteryManagerInternal = (BatteryManagerInternal) LocalServices.getService(BatteryManagerInternal.class);
        }
        return this.mBatteryManagerInternal.getPlugType() != 0;
    }

    public int getBatteryLevel() {
        if (this.mBatteryManagerInternal == null) {
            this.mBatteryManagerInternal = (BatteryManagerInternal) LocalServices.getService(BatteryManagerInternal.class);
        }
        return this.mBatteryManagerInternal.getBatteryLevel();
    }

    public boolean isCurrentInputMethod(String pkgName) {
        return pkgName != null && pkgName.equals(this.mCurrentInputMethod);
    }

    public String getInputMethod() {
        return this.mCurrentInputMethod;
    }

    public void reportWallPaperService(String wallpaperPackage, boolean add) {
        boolean changed;
        if (DEBUG) {
            VSlog.d(TAG, (add ? "add " : "remove ") + "wallpaper: " + wallpaperPackage);
        }
        if (!TextUtils.isEmpty(wallpaperPackage)) {
            synchronized (this.mWallpapers) {
                changed = add ? false | this.mWallpapers.add(wallpaperPackage) : false | this.mWallpapers.remove(wallpaperPackage);
            }
            if (changed) {
                FrozenConfig.getInstance().reportWallPaperService(wallpaperPackage, add);
            }
        }
    }

    public boolean isWallpaperService(String pkgName) {
        boolean zContains;
        synchronized (this.mWallpapers) {
            zContains = this.mWallpapers.contains(pkgName);
        }
        return zContains;
    }

    public Set<String> getWallPapers() {
        ArraySet arraySet;
        synchronized (this.mWallpapers) {
            arraySet = new ArraySet(this.mWallpapers);
        }
        return arraySet;
    }

    public boolean checkIsBootPhase() {
        if (this.mBootPhasePass) {
            return false;
        }
        if (this.mBootTime + 60000 > SystemClock.elapsedRealtime()) {
            return true;
        }
        VSlog.d(TAG, "bootPhase Pass");
        this.mBootPhasePass = true;
        return false;
    }

    public void notifyQuickFrozenPause(boolean pause) {
        VSlog.d(TAG, "notifyQuickFrozenPause: isQuickFrozenPause " + pause);
        if (Binder.getCallingUid() == 1000 || AppManager.getInstance().getProcessInfo(Binder.getCallingUid(), "com.vivo.easyshare") != null || AppManager.getInstance().getProcessInfo(Binder.getCallingUid(), "com.vivo.backuprestore") != null) {
            isQuickFrozenPause = pause;
            if (pause) {
                VSlog.d(TAG, "notifyQuickFrozenPause: set easy share timeout ");
                this.mSystemStateHandler.removeMessages(0);
                this.mSystemStateHandler.sendEmptyMessageDelayed(0, 70000L);
                this.mSystemStateHandler.sendMessage(this.mSystemStateHandler.obtainMessage(2, false));
                return;
            }
            this.mSystemStateHandler.removeMessages(0);
            this.mSystemStateHandler.sendMessage(this.mSystemStateHandler.obtainMessage(2, true));
        }
    }

    public boolean isSystemApp(String packageName, int uid) {
        if (this.mPackageManager == null && this.mContext != null) {
            this.mPackageManager = this.mContext.getPackageManager();
        }
        if (this.mPackageManager != null) {
            try {
                int userId = uid != -1 ? UserHandle.getUserId(uid) : ActivityManager.getCurrentUser();
                ApplicationInfo info = this.mPackageManager.getApplicationInfoAsUser(packageName, 0, userId);
                if (info != null) {
                    if (info.isSystemApp()) {
                        return true;
                    }
                }
                return false;
            } catch (PackageManager.NameNotFoundException e) {
                e.printStackTrace();
            }
        }
        return true;
    }

    public static boolean isTreatAsSystemApp(ProcessInfo proc) {
        if (UserHandle.isApp(proc.mUid) && !proc.isSystemApp()) {
            return isVivoPackage(proc.mPkgName);
        }
        return true;
    }

    public static boolean isTreatAsSystemApp(ApplicationInfo applicationInfo) {
        if (UserHandle.isApp(applicationInfo.uid) && !applicationInfo.isSystemApp()) {
            return isVivoPackage(applicationInfo.packageName);
        }
        return true;
    }

    private static boolean isVivoPackage(String packageName) {
        return packageName != null && packageName.startsWith("com.vivo.");
    }

    public void setSceneFreezerSupport(boolean support) {
        mSceneFreezerSupport = support;
    }

    public void setFreezeSystemSupport(boolean support) {
        mFreezeSystemSupport = support;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setVgcFrozenExemptList() {
        List<String> vgcFrozenExemptList = new ArrayList<>();
        if (this.vivoVgcManager != null) {
            vgcFrozenExemptList = this.vivoVgcManager.getStringList("vgc_frozen_exempt_list", (List) null);
        }
        VSlog.d(TAG, "setVgcFrozenExemptList : " + vgcFrozenExemptList);
        FrozenConfig.getInstance().setVgcFrozenExemptList(vgcFrozenExemptList);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void enableAospFreezer(boolean enable) {
        try {
            if (enable != this.mEnableAospFreezerState) {
                ActivityManager.getService().enableAppFreezer(enable);
                this.mEnableAospFreezerState = enable;
            }
        } catch (Exception e) {
            VSlog.e(TAG, "enable aosp freezer " + enable + " failed, exception = " + e);
        }
    }

    public class SystemStateHandler extends Handler {
        private static final int MSG_DELAY_TO_GET_CONTEXT = 1;
        private static final int MSG_EASY_SHARE_TIMEOUT = 0;
        private static final int MSG_ENABLE_AOSP_FREEZER = 2;

        private SystemStateHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 0:
                    VSlog.d(SystemState.TAG, "easy share timeout,reset");
                    SystemState.isQuickFrozenPause = false;
                    SystemState.this.enableAospFreezer(true);
                    break;
                case 1:
                    VSlog.d(SystemState.TAG, "delay to reget context");
                    SystemState.this.mContext = FrozenQuicker.getInstance().getContext();
                    if (SystemState.this.mContext != null) {
                        SystemState.this.bInit = true;
                        SystemState.this.initListener();
                        break;
                    } else {
                        SystemStateHandler systemStateHandler = SystemState.this.mSystemStateHandler;
                        SystemStateHandler systemStateHandler2 = SystemState.this.mSystemStateHandler;
                        systemStateHandler.sendEmptyMessageDelayed(1, 10000L);
                        break;
                    }
                case 2:
                    SystemState.this.enableAospFreezer(((Boolean) msg.obj).booleanValue());
                    break;
            }
        }
    }
}
