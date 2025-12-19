package com.vivo.services.vpivot.plugins;

import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.system.ErrnoException;
import android.system.Os;
import com.vivo.common.utils.VLog;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.vpivot.utils.PivotConfigManager;
import com.vivo.services.vpivot.utils.PivotConstant;
import com.vivo.services.vpivot.utils.PivotFile;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/* loaded from: classes.dex */
public class PivotActivity extends PivotBase {
    private static final int MSG_ACTIVITY_STARTER = 2;
    private static final int MSG_CAMERA_ACTION_CHANGE = 5;
    private static final int MSG_FOREGROUND_ACTIVITY_CHANGE = 1;
    private static final int MSG_VMET_THPOOL_START_RECLAIM = 3;
    private static final int MSG_VMET_THPOOL_STOP_RECLAIM = 4;
    private static PivotActivity mInstance;
    private static boolean mValidZramPlatform = true;
    private final AppManager mAppManager;
    private Handler mHandler;
    private Looper mLooper;
    private HandlerThread mWorkThread;
    private final String TAG = "VP_Activity";
    private final String BBK_LAUNCHER_NAME = "com.bbk.launcher2";
    private String mForeGroundPackage = null;
    private String mLastPkgName = null;
    private String mZramEnableConfig = null;
    private List<String> mZramBlackList = new ArrayList();
    private List<String> mVmetBlackList = new ArrayList();
    private boolean mIsLastPkgAntutu = false;
    private boolean mIsBenchAppChangeHugePageAlways = false;
    private final int VMET_RECLAIM_WAIT_TIME = 3000;

    public static final PivotActivity getInstance() {
        if (mInstance == null) {
            synchronized (PivotActivity.class) {
                if (mInstance == null) {
                    mInstance = new PivotActivity();
                }
            }
        }
        return mInstance;
    }

    private PivotActivity() {
        if (this.mZramBlackList.size() == 0) {
            this.mZramBlackList.add("com.android.camera");
        }
        if (this.mVmetBlackList.size() == 0) {
            this.mVmetBlackList.add("com.android.camera");
            this.mVmetBlackList.add("com.android.permissioncontroller");
        }
        String strSoc = SystemProperties.get("ro.soc.model", "");
        List<String> listZramNotValid = Arrays.asList(PivotConstant.ZRAM_NOT_SUPPORTED_SOC);
        if (listZramNotValid.contains(strSoc)) {
            mValidZramPlatform = false;
        }
        this.mAppManager = AppManager.getInstance();
    }

    public void initialize(Context context, Looper looper) {
        this.mLooper = looper;
        this.mHandler = new Handler(this.mLooper) { // from class: com.vivo.services.vpivot.plugins.PivotActivity.1
            @Override // android.os.Handler
            public void handleMessage(Message msg) throws ErrnoException {
                switch (msg.what) {
                    case 1:
                        PivotActivity.this.processForegroundActivityChange(msg.arg1, (String) msg.obj);
                        break;
                    case 2:
                        PivotActivity.this.processActivityStarter(msg.arg1, (String) msg.obj);
                        break;
                    case 3:
                        PivotActivity.this.processVmetThpoolStartReclaim();
                        break;
                    case 4:
                        PivotActivity.this.processVmetThpoolStopReclaim();
                        break;
                    case 5:
                        PivotActivity.this.processCameraActionChange(msg.arg1);
                        break;
                }
            }
        };
    }

    public void processEventZram(String strPkgName) {
        String strOperate = "1";
        if (strPkgName == null || !mValidZramPlatform) {
            return;
        }
        if (this.mZramEnableConfig != null && this.mZramEnableConfig.equals("0")) {
            if (this.DEBUG) {
                VLog.d("VP_Activity", "processEventZram: mZramEnable not enable");
            }
        } else if (this.mLastPkgName == null || !this.mLastPkgName.equals(strPkgName)) {
            List<String> strPkgBlackListALL = PivotConfigManager.getInstance().getGameSceneList();
            if (strPkgBlackListALL.contains(strPkgName) || this.mZramBlackList.contains(strPkgName)) {
                strOperate = "0";
            }
            if (this.DEBUG) {
                VLog.d("VP_Activity", "ALL = " + strPkgBlackListALL.toString() + ", pkg=" + strPkgName + ", oper=" + strOperate);
            }
            PivotFile.writeFile("/sys/block/zram0/zram_wb/enable", strOperate);
            this.mLastPkgName = strPkgName;
        }
    }

    public void setZramEnable(String str) {
        this.mZramEnableConfig = str;
        if (!this.DEBUG || str == null) {
            return;
        }
        VLog.d("VP_Activity", "setZramEnable = " + str);
    }

    public void processVmetReclaim(int pid, String strPkgName) throws ErrnoException {
        if (strPkgName == null || this.mVmetBlackList.contains(strPkgName)) {
            return;
        }
        try {
            if (this.DEBUG) {
                VLog.d("VP_Activity", "launcher_vmet_3s prctl 0x2345 0 0 1 0");
            }
            Os.prctl(144470, 0L, 0L, 1L, 0L);
        } catch (Exception e) {
            VLog.e("VP_Activity", "launcher prctl error ", e);
        }
    }

