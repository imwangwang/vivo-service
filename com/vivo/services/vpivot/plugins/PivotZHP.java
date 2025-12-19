package com.vivo.services.vpivot.plugins;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.system.ErrnoException;
import android.system.Os;
import android.text.TextUtils;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.display.common.config.LcmContext;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.vivo.common.utils.VLog;
import com.vivo.services.autorecover.SystemAutoRecoverService;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.vpivot.utils.PivotConstant;
import com.vivo.services.vpivot.utils.PivotFile;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.ArrayList;
import java.util.List;

/* loaded from: classes.dex */
public class PivotZHP extends PivotBase {
    private static final int APP_BACKGROUND_DELAY = 2000;
    private static final int APP_PAUSE_BEGIN = 5;
    private static final int APP_PAUSE_END = 4;
    private static final int CHANGE_CHECK_MODE_DELAY = 120000;
    private static final int CHECK_CLEAR_FULL_AND_DYNAMIC = 0;
    private static final int CHECK_MODE_CHARGING_STATUS = 16;
    private static final int CHECK_MODE_DYNAMIC = 4;
    private static final int CHECK_MODE_FULL = 1;
    private static final int CHECK_MODE_PID = 2;
    private static final int CHECK_MODE_SKIP_BIG_VA = 8;
    private static final int CHECK_SET_DYNAMIC = 1;
    private static final int MSG_APP_BACKGROUND = 4;
    private static final int MSG_CHANGE_CHECK_MODE = 5;
    private static final int MSG_PROCESS_CHANGE = 3;
    private static final int MSG_QOS_SCENE = 6;
    private static final int MSG_SCREEN_OFF = 2;
    private static final int MSG_SCREEN_ON = 1;
    private static final int PAUSE_BEGIN = 1;
    private static final int PAUSE_END = 0;
    private static final int PAUSE_SLEEP = 2;
    private static final int PAUSE_TEMP_STATE = 3;
    private static final int SCREEN_STATUS_DELAY = 30000;
    private static final String ZHP_FOREGROUND_PROCESS_PATH = "/sys/block/zram0/zhp/fg_uid";
    private static final String ZHP_MODE_PATH = "/sys/block/zram0/zhp/zhpd_mode";
    private static final String ZHP_PAUSE_PATH = "/sys/block/zram0/zhp/zhpd_pause";
    private static PivotZHP mInstance;
    private ActivityManager mActivityManager;
    private Context mContext;
    private Handler mHandler;
    private Looper mLooper;
    private boolean mZhpValid;
    private final String TAG = "VP_ZHP";
    private String mForegroundPkg = "unknown";
    private int mLastCheckMode = 1;
    private boolean mIsScreenOn = true;
    private int mIsEnableZHP2 = -1;
    private boolean mIsCharging = false;
    private boolean mLastIsCharging = false;
    private boolean mBootCompleted5 = false;
    private boolean mFirstInitSuccess = false;
    private List<Integer> mPidsInSameApp = new ArrayList();

    @Retention(RetentionPolicy.SOURCE)
    @interface PAUSE_STATUS {
    }

    private PivotZHP() {
    }

    public static final PivotZHP getInstance() {
        if (mInstance == null) {
            synchronized (PivotZHP.class) {
                if (mInstance == null) {
                    mInstance = new PivotZHP();
                }
            }
        }
        return mInstance;
    }

