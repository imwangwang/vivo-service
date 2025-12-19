package com.android.server.wm;

import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.database.ContentObserver;
import android.database.Cursor;
import android.hardware.vivocamera.VivoCameraManager;
import android.net.Uri;
import android.os.Binder;
import android.os.Handler;
import android.os.SystemProperties;
import com.android.server.UnifiedConfigThread;
import com.android.server.am.frozen.FrozenUtils;
import com.android.server.display.color.displayenhance.MTKMFRCController;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.rms.Platform;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.statistics.sdk.GatherManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoWechatScanImpl implements IVivoWechatScan {
    private static final Uri APP_LIST_CONTENT_URI;
    public static int[] BOOST_PARAMVAL_ALL_CORES = null;
    public static int HIGH_PERF_DURATION = 0;
    public static int LOW_PERF_DURATION = 0;
    public static int MIDDLE_PERF_DURATION = 0;
    private static final int SCENE_VIDEOCALL = 64;
    static final String TAG = "VivoWeixinScanImpl";
    static final String WechatAppbrand1 = "com.tencent.mm.plugin.appbrand.ui.AppBrandUI";
    static final String WechatAppbrand2 = "com.tencent.mm.plugin.appbrand.launching.AppBrandLaunchProxyUI";
    static final String WechatPackageName = "com.tencent.mm";
    static final String WechatScanAction = "com.tencent.mm.action.BIZSHORTCUT";
    static final String WechatScanActivity = "com.tencent.mm.plugin.scanner.ui.BaseScanUI";
    private static final String WechatVoipService = "com.tencent.mm.plugin.voip.widget.VoipNewForegroundService";
    private static ArrayList<String> mEncryptApps = null;
    public static int mPerfDuration = 0;
    private static final int startObserveDelayedTime = 10000;
    static final String wechatActivity = "com.tencent.mm.ui.LauncherUI";
    private boolean isSystemReady;
    private ContentResolver mContentResolver;
    private Context mContext;
    private ActivityTaskManagerService mService;
    private SoftwareLockDBObserver mSoftwareLockDBObserver;
    private static int TAG_CAMERA_SCENE = 27;
    private static int TAG_NEW_CAMERA_SCENE = 47;
    private static boolean mFeatureEnable = SystemProperties.getBoolean("persist.vivo.scan.opt", true);
    static final HashMap<String, Integer> mScanActivityForCameraCrop = new HashMap<>(14);
    VivoCameraManager mVivoCameraManager = VivoCameraManager.getInstance();
    public AbsVivoPerfManager mPerf = null;

    static {
        mScanActivityForCameraCrop.put(WechatScanActivity, 2);
        mScanActivityForCameraCrop.put("com.alipay.mobile.scan.as.main.MainCaptureActivity", 4);
        mScanActivityForCameraCrop.put("com.tencent.mobileqq.olympic.activity.ScanTorchActivity", 2);
        mScanActivityForCameraCrop.put("com.etao.feimagesearch.capture.CaptureActivity", 2);
        mScanActivityForCameraCrop.put("com.yxcorp.plugin.qrcode.api.QRCodeScanActivity", 2);
        mScanActivityForCameraCrop.put("com.baidu.homework.common.camera.NewCameraManyQuestionsActivity", 1);
        mScanActivityForCameraCrop.put("com.taobao.ma.ui.ScanActivity2", 1);
        mScanActivityForCameraCrop.put("com.hellobike.platform.scan.v2.NewPlatformScanActivity", 1);
        mScanActivityForCameraCrop.put("com.meituan.android.scan.ScanQRInMeituanActivity", 1);
        mScanActivityForCameraCrop.put("com.netease.cloudmusic.activity.ScanActivity", 1);
        mScanActivityForCameraCrop.put("com.tencent.mm.plugin.voip.ui.VideoActivity", 64);
        mScanActivityForCameraCrop.put("com.ss.android.ugc.aweme.live.LiveBroadcastActivity", 256);
        mScanActivityForCameraCrop.put("com.kuaishou.live.anchor.basic.activity.LivePushActivity", 256);
        APP_LIST_CONTENT_URI = Uri.parse("content://com.vivo.settings.secretprovider/software_lock_app_list");
        mEncryptApps = new ArrayList<>(2);
        BOOST_PARAMVAL_ALL_CORES = new int[]{-267386880, 9, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_1, 2400, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_0, 4095, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_2, 2400, 1082130432, 2400, 1082130688, 4095, 1082130944, 2400};
        HIGH_PERF_DURATION = 5000;
        MIDDLE_PERF_DURATION = 12000;
        LOW_PERF_DURATION = FrozenUtils.FREEZE_DELAY_SECOND_15;
        mPerfDuration = 0;
    }

    private static class Instance {
        private static final VivoWechatScanImpl INSTANCE = new VivoWechatScanImpl();

        private Instance() {
        }
    }

    public static VivoWechatScanImpl getInstance() {
        return Instance.INSTANCE;
    }

    public void systemReady(ActivityTaskManagerService service) {
        this.mService = service;
        this.mContext = service.mContext;
        this.mContentResolver = this.mContext.getContentResolver();
        if (this.mPerf == null) {
            this.mPerf = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
        }
        mPerfDuration = Platform.isHighPerfDevice() ? HIGH_PERF_DURATION : Platform.isMiddlePerfDevice() ? MIDDLE_PERF_DURATION : LOW_PERF_DURATION;
        UnifiedConfigThread.getHandler().postDelayed(new Runnable() { // from class: com.android.server.wm.VivoWechatScanImpl$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$systemReady$0();
            }
        }, 10000L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$systemReady$0() {
        startObserveSoftwareLockDB();
        getEncryptApps(this.mContext);
        this.isSystemReady = true;
    }

    public boolean checkWechatScanOpt(Intent intent, ActivityInfo aInfo, WindowProcessController callerApp) {
        WindowProcessController wpc;
        if (mFeatureEnable && this.isSystemReady && intent != null && aInfo != null && WechatScanAction.equals(intent.getAction())) {
            synchronized (mEncryptApps) {
                if (mEncryptApps.contains("com.tencent.mm")) {
                    return false;
                }
                ComponentName compontName = intent.getComponent();
                if (compontName != null && "com.tencent.mm".equals(compontName.getPackageName()) && callerApp != null && callerApp.mInfo != null && (callerApp.mInfo.flags & 1) != 0 && (wpc = this.mService.getProcessController(aInfo.processName, aInfo.applicationInfo.uid)) != null && wpc.hasActivities()) {
                    intent.setAction(null);
                    intent.setClassName("com.tencent.mm", WechatScanActivity);
                    return true;
                }
            }
        }
        return false;
    }

    public void startActivityUnchecked(ActivityRecord sourceRecord, ActivityRecord startActivity) {
        if (startActivity != null && startActivity.mActivityComponent != null) {
            String activityClassName = startActivity.mActivityComponent.getClassName();
            if (mScanActivityForCameraCrop.containsKey(activityClassName)) {
                setCameraMode(mScanActivityForCameraCrop.get(activityClassName).intValue());
                QoSInjectorImpl.getInstance().notifyScanStateChanged(true);
                VSlog.d(TAG, "startActivityUnchecked start " + activityClassName + " Mode:" + mScanActivityForCameraCrop.get(activityClassName));
                return;
            }
            if (this.mPerf != null && sourceRecord != null && sourceRecord.mActivityComponent != null) {
                String sourceActivity = sourceRecord.mActivityComponent.getClassName();
                QoSInjectorImpl.getInstance().notifyScanStateChanged(false);
                VSlog.d(TAG, "startActivityUnchecked sourceActivity " + sourceActivity + " targetActivity " + activityClassName);
                if (sourceActivity != null && activityClassName != null) {
                    if (activityClassName.contains(WechatAppbrand1) || activityClassName.contains(WechatAppbrand2)) {
                        if (sourceActivity.equals(wechatActivity) || sourceActivity.equals(WechatScanActivity)) {
                            VSlog.d(TAG, "startActivityUnchecked appbrand or scan scene start , perf time " + mPerfDuration + " " + Arrays.toString(BOOST_PARAMVAL_ALL_CORES));
                            this.mPerf.perfLockAcquireAsync(mPerfDuration, BOOST_PARAMVAL_ALL_CORES);
                        }
                    }
                }
            }
        }
    }

    public void startService(Intent service, boolean requireForeground, String callingPackage) {
        try {
            ComponentName component = service.getComponent();
            if (component != null && "com.tencent.mm".equals(component.getPackageName()) && WechatVoipService.equals(component.getClassName())) {
                boolean isVideo = service.getBooleanExtra("Voip_VideoCall", false);
                boolean isMulti = service.getBooleanExtra("Voip_CallInMulti", false);
                boolean isIlink = service.getBooleanExtra("is_ilink_voip", false);
                VSlog.d(TAG, "startWechatVoipService: isVideo=" + isVideo + ", isMulti=" + isMulti + ", isIlink=" + isIlink);
                setCameraMode(64);
            }
        } catch (Exception e) {
            VSlog.d(TAG, "startService e=" + e.toString());
        }
    }

    public void notifyWechatScanCrash(String crashReason) {
        ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(Binder.getCallingPid());
        if (processInfo != null && "com.tencent.mm".equals(processInfo.mPkgName) && mFeatureEnable) {
            VSlog.w(TAG, "notifyWeixinScanCrash crashReason " + crashReason);
            setFeatureEnable(false);
            GatherManager.getInstance().gather("wechat_crash", new Object[]{crashReason});
        }
    }

    public void notifyActivityResumed(String callingPackage, String activityName) {
        if ("com.bbk.launcher2".equals(callingPackage) && mScanActivityForCameraCrop.containsKey(activityName)) {
            setCameraMode(mScanActivityForCameraCrop.get(activityName).intValue());
            VSlog.d(TAG, "SetCameraScene  " + activityName + " Mode:" + mScanActivityForCameraCrop.get(activityName));
        }
    }

    public void setFeatureEnable(boolean enable) {
        SystemProperties.set("persist.vivo.scan.opt", enable ? "true" : "false");
        mFeatureEnable = enable;
        if (!mFeatureEnable && this.mContentResolver != null && this.mSoftwareLockDBObserver != null) {
            this.mContentResolver.unregisterContentObserver(this.mSoftwareLockDBObserver);
        }
        VSlog.w(TAG, "setFeatureEnable enable " + enable);
    }

    private void setCameraMode(int mode) {
        if (this.mVivoCameraManager == null) {
            this.mVivoCameraManager = VivoCameraManager.getInstance();
        }
        if (this.mVivoCameraManager != null) {
            if (mode != 1) {
                try {
                    this.mVivoCameraManager.setValue(TAG_CAMERA_SCENE, mode);
                } catch (Exception e) {
                    this.mVivoCameraManager = null;
                    return;
                }
            }
            if (mode < 64) {
                this.mVivoCameraManager.setValue(TAG_NEW_CAMERA_SCENE, 1);
            }
        }
    }

    public void setScanValue(int sceneId, int mode) {
        if (this.mVivoCameraManager == null) {
            this.mVivoCameraManager = VivoCameraManager.getInstance();
        }
        if (this.mVivoCameraManager != null) {
            try {
                this.mVivoCameraManager.setValue(sceneId, mode);
            } catch (Exception e) {
                this.mVivoCameraManager = null;
            }
        }
    }

    class SoftwareLockDBObserver extends ContentObserver {
        public SoftwareLockDBObserver(Handler handler) {
            super(handler);
        }

        public void observe() {
            try {
                VivoWechatScanImpl.this.mContentResolver.registerContentObserver(VivoWechatScanImpl.APP_LIST_CONTENT_URI, false, this, -1);
            } catch (Exception e) {
                VSlog.e(VivoWechatScanImpl.TAG, "cannot registerContentObserver ", e);
            }
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            super.onChange(selfChange);
            if (VivoWechatScanImpl.APP_LIST_CONTENT_URI.equals(uri)) {
                VivoWechatScanImpl.getEncryptApps(VivoWechatScanImpl.this.mContext);
                VSlog.i(VivoWechatScanImpl.TAG, "After SoftwareLockDBObserver detect the change,now mEncryptApps.size: " + VivoWechatScanImpl.mEncryptApps.size() + " mEncryptApps : " + VivoWechatScanImpl.mEncryptApps.toString());
            }
        }
    }

    public void startObserveSoftwareLockDB() {
        if (this.mSoftwareLockDBObserver == null) {
            this.mSoftwareLockDBObserver = new SoftwareLockDBObserver(UnifiedConfigThread.getHandler());
            this.mSoftwareLockDBObserver.observe();
        }
    }

    public static void getEncryptApps(Context context) {
        Cursor cursor = null;
        try {
            try {
                cursor = context.getContentResolver().query(APP_LIST_CONTENT_URI, new String[]{"packagename"}, "locked=?", new String[]{"1"}, null);
                if (cursor != null) {
                    synchronized (mEncryptApps) {
                        mEncryptApps.clear();
                        while (cursor.moveToNext()) {
                            int pkgNameIndex = cursor.getColumnIndex("packagename");
                            String pkgName = cursor.getString(pkgNameIndex);
                            mEncryptApps.add(pkgName);
                        }
                    }
                }
                if (cursor == null) {
                    return;
                }
            } catch (Exception e) {
                VSlog.e(TAG, "Failed to get the encryptapps ", e);
                if (cursor == null) {
                    return;
                }
            }
            cursor.close();
        } catch (Throwable th) {
            if (cursor != null) {
                cursor.close();
            }
            throw th;
        }
    }
}
