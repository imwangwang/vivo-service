package com.vivo.services.vpivot.plugins;

import android.content.ComponentName;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.Trace;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.WindowManagerPolicyConstants;
import com.android.server.LocalServices;
import com.android.server.display.color.displayenhance.MTKMFRCController;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.ActivityTaskManagerInternal;
import com.android.server.wm.WindowManagerService;
import com.vivo.common.utils.VLog;
import com.vivo.services.qos.util.DeviceUtils;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.vpivot.PivotJniHandler;
import com.vivo.services.vpivot.utils.PivotConstant;
import com.vivo.services.vpivot.utils.PivotFile;
import com.vivo.services.vpivot.utils.PivotShell;
import java.util.LinkedList;
import java.util.Objects;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;

/* loaded from: classes.dex */
public class PivotZcache extends PivotBase {
    private static final int ACTIVITY_BACKGROUND = 0;
    private static final int ACTIVITY_FOREGROUND = 1;
    private static final int[] LIMIT_PARA_SUPER_CORES = {1082130432, 4095, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_1, 4095, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_2, 4095, 1082130944, 4095};
    private static final int MSG_ACTIVITY_STATE_CHANGE = 4;
    private static final int MSG_IOCTL_START_VMET = 2;
    private static final int MSG_IOCTL_START_VMET_DELAY_TIME = 3000;
    private static final int MSG_MM_FOREGROUND_STATE_CHANGE = 1;
    private static final int MSG_QOS_SCENE_CHANGE = 3;
    private static final int MSG_STATE_CHANGE_DELAY_TIME = 300;
    private static final int MSG_TENCENT_MM_SET_PRIO = 5;
    private static final int MSG_TENCENT_MM_UNSET_PRIO = 6;
    private static final int TIME_SUPER_CORE_MAX_FREQ = 9000;
    public static final String ZCACHE_DEV_PATH = "/dev/vivo_mem_scene";
    public static final int ZCACHE_IOCTL_TYPE = 112;
    private static volatile PivotZcache sInstance;
    private Handler mHandler;
    private AbsVivoPerfManager mPerfGlobalLimit;
    private Thread mTencentMmThread;
    private final String TAG = "VP_ZCache";
    private boolean mZcacheEnable = true;
    private boolean mIsPlatformQcom = DeviceUtils.isQCOM();
    private int mZcacheFd = -1;
    private int mMmPid = -1;
    private int mNavigateMode = 0;
    private int mFoldMode = -1;
    private int mRotationMode = -1;
    private int mResolutionWidth = 0;
    private int mResolutionHeight = 0;
    private String mForeGroundPackage = null;
    private String mForeGroundActivity = null;
    private String mForeGroundPackageFromStartActivity = null;
    private LinkedList<TencentMmCmd> mCmds = new LinkedList<>();
    private WindowManagerPolicyConstants.PointerEventListener mPointerEventListener = new WindowManagerPolicyConstants.PointerEventListener() { // from class: com.vivo.services.vpivot.plugins.PivotZcache.3
        public void onPointerEvent(MotionEvent motionEvent) {
            if (!PivotZcache.this.mZcacheEnable || motionEvent.getActionMasked() != 0 || PivotConstant.IS_TABLET) {
                return;
            }
            float x = motionEvent.getX(0);
            float y = motionEvent.getY(0);
            if (!TextUtils.equals(PivotZcache.this.mForeGroundActivity, "com.tencent.mm.ui.LauncherUI") && !TextUtils.equals(PivotZcache.this.mForeGroundActivity, "com.tencent.mm/.ui.LauncherUI") && !TextUtils.equals(PivotZcache.this.mForeGroundActivity, "com.tencent.mm.ui.chatting.ChattingUI")) {
                return;
            }
            if (PivotZcache.this.DEBUG) {
                VLog.d("VP_ZCache", "fore=" + PivotZcache.this.mForeGroundActivity + ", (" + x + " " + y + "), nav=" + PivotZcache.this.mNavigateMode + ", fold=" + PivotZcache.this.mFoldMode + ", rot=" + PivotZcache.this.mRotationMode + ", (" + PivotZcache.this.mResolutionWidth + "x" + PivotZcache.this.mResolutionHeight + ")");
            }
            try {
                if (PivotZcache.this.mFoldMode == -1) {
                    if (PivotZcache.this.mResolutionWidth == 1440 && PivotZcache.this.mResolutionHeight == 3200) {
                        if (x > 1030.0d && x < 1444.0d && y > 371.0d && y < 508.0d) {
                            PivotZcache.this.processTencentMMInputEvent(x, y);
                            return;
                        }
                        return;
                    }
                    if (x > 750.0d && x < 1260.0d && y > 287.0d && y < 476.0d) {
                        PivotZcache.this.processTencentMMInputEvent(x, y);
                        return;
                    }
                    return;
                }
                if ((PivotZcache.this.mResolutionWidth == 1080 && PivotZcache.this.mResolutionHeight == 2520) || (PivotZcache.this.mResolutionWidth == 1916 && PivotZcache.this.mResolutionHeight == 2160)) {
                    PivotZcache.this.processTencentInputSmallResolution(x, y);
                } else {
                    PivotZcache.this.processTencentInputDefault(x, y);
                }
            } catch (Exception e) {
            }
        }
    };
    private AppManager mAppManager = AppManager.getInstance();
    private ActivityTaskManagerInternal mActivityTaskManagerInternal = (ActivityTaskManagerInternal) LocalServices.getService(ActivityTaskManagerInternal.class);

