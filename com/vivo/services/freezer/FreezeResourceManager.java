package com.vivo.services.freezer;

import android.app.AlarmManager;
import android.app.job.JobScheduler;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.hardware.SensorManager;
import android.hardware.camera2.CameraManager;
import android.location.LocationManager;
import android.media.AudioSystem;
import android.media.MediaPlayer;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.PowerManager;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.text.TextUtils;
import com.android.server.am.FreezeStateHelperImpl;
import com.android.server.am.ProcessRecord;
import com.android.server.am.VivoBroadcastQueueModernImpl;
import com.android.server.am.frozen.FrozenConfig;
import com.android.server.am.frozen.policy.BenchMarkMode;
import com.android.server.am.frozen.state.SystemState;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.proxy.ProxyConfigs;
import com.vivo.services.proxy.transact.TransactProxyManager;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.vivoaudiopolicy.VivoAudioPolicyManager;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import vivo.app.net.IVivoNetworkAssistanceService;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class FreezeResourceManager implements FreezeStateListener {
    private static final String ACTION_PACKAGE_FREEZE = "vivo.intent.action.PACKAGE_FREEZE";
    private static final String ACTION_PACKAGE_UNFREEZE = "vivo.intent.action.PACKAGE_UNFREEZE";
    private static final int FLAG_FROZEN_RELEASE_ALARM = 128;
    private static final int FLAG_FROZEN_RELEASE_AUDIO = 16;
    public static final int FLAG_FROZEN_RELEASE_DEFAULT = 253;
    private static final int FLAG_FROZEN_RELEASE_JOB = 4;
    private static final int FLAG_FROZEN_RELEASE_LOCATION = 32;
    private static final int FLAG_FROZEN_RELEASE_SENSOR = 8;
    private static final int FLAG_FROZEN_RELEASE_SOCKET = 64;
    private static final int FLAG_FROZEN_RELEASE_WAKELOCK = 1;
    private static final boolean IS_OVERSEAS = "yes".equals(SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL));
    private static final String TAG = "FreezeResourceManager";
    private AlarmManager mAlarmManager;
    private CameraManager mCameraManager;
    private Context mContext;
    private final Handler mHandler;
    private final Handler mHandlerAsync;
    private JobScheduler mJobScheduler;
    private LocationManager mLocationManager;
    private PowerManager mPowerManager;
    private final HashMap<String, FrozenResRecord> mResRecord;
    private SensorManager mSensorManager;
    private final HashMap<String, Boolean> mUnfreezeBackground;
    private final FreezeStateHelperImpl mVivoFreezeState;
    private IVivoNetworkAssistanceService mVivoNetworkAssistanceService;
    private WifiManager mWifiManager;

    private static final class Instance {
        private static final FreezeResourceManager INSTANCE = new FreezeResourceManager();

        private Instance() {
        }
    }

    public static FreezeResourceManager getInstance() {
        return Instance.INSTANCE;
    }

    private FreezeResourceManager() {
        this.mResRecord = new HashMap<>();
        this.mUnfreezeBackground = new HashMap<>();
        HandlerThread ht = new HandlerThread(TAG);
        ht.start();
        this.mHandler = new H(ht.getLooper());
        HandlerThread ht2 = new HandlerThread("FreezeResAsync");
        ht2.start();
        this.mHandlerAsync = new Handler(ht2.getLooper());
        FreezerManager.getInstance().addListener(this);
        this.mVivoFreezeState = FreezeStateHelperImpl.getInstance();
    }

    public void initialize(Context context) {
        this.mContext = context;
    }

    @Override // com.vivo.services.freezer.FreezeStateListener
    public void onFreezeStateChanged(FreezeRecord record) {
        VSlog.i(TAG, "onFreezeStateChanged isFrozen: " + record.isFrozen + " pkg = " + record.pkgName);
        if (record.isFrozen) {
            if ((record.curOwnerFlag & 58) != 0) {
                String key = createKey(record.uid, record.pkgName);
                if (this.mResRecord.get(key) != null) {
                    return;
                }
                FrozenResRecord resRecord = new FrozenResRecord(record.pkgName, record.uid, record.curOwnerFlag, record.resourceFlag, record.isSystemApp);
                resRecord.frozenPids = record.getFrozenPids();
                this.mResRecord.put(key, resRecord);
                releaseFrozenResource(resRecord);
                return;
            }
            return;
        }
        FrozenResRecord resRecord2 = this.mResRecord.remove(createKey(record.uid, record.pkgName));
        if (resRecord2 == null) {
            return;
        }
        resRecord2.thawReason = record.thawReason;
        resRecord2.thawPids = record.getThawedPids();
        restoreFrozenResource(resRecord2);
    }

    private int onFrozenPackageForJob(String packageName, int uid, boolean isFrozen, boolean isSystemApp) {
        if (isSystemApp || this.mVivoFreezeState.isInJobAppList(packageName)) {
            return 0;
        }
        if (this.mJobScheduler == null) {
            this.mJobScheduler = (JobScheduler) this.mContext.getSystemService(JobScheduler.class);
        }
        if (this.mJobScheduler != null) {
            try {
                return this.mJobScheduler.onFrozenPackage(packageName, uid, isFrozen);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return 0;
    }

    private int onFrozenPackageForWakelock(String packageName, int uid, boolean isFrozen) {
        if (this.mPowerManager == null) {
            this.mPowerManager = (PowerManager) this.mContext.getSystemService(PowerManager.class);
        }
        if (this.mPowerManager != null) {
            try {
                return this.mPowerManager.onFrozenPackage(packageName, uid, isFrozen);
            } catch (Exception e) {
                e.printStackTrace();
                return 0;
            }
        }
        return 0;
    }

    private void onFrozenPackageForNetwork(String packageName, int uid) {
        if (uid == 1000) {
            return;
        }
        if (this.mVivoNetworkAssistanceService == null) {
            this.mVivoNetworkAssistanceService = IVivoNetworkAssistanceService.Stub.asInterface(ServiceManager.getService("vivo_network_assistance"));
        }
        if (this.mVivoNetworkAssistanceService != null && this.mVivoFreezeState.checkAllProcessesFrozenForUid(uid)) {
            try {
                List<Integer> uids = new ArrayList<>();
                uids.add(Integer.valueOf(uid));
                this.mVivoNetworkAssistanceService.closeSockets(uids, (List) null);
                VSlog.i(TAG, "onFrozenPackageForNetwork: close socket " + packageName + ", uid = " + uid);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private int onFrozenPackageForAlarm(int uid, String packageName, boolean isFrozen) {
        if (this.mVivoFreezeState.isInAlarmAppList(packageName)) {
            return 0;
        }
        if (this.mAlarmManager == null) {
            this.mAlarmManager = (AlarmManager) this.mContext.getSystemService(AlarmManager.class);
        }
        if (this.mAlarmManager != null) {
            try {
                return this.mAlarmManager.onFrozenPackage(uid, packageName, isFrozen);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return 0;
    }

    private int onFrozenPackageForGPS(String packageName, int uid, boolean isFrozen) {
        if (this.mLocationManager == null) {
            this.mLocationManager = (LocationManager) this.mContext.getSystemService(LocationManager.class);
        }
        if (this.mLocationManager != null) {
            try {
                return this.mLocationManager.onFrozenPackage(packageName, uid, isFrozen);
            } catch (Exception e) {
                e.printStackTrace();
                return 0;
            }
        }
        return 0;
    }

    private int onFrozenPackageForSensor(String packageName, int uid, boolean isFrozen) {
        if (this.mSensorManager == null) {
            this.mSensorManager = (SensorManager) this.mContext.getSystemService(SensorManager.class);
        }
        if (this.mSensorManager != null) {
            try {
                return this.mSensorManager.onFrozenPackage(packageName, uid, isFrozen);
            } catch (Exception e) {
                e.printStackTrace();
                return 0;
            }
        }
        return 0;
    }

    private int onFrozenPackageForAudioVideo(String packageName, int uid, int[] pids, boolean isFrozen, boolean isForeground) {
        if (TextUtils.isEmpty(packageName)) {
            return 0;
        }
        int retMedia = 0;
        int retAudio = 0;
        try {
            retMedia = MediaPlayer.onFrozenPackage(packageName, uid, pids, isFrozen, isForeground);
        } catch (Exception e) {
            e.printStackTrace();
        }
        try {
            retAudio = AudioSystem.onFrozenPackage(packageName, uid, pids, isFrozen, isForeground, retMedia);
        } catch (Exception e2) {
            e2.printStackTrace();
        }
        VSlog.i(TAG, "onFrozenPackageForAudioVideo: pkgName=" + packageName + ", uid=" + uid + ", isFrozen=" + isFrozen + ", isForeground=" + isForeground + ", retMedia=" + retMedia + ", retAudio=" + retAudio);
        return retAudio;
    }

    private void onFrozenPackageForCamera(String packageName, int uid, int[] pids, boolean isFrozen) {
        if (TextUtils.isEmpty(packageName) || pids == null || pids.length == 0) {
            return;
        }
        if (this.mCameraManager == null) {
            this.mCameraManager = (CameraManager) this.mContext.getSystemService(CameraManager.class);
        }
        if (this.mCameraManager != null) {
            this.mCameraManager.onFrozenPackage(packageName, uid, pids, isFrozen);
        }
    }

    private void onFrozenPackageForWifi(String packageName, int uid, boolean isFrozen) throws IllegalAccessException, NoSuchMethodException, SecurityException, IllegalArgumentException, InvocationTargetException {
        if (TextUtils.isEmpty(packageName)) {
            return;
        }
        try {
            if (this.mWifiManager == null) {
                this.mWifiManager = (WifiManager) this.mContext.getSystemService("wifi");
            }
            Class clazz = this.mWifiManager.getClass();
            Method method = clazz.getDeclaredMethod("notifyAppFreezed", String.class, Integer.TYPE, Boolean.TYPE);
            method.invoke(this.mWifiManager, packageName, Integer.valueOf(uid), Boolean.valueOf(isFrozen));
        } catch (Exception e) {
        }
    }

    private void onFrozenPackageForAudioFrk(String packageName, int uid, boolean isFrozen, String pid, String reason) {
        if (TextUtils.isEmpty(packageName)) {
            return;
        }
        try {
            StringBuilder sb = new StringBuilder("FrozenState,");
            sb.append("uid:").append(uid).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            sb.append("pid:").append(pid).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            sb.append("isFrozen:").append(isFrozen ? 1 : 0).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            sb.append("pkgName:").append(packageName).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            sb.append("reason:").append(reason);
            VivoAudioPolicyManager.getInstance().setPolicyParameters(sb.toString());
            VSlog.d(TAG, "onFrozenPackageForAudioFrk : " + sb.toString());
        } catch (Exception e) {
            VSlog.d(TAG, "onFrozenPackageForAudioFrk error: [" + packageName + ", " + uid + "], frozenPids=" + pid + ", reason= " + reason + ", isFrozen = " + isFrozen);
        }
    }

    private void releaseResourceAfterFreeze(FrozenResRecord record) throws IllegalAccessException, NoSuchMethodException, SecurityException, IllegalArgumentException, InvocationTargetException {
        String freezeReason;
        int jobResult;
        int alarmResult;
        VSlog.d(TAG, "releaseResourceAfterFreeze: [" + record.pkgName + ", " + record.uid + "], frozenPids=" + Arrays.toString(record.frozenPids) + ", res=" + record.resFlagsToString());
        updateFrozenUids(record.uid, true);
        TransactProxyManager.proxyPackage(record.pkgName, UserHandle.getUserId(record.uid), true, ProxyConfigs.CTRL_MODULE_FROZEN);
        VivoBroadcastQueueModernImpl.getInstance().onFrozenPackage(true, record.uid);
        this.mVivoFreezeState.skipBroadcastForFrozenPackage(record.pkgName, record.uid);
        if (record.ownerFlag == 8) {
            freezeReason = "from fast_freezer";
        } else if (record.ownerFlag == 16) {
            freezeReason = "from pem_freezer";
        } else if (record.ownerFlag == 32) {
            freezeReason = "from rms_freezer";
        } else if (record.ownerFlag != 2) {
            freezeReason = "unknown";
        } else {
            freezeReason = "from test_freezer";
        }
        this.mUnfreezeBackground.remove(createKey(record.uid, record.pkgName));
        int gpsResult = record.releaseLocation() ? onFrozenPackageForGPS(record.pkgName, record.uid, true) : 0;
        int sensorResult = record.releaseSensor() ? onFrozenPackageForSensor(record.pkgName, record.uid, true) : 0;
        int audioResult = record.releaseAudio() ? onFrozenPackageForAudioVideo(record.pkgName, record.uid, record.frozenPids, true, false) : 0;
        int wakelockCount = record.releaseWakeLock() ? onFrozenPackageForWakelock(record.pkgName, record.uid, true) : 0;
        if (IS_OVERSEAS) {
            jobResult = -1;
        } else {
            int jobResult2 = record.releaseJob() ? onFrozenPackageForJob(record.pkgName, record.uid, true, record.isSystemApp) : 0;
            jobResult = jobResult2;
        }
        if (!FrozenConfig.getInstance().isImApp(record.pkgName) || !SystemState.getInstance().inNormalMode() || BenchMarkMode.getInstance().isInBenchmarkMode()) {
            int alarmResult2 = record.releaseAlarm() ? onFrozenPackageForAlarm(record.uid, record.pkgName, true) : 0;
            if (record.releaseSocket()) {
                onFrozenPackageForNetwork(record.pkgName, record.uid);
            }
            alarmResult = alarmResult2;
        } else {
            alarmResult = -1;
        }
        onFrozenPackageForCamera(record.pkgName, record.uid, record.frozenPids, true);
        onFrozenPackageForWifi(record.pkgName, record.uid, true);
        onFrozenPackageForAudioFrk(record.pkgName, record.uid, true, Arrays.toString(record.frozenPids), freezeReason);
        VSlog.i(TAG, "finish frozen [" + record.pkgName + ", " + record.uid + "], gpsResult = " + gpsResult + ", sensorResult = " + sensorResult + ", audioResult = " + audioResult + ", wakelockCount = " + wakelockCount + ", alarmResult = " + alarmResult + ", jobCount = " + jobResult);
        Intent intent = new Intent(ACTION_PACKAGE_FREEZE);
        intent.putExtra("android.intent.extra.PACKAGE_NAME", record.pkgName);
        intent.putExtra("android.intent.extra.UID", record.uid);
        this.mContext.sendBroadcast(intent);
        FreezeStateHelperImpl.writeEvent(true, UserHandle.getUserId(record.uid), record.uid, record.pkgName, freezeReason);
    }

    private void restoreResourceAfterThaw(FrozenResRecord record) throws IllegalAccessException, NoSuchMethodException, SecurityException, IllegalArgumentException, InvocationTargetException {
        int wakelockCount;
        VSlog.d(TAG, "restoreResourceAfterThaw: [" + record.pkgName + ", " + record.uid + "], thawPids=" + Arrays.toString(record.thawPids) + ", res=" + record.resFlagsToString());
        TransactProxyManager.proxyPackage(record.pkgName, UserHandle.getUserId(record.uid), false, ProxyConfigs.CTRL_MODULE_FROZEN);
        VivoBroadcastQueueModernImpl.getInstance().onFrozenPackage(false, record.uid);
        updateFrozenUids(record.uid, false);
        this.mVivoFreezeState.reportUnfreezeAppToBinderProxy(record.thawPids);
        boolean isForeground = "resume top activity".equals(record.thawReason) || "Start activity".equals(record.thawReason) || com.android.server.am.frozen.FrozenUtils.UNFREEZE_REASON_SCREEN_ON.equals(record.thawReason) || "pending intent activity".equals(record.thawReason);
        if (!isForeground && !"package died".equals(record.thawReason)) {
            this.mUnfreezeBackground.put(createKey(record.uid, record.pkgName), true);
        }
        if ("package died".equals(record.thawReason)) {
            wakelockCount = -1;
        } else {
            int wakelockCount2 = record.releaseWakeLock() ? onFrozenPackageForWakelock(record.pkgName, record.uid, false) : 0;
            wakelockCount = wakelockCount2;
        }
        int audioResult = record.releaseAudio() ? onFrozenPackageForAudioVideo(record.pkgName, record.uid, record.thawPids, false, isForeground) : 0;
        int sensorResult = record.releaseSensor() ? onFrozenPackageForSensor(record.pkgName, record.uid, false) : 0;
        int gpsResult = record.releaseLocation() ? onFrozenPackageForGPS(record.pkgName, record.uid, false) : 0;
        int alarmResult = record.releaseAlarm() ? onFrozenPackageForAlarm(record.uid, record.pkgName, false) : 0;
        onFrozenPackageForCamera(record.pkgName, record.uid, record.thawPids, false);
        onFrozenPackageForWifi(record.pkgName, record.uid, false);
        onFrozenPackageForAudioFrk(record.pkgName, record.uid, false, Arrays.toString(record.frozenPids), record.thawReason);
        VSlog.i(TAG, "finish unfrozen [" + record.pkgName + ", " + record.uid + "], gpsResult = " + gpsResult + ", sensorResult = " + sensorResult + ", audioResult = " + audioResult + ", alarmResult =" + alarmResult + ", wakelockCount =" + wakelockCount);
        Intent intent = new Intent(ACTION_PACKAGE_UNFREEZE);
        intent.putExtra("android.intent.extra.PACKAGE_NAME", record.pkgName);
        intent.putExtra("android.intent.extra.UID", record.uid);
        this.mContext.sendBroadcast(intent);
        FreezeStateHelperImpl.writeEvent(false, UserHandle.getUserId(record.uid), record.uid, record.pkgName, record.thawReason);
    }

    private void updateFrozenUids(final int uid, final boolean isFrozen) {
        this.mHandlerAsync.post(new Runnable() { // from class: com.vivo.services.freezer.FreezeResourceManager.1
            @Override // java.lang.Runnable
            public void run() {
                try {
                    String uids = SystemProperties.get(FreezerManager.KEY_FROZEN_UIDS, "");
                    if (isFrozen) {
                        if (uids != null && !uids.contains(uid + VivoWmsFoldUiUtil.COMMA_SEPARATOR) && (uids + uid + VivoWmsFoldUiUtil.COMMA_SEPARATOR).length() < 92) {
                            SystemProperties.set(FreezerManager.KEY_FROZEN_UIDS, uids + uid + VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                        }
                    } else if (uids != null && uids.contains(uid + VivoWmsFoldUiUtil.COMMA_SEPARATOR)) {
                        SystemProperties.set(FreezerManager.KEY_FROZEN_UIDS, uids.replace(uid + VivoWmsFoldUiUtil.COMMA_SEPARATOR, ""));
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
    }

    protected void releaseFrozenResource(FrozenResRecord newRecord) {
        this.mHandler.obtainMessage(1, newRecord).sendToTarget();
    }

    protected void restoreFrozenResource(FrozenResRecord newRecord) {
        this.mHandler.obtainMessage(2, newRecord).sendToTarget();
    }

    public void reportProcStateAsync(ProcessRecord proc, int procState) {
        if (proc != null && procState == 2) {
            this.mHandler.obtainMessage(3, proc).sendToTarget();
        }
    }

    public void reportPackageDiedAsync(String pkgName, int uid) {
        if (!TextUtils.isEmpty(pkgName)) {
            this.mHandler.obtainMessage(4, uid, 0, pkgName).sendToTarget();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleReleaseResource(FrozenResRecord record) throws IllegalAccessException, NoSuchMethodException, SecurityException, IllegalArgumentException, InvocationTargetException {
        if (record != null) {
            releaseResourceAfterFreeze(record);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleRestoreResource(FrozenResRecord record) throws IllegalAccessException, NoSuchMethodException, SecurityException, IllegalArgumentException, InvocationTargetException {
        if (record != null) {
            restoreResourceAfterThaw(record);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleRestoreMedia(ProcessRecord proc) {
        ApplicationInfo info = proc.info;
        if (!proc.isFrozen() && info != null) {
            String pkgName = info.packageName;
            int uid = info.uid;
            Boolean unfreezeBg = this.mUnfreezeBackground.remove(createKey(uid, pkgName));
            if (unfreezeBg != null && unfreezeBg.booleanValue()) {
                onFrozenPackageForAudioVideo(pkgName, uid, getPids(pkgName, uid, proc.getPid()), false, true);
            }
        }
    }

    private int[] getPids(String pkgName, int uid, int pid) {
        List<ProcessInfo> procs = AppManager.getInstance().getProcessInfoList(uid, pkgName);
        int size = procs != null ? procs.size() : 0;
        if (size > 0) {
            int[] pids = new int[size];
            for (int i = 0; i < size; i++) {
                ProcessInfo proc = procs.get(i);
                if (proc != null) {
                    pids[i] = proc.mPid;
                }
            }
            return pids;
        }
        return new int[]{pid};
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handlePackageDied(String pkgName, int uid) {
        this.mUnfreezeBackground.remove(createKey(uid, pkgName));
    }

    private final class H extends Handler {
        private static final int MSG_ID_PACKAGE_DIED = 4;
        private static final int MSG_ID_RELEASE_RES = 1;
        private static final int MSG_ID_RESTORE_MEDIA = 3;
        private static final int MSG_ID_RESTORE_RES = 2;

        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws IllegalAccessException, NoSuchMethodException, SecurityException, IllegalArgumentException, InvocationTargetException {
            switch (msg.what) {
                case 1:
                    FreezeResourceManager.this.handleReleaseResource((FrozenResRecord) msg.obj);
                    break;
                case 2:
                    FreezeResourceManager.this.handleRestoreResource((FrozenResRecord) msg.obj);
                    break;
                case 3:
                    FreezeResourceManager.this.handleRestoreMedia((ProcessRecord) msg.obj);
                    break;
                case 4:
                    FreezeResourceManager.this.handlePackageDied((String) msg.obj, msg.arg1);
                    break;
            }
        }
    }

    public String createKey(int uid, String pkgName) {
        return String.format(Locale.US, "%d_%s", Integer.valueOf(uid), pkgName);
    }

    public class FrozenResRecord {
        private int[] frozenPids;
        private final boolean isSystemApp;
        private final int ownerFlag;
        private final String pkgName;
        private final int resFlags;
        private int[] thawPids;
        private String thawReason;
        private final int uid;

        public FrozenResRecord(String pkgName, int uid, int ownerFlag, int resFlags, boolean isSystemApp) {
            this.pkgName = pkgName;
            this.uid = uid;
            this.ownerFlag = ownerFlag;
            this.resFlags = resFlags != -1 ? resFlags : FreezeResourceManager.FLAG_FROZEN_RELEASE_DEFAULT;
            this.isSystemApp = isSystemApp;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public boolean releaseWakeLock() {
            return (this.resFlags & 1) != 0;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public boolean releaseJob() {
            return (this.resFlags & 4) != 0;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public boolean releaseSensor() {
            return (this.resFlags & 8) != 0;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public boolean releaseAudio() {
            return (this.resFlags & 16) != 0;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public boolean releaseLocation() {
            return (this.resFlags & 32) != 0;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public boolean releaseSocket() {
            return (this.resFlags & 64) != 0;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public boolean releaseAlarm() {
            return (this.resFlags & 128) != 0;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public String resFlagsToString() {
            StringBuilder sb = new StringBuilder(128);
            sb.append("[");
            if (releaseWakeLock()) {
                sb.append("WakeLock, ");
            }
            if (releaseJob()) {
                sb.append("Job, ");
            }
            if (releaseSensor()) {
                sb.append("Sensor, ");
            }
            if (releaseAudio()) {
                sb.append("Audio, ");
            }
            if (releaseLocation()) {
                sb.append("Location, ");
            }
            if (releaseSocket()) {
                sb.append("Socket, ");
            }
            if (releaseAlarm()) {
                sb.append("Alarm, ");
            }
            if (sb.length() > 3) {
                sb = sb.delete(sb.length() - 2, sb.length());
            }
            sb.append("]");
            return sb.toString();
        }
    }
}
