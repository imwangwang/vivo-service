package com.vivo.services.vpivot;

import android.app.ActivityThread;
import android.app.IVivoProcessObserver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.hardware.devicestate.DeviceState;
import android.hardware.devicestate.DeviceStateManager;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerExecutor;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.provider.Settings;
import android.util.FtDeviceInfo;
import android.util.FtFeature;
import android.view.Display;
import android.view.WindowManager;
import com.android.server.IVivoPivotManager;
import com.android.server.am.ActivityManagerService;
import com.vivo.common.utils.VLog;
import com.vivo.services.qos.event.VBoostEventConstants;
import com.vivo.services.vpivot.plugins.PivotActivity;
import com.vivo.services.vpivot.plugins.PivotGBF;
import com.vivo.services.vpivot.plugins.PivotGMC;
import com.vivo.services.vpivot.plugins.PivotGpuDriven;
import com.vivo.services.vpivot.plugins.PivotMallopt;
import com.vivo.services.vpivot.plugins.PivotScreenState;
import com.vivo.services.vpivot.plugins.PivotThppool;
import com.vivo.services.vpivot.plugins.PivotZHP;
import com.vivo.services.vpivot.plugins.PivotZcache;
import com.vivo.services.vpivot.plugins.PivotZram;
import com.vivo.services.vpivot.plugins.PivotZygoteThird;
import com.vivo.services.vpivot.utils.PivotConstant;

/* loaded from: classes.dex */
public class VivoPivotImpl implements IVivoPivotManager {
    private static final String KEY_NAVIGATION_GESTURE_ON = "navigation_gesture_on";
    private static final String KEY_USER_SETTING_RESOLUTION = "vivo_screen_resolution";
    private static final int MSG_BEFORE_START_ACTIVITY = 3;
    private static final int MSG_DISPLAY_STATE = 1;
    private static final int MSG_KEY_STATE = 2;
    private static final int MSG_PLUGIN_DELAY_INIT = 4;
    private static final int MSG_PLUGIN_DELAY_INIT_GMC = 3;
    private static final int MSG_PLUGIN_DELAY_INIT_GPU_DRIVEN = 5;
    private static final int MSG_PLUGIN_DELAY_INIT_VMET = 1;
    private static final int MSG_PLUGIN_DELAY_INIT_ZCACHE = 4;
    private static final int MSG_PLUGIN_DELAY_INIT_ZRAM = 2;
    private static final int MSG_QOS_SCENE = 5;
    private static final String TAG = "VP_PivotImpl";
    private ActivityManagerService mAms;
    private Context mContext;
    private final Handler mHandler;
    private final Looper mLooper;
    private HandlerThread mWorkThread;
    private static VivoPivotImpl instance = null;
    private static final Uri URI_NAVIGATION_GESTURE_ON = Settings.Secure.getUriFor("navigation_gesture_on");
    private static final Uri URI_USER_SETTING_RESOLUTION = Settings.System.getUriFor("vivo_screen_resolution");
    int mDisableThpPool = SystemProperties.getInt("persist.vmet.disable_ion", 0);
    private PivotBroadcastReceiver mVivoPivotReceiver = null;
    private PivotPackageObserver mVivoPkgObserver = null;
    private DisplayManager mDisplayManager = null;
    private int mThpPoolOpenDelayTime = 30000;
    private PivotScreenState mVPScreenState = new PivotScreenState();
    private IVivoProcessObserver mProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.vivo.services.vpivot.VivoPivotImpl.2
        public void onForegroundActivitiesChanged(int pid, int uid, boolean foreground, String packageName, String processName, ComponentName cpn) {
            PivotGMC.getInstance().sendMessageCompress(uid, processName, foreground);
            PivotMallopt.getInstance().onActivitiesChanged(pid, foreground, processName);
            PivotZHP.getInstance().onActivitiesChanged(pid, uid, packageName, processName, foreground);
            if (PivotConstant.isSupportZcacheV2()) {
                PivotZcache.getInstance().onActivityChanged(pid, foreground, processName, cpn);
            } else {
                PivotActivity.getInstance().sendMessageActivityChange(foreground, processName);
            }
            PivotThppool.getInstance().onActivityChanged(pid, foreground, processName);
            PivotGpuDriven.getInstance().sendMessageActivityChange(foreground, processName);
        }