    public static PivotZcache getInstance() {
        if (sInstance == null) {
            synchronized (PivotZcache.class) {
                if (sInstance == null) {
                    sInstance = new PivotZcache();
                }
            }
        }
        return sInstance;
    }

    private PivotZcache() {
    }

    public void initialize(Context context, Looper looper) {
        if (this.DEBUG) {
            VLog.d("VP_ZCache", "initialize " + this.mZcacheEnable);
        }
        try {
            this.mPerfGlobalLimit = ((VivoFrameworkFactory) Objects.requireNonNull(VivoFrameworkFactory.getFrameworkFactoryImpl())).getVivoPerfManager((Context) null);
            WindowManagerService wms = ServiceManager.getService("window");
            if (wms != null) {
                wms.registerPointerEventListener(this.mPointerEventListener, 0);
            }
        } catch (Exception e) {
            VLog.e("VP_ZCache", "register input_hook error");
        }
        this.mHandler = new Handler(looper) { // from class: com.vivo.services.vpivot.plugins.PivotZcache.1
            @Override // android.os.Handler
            public void handleMessage(Message msg) throws RemoteException {
                super.handleMessage(msg);
                switch (msg.what) {
                    case 1:
                        TencentMmCmd cmd = (TencentMmCmd) msg.obj;
                        PivotZcache.this.handleMmMessage(cmd);
                        break;
                    case 2:
                        PivotJniHandler.sendIoctl(PivotZcache.this.getZcacheFd(), 112, 1);
                        break;
                    case 3:
                        Bundle bundle = msg.getData();
                        PivotZcache.this.processQosScene(bundle);
                        break;
                    case 4:
                        String processName = (String) msg.obj;
                        int activityState = msg.arg1;
                        PivotZcache.this.handleActivityChangedIoctl(activityState == 1, processName);
                        break;
                    case 5:
                        if (PivotZcache.this.DEBUG) {
                            Trace.traceBegin(64L, "check_tencent_mm_pivot");
                        }
                        if (PivotZcache.this.mIsPlatformQcom) {
                            VLog.d("VP_ZCache", "qcom: set pivot prio");
                            PivotZcache.this.mPerfGlobalLimit.perfLockAcquire(PivotZcache.TIME_SUPER_CORE_MAX_FREQ, PivotZcache.LIMIT_PARA_SUPER_CORES);
                        } else {
                            VLog.d("VP_ZCache", "set pivot prio");
                        }
                        PivotShell.setCoreCtlType(0);
                        PivotFile.writeFile("/sys/zcache/bindcore", "7 7 " + String.valueOf(PivotZcache.this.mMmPid));
                        PivotZcache.this.mHandler.sendMessageDelayed(PivotZcache.this.mHandler.obtainMessage(6), 9000L);
                        if (PivotZcache.this.DEBUG) {
                            Trace.traceEnd(64L);
                            break;
                        }
                        break;
                    case 6:
                        VLog.d("VP_ZCache", "unset pivot prio");
                        PivotFile.writeFile("/sys/zcache/bindcore", "0 7 " + String.valueOf(PivotZcache.this.mMmPid));
                        PivotShell.setCoreCtlType(1);
                        break;
                }
            }
        };
        this.mTencentMmThread = new Thread(new Runnable() { // from class: com.vivo.services.vpivot.plugins.PivotZcache.2
            @Override // java.lang.Runnable
            public void run() {
                while (true) {
                    synchronized (PivotZcache.this.mCmds) {
                        while (PivotZcache.this.mCmds.isEmpty()) {
                            try {
                                PivotZcache.this.mCmds.wait();
                            } catch (InterruptedException e2) {
                                VLog.e("VP_ZCache", "mTencentMmThread interrupted", e2);
                            }
                        }
                        TencentMmCmd cmd = (TencentMmCmd) PivotZcache.this.mCmds.remove();
                        if (cmd != null) {
                            PivotZcache.this.handleZcacheMm(cmd);
                        }
                    }
                }
            }
        }, "zcache_mm");
        this.mTencentMmThread.start();
    }