    public void initialize(Context context, Looper looper) {
        if (!isZHPEnable()) {
            VLog.d("VP_ZHP", "no zhp  node");
            this.mFirstInitSuccess = false;
            this.mIsEnableZHP2 = -1;
            return;
        }
        this.mFirstInitSuccess = true;
        HandlerThread workThread = new HandlerThread("VivoPivotZHP");
        workThread.start();
        this.mLooper = workThread.getLooper();
        this.mContext = context;
        this.mHandler = new Handler(this.mLooper) { // from class: com.vivo.services.vpivot.plugins.PivotZHP.1
            @Override // android.os.Handler
            public void handleMessage(Message msg) {
                switch (msg.what) {
                    case 1:
                        String curPowerModeState = SystemProperties.get("sys.super_power_save", SystemAutoRecoverService.VALUE_SWITCH_OFF);
                        VLog.d("VP_ZHP", "MSG_SCREEN_ON curPowerState  = " + curPowerModeState);
                        if (TextUtils.equals(SystemAutoRecoverService.VALUE_SWITCH_OFF, curPowerModeState)) {
                            PivotZHP.this.setZhpPauseState(0);
                            break;
                        }
                        break;
                    case 2:
                        VLog.i("VP_ZHP", "MSG_SCREEN_OFF");
                        PivotZHP.this.setZhpPauseState(1);
                        break;
                    case 3:
                        int foregroundUid = msg.arg1;
                        PivotFile.writeFile(PivotZHP.ZHP_FOREGROUND_PROCESS_PATH, String.valueOf(foregroundUid));
                        PivotZHP.this.setZhpPauseState(2);
                        break;
                    case 4:
                        String pkgName = (String) msg.obj;
                        int uid = msg.arg1;
                        PivotZHP.this.checkAppsZhp(pkgName, uid);
                        break;
                    case 5:
                        int newMode = msg.arg1;
                        PivotZHP.this.changeCheckMode(newMode);
                        break;
                    case 6:
                        Bundle bundle = msg.getData();
                        PivotZHP.this.processQosScene(bundle);
                        break;
                }
            }
        };
        this.mActivityManager = (ActivityManager) this.mContext.getSystemService(VivoFirewall.TYPE_ACTIVITY);
        if (!this.mIsScreenOn) {
            VLog.d("VP_ZHP", "init is later than screen off");
            this.mHandler.sendEmptyMessageDelayed(2, VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
        }
    }

    public void processEvent(String strWhat) {
        this.mIsScreenOn = TextUtils.equals(strWhat, "screen_on");
        if (this.mHandler == null || this.mContext == null) {
            return;
        }
        this.mHandler.removeMessages(1);
        this.mHandler.removeMessages(2);
        if (TextUtils.equals(strWhat, "screen_on")) {
            this.mHandler.sendEmptyMessageDelayed(1, VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
        } else if (TextUtils.equals(strWhat, "screen_off")) {
            this.mHandler.sendEmptyMessageDelayed(2, VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
        }
    }

    public void onActivitiesChanged(int pid, int uid, String packageName, String processName, boolean foreground) {
        if (this.DEBUG) {
            VLog.d("VP_ZHP", "onActivitiesChanged  processName = " + processName + " , packageName =  " + packageName + " ,  mLastForegroundPkg = " + this.mForegroundPkg + " , foreground = " + foreground);
        }
        if (this.mHandler == null || this.mContext == null) {
            return;
        }
        if (!foreground) {
            if (this.DEBUG) {
                VLog.d("VP_ZHP", "onActivitiesChanged  come to background processName = " + processName + " , pid = " + pid);
            }
            if (PivotConstant.isLauncher(processName)) {
                VLog.d("VP_ZHP", "launcher background");
                return;
            }
            if (this.mHandler.hasEqualMessages(4, packageName)) {
                this.mHandler.removeEqualMessages(4, packageName);
                if (this.DEBUG) {
                    VLog.d("VP_ZHP", "hasEqualMessages  packageName = " + packageName);
                }
            }
            Message message = Message.obtain();
            message.obj = packageName;
            message.what = 4;
            message.arg1 = uid;
            this.mHandler.sendMessageDelayed(message, VivoNetEvolve.RETRY_INTERVAL_UNIT);
            return;
        }
        if (TextUtils.equals(processName, this.mForegroundPkg)) {
            if (this.DEBUG) {
                VLog.d("VP_ZHP", "onActivitiesChanged  same process");
                return;
            }
            return;
        }
        changeCheckModeAppChanged();
        this.mForegroundPkg = processName;
        if (PivotConstant.isLauncher(processName)) {
            if (this.DEBUG) {
                VLog.d("VP_ZHP", "do nothing since come back to launcher");
            }
        } else {
            this.mHandler.removeMessages(3);
            Message message2 = this.mHandler.obtainMessage(3);
            message2.arg1 = uid;
            this.mHandler.sendMessage(message2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkAppsZhp(String pkgName, int uid) {
        if (!this.mIsScreenOn) {
            if (this.DEBUG) {
                VLog.d("VP_ZHP", "checkAppsZhp  screen off");
                return;
            }
            return;
        }
        List<ActivityManager.RunningAppProcessInfo> runningAppProcesses = this.mActivityManager.getRunningAppProcesses();
        this.mPidsInSameApp.clear();
        for (ActivityManager.RunningAppProcessInfo processInfo : runningAppProcesses) {
            if (uid == processInfo.uid && processInfo.processName.contains(pkgName)) {
                if (processInfo.importance == 100 || processInfo.importance == 200) {
                    VLog.d("VP_ZHP", "processInfo foreground pkgName = " + pkgName);
                    this.mPidsInSameApp.clear();
                    break;
                }
                this.mPidsInSameApp.add(Integer.valueOf(processInfo.pid));
            }
        }
        if (this.DEBUG) {
            VLog.d("VP_ZHP", "getAllPidsInSameApp pkgName = " + pkgName + " , pids=  " + this.mPidsInSameApp.toString());
        }
        for (int index = 0; index < this.mPidsInSameApp.size(); index++) {
            final int pid = this.mPidsInSameApp.get(index).intValue();
            this.mHandler.postDelayed(new Runnable() { // from class: com.vivo.services.vpivot.plugins.PivotZHP$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    PivotFile.writeFile("/sys/block/zram0/zhp/check", String.valueOf(pid));
                }
            }, index * 100);
        }
    }

    private void changeCheckModeAppChanged() {
        directSetDynamicCheck();
        sendMessageChangeCheckMode(0);
    }

    private void directSetDynamicCheck() {
        if (1 == this.mLastCheckMode) {
            return;
        }
        changeCheckMode(1);
    }

    private void sendMessageChangeCheckMode(int newMode) {
        this.mHandler.removeMessages(5);
        if (newMode == this.mLastCheckMode) {
            return;
        }
        if (newMode == 0 && !this.mBootCompleted5) {
            if (this.DEBUG) {
                VLog.d("VP_ZHP", "not receiver boot completed5 broadcast , do not destroy first full zhp check");
            }
        } else {
            Message message = Message.obtain();
            message.what = 5;
            message.arg1 = newMode;
            this.mHandler.sendMessageDelayed(message, newMode == 0 ? 120000L : 0L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void changeCheckMode(int newMode) {
        int zhpdNewMode;
        if (this.mIsCharging && newMode == 0 && !isDebugCharging()) {
            VLog.d("VP_ZHP", "charging do not need clear mode");
            return;
        }
        int curmode = getCurZhpdMode();
        if ((curmode & 4) == 0 && newMode == 0) {
            VLog.d("VP_ZHP", "do not clear mode in debug status, curmode = " + curmode);
            return;
        }
        if (newMode == 0) {
            zhpdNewMode = curmode & (-6);
        } else {
            zhpdNewMode = curmode | 4;
        }
        boolean result = PivotFile.writeFile(ZHP_MODE_PATH, String.valueOf(zhpdNewMode));
        this.mLastCheckMode = newMode;
        VLog.i("VP_ZHP", "changeCheckMode  oldMode = " + curmode + ", write result = " + result + ",  newMode = " + zhpdNewMode);
    }

    private int getCurZhpdMode() {
        String pathString = PivotFile.readFile(ZHP_MODE_PATH);
        if (TextUtils.isEmpty(pathString)) {
            VLog.e("VP_ZHP", "read file is null");
            return 0;
        }
        String[] arr_line = pathString.split("\n");
        if (arr_line == null || arr_line.length < 1) {
            VLog.e("VP_ZHP", "read file arr_line == null || arr_line.length < 1");
            return 0;
        }
        String curMode = arr_line[1];
        if (TextUtils.isEmpty(curMode) && curMode.length() < 3) {
            VLog.e("VP_ZHP", "read file curMode is illegal");
            return 0;
        }
        return Integer.parseInt(curMode.substring(2), 16);
    }

    public void bootCompleted5() {
        if (this.mHandler == null || this.mContext == null) {
            return;
        }
        this.mBootCompleted5 = true;
        String curPowerModeState = SystemProperties.get("sys.super_power_save", SystemAutoRecoverService.VALUE_SWITCH_OFF);
        VLog.d("VP_ZHP", "bootCompleted5 curPowerState  = " + curPowerModeState + " , mForegroundPkg = " + this.mForegroundPkg);
        if (TextUtils.equals("on", curPowerModeState)) {
            setZhpPauseState(1);
        }
        sendMessageChangeCheckMode(0);
    }

    public void batteryStatusChange(int status) {
        if (this.mHandler == null || this.mContext == null) {
            return;
        }
        if (this.DEBUG) {
            VLog.d("VP_ZHP", "batteryStatusChange status = " + status);
        }
        this.mLastIsCharging = this.mIsCharging;
        this.mIsCharging = status == 2 || status == 5;
        checkIfNeedSetChargeStatus();
    }

    private void checkIfNeedSetChargeStatus() {
        int newMode;
        if (this.mIsCharging == this.mLastIsCharging) {
            VLog.d("VP_ZHP", "charging status not change");
            return;
        }
        int curMode = getCurZhpdMode();
        if (this.mIsCharging) {
            newMode = curMode | 16;
        } else {
            newMode = curMode & (-17);
        }
        PivotFile.writeFile(ZHP_MODE_PATH, String.valueOf(newMode));
        VLog.i("VP_ZHP", "checkIfNeedSetChargeStatus lastMode = " + curMode + " , new Mode = " + newMode);
    }

    private boolean isDebugCharging() {
        int debugStatus = SystemProperties.getInt("persist.sys.zhp.charging.debug", 0);
        if (this.DEBUG) {
            VLog.d("VP_ZHP", "isDebugCharging = " + debugStatus);
        }
        return debugStatus == 1;
    }

    public void sendMessageQosScene(Bundle bundle) {
        if (this.mHandler == null || this.mContext == null || this.mIsEnableZHP2 == 0) {
            return;
        }
        this.mHandler.removeMessages(6);
        Message message = this.mHandler.obtainMessage(6);
        message.setData(bundle);
        this.mHandler.sendMessage(message);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void processQosScene(Bundle bundle) {
        if (bundle == null) {
            return;
        }
        int sceneId = bundle.getInt("sceneId");
        if (sceneId != 2) {
            return;
        }
        boolean begin = bundle.getBoolean("begin", false);
        if (begin) {
            setZhpPauseState(2);
        }
    }

    public boolean isZHPEnable() throws ErrnoException {
        if (this.mIsEnableZHP2 == -1) {
            try {
                Os.stat("/sys/block/zram0/zhp/enable");
                this.mIsEnableZHP2 = 1;
            } catch (Exception exception) {
                VLog.e("VP_ZHP", "'isZcacheEnable error =", exception);
                this.mIsEnableZHP2 = 0;
            }
        }
        VLog.d("VP_ZHP", "mIsEnableZHP2 = " + this.mIsEnableZHP2);
        return this.mIsEnableZHP2 == 1;
    }

    public boolean isFirstInitSuccess() {
        return this.mFirstInitSuccess;
    }

    public void powerModeStatusChange(String status) {
        VLog.d("VP_ZHP", "powerModeStatusChange status = " + status);
        if (this.mHandler == null || this.mContext == null || TextUtils.isEmpty(status)) {
            return;
        }
        if (TextUtils.equals(status, LcmContext.SPS_ACTION_EXIT)) {
            if (this.mIsScreenOn) {
                setZhpPauseState(0);
            }
        } else if (TextUtils.equals(status, LcmContext.SPS_ACTION_ENTER)) {
            setZhpPauseState(1);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setZhpPauseState(int state) {
        PivotFile.writeFile(ZHP_PAUSE_PATH, String.valueOf(state));
    }
}