        public void onProcessDied(int pid, int uid, String packageName, String processName) {
            PivotMallopt.getInstance().doRemoveMap(pid, processName);
        }

        public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
        }

        public void onProcessCreated(int pid, int uid, String packageName, String processName) {
        }
    };

    public static VivoPivotImpl getInstance() {
        if (instance == null) {
            synchronized (VivoPivotImpl.class) {
                if (instance == null) {
                    instance = new VivoPivotImpl();
                }
            }
        }
        return instance;
    }

    private VivoPivotImpl() {
        SystemProperties.get("ro.product.name", "");
        this.mContext = ActivityThread.currentApplication();
        this.mWorkThread = new HandlerThread("VivoPivotImpl");
        this.mWorkThread.start();
        this.mLooper = this.mWorkThread.getLooper();
        this.mHandler = new Handler(this.mLooper) { // from class: com.vivo.services.vpivot.VivoPivotImpl.1
            @Override // android.os.Handler
            public void handleMessage(Message msg) {
                switch (msg.what) {
                    case 3:
                        String strActivity = msg.getData().getString(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME);
                        String strProcess = msg.getData().getString(VBoostEventConstants.BUNDLE_KEY_PROCESS_NAME);
                        int uid = msg.getData().getInt("uid");
                        if (PivotConstant.DEBUG) {
                            VLog.d(VivoPivotImpl.TAG, "startActivity uid=" + uid + " pkg=" + strActivity + " processName=" + strProcess);
                        }
                        PivotGMC.getInstance().notifyEventDecompress(uid, strProcess);
                        PivotGBF.getInstance().sendMessageActivityStart(uid, strProcess);
                        if (PivotConstant.isSupportZcacheV2()) {
                            PivotZcache.getInstance().onActivityStart(uid, strProcess, strActivity);
                            break;
                        } else {
                            PivotActivity.getInstance().sendMessageActivityStart(uid, strProcess);
                            break;
                        }
                    case 4:
                        if (PivotConstant.DEBUG) {
                            VLog.d(VivoPivotImpl.TAG, "msg_plugin_delay obj=" + msg.obj);
                        }
                        if (((Integer) msg.obj).intValue() == 1) {
                            PivotThppool.getInstance().initialize(VivoPivotImpl.this.mContext, VivoPivotImpl.this.mLooper);
                            break;
                        } else if (((Integer) msg.obj).intValue() == 2) {
                            PivotZram.getInstance().initialize(VivoPivotImpl.this.mContext, VivoPivotImpl.this.mLooper);
                            PivotZHP.getInstance().initialize(VivoPivotImpl.this.mContext, VivoPivotImpl.this.mLooper);
                            break;
                        } else if (((Integer) msg.obj).intValue() == 3) {
                            PivotGMC.getInstance().initialize(VivoPivotImpl.this.mContext, VivoPivotImpl.this.mLooper);
                            break;
                        } else if (((Integer) msg.obj).intValue() == 4) {
                            PivotZcache.getInstance().initialize(VivoPivotImpl.this.mContext, VivoPivotImpl.this.mLooper);
                            break;
                        } else if (((Integer) msg.obj).intValue() == 5) {
                            PivotGpuDriven.getInstance().initialize(VivoPivotImpl.this.mContext, VivoPivotImpl.this.mLooper);
                            break;
                        }
                        break;
                    case 5:
                        Bundle bundle = msg.getData();
                        PivotGpuDriven.getInstance().sendMessageQosScene(bundle);
                        PivotZHP.getInstance().sendMessageQosScene(bundle);
                        if (PivotConstant.isSupportZcacheV2()) {
                            PivotZcache.getInstance().sendMessageQosScene(bundle);
                            break;
                        }
                        break;
                }
            }
        };
    }

    public void systemReady(ActivityManagerService ams) {
        this.mAms = ams;
        if (PivotConstant.mUseVmet == 1 && this.mDisableThpPool != 1) {
            if (PivotConstant.DEBUG) {
                VLog.d(TAG, "next handle processThpPoolEvent");
            }
            this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(4, 1), this.mThpPoolOpenDelayTime);
            this.mVivoPkgObserver = new PivotPackageObserver(this.mContext);
            this.mVivoPkgObserver.registerActivityObserver();
        }
        this.mDisplayManager = (DisplayManager) this.mContext.getSystemService("display");
        if (this.mDisplayManager != null) {
            this.mDisplayManager.registerDisplayListener(new DisplayListener(), this.mHandler, 4L);
        }
        SettingsObserver settingsObserver = new SettingsObserver(this.mHandler);
        settingsObserver.observe();
        this.mVivoPivotReceiver = new PivotBroadcastReceiver(this.mContext);
        this.mContext.registerReceiver(this.mVivoPivotReceiver, this.mVivoPivotReceiver.getCommonFilter(), null, this.mHandler, 4);
        this.mContext.registerReceiver(this.mVivoPivotReceiver, this.mVivoPivotReceiver.getPackageFilter(), null, this.mHandler, 4);
        this.mContext.registerReceiver(this.mVivoPivotReceiver, this.mVivoPivotReceiver.getCameraFilter(), null, this.mHandler, 2);
        PivotActivity.getInstance().initialize(this.mContext, this.mLooper);
        PivotZygoteThird.getInstance().initialize(this.mContext);
        PivotMallopt.getInstance().initialize(this.mContext, this.mAms, this.mWorkThread.getLooper());
        this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(4, 4), 10000L);
        this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(4, 2), 10000L);
        this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(4, 3), 60000L);
        this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(4, 5), 20000L);
        if (this.mAms != null) {
            this.mAms.registerVivoProcessObserver(this.mProcessObserver, 5);
        }
        String strDeviceType = FtDeviceInfo.getDeviceType();
        if ("flip".equals(strDeviceType) || "foldable".equals(strDeviceType)) {
            DeviceStateManager deviceStateManager = (DeviceStateManager) this.mContext.getSystemService(DeviceStateManager.class);
            deviceStateManager.registerCallback(new HandlerExecutor(this.mHandler), new FoldListener());
        }
    }

    public boolean sendEventVPivot(String strType, Bundle bundle) {
        try {
            if (PivotConstant.DEBUG && bundle != null) {
                VLog.d(TAG, "next handle type=" + strType + ", bundle=" + bundle.toString());
            }
            if (strType != null && !strType.isEmpty()) {
                Message msg = null;
                if (strType.equals("display_state")) {
                    msg = this.mHandler.obtainMessage(1);
                    msg.what = 1;
                } else if (strType.equals("key_state")) {
                    msg = this.mHandler.obtainMessage(2);
                    msg.what = 2;
                } else if (strType.equals("startActivityInner")) {
                    msg = this.mHandler.obtainMessage(3);
                    msg.what = 3;
                } else if (strType.equals("qos_scene")) {
                    msg = this.mHandler.obtainMessage(5);
                    msg.what = 5;
                }
                if (msg != null) {
                    msg.setData(bundle);
                    this.mHandler.sendMessage(msg);
                }
                return true;
            }
            return false;
        } catch (Exception e) {
            VLog.e(TAG, "send pivot event exception" + e.getMessage());
            return false;
        }
    }

    public class FoldListener implements DeviceStateManager.DeviceStateCallback {
        public FoldListener() {
        }

        public final void onDeviceStateChanged(DeviceState state) {
            if (PivotConstant.DEBUG) {
                VLog.d(VivoPivotImpl.TAG, "FoldListener :" + state);
            }
            if (state.getIdentifier() == 0 || state.getIdentifier() == 101 || state.getIdentifier() == 102 || state.getIdentifier() == 103 || state.getIdentifier() == 104) {
                VLog.d(VivoPivotImpl.TAG, "fold state");
                PivotZcache.getInstance().setFoldMode(1);
            } else {
                VLog.d(VivoPivotImpl.TAG, "unfold state");
                PivotZcache.getInstance().setFoldMode(0);
            }
        }
    }

    final class DisplayListener implements DisplayManager.DisplayListener {
        DisplayListener() {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayAdded(int displayId) {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayRemoved(int displayId) {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayChanged(int displayId) {
            if (displayId == 0 && VivoPivotImpl.this.mDisplayManager != null) {
                Display display = VivoPivotImpl.this.mDisplayManager.getDisplay(displayId);
                int rotation = display.getRotation();
                VLog.d(VivoPivotImpl.TAG, "rotation=" + rotation);
                PivotZcache.getInstance().setRotationMode(rotation);
            }
        }
    }

    class SettingsObserver extends ContentObserver {
        public SettingsObserver(Handler handler) {
            super(handler);
        }

        void observe() {
            ContentResolver resolver = VivoPivotImpl.this.mContext.getContentResolver();
            resolver.registerContentObserver(VivoPivotImpl.URI_NAVIGATION_GESTURE_ON, false, this, -1);
            resolver.registerContentObserver(VivoPivotImpl.URI_USER_SETTING_RESOLUTION, false, this, -1);
            VivoPivotImpl.this.updateNavigationMode();
            VivoPivotImpl.this.updateResolution();
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (VivoPivotImpl.URI_NAVIGATION_GESTURE_ON.equals(uri)) {
                VivoPivotImpl.this.updateNavigationMode();
            } else if (VivoPivotImpl.URI_USER_SETTING_RESOLUTION.equals(uri)) {
                VivoPivotImpl.this.updateResolution();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateNavigationMode() {
        int navigationMode = Settings.Secure.getInt(this.mContext.getContentResolver(), "navigation_gesture_on", 0);
        VLog.d(TAG, "navigationMode=" + navigationMode);
        PivotZcache.getInstance().setNavigationMode(navigationMode);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateResolution() {
        String resolution = Settings.System.getStringForUser(this.mContext.getContentResolver(), "vivo_screen_resolution", -2);
        if (resolution == null) {
            resolution = FtFeature.getFeatureAttribute("vivo.software.default.resolution", "default_res", "null");
            VLog.d(TAG, "Got default resolution from feature, resolution = " + resolution);
            if (resolution == null || resolution.equals("null")) {
                try {
                    Display display = ((WindowManager) this.mContext.getSystemService("window")).getDefaultDisplay();
                    PivotZcache.getInstance().setResolution(display.getMode().getPhysicalWidth(), display.getMode().getPhysicalHeight());
                    return;
                } catch (Exception e) {
                    VLog.e(TAG, "Failed to physical width info, exception: " + e);
                    return;
                }
            }
        }
        setPivotZcacheInstanceResolution(resolution);
    }

    private void setPivotZcacheInstanceResolution(String resolution) {
        if (resolution != null && !resolution.equals("null")) {
            VLog.d(TAG, "resolution=" + resolution);
            int index = resolution.indexOf("x");
            if (index != -1) {
                try {
                    int width = Integer.valueOf(resolution.substring(0, index)).intValue();
                    int height = Integer.valueOf(resolution.substring(index + 1)).intValue();
                    PivotZcache.getInstance().setResolution(width, height);
                } catch (Exception e) {
                }
            }
        }
    }
}