    public void processForegroundActivityChange(int isFore, String pkg) throws ErrnoException {
        if (isFore == 0 || pkg == null) {
            return;
        }
        if (PivotConstant.mUseVmet == 1) {
            if (pkg.equals("com.bbk.launcher2")) {
                if (this.DEBUG) {
                    VLog.d("VP_Activity", "in launcher: start reclaim delay");
                }
                sendMessageVMetThpoolStartReclaim();
                if (this.mForeGroundPackage != null && this.mForeGroundPackage.equals("com.android.camera")) {
                    try {
                        if (this.DEBUG) {
                            VLog.d("VP_Activity", "sys_camera_stop: 0x23456 0 0 5 0");
                        }
                        Os.prctl(144470, 0L, 0L, 5L, 0L);
                    } catch (Exception e) {
                        VLog.e("VP_Activity", "sys_camera_stop prclt error");
                    }
                } else {
                    try {
                        if (this.DEBUG) {
                            VLog.d("VP_Activity", "app_stop_prctl: 0x23456 0 0 6 0");
                        }
                        Os.prctl(144470, 0L, 0L, 6L, 0L);
                    } catch (Exception e2) {
                        VLog.e("VP_Activity", "app_stop_prclt error");
                    }
                }
            }
            this.mForeGroundPackage = pkg;
        }
        if (!pkg.equals("com.android.permissioncontroller")) {
            this.mForeGroundPackage = pkg;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void processVmetThpoolStartReclaim() throws ErrnoException {
        try {
            if (this.DEBUG) {
                VLog.d("VP_Activity", "vmet_reclaim_prctl: 0x23456 0 0 1 0");
            }
            Os.prctl(144470, 0L, 0L, 1L, 0L);
        } catch (Exception e) {
            VLog.e("VP_Activity", "vmet_reclaim prclt error");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void processVmetThpoolStopReclaim() throws ErrnoException {
        try {
            if (this.DEBUG) {
                VLog.d("VP_Activity", "stop vmet 0x23456 0 0 9 0");
            }
            Os.prctl(144470, 0L, 0L, 9L, 0L);
        } catch (Exception e) {
            VLog.e("VP_Activity", "stop vmet prctl error");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void processCameraActionChange(int prctl_num) throws ErrnoException {
        try {
            if (this.DEBUG) {
                VLog.d("VP_Activity", "hw_camera prctl 0x23456 0 0 " + prctl_num + " 0");
            }
            Os.prctl(144470, 0L, 0L, prctl_num, 0L);
        } catch (Exception e) {
            VLog.e("VP_Activity", "hw_camera prctl error");
        }
    }

    private void sendMessageVMetThpoolStartReclaim() {
        if (this.mHandler == null) {
            return;
        }
        this.mHandler.removeMessages(3);
        Message msg = this.mHandler.obtainMessage(3);
        this.mHandler.sendMessageDelayed(msg, 3000L);
    }

    private void sendMessageVMetThpoolStopReclaim() {
        if (this.mHandler == null) {
            return;
        }
        this.mHandler.removeMessages(3);
        Message msg = this.mHandler.obtainMessage(4);
        this.mHandler.sendMessage(msg);
    }

    public void processActivityStarter(int uid, String pkg) throws ErrnoException {
        if (pkg == null || pkg.equals("com.android.permissioncontroller")) {
            return;
        }
        if (pkg.equals("com.android.camera")) {
            try {
                if (this.DEBUG) {
                    VLog.d("VP_Activity", "sys_camera_start prctl 0x2345 0 0 2 0");
                }
                Os.prctl(144470, 0L, 0L, 2L, 0L);
            } catch (Exception e) {
                VLog.e("VP_Activity", "sys_camera prctl error ");
            }
            sendMessageVMetThpoolStopReclaim();
            return;
        }
        ProcessInfo proc = this.mAppManager.getProcessInfo(uid, pkg);
        if (proc != null && proc.mPid > 0) {
            if (this.mForeGroundPackage != null && this.mForeGroundPackage != pkg) {
                try {
                    if (this.DEBUG) {
                        VLog.d("VP_Activity", "hot_start_prctl 0x23456 0 0 8 0, pkg=" + pkg);
                    }
                    Os.prctl(144470, 0L, 0L, 8L, 0L);
                } catch (Exception e2) {
                    VLog.e("VP_Activity", "hot_start prctl error ");
                }
                sendMessageVMetThpoolStopReclaim();
                return;
            }
            return;
        }
        try {
            if (this.DEBUG) {
                VLog.d("VP_Activity", "cold_start_prctl 0x23456 0 0 7 0, pkg=" + pkg);
            }
            Os.prctl(144470, 0L, 0L, 7L, 0L);
        } catch (Exception e3) {
            VLog.e("VP_Activity", "cold start prctl error ");
        }
        sendMessageVMetThpoolStopReclaim();
    }

    public void sendMessageActivityChange(boolean z, String str) {
        if (str == null || this.mHandler == null) {
            return;
        }
        Message messageObtainMessage = this.mHandler.obtainMessage(1);
        messageObtainMessage.arg1 = z ? 1 : 0;
        messageObtainMessage.obj = str;
        this.mHandler.sendMessage(messageObtainMessage);
    }

    public void sendMessageActivityStart(int uid, String processName) {
        if (processName == null || this.mHandler == null) {
            return;
        }
        Message msg = this.mHandler.obtainMessage(2);
        msg.arg1 = uid;
        msg.obj = processName;
        this.mHandler.sendMessage(msg);
    }

    public void sendMessageCameraActionChange(String strAction) {
        int prctl_num;
        if (strAction == null || this.mHandler == null || this.mForeGroundPackage == null) {
            return;
        }
        if (this.DEBUG) {
            VLog.d("VP_Activity", "forePkg=" + this.mForeGroundPackage + ", change_action=" + strAction);
        }
        if (this.mForeGroundPackage.equals("com.android.camera")) {
            return;
        }
        if (strAction.equals("open")) {
            prctl_num = 3;
        } else {
            prctl_num = 4;
        }
        Message msg = this.mHandler.obtainMessage(5);
        msg.arg1 = prctl_num;
        this.mHandler.sendMessage(msg);
    }
}
