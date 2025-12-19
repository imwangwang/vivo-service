package com.android.server.wm;

import android.app.AlarmManager;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.hardware.display.DisplayManagerGlobal;
import android.hardware.display.DisplayManagerInternal;
import android.hardware.usb.AccessoryFilter;
import android.hardware.usb.UsbAccessory;
import android.os.Binder;
import android.os.Bundle;
import android.os.Debug;
import android.os.Environment;
import android.os.Handler;
import android.os.IBinder;
import android.os.Parcel;
import android.os.PowerManager;
import android.os.PowerManagerInternal;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.ArraySet;
import android.util.SparseArray;
import android.view.Surface;
import android.view.SurfaceControl;
import android.view.WindowInsets;
import android.view.inputmethod.CursorAnchorInfo;
import com.android.internal.inputmethod.IRemoteInputConnection;
import com.android.internal.util.ToBooleanFunction;
import com.android.server.LocalServices;
import com.android.server.am.ActivityManagerService;
import com.android.server.am.ProcessRecord;
import com.android.server.display.DisplayPowerController;
import com.android.server.display.DisplayPowerControllerInterface;
import com.android.server.display.DisplayPowerState;
import com.android.server.display.LogicalDisplay;
import com.android.server.display.common.config.LcmContext;
import com.android.server.inputmethod.ClientState;
import com.android.server.inputmethod.InputMethodManagerInternal;
import com.android.server.policy.DeviceStateProviderImpl;
import com.android.server.wm.DisplayArea;
import com.vivo.services.aod.Constants;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.rms.RmsInjectorImpl;
import com.vivo.services.rms.display.SceneManager;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vivocast.IGptCallback;
import vivo.app.vivocast.VivoCastManager;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.CastLog;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoCastModuleImpl {
    private static final String ADB_SERVICE = "com.vivo.car.networking.base.monitor.CarlifeAdbService";
    private static final String AOA_ATTACH_ACTION = "vivo.hardware.usb.action.USB_ACCESSORY_ATTACHED";
    private static final String CAR_SURFIX = "_car";
    static final int DISPLAY_PHASE_ENABLED = 1;
    private static final int PERF_RES_CPUFREQ_CCI_FREQ = -2134900732;
    private static final String SEC_IME_ID = "com.vivo.secime.service/.SecIME";
    private static final String SURFACE_DIRNAME = "splash2";
    private static final String TAG = "ModuleManager";
    private static final String TAG_ACC = "VivoAccessory";
    private AlarmManager mAlarmManager;
    private Context mContext;
    private Handler mHandler;
    private PowerManager mPowerManager;
    private Runnable mPowerModeRunnable;
    private boolean mScheduled;
    private PowerManager.WakeLock mWakeLock;
    private static final String PRODUCT_SOLUTION = SystemProperties.get(ISystemPropKey.PRODUCT_SOLUTION, "unknown");
    private static VivoCastModuleImpl sInstance = null;
    private static final Object mLock = new Object();
    private static final Object mImsLock = new Object();
    private static final Set<String> mRunningPackages = new ArraySet();
    private static final ArrayMap<String, Set<Integer>> mRunningTaskMap = new ArrayMap<>();
    private boolean mCarNetworkingMonitorEnabled = true;
    private ArrayList<AccessoryFilter> mCarNetworkingDeviceFilters = null;
    private ActivityManagerService mAms = null;
    private AbsVivoPerfManager mPerf = null;
    private SparseArray<Integer> mDisplayOrientation = new SparseArray<>();
    private boolean mDisplaySizeCustomized = false;
    private int mCurInputMethodUid = -1;
    private String mCarImeId = null;
    private String mCarImePackage = null;
    private String mLastMethodId = null;
    private boolean mSwitchedToCarInputMethod = false;
    private boolean mInitedFromConfig = false;
    int mLastTokenDisplayId = -1;
    private ClientState mClientState = null;
    private IRemoteInputConnection mInputConnection = null;
    private boolean mIsEasyShareWorking = false;
    DisplayManagerInternal mDisplayManagerInternal = null;
    PowerManagerInternal mLocalPowerManager = null;
    private int mFilterDisplayId = -1;
    private boolean mFilterWindowHidden = false;
    private final ToBooleanFunction<WindowState> mFindFilterWindow = new ToBooleanFunction() { // from class: com.android.server.wm.VivoCastModuleImpl$$ExternalSyntheticLambda4
        public final boolean apply(Object obj) {
            return this.f$0.lambda$new$0((WindowState) obj);
        }
    };
    private SparseArray<List<String>> mDisplayLayerFilter = new SparseArray<>();
    private final File mSurfacePicDir = new File(Environment.getDataSystemDirectory(), SURFACE_DIRNAME);
    private boolean mForceBrightnessOff = false;
    private boolean mFakePowerModeEnable = false;
    private String mFakeCompName = null;
    private long mDelayedTime = 0;
    private boolean mPowerSavedEnabled = false;
    private boolean mLastPowerSavedState = false;
    private boolean mLastBrightnessOff = false;
    private boolean mUsbAlreadyDisabled = false;
    private boolean mUsbChangingToDisabled = false;
    private SparseArray<DisplayPowerControllerInterface> mDisplayPowerStateMaps = new SparseArray<>();
    boolean mPowerKeyHandled = false;
    private boolean mLastDisplayState = false;
    private boolean mWaitForKeyguardShown = false;
    private boolean mHasSetPowerMode = true;
    private final AlarmManager.OnAlarmListener mAlarmListener = new AlarmManager.OnAlarmListener() { // from class: com.android.server.wm.VivoCastModuleImpl.4
        @Override // android.app.AlarmManager.OnAlarmListener
        public void onAlarm() {
            CastLog.D(VivoCastModuleImpl.TAG, "Alarm time is reached!");
            synchronized (this) {
                VivoCastModuleImpl.this.mScheduled = false;
            }
            VivoCastModuleImpl.this.writeUsbState("disabled");
        }
    };
    UsbRunnable mUsbRunnable = new UsbRunnable();
    final String devicePath = "/sys/devices/platform/soc/soc:qcom,pmic_glink/soc:qcom,pmic_glink:qcom,ucsi/set_ccom";
    UsbRestoredRunnable mUsbRestoredRunnable = new UsbRestoredRunnable();
    private boolean mPerfAlreadyReleased = false;
    private boolean mForceDisablePowerMode = false;
    private WindowState mHiddenImw = null;
    private final ToBooleanFunction<WindowState> mFindInputMethodWindow = new ToBooleanFunction() { // from class: com.android.server.wm.VivoCastModuleImpl$$ExternalSyntheticLambda5
        public final boolean apply(Object obj) {
            return this.f$0.lambda$new$2((WindowState) obj);
        }
    };
    private boolean mImeAlreadyHidden = false;
    private Object mAILock = new Object();
    private boolean mIsAITaskRunning = false;
    private IGptCallback mGptCallback = null;
    private AIAgentBinderDeath agentBinderDeath = new AIAgentBinderDeath();

    public static VivoCastModuleImpl getInstance() {
        if (sInstance == null) {
            synchronized (VivoCastModuleImpl.class) {
                if (sInstance == null) {
                    sInstance = new VivoCastModuleImpl();
                }
            }
        }
        return sInstance;
    }

    private VivoCastModuleImpl() {
    }

    public void init(ActivityManagerService ams, Context context) {
        CastLog.D(TAG, "initModuleManager...");
        this.mAms = ams;
        this.mContext = context;
        this.mHandler = VivoCastServiceThread.getHandler();
        registerPkgBroadcast();
        if (PRODUCT_SOLUTION.contains("MTK")) {
            this.mPerf = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
        }
    }

    public void systemReady() {
        getDisplayManagerInternal().castSystemReady();
    }

    public void handleAppCrashTooMuch(ProcessRecord app) {
        if ("com.vivo.car.networking".equals(app.processName)) {
            monitorEnabled4CarNetworking(false);
        }
    }

    public void monitorEnabled4CarNetworking(boolean enable) {
        CastLog.D(TAG_ACC, "monitorEnabled4CarNetworking enable = " + enable);
        this.mCarNetworkingMonitorEnabled = enable;
    }

    public void updateAccessory4CarNetworking() {
        CastLog.D(TAG_ACC, "updateAccessory4CarNetworking!");
        Intent intent = new Intent("vivo.hardware.usb.action.USB_ACCESSORY_UPDATED");
        this.mContext.sendBroadcastAsUser(intent, UserHandle.ALL);
    }

    public boolean blockedForAdbShell(PrintWriter pw, Intent intent) throws InterruptedException {
        if (!this.mCarNetworkingMonitorEnabled) {
            return false;
        }
        List<String> adblist = VivoCastConfigManager.getInstance().getConfig(6);
        String component = intent.getComponent() != null ? intent.getComponent().flattenToShortString() : "";
        if (adblist == null || !adblist.contains(component)) {
            return false;
        }
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoCastModuleImpl.1
            @Override // java.lang.Runnable
            public void run() {
                CastLog.D(VivoCastModuleImpl.TAG, "start AdbInterruptedService.");
                Intent intent2 = new Intent();
                intent2.setClassName("com.vivo.car.networking", VivoCastModuleImpl.ADB_SERVICE);
                VivoCastModuleImpl.this.mContext.startServiceAsUser(intent2, UserHandle.CURRENT);
            }
        });
        try {
            Thread.sleep(1000L);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        pw.println("Warning: Activity not started, its current task has been brought to the front");
        pw.flush();
        return true;
    }

    public boolean matchSpecialAccessory(ArrayList<AccessoryFilter> accessoryFilters, String packageName) {
        if ("com.vivo.car.networking".equals(packageName)) {
            this.mCarNetworkingDeviceFilters = accessoryFilters;
            return true;
        }
        return false;
    }

    public boolean accessoryMatches4CarNetworking(Context context, UsbAccessory accessory) {
        if (accessoryMatches(context, accessory)) {
            CastLog.D(TAG_ACC, "accessoryMatches4CarNetworking accessoryAttached: " + accessory);
            Intent intentCarNetworking = new Intent(AOA_ATTACH_ACTION);
            intentCarNetworking.putExtra("accessory", accessory);
            intentCarNetworking.setPackage("com.vivo.car.networking");
            context.startServiceAsUser(intentCarNetworking, UserHandle.CURRENT);
            return true;
        }
        return false;
    }

    private boolean accessoryMatches(Context context, UsbAccessory accessory) {
        if (!this.mCarNetworkingMonitorEnabled) {
            CastLog.D(TAG_ACC, "accessoryMatches disabled!");
            return false;
        }
        List<String> whitelist = VivoCastConfigManager.getInstance().getConfig(1);
        CastLog.D(TAG_ACC, "accessoryMatches accessory: " + accessory);
        if (whitelist != null && !whitelist.isEmpty()) {
            String manufaturer = TextUtils.isEmpty(accessory.getManufacturer()) ? "" : accessory.getManufacturer();
            String model = TextUtils.isEmpty(accessory.getModel()) ? "" : accessory.getModel();
            String version = TextUtils.isEmpty(accessory.getVersion()) ? "" : accessory.getVersion();
            String aoaString = manufaturer + "_" + model + "_" + version;
            CastLog.D(TAG_ACC, "try to match accessory: " + aoaString + "\nAOA list: " + Arrays.toString(whitelist.toArray()));
            for (String interruptString : whitelist) {
                if (aoaString.contains(interruptString) && !TextUtils.isEmpty(interruptString)) {
                    return true;
                }
            }
        } else {
            CastLog.D(TAG_ACC, "filters = " + this.mCarNetworkingDeviceFilters);
            if (this.mCarNetworkingDeviceFilters != null) {
                for (int i = 0; i < this.mCarNetworkingDeviceFilters.size(); i++) {
                    if (this.mCarNetworkingDeviceFilters.get(i).matches(accessory)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public boolean ignoreRequestPermission(String packageName) {
        List<String> whitelist = VivoCastConfigManager.getInstance().getConfig(2);
        if (whitelist != null && whitelist.size() > 0 && whitelist.contains(packageName)) {
            CastLog.D(TAG_ACC, "ignoreRequestPermission and grantPermission pkg: " + packageName);
            return true;
        }
        return false;
    }

    public boolean notifyAccessoryDetached(Context context, UsbAccessory accessory) {
        if (accessoryMatches(context, accessory)) {
            CastLog.D(TAG_ACC, "notifyAccessoryDetached: " + accessory);
            return true;
        }
        return false;
    }

    private void registerPkgBroadcast() {
        IntentFilter filter = new IntentFilter();
        filter.addAction("android.intent.action.PACKAGE_REMOVED");
        filter.addAction("android.intent.action.PACKAGE_ADDED");
        filter.addAction("android.intent.action.PACKAGE_REPLACED");
        filter.addDataScheme("package");
        this.mContext.registerReceiverForAllUsers(new PackageBroadcastReceiver(), filter, null, null);
    }

    private class PackageBroadcastReceiver extends BroadcastReceiver {
        private PackageBroadcastReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action;
            CastLog.D(VivoCastModuleImpl.TAG_ACC, "Received broadcast " + intent);
            if (intent == null || (action = intent.getAction()) == null) {
                return;
            }
            if (action.equals("android.intent.action.PACKAGE_REMOVED") || action.equals("android.intent.action.PACKAGE_REPLACED") || action.equals("android.intent.action.PACKAGE_ADDED")) {
                String pkgName = intent.getData() != null ? intent.getData().getSchemeSpecificPart() : null;
                if ("com.vivo.car.networking".equals(pkgName)) {
                    if (action.equals("android.intent.action.PACKAGE_REMOVED")) {
                        CastLog.D(VivoCastModuleImpl.TAG_ACC, "car networking package removed!");
                        VivoCastModuleImpl.this.mCarNetworkingMonitorEnabled = false;
                    } else {
                        CastLog.D(VivoCastModuleImpl.TAG_ACC, "car networking package added!");
                        VivoCastModuleImpl.this.mCarNetworkingMonitorEnabled = true;
                    }
                }
            }
        }
    }

    public void setCastOrientation(int displayId, int requestedOrientation) {
        if (!VivoCastManager.isVivoDisplay(displayId)) {
            return;
        }
        synchronized (mLock) {
            CastLog.D(TAG, "setCastOrientation displayId = " + displayId + " ,orientation = " + requestedOrientation);
            this.mDisplayOrientation.put(displayId, Integer.valueOf(requestedOrientation));
        }
    }

    public int getCastOrientation(int displayId) {
        if (!VivoCastManager.isVivoDisplay(displayId) || (this.mDisplaySizeCustomized && VivoCastManager.isMiracastDisplay(displayId))) {
            return -2;
        }
        synchronized (mLock) {
            if (!this.mDisplayOrientation.contains(displayId)) {
                return -2;
            }
            return this.mDisplayOrientation.get(displayId).intValue();
        }
    }

    public void setRequestedOrientation(ActivityRecord r, int requestedOrientation) {
        if (r != null && VivoCastManager.isMiracastDisplay(r.getDisplayId())) {
            if (getCastOrientation(r.getDisplayId()) == 0 && r.shortComponentName.contains("com.facebook.kantana")) {
                CastLog.D(TAG, "skip setRequestedOrientation:" + ActivityInfo.screenOrientationToString(requestedOrientation) + " becauseof " + r);
            } else {
                restoreCastOrientation(r.getDisplayId());
            }
        }
    }

    public int rotationForCast(DisplayContent displayContent) {
        if (!VivoCastManager.isVivoDisplay(displayContent.getDisplayId())) {
            return -1;
        }
        DisplayRotation displayRotation = displayContent.getDisplayRotation();
        int orientation = getCastOrientation(displayContent.getDisplayId());
        if (CastLog.DEBUG) {
            CastLog.D(TAG, displayContent.getDisplayId() + " rotationForCast orientation = " + ActivityInfo.screenOrientationToString(orientation) + " ,port = " + Surface.rotationToString(displayRotation.mPortraitRotation) + " ,land = " + Surface.rotationToString(displayRotation.mLandscapeRotation));
        }
        switch (orientation) {
        }
        return -1;
    }

    public void restoreCastOrientation(int displayId) {
        CastLog.D(TAG, "restoreCastOrientation!");
        setCastOrientation(displayId, -2);
    }

    public void settOrientationForPad(int displayId, int requestedOrientation) {
        if (VivoCastManager.isVivoDisplay(displayId) && !this.mDisplaySizeCustomized) {
            synchronized (mLock) {
                CastLog.D(TAG, "settOrientationForPad displayId = " + displayId);
                this.mDisplayOrientation.put(displayId, Integer.valueOf(requestedOrientation));
            }
        }
    }

    public void setDisplaySizeCustomized(boolean customized) {
        CastLog.D(TAG, "setDisplaySizeCustomized " + customized);
        this.mDisplaySizeCustomized = customized;
    }

    private int getPackageUid(String packageName) {
        try {
            return this.mContext.getPackageManager().getPackageUid(packageName, 0);
        } catch (PackageManager.NameNotFoundException e) {
            CastLog.W(TAG, "getPackageUid failed.", e);
            return -1;
        }
    }

    public boolean hideSoftInputFromCast() {
        CastLog.D(TAG, "hideSoftInputFromCast!");
        InputMethodManagerInternal.get().hideAllInputMethods(4, this.mAms.mWindowManager.getImeDisplayId());
        return true;
    }

    public void recordInputMethodUid(String packageName, int displayId) {
        if (displayId == -1) {
            this.mCurInputMethodUid = -1;
            if (CastLog.DEBUG) {
                CastLog.D("VivoInput", "resetInputMethodUid!");
                return;
            }
            return;
        }
        this.mLastTokenDisplayId = displayId;
        if (VivoCastManager.isVivoDisplay(displayId)) {
            this.mCurInputMethodUid = getPackageUid(packageName);
            if (CastLog.DEBUG) {
                CastLog.D("VivoInput", "recordInputMethodUid pkg: " + packageName + " ,uid = " + this.mCurInputMethodUid + " ,display = " + displayId);
            }
        }
    }

    public Intent cloneImeBindingIntent(int displayId, Intent intent) {
        if (displayId != this.mLastTokenDisplayId && displayId != -1 && this.mLastTokenDisplayId != -1 && (VivoCastManagerPolicy.isMirrocastDisplay(displayId) || VivoCastManagerPolicy.isMirrocastDisplay(this.mLastTokenDisplayId))) {
            CastLog.D("VivoService", "cloneImeBindingIntent: " + intent + " of " + displayId);
            intent.putExtra("displaychanged", true);
        }
        return intent;
    }

    public int currentInputMethodDisplay(int uid) {
        if (uid > 0 && this.mCurInputMethodUid == uid) {
            int displayId = InputMethodManagerInternal.get().currentTokenDisplayId();
            if (CastLog.DEBUG) {
                CastLog.D("VivoInput", "currentTokenDisplayId displayId = " + displayId + " , uid = " + this.mCurInputMethodUid);
            }
            if (VivoCastManager.isVivoDisplay(displayId)) {
                return displayId;
            }
            return -1;
        }
        return -1;
    }

    private void ensureCarIme() {
        List<String> list;
        if (this.mCarImeId != null && this.mInitedFromConfig) {
            return;
        }
        if (!this.mInitedFromConfig && VivoCastManagerPolicy.isCarDisplayRunning() && (list = VivoCastConfigManager.getInstance().getConfig(8)) != null && !list.isEmpty()) {
            this.mCarImeId = list.get(0);
            parseCarImePackage();
            this.mInitedFromConfig = true;
        }
        if (this.mCarImeId == null) {
            this.mCarImeId = "com.sohu.inputmethod.sogou.vivocar/com.sohu.inputmethod.sogou.tv.SogouIME";
            parseCarImePackage();
        }
    }

    private void parseCarImePackage() {
        if (TextUtils.isEmpty(this.mCarImeId) || !TextUtils.isEmpty(this.mCarImePackage)) {
            return;
        }
        try {
            String[] strs = this.mCarImeId.split("/");
            this.mCarImePackage = strs[0];
            CastLog.D("CarIme", " parseCarImePackage mCarImePackage=" + this.mCarImePackage + ", mCarImeId=" + this.mCarImeId);
        } catch (Exception e) {
            CastLog.W(TAG, "split mCarImeId exception", e);
        }
    }

    public String switchInputMethodId(int displayId, String curMethodId) {
        if (SEC_IME_ID.equals(curMethodId)) {
            return curMethodId;
        }
        ensureCarIme();
        if (VivoCastManager.isImeAssigned(displayId)) {
            if (!this.mCarImeId.equals(curMethodId)) {
                this.mLastMethodId = curMethodId;
                curMethodId = this.mCarImeId;
            }
            this.mSwitchedToCarInputMethod = true;
            return curMethodId;
        }
        if (this.mSwitchedToCarInputMethod) {
            String curMethodId2 = this.mLastMethodId;
            this.mSwitchedToCarInputMethod = false;
            return curMethodId2;
        }
        return curMethodId;
    }

    public boolean isCarInputMethod(String methodInfo) {
        ensureCarIme();
        return methodInfo != null && (methodInfo.equals(this.mCarImeId) || methodInfo.equals(this.mCarImePackage));
    }

    public boolean isInputMethodShownForDisplay(int displayId) {
        if (VivoCastManager.isVivoDisplay(displayId)) {
            return InputMethodManagerInternal.get().isShowingInDisplay(displayId);
        }
        return false;
    }

    public void commitInputText(String text, int newCursorPosition) {
        if (TextUtils.isEmpty(text)) {
            return;
        }
        InputMethodManagerInternal.get().commitTextFromCast(text, newCursorPosition);
    }

    public void setComposingText(String text, int newCursorPosition) {
        if (TextUtils.isEmpty(text)) {
            return;
        }
        InputMethodManagerInternal.get().setComposingTextFromCast(text, newCursorPosition);
    }

    public void deleteSurroundingText(int beforeLength, int afterLength) {
        InputMethodManagerInternal.get().deleteSurroundingText(beforeLength, afterLength);
    }

    public void notifyPrimaryClip(ClipData clip) {
        if (VivoEasyShareManager.getInstance().isInPhoneSharing() || VivoEasyShareManager.getInstance().isInPadSharing()) {
            VivoSystemEventHelper.getInstance().notifyPrimaryClip(clip);
        }
    }

    public void notifyEasyShareWork(boolean work) {
        CastLog.D(TAG, "notifyEasyShareWork: " + work);
        this.mIsEasyShareWorking = work;
        if (work) {
            updateClientState();
        }
    }

    public void reportClientState(IRemoteInputConnection inputConnection, ClientState cs) {
        synchronized (mImsLock) {
            CastLog.D(TAG, "reportClientState inputConnection = " + inputConnection + " ,clientstate = " + cs);
            this.mClientState = cs;
            this.mInputConnection = inputConnection;
        }
        updateClientState();
    }

    private void updateClientState() {
        synchronized (mImsLock) {
            if (this.mIsEasyShareWorking) {
                boolean z = true;
                CastLog.D(TAG, "updateClientState ready: " + (this.mInputConnection != null));
                VivoSystemEventHelper vivoSystemEventHelper = VivoSystemEventHelper.getInstance();
                if (this.mInputConnection == null) {
                    z = false;
                }
                vivoSystemEventHelper.notifyClientReady(z);
            }
            if (this.mInputConnection != null && this.mClientState != null && this.mClientState.mClient != null) {
                CastLog.D(TAG, "updateClientState work: " + this.mIsEasyShareWorking);
                this.mClientState.mClient.notifyEasyShareWork(this.mIsEasyShareWorking);
            }
        }
    }

    public void updateCursorAnchorInfo(CursorAnchorInfo cursorAnchorInfo) {
        if (this.mIsEasyShareWorking) {
            VivoSystemEventHelper.getInstance().notifyCursorAnchorInfo(cursorAnchorInfo);
            CastLog.D(TAG, "updateCursorAnchorInfo: " + cursorAnchorInfo.getSelectionStart());
        }
    }

    public boolean isSkipPackage(int callingUid, int callingPid, int displayId) {
        if (callingUid < 0 || !VivoCastManager.isVivoDisplay(displayId) || (VivoCastManagerPolicy.isMirrocastDisplay(displayId) && !isInEasySharing(0))) {
            return false;
        }
        if (VivoCastManager.isInvisibleForApp(displayId) && UserHandle.getAppId(callingUid) >= 10000 && !DisplayManagerGlobal.getInstance().isUidPresentOnDisplay(callingUid, displayId) && this.mContext.getPackageManager().checkSignatures(callingUid, 1000) != 0) {
            CastLog.W(TAG, "Unsigned app has no access to specific vivo display displayId=" + displayId + ", callingPid=" + callingPid + ", callingUid=" + callingUid);
            return true;
        }
        if (!VivoCastManagerPolicy.isUIPreloadDisplay(displayId) || UserHandle.getAppId(callingUid) < 10000) {
            return false;
        }
        return !RmsInjectorImpl.getInstance().isRmsPreload(callingPid, callingUid);
    }

    public DisplayManagerInternal getDisplayManagerInternal() {
        if (this.mDisplayManagerInternal == null) {
            this.mDisplayManagerInternal = (DisplayManagerInternal) LocalServices.getService(DisplayManagerInternal.class);
        }
        return this.mDisplayManagerInternal;
    }

    public PowerManagerInternal getPowerManagerInternal() {
        if (this.mLocalPowerManager == null) {
            this.mLocalPowerManager = (PowerManagerInternal) LocalServices.getService(PowerManagerInternal.class);
        }
        return this.mLocalPowerManager;
    }

    public Bitmap captureDisplay(int displayId) {
        return null;
    }

    public void notifyInsetsControlChanged(WindowState windowState) {
        if (windowState != null && VivoCastManager.isMiracastDisplay(windowState.getDisplayId()) && windowState.isVisible() && windowState.mViewVisibility == 0) {
            if (windowState.inVivoMagicWindowingMode() && this.mAms.mActivityTaskManager.isInVivoMultiLandsWindow(windowState.getDisplayId())) {
                VivoSystemEventHelper.getInstance().notifyInsetsControlChanged(1);
            } else {
                CastLog.D(TAG, "notifyInsetsControlChanged " + windowState.isRequestedVisible(WindowInsets.Type.statusBars()) + " ,win = " + windowState);
                VivoSystemEventHelper.getInstance().notifyInsetsControlChanged(windowState.isRequestedVisible(WindowInsets.Type.statusBars()) ? 1 : 0);
            }
        }
    }

    public void notifyKeyguardShownChanged(int displayId, boolean keyguardShow, boolean occluded) {
        if (displayId == 0) {
            VivoSystemEventHelper.getInstance().notifyKeyguardShownChanged(keyguardShow);
        }
    }

    public void takeScreenshot() {
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoCastModuleImpl.2
            @Override // java.lang.Runnable
            public void run() throws IOException {
                if (!VivoCastManagerPolicy.isCarDisplayRunning()) {
                    return;
                }
                CastLog.D(VivoCastModuleImpl.TAG, "takeScreenshot " + VivoCastManagerPolicy.getCarDisplayId());
                try {
                    SimpleDateFormat format = new SimpleDateFormat("yyyyMMddHHmmss");
                    String filePath = "/data/syslog/bbklog/" + format.format(Long.valueOf(System.currentTimeMillis())) + "_cast.png";
                    String x = "screencap -d " + VivoCastManagerPolicy.getCarDisplayId() + " -p " + filePath;
                    Process cap = Runtime.getRuntime().exec(x);
                    cap.destroy();
                } catch (Exception e) {
                    CastLog.W(VivoCastModuleImpl.TAG, "takeScreenshot: ", e);
                }
            }
        });
    }

    public void noteWindowAdded(WindowState w) {
        if (!VivoCastManagerPolicy.isMirrorDisplayRunning() || this.mFilterDisplayId == -1 || w.getDisplayId() != 0 || getLayerFilter(this.mFilterDisplayId) == null) {
            return;
        }
        for (String layer : getLayerFilter(this.mFilterDisplayId)) {
            if (w.getWindowTag().toString().contains(layer)) {
                CastLog.D("VivoCast", "-->addWindow setVHidden " + this.mFilterWindowHidden + " ,w = " + w);
                if (this.mFilterWindowHidden) {
                    w.mAttrs.privateFlags |= 1024;
                    return;
                } else {
                    w.mAttrs.privateFlags &= -1025;
                    return;
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$new$0(WindowState w) {
        if (getLayerFilter(this.mFilterDisplayId) == null) {
            CastLog.D("VivoCast", "FindFilterWindow return!");
            return false;
        }
        for (String layer : getLayerFilter(this.mFilterDisplayId)) {
            if (w.getWindowTag().toString().contains(layer)) {
                CastLog.D("VivoCast", "-->setVHidden " + this.mFilterWindowHidden + " ,w = " + w);
                if (w.mWinAnimator != null && w.mWinAnimator.mSurfaceController != null) {
                    w.mWinAnimator.mSurfaceController.setVHidden(this.mFilterWindowHidden);
                } else if (this.mFilterWindowHidden) {
                    w.mAttrs.privateFlags |= 1024;
                } else {
                    w.mAttrs.privateFlags &= -1025;
                }
            }
        }
        return false;
    }

    private void updateWindowHiddenInDisplay(int displayId, boolean hidden) {
        if (hidden) {
            this.mFilterDisplayId = displayId;
        } else {
            this.mFilterDisplayId = -1;
        }
        this.mFilterWindowHidden = hidden;
        CastLog.D("VivoCast", "updateWindowHiddenInDisplay = " + this.mFilterDisplayId + " ,hidden = " + this.mFilterWindowHidden + " ,list = " + this.mDisplayLayerFilter.get(this.mFilterDisplayId));
        if (this.mFilterDisplayId == -1) {
            return;
        }
        ActivityTaskManagerService atms = this.mAms.mActivityTaskManager;
        WindowManagerGlobalLock globalLock = atms.getGlobalLock();
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (globalLock) {
            try {
                DisplayContent dc = atms.mRootWindowContainer.getDisplayContent(0);
                if (dc == null) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                } else {
                    dc.forAllWindows(this.mFindFilterWindow, true);
                    WindowManagerService.resetPriorityAfterLockedSection();
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public void notifyDisplayRemoved(int displayId) {
        CastLog.D(TAG, "notifyDisplayRemoved display = " + displayId);
        removeDisplayPowerState(displayId);
        restoreCastOrientation(displayId);
        recycleLayerFilter(displayId);
        if (VivoCastManager.isCarMainDisplay(displayId)) {
            this.mInitedFromConfig = false;
        }
    }

    public List<String> getLayerFilter(int displayId) {
        return this.mDisplayLayerFilter.get(displayId);
    }

    public void commitLayerFilter(int displayId, List<String> layers) {
        VivoCastManagerPolicy.isMirrocastDisplay(displayId);
    }

    public void recycleLayerFilter(int displayId) {
        this.mDisplayLayerFilter.contains(displayId);
    }

    public void setPrivacyProtectionL(int displayId, List<String> layers) {
        CastLog.D(TAG, "setPrivacyProtectionL display = " + displayId);
        if (layers == null || !VivoCastManager.isVivoDisplay(displayId)) {
            return;
        }
        IBinder displayToken = getDisplayManagerInternal().getDisplayTokenForCast(displayId);
        if (displayToken == null) {
            CastLog.D(TAG, "setPrivacyProtectionL displayToken is null.");
            return;
        }
        String[] names = (String[]) layers.toArray(new String[layers.size()]);
        if (names == null) {
            return;
        }
        commitLayerFilter(displayId, layers);
        transferToSF(displayToken, VivoCastManagerPolicy.isMirrocastDisplay(displayId) ? "TV" : "VRAT");
    }

    public void transferToSF(IBinder displayToken, String type) {
        if (displayToken == null || type == null) {
            return;
        }
        Parcel data = null;
        try {
            try {
                try {
                    IBinder sf = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
                    if (sf != null) {
                        data = Parcel.obtain();
                        data.writeInterfaceToken("android.ui.ISurfaceComposer");
                        data.writeStrongBinder(displayToken);
                        data.writeBoolean(true);
                        data.writeString16(type);
                        sf.transact(SceneManager.POWER_PRIORITY, data, null, 0);
                    }
                    if (data == null) {
                        return;
                    }
                } catch (RemoteException e) {
                    CastLog.W(TAG, "setPrivacyProtectionEnabled RE:" + e.getMessage());
                    if (data == null) {
                        return;
                    }
                }
            } catch (Exception ex) {
                CastLog.W(TAG, "setPrivacyProtectionEnabled EX:" + ex.getMessage());
                if (data == null) {
                    return;
                }
            }
            data.recycle();
        } catch (Throwable th) {
            if (data != null) {
                data.recycle();
            }
            throw th;
        }
    }

    private File getSurfaceDirectory() {
        return this.mSurfacePicDir;
    }

    public boolean deleteSplash(String packageName) {
        CastLog.D(TAG, "deleteSplash packageName=" + packageName);
        File surfaceRoot = getSurfaceDirectory();
        File[] surfaceFiles = surfaceRoot.listFiles();
        if (surfaceFiles != null) {
            try {
                int length = surfaceFiles.length;
                for (int i = 0; i < length; i++) {
                    File f = surfaceFiles[i];
                    String fileName = (f != null && f.isFile() && f.exists()) ? f.getName() : null;
                    if (fileName != null && fileName.contains(CAR_SURFIX) && (packageName == null || fileName.contains(packageName))) {
                        f.delete();
                        CastLog.D(TAG, "deleteSplash successfully fileName=" + fileName);
                    }
                }
                return true;
            } catch (Exception e) {
                CastLog.E(TAG, "deleteSurfaceSplash fail, for: ", e);
                return false;
            }
        }
        return true;
    }

    public void addDisplayPowerState(int displayId, DisplayPowerControllerInterface dpc) {
        if (dpc == null || VivoCastManager.isVivoDisplay(displayId) || this.mDisplayPowerStateMaps.contains(displayId)) {
            VSlog.d(TAG, "skip " + displayId + " of dpc: " + dpc + " ,ifcontains: " + this.mDisplayPowerStateMaps.contains(displayId));
            return;
        }
        DisplayPowerController idpc = (DisplayPowerController) dpc;
        boolean internal = idpc.mLogicalDisplay.isInternalDisplay();
        if (!internal) {
            VSlog.d(TAG, "skip " + displayId + " becauseof external.");
            return;
        }
        synchronized (this.mDisplayPowerStateMaps) {
            this.mDisplayPowerStateMaps.append(displayId, dpc);
            VSlog.d(TAG, "addDisplayPowerState displayId = " + displayId + " ,size = " + this.mDisplayPowerStateMaps.size());
            for (int i = 0; i < this.mDisplayPowerStateMaps.size(); i++) {
                VSlog.d(TAG, "Find id=" + this.mDisplayPowerStateMaps.keyAt(i) + " ,dpc= " + this.mDisplayPowerStateMaps.valueAt(i));
            }
        }
    }

    public void removeDisplayPowerState(int displayId) {
        synchronized (this.mDisplayPowerStateMaps) {
            CastLog.D(TAG, "removeDisplayPowerState displayId = " + displayId);
            this.mDisplayPowerStateMaps.remove(displayId);
        }
    }

    public boolean interceptPowerKeyDown() {
        if (!this.mFakePowerModeEnable) {
            return false;
        }
        this.mPowerKeyHandled = this.mForceBrightnessOff;
        return this.mPowerKeyHandled;
    }

    public void notifyDisplayStateChanged(boolean on) {
        if (this.mLastDisplayState == on) {
            return;
        }
        CastLog.D(TAG, "notifyDisplayStateChanged on = " + on);
        this.mLastDisplayState = on;
        VivoSystemEventHelper.getInstance().notifyDisplayStateChanged(on);
    }

    public void notifyKeyguardFinishDrawn() {
        if (VivoCastManagerPolicy.isMirrorDisplayRunning() && this.mFakePowerModeEnable && this.mWaitForKeyguardShown) {
            synchronized (mLock) {
                CastLog.D(TAG, "notifyKeyguardFinishDrawn!");
                mLock.notifyAll();
            }
        }
    }

    public boolean interceptPowerKeyUp() {
        if (!this.mFakePowerModeEnable) {
            return false;
        }
        boolean ret = this.mPowerKeyHandled;
        this.mPowerKeyHandled = false;
        return ret;
    }

    private int getActiveDisplayId() {
        if (!DeviceStateProviderImpl.mIsFlipPhone && !DeviceStateProviderImpl.mIsFoldPhone) {
            return 0;
        }
        synchronized (this.mDisplayPowerStateMaps) {
            for (int i = 0; i < this.mDisplayPowerStateMaps.size(); i++) {
                DisplayPowerController dpc = this.mDisplayPowerStateMaps.valueAt(i);
                LogicalDisplay display = dpc != null ? dpc.mLogicalDisplay : null;
                if (display != null && display.isEnabledLocked() && !display.isInTransitionLocked() && display.isInternalDisplay()) {
                    return display.getDisplayIdLocked();
                }
            }
            return 0;
        }
    }

    private boolean isActiveDisplayId(int displayId) {
        if (!DeviceStateProviderImpl.mIsFlipPhone && !DeviceStateProviderImpl.mIsFoldPhone) {
            return displayId == 0;
        }
        synchronized (this.mDisplayPowerStateMaps) {
            DisplayPowerController dpc = this.mDisplayPowerStateMaps.get(displayId);
            LogicalDisplay display = dpc != null ? dpc.mLogicalDisplay : null;
            return display != null && display.isEnabledLocked() && !display.isInTransitionLocked() && display.isInternalDisplay();
        }
    }

    private void ensurePowerStateReady() {
        CastLog.D(TAG, "ensurePowerStateReady!");
        getDisplayManagerInternal().castSystemReady();
    }

    private void setForceBrightnessOff(boolean off) {
        DisplayPowerState state;
        this.mForceBrightnessOff = off;
        int activeDisplayId = getActiveDisplayId();
        CastLog.D(TAG, "setForceBrightnessOff " + off + " ,displayId = " + activeDisplayId);
        if (!off) {
            updatePowerModeInternal(activeDisplayId);
        }
        synchronized (this.mDisplayPowerStateMaps) {
            DisplayPowerController dpc = this.mDisplayPowerStateMaps.get(activeDisplayId);
            state = dpc != null ? dpc.mPowerState : null;
        }
        if (state != null && state.mScreenState != 1) {
            state.mScreenReady = false;
            state.scheduleScreenUpdate();
        } else {
            CastLog.D(TAG, "skip scheduleScreenUpdate and ensurePowerStateReady becauseof state: " + state);
            ensurePowerStateReady();
        }
    }

    private void checkAndUpdatePowerMode(int displayId) {
        if (!isActiveDisplayId(displayId)) {
            if (CastLog.DEBUG) {
                CastLog.D(TAG, "checkAndUpdatePowerMode inactiveId = " + displayId);
                return;
            }
            return;
        }
        updatePowerModeInternal(displayId);
    }

    class PowerModeRunnable implements Runnable {
        IBinder displayToken;
        int powerMode;

        PowerModeRunnable(IBinder displayToken, int powerMode) {
            this.powerMode = powerMode;
            this.displayToken = displayToken;
        }

        @Override // java.lang.Runnable
        public void run() {
            try {
                CastLog.D(VivoCastModuleImpl.TAG, "setDisplayPowerModeRunable: powerMode = " + this.powerMode + ", name = " + VivoCastModuleImpl.this.mFakeCompName);
                SurfaceControl.setDisplayPowerMode(this.displayToken, this.powerMode);
            } catch (Exception ex) {
                CastLog.W(VivoCastModuleImpl.TAG, "Exception thrown during setPowerMode", ex);
            }
        }
    }

    private void updatePowerModeInternal(int displayId) {
        IBinder displayToken = getDisplayManagerInternal().getDisplayTokenForCast(displayId);
        if (displayToken == null) {
            CastLog.W(TAG, "updatePowerModeInternal displayToken is null.");
            return;
        }
        if (this.mHasSetPowerMode) {
            if (CastLog.DEBUG) {
                CastLog.D(TAG, "Already set " + displayId + " powerMode off: " + this.mForceBrightnessOff);
                return;
            }
            return;
        }
        this.mHasSetPowerMode = true;
        this.mHandler.removeCallbacks(this.mPowerModeRunnable);
        int powerMode = this.mForceBrightnessOff ? 0 : 2;
        if (powerMode == 0) {
            this.mPowerModeRunnable = new PowerModeRunnable(displayToken, powerMode);
            this.mHandler.postDelayed(this.mPowerModeRunnable, 100L);
        } else {
            CastLog.D(TAG, "updatePowerModeInternal: powerMode = " + powerMode + ", displayId = " + displayId + ", name = " + this.mFakeCompName + " ,callers=" + Debug.getCallers(4));
            SurfaceControl.setDisplayPowerMode(displayToken, powerMode);
        }
        if (this.mPerf != null) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoCastModuleImpl.3
                @Override // java.lang.Runnable
                public void run() {
                    if (VivoCastModuleImpl.this.mPerfAlreadyReleased) {
                        return;
                    }
                    CastLog.D(VivoCastModuleImpl.TAG, "Boost frequency? " + VivoCastModuleImpl.this.mForceBrightnessOff);
                    if (VivoCastModuleImpl.this.mForceBrightnessOff) {
                        int[] fgAppPerfLockArgs = {VivoCastModuleImpl.PERF_RES_CPUFREQ_CCI_FREQ, 1};
                        VivoCastModuleImpl.this.mPerf.perfLockAcquire(0, fgAppPerfLockArgs);
                    } else {
                        VivoCastModuleImpl.this.mPerf.perfLockRelease();
                    }
                }
            });
        }
    }

    public void setPowerModeForCast(int displayId) {
        if (!this.mFakePowerModeEnable) {
            return;
        }
        checkAndUpdatePowerMode(displayId);
    }

    public void noteProcessExit(ProcessRecord proc) {
        if ("com.vivo.upnpserver".equals(proc.processName) && Settings.Global.getInt(this.mContext.getContentResolver(), "upnp_set_rotation_lock", 0) == 1) {
            Settings.Global.putInt(this.mContext.getContentResolver(), "upnp_set_rotation_lock", 0);
            try {
                CastLog.D(TAG, "UpnpServer died and thawRotation!");
                this.mAms.mWindowManager.thawRotation("noteProcessExit");
            } catch (Exception ex) {
                CastLog.W(TAG, "thawRotation: ", ex);
            }
        } else if ("com.vivo.remotecontrol".equals(proc.processName)) {
            CastLog.D(TAG, "remotecontrol exit and resetDisplayCustomSize!");
            setDisplaySizeCustomized(false);
        }
        if (this.mFakePowerModeEnable && this.mFakeCompName != null && this.mFakeCompName.equals(proc.processName)) {
            setFakePowerMode(false, null);
        }
    }

    private AlarmManager getAlarmManager() {
        if (this.mAlarmManager == null) {
            this.mAlarmManager = (AlarmManager) this.mContext.getSystemService("alarm");
        }
        return this.mAlarmManager;
    }

    private class UsbRunnable implements Runnable {
        private UsbRunnable() {
        }

        @Override // java.lang.Runnable
        public void run() {
            VivoCastModuleImpl.this.writeUsbState("disabled");
        }
    }

    private synchronized void schedule(long when) {
        if (!this.mScheduled) {
            CastLog.D(TAG, "ifschedule: " + (!this.mScheduled) + " ,after " + (when - SystemClock.elapsedRealtime()));
            this.mScheduled = true;
            getAlarmManager().setExact(2, when, "HDMI-DP", this.mAlarmListener, this.mHandler);
        }
    }

    private synchronized void cancel() {
        if (this.mScheduled) {
            CastLog.D(TAG, "ifcancel: " + this.mScheduled);
            getAlarmManager().cancel(this.mAlarmListener);
            this.mScheduled = false;
        }
    }

    private void acquireWakeLock(long timeout, boolean acquire) {
        if (this.mPowerManager == null || this.mWakeLock == null) {
            this.mPowerManager = (PowerManager) this.mContext.getSystemService("power");
            this.mWakeLock = this.mPowerManager.newWakeLock(1, "HDMI-DP");
            this.mWakeLock.setReferenceCounted(false);
        }
        CastLog.D(TAG, "acquireWakeLock: " + acquire + " ,timeout: " + timeout);
        long ident = Binder.clearCallingIdentity();
        try {
            try {
                if (acquire) {
                    this.mWakeLock.acquire(timeout);
                } else if (this.mWakeLock.isHeld()) {
                    this.mWakeLock.release();
                }
            } catch (Exception ex) {
                CastLog.W(TAG, "Exception thrown during acquireWakeLock", ex);
            }
        } finally {
            Binder.restoreCallingIdentity(ident);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void writeUsbState(String state) {
        CastLog.D(TAG, "writeUsbState " + state + " to /sys/devices/platform/soc/soc:qcom,pmic_glink/soc:qcom,pmic_glink:qcom,ucsi/set_ccom");
        try {
            FileWriter sysrq_trigger = new FileWriter("/sys/devices/platform/soc/soc:qcom,pmic_glink/soc:qcom,pmic_glink:qcom,ucsi/set_ccom");
            sysrq_trigger.write(state);
            sysrq_trigger.close();
            this.mUsbAlreadyDisabled = "disabled".equals(state);
        } catch (IOException e) {
            CastLog.W(TAG, "Failed to write to /sys/devices/platform/soc/soc:qcom,pmic_glink/soc:qcom,pmic_glink:qcom,ucsi/set_ccom", e);
        }
    }

    private class UsbRestoredRunnable implements Runnable {
        private UsbRestoredRunnable() {
        }

        @Override // java.lang.Runnable
        public void run() {
            CastLog.D(VivoCastModuleImpl.TAG, "writeUsbState disabled becauseof none device!");
            try {
                FileWriter sysrq_trigger = new FileWriter("/sys/devices/platform/soc/soc:qcom,pmic_glink/soc:qcom,pmic_glink:qcom,ucsi/set_ccom");
                sysrq_trigger.write("disabled");
                sysrq_trigger.close();
            } catch (IOException e) {
                CastLog.W(VivoCastModuleImpl.TAG, "Failed to write disabled!", e);
            }
        }
    }

    private void updateUsbState(boolean off) {
        if (this.mPowerSavedEnabled) {
            CastLog.D(TAG, "updateUsbState off = " + off + " ,lastOff = " + this.mLastBrightnessOff + " ,lastpowerSaveEnabled = " + this.mLastPowerSavedState + " ,changingToDisabled = " + this.mUsbChangingToDisabled + " ,alreadyDisabeld = " + this.mUsbAlreadyDisabled);
            if (this.mPowerSavedEnabled != this.mLastPowerSavedState) {
                CastLog.D(TAG, "updateUsbState plugged and remove restoredMsg!");
                acquireWakeLock(0L, false);
                this.mHandler.removeCallbacks(this.mUsbRestoredRunnable);
            }
            if (off && (!this.mUsbChangingToDisabled || this.mPowerSavedEnabled != this.mLastPowerSavedState)) {
                CastLog.D(TAG, "updateUsbState screen-off postDisableMsg.");
                this.mUsbChangingToDisabled = true;
                acquireWakeLock(this.mDelayedTime + 500, true);
                this.mHandler.removeCallbacks(this.mUsbRunnable);
                this.mHandler.postDelayed(this.mUsbRunnable, this.mDelayedTime);
            } else if (!off && this.mUsbChangingToDisabled) {
                CastLog.D(TAG, "updateUsbState sceen-on removeMsg.");
                this.mUsbChangingToDisabled = false;
                acquireWakeLock(0L, false);
                this.mHandler.removeCallbacks(this.mUsbRunnable);
                writeUsbState(Constants.Metadata.ENABLED);
            }
        } else {
            if (this.mUsbChangingToDisabled) {
                CastLog.D(TAG, "updateUsbState clear usbChangingToDisabled.");
                this.mUsbChangingToDisabled = false;
                acquireWakeLock(0L, false);
                this.mHandler.removeCallbacks(this.mUsbRunnable);
            }
            if (!off && off != this.mLastBrightnessOff && this.mUsbAlreadyDisabled) {
                CastLog.D(TAG, "updateUsbState screen-on usbAlreadyDisabled and postRestoredMsg after 10s.");
                writeUsbState(Constants.Metadata.ENABLED);
                acquireWakeLock(10000L, true);
                this.mHandler.postDelayed(this.mUsbRestoredRunnable, 10000L);
            }
        }
        this.mLastBrightnessOff = off;
    }

    public boolean handleForceBrightnessOff(boolean off) {
        updateUsbState(off);
        if (!this.mFakePowerModeEnable) {
            return false;
        }
        if (off != this.mForceBrightnessOff) {
            CastLog.D(TAG, "handleForceBrightnessOff off = " + off);
            this.mHasSetPowerMode = false;
            setForceBrightnessOff(off);
            if (!off) {
                getPowerManagerInternal().userActivityNoUpdateForCast(SystemClock.uptimeMillis(), 0, 0, 1000);
            }
            return true;
        }
        CastLog.D(TAG, "handleForceBrightnessOff: " + off);
        return true;
    }

    public boolean isForceBrightnessOff(int displayId) {
        if (!this.mFakePowerModeEnable) {
            this.mForceBrightnessOff = false;
            return false;
        }
        if (isActiveDisplayId(displayId)) {
            return this.mForceBrightnessOff;
        }
        return false;
    }

    public boolean isForceKeptAwake() {
        if ((DeviceStateProviderImpl.mIsFlipPhone || DeviceStateProviderImpl.mIsFoldPhone) && this.mForceDisablePowerMode) {
            return true;
        }
        if (!this.mFakePowerModeEnable) {
            this.mForceBrightnessOff = false;
            return false;
        }
        return this.mForceBrightnessOff;
    }

    public void notifyDeviceStateChanged(int state) {
        if (!DeviceStateProviderImpl.mIsFlipPhone && !DeviceStateProviderImpl.mIsFoldPhone) {
        }
        switch (state) {
            case 0:
                if (this.mFakePowerModeEnable) {
                    this.mFakePowerModeEnable = false;
                    this.mForceDisablePowerMode = true;
                    CastLog.D(TAG, "Clear fakemode!");
                    break;
                }
                break;
            case 1:
                if (this.mForceDisablePowerMode) {
                    this.mFakePowerModeEnable = true;
                    this.mForceDisablePowerMode = false;
                    CastLog.D(TAG, "Restore fakemode!");
                    break;
                }
                break;
        }
    }

    public void setPowerSavedTimeout(boolean enable, long delayed_time) {
        this.mLastPowerSavedState = this.mPowerSavedEnabled;
        this.mPowerSavedEnabled = enable;
        this.mDelayedTime = delayed_time;
        CastLog.D(TAG, "setPowerSavedEnabled = " + enable + " ,lastPowerSaveEnabled = " + this.mLastPowerSavedState + " ,lastBrightnessOff = " + this.mLastBrightnessOff + " ,delayedTime = " + delayed_time);
        updateUsbState(this.mLastBrightnessOff);
    }

    public void setFakePowerMode(boolean enable, String name) {
        long ident = Binder.clearCallingIdentity();
        try {
            try {
                CastLog.D(TAG, "setForceOffPowerMode " + enable + " ,name = " + name);
                if (!enable) {
                    this.mPerfAlreadyReleased = true;
                    handleForceBrightnessOff(false);
                    if (this.mPerf != null) {
                        this.mPerf.perfLockRelease();
                    }
                } else {
                    this.mPerfAlreadyReleased = false;
                }
                this.mFakeCompName = name;
                this.mFakePowerModeEnable = enable;
                this.mForceDisablePowerMode = false;
                Settings.Secure.putStringForUser(this.mContext.getContentResolver(), "vivo_fake_powermode", enable + "", -2);
            } catch (Exception e) {
                CastLog.W(TAG, "Exception thrown during setFakePowerMode", e);
            }
            Binder.restoreCallingIdentity(ident);
            VivoSystemEventHelper.getInstance().notifyPowerModeChanged(enable);
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(ident);
            throw th;
        }
    }

    public boolean isFakePowerMode() {
        return this.mFakePowerModeEnable;
    }

    public boolean isWindowSecure() {
        if (this.mAms == null) {
            return false;
        }
        return hasSecureWindowInDisplay(0, false) || hasSecureWindowInDisplay(VivoCastManagerPolicy.getMirrcastDisplayId(), false);
    }

    public boolean hasSecureWindowInDisplay(int displayId, final boolean includingSensitive) {
        ActivityTaskManagerService atms = this.mAms.mActivityTaskManager;
        WindowManagerGlobalLock globalLock = atms.getGlobalLock();
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (globalLock) {
            try {
                DisplayContent dc = atms.mRootWindowContainer.getDisplayContent(displayId);
                if (dc == null) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return false;
                }
                boolean zForAllWindows = dc.forAllWindows(new ToBooleanFunction() { // from class: com.android.server.wm.VivoCastModuleImpl$$ExternalSyntheticLambda0
                    public final boolean apply(Object obj) {
                        return VivoCastModuleImpl.lambda$hasSecureWindowInDisplay$1(includingSensitive, (WindowState) obj);
                    }
                }, true);
                WindowManagerService.resetPriorityAfterLockedSection();
                return zForAllWindows;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    static /* synthetic */ boolean lambda$hasSecureWindowInDisplay$1(boolean includingSensitive, WindowState w) {
        return w.isVisible() && w.mViewVisibility == 0 && (!includingSensitive ? (w.mAttrs.flags & 8192) == 0 : !w.isSecureLocked());
    }

    public boolean isInEasySharing(int feature) {
        return VivoEasyShareManager.getInstance().isInPhoneSharing();
    }

    public boolean skipWhenFinishKeyguardDrawn() {
        return false;
    }

    private void resetImwHiddenState() {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mAms.mWindowManager.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                if (this.mHiddenImw != null && this.mHiddenImw.mWinAnimator != null && this.mHiddenImw.mWinAnimator.mSurfaceController != null) {
                    CastLog.D("VivoForm", "--->resetVHidden w = " + this.mHiddenImw);
                    this.mHiddenImw.mWinAnimator.mSurfaceController.setVHidden(false);
                } else if (this.mHiddenImw != null) {
                    CastLog.D("VivoForm", "--->resetVHidden flags w = " + this.mHiddenImw);
                    this.mHiddenImw.mAttrs.privateFlags &= -1025;
                }
                this.mHiddenImw = null;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$new$2(WindowState w) {
        if (w.mActivityRecord == null && w.mAttrs.type == 2011 && !"SecureInputMethod".equals(w.getWindowTag())) {
            if (w.mWinAnimator != null && w.mWinAnimator.mSurfaceController != null) {
                CastLog.D("VivoForm", "---setVHidden w = " + w);
                w.mWinAnimator.mSurfaceController.setVHidden(true);
            } else {
                CastLog.D("VivoForm", "---setVHidden flags w = " + w);
                w.mAttrs.privateFlags |= 1024;
            }
            this.mHiddenImw = w;
            return true;
        }
        return false;
    }

    private void updateImeContainerSharedFlags(boolean hide) {
        WindowManagerService wms = this.mAms.mWindowManager;
        WindowManagerGlobalLock windowManagerGlobalLock = wms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                DisplayContent dc = wms.getDefaultDisplayContentLocked();
                if (dc != null) {
                    DisplayArea.Tokens container = dc.getImeContainer();
                    if (container != null && container.getSurfaceControl() != null) {
                        this.mImeAlreadyHidden = hide;
                        container.getPendingTransaction().setVHidden(container.getSurfaceControl(), hide).apply(true);
                        CastLog.D("VivoForm", "updateImeContainerHidden = " + this.mImeAlreadyHidden);
                    } else {
                        CastLog.D("VivoForm", "updateImeContainerHidden notfound = " + container + " --> " + hide);
                    }
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void noteInputMethodTokenState(IBinder windowToken, boolean showed) {
        WindowManagerService wms = this.mAms.mWindowManager;
        if (!showed || !VivoCastManager.isMeetingDisplayRunning() || !VivoEasyShareManager.getInstance().skipScreenShareForFreeform() || !wms.isVivoFreeformValid()) {
            if (showed && this.mImeAlreadyHidden) {
                updateImeContainerSharedFlags(false);
                return;
            }
            return;
        }
        WindowManagerGlobalLock windowManagerGlobalLock = wms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                WindowState win = (WindowState) wms.mWindowMap.get(windowToken);
                CastLog.D("InputMethod", "noteInputMethodTokenState show, win = " + win);
                if (win != null && win.mActivityRecord != null && win.mActivityRecord.inVivoFreeformWindowingMode()) {
                    updateImeContainerSharedFlags(true);
                } else if (this.mImeAlreadyHidden) {
                    updateImeContainerSharedFlags(false);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public boolean updateFreeformTaskSharedFlags(Task task, boolean hide) {
        boolean z;
        if (task == null) {
            return false;
        }
        boolean winHindden = false;
        SurfaceControl sc = task.getSurfaceControl();
        WindowState win = task.getTopVisibleAppMainWindow();
        if (win != null) {
            if ((win.mAttrs.privateFlags & 1024) == 0) {
                z = false;
            } else {
                z = true;
            }
            winHindden = z;
        }
        CastLog.D("FreeForm", "updateFreeformTask hide = " + hide + " ,whd = " + winHindden + " ,sc = " + sc + " ,task = " + task + " ,callers=" + Debug.getCallers(3));
        if (sc == null || winHindden) {
            return false;
        }
        task.getPendingTransaction().setVHidden(sc, hide).apply(true);
        task.mHiddenTaskForMeeting = hide;
        return true;
    }

    public void notifyScreenShareFlagsChanged(final boolean freeformEnabled) {
        if (!VivoCastManager.isMeetingDisplayRunning()) {
            return;
        }
        ActivityTaskManagerService atms = this.mAms.mActivityTaskManager;
        WindowManagerGlobalLock globalLock = atms.getGlobalLock();
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (globalLock) {
            try {
                DisplayContent dc = atms.mRootWindowContainer.getDefaultDisplay();
                if (dc == null) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                } else {
                    dc.forAllRootTasks(new Consumer() { // from class: com.android.server.wm.VivoCastModuleImpl$$ExternalSyntheticLambda3
                        @Override // java.util.function.Consumer
                        public final void accept(Object obj) {
                            this.f$0.lambda$notifyScreenShareFlagsChanged$3(freeformEnabled, (Task) obj);
                        }
                    });
                    WindowManagerService.resetPriorityAfterLockedSection();
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyScreenShareFlagsChanged$3(boolean freeformEnabled, Task task) {
        if (task.inVivoFreeformWindowingMode()) {
            updateFreeformTaskSharedFlags(task, freeformEnabled);
        }
    }

    public void resetScreenShareFlags() {
        ActivityTaskManagerService atms = this.mAms.mActivityTaskManager;
        WindowManagerGlobalLock globalLock = atms.getGlobalLock();
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (globalLock) {
            try {
                DisplayContent dc = atms.mRootWindowContainer.getDefaultDisplay();
                if (dc == null) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                } else {
                    dc.forAllRootTasks(new Consumer() { // from class: com.android.server.wm.VivoCastModuleImpl$$ExternalSyntheticLambda1
                        @Override // java.util.function.Consumer
                        public final void accept(Object obj) {
                            this.f$0.lambda$resetScreenShareFlags$4((Task) obj);
                        }
                    });
                    WindowManagerService.resetPriorityAfterLockedSection();
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resetScreenShareFlags$4(Task task) {
        if (task.inVivoFreeformWindowingMode()) {
            updateFreeformTaskSharedFlags(task, false);
        }
    }

    public boolean shouldSkipMirrorLayer(String layer) {
        boolean ret = VivoCastConfigManager.getInstance().isFeatureSupport(VivoCastConfigManager.VIVO_SYNC_MEETING_CAST);
        if (ret) {
            CastLog.D(TAG, "skip mirror when meeting shared.");
        }
        return ret;
    }

    public void updateVHiddenWhenRelayout(WindowState win, int flagChanges) {
        if ((flagChanges & 1024) != 0 && win.mWinAnimator.mSurfaceController != null) {
            win.mWinAnimator.mSurfaceController.setVHidden(win.isVHiddenLocked());
        }
    }

    public boolean shouldSkipAnimationLeashLayer(WindowContainer wc) {
        boolean z = false;
        if (!VivoCastManager.isMeetingDisplayRunning() || !VivoEasyShareManager.getInstance().skipScreenShareForFreeform()) {
            return false;
        }
        if (wc.asTask() != null && wc.inVivoFreeformWindowingMode()) {
            z = true;
        }
        boolean skip = z;
        if (skip) {
            CastLog.D(TAG, "mark skip animation-leash of task " + wc);
        }
        return skip;
    }

    public boolean setAITaskStatus(boolean running, IGptCallback callback) throws RemoteException {
        CastLog.D("AI_Agent", "setAITaskStatus running " + running + ", callback=" + callback);
        if (callback != null && callback != this.mGptCallback) {
            try {
                if (this.mGptCallback != null) {
                    this.mGptCallback.asBinder().unlinkToDeath(this.agentBinderDeath, 0);
                }
                this.mGptCallback = callback;
                this.mGptCallback.asBinder().linkToDeath(this.agentBinderDeath, 0);
            } catch (RemoteException ex) {
                throw new RuntimeException(ex);
            }
        }
        return setAITaskRunning(running);
    }

    public void notifyActivityRelaunch(ActivityRecord r) {
        if (this.mGptCallback != null && isAppInAITask(r)) {
            CastLog.D("AI_Agent", "notifyActivityRelaunch " + r);
            int taskId = r.getTask() != null ? r.getTask().mTaskId : -1;
            final Bundle bundle = new Bundle();
            bundle.putInt("taskId", taskId);
            bundle.putParcelable("activityComponent", r.mActivityComponent);
            this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoCastModuleImpl$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$notifyActivityRelaunch$5(bundle);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyActivityRelaunch$5(Bundle bundle) {
        try {
            this.mGptCallback.onCallBack(0, bundle);
        } catch (RemoteException ex) {
            CastLog.E("AI_Agent", "notifyActivityRelaunch failed!", ex);
        }
    }

    private class AIAgentBinderDeath implements IBinder.DeathRecipient {
        private AIAgentBinderDeath() {
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            CastLog.D("AI_Agent", "AI Agent died ! Set AITaskRunning false.");
            VivoCastModuleImpl.this.setAITaskRunning(false);
            VivoCastModuleImpl.this.clearRunningTaskMap();
            VivoCastModuleImpl.this.mGptCallback = null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean setAITaskRunning(boolean running) {
        boolean modified;
        synchronized (this.mAILock) {
            modified = this.mIsAITaskRunning != running;
            this.mIsAITaskRunning = running;
            if (!running) {
                mRunningPackages.clear();
            }
        }
        return modified;
    }

    public boolean addAIRunningPackages(List<String> packageNames) {
        boolean zAddAll;
        if (packageNames == null) {
            CastLog.E("AI_Agent", "addAIRunningPackages null");
            return false;
        }
        CastLog.D("AI_Agent", "addAIRunningPackages " + Arrays.toString(packageNames.toArray()));
        synchronized (this.mAILock) {
            zAddAll = mRunningPackages.addAll(packageNames);
        }
        return zAddAll;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void clearRunningTaskMap() {
        synchronized (this.mAILock) {
            mRunningTaskMap.clear();
        }
    }

    public boolean addAIRunningTaskId(String packageName, int taskId) {
        CastLog.D("AI_Agent", "addAIRunningTaskId packageName =" + packageName + ", taskId =" + taskId);
        if (packageName == null) {
            return false;
        }
        synchronized (this.mAILock) {
            Set<Integer> taskIds = mRunningTaskMap.get(packageName);
            if (taskIds == null) {
                taskIds = new ArraySet();
                mRunningTaskMap.put(packageName, taskIds);
            }
            if (taskId < 0) {
                taskIds.clear();
            } else {
                taskIds.add(Integer.valueOf(taskId));
            }
            CastLog.D("AI_Agent", "addAIRunningTaskId mRunningTaskMap:" + mRunningTaskMap);
        }
        return true;
    }

    public boolean isAITaskRunning() {
        boolean z;
        synchronized (this.mAILock) {
            z = this.mIsAITaskRunning;
        }
        return z;
    }

    public boolean isAppInAITask(WindowContainer container) {
        boolean z = false;
        if (!this.mIsAITaskRunning || container == null) {
            return false;
        }
        String packageName = null;
        int taskId = -1;
        WindowState w = container.asWindowState();
        if (w != null) {
            packageName = w.getOwningPackage();
            Task task = w.getTask();
            if (task != null) {
                taskId = task.mTaskId;
            }
        } else {
            ActivityRecord r = container.asActivityRecord();
            if (r != null) {
                packageName = r.packageName;
                Task task2 = r.getTask();
                if (task2 != null) {
                    taskId = task2.mTaskId;
                }
            }
        }
        if (packageName == null) {
            return false;
        }
        synchronized (this.mAILock) {
            if (mRunningPackages.contains(packageName) && !isAppExceptInAITask(packageName, taskId)) {
                z = true;
            }
        }
        return z;
    }

    public boolean isAppExceptInAITask(String packageName, int taskId) {
        if (packageName == null || taskId < 0) {
            return false;
        }
        synchronized (this.mAILock) {
            Set<Integer> taskIds = mRunningTaskMap.get(packageName);
            if (taskIds != null && !taskIds.isEmpty()) {
                return taskIds.contains(Integer.valueOf(taskId)) ? false : true;
            }
            return false;
        }
    }
}