    public void setNavigationMode(int navigationMode) {
        this.mNavigateMode = navigationMode;
    }

    public void setFoldMode(int foldMode) {
        this.mFoldMode = foldMode;
    }

    public void setResolution(int width, int height) {
        this.mResolutionWidth = width;
        this.mResolutionHeight = height;
    }

    public void setRotationMode(int rotationMode) {
        this.mRotationMode = rotationMode;
    }

    public void setZcacheSwitch(String str) {
        if (str == null) {
            return;
        }
        if (str.equals("0")) {
            this.mZcacheEnable = false;
            PivotFile.writeFile("/sys/zcache/stored_enable", "0");
        } else {
            this.mZcacheEnable = true;
            PivotFile.writeFile("/sys/zcache/stored_enable", "1");
        }
        if (this.DEBUG) {
            VLog.d("VP_ZCache", "setStr=" + str + ", mZcacheEnable=" + this.mZcacheEnable);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleZcacheMm(TencentMmCmd cmd) {
        PivotFile.writeFile("/sys/zcache/prio", cmd.mPid + " " + cmd.mType);
    }

    public void onActivityChanged(int pid, boolean foreground, String processName, ComponentName cpn) {
        if (!this.mZcacheEnable || this.mHandler == null || this.mTencentMmThread == null || TextUtils.equals(processName, "com.android.permissioncontroller")) {
            return;
        }
        sendToTencentMm(pid, foreground, processName);
        sendToActivityChangedIoctl(foreground, processName, cpn);
    }

    public void onActivityStart(int uid, String processName, String activityName) {
        if (!this.mZcacheEnable || this.mHandler == null || this.mTencentMmThread == null) {
            return;
        }
        if (activityName != null) {
            this.mForeGroundActivity = activityName;
        }
        handleActivityStartIoctl(uid, processName);
    }

    public void onCameraActionChanged(int cmd) {
        if (!this.mZcacheEnable || this.mHandler == null || this.mTencentMmThread == null) {
            return;
        }
        if (this.DEBUG) {
            VLog.d("VP_ZCache", "forePkg=" + this.mForeGroundPackage + ", change_action=" + cmd);
        }
        if (TextUtils.equals(this.mForeGroundPackage, "com.android.camera")) {
            return;
        }
        zcacheIoctl(cmd);
    }

    public void sendMessageQosScene(Bundle bundle) {
        Message msg;
        if (this.mZcacheEnable && bundle != null && this.mHandler != null && this.mTencentMmThread != null && (msg = this.mHandler.obtainMessage(3)) != null) {
            msg.setData(bundle);
            this.mHandler.sendMessage(msg);
        }
    }

    private void sendToTencentMm(int i, boolean z, String str) {
        if (!TextUtils.equals(str, "com.tencent.mm")) {
            return;
        }
        if (this.DEBUG) {
            VLog.d("VP_ZCache", "sendToTencentMm pid = " + i + ", foreground " + z);
        }
        if (z && TextUtils.equals("com.tencent.mm", str)) {
            this.mMmPid = i;
            VLog.d("VP_ZCache", "taskset_mm_pid = " + i + ", foreground " + z);
        }
        TencentMmCmd tencentMmCmd = new TencentMmCmd(i, z ? 1 : 0);
        this.mHandler.removeMessages(1);
        Message messageObtainMessage = this.mHandler.obtainMessage();
        messageObtainMessage.what = 1;
        messageObtainMessage.obj = tencentMmCmd;
        this.mHandler.sendMessageDelayed(messageObtainMessage, 300L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleMmMessage(TencentMmCmd cmd) {
        if (cmd == null) {
            VLog.e("VP_ZCache", "cmd  == null");
            return;
        }
        synchronized (this.mCmds) {
            this.mCmds.add(cmd);
            this.mCmds.notify();
        }
    }

    private void sendToActivityChangedIoctl(boolean z, String str, ComponentName componentName) {
        if (this.mHandler == null || !z || TextUtils.isEmpty(str)) {
            return;
        }
        if (componentName != null) {
            this.mForeGroundActivity = componentName.getClassName();
        }
        Message messageObtainMessage = this.mHandler.obtainMessage();
        messageObtainMessage.what = 4;
        messageObtainMessage.arg1 = z ? 1 : 0;
        messageObtainMessage.obj = str;
        this.mHandler.removeMessages(4);
        this.mHandler.sendMessage(messageObtainMessage);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleActivityChangedIoctl(boolean foreground, String processName) throws RemoteException {
        if (!foreground || TextUtils.isEmpty(processName)) {
            return;
        }
        if (PivotConstant.isLauncher(processName)) {
            if (this.DEBUG) {
                VLog.d("VP_ZCache", "in launcher: start reclaim delay");
            }
            this.mForeGroundPackageFromStartActivity = processName;
            zcacheIoctl(1);
            if (TextUtils.equals(this.mForeGroundPackage, "com.android.camera")) {
                if (this.DEBUG) {
                    VLog.d("VP_ZCache", "system camera quit");
                }
                zcacheIoctl(5);
            } else {
                if (this.DEBUG) {
                    VLog.d("VP_ZCache", "other app quit");
                }
                zcacheIoctl(6);
            }
        }
        for (String benchPkg : PivotConstant.BENCH_APP_LIST) {
            if (processName.contains(benchPkg)) {
                PivotShell.setZcacheShrinkType();
                if (this.DEBUG) {
                    VLog.d("VP_ZCache", "processEventAntutu");
                    return;
                }
                return;
            }
        }
        this.mForeGroundPackage = processName;
    }

    private void handleActivityStartIoctl(int uid, String processName) {
        if (TextUtils.isEmpty(processName) || TextUtils.equals(processName, "com.android.permissioncontroller")) {
            return;
        }
        if (PivotConstant.isLauncher(processName)) {
            this.mForeGroundPackageFromStartActivity = processName;
            return;
        }
        if (TextUtils.equals("com.android.camera", processName)) {
            if (this.DEBUG) {
                VLog.d("VP_ZCache", "camera start and stop vmet");
            }
            zcacheIoctl(2);
        } else {
            ProcessInfo proc = this.mAppManager.getProcessInfo(uid, processName);
            if (proc != null && proc.mPid > 0 && proc.hasShownUi()) {
                if (TextUtils.equals(processName, this.mForeGroundPackageFromStartActivity)) {
                    return;
                }
                zcacheIoctl(8);
                if (this.DEBUG) {
                    VLog.d("VP_ZCache", "hot_start  pkg=" + processName);
                }
            } else {
                if (this.DEBUG) {
                    VLog.d("VP_ZCache", "cold_start  pkg=" + processName);
                }
                zcacheIoctl(7);
                shrinkAppColdStart(processName);
            }
        }
        zcacheIoctl(9);
        this.mForeGroundPackageFromStartActivity = processName;
    }

    private static void shrinkAppColdStart(String processName) {
        if (TextUtils.equals(processName, "com.tencent.mm") || TextUtils.equals(processName, PivotConstant.PKG_TAOBAO) || TextUtils.equals(processName, PivotConstant.PKG_DOUYIN) || TextUtils.equals(processName, PivotConstant.PKG_IQIYI) || TextUtils.equals(processName, PivotConstant.PKG_WEIBO) || TextUtils.equals(processName, PivotConstant.PKG_AI_COPILOT)) {
            PivotFile.writeFile("/sys/zcache/shrink", "2 12800");
        }
    }

    void processQosScene(Bundle bundle) {
        int sceneId = bundle.getInt("sceneId");
        if (sceneId != 1) {
            return;
        }
        String pkg = bundle.getString("pkg");
        if (pkg == null) {
            VLog.e("VP_ZCache", "processQosScene() return, pkg=NULL");
            return;
        }
        if (TextUtils.equals(pkg, "com.tencent.mm")) {
            ActivityRecord topActivityRecord = this.mActivityTaskManagerInternal.getTopActivityRecord();
            if (topActivityRecord == null) {
                VLog.e("VP_ZCache", "processQosScene() return, topActivity=NULL");
                return;
            }
            ComponentName topActivity = topActivityRecord.mActivityComponent;
            if (topActivity != null) {
                this.mForeGroundActivity = topActivity.getClassName();
                VLog.d("VP_ZCache", "change mForeGroundActivity=" + this.mForeGroundActivity);
            }
        }
    }

    private void zcacheIoctl(int cmd) {
        switch (cmd) {
            case 1:
                if (this.mHandler != null) {
                    this.mHandler.removeMessages(2);
                    this.mHandler.sendEmptyMessageDelayed(2, 3000L);
                    return;
                }
                return;
            case 9:
                if (this.mHandler != null) {
                    this.mHandler.removeMessages(2);
                    break;
                }
                break;
        }
        PivotJniHandler.sendIoctl(getZcacheFd(), 112, cmd);
    }

    public int getZcacheFd() {
        if (this.mZcacheFd > 0) {
            return this.mZcacheFd;
        }
        try {
            this.mZcacheFd = PivotJniHandler.openDevice(ZCACHE_DEV_PATH);
        } catch (Exception exception) {
            VLog.e("VP_ZCache", "getZcacheFd error ", exception);
        }
        return this.mZcacheFd;
    }

    public int closeZcacheFd() {
        if (this.mZcacheFd < 0) {
            VLog.d("VP_ZCache", "fd not open ");
            return -1;
        }
        try {
            int result = PivotJniHandler.closeDevice(this.mZcacheFd);
            return result;
        } catch (Exception exception) {
            VLog.e("VP_ZCache", "closeDevice error ", exception);
            return -1;
        }
    }

    private static class TencentMmCmd {
        private int mPid;
        private int mType;

        public TencentMmCmd(int pid, int type) {
            this.mPid = pid;
            this.mType = type;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void processTencentMMInputEvent(float x, float y) {
        if (this.mHandler == null) {
            return;
        }
        if (this.DEBUG) {
            VLog.d("VP_ZCache", "final change, x=" + x + ", y=" + y + ", pid=" + this.mMmPid);
        }
        this.mHandler.removeMessages(5);
        this.mHandler.removeMessages(6);
        this.mHandler.sendMessage(this.mHandler.obtainMessage(5));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void processTencentInputSmallResolution(float x, float y) {
        if (this.mFoldMode == 1) {
            VLog.d("VP_ZCache", "x=" + x + "y=" + y);
            if (x > 756.0d && x < 1080.0d && y > 272.0d && y < 380.0d) {
                processTencentMMInputEvent(x, y);
                return;
            }
            return;
        }
        VLog.d("VP_ZCache", "x=" + x + "y=" + y);
        if (this.mRotationMode == 0) {
            if (x > 1585.0d && x < 1916.0d && y > 272.0d && y < 380.0d) {
                processTencentMMInputEvent(x, y);
                return;
            }
            return;
        }
        if (this.mRotationMode == 1) {
            if (x > 1829.0d && x < 2160.0d && y > 272.0d && y < 380.0d) {
                processTencentMMInputEvent(x, y);
                return;
            }
            return;
        }
        if (this.mRotationMode == 3 && x > 1829.0d && x < 2160.0d && y > 272.0d && y < 380.0d) {
            processTencentMMInputEvent(x, y);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void processTencentInputDefault(float x, float y) {
        if (this.mFoldMode == 1) {
            VLog.d("VP_ZCache", "x=" + x + "y=" + y);
            if (x > 817.0d && x < 1172.0d && y > 312.0d && y < 429.0d) {
                processTencentMMInputEvent(x, y);
                return;
            }
            return;
        }
        VLog.d("VP_ZCache", "x=" + x + "y=" + y);
        if (this.mRotationMode == 0) {
            if (x > 1850.0d && x < 2200.0d && y > 371.0d && y < 508.0d) {
                processTencentMMInputEvent(x, y);
                return;
            }
            return;
        }
        if (this.mRotationMode == 1) {
            if (x > 2125.0d && x < 2480.0d && y > 312.0d && y < 429.0d) {
                processTencentMMInputEvent(x, y);
                return;
            }
            return;
        }
        if (this.mRotationMode == 3 && x > 2125.0d && x < 2480.0d && y > 312.0d && y < 429.0d) {
            processTencentMMInputEvent(x, y);
        }
    }
}
