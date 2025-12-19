package com.vivo.services.qos.config;

import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Process;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.ArraySet;
import android.util.SparseArray;
import com.android.server.am.frozen.FrozenConfig;
import com.android.server.am.frozen.state.SystemState;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.framework.configuration.ConfigurationManager;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.QoSCoreThread;
import com.vivo.services.qos.policy.list.PreStartAppPolicy;
import com.vivo.services.qos.util.DeviceUtils;
import com.vivo.services.qos.util.ProcessUtils;
import com.vivo.services.qos.util.QoSUtils;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.util.JniTool;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.ContentValuesList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class QoSConfigManager extends BroadcastReceiver {
    private static final String ACTION_BBK_LOG_CHANGED = "android.vivo.bbklog.action.CHANGED";
    private static final String TAG = "PerfQoS[QoSConfigManager]";
    public static String mAppBigDataHighTempVALUE;
    private static volatile QoSConfigManager sQoSConfigManager;
    private ConfigurationManager mConfigurationManager;
    private ContentResolver mContentResolver;
    private Context mContext;
    private static final SparseArray<ArrayList<SceneQoSTag>> sSceneTagMap = new SparseArray<>();
    private static final ArrayMap<String, QoSProcess> sTagCmdlineMap = new ArrayMap<>();
    private static final ArrayMap<String, QoSProcess> sTagCommMap = new ArrayMap<>();
    private static final ArrayList<String> sGameProxyList = new ArrayList<>();
    private static final ArrayList<String> sPreloadAppBackList = new ArrayList<>();
    public static boolean DEBUG = DeviceUtils.getBBKLogCtrl();
    public static boolean sRscDepListSupport = true;
    public static boolean sUIBoostToPrimeEnable = true;
    public static boolean sPreStartAppSupport = true;
    public static boolean sUiFirstSupport = true;
    public static boolean sSetThreadRTSupport = true;
    public static boolean sAppStartFreqSupport = true;
    public static boolean sAppStartShrinkerProxySupport = true;
    public static boolean mAppBigDataSupport = true;
    public static boolean sCGroupLimitSupport = false;
    public static final String KEY_TIME_MANAGER_FUNCTION_SWITCH = "key_time_manager_function_switch";
    private static final Uri TIME_MANAGER_FUNCTION_SWITCH_URI = Settings.Secure.getUriFor(KEY_TIME_MANAGER_FUNCTION_SWITCH);
    private static final Uri APP_LIST_CONTENT_URI = Uri.parse("content://com.vivo.settings.secretprovider/software_lock_app_list");
    private boolean mDelayGCSupport = true;
    private boolean mQoSSupport = true;
    private boolean mStartAppBoostSupport = true;
    private boolean mGcDynamicConfigSupport = true;
    public int TIME_MANAGER_FUNCTION_ENABLE = 1;
    public boolean mHealthTimeControlState = false;
    private boolean mAppLockOpen = false;
    private final ArraySet<String> mAppLockList = new ArraySet<>();
    private final ArraySet<Integer> mQcrilNrdList = new ArraySet<>();
    private final Handler mHandler = QoSCoreThread.getInstance().getHandler();
    private final AppManager mAppManager = AppManager.getInstance();

    private QoSConfigManager() {
    }

    public static QoSConfigManager getInstance() {
        if (sQoSConfigManager == null) {
            synchronized (QoSConfigManager.class) {
                if (sQoSConfigManager == null) {
                    sQoSConfigManager = new QoSConfigManager();
                }
            }
        }
        return sQoSConfigManager;
    }

    public static ArrayList<SceneQoSTag> getSceneQoSTagList(int sceneId) {
        ArrayList<SceneQoSTag> tags;
        synchronized (sSceneTagMap) {
            tags = sSceneTagMap.get(sceneId);
        }
        return getInstance().updateQoSTagPid(tags);
    }

    public void initialize(Context context) {
        this.mContext = context;
        if (this.mConfigurationManager == null) {
            this.mConfigurationManager = ConfigurationManager.getInstance();
        }
        initConfigList();
        initCmdlineMap();
        initSceneTagMap();
        registerReceiver();
        registerQoSConfigObserver();
        registerOtherObserver();
        try {
            File file = new File(QoSConfigConstants.QOS_CONFIG_FILE);
            boolean fileExist = file.exists() && file.isFile() && file.canRead();
            if (fileExist) {
                updateStatus();
            }
        } catch (Exception e) {
        }
    }

    public boolean isGameProxyApp(String pkgName) {
        boolean z;
        synchronized (sGameProxyList) {
            z = !TextUtils.isEmpty(pkgName) && sGameProxyList.contains(pkgName);
        }
        return z;
    }

    public boolean isPreloadAppBackList(String pkgName) {
        boolean z;
        synchronized (sPreloadAppBackList) {
            z = !TextUtils.isEmpty(pkgName) && sPreloadAppBackList.contains(pkgName);
        }
        return z;
    }

    public void checkBootUpProcessStatus() {
        QoSProcess process;
        synchronized (sSceneTagMap) {
            ArrayList<SceneQoSTag> tags = sSceneTagMap.get(15);
            if (tags == null) {
                return;
            }
            Iterator<SceneQoSTag> it = tags.iterator();
            while (it.hasNext()) {
                SceneQoSTag tag = it.next();
                if (tag.mQoSLevel != 0 && (process = getQoSProcess(tag.mTagName)) != null && !process.mIsJava && process.mPid > 0) {
                    if (!checkCommandForPid(process.mPid, process.mPrefix, process.mPostfix, process.mFullMatch)) {
                        QoSUtils.onProcessDied(process.mPid);
                        int pid = ProcessUtils.getPidForQoSProcess(process.mPrefix, process.mPostfix, process.mFullMatch);
                        process.mPid = pid;
                        QoSUtils.setProcessQoS(pid, tag.mQoSLevel, true);
                        VSlog.i(TAG, "setQoS for " + tag.mTagName + ", pid=" + pid);
                    }
                }
            }
        }
    }

    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, final Intent intent) {
        if (intent != null) {
            this.mHandler.post(new Runnable() { // from class: com.vivo.services.qos.config.QoSConfigManager$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    QoSConfigManager.lambda$onReceive$0(intent, intent);
                }
            });
        }
    }

    static /* synthetic */ void lambda$onReceive$0(Intent finalIntent, Intent intent) {
        if ("android.vivo.bbklog.action.CHANGED".equals(finalIntent.getAction())) {
            DEBUG = "on".equals(intent.getStringExtra("adblog_status"));
        }
    }

    private void initConfigList() {
        sGameProxyList.add("com.bbk.appstore");
        sGameProxyList.add("com.vivo.browser");
        sGameProxyList.add("com.vivo.magazine");
        sGameProxyList.add("com.vivo.email");
        sGameProxyList.add("com.vivo.space");
        sGameProxyList.add("com.android.VideoPlayer");
        sGameProxyList.add("com.vivo.hybrid");
        sGameProxyList.add("com.vivo.safecenter");
        sGameProxyList.add("com.vivo.newsreader");
        sGameProxyList.add("com.android.camera");
    }

    private void initCmdlineMap() {
        if (QoSUtils.SUPPORT_QOS) {
            sTagCmdlineMap.put("com.vivo.faceui", new QoSProcess(true, QoSConstants.PROCESS_NAME_BIOMETRICS, 1000));
            sTagCmdlineMap.put("com.vivo.fingerprintui", new QoSProcess(true, QoSConstants.PROCESS_NAME_BIOMETRICS, 1000));
            sTagCmdlineMap.put(QoSConfigConstants.TAG_BLUETOOTH, new QoSProcess(true, QoSConfigConstants.TAG_BLUETOOTH, 1002));
            sTagCmdlineMap.put("com.android.systemui", new QoSProcess(true, "com.android.systemui", 0));
            if (!DeviceUtils.isOverSea()) {
                sTagCmdlineMap.put(QoSConfigConstants.TAG_ANDROID_MEDIA_MODULE, new QoSProcess(true, QoSConfigConstants.TAG_ANDROID_MEDIA_MODULE, 0));
            } else {
                sTagCmdlineMap.put(QoSConfigConstants.TAG_ANDROID_MEDIA_MODULE_OVERSEAR, new QoSProcess(true, QoSConfigConstants.TAG_ANDROID_MEDIA_MODULE, 0));
            }
            sTagCmdlineMap.put(QoSConfigConstants.TAG_CAMERA_SERVER, new QoSProcess(QoSConfigConstants.CMDLINE_CAMERA_SERVER));
            sTagCmdlineMap.put(QoSConfigConstants.TAG_CAMERA_3RD, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_CAMERA_3RD));
            if ("MTK6991".equals(DeviceUtils.getPlatform())) {
                sTagCmdlineMap.put(QoSConfigConstants.TAG_CAMERA_LOG_SERVER, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_CAMERA_LOG_SERVER));
            }
            sTagCmdlineMap.put(QoSConfigConstants.TAG_FACE_HAL, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_FACE_HAL_AIDL));
            sTagCmdlineMap.put(QoSConfigConstants.TAG_FINGERPRINT_HAL, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_FINGER_HAL));
            sTagCmdlineMap.put(QoSConfigConstants.TAG_AUDIO_SERVER, new QoSProcess(QoSConfigConstants.CMDLINE_AUDIO_SERVER));
            sTagCmdlineMap.put(QoSConfigConstants.TAG_AUDIO_HAL, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_AUDIO_HAL));
            sTagCmdlineMap.put(QoSConfigConstants.TAG_MEDIA_SERVER, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_MEDIA_SERVER));
            sTagCmdlineMap.put("media.extractor", new QoSProcess("media.extractor"));
            sTagCmdlineMap.put(QoSConstants.PROCESS_NAME_VIVONRT_SERVICE, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_VIVONRT_SERVER));
            if (SystemProperties.getInt("ro.board.first_api_level", 0) < 34) {
                sTagCmdlineMap.put("media.codec", new QoSProcess("media.codec"));
            }
            sTagCmdlineMap.put("media.swcodec", new QoSProcess("media.swcodec"));
            sTagCmdlineMap.put("media.vivocodec", new QoSProcess("media.vivocodec"));
            sTagCmdlineMap.put(QoSConfigConstants.TAG_DRM_SERVER, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_DRM_SERVER));
            sTagCmdlineMap.put(QoSConfigConstants.TAG_DRM_CLEARKEY, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_DRM_HAL, QoSConfigConstants.CMDLINE_POSTFIX_DRM_CLEARKEY));
            if ("BCC".equals(SystemProperties.get("ro.vendor.vivo.widevine.provisioning_type", LcmProperty.DEFAULT_SYS_LOG_CTRL))) {
                sTagCmdlineMap.put(QoSConfigConstants.TAG_DRM_WIDEVINE, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_DRM_HAL_WIDEVINE, QoSConfigConstants.CMDLINE_POSTFIX_DRM_WIDEVINE));
            } else {
                sTagCmdlineMap.put(QoSConfigConstants.TAG_DRM_WIDEVINE, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_DRM_HAL, QoSConfigConstants.CMDLINE_POSTFIX_DRM_WIDEVINE));
            }
            sTagCmdlineMap.put(QoSConfigConstants.TAG_VGNSS_HAL, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_VGNSS_HAL));
            sTagCmdlineMap.put(QoSConfigConstants.TAG_GNSS_HAL, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_GNSS_HAL));
            sTagCmdlineMap.put(QoSConfigConstants.TAG_BLUETOOTH_HAL, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_BLUETOOTH_HAL));
            sTagCmdlineMap.put(QoSConfigConstants.TAG_SERVICE_MANAGER, new QoSProcess(QoSConfigConstants.CMDLINE_SERVICE_MANAGER, true));
            sTagCmdlineMap.put("surfaceflinger", new QoSProcess(QoSConfigConstants.CMDLINE_SURFACE_FLINGER, true));
            sTagCmdlineMap.put(QoSConfigConstants.TAG_UEVENTD, new QoSProcess(QoSConfigConstants.CMDLINE_UEVENTD, true));
            sTagCmdlineMap.put(QoSConfigConstants.TAG_NETD, new QoSProcess(QoSConfigConstants.CMDLINE_NETD, true));
            sTagCmdlineMap.put(QoSConfigConstants.TAG_SYSTEM_SUSPEND, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_SYSTEM_SUSPEND));
            sTagCmdlineMap.put(QoSConfigConstants.TAG_TRACED, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_TRACED, true));
            sTagCmdlineMap.put(QoSConfigConstants.TAG_TRACED_PROBES, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_TRACED_PROBES, true));
            sTagCmdlineMap.put(QoSConfigConstants.TAG_PRNG_SEEDER, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_PRNG_SEEDER, true));
            sTagCmdlineMap.put(QoSConfigConstants.TAG_VPERF, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_VIVO));
            sTagCmdlineMap.put(QoSConfigConstants.TAG_SYMPHONY, new QoSProcess(QoSConfigConstants.CMDLINE_SYMPHONY, true));
            sTagCmdlineMap.put(QoSConfigConstants.TAG_HW_SERVICE_MANAGER, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_SYSTEM, QoSConfigConstants.CMDLINE_POSTFIX_HW_SERVICE_MANAGER));
            sTagCmdlineMap.put(QoSConfigConstants.TAG_PHONE, new QoSProcess(true, QoSConfigConstants.TAG_PHONE, 1001));
            if (DeviceUtils.isQCOM()) {
                sTagCmdlineMap.put(QoSConfigConstants.TAG_DISPLAY_COMPOSER, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_DISPLAY_COMPOSER_QCOM));
                sTagCmdlineMap.put(QoSConfigConstants.TAG_DISPLAY_ALLOCATOR, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_DISPLAY_ALLOCATOR_QCOM));
                if ("SM8350".equals(DeviceUtils.getPlatform()) || "SM7325".equals(DeviceUtils.getPlatform())) {
                    sTagCmdlineMap.put(QoSConfigConstants.TAG_CAMERA_HAL_SERVER, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_CAMERA_HAL_SERVER_QCOM_OLD));
                } else {
                    sTagCmdlineMap.put(QoSConfigConstants.TAG_CAMERA_HAL_SERVER, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_CAMERA_HAL_SERVER_QCOM));
                }
                sTagCmdlineMap.put("media.hwcodec", new QoSProcess("media.hwcodec"));
                sTagCmdlineMap.put("xtra-daemon", new QoSProcess("xtra-daemon"));
                sTagCmdlineMap.put(QoSConfigConstants.TAG_LOC_LAUNCHER, new QoSProcess(QoSConfigConstants.CMDLINE_LOC_LAUNCHER));
                sTagCmdlineMap.put("edgnss-daemon", new QoSProcess("edgnss-daemon"));
                sTagCmdlineMap.put(QoSConfigConstants.TAG_AUDIO_HAL_SM8475, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_AUDIO_HAL_SM8475));
                if ("SM8350".equals(DeviceUtils.getPlatform()) || "SM7325".equals(DeviceUtils.getPlatform())) {
                    sTagCmdlineMap.put(QoSConfigConstants.TAG_FACE_HAL, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_FACE_HAL_HIDL));
                }
                if ("SM8750".equals(DeviceUtils.getPlatform())) {
                    sTagCmdlineMap.put(QoSConfigConstants.TAG_QCOM_PERF, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_QCOM, true));
                }
                sTagCmdlineMap.put(QoSConfigConstants.TAG_THERMAL_ENGINE, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_THERMAL_ENGINE_QCOM));
                sTagCmdlineMap.put(QoSConfigConstants.TAG_QCRILNRD, new QoSProcess(QoSConfigConstants.CMDLINE_QCRILNRD));
                sTagCmdlineMap.put(QoSConfigConstants.TAG_QC_IMS, new QoSProcess(true, QoSConfigConstants.TAG_QC_IMS, 0));
            } else if (DeviceUtils.isMTK()) {
                sTagCmdlineMap.put(QoSConfigConstants.TAG_DISPLAY_COMPOSER, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_DISPLAY_COMPOSER_MTK));
                sTagCmdlineMap.put(QoSConfigConstants.TAG_DISPLAY_ALLOCATOR, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_DISPLAY_ALLOCATOR_MTK));
                sTagCmdlineMap.put(QoSConfigConstants.TAG_MNLD_MTK, new QoSProcess(QoSConfigConstants.CMDLINE_MNLD, true));
                sTagCmdlineMap.put(QoSConfigConstants.TAG_MTK_AGPSD, new QoSProcess(QoSConfigConstants.CMDLINE_MTK_AGPSD));
                sTagCmdlineMap.put(QoSConfigConstants.TAG_MAGT_MTK, new QoSProcess(QoSConfigConstants.CMDLINE_MAGT));
                sTagCmdlineMap.put(QoSConfigConstants.TAG_CAMERA_HAL_SERVER, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_CAMERA_HAL_SERVER_MTK, true));
                sTagCmdlineMap.put("media.hwcodec", new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_MEDIA_HWCODEC_MTK));
                if ("MTK6989".equals(DeviceUtils.getPlatform()) || "MTK6985".equals(DeviceUtils.getPlatform()) || "MTK6886".equals(DeviceUtils.getPlatform()) || "MTK8796".equals(DeviceUtils.getPlatform()) || "MTK6899".equals(DeviceUtils.getPlatform()) || "MTK6878".equals(DeviceUtils.getPlatform())) {
                    sTagCmdlineMap.put(QoSConfigConstants.TAG_MTK_POWER_APPLIST, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_MTK_POWER_APPLIST, QoSConfigConstants.CMDLINE_POSTFIX_MTK_POWER));
                }
                if ("MTK6989".equals(DeviceUtils.getPlatform()) || "MTK6991".equals(DeviceUtils.getPlatform()) || "MTK8796".equals(DeviceUtils.getPlatform()) || "MTK6899".equals(DeviceUtils.getPlatform()) || "MTK6878".equals(DeviceUtils.getPlatform())) {
                    sTagCmdlineMap.put(QoSConfigConstants.TAG_MTK_POWER, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_MTK_POWER, QoSConfigConstants.CMDLINE_POSTFIX_MTK_POWER));
                } else {
                    sTagCmdlineMap.put(QoSConfigConstants.TAG_MTK_POWER, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_MTK_POWER_1, "service"));
                }
                sTagCmdlineMap.put(QoSConfigConstants.TAG_THERMAL_ENGINE, new QoSProcess(QoSConfigConstants.CMDLINE_PREFIX_THERMAL_ENGINE_MTK));
                sTagCmdlineMap.put(QoSConfigConstants.TAG_MTKFUSIONRILD, new QoSProcess(QoSConfigConstants.CMDLINE_MTKFUSIONRILD));
                sTagCmdlineMap.put(QoSConfigConstants.TAG_MTK_IMS, new QoSProcess(true, QoSConfigConstants.TAG_MTK_IMS, 0));
            }
            sTagCommMap.put("kcompactd0", new QoSProcess("kcompactd0", true));
            this.mHandler.postDelayed(new Runnable() { // from class: com.vivo.services.qos.config.QoSConfigManager.1
                @Override // java.lang.Runnable
                public void run() {
                    QoSConfigManager.this.initCmdlineMapPid();
                }
            }, 10000L);
        }
    }

    private void initSceneTagMap() {
        int i;
        if (QoSUtils.SUPPORT_QOS) {
            if ("MTK6985".equals(DeviceUtils.getPlatform())) {
                ArrayList<SceneQoSTag> gameQoSList = new ArrayList<>();
                gameQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_MAGT_MTK, 16));
                sSceneTagMap.put(4, gameQoSList);
            }
            ArrayList<SceneQoSTag> fingerUnlockQoSList = new ArrayList<>();
            fingerUnlockQoSList.add(new SceneQoSTag("com.vivo.fingerprintui", 32));
            fingerUnlockQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_FINGERPRINT_HAL, 32));
            fingerUnlockQoSList.add(new SceneQoSTag("com.android.systemui", 32));
            sSceneTagMap.put(12, fingerUnlockQoSList);
            ArrayList<SceneQoSTag> faceUnlockQoSList = new ArrayList<>();
            faceUnlockQoSList.add(new SceneQoSTag("com.vivo.faceui", 32));
            faceUnlockQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_FACE_HAL, 32));
            faceUnlockQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_CAMERA_SERVER, 32));
            faceUnlockQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_CAMERA_HAL_SERVER, 32));
            faceUnlockQoSList.add(new SceneQoSTag("com.android.systemui", 32));
            sSceneTagMap.put(13, faceUnlockQoSList);
            ArrayList<SceneQoSTag> cameraQoSList = new ArrayList<>();
            cameraQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_CAMERA_SERVER, 32));
            cameraQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_CAMERA_HAL_SERVER, 32));
            cameraQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_CAMERA_3RD, 32));
            if ("MTK6991".equals(DeviceUtils.getPlatform())) {
                cameraQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_CAMERA_LOG_SERVER, 32));
            }
            sSceneTagMap.put(8, cameraQoSList);
            ArrayList<SceneQoSTag> scanQoSList = new ArrayList<>();
            scanQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_CAMERA_SERVER, 32));
            scanQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_CAMERA_HAL_SERVER, 32));
            sSceneTagMap.put(9, scanQoSList);
            ArrayList<SceneQoSTag> audioQoSList = new ArrayList<>();
            audioQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_AUDIO_SERVER, 1));
            audioQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_AUDIO_HAL, 1));
            audioQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_DRM_WIDEVINE, 32));
            audioQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_MEDIA_SERVER, 1));
            audioQoSList.add(new SceneQoSTag("media.codec", 1));
            audioQoSList.add(new SceneQoSTag("media.swcodec", 1));
            if ("SM8475".equals(DeviceUtils.getPlatform()) || "SM8450".equals(DeviceUtils.getPlatform())) {
                audioQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_AUDIO_HAL_SM8475, 1));
            }
            sSceneTagMap.put(6, audioQoSList);
            ArrayList<SceneQoSTag> videoQoSList = new ArrayList<>();
            videoQoSList.add(new SceneQoSTag("media.extractor", 32));
            videoQoSList.add(new SceneQoSTag("media.hwcodec", 1));
            videoQoSList.add(new SceneQoSTag("media.vivocodec", 32));
            videoQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_DRM_SERVER, 32));
            videoQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_DRM_CLEARKEY, 32));
            videoQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_DRM_WIDEVINE, 32));
            videoQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_MEDIA_SERVER, 32));
            videoQoSList.add(new SceneQoSTag("media.codec", 32));
            videoQoSList.add(new SceneQoSTag("media.swcodec", 1));
            sSceneTagMap.put(7, videoQoSList);
            ArrayList<SceneQoSTag> gpsQoSList = new ArrayList<>();
            gpsQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_VGNSS_HAL, 64));
            gpsQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_GNSS_HAL, 64));
            if ("SM8475".equals(DeviceUtils.getPlatform()) || "SM8450".equals(DeviceUtils.getPlatform())) {
                gpsQoSList.add(new SceneQoSTag("edgnss-daemon", 64));
            }
            if (DeviceUtils.isQCOM()) {
                gpsQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_LOC_LAUNCHER, 64));
                gpsQoSList.add(new SceneQoSTag("xtra-daemon", 64));
            }
            if (DeviceUtils.isMTK()) {
                gpsQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_MNLD_MTK, 64));
                gpsQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_MTK_AGPSD, 64));
            }
            sSceneTagMap.put(11, gpsQoSList);
            ArrayList<SceneQoSTag> bluetoothQoSList = new ArrayList<>();
            bluetoothQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_BLUETOOTH, 32));
            bluetoothQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_BLUETOOTH_HAL, 32));
            sSceneTagMap.put(10, bluetoothQoSList);
            ArrayList<SceneQoSTag> bootUpQoSList = new ArrayList<>();
            bootUpQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_DISPLAY_COMPOSER, 32));
            bootUpQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_DISPLAY_ALLOCATOR, 1));
            bootUpQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_SERVICE_MANAGER, 1));
            bootUpQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_HW_SERVICE_MANAGER, 32));
            bootUpQoSList.add(new SceneQoSTag("surfaceflinger", 32));
            bootUpQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_UEVENTD, 32));
            bootUpQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_NETD, 32));
            bootUpQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_SYSTEM_SUSPEND, 32));
            bootUpQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_MEDIA_SERVER, 32));
            bootUpQoSList.add(new SceneQoSTag("media.codec", 32));
            bootUpQoSList.add(new SceneQoSTag("media.swcodec", 32));
            bootUpQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_TRACED, 32));
            bootUpQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_TRACED_PROBES, 32));
            bootUpQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_PRNG_SEEDER, 32));
            bootUpQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_VPERF, 32));
            bootUpQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_SYMPHONY, 1));
            bootUpQoSList.add(new SceneQoSTag("com.android.systemui", 16));
            if (DeviceUtils.isMTK()) {
                if ("MTK6989".equals(DeviceUtils.getPlatform()) || "MTK6985".equals(DeviceUtils.getPlatform()) || "MTK6886".equals(DeviceUtils.getPlatform()) || "MTK8796".equals(DeviceUtils.getPlatform()) || "MTK6899".equals(DeviceUtils.getPlatform()) || "MTK6878".equals(DeviceUtils.getPlatform())) {
                    i = 32;
                    bootUpQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_MTK_POWER_APPLIST, 32));
                } else {
                    i = 32;
                }
                bootUpQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_MTK_POWER, i));
            } else if (DeviceUtils.isQCOM() && "SM8750".equals(DeviceUtils.getPlatform())) {
                bootUpQoSList.add(new SceneQoSTag(QoSConfigConstants.TAG_QCOM_PERF, 32));
            }
            sSceneTagMap.put(15, bootUpQoSList);
        }
    }

    private void registerReceiver() {
        if (this.mContext != null) {
            IntentFilter intentFilter = new IntentFilter();
            intentFilter.addAction("android.vivo.bbklog.action.CHANGED");
            try {
                this.mContext.registerReceiver(this, intentFilter, 2);
            } catch (Exception e) {
                VSlog.e(TAG, "registerReceiver failed!", e);
            }
        }
    }

    private void registerQoSConfigObserver() {
        if (DEBUG) {
            VSlog.d(TAG, "registerQoSConfigObserver");
        }
        if (this.mConfigurationManager != null) {
            ContentValuesList switchList = this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_QOS_SWITCH);
            if (switchList != null) {
                this.mConfigurationManager.registerObserver(switchList, new AnonymousClass2());
            }
            ContentValuesList gameSceneList = this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_GAME_SCENE_APP_LIST);
            if (gameSceneList != null) {
                this.mConfigurationManager.registerObserver(gameSceneList, new AnonymousClass3());
            }
            ContentValuesList freezeSystemAppList = this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_FREEZE_SYSTEM_APP_LIST);
            if (freezeSystemAppList != null) {
                this.mConfigurationManager.registerObserver(freezeSystemAppList, new AnonymousClass4());
            }
            ContentValuesList thirdPartyAppBlackList = this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_THIRD_PART_APP_BLACK_LIST);
            if (thirdPartyAppBlackList != null) {
                this.mConfigurationManager.registerObserver(thirdPartyAppBlackList, new AnonymousClass5());
            }
            ContentValuesList speedList = this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_SPEED_LIST);
            if (speedList != null) {
                this.mConfigurationManager.registerObserver(speedList, new AnonymousClass6());
            }
            ContentValuesList allTagList = this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_ALL_TAG);
            if (allTagList != null) {
                this.mConfigurationManager.registerObserver(allTagList, new AnonymousClass7());
            }
            ContentValuesList scenesTagList = this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_SCENES_TAG);
            if (scenesTagList != null) {
                this.mConfigurationManager.registerObserver(scenesTagList, new AnonymousClass8());
            }
            ContentValuesList defaultNodeList = this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_DEFAULT_NODE_LIST);
            if (defaultNodeList != null) {
                this.mConfigurationManager.registerObserver(defaultNodeList, new AnonymousClass9());
            }
            ContentValuesList policySwitchList = this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_POLICY_SWITCH);
            if (policySwitchList != null) {
                this.mConfigurationManager.registerObserver(policySwitchList, new AnonymousClass10());
            }
            ContentValuesList preloadAppBlackList = this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_PRELOAD_APP_BLACK_LIST);
            if (preloadAppBlackList != null) {
                this.mConfigurationManager.registerObserver(preloadAppBlackList, new AnonymousClass11());
            }
        }
    }

    /* renamed from: com.vivo.services.qos.config.QoSConfigManager$2, reason: invalid class name */
    class AnonymousClass2 extends ConfigurationObserver {
        AnonymousClass2() {
        }

        public void onConfigChange(String file, String name) {
            VSlog.i(QoSConfigManager.TAG, "onConfigChange:" + file + ", name:" + name);
            QoSConfigManager.this.mHandler.post(new Runnable() { // from class: com.vivo.services.qos.config.QoSConfigManager$2$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onConfigChange$0();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onConfigChange$0() {
            QoSConfigManager.this.updateSwitchList(QoSConfigManager.this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_QOS_SWITCH));
        }
    }

    /* renamed from: com.vivo.services.qos.config.QoSConfigManager$3, reason: invalid class name */
    class AnonymousClass3 extends ConfigurationObserver {
        AnonymousClass3() {
        }

        public void onConfigChange(String file, String name) {
            VSlog.i(QoSConfigManager.TAG, "onConfigChange:" + file + ", name:" + name);
            QoSConfigManager.this.mHandler.post(new Runnable() { // from class: com.vivo.services.qos.config.QoSConfigManager$3$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onConfigChange$0();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onConfigChange$0() {
            QoSConfigManager.this.updateSceneList(QoSConfigManager.this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_GAME_SCENE_APP_LIST), QoSConfigManager.sGameProxyList);
        }
    }

    /* renamed from: com.vivo.services.qos.config.QoSConfigManager$4, reason: invalid class name */
    class AnonymousClass4 extends ConfigurationObserver {
        AnonymousClass4() {
        }

        public void onConfigChange(String file, String name) {
            VSlog.i(QoSConfigManager.TAG, "onConfigChange:" + file + ", name:" + name);
            QoSConfigManager.this.mHandler.post(new Runnable() { // from class: com.vivo.services.qos.config.QoSConfigManager$4$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onConfigChange$0();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onConfigChange$0() {
            QoSConfigManager.this.updateSceneList(QoSConfigManager.this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_FREEZE_SYSTEM_APP_LIST), FrozenConfig.sSystemAppCanFrozen);
        }
    }

    /* renamed from: com.vivo.services.qos.config.QoSConfigManager$5, reason: invalid class name */
    class AnonymousClass5 extends ConfigurationObserver {
        AnonymousClass5() {
        }

        public void onConfigChange(String file, String name) {
            VSlog.i(QoSConfigManager.TAG, "onConfigChange:" + file + ", name:" + name);
            QoSConfigManager.this.mHandler.post(new Runnable() { // from class: com.vivo.services.qos.config.QoSConfigManager$5$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onConfigChange$0();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onConfigChange$0() {
            QoSConfigManager.this.updateSceneList(QoSConfigManager.this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_THIRD_PART_APP_BLACK_LIST), FrozenConfig.sThirdPartyAppBlackList);
        }
    }

    /* renamed from: com.vivo.services.qos.config.QoSConfigManager$6, reason: invalid class name */
    class AnonymousClass6 extends ConfigurationObserver {
        AnonymousClass6() {
        }

        public void onConfigChange(String file, String name) {
            VSlog.i(QoSConfigManager.TAG, "onConfigChange:" + file + ", name:" + name);
            QoSConfigManager.this.mHandler.post(new Runnable() { // from class: com.vivo.services.qos.config.QoSConfigManager$6$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onConfigChange$0();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onConfigChange$0() {
            QoSConfigManager.this.updateSpeedList(QoSConfigManager.this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_SPEED_LIST));
        }
    }

    /* renamed from: com.vivo.services.qos.config.QoSConfigManager$7, reason: invalid class name */
    class AnonymousClass7 extends ConfigurationObserver {
        AnonymousClass7() {
        }

        public void onConfigChange(String file, String name) {
            VSlog.i(QoSConfigManager.TAG, "onConfigChange:" + file + ", name:" + name);
            QoSConfigManager.this.mHandler.post(new Runnable() { // from class: com.vivo.services.qos.config.QoSConfigManager$7$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onConfigChange$0();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onConfigChange$0() {
            QoSConfigManager.this.updateCmdlineMap(QoSConfigManager.this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_ALL_TAG));
        }
    }

    /* renamed from: com.vivo.services.qos.config.QoSConfigManager$8, reason: invalid class name */
    class AnonymousClass8 extends ConfigurationObserver {
        AnonymousClass8() {
        }

        public void onConfigChange(String file, String name) {
            VSlog.i(QoSConfigManager.TAG, "onConfigChange:" + file + ", name:" + name);
            QoSConfigManager.this.mHandler.post(new Runnable() { // from class: com.vivo.services.qos.config.QoSConfigManager$8$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() throws NumberFormatException {
                    this.f$0.lambda$onConfigChange$0();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onConfigChange$0() throws NumberFormatException {
            QoSConfigManager.this.updateSceneTagMap(QoSConfigManager.this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_SCENES_TAG));
        }
    }

    /* renamed from: com.vivo.services.qos.config.QoSConfigManager$9, reason: invalid class name */
    class AnonymousClass9 extends ConfigurationObserver {
        AnonymousClass9() {
        }

        public void onConfigChange(String file, String name) {
            VSlog.i(QoSConfigManager.TAG, "onConfigChange:" + file + ", name:" + name);
            QoSConfigManager.this.mHandler.post(new Runnable() { // from class: com.vivo.services.qos.config.QoSConfigManager$9$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onConfigChange$0();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onConfigChange$0() {
            QoSConfigManager.this.updateDefaultNote(QoSConfigManager.this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_DEFAULT_NODE_LIST));
        }
    }

    /* renamed from: com.vivo.services.qos.config.QoSConfigManager$10, reason: invalid class name */
    class AnonymousClass10 extends ConfigurationObserver {
        AnonymousClass10() {
        }

        public void onConfigChange(String file, String name) {
            VSlog.i(QoSConfigManager.TAG, "onConfigChange:" + file + ", name:" + name);
            QoSConfigManager.this.mHandler.post(new Runnable() { // from class: com.vivo.services.qos.config.QoSConfigManager$10$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() throws NumberFormatException {
                    this.f$0.lambda$onConfigChange$0();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onConfigChange$0() throws NumberFormatException {
            QoSConfigManager.this.updatePolicySwitchList(QoSConfigManager.this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_POLICY_SWITCH), false);
        }
    }

    /* renamed from: com.vivo.services.qos.config.QoSConfigManager$11, reason: invalid class name */
    class AnonymousClass11 extends ConfigurationObserver {
        AnonymousClass11() {
        }

        public void onConfigChange(String file, String name) {
            VSlog.i(QoSConfigManager.TAG, "onConfigChange:" + file + ", name:" + name);
            QoSConfigManager.this.mHandler.post(new Runnable() { // from class: com.vivo.services.qos.config.QoSConfigManager$11$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onConfigChange$0();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onConfigChange$0() {
            QoSConfigManager.this.updateSceneList(QoSConfigManager.this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_PRELOAD_APP_BLACK_LIST), QoSConfigManager.sPreloadAppBackList);
        }
    }

    private void updateStatus() throws NumberFormatException {
        if (this.mConfigurationManager != null) {
            ContentValuesList switchList = this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_QOS_SWITCH);
            ContentValuesList gameSceneList = this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_GAME_SCENE_APP_LIST);
            ContentValuesList freezeSystemAppList = this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_FREEZE_SYSTEM_APP_LIST);
            ContentValuesList thirdPartyAppBlackList = this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_THIRD_PART_APP_BLACK_LIST);
            ContentValuesList speedList = this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_SPEED_LIST);
            ContentValuesList allTagList = this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_ALL_TAG);
            ContentValuesList scenesTagList = this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_SCENES_TAG);
            ContentValuesList defaultNodeList = this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_DEFAULT_NODE_LIST);
            ContentValuesList policySwitchList = this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_POLICY_SWITCH);
            ContentValuesList preloadAppBlackList = this.mConfigurationManager.getContentValuesList(QoSConfigConstants.QOS_CONFIG_FILE, QoSConfigConstants.NAME_PRELOAD_APP_BLACK_LIST);
            updateSwitchList(switchList);
            updateSceneList(gameSceneList, sGameProxyList);
            updateSceneList(freezeSystemAppList, FrozenConfig.sSystemAppCanFrozen);
            updateSceneList(thirdPartyAppBlackList, FrozenConfig.sThirdPartyAppBlackList);
            updateSpeedList(speedList);
            updateCmdlineMap(allTagList);
            updateSceneTagMap(scenesTagList);
            updateDefaultNote(defaultNodeList);
            updatePolicySwitchList(policySwitchList, true);
            updateSceneList(preloadAppBlackList, sPreloadAppBackList);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSwitchList(ContentValuesList list) {
        boolean tempQos;
        if (list == null || list.isEmpty()) {
            updateConfigProperties();
            return;
        }
        try {
            String value = list.getValue(QoSConfigConstants.KEY_SCENE_FREEZER_ENABLE);
            if (value != null) {
                SystemState.getInstance().setSceneFreezerSupport("true".equals(value));
            }
            String value2 = list.getValue(QoSConfigConstants.KEY_FREEZE_SYSTEM_ENABLE);
            if (value2 != null) {
                SystemState.getInstance().setFreezeSystemSupport("true".equals(value2));
            }
            String value3 = list.getValue(QoSConfigConstants.KEY_DELAY_GC_ENABLE);
            if (value3 != null) {
                this.mDelayGCSupport = "true".equals(value3);
            }
            String value4 = list.getValue(QoSConfigConstants.KEY_START_APP_BOOST_ENABLE);
            if (value4 != null) {
                this.mStartAppBoostSupport = "true".equals(value4);
            }
            String value5 = list.getValue(QoSConfigConstants.KEY_UI_BOOST_TO_PRIME_ENABLE);
            if (value5 != null) {
                sUIBoostToPrimeEnable = "true".equals(value5);
            }
            String value6 = list.getValue(QoSConfigConstants.KEY_PRE_START_APP_ENABLE);
            if (value6 != null) {
                sPreStartAppSupport = "true".equals(value6);
            }
            String value7 = list.getValue(QoSConfigConstants.KEY_UI_FIRST_ENABLE);
            if (value7 != null) {
                sUiFirstSupport = "true".equals(value7);
            }
            String value8 = list.getValue(QoSConfigConstants.KEY_QOS_ENABLE);
            if (value8 != null && this.mQoSSupport != (tempQos = "1".equals(value8))) {
                this.mQoSSupport = tempQos;
                QoSUtils.setEnableQoS(this.mQoSSupport);
            }
            String value9 = list.getValue(QoSConfigConstants.KEY_GC_CONFIG_DYNAMIC_ENABLE);
            if (value9 != null) {
                this.mGcDynamicConfigSupport = "true".equals(value9);
            }
            String value10 = list.getValue(QoSConfigConstants.KEY_APP_BIGDATA_ENABLE);
            if (value10 != null) {
                mAppBigDataSupport = "true".equals(value10);
            }
            String value11 = list.getValue(QoSConfigConstants.KEY_SET_THREAD_RT_ENABLE);
            if (value11 != null) {
                sSetThreadRTSupport = "true".equals(value11);
            }
            String value12 = list.getValue(QoSConfigConstants.KEY_APP_START_FREQ_ENABLE);
            if (value12 != null) {
                sAppStartFreqSupport = "true".equals(value12);
            }
            String value13 = list.getValue(QoSConfigConstants.KEY_APP_START_SHRINKER_PROXY_ENABLE);
            if (value13 != null) {
                if (sAppStartShrinkerProxySupport && "false".equals(value13)) {
                    PreStartAppPolicy.handleSupportChange();
                }
                sAppStartShrinkerProxySupport = "true".equals(value13);
            }
            String value14 = list.getValue(QoSConfigConstants.KEY_CGROUP_LIMIT_GALLERY_VALUE);
            if (value14 != null) {
                sCGroupLimitSupport = "true".equals(value14);
            }
            updateConfigProperties();
        } catch (Exception e) {
            VSlog.w(TAG, "Failed to update switch list", e);
        }
    }

    private void updateConfigProperties() {
        SystemProperties.set(ISystemPropKey.SCREEN_FREEZER, String.valueOf(SystemState.mSceneFreezerSupport));
        SystemProperties.set(ISystemPropKey.SYSTEM_FREEZER, String.valueOf(SystemState.mFreezeSystemSupport));
        SystemProperties.set(ISystemPropKey.DELAY_GC_SUPPORT, String.valueOf(this.mDelayGCSupport && Build.IS_USER));
        SystemProperties.set(ISystemPropKey.QOS_SUPPORT, String.valueOf(this.mQoSSupport && QoSUtils.SUPPORT_QOS));
        SystemProperties.set(ISystemPropKey.QOS_START_APP_BOOST_SUPPORT, String.valueOf(this.mStartAppBoostSupport));
        SystemProperties.set(ISystemPropKey.QOS_PRE_START_APP_SUPPORT, String.valueOf(sPreStartAppSupport));
        SystemProperties.set(ISystemPropKey.QOS_GC_CONFIG_DYNAMIC_SUPPORT, String.valueOf(this.mGcDynamicConfigSupport));
        SystemProperties.set(ISystemPropKey.QOS_UI_FIRST_SUPPORT, String.valueOf(sUiFirstSupport));
        SystemProperties.set(ISystemPropKey.QOS_SET_THREAD_RT_SUPPORT, String.valueOf(sSetThreadRTSupport));
        SystemProperties.set(ISystemPropKey.QOS_APP_START_FREQ_SUPPORT, String.valueOf(sAppStartFreqSupport));
        SystemProperties.set(ISystemPropKey.APP_BIGDATA_SUPPORT, String.valueOf(mAppBigDataSupport));
        SystemProperties.set(ISystemPropKey.QOS_CGROUP_LIMIT_GALLERY_SUPPORT, String.valueOf(sCGroupLimitSupport));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSceneList(ContentValuesList list, ArrayList<String> proxy) {
        HashMap<String, ContentValues> values;
        if (list != null) {
            try {
                if (list.isEmpty() || (values = list.getValues()) == null) {
                    return;
                }
                synchronized (proxy) {
                    proxy.clear();
                    proxy.addAll(values.keySet());
                }
            } catch (Exception e) {
                VSlog.e(TAG, "Failed to update scene list", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSpeedList(ContentValuesList list) {
        HashMap<String, ContentValues> values;
        ContentValues contentValues;
        if (list != null) {
            try {
                if (list.isEmpty() || (values = list.getValues()) == null) {
                    return;
                }
                Set<String> keys = values.keySet();
                for (String key : keys) {
                    int pid = ProcessUtils.getPidForQoSProcess(key, null, false);
                    if (pid != -1 && (contentValues = values.get(key)) != null) {
                        QoSUtils.setProcessQoS(pid, contentValues.getAsInteger(key).intValue(), true);
                    }
                    VSlog.i(TAG, "updateSpeedList pid:" + pid + " package:" + key);
                }
            } catch (Exception e) {
                VSlog.e(TAG, "Failed to update speed list", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateCmdlineMap(ContentValuesList list) {
        HashMap<String, ContentValues> values;
        ContentValues contentValues;
        if (list != null && !list.isEmpty() && (values = list.getValues()) != null) {
            Set<String> tags = values.keySet();
            for (String tag : tags) {
                if (!TextUtils.isEmpty(tag) && (contentValues = values.get(tag)) != null) {
                    String value = contentValues.getAsString(tag);
                    if (!TextUtils.isEmpty(value)) {
                        String[] cmdlineInfo = value.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                        int length = cmdlineInfo.length;
                        String prefix = null;
                        String postfix = null;
                        boolean isJava = length == 1 ? "1".equals(cmdlineInfo[0]) : false;
                        if (length == 2) {
                            prefix = cmdlineInfo[1];
                        }
                        if (length == 3) {
                            postfix = cmdlineInfo[2];
                        }
                        VSlog.i(TAG, "updateCmdlineMap isJava:" + isJava + " prefix:" + prefix + " postfix:" + postfix);
                        updateCmdlineMap(tag, isJava, prefix, postfix);
                    }
                }
            }
        }
    }

    private void updateCmdlineMap(String tag, boolean isJava, String prefix, String postfix) {
        if (TextUtils.isEmpty(tag) || TextUtils.isEmpty(prefix)) {
            return;
        }
        synchronized (sTagCmdlineMap) {
            QoSProcess process = sTagCmdlineMap.get(tag);
            if (process == null) {
                sTagCmdlineMap.put(tag, new QoSProcess(isJava, prefix, postfix, false, 0, 0));
            } else {
                if (!process.mIsJava && checkCommandForPid(process.mPid, process.mPrefix, process.mPostfix, process.mFullMatch)) {
                    return;
                }
                process.mPrefix = prefix;
                process.mPostfix = postfix;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSceneTagMap(ContentValuesList list) throws NumberFormatException {
        ContentValues contentValues;
        if (list != null && !list.isEmpty()) {
            HashMap<String, ContentValues> values = list.getValues();
            if (values != null) {
                Set<String> sceneIds = values.keySet();
                for (String sceneId : sceneIds) {
                    if (!TextUtils.isEmpty(sceneId) && (contentValues = values.get(sceneId)) != null) {
                        String value = contentValues.getAsString(sceneId);
                        if (!TextUtils.isEmpty(value)) {
                            String[] sceneTagInfoList = value.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                            int length = sceneTagInfoList.length;
                            char c = 0;
                            int i = 0;
                            while (i < length) {
                                String sceneTagInfo = sceneTagInfoList[i];
                                if (!TextUtils.isEmpty(sceneTagInfo)) {
                                    String[] sceneTag = sceneTagInfo.split("=");
                                    if (sceneTag.length == 2) {
                                        try {
                                            String tag = sceneTag[c];
                                            int qosValue = Integer.parseInt(sceneTag[1]);
                                            VSlog.i(TAG, "updateSceneTagMap sceneId:" + sceneId + " tag:" + tag + " qosValue:" + qosValue);
                                            try {
                                                updateSceneTagMap(Integer.parseInt(sceneId), tag, qosValue);
                                            } catch (Exception e) {
                                                e = e;
                                                VSlog.e(TAG, "", e);
                                                i++;
                                                c = 0;
                                            }
                                        } catch (Exception e2) {
                                            e = e2;
                                        }
                                    }
                                }
                                i++;
                                c = 0;
                            }
                        }
                    }
                }
            }
        }
    }

    private void updateSceneTagMap(int sceneId, String tagName, int level) {
        if (TextUtils.isEmpty(tagName)) {
            return;
        }
        synchronized (sSceneTagMap) {
            ArrayList<SceneQoSTag> sceneTagList = sSceneTagMap.get(sceneId);
            if (sceneTagList == null) {
                ArrayList<SceneQoSTag> sceneTagList2 = new ArrayList<>();
                sceneTagList2.add(new SceneQoSTag(tagName, level));
                sSceneTagMap.put(sceneId, sceneTagList2);
            } else {
                Iterator<SceneQoSTag> it = sceneTagList.iterator();
                while (it.hasNext()) {
                    SceneQoSTag sceneTag = it.next();
                    if (sceneTag != null && !TextUtils.isEmpty(tagName) && tagName.equals(sceneTag.mTagName)) {
                        if (sceneId == 15) {
                            setBootUpProcessQos(tagName, sceneTag.mQoSLevel, level);
                        }
                        sceneTag.mQoSLevel = level;
                        return;
                    }
                }
                sceneTagList.add(new SceneQoSTag(tagName, level));
            }
            if (sceneId == 15) {
                setBootUpProcessQos(tagName, 0, level);
            }
        }
    }

    private void setBootUpProcessQos(String tagName, int oldLevel, int newLevel) {
        int pid;
        QoSProcess process = getQoSProcess(tagName);
        if (process == null || (pid = getPidForQoSProcess(process)) <= 0) {
            return;
        }
        if (oldLevel == 0) {
            QoSUtils.setProcessQoS(pid, newLevel, true);
        } else if (newLevel == 0) {
            QoSUtils.setProcessQoS(pid, oldLevel, false);
        } else {
            QoSUtils.setProcessQoS(pid, oldLevel, false);
            QoSUtils.setProcessQoS(pid, newLevel, true);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateDefaultNote(ContentValuesList list) {
        HashMap<String, ContentValues> values;
        ContentValues contentValues;
        if (list != null && !list.isEmpty() && (values = list.getValues()) != null) {
            Set<String> nodes = values.keySet();
            for (String node : nodes) {
                if (!TextUtils.isEmpty(node) && (contentValues = values.get(node)) != null) {
                    String value = contentValues.getAsString(node);
                    if (!TextUtils.isEmpty(value)) {
                        try {
                            JniTool.writeFile(node, value);
                            if (QoSConstants.RSC_DEP_LIST_ENABLE.equals(node) && "0".equals(value)) {
                                sRscDepListSupport = false;
                            }
                            if (DEBUG) {
                                VSlog.d(TAG, "updateDefaultNote node:" + node + " value:" + value);
                            }
                        } catch (Exception e) {
                            VSlog.e(TAG, "updateDefaultNote failed!!!", e);
                        }
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updatePolicySwitchList(ContentValuesList list, boolean onlySetConfig) throws NumberFormatException {
        HashMap<String, ContentValues> values;
        ContentValues contentValues;
        if (list != null && !list.isEmpty() && (values = list.getValues()) != null) {
            Set<String> policyIdList = values.keySet();
            for (String policyId : policyIdList) {
                if (!TextUtils.isEmpty(policyId) && (contentValues = values.get(policyId)) != null) {
                    String enable = contentValues.getAsString(policyId);
                    if (!TextUtils.isEmpty(enable)) {
                        try {
                            String version = contentValues.getAsString("version");
                            int policy = Integer.parseInt(policyId);
                            boolean start = "true".equals(enable);
                            int i = 1;
                            PolicyConfigManager.getInstance().setPolicyConfig(policy, start, TextUtils.isEmpty(version) ? 1 : Integer.parseInt(version));
                            if (!onlySetConfig) {
                                PolicyConfigManager policyConfigManager = PolicyConfigManager.getInstance();
                                if (!TextUtils.isEmpty(version)) {
                                    i = Integer.parseInt(version);
                                }
                                policyConfigManager.enablePolicy(policy, start, i);
                            }
                            if (DEBUG) {
                                VSlog.d(TAG, "updatePolicySwitchList policyId:" + policyId + " enable:" + enable);
                            }
                        } catch (Exception e) {
                            VSlog.e(TAG, "updatePolicySwitchList failed!!!", e);
                        }
                    }
                }
            }
        }
    }

    private ArrayList<SceneQoSTag> updateQoSTagPid(ArrayList<SceneQoSTag> tags) {
        QoSProcess process;
        if (tags == null || tags.isEmpty()) {
            return new ArrayList<>();
        }
        ArrayList<SceneQoSTag> newTags = new ArrayList<>();
        Iterator<SceneQoSTag> it = tags.iterator();
        while (it.hasNext()) {
            SceneQoSTag tag = it.next();
            if (tag != null && tag.mQoSLevel != 0 && (process = getQoSProcess(tag.mTagName)) != null) {
                int pid = getPidForQoSProcess(process);
                if (pid > 0) {
                    tag.mPid = pid;
                    newTags.add(tag);
                } else {
                    VSlog.w(TAG, "updateQoSTagPid fail:" + tag.mTagName);
                }
            }
        }
        return newTags;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initCmdlineMapPid() {
        int[] pids = Process.getPids("/proc", new int[1024]);
        if (pids == null) {
            return;
        }
        for (int pid : pids) {
            if (pid > 0) {
                String cmd = ProcessUtils.getCmdline(pid);
                if (TextUtils.isEmpty(cmd)) {
                    String comm = ProcessUtils.getComm(pid);
                    setPidForQoSKernelProcess(comm, pid);
                } else {
                    setPidForQoSProcess(cmd, pid);
                }
            }
        }
    }

    public ArraySet<Integer> getQcrilNrdList() {
        return this.mQcrilNrdList;
    }

    public QoSProcess getQoSProcess(String tag) {
        QoSProcess qoSProcess;
        if (!TextUtils.isEmpty(tag)) {
            synchronized (sTagCmdlineMap) {
                qoSProcess = sTagCmdlineMap.get(tag);
            }
            return qoSProcess;
        }
        return null;
    }

    public QoSProcess getQoSKernelProcess(String tag) {
        QoSProcess qoSProcess;
        if (!TextUtils.isEmpty(tag)) {
            synchronized (sTagCommMap) {
                qoSProcess = sTagCommMap.get(tag);
            }
            return qoSProcess;
        }
        return null;
    }

    private void setPidForQoSProcess(String cmd, int pid) {
        QoSProcess process;
        if (pid <= 0 || TextUtils.isEmpty(cmd)) {
            return;
        }
        synchronized (sTagCmdlineMap) {
            Set<String> keySet = sTagCmdlineMap.keySet();
            Iterator<String> it = keySet.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                String tag = it.next();
                if (!TextUtils.isEmpty(tag) && (process = sTagCmdlineMap.get(tag)) != null && !process.mIsJava && process.mPid <= 0 && !TextUtils.isEmpty(process.mPrefix)) {
                    if (process.mFullMatch) {
                        if (cmd.equals(process.mPrefix)) {
                            process.mPid = pid;
                            break;
                        }
                    } else if (cmd.startsWith(process.mPrefix)) {
                        if (TextUtils.isEmpty(process.mPostfix)) {
                            if (cmd.equals(QoSConfigConstants.CMDLINE_QCRILNRD)) {
                                this.mQcrilNrdList.add(Integer.valueOf(pid));
                            } else {
                                process.mPid = pid;
                            }
                        } else if (cmd.endsWith(process.mPostfix)) {
                            process.mPid = pid;
                            break;
                        }
                    }
                }
            }
        }
    }

    private void setPidForQoSKernelProcess(String comm, int pid) {
        QoSProcess process;
        if (pid <= 0 || TextUtils.isEmpty(comm)) {
            return;
        }
        synchronized (sTagCommMap) {
            process = sTagCommMap.get(comm);
        }
        if (process != null && comm.equals(process.mPrefix)) {
            process.mPid = pid;
        }
    }

    public int getPidForQoSProcess(QoSProcess process) {
        ProcessInfo processInfo;
        ProcessInfo processInfo2;
        if (process == null || TextUtils.isEmpty(process.mPrefix)) {
            return -1;
        }
        if (process.mIsJava) {
            if (process.mPid > 0 && (processInfo2 = this.mAppManager.getProcessInfo(process.mPid)) != null && process.mPrefix.equals(processInfo2.mProcName)) {
                return process.mPid;
            }
            if (process.mUid > 0 && (processInfo = this.mAppManager.getProcessInfo(process.mUid, process.mPrefix)) != null) {
                process.mPid = processInfo.mPid;
                return process.mPid;
            }
            List<ProcessInfo> pros = this.mAppManager.getProcessInfoListForProcName(process.mPrefix);
            for (ProcessInfo processInfo3 : pros) {
                if (UserHandle.getUserId(processInfo3.mUid) == 0) {
                    process.mPid = processInfo3.mPid;
                    process.mUid = processInfo3.mUid;
                    return process.mPid;
                }
            }
        } else {
            if (process.mPid > 0 && checkCommandForPid(process.mPid, process.mPrefix, process.mPostfix, process.mFullMatch)) {
                return process.mPid;
            }
            int pid = ProcessUtils.getPidForQoSProcess(process.mPrefix, process.mPostfix, process.mFullMatch);
            if (pid > 0) {
                process.mPid = pid;
                return pid;
            }
        }
        return -1;
    }

    private boolean checkCommandForPid(int pid, String prefix, String postfix, boolean fullMatch) {
        if (pid <= 0 || TextUtils.isEmpty(prefix)) {
            return false;
        }
        String cmdline = ProcessUtils.getCmdline(pid);
        if (TextUtils.isEmpty(cmdline)) {
            return false;
        }
        if (fullMatch) {
            return cmdline.equals(prefix);
        }
        if (cmdline.startsWith(prefix)) {
            return TextUtils.isEmpty(postfix) || cmdline.endsWith(postfix);
        }
        return false;
    }

    public static class QoSProcess {
        public final boolean mFullMatch;
        public final boolean mIsJava;
        public int mPid;
        public String mPostfix;
        public String mPrefix;
        public int mUid;

        public QoSProcess(boolean isJava, String prefix, String postfix, boolean fullMatch, int uid, int pid) {
            this.mIsJava = isJava;
            this.mPrefix = prefix;
            this.mPostfix = postfix;
            this.mFullMatch = fullMatch;
            this.mPid = pid;
            this.mUid = uid;
        }

        public QoSProcess(boolean isJava, String prefix, int uid) {
            this(isJava, prefix, null, false, uid, 0);
        }

        public QoSProcess(String prefix, String postfix) {
            this(false, prefix, postfix, false, 0, 0);
        }

        public QoSProcess(String prefix, boolean fullMatch) {
            this(false, prefix, null, fullMatch, 0, 0);
        }

        public QoSProcess(String prefix) {
            this(false, prefix, null, false, 0, 0);
        }
    }

    public static class SceneQoSTag {
        public int mPid = -1;
        public int mQoSLevel;
        public final String mTagName;

        public SceneQoSTag(String tagName, int qosLevel) {
            this.mTagName = tagName;
            this.mQoSLevel = qosLevel;
        }
    }

    private void registerOtherObserver() {
        if (this.mContext != null) {
            this.mContentResolver = this.mContext.getContentResolver();
            MyContentObserver myContentObserver = new MyContentObserver(this.mHandler);
            try {
                this.mContentResolver.registerContentObserver(TIME_MANAGER_FUNCTION_SWITCH_URI, false, myContentObserver, -1);
                this.mContentResolver.registerContentObserver(APP_LIST_CONTENT_URI, false, myContentObserver, -1);
                this.mHandler.post(new Runnable() { // from class: com.vivo.services.qos.config.QoSConfigManager$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.getHealthTimeControl();
                    }
                });
                this.mHandler.post(new Runnable() { // from class: com.vivo.services.qos.config.QoSConfigManager$$ExternalSyntheticLambda2
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.updateAppLockData();
                    }
                });
            } catch (Exception e) {
                VSlog.e(TAG, "cannot registerContentObserver ", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getHealthTimeControl() {
        try {
            this.mHealthTimeControlState = Settings.Secure.getInt(this.mContentResolver, KEY_TIME_MANAGER_FUNCTION_SWITCH, 0) == this.TIME_MANAGER_FUNCTION_ENABLE;
            VSlog.v(TAG, "TimeControlInterceptor healthTimeControlState: " + this.mHealthTimeControlState);
        } catch (Exception e) {
            VSlog.e(TAG, "getHealthTimeControl, error ", e);
        }
    }

    public boolean isHealthTimeControlOpen() {
        return this.mHealthTimeControlState;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateAppLockData() {
        try {
            Cursor cursor = this.mContentResolver.query(APP_LIST_CONTENT_URI, null, "locked = ?", new String[]{"1"}, null);
            if (cursor != null) {
                try {
                    synchronized (this.mAppLockList) {
                        if (this.mAppLockList.size() != cursor.getCount()) {
                            this.mAppLockList.clear();
                            while (cursor.moveToNext()) {
                                int pkgNameIndex = cursor.getColumnIndex("packagename");
                                String pkgName = cursor.getString(pkgNameIndex);
                                this.mAppLockList.add(pkgName);
                            }
                        } else {
                            if (cursor != null) {
                                cursor.close();
                                return;
                            }
                            return;
                        }
                    }
                } finally {
                }
            }
            synchronized (this.mAppLockList) {
                this.mAppLockOpen = this.mAppLockList.size() != 0;
            }
            VSlog.i(TAG, "onChange postSize : " + this.mAppLockList + "  isOpen:" + this.mAppLockOpen);
            if (cursor != null) {
                cursor.close();
            }
        } catch (Exception e) {
            VSlog.i(TAG, " updateAppLockData failed: " + e);
        }
    }

    public boolean isAppLockPackage(String packageName) {
        synchronized (this.mAppLockList) {
            if (this.mAppLockOpen) {
                return this.mAppLockList.contains(packageName);
            }
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    final class MyContentObserver extends ContentObserver {
        public MyContentObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            super.onChange(selfChange, uri);
            if (QoSConfigManager.TIME_MANAGER_FUNCTION_SWITCH_URI.equals(uri)) {
                Handler handler = QoSConfigManager.this.mHandler;
                final QoSConfigManager qoSConfigManager = QoSConfigManager.this;
                handler.post(new Runnable() { // from class: com.vivo.services.qos.config.QoSConfigManager$MyContentObserver$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        qoSConfigManager.getHealthTimeControl();
                    }
                });
            } else if (QoSConfigManager.APP_LIST_CONTENT_URI.equals(uri)) {
                VSlog.v(QoSConfigManager.TAG, "AppLock APP_LIST_CONTENT_URI change = : ");
                Handler handler2 = QoSConfigManager.this.mHandler;
                final QoSConfigManager qoSConfigManager2 = QoSConfigManager.this;
                handler2.post(new Runnable() { // from class: com.vivo.services.qos.config.QoSConfigManager$MyContentObserver$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        qoSConfigManager2.updateAppLockData();
                    }
                });
            }
        }
    }
}
