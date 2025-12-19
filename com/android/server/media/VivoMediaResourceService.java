package com.android.server.media;

import android.app.ActivityManager;
import android.app.ActivityManagerNative;
import android.app.IVivoProcessObserver;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Resources;
import android.graphics.BitmapFactory;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.os.RemoteException;
import android.os.SystemProperties;
import com.android.server.IFreezeStateHelper;
import com.android.server.VivoSystemServiceFactory;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.media.IVivoMediaResourceService;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.wm.VivoDragDropReport;
import com.vivo.common.utils.VLog;
import com.vivo.services.aod.Constants;
import com.vivo.services.autorecover.SystemAutoRecoverService;
import com.vivo.services.qos.config.QoSConfigConstants;
import com.vivo.services.qos.event.VBoostEventConstants;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.vpivot.utils.PivotConstant;
import com.vivo.vcodetransbase.EventTransfer;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/* loaded from: classes.dex */
public class VivoMediaResourceService extends IVivoMediaResourceService.Stub {
    public static final String ACTION_CLOSE_CAMERA = "com.android.camera.ACTION_CLOSE_CAMERA";
    public static final String ACTION_OPEN_CAMERA = "com.android.camera.ACTION_OPEN_CAMERA";
    private static final boolean DEBUG = true;
    private static final String LDS_PKG_NAME = "com.ludashi.benchmark";
    public static final int MM_SCENES_BACKROUND = 2;
    public static final int MM_SCENES_FOREGROUND = 1;
    public static final int MM_SCENES_OPENCAMERA = 3;
    public static final int MM_SCENES_UNKNOWN = 0;
    public static final int MM_SCENES_WECHAT_TRANSCODING = 4;
    public static final int POLICY_TYPE_USE_NON_IDLE_CPU = 1;
    public static final String SERVICE_NAME = "vivo_media_resource_service";
    private static final String SWITCH_PROP = "persist.vivo.audio.feature.vivomediaresource_monitor.enable";
    private static final String TAG = "VivoMediaResource";
    public static final int TYPE_AUDIO_DECODER = 3;
    public static final int TYPE_AUDIO_ENCODER = 2;
    public static final int TYPE_REPORT_REQUEST = 4;
    public static final int TYPE_VIDEO_DECODER = 1;
    public static final int TYPE_VIDEO_ENCODER = 0;
    private static final int WORK_MSG_PFMC_DECODE_BITMAP_EVENT = 12;
    private static final int WORK_MSG_PFMC_RELEASE_BITMAP_EVENT = 13;
    private static final int WORK_MSG_PING_BINDER = 10;
    private static final int WORK_MSG_REPORT_EVENT = 11;
    private ActivityManager mActivityManager;
    private Context mContext;
    private Thread mLooper;
    private BroadcastReceiver mReceiver;
    private monitorTask mTask;
    WorkerThread mWorkThread;
    public static int MAX_SUPPORT_CODEC_NUM = 0;
    public static long MAX_SUPPORT_MACROBLOCKS = 0;
    public static int mSupportPolicy = 0;
    public static int mCheckedPolicy = 0;
    private int mCurrentScenes = 0;
    private boolean mDisableBury = false;
    private boolean mEnableReport = false;
    private String mCameraOpenProcess = "";
    private String mForegroundProcess = "";
    private final Object mLock = new Object();
    private final Object mTableLck = new Object();
    private VideoChatMonitor mVcEncodeMonitor = null;
    private VideoChatMonitor mVcDecodeMonitor = null;
    private IFreezeStateHelper mVivoFreezeState = null;
    private IVivoProcessObserver mProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.android.server.media.VivoMediaResourceService.1
        int mCurrentFgAppPid = 0;

        public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
            if (foregroundActivities) {
                VivoMediaResourceService.this.mForegroundProcess = packageName;
            }
            String ProxyControlProp = SystemProperties.get("persist.vivo.audio.feature.vivobitmap_optimize.enable", SystemAutoRecoverService.VALUE_SWITCH_OFF);
            if (ProxyControlProp != null) {
                if ((ProxyControlProp.equalsIgnoreCase("on") || ProxyControlProp.equalsIgnoreCase("true")) && packageName != null && isSpecProcessName(packageName)) {
                    if (this.mCurrentFgAppPid != pid) {
                        this.mCurrentFgAppPid = pid;
                    }
                    VLog.d(VivoMediaResourceService.TAG, "onForegroundActivitiesChanged, pkgName: " + packageName + ", pid: " + pid + ", uid: " + uid);
                    Message message = Message.obtain();
                    message.what = 12;
                    VivoMediaResourceService.this.mWorkerHandler.sendMessage(message);
                }
            }
        }

        public void onProcessDied(int pid, int uid, String packageName, String processName) {
            if (this.mCurrentFgAppPid == pid) {
                VLog.d(VivoMediaResourceService.TAG, "onProcessDied, pid: " + String.valueOf(pid));
                Message message = Message.obtain();
                message.what = 13;
                VivoMediaResourceService.this.mWorkerHandler.sendMessage(message);
            }
        }

        public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
        }

        public void onProcessCreated(int pid, int uid, String packageName, String processName) {
        }

        private boolean isSpecProcessName(String src) {
            return src.equals(VivoMediaResourceService.LDS_PKG_NAME);
        }
    };
    private boolean mExitAll = false;
    private Map<Integer, IBinder> mMonitorTable = new HashMap();
    private Map<Integer, Boolean> mMonitorResult = new HashMap();
    private Map<Integer, String> mProcessMap = new HashMap();
    private Map<Integer, Long> mNewInstance = new HashMap();
    private final Map<Integer, List<ResourceInfo>> mVdecStore = new ConcurrentHashMap();
    private final Map<Integer, List<ResourceInfo>> mVencStore = new ConcurrentHashMap();
    private final Map<Integer, List<ResourceInfo>> mAdecStore = new ConcurrentHashMap();
    private final Map<Integer, List<ResourceInfo>> mAencStore = new ConcurrentHashMap();
    private final Map<Integer, PolicyInfo> mPolicyStore = new ConcurrentHashMap();
    private WorkerHandle mWorkerHandler = null;
    private boolean isResourceError = false;
    private long resErrReclaimTimeGapMs = 120000;

    private void checkPlatformLimited() {
        String prop = SystemProperties.get(ISystemPropKey.PRODUCT_PLATFORM);
        if (prop == null) {
            return;
        }
        MAX_SUPPORT_MACROBLOCKS = SystemProperties.getLong("persist.vivo.media.codecs.macroblocks", 0L);
        if (MAX_SUPPORT_MACROBLOCKS == 0) {
            if (prop.equalsIgnoreCase("SM8450")) {
                MAX_SUPPORT_MACROBLOCKS = 7833600L;
            } else if (prop.equalsIgnoreCase("SM8350") || prop.equalsIgnoreCase("SM8250")) {
                MAX_SUPPORT_MACROBLOCKS = 7776000L;
            } else if (prop.equalsIgnoreCase("SM8150")) {
                MAX_SUPPORT_MACROBLOCKS = 3916800L;
            } else if (prop.equalsIgnoreCase("SM7325")) {
                MAX_SUPPORT_MACROBLOCKS = 1944000L;
            } else if (prop.equalsIgnoreCase("SM7250")) {
                MAX_SUPPORT_MACROBLOCKS = 1958400L;
            } else if (prop.equalsIgnoreCase("SM7150") || prop.equalsIgnoreCase("SM7125")) {
                MAX_SUPPORT_MACROBLOCKS = 1216800L;
            } else if (prop.equalsIgnoreCase("SM6375") || prop.equalsIgnoreCase("SM6225")) {
                MAX_SUPPORT_MACROBLOCKS = 816000L;
            } else if (prop.equalsIgnoreCase("SM6150") || prop.equalsIgnoreCase("SM6125")) {
                MAX_SUPPORT_MACROBLOCKS = 1216800L;
            } else if (prop.equalsIgnoreCase("SM6115") || prop.equalsIgnoreCase("SM4350") || prop.equalsIgnoreCase("SM4250")) {
                MAX_SUPPORT_MACROBLOCKS = 816000L;
            } else if (prop.equalsIgnoreCase("SM6450")) {
                MAX_SUPPORT_MACROBLOCKS = 1944000L;
            }
        }
        if (prop.startsWith("SM") || prop.startsWith("sm")) {
            MAX_SUPPORT_CODEC_NUM = 16;
        }
        String prop2 = SystemProperties.get(ISystemPropKey.VERSION_OVERSEA);
        if (prop2 != null && prop2.equals("yes")) {
            VLog.d(TAG, "overseas version");
            this.mDisableBury = true;
            String country = SystemProperties.get("ro.product.country.region");
            if (country != null && country.equals("IN")) {
                this.mDisableBury = false;
                VLog.d(TAG, "india version");
            }
        }
    }

    public VivoMediaResourceService(Context context) {
        byte b = 0;
        this.mReceiver = null;
        this.mActivityManager = null;
        this.mLooper = null;
        this.mTask = null;
        this.mWorkThread = null;
        this.mContext = context;
        checkPlatformLimited();
        if (this.mContext != null) {
            IntentFilter intentFilter = new IntentFilter();
            this.mReceiver = new MyBroadcastReceiver();
            intentFilter.addAction(ACTION_CLOSE_CAMERA);
            intentFilter.addAction(ACTION_OPEN_CAMERA);
            this.mContext.registerReceiver(this.mReceiver, intentFilter, 2);
            this.mActivityManager = (ActivityManager) this.mContext.getSystemService(VivoFirewall.TYPE_ACTIVITY);
        }
        if (this.mWorkThread == null) {
            this.mWorkThread = new WorkerThread();
            if (this.mWorkThread != null) {
                this.mWorkThread.start();
            }
        }
        if (this.mTask == null) {
            VLog.d(TAG, "run VivoMonitorClock");
            this.mTask = new monitorTask();
            this.mLooper = new Thread(this.mTask, "VivoMonitorClock");
            if (this.mLooper != null) {
                this.mLooper.start();
            }
        }
        if (this.mProcessObserver != null) {
            try {
                ActivityManagerNative.getDefault().registerVivoProcessObserver(this.mProcessObserver, 5);
            } catch (Exception e) {
                VLog.e(TAG, "error registerProcessObserver " + e);
            }
        }
    }

    private class PolicyInfo {
        static final String CPU_SCHED_NODE = "/proc/sys/walt/sched_unbin_cur_task";
        private static final String CPU_SCHED_UNBIN_CFG_PROP = "persist.vivo.audio.feature.vdec.cpu.unbin.config";
        private static final String CPU_SCHED_UNBIN_ENABLE_PROP = "persist.vivo.audio.feature.vdec.cpu.unbin.enable";
        public int mEnabledPolicy;
        public int mHwDecoderCount;
        public int mPid;

        private PolicyInfo() {
            this.mEnabledPolicy = 0;
            this.mHwDecoderCount = 0;
        }

        public static boolean supportPolicy(int policyId) {
            String prop;
            if ((VivoMediaResourceService.mCheckedPolicy & policyId) == 0) {
                if (policyId == 1 && (prop = SystemProperties.get(CPU_SCHED_UNBIN_ENABLE_PROP, SystemAutoRecoverService.VALUE_SWITCH_OFF)) != null && (prop.equalsIgnoreCase("on") || prop.equalsIgnoreCase("true"))) {
                    VivoMediaResourceService.mSupportPolicy |= 1;
                }
                VivoMediaResourceService.mCheckedPolicy |= policyId;
                VLog.d(VivoMediaResourceService.TAG, "supportPolicy check policyId:" + policyId + " result:" + VivoMediaResourceService.mSupportPolicy);
            }
            return (VivoMediaResourceService.mSupportPolicy & policyId) != 0;
        }

        public static boolean canEnablePolicy(int policyId, String pkgName) {
            if (policyId != 1) {
                return false;
            }
            String sysCfg = SystemProperties.get(CPU_SCHED_UNBIN_CFG_PROP, "config-on");
            if (sysCfg.equals("config-on") && pkgName.equals("com.tencent.wemeet.app")) {
                return true;
            }
            if (sysCfg.equals("all-off")) {
                return false;
            }
            if (!sysCfg.equals("all-on") && !sysCfg.equals(pkgName)) {
                return false;
            }
            return true;
        }

        public boolean enablePolicy(int policyId) throws IOException {
            boolean success = true;
            if ((this.mEnabledPolicy & policyId) == 0) {
                VLog.d(VivoMediaResourceService.TAG, "enablePolicy pid:" + this.mPid + " policy:" + policyId);
                if (policyId == 1) {
                    boolean result = writeNode(Integer.toString(this.mPid), CPU_SCHED_NODE);
                    if (!result) {
                        VLog.d(VivoMediaResourceService.TAG, "enablePolicy fail");
                        success = false;
                        VivoMediaResourceService.mSupportPolicy &= -2;
                    }
                }
                if (success) {
                    this.mEnabledPolicy |= policyId;
                }
            }
            return success;
        }

        public boolean disablePolicy(int policyId) throws IOException {
            if ((this.mEnabledPolicy & policyId) != 0) {
                VLog.d(VivoMediaResourceService.TAG, "disablePolicy pid:" + this.mPid + " policy:" + policyId);
                if (policyId == 1) {
                    boolean result = writeNode(Integer.toString(0), CPU_SCHED_NODE);
                    if (!result) {
                        VLog.d(VivoMediaResourceService.TAG, "disablePolicy fail");
                    }
                }
                if (1 != 0) {
                    this.mEnabledPolicy &= ~policyId;
                    if (this.mEnabledPolicy == 0) {
                        VLog.d(VivoMediaResourceService.TAG, "remove policy for pid:" + this.mPid);
                        VivoMediaResourceService.this.mPolicyStore.remove(Integer.valueOf(this.mPid));
                    }
                }
            }
            return true;
        }

        int reset() throws IOException {
            VLog.d(VivoMediaResourceService.TAG, "reset policy pid:" + this.mPid + " policy:" + this.mEnabledPolicy);
            if (this.mEnabledPolicy != 0) {
                for (int i = 0; i < 31; i++) {
                    int policyId = 1 << i;
                    if ((this.mEnabledPolicy & policyId) != 0) {
                        disablePolicy(policyId);
                    }
                    if (this.mEnabledPolicy == 0) {
                        return 0;
                    }
                }
                return 0;
            }
            return 0;
        }

        /* JADX WARN: Unsupported multi-entry loop pattern (BACK_EDGE: B:7:0x003e -> B:23:0x0052). Please report as a decompilation issue!!! */
        private static boolean writeNode(String value, String path) throws IOException {
            boolean ret = true;
            String path2 = path.trim();
            FileOutputStream nodeWriter = null;
            VLog.d(VivoMediaResourceService.TAG, "writeNode:" + value + " to-> " + path2);
            try {
            } catch (Exception e2) {
                VLog.e(VivoMediaResourceService.TAG, "closeWriteNode error:", e2);
            }
            try {
                try {
                    nodeWriter = new FileOutputStream(path2);
                    nodeWriter.write(value.getBytes());
                    nodeWriter.close();
                } catch (Exception e) {
                    VLog.e(VivoMediaResourceService.TAG, "writeNode error:", e);
                    ret = false;
                    if (nodeWriter != null) {
                        nodeWriter.close();
                    }
                }
                return ret;
            } catch (Throwable th) {
                if (nodeWriter != null) {
                    try {
                        nodeWriter.close();
                    } catch (Exception e22) {
                        VLog.e(VivoMediaResourceService.TAG, "closeWriteNode error:", e22);
                    }
                }
                throw th;
            }
        }

        /* JADX WARN: Unsupported multi-entry loop pattern (BACK_EDGE: B:11:0x0023 -> B:32:0x0037). Please report as a decompilation issue!!! */
        private static String readNode(String path) throws IOException {
            FileInputStream nodeReader = null;
            try {
            } catch (Exception e2) {
                VLog.e(VivoMediaResourceService.TAG, "closeReadNode error:", e2);
            }
            try {
                try {
                    nodeReader = new FileInputStream(path);
                    byte[] buffer = new byte[1024];
                    int length = nodeReader.read(buffer);
                    value = length >= 0 ? new String(buffer, 0, length) : null;
                    nodeReader.close();
                } catch (Exception e) {
                    VLog.e(VivoMediaResourceService.TAG, "readNode error:", e);
                    if (nodeReader != null) {
                        nodeReader.close();
                    }
                }
                VLog.d(VivoMediaResourceService.TAG, "readNode:" + path + " value:" + value);
                return value;
            } catch (Throwable th) {
                if (nodeReader != null) {
                    try {
                        nodeReader.close();
                    } catch (Exception e22) {
                        VLog.e(VivoMediaResourceService.TAG, "closeReadNode error:", e22);
                    }
                }
                throw th;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public PolicyInfo getPolicy(int pid, boolean create) {
        PolicyInfo info = this.mPolicyStore.get(Integer.valueOf(pid));
        if (create && info == null) {
            PolicyInfo info2 = new PolicyInfo();
            info2.mPid = pid;
            VLog.i(TAG, "add policy for pid:" + pid);
            this.mPolicyStore.put(Integer.valueOf(pid), info2);
            return info2;
        }
        return info;
    }

    private class ResourceInfo {
        public int bitrate;
        public long cid;
        public String componentName;
        public Map<String, String> extParam;
        public int framerate;
        public int height;
        public String mime;
        public int prio;
        public int type;
        public int width;
        public long addResTimeMs = System.currentTimeMillis();
        public boolean bRunning = false;
        public boolean bErrReport = false;

        public ResourceInfo(long c, int t, int w, int h, int b, int f, int p, String name, String mime, String[] key, String[] val) {
            this.cid = c;
            this.type = t;
            this.width = w;
            this.height = h;
            this.bitrate = b;
            this.framerate = f;
            this.prio = p;
            this.componentName = name;
            this.mime = mime;
            this.extParam = null;
            for (int j = 0; j < key.length; j++) {
                if (this.extParam == null) {
                    this.extParam = new HashMap();
                }
                this.extParam.put(key[j], val[j]);
            }
        }

        public String getRenderTime() {
            return this.extParam.get("render_time");
        }

        public String toString() {
            String FrameCount = this.extParam.get("render_c");
            String DataSpace = this.extParam.get("color");
            String RenderTime = this.extParam.get("render_time");
            String apName = this.extParam.get("app_apk");
            String crop_w = this.extParam.get("crop_w");
            String crop_h = this.extParam.get("crop_h");
            String bitrate = this.extParam.get("bitrate");
            String bitrate_mode = this.extParam.get("bitrate-mode");
            String set_color = this.extParam.get("set_color");
            String set_bitrate = this.extParam.get("set_bitrate");
            return this.cid + ", " + this.componentName + ", " + this.width + "x" + this.height + ", " + FrameCount + ", " + DataSpace + ", " + RenderTime + ", " + apName + ", " + crop_w + "x" + crop_h + ", " + bitrate + ", " + bitrate_mode + ", " + set_color + ", " + set_bitrate;
        }
    }

    private class VideoChatMonitor {
        public Map<Integer, Integer> W1280_bitrate;
        public Map<Integer, Integer> W1920_bitrate;
        public Map<Integer, Integer> W480_bitrate;
        public Map<Integer, Integer> W640_bitrate;
        public boolean mIsEncoder;
        public ResourceInfo mOriginInfo;
        public Map<Integer, Integer> res_time;
        public int mCurWidth = -1;
        public int mCurHeight = -1;
        public long mAvgFps = 0;
        public int mMinFps = 0;
        public int mLessFps_time = 0;
        public boolean mIsRunning = true;

        public VideoChatMonitor(ResourceInfo oriInfo, boolean encoder) {
            this.mOriginInfo = null;
            this.mOriginInfo = oriInfo;
            this.mIsEncoder = encoder;
            if (encoder) {
                VLog.d(VivoMediaResourceService.TAG, "create VideoChatMonitor for encoder");
            } else {
                VLog.d(VivoMediaResourceService.TAG, "create VideoChatMonitor for decoder");
            }
            this.res_time = new HashMap();
            this.res_time.put(Integer.valueOf(ProcessList.NORMAL_PROTECT_PROCESS_ADJ), 0);
            this.res_time.put(640, 0);
            this.res_time.put(1280, 0);
            this.res_time.put(1920, 0);
            this.W480_bitrate = new HashMap();
            this.W640_bitrate = new HashMap();
            this.W1280_bitrate = new HashMap();
            this.W1920_bitrate = new HashMap();
        }

        public void setState(boolean running) {
            this.mIsRunning = running;
        }

        public void finish() {
            int allTime;
            String str;
            String str2;
            Message message = Message.obtain();
            HashMap<String, String> params = new LinkedHashMap<>();
            params.put("eventId", "N265|10012");
            if (this.mOriginInfo != null) {
                params.put("resolution_w", Integer.toString(this.mOriginInfo.width));
                params.put("resolution_h", Integer.toString(this.mOriginInfo.height));
                params.put("fps", Integer.toString(this.mOriginInfo.framerate));
                params.put("bitrate", Integer.toString(this.mOriginInfo.bitrate));
                params.put("mimetype", this.mOriginInfo.mime);
                params.put("component", this.mOriginInfo.componentName);
                if (this.mOriginInfo.extParam != null && this.mOriginInfo.extParam.containsKey("app_apk")) {
                    params.put("app_apk", this.mOriginInfo.extParam.get("app_apk"));
                }
            }
            String str3 = "0";
            params.put("is_encoder", this.mIsEncoder ? "1" : "0");
            long sum1 = 0;
            long sum2 = 0;
            int allTime2 = this.res_time.get(Integer.valueOf(ProcessList.NORMAL_PROTECT_PROCESS_ADJ)).intValue() + this.res_time.get(640).intValue() + this.res_time.get(1280).intValue() + this.res_time.get(1920).intValue();
            if (allTime2 <= 0) {
                return;
            }
            String str4 = VivoMediaResourceService.TAG;
            VLog.d(VivoMediaResourceService.TAG, "allTime = " + allTime2);
            params.put("480_240_time", Integer.toString(this.res_time.get(Integer.valueOf(ProcessList.NORMAL_PROTECT_PROCESS_ADJ)).intValue()));
            params.put("480_240_percent", Integer.toString((this.res_time.get(Integer.valueOf(ProcessList.NORMAL_PROTECT_PROCESS_ADJ)).intValue() * 100) / allTime2));
            if (this.mIsEncoder) {
                int minBr = -1;
                for (Map.Entry<Integer, Integer> entry : this.W480_bitrate.entrySet()) {
                    String str5 = str3;
                    if (minBr > entry.getKey().intValue() || minBr < 0) {
                        minBr = entry.getKey().intValue();
                    }
                    sum1 += entry.getKey().intValue() * entry.getValue().intValue();
                    sum2 += entry.getValue().intValue();
                    allTime2 = allTime2;
                    str3 = str5;
                }
                allTime = allTime2;
                str = str3;
                params.put("480_240_aveBitrate", (sum1 <= 0 || sum2 <= 0) ? str : Long.toString(sum1 / sum2));
                params.put("480_240_minBitrate", Integer.toString(minBr));
            } else {
                allTime = allTime2;
                str = "0";
                params.put("480_240_aveBitrate", "-1");
                params.put("480_240_minBitrate", "-1");
            }
            params.put("640_320_time", Integer.toString(this.res_time.get(640).intValue()));
            params.put("640_320_percent", Integer.toString((this.res_time.get(640).intValue() * 100) / allTime));
            if (this.mIsEncoder) {
                int minBr2 = -1;
                long sum22 = 0;
                long sum12 = 0;
                for (Map.Entry<Integer, Integer> entry2 : this.W640_bitrate.entrySet()) {
                    if (minBr2 > entry2.getKey().intValue() || minBr2 < 0) {
                        minBr2 = entry2.getKey().intValue();
                    }
                    sum12 += entry2.getKey().intValue() * entry2.getValue().intValue();
                    sum22 += entry2.getValue().intValue();
                    str4 = str4;
                }
                str2 = str4;
                params.put("640_320_aveBitrate", (sum12 <= 0 || sum22 <= 0) ? str : Long.toString(sum12 / sum22));
                params.put("640_320_minBitrate", Integer.toString(minBr2));
            } else {
                str2 = VivoMediaResourceService.TAG;
                params.put("640_320_aveBitrate", "-1");
                params.put("640_320_minBitrate", "-1");
            }
            params.put("1280_640_time", Integer.toString(this.res_time.get(1280).intValue()));
            params.put("1280_640_percent", Integer.toString((this.res_time.get(1280).intValue() * 100) / allTime));
            if (this.mIsEncoder) {
                int minBr3 = -1;
                long sum23 = 0;
                long sum13 = 0;
                for (Map.Entry<Integer, Integer> entry3 : this.W1280_bitrate.entrySet()) {
                    if (minBr3 > entry3.getKey().intValue() || minBr3 < 0) {
                        minBr3 = entry3.getKey().intValue();
                    }
                    sum13 += entry3.getKey().intValue() * entry3.getValue().intValue();
                    sum23 += entry3.getValue().intValue();
                }
                params.put("1280_640_aveBitrate", (sum13 <= 0 || sum23 <= 0) ? str : Long.toString(sum13 / sum23));
                params.put("1280_640_minBitrate", Integer.toString(minBr3));
            } else {
                params.put("1280_640_aveBitrate", "-1");
                params.put("1280_640_minBitrate", "-1");
            }
            params.put("1920_960_time", Integer.toString(this.res_time.get(1920).intValue()));
            params.put("1920_960_percent", Integer.toString((this.res_time.get(1920).intValue() * 100) / allTime));
            if (this.mIsEncoder) {
                int minBr4 = -1;
                long sum24 = 0;
                long sum14 = 0;
                for (Map.Entry<Integer, Integer> entry4 : this.W1920_bitrate.entrySet()) {
                    if (minBr4 > entry4.getKey().intValue() || minBr4 < 0) {
                        minBr4 = entry4.getKey().intValue();
                    }
                    sum14 += entry4.getKey().intValue() * entry4.getValue().intValue();
                    sum24 += entry4.getValue().intValue();
                }
                params.put("1920_960_aveBitrate", (sum14 <= 0 || sum24 <= 0) ? str : Long.toString(sum14 / sum24));
                params.put("1920_960_minBitrate", Integer.toString(minBr4));
            } else {
                params.put("1920_960_aveBitrate", "-1");
                params.put("1920_960_minBitrate", "-1");
            }
            int allTime3 = allTime;
            String str6 = str2;
            VLog.d(str6, "avgFps = " + this.mAvgFps + "/" + allTime3 + " = " + (this.mAvgFps / allTime3));
            params.put("avgFps", Integer.toString((int) (this.mAvgFps / allTime3)));
            params.put("minFps", Integer.toString(this.mMinFps));
            VLog.d(str6, "less8fps_percent = " + this.mLessFps_time + "*100/" + allTime3 + " = " + ((this.mLessFps_time * 100) / allTime3));
            params.put("less8fps_percent", Integer.toString((this.mLessFps_time * 100) / allTime3));
            message.what = 11;
            message.obj = params;
            VivoMediaResourceService.this.mWorkerHandler.sendMessageDelayed(message, 0L);
            this.res_time.clear();
            this.W480_bitrate.clear();
            this.W640_bitrate.clear();
            this.W1280_bitrate.clear();
            this.W1920_bitrate.clear();
        }

        public void dump() {
            if (this.mIsEncoder) {
                VLog.d(VivoMediaResourceService.TAG, "dump VideoChatMonitor [encoder]");
            } else {
                VLog.d(VivoMediaResourceService.TAG, "dump VideoChatMonitor [decoder]");
            }
            VLog.d(VivoMediaResourceService.TAG, this.res_time.toString());
            if (this.mIsEncoder) {
                VLog.d(VivoMediaResourceService.TAG, "480_240_br: " + this.W480_bitrate.toString());
                VLog.d(VivoMediaResourceService.TAG, "640_320_br: " + this.W640_bitrate.toString());
                VLog.d(VivoMediaResourceService.TAG, "1280_640_br: " + this.W1280_bitrate.toString());
                VLog.d(VivoMediaResourceService.TAG, "1920_960_br: " + this.W1920_bitrate.toString());
            }
        }

        public void updateInfo(int res_width, int res_seconds, int bitrate, int br_secodes) {
            if (res_width > 0 && res_seconds > 0) {
                this.res_time.put(Integer.valueOf(res_width), Integer.valueOf(this.res_time.get(Integer.valueOf(res_width)).intValue() + res_seconds));
            }
            if (this.mIsEncoder && bitrate > 0 && br_secodes > 0) {
                switch (res_width) {
                    case ProcessList.NORMAL_PROTECT_PROCESS_ADJ /* 480 */:
                        if (this.W480_bitrate.containsKey(Integer.valueOf(bitrate))) {
                            this.W480_bitrate.put(Integer.valueOf(bitrate), Integer.valueOf(this.W480_bitrate.get(Integer.valueOf(bitrate)).intValue() + br_secodes));
                            break;
                        } else {
                            this.W480_bitrate.put(Integer.valueOf(bitrate), Integer.valueOf(br_secodes));
                            break;
                        }
                    case 640:
                        if (this.W640_bitrate.containsKey(Integer.valueOf(bitrate))) {
                            this.W640_bitrate.put(Integer.valueOf(bitrate), Integer.valueOf(this.W640_bitrate.get(Integer.valueOf(bitrate)).intValue() + br_secodes));
                            break;
                        } else {
                            this.W640_bitrate.put(Integer.valueOf(bitrate), Integer.valueOf(br_secodes));
                            break;
                        }
                    case 1280:
                        if (this.W1280_bitrate.containsKey(Integer.valueOf(bitrate))) {
                            this.W1280_bitrate.put(Integer.valueOf(bitrate), Integer.valueOf(this.W1280_bitrate.get(Integer.valueOf(bitrate)).intValue() + br_secodes));
                            break;
                        } else {
                            this.W1280_bitrate.put(Integer.valueOf(bitrate), Integer.valueOf(br_secodes));
                            break;
                        }
                    case 1920:
                        if (this.W1920_bitrate.containsKey(Integer.valueOf(bitrate))) {
                            this.W1920_bitrate.put(Integer.valueOf(bitrate), Integer.valueOf(this.W1920_bitrate.get(Integer.valueOf(bitrate)).intValue() + br_secodes));
                            break;
                        } else {
                            this.W1920_bitrate.put(Integer.valueOf(bitrate), Integer.valueOf(br_secodes));
                            break;
                        }
                }
            }
        }
    }

    private class monitorTask implements Runnable {
        public long timecnt;

        private monitorTask() {
            this.timecnt = 0L;
        }

        @Override // java.lang.Runnable
        public void run() throws InterruptedException, IOException {
            while (!VivoMediaResourceService.this.mExitAll) {
                try {
                    Thread.sleep(60000L);
                    this.timecnt++;
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
                String prop = SystemProperties.get(VivoMediaResourceService.SWITCH_PROP, "on");
                if (prop == null || (!prop.equalsIgnoreCase(SystemAutoRecoverService.VALUE_SWITCH_OFF) && !prop.equalsIgnoreCase("false"))) {
                    for (Map.Entry<Integer, Boolean> entry : VivoMediaResourceService.this.mMonitorResult.entrySet()) {
                        if (entry.getValue().booleanValue()) {
                            VLog.e(VivoMediaResourceService.TAG, "monitorTask found pid " + entry.getKey() + " block, need kill?");
                            if (VivoMediaResourceService.this.mWorkerHandler != null) {
                                HashMap<String, String> params = new HashMap<>();
                                synchronized (VivoMediaResourceService.this.mMonitorTable) {
                                    String name = (String) VivoMediaResourceService.this.mProcessMap.get(entry.getKey());
                                    if (name == null) {
                                        params.put(VBoostEventConstants.BUNDLE_KEY_PROCESS_NAME, "unknow");
                                    } else {
                                        params.put(VBoostEventConstants.BUNDLE_KEY_PROCESS_NAME, name);
                                        if (name.equalsIgnoreCase("android.media.IMediaPlayerService")) {
                                            if (VivoMediaResourceService.this.mEnableReport) {
                                                EventTransfer.getInstance().singleEvent("N265", "N265|10004", System.currentTimeMillis(), 0L, params);
                                            }
                                            String prop2 = SystemProperties.get("persist.vivo.audio.feature.vivomediaresource_killer.enable", "false");
                                            if (prop2 != null && (prop2.equalsIgnoreCase("on") || prop2.equalsIgnoreCase("true"))) {
                                                VivoMediaResourceService.this.dumpMediaStack();
                                                VLog.i(VivoMediaResourceService.TAG, "start to kill blocked mediaserver pid " + entry.getKey());
                                                Process.killProcess(entry.getKey().intValue());
                                                String prop3 = SystemProperties.get(ISystemPropKey.PRODUCT_PLATFORM);
                                                if (prop3 == null) {
                                                    VLog.i(VivoMediaResourceService.TAG, "fail to get product info");
                                                } else if (prop3.equalsIgnoreCase("SM8650")) {
                                                    String[] commands = {"media.hwcodec"};
                                                    int[] killPids = Process.getPidsForCommands(commands);
                                                    if (killPids != null && killPids.length == 1 && killPids[0] != -1) {
                                                        VLog.i(VivoMediaResourceService.TAG, "media request kill media.hwcodec process pid " + killPids[0]);
                                                        Process.killProcess(killPids[0]);
                                                    } else {
                                                        VLog.i(VivoMediaResourceService.TAG, "fail to get media.hwcodec pid");
                                                    }
                                                } else if (prop3.equalsIgnoreCase("SM7550")) {
                                                    String[] commands2 = {"media.swcodec"};
                                                    int[] killPids2 = Process.getPidsForCommands(commands2);
                                                    if (killPids2 != null && killPids2.length == 1 && killPids2[0] != -1) {
                                                        VLog.i(VivoMediaResourceService.TAG, "media request kill media.swcodec process pid " + killPids2[0]);
                                                        Process.killProcess(killPids2[0]);
                                                    } else {
                                                        VLog.i(VivoMediaResourceService.TAG, "fail to get media.swcodec pid");
                                                    }
                                                }
                                                VLog.i(VivoMediaResourceService.TAG, "finish kill");
                                            }
                                        }
                                    }
                                }
                            } else {
                                continue;
                            }
                        }
                    }
                    synchronized (VivoMediaResourceService.this.mMonitorTable) {
                        for (Map.Entry<Integer, IBinder> entry2 : VivoMediaResourceService.this.mMonitorTable.entrySet()) {
                            IBinder remote = entry2.getValue();
                            try {
                                VLog.d(VivoMediaResourceService.TAG, "monitorTask sched pid " + entry2.getKey() + "ping binder " + remote.getInterfaceDescriptor());
                                if (VivoMediaResourceService.this.mWorkerHandler != null) {
                                    Message message = Message.obtain();
                                    message.obj = remote;
                                    message.arg1 = entry2.getKey().intValue();
                                    message.what = 10;
                                    VivoMediaResourceService.this.mWorkerHandler.sendMessage(message);
                                }
                            } catch (RemoteException e2) {
                                e2.printStackTrace();
                            }
                        }
                    }
                    if (this.timecnt > 0 && this.timecnt % 5 == 0) {
                        checkMemory();
                    }
                }
            }
        }

        private void checkMemory() throws IOException {
            String[] val;
            String ion_mem = readFromFile("/proc/meminfo_ion");
            if (ion_mem == null || (val = ion_mem.split(" ")) == null) {
                return;
            }
            String[] stack_process = {"/vendor/bin/hw/android.hardware.media.c2@1.2-mediatek", "/vendor/bin/hw/android.hardware.media.c2@1.2-mediatek-64b", "media.hwcodec", "media.swcodec", QoSConfigConstants.TAG_MEDIA_SERVER, "mediaserver64", QoSConfigConstants.CMDLINE_PREFIX_MEDIA_SERVER, "/system/bin/mediaserver64"};
            String[] tmp = new String[1];
            boolean needKill = false;
            for (int i = 0; i < stack_process.length; i++) {
                tmp[0] = stack_process[i];
                int[] pids = Process.getPidsForCommands(tmp);
                if (pids != null && pids.length == 1) {
                    String pid = Integer.toString(pids[0]);
                    for (int j = 0; j < val.length; j++) {
                        if (pid.equals(val[j]) && j + 1 < val.length) {
                            VLog.d(VivoMediaResourceService.TAG, "check " + stack_process[i] + " pid " + pid + " ion size " + val[j + 1]);
                            try {
                                if (Long.parseLong(val[j + 1]) >= 1.610612736E9d && i <= 2) {
                                    VLog.d(VivoMediaResourceService.TAG, "media hal ion exceed 2G");
                                    needKill = true;
                                }
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        }
                    }
                }
            }
            if (!needKill) {
                return;
            }
            String[] blklist = {"screenrecord"};
            int[] killpids = Process.getPidsForCommands(blklist);
            if (killpids != null && killpids.length > 0) {
                for (int i2 = 0; i2 < killpids.length; i2++) {
                    if (VivoMediaResourceService.this.mVencStore.containsKey(Integer.valueOf(killpids[i2]))) {
                        VLog.d(VivoMediaResourceService.TAG, "force kill " + killpids[i2] + " to release c2 hal ion");
                        Process.killProcess(killpids[i2]);
                    }
                }
            }
        }

        private String readFromFile(String path) throws IOException {
            File file = new File(path);
            if (!file.exists()) {
                VLog.e(VivoMediaResourceService.TAG, "open " + path + " fail");
                return "";
            }
            FileInputStream fin = null;
            BufferedReader rd = null;
            try {
                try {
                    fin = new FileInputStream(file);
                    rd = new BufferedReader(new InputStreamReader(fin));
                    String txt = rd.readLine();
                    if (txt == null) {
                        txt = "";
                    }
                    try {
                        rd.close();
                    } catch (Exception e) {
                    }
                    try {
                        fin.close();
                    } catch (Exception e2) {
                    }
                    return txt;
                } catch (Exception e3) {
                    e3.printStackTrace();
                    if (rd != null) {
                        try {
                            rd.close();
                        } catch (Exception e4) {
                        }
                    }
                    if (fin != null) {
                        try {
                            fin.close();
                        } catch (Exception e5) {
                        }
                    }
                    return "";
                }
            } catch (Throwable th) {
                if (rd != null) {
                    try {
                        rd.close();
                    } catch (Exception e6) {
                    }
                }
                if (fin != null) {
                    try {
                        fin.close();
                    } catch (Exception e7) {
                    }
                }
                return "";
            }
        }
    }

    private class WorkerHandle extends Handler {
        public WorkerHandle(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws Resources.NotFoundException {
            HashMap<String, String> params;
            String eventId;
            ConnectivityManager connManager;
            switch (msg.what) {
                case 10:
                    IBinder remote = (IBinder) msg.obj;
                    int pid = msg.arg1;
                    VivoMediaResourceService.this.mMonitorResult.put(Integer.valueOf(pid), true);
                    try {
                        VLog.v(VivoMediaResourceService.TAG, "handleMessage start to ping binder " + remote.getInterfaceDescriptor());
                        boolean ret = remote.pingBinder();
                        VLog.v(VivoMediaResourceService.TAG, "handleMessage finish ping binder " + ret);
                    } catch (RemoteException e) {
                        e.printStackTrace();
                    }
                    if (VivoMediaResourceService.this.mMonitorResult.containsKey(Integer.valueOf(pid))) {
                        VivoMediaResourceService.this.mMonitorResult.put(Integer.valueOf(pid), false);
                        break;
                    }
                    break;
                case 11:
                    if (VivoMediaResourceService.this.mEnableReport && (params = (HashMap) msg.obj) != null) {
                        if (!params.containsKey("eventId")) {
                            eventId = "N265|10002";
                        } else {
                            String eventId2 = params.get("eventId");
                            params.remove("eventId");
                            eventId = eventId2;
                        }
                        if (eventId.equals("N265|10002")) {
                            if (VivoMediaResourceService.this.mCameraOpenProcess.equals("com.android.camera") || (params.containsKey("app_apk") && params.get("app_apk") != null && params.get("app_apk").equals(VivoMediaResourceService.this.mCameraOpenProcess))) {
                                params.put("camera", "open");
                            } else {
                                params.put("camera", "close");
                            }
                        } else if (eventId.equals("N265|10012")) {
                            WifiManager wifiMgr = (WifiManager) VivoMediaResourceService.this.mContext.getSystemService("wifi");
                            if (wifiMgr != null && wifiMgr.getWifiState() == 3 && (connManager = (ConnectivityManager) VivoMediaResourceService.this.mContext.getSystemService("connectivity")) != null) {
                                NetworkInfo netInfo = connManager.getNetworkInfo(1);
                                if (netInfo == null || !netInfo.isConnected()) {
                                    params.put("wifi_connected", "0");
                                } else {
                                    params.put("wifi_connected", "1");
                                }
                            }
                            VLog.d(VivoMediaResourceService.TAG, "dump 10012: " + params.toString());
                        }
                        EventTransfer.getInstance().singleEvent("N265", eventId, System.currentTimeMillis(), 0L, params);
                        break;
                    }
                    break;
                case 12:
                    VivoMediaResourceService.this.decodeLDSBitmap();
                    break;
            }
        }
    }

    private class WorkerThread extends Thread {
        WorkerThread() {
            super("VivoMediaResourceWorkerThread");
        }

        @Override // java.lang.Thread, java.lang.Runnable
        public void run() {
            VLog.d(VivoMediaResourceService.TAG, "run VivoMediaResourceWorkerThread");
            Looper.prepare();
            Looper looperTest = Looper.myLooper();
            VivoMediaResourceService.this.mWorkerHandler = VivoMediaResourceService.this.new WorkerHandle(looperTest);
            VLog.d(VivoMediaResourceService.TAG, "loop VivoMediaResourceWorkerThread");
            Looper.loop();
        }
    }

    private final class DeathRecipient implements IBinder.DeathRecipient {
        private int mPid;

        DeathRecipient(int pid) {
            this.mPid = pid;
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            synchronized (VivoMediaResourceService.this.mMonitorTable) {
                VLog.d(VivoMediaResourceService.TAG, "process pid " + this.mPid + "die");
                IBinder remote = (IBinder) VivoMediaResourceService.this.mMonitorTable.get(Integer.valueOf(this.mPid));
                if (remote != null) {
                    Message message = Message.obtain();
                    HashMap<String, String> params = new HashMap<>();
                    params.put("eventId", "N265|10005");
                    String name = (String) VivoMediaResourceService.this.mProcessMap.get(Integer.valueOf(this.mPid));
                    if (name == null) {
                        params.put(VBoostEventConstants.BUNDLE_KEY_PROCESS_NAME, "unknow");
                    } else {
                        params.put(VBoostEventConstants.BUNDLE_KEY_PROCESS_NAME, name);
                        if (name.contains("MediaPlayerService")) {
                            VivoMediaResourceService.this.mVdecStore.clear();
                            VivoMediaResourceService.this.mVencStore.clear();
                            VivoMediaResourceService.this.mAdecStore.clear();
                            VivoMediaResourceService.this.mAencStore.clear();
                        }
                    }
                    VivoMediaResourceService.this.mProcessMap.remove(Integer.valueOf(this.mPid));
                    message.what = 11;
                    message.obj = params;
                    VivoMediaResourceService.this.mWorkerHandler.sendMessageDelayed(message, 100L);
                    remote.unlinkToDeath(this, 0);
                    VivoMediaResourceService.this.mMonitorTable.remove(Integer.valueOf(this.mPid));
                    PolicyInfo policy = VivoMediaResourceService.this.getPolicy(this.mPid, false);
                    if (policy != null) {
                        policy.disablePolicy(1);
                    }
                }
            }
        }
    }

    public void notifyResourceRemoved(int pid, long cid) throws RemoteException {
        VLog.d(TAG, "notifyResourceRemoved pid=" + pid + ", cid=" + cid);
        synchronized (this.mTableLck) {
            if (this.mVencStore.containsKey(Integer.valueOf(pid))) {
                List<ResourceInfo> infos = this.mVencStore.get(Integer.valueOf(pid));
                int i = 0;
                while (true) {
                    if (i >= infos.size()) {
                        break;
                    }
                    if (infos.get(i).cid != cid) {
                        i++;
                    } else {
                        infos.remove(i);
                        break;
                    }
                }
                int i2 = infos.size();
                if (i2 == 0) {
                    this.mVencStore.remove(Integer.valueOf(pid));
                }
            }
            if (this.mVdecStore.containsKey(Integer.valueOf(pid))) {
                List<ResourceInfo> infos2 = this.mVdecStore.get(Integer.valueOf(pid));
                int i3 = 0;
                while (true) {
                    if (i3 >= infos2.size()) {
                        break;
                    }
                    if (infos2.get(i3).cid != cid) {
                        i3++;
                    } else {
                        infos2.remove(i3);
                        break;
                    }
                }
                int i4 = infos2.size();
                if (i4 == 0) {
                    this.mVdecStore.remove(Integer.valueOf(pid));
                }
            }
            PolicyInfo policy = getPolicy(pid, false);
            if (policy != null) {
                policy.mHwDecoderCount--;
                if (policy.mHwDecoderCount == 0) {
                    policy.disablePolicy(1);
                }
            }
        }
    }

    public void notifyResourceAdded(int pid, long cid, int type, String[] key, String[] val) throws SecurityException, NumberFormatException, IOException, RemoteException {
        String curActivity;
        boolean onlyReport;
        int storeType;
        Map<Integer, List<ResourceInfo>> store;
        int i;
        VivoMediaResourceService vivoMediaResourceService;
        int bitrate;
        int bitrate2;
        int framerate;
        int prio;
        String curActivity2;
        String curActivity3;
        boolean onlyReport2;
        String mime;
        List<String> keyList;
        int height;
        String componentName;
        int bitrate3;
        String curActivity4;
        int width;
        int storeType2;
        int i2;
        int i3;
        String componentName2;
        int height2;
        int width2;
        Map<Integer, List<ResourceInfo>> store2;
        int storeType3;
        Map<Integer, List<ResourceInfo>> store3;
        int width3;
        boolean onlyReport3;
        String prop;
        boolean onlyReport4;
        List<ActivityManager.RunningAppProcessInfo> rl;
        String[] strArr;
        VideoChatMonitor vc;
        ResourceInfo target;
        String prop2;
        if (key == null || val == null) {
            VLog.e(TAG, "notifyResourceAdded but key or val null");
            return;
        }
        int i4 = 0;
        if (type <= 1 && this.mActivityManager != null && (prop2 = SystemProperties.get("persist.vivo.audio.feature.vivomediaresource_get_activity.enable", "true")) != null && prop2.equalsIgnoreCase("true")) {
            VLog.d(TAG, "persist.vivo.audio.feature.vivomediaresource_get_activity.enable = " + prop2);
            setProp("media.resource.current.activity", "");
            List<ActivityManager.RunningTaskInfo> runningTasks = this.mActivityManager.getRunningTasks(1);
            if (runningTasks != null && runningTasks.size() > 0) {
                ComponentName cn = runningTasks.get(0).topActivity;
                if (cn != null) {
                    String curPackage = cn.getPackageName();
                    String curActivity5 = cn.getClassName();
                    VLog.d(TAG, " windowChange: window change " + curPackage + " - " + curActivity5);
                    setProp("media.resource.current.activity", curActivity5);
                    curActivity = curActivity5;
                }
            } else {
                VLog.d(TAG, "getRunningTasks null");
            }
            curActivity = null;
        } else {
            curActivity = null;
        }
        if (key.length > 2 && key[0].equals("VideoChatMonitor") && key[1].equals(Constants.BitmapInfo.WIDTH)) {
            synchronized (this.mLock) {
                ResourceInfo target2 = null;
                boolean encoder = true;
                if (this.mVencStore.containsKey(Integer.valueOf(pid))) {
                    List<ResourceInfo> infos = this.mVencStore.get(Integer.valueOf(pid));
                    int i5 = 0;
                    while (true) {
                        if (i5 >= infos.size()) {
                            break;
                        }
                        int i6 = i5;
                        if (infos.get(i5).cid != cid) {
                            i5 = i6 + 1;
                        } else {
                            target2 = infos.get(i6);
                            break;
                        }
                    }
                }
                if (target2 == null && this.mVdecStore.containsKey(Integer.valueOf(pid))) {
                    List<ResourceInfo> infos2 = this.mVdecStore.get(Integer.valueOf(pid));
                    int i7 = 0;
                    while (true) {
                        if (i7 >= infos2.size()) {
                            break;
                        }
                        if (infos2.get(i7).cid != cid) {
                            i7++;
                        } else {
                            target2 = infos2.get(i7);
                            encoder = false;
                            break;
                        }
                    }
                }
                if (target2 == null) {
                    return;
                }
                if (encoder) {
                    if (this.mVcEncodeMonitor == null) {
                        this.mVcEncodeMonitor = new VideoChatMonitor(target2, encoder);
                    }
                    vc = this.mVcEncodeMonitor;
                } else {
                    VideoChatMonitor vc2 = this.mVcDecodeMonitor;
                    if (vc2 == null) {
                        this.mVcDecodeMonitor = new VideoChatMonitor(target2, encoder);
                    }
                    vc = this.mVcDecodeMonitor;
                }
                if (vc == null) {
                    return;
                }
                int w = Integer.parseInt(val[1]);
                int i8 = 2;
                while (i8 < key.length) {
                    if (key[i8].equals("reportMedia")) {
                        target = target2;
                    } else if (key[i8].equals("res_seconds")) {
                        vc.updateInfo(w, Integer.parseInt(val[i8]), -1, -1);
                        target = target2;
                    } else if (key[i8].equals("avgFps")) {
                        vc.mAvgFps += Long.parseLong(val[i8]);
                        target = target2;
                    } else if (key[i8].equals("minFps")) {
                        int min = Integer.parseInt(val[i8]);
                        if (vc.mMinFps > min || vc.mMinFps <= 0) {
                            vc.mMinFps = min;
                        }
                        target = target2;
                    } else if (key[i8].equals("lessfps_seconds")) {
                        vc.mLessFps_time += Integer.parseInt(val[i8]);
                        target = target2;
                    } else if (!encoder) {
                        target = target2;
                    } else {
                        target = target2;
                        vc.updateInfo(w, -1, Integer.parseInt(key[i8]), Integer.parseInt(val[i8]));
                    }
                    i8++;
                    target2 = target;
                }
                if (this.mCameraOpenProcess.equals("")) {
                    VLog.d(TAG, "camera already close, need close monitor");
                    if (this.mVcEncodeMonitor != null) {
                        this.mVcEncodeMonitor.finish();
                        this.mVcEncodeMonitor = null;
                    }
                    if (this.mVcDecodeMonitor != null) {
                        this.mVcDecodeMonitor.finish();
                        this.mVcDecodeMonitor = null;
                    }
                }
                return;
            }
        }
        boolean onlyReport5 = false;
        int i9 = 0;
        while (i9 < key.length) {
            if (key[i9].equals("reportMedia")) {
                onlyReport5 = true;
            } else {
                if (key[i9].equals("killProcess")) {
                    String prop3 = SystemProperties.get("persist.vivo.audio.feature.vivomediaresource_killer.enable", "on");
                    if (prop3 != null && (prop3.equalsIgnoreCase(SystemAutoRecoverService.VALUE_SWITCH_OFF) || prop3.equalsIgnoreCase("false"))) {
                        onlyReport3 = onlyReport5;
                    } else if ("media.swcodec".equals(val[i9])) {
                        String[] commands = {val[i9]};
                        int[] killPids = Process.getPidsForCommands(commands);
                        if (killPids != null && killPids.length == 1 && killPids[i4] != -1) {
                            VLog.i(TAG, "media request kill process " + val[i9] + " pid " + killPids[i4]);
                            Process.killProcess(killPids[i4]);
                        }
                        onlyReport3 = onlyReport5;
                    } else if (QoSConfigConstants.TAG_MEDIA_SERVER.equals(val[i9])) {
                        Iterator<Map.Entry<Integer, String>> it = this.mProcessMap.entrySet().iterator();
                        while (true) {
                            if (!it.hasNext()) {
                                break;
                            }
                            Map.Entry<Integer, String> entry = it.next();
                            if ("android.media.IMediaPlayerService".equalsIgnoreCase(entry.getValue())) {
                                VLog.i(TAG, "media request kill mediaserver pid " + entry.getKey());
                                Process.killProcess(entry.getKey().intValue());
                                break;
                            }
                        }
                        onlyReport3 = onlyReport5;
                    } else {
                        if ("OverloadApp".equals(val[i9])) {
                            List<ActivityManager.RunningAppProcessInfo> rl2 = null;
                            if (this.mActivityManager != null) {
                                rl2 = this.mActivityManager.getRunningAppProcesses();
                            }
                            VLog.d(TAG, "do OverloadApp");
                            if (rl2 != null && rl2.get(i4).importance == 100) {
                                VLog.d(TAG, "foreground app = " + rl2.get(i4).processName);
                                String[] bl = {PivotConstant.PKG_DOUYIN, "com.ss.android.article.news"};
                                int j = 0;
                                while (j < bl.length) {
                                    String[] tmp = new String[1];
                                    tmp[i4] = bl[j];
                                    int[] killpid = Process.getPidsForCommands(tmp);
                                    if (killpid == null || killpid.length <= 0) {
                                        prop = prop3;
                                        onlyReport4 = onlyReport5;
                                        rl = rl2;
                                        strArr = bl;
                                    } else {
                                        prop = prop3;
                                        if (bl[j].equals(rl2.get(0).processName)) {
                                            onlyReport4 = onlyReport5;
                                            rl = rl2;
                                            strArr = bl;
                                        } else {
                                            int vdecNum = this.mVdecStore.get(Integer.valueOf(killpid[0])) != null ? this.mVdecStore.get(Integer.valueOf(killpid[0])).size() : 0;
                                            onlyReport4 = onlyReport5;
                                            int vencNum = this.mVencStore.get(Integer.valueOf(killpid[0])) != null ? this.mVencStore.get(Integer.valueOf(killpid[0])).size() : 0;
                                            rl = rl2;
                                            if (vdecNum + vencNum > 5) {
                                                strArr = bl;
                                                VLog.i(TAG, "target vdec num " + vdecNum + " venc num " + vencNum + " exceed to kill " + killpid[0]);
                                                Process.killProcess(killpid[0]);
                                            } else {
                                                strArr = bl;
                                            }
                                        }
                                    }
                                    j++;
                                    rl2 = rl;
                                    prop3 = prop;
                                    onlyReport5 = onlyReport4;
                                    bl = strArr;
                                    i4 = 0;
                                }
                                return;
                            }
                            return;
                        }
                        onlyReport3 = onlyReport5;
                    }
                } else {
                    onlyReport3 = onlyReport5;
                    if (key[i9].equals("error_type")) {
                        synchronized (this.mTableLck) {
                            if (val[i9].equals("allocate memory error")) {
                                VLog.d(TAG, "got error cid = " + cid + ", Resource Error Case");
                                this.isResourceError = true;
                            }
                            if (this.mVencStore != null && this.mVencStore.containsKey(Integer.valueOf(pid))) {
                                List<ResourceInfo> infos3 = this.mVencStore.get(Integer.valueOf(pid));
                                int j2 = 0;
                                while (true) {
                                    if (j2 >= infos3.size()) {
                                        break;
                                    }
                                    if (infos3.get(j2).cid != cid) {
                                        j2++;
                                    } else {
                                        infos3.get(j2).bErrReport = true;
                                        VLog.d(TAG, "pid = " + pid + ", cid = " + cid + ", report error");
                                        break;
                                    }
                                }
                            }
                            if (this.mVdecStore != null && this.mVdecStore.containsKey(Integer.valueOf(pid))) {
                                List<ResourceInfo> infos4 = this.mVdecStore.get(Integer.valueOf(pid));
                                int j3 = 0;
                                while (true) {
                                    if (j3 >= infos4.size()) {
                                        break;
                                    }
                                    if (infos4.get(j3).cid != cid) {
                                        j3++;
                                    } else {
                                        infos4.get(j3).bErrReport = true;
                                        VLog.d(TAG, "pid = " + pid + ", cid = " + cid + ", report error");
                                        break;
                                    }
                                }
                            }
                        }
                    }
                }
                onlyReport5 = onlyReport3;
            }
            i9++;
            i4 = 0;
        }
        boolean onlyReport6 = onlyReport5;
        if (type == 4 && cid == 0) {
            onlyReport = true;
        } else {
            onlyReport = onlyReport6;
        }
        if (onlyReport) {
            if (this.mWorkerHandler != null && key != null) {
                Message message = Message.obtain();
                HashMap<String, String> params = new HashMap<>();
                for (int i10 = 0; i10 < key.length; i10++) {
                    params.put(key[i10], val[i10]);
                }
                if (params.containsKey("reportMedia")) {
                    params.remove("reportMedia");
                    addCurrentMediaInfo(params, pid, cid);
                }
                message.what = 11;
                message.obj = params;
                this.mWorkerHandler.sendMessageDelayed(message, 100L);
                return;
            }
            return;
        }
        List<String> keyList2 = new ArrayList<>();
        VLog.d(TAG, "notifyResourceAdded pid=" + pid + ",cid=" + cid + ",type=" + type);
        for (int i11 = 0; i11 < key.length; i11++) {
            keyList2.add(key[i11]);
            VLog.d(TAG, "notifyResourceAdded key=" + key[i11] + " val=" + val[i11]);
        }
        if (type == 99 && keyList2.indexOf("clientname") >= 0) {
            String cli = val[keyList2.indexOf("clientname")];
            if (cli == null || !this.mForegroundProcess.equals(cli)) {
                return;
            }
            boolean isHw = false;
            if (this.mVdecStore.containsKey(Integer.valueOf(pid))) {
                isHw = true;
            }
            if (isHw) {
                VLog.d(TAG, "[HW] audio start");
            } else {
                VLog.d(TAG, "[SW] audio start");
            }
            if (this.mWorkerHandler != null) {
                Message message2 = Message.obtain();
                HashMap<String, String> params2 = new LinkedHashMap<>();
                params2.put("eventId", "N265|10001");
                params2.put("type_media", "app_stream");
                params2.put("pkg", cli);
                params2.put("type_decode", isHw ? "HW" : "SW");
                params2.put("PlayedDurationUs", "unlimited");
                message2.obj = params2;
                message2.what = 11;
                this.mWorkerHandler.sendMessageDelayed(message2, 0L);
                return;
            }
            return;
        }
        if (type < 4) {
            storeType = type;
        } else {
            int storeType4 = type - 4;
            storeType = storeType4;
        }
        if (storeType == 0) {
            Map<Integer, List<ResourceInfo>> store4 = this.mVencStore;
            store = store4;
        } else if (storeType == 1) {
            Map<Integer, List<ResourceInfo>> store5 = this.mVdecStore;
            store = store5;
        } else {
            VLog.d(TAG, "audio source no need store");
            store = null;
        }
        if (store != null && key.length == 1 && key[0].equals("noteVStatus")) {
            if (store.containsKey(Integer.valueOf(pid))) {
                List<ResourceInfo> infos5 = store.get(Integer.valueOf(pid));
                for (int i12 = 0; i12 < infos5.size(); i12++) {
                    if (infos5.get(i12).cid == cid) {
                        String runningStatus = null;
                        if (keyList2.indexOf("noteVStatus") >= 0) {
                            runningStatus = val[keyList2.indexOf("noteVStatus")];
                        }
                        if (runningStatus != null && runningStatus.equals("start")) {
                            infos5.get(i12).bRunning = true;
                            VLog.d(TAG, "cid=" + cid + " is running");
                            return;
                        } else {
                            infos5.get(i12).bRunning = false;
                            VLog.d(TAG, "cid=" + cid + " is stopped");
                            return;
                        }
                    }
                }
                return;
            }
            VLog.d(TAG, "There is no ResourceInfo info for pid: " + pid);
            return;
        }
        if (store == null) {
            i = type;
            vivoMediaResourceService = this;
            bitrate = 4;
        } else {
            int width4 = 0;
            int height3 = 0;
            if (keyList2.indexOf("resolution_w") >= 0) {
                width4 = Integer.parseInt(val[keyList2.indexOf("resolution_w")]);
            }
            if (keyList2.indexOf("resolution_h") >= 0) {
                height3 = Integer.parseInt(val[keyList2.indexOf("resolution_h")]);
            }
            if (keyList2.indexOf("bitrate") < 0) {
                bitrate2 = 0;
            } else {
                int bitrate4 = Integer.parseInt(val[keyList2.indexOf("bitrate")]);
                bitrate2 = bitrate4;
            }
            if (keyList2.indexOf("fps") < 0) {
                framerate = 0;
            } else {
                int framerate2 = Integer.parseInt(val[keyList2.indexOf("fps")]);
                framerate = (framerate2 > 100 || framerate2 <= 0) ? 30 : framerate2;
            }
            if (keyList2.indexOf("prio") < 0) {
                prio = 0;
            } else {
                int prio2 = Integer.parseInt(val[keyList2.indexOf("prio")]);
                prio = prio2;
            }
            if (keyList2.indexOf("componentName") < 0) {
                curActivity2 = curActivity;
                curActivity3 = null;
            } else {
                curActivity2 = curActivity;
                curActivity3 = val[keyList2.indexOf("componentName")];
            }
            if (keyList2.indexOf("mimetype") < 0) {
                onlyReport2 = onlyReport;
                mime = null;
            } else {
                String mime2 = val[keyList2.indexOf("mimetype")];
                onlyReport2 = onlyReport;
                mime = mime2;
            }
            if (store.containsKey(Integer.valueOf(pid))) {
                List<ResourceInfo> infos6 = store.get(Integer.valueOf(pid));
                boolean find = false;
                int i13 = 0;
                while (true) {
                    if (i13 >= infos6.size()) {
                        width2 = width4;
                        store2 = store;
                        storeType3 = storeType;
                        break;
                    }
                    store2 = store;
                    storeType3 = storeType;
                    if (infos6.get(i13).cid == cid) {
                        if (width4 > 0) {
                            infos6.get(i13).width = width4;
                        }
                        if (height3 > 0) {
                            infos6.get(i13).height = height3;
                        }
                        if (bitrate2 > 0) {
                            infos6.get(i13).bitrate = bitrate2;
                        }
                        if (framerate > 0) {
                            infos6.get(i13).framerate = framerate;
                        }
                        infos6.get(i13).prio = prio;
                        if (curActivity3 != null) {
                            infos6.get(i13).componentName = curActivity3;
                        }
                        if (mime != null) {
                            infos6.get(i13).mime = mime;
                        }
                        int j4 = 0;
                        while (j4 < keyList2.size()) {
                            String newK = keyList2.get(j4);
                            if (infos6.get(i13).extParam != null) {
                                width3 = width4;
                            } else {
                                width3 = width4;
                                infos6.get(i13).extParam = new HashMap();
                            }
                            infos6.get(i13).extParam.put(newK, val[j4]);
                            j4++;
                            width4 = width3;
                        }
                        width2 = width4;
                        find = true;
                    } else {
                        i13++;
                        storeType = storeType3;
                        store = store2;
                    }
                }
                if (find) {
                    keyList = keyList2;
                    componentName = curActivity3;
                    bitrate3 = bitrate2;
                    curActivity4 = curActivity2;
                    storeType2 = storeType3;
                    store3 = store2;
                    width = width2;
                    bitrate = 4;
                    height = height3;
                } else if (type >= 4) {
                    keyList = keyList2;
                    componentName = curActivity3;
                    bitrate3 = bitrate2;
                    curActivity4 = curActivity2;
                    storeType2 = storeType3;
                    store3 = store2;
                    width = width2;
                    height = height3;
                    bitrate = 4;
                } else {
                    int width5 = width2;
                    height = height3;
                    keyList = keyList2;
                    componentName = curActivity3;
                    curActivity4 = curActivity2;
                    width = width5;
                    store3 = store2;
                    int width6 = bitrate2;
                    bitrate3 = bitrate2;
                    storeType2 = storeType3;
                    bitrate = 4;
                    ResourceInfo newRes = new ResourceInfo(cid, storeType3, width5, height, width6, framerate, prio, componentName, mime, key, val);
                    infos6.add(newRes);
                }
            } else {
                keyList = keyList2;
                height = height3;
                String mime3 = mime;
                componentName = curActivity3;
                Map<Integer, List<ResourceInfo>> store6 = store;
                int prio3 = prio;
                int framerate3 = framerate;
                bitrate3 = bitrate2;
                curActivity4 = curActivity2;
                bitrate = 4;
                width = width4;
                storeType2 = storeType;
                if (type < 4) {
                    ResourceInfo newRes2 = new ResourceInfo(cid, storeType2, width, height, bitrate3, framerate3, prio3, componentName, mime3, key, val);
                    List<ResourceInfo> infos7 = new ArrayList<>();
                    infos7.add(newRes2);
                    store6.put(Integer.valueOf(pid), infos7);
                }
            }
            List<String> keyList3 = keyList;
            if (keyList3.indexOf("size-range") >= 0) {
                String range = val[keyList3.indexOf("size-range")];
                i2 = 1;
                String tmp2 = range.substring(range.indexOf(45) + 1);
                String[] substr = tmp2.split("x");
                if (substr == null) {
                    substr = tmp2.split("\\*");
                }
                if (substr == null || substr.length <= 1) {
                    i3 = 0;
                } else {
                    i3 = 0;
                    int width7 = width;
                    if (width7 > Integer.parseInt(substr[0]) && (height2 = height) > Integer.parseInt(substr[1])) {
                        VLog.i(TAG, "video " + width7 + " * " + height2 + " exceed codec " + Integer.parseInt(substr[0]) + " * " + Integer.parseInt(substr[1]));
                    }
                }
            } else {
                i2 = 1;
                i3 = 0;
            }
            i = type;
            if (i >= bitrate) {
                vivoMediaResourceService = this;
            } else {
                vivoMediaResourceService = this;
                synchronized (vivoMediaResourceService.mNewInstance) {
                    if (!vivoMediaResourceService.mNewInstance.isEmpty() && !vivoMediaResourceService.mNewInstance.containsKey(Integer.valueOf(pid))) {
                        vivoMediaResourceService.mNewInstance.clear();
                    }
                    vivoMediaResourceService.mNewInstance.put(Integer.valueOf(pid), Long.valueOf(cid));
                }
            }
            if (i <= i2 && keyList3.indexOf("app_apk") >= 0) {
                String app = val[keyList3.indexOf("app_apk")];
                VLog.d(TAG, "video source need check current scenes app:" + app);
                if (app != null && vivoMediaResourceService.mActivityManager != null) {
                    List<ActivityManager.RunningAppProcessInfo> rl3 = vivoMediaResourceService.mActivityManager.getRunningAppProcesses();
                    if (rl3 != null && rl3.get(i3).importance == 100) {
                        if (rl3.get(i3).processName.equals(app)) {
                            vivoMediaResourceService.mCurrentScenes = i2;
                        } else {
                            vivoMediaResourceService.mCurrentScenes = 2;
                        }
                    }
                    if (app.equals(vivoMediaResourceService.mCameraOpenProcess) || vivoMediaResourceService.mCameraOpenProcess.equals("com.android.camera")) {
                        vivoMediaResourceService.mCurrentScenes = 3;
                    }
                }
                String curActivity6 = curActivity4;
                if (curActivity6 != null && app != null && app.equals("com.tencent.mm")) {
                    if (curActivity6.equals("com.tencent.mm.ui.chatting.ChattingUI") || curActivity6.equals("com.tencent.mm.ui.LauncherUI") || curActivity6.equals(VivoMultiLandsConstants.WECHAT_CAMERA_ACTIVITY)) {
                        List<ResourceInfo> dstfind = null;
                        List<ResourceInfo> dstAdd = null;
                        int storeType5 = storeType2;
                        if (storeType5 == 0) {
                            if (vivoMediaResourceService.mVdecStore.containsKey(Integer.valueOf(pid))) {
                                dstfind = vivoMediaResourceService.mVdecStore.get(Integer.valueOf(pid));
                            }
                            if (vivoMediaResourceService.mVencStore.containsKey(Integer.valueOf(pid))) {
                                dstAdd = vivoMediaResourceService.mVencStore.get(Integer.valueOf(pid));
                            }
                        } else if (storeType5 == i2) {
                            if (vivoMediaResourceService.mVencStore.containsKey(Integer.valueOf(pid))) {
                                dstfind = vivoMediaResourceService.mVencStore.get(Integer.valueOf(pid));
                            }
                            if (vivoMediaResourceService.mVdecStore.containsKey(Integer.valueOf(pid))) {
                                dstAdd = vivoMediaResourceService.mVdecStore.get(Integer.valueOf(pid));
                            }
                        }
                        if (dstfind != null) {
                            int i14 = 0;
                            while (true) {
                                if (i14 >= dstfind.size()) {
                                    break;
                                }
                                if (dstfind.get(i14).extParam == null || !dstfind.get(i14).extParam.containsKey(VivoFirewall.TYPE_ACTIVITY) || !dstfind.get(i14).extParam.get(VivoFirewall.TYPE_ACTIVITY).equals(curActivity6)) {
                                    i14++;
                                } else {
                                    vivoMediaResourceService.mCurrentScenes = bitrate;
                                    break;
                                }
                            }
                        }
                        if (dstAdd != null) {
                            int i15 = 0;
                            while (true) {
                                if (i15 >= dstAdd.size()) {
                                    break;
                                }
                                if (dstAdd.get(i15).cid != cid) {
                                    i15++;
                                } else {
                                    if (dstAdd.get(i15).extParam == null) {
                                        dstAdd.get(i15).extParam = new HashMap();
                                    }
                                    dstAdd.get(i15).extParam.put(VivoFirewall.TYPE_ACTIVITY, curActivity6);
                                }
                            }
                        }
                    }
                }
                if (i == 1 && app != null && PolicyInfo.supportPolicy(1) && (componentName2 = componentName) != null && ((componentName2.startsWith("c2.qti.") || componentName2.startsWith("c2.mtk.")) && PolicyInfo.canEnablePolicy(1, app))) {
                    PolicyInfo policy = vivoMediaResourceService.getPolicy(pid, true);
                    policy.mHwDecoderCount++;
                    policy.enablePolicy(1);
                }
                VLog.d(TAG, "video source set scenes " + vivoMediaResourceService.mCurrentScenes);
            }
        }
        if ((i & 4) == bitrate && vivoMediaResourceService.mWorkerHandler != null) {
            if (!vivoMediaResourceService.mDisableBury) {
                vivoMediaResourceService.mEnableReport = true;
            }
            Message message3 = Message.obtain();
            HashMap<String, String> params3 = new HashMap<>();
            for (int i16 = 0; i16 < key.length; i16++) {
                params3.put(key[i16], val[i16]);
            }
            message3.obj = params3;
            message3.what = 11;
            vivoMediaResourceService.mWorkerHandler.sendMessageDelayed(message3, 100L);
        }
    }

    private boolean checkSpecifiedLimit(int codecNum, int limitNum, long totalMacroblocks, int totalNum) {
        if (codecNum + 1 > limitNum) {
            VLog.e(TAG, "current codec num " + (codecNum + 1) + "exceed max instance " + limitNum);
            return true;
        }
        if (MAX_SUPPORT_MACROBLOCKS > 0 && totalMacroblocks > MAX_SUPPORT_MACROBLOCKS) {
            VLog.e(TAG, "macroblocks exceed max limit macroblocks " + MAX_SUPPORT_MACROBLOCKS);
            return true;
        }
        if (MAX_SUPPORT_CODEC_NUM > 0 && totalNum > MAX_SUPPORT_CODEC_NUM) {
            VLog.e(TAG, "total codec num exceed total limit instance " + MAX_SUPPORT_CODEC_NUM);
            return true;
        }
        return false;
    }

    private void setAppInfoParam(HashMap<String, String> params, ResourceInfo info, int index, int type) {
        if (info == null) {
            params.put("app_" + index, "null");
            params.put("w_" + index, Integer.toString(-1));
            params.put("h_" + index, Integer.toString(-1));
            params.put("fps_" + index, Integer.toString(-1));
            params.put("mime_" + index, "null");
            params.put("type_" + index, "null");
            return;
        }
        if (info.extParam != null && info.extParam.containsKey("app_apk")) {
            params.put("app_" + index, info.extParam.get("app_apk"));
        } else {
            params.put("app_" + index, "null");
        }
        params.put("w_" + index, Integer.toString(info.width));
        params.put("h_" + index, Integer.toString(info.height));
        params.put("fps_" + index, Integer.toString(info.framerate));
        if (info.extParam != null && info.extParam.containsKey("mime")) {
            params.put("mime_" + index, info.extParam.get("mime"));
        } else {
            params.put("mime_" + index, "null");
        }
        if (type == 0) {
            params.put("type_" + index, "enc");
        } else {
            params.put("type_" + index, "dec");
        }
    }

    private void addCurrentMediaInfo(HashMap<String, String> params, int pid, long cid) {
        Map<Integer, List<ResourceInfo>> store = null;
        ResourceInfo target = null;
        if (this.mVdecStore.containsKey(Integer.valueOf(pid))) {
            List<ResourceInfo> infos = this.mVdecStore.get(Integer.valueOf(pid));
            int i = 0;
            while (true) {
                if (i >= infos.size()) {
                    break;
                }
                if (infos.get(i).cid != cid) {
                    i++;
                } else {
                    store = this.mVdecStore;
                    target = infos.get(i);
                    break;
                }
            }
        }
        if (store == null && this.mVencStore.containsKey(Integer.valueOf(pid))) {
            List<ResourceInfo> infos2 = this.mVencStore.get(Integer.valueOf(pid));
            int i2 = 0;
            while (true) {
                if (i2 >= infos2.size()) {
                    break;
                }
                if (infos2.get(i2).cid != cid) {
                    i2++;
                } else {
                    store = this.mVencStore;
                    target = infos2.get(i2);
                    break;
                }
            }
        }
        if (store == null || target == null) {
            return;
        }
        if (!params.containsKey("resolution_w")) {
            params.put("resolution_w", Integer.toString(target.width));
        }
        if (!params.containsKey("resolution_h")) {
            params.put("resolution_h", Integer.toString(target.height));
        }
        if (!params.containsKey("fps")) {
            params.put("fps", Integer.toString(target.framerate));
        }
        if (!params.containsKey("bitrate")) {
            params.put("bitrate", Integer.toString(target.bitrate));
        }
        if (target.mime != null) {
            params.put("mimetype", target.mime);
        } else {
            params.put("mimetype", "null");
        }
        if (target.componentName != null) {
            params.put("component", target.componentName);
        } else {
            params.put("component", "null");
        }
        if (target.extParam != null && target.extParam.containsKey("app_apk")) {
            params.put("app_apk", target.extParam.get("app_apk"));
        } else {
            params.put("app_apk", "null");
        }
    }

    private boolean filterApp(ResourceInfo info) {
        if (info.extParam != null && info.extParam.containsKey("app_apk")) {
            if (info.extParam.get("app_apk").equalsIgnoreCase("com.android.camera") || info.extParam.get("app_apk").equalsIgnoreCase("com.vivo.gallery") || info.extParam.get("app_apk").contains(QoSConfigConstants.TAG_MEDIA_SERVER) || info.extParam.get("app_apk").equalsIgnoreCase(QoSConfigConstants.TAG_ANDROID_MEDIA_MODULE)) {
                VLog.d(TAG, "filter app " + info.extParam.get("app_apk"));
                return true;
            }
            return false;
        }
        return false;
    }

    private boolean isTargetCase(ResourceInfo info) {
        if (info.extParam != null && info.extParam.containsKey("app_apk")) {
            if (info.extParam.get("app_apk").equalsIgnoreCase("com.android.camera") || info.extParam.get("app_apk").equalsIgnoreCase("com.vivo.gallery") || info.extParam.get("app_apk").equalsIgnoreCase("com.vivo.smartshot") || (info.extParam.get("app_apk").startsWith(QoSConfigConstants.TAG_MEDIA_SERVER) && info.componentName.contains("encoder"))) {
                VLog.d(TAG, "match target app to force release in -->" + info.extParam.get("app_apk"));
                return true;
            }
            return false;
        }
        return false;
    }

    private void setProp(String key, String val) {
        try {
            SystemProperties.set(key, val);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public final void decodeLDSBitmap() throws Resources.NotFoundException {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inDensity = 320;
        options.inJustDecodeBounds = false;
        InputStream isPNG = this.mContext.getResources().openRawResource(51445763);
        BitmapFactory.decodeStream(isPNG, null, options);
        BitmapFactory.decodeStream(isPNG, null, options);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void dumpMediaStack() {
        String[] stack_process = {"/system/bin/mediadrmserver", QoSConfigConstants.CMDLINE_PREFIX_MEDIA_SERVER, QoSConfigConstants.TAG_MEDIA_SERVER, "mediaserver64", "/system/bin/mediaserver64", "/system/bin/mediavivocodec", "media.vivocodec", "media.extractor", "media.metrics", "media.codec", "media.swcodec", "media.hwcodec", "/vendor/bin/hw/android.hardware.media.c2@1.2-mediatek", "/vendor/bin/hw/android.hardware.media.c2@1.2-mediatek-64b"};
        int[] pids = Process.getPidsForCommands(stack_process);
        if (pids != null) {
            ArrayList<Integer> nativePids = new ArrayList<>(pids.length);
            for (int i : pids) {
                nativePids.add(Integer.valueOf(i));
            }
            ArrayList<Integer> appPids = new ArrayList<>();
            for (Map.Entry<Integer, List<ResourceInfo>> entry : this.mVdecStore.entrySet()) {
                int p = entry.getKey().intValue();
                if (!appPids.contains(Integer.valueOf(p)) && !nativePids.contains(Integer.valueOf(p))) {
                    appPids.add(Integer.valueOf(p));
                }
            }
            for (Map.Entry<Integer, List<ResourceInfo>> entry2 : this.mVencStore.entrySet()) {
                int p2 = entry2.getKey().intValue();
                if (!appPids.contains(Integer.valueOf(p2)) && !nativePids.contains(Integer.valueOf(p2))) {
                    appPids.add(Integer.valueOf(p2));
                }
            }
            String[] extra_app = {"com.vivo.gallery", "com.android.VideoPlayer"};
            int[] extraPids = Process.getPidsForCommands(extra_app);
            if (extraPids != null) {
                for (int i2 : extraPids) {
                    if (!appPids.contains(Integer.valueOf(i2))) {
                        appPids.add(Integer.valueOf(i2));
                    }
                }
            }
            VLog.d(TAG, "start dump process stack:" + nativePids.toString() + appPids.toString());
            VLog.d(TAG, "end dump");
        }
    }

    public long[] getForceRlsCids() {
        long[] tmpRet = null;
        List<Long> mCodecForceRlsCids = new ArrayList<>();
        long currentTimeMs = System.currentTimeMillis();
        synchronized (this.mTableLck) {
            for (Map.Entry<Integer, List<ResourceInfo>> entry : this.mVdecStore.entrySet()) {
                List<ResourceInfo> infos = entry.getValue();
                for (int i = 0; i < infos.size(); i++) {
                    long tmpCid = infos.get(i).cid;
                    if (((this.isResourceError && !infos.get(i).bRunning) || infos.get(i).bErrReport) && Math.abs(currentTimeMs - infos.get(i).addResTimeMs) > this.resErrReclaimTimeGapMs) {
                        VLog.d(TAG, "getReclaimPolicy would be reclaimed client id = " + tmpCid + ", isResourceError=" + this.isResourceError);
                        if (!mCodecForceRlsCids.contains(Long.valueOf(tmpCid))) {
                            mCodecForceRlsCids.add(Long.valueOf(tmpCid));
                        }
                    }
                }
            }
            for (Map.Entry<Integer, List<ResourceInfo>> entry2 : this.mVencStore.entrySet()) {
                List<ResourceInfo> infos2 = entry2.getValue();
                for (int i2 = 0; i2 < infos2.size(); i2++) {
                    long tmpCid2 = infos2.get(i2).cid;
                    if (((this.isResourceError && !infos2.get(i2).bRunning) || infos2.get(i2).bErrReport) && Math.abs(currentTimeMs - infos2.get(i2).addResTimeMs) > this.resErrReclaimTimeGapMs) {
                        VLog.d(TAG, "getReclaimPolicy would be reclaimed client id = " + tmpCid2 + ", isResourceError=" + this.isResourceError);
                        if (!mCodecForceRlsCids.contains(Long.valueOf(tmpCid2))) {
                            mCodecForceRlsCids.add(Long.valueOf(tmpCid2));
                        }
                    }
                }
            }
            if (mCodecForceRlsCids.size() > 0) {
                tmpRet = new long[mCodecForceRlsCids.size()];
                for (int i3 = 0; i3 < mCodecForceRlsCids.size(); i3++) {
                    tmpRet[i3] = mCodecForceRlsCids.get(i3).longValue();
                }
                mCodecForceRlsCids.clear();
                VLog.d(TAG, "getReclaimPolicy would be reclaimed clients size = " + tmpRet.length);
            }
            this.isResourceError = false;
        }
        return tmpRet;
    }

    /* JADX WARN: Removed duplicated region for block: B:106:0x02cd A[Catch: all -> 0x0326, TryCatch #2 {all -> 0x0326, blocks: (B:104:0x027e, B:106:0x02cd, B:108:0x02dd, B:110:0x02ef, B:112:0x02f3, B:113:0x0316), top: B:363:0x027e }] */
    /* JADX WARN: Removed duplicated region for block: B:50:0x011c  */
    /* JADX WARN: Removed duplicated region for block: B:52:0x011f A[RETURN] */
    /* JADX WARN: Removed duplicated region for block: B:53:0x0120  */
    /* JADX WARN: Unreachable blocks removed: 2, instructions: 10 */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public long[] getReclaimClientId(int r33, long r34) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 2711
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.media.VivoMediaResourceService.getReclaimClientId(int, long):long[]");
    }

    public int[] getResourcePid(int type) throws RemoteException {
        Map<Integer, List<ResourceInfo>> store;
        VLog.d(TAG, "getResourcePid type=" + type);
        if (type == 0) {
            store = this.mVencStore;
        } else if (type == 1) {
            store = this.mVdecStore;
        } else if (type == 3) {
            store = this.mAdecStore;
        } else {
            store = this.mAdecStore;
        }
        VLog.d(TAG, "getResourcePid store.size= " + store.size());
        if (store.size() < 1) {
            return null;
        }
        int[] ret = new int[store.size()];
        int i = 0;
        for (Map.Entry<Integer, List<ResourceInfo>> entry : store.entrySet()) {
            ret[i] = entry.getKey().intValue();
            i++;
        }
        return ret;
    }

    public void notifyHeartBeat(int pid) throws RemoteException {
        VLog.d(TAG, "notifyHeartBeat pid=" + pid);
    }

    public int[] getResourceWidth(int pid, int type) throws RemoteException {
        Map<Integer, List<ResourceInfo>> store;
        VLog.d(TAG, "getResourceWidth pid=" + pid);
        if (type == 0) {
            store = this.mVencStore;
        } else if (type == 1) {
            store = this.mVdecStore;
        } else if (type == 3) {
            store = this.mAdecStore;
        } else {
            store = this.mAdecStore;
        }
        List<ResourceInfo> mlist = store.get(Integer.valueOf(pid));
        if (mlist == null || mlist.size() == 0) {
            return null;
        }
        int[] ret = new int[mlist.size()];
        for (int i = 0; i < mlist.size(); i++) {
            ret[i] = mlist.get(i).width;
        }
        return ret;
    }

    public int[] getResourceHeight(int pid, int type) throws RemoteException {
        Map<Integer, List<ResourceInfo>> store;
        VLog.d(TAG, "getResourceHeight pid=" + pid);
        if (type == 0) {
            store = this.mVencStore;
        } else if (type == 1) {
            store = this.mVdecStore;
        } else if (type == 3) {
            store = this.mAdecStore;
        } else {
            store = this.mAdecStore;
        }
        List<ResourceInfo> mlist = store.get(Integer.valueOf(pid));
        if (mlist == null || mlist.size() == 0) {
            return null;
        }
        int[] ret = new int[mlist.size()];
        for (int i = 0; i < mlist.size(); i++) {
            ret[i] = mlist.get(i).height;
        }
        return ret;
    }

    public int[] getResourceBitrate(int pid, int type) throws RemoteException {
        Map<Integer, List<ResourceInfo>> store;
        VLog.d(TAG, "getResourceBitrate pid=" + pid);
        if (type == 0) {
            store = this.mVencStore;
        } else if (type == 1) {
            store = this.mVdecStore;
        } else if (type == 3) {
            store = this.mAdecStore;
        } else {
            store = this.mAdecStore;
        }
        List<ResourceInfo> mlist = store.get(Integer.valueOf(pid));
        if (mlist == null || mlist.size() == 0) {
            return null;
        }
        int[] ret = new int[mlist.size()];
        for (int i = 0; i < mlist.size(); i++) {
            ret[i] = mlist.get(i).bitrate;
        }
        return ret;
    }

    public int[] getResourceFramerate(int pid, int type) throws RemoteException {
        Map<Integer, List<ResourceInfo>> store;
        VLog.d(TAG, "getResourceFramerate pid=" + pid);
        if (type == 0) {
            store = this.mVencStore;
        } else if (type == 1) {
            store = this.mVdecStore;
        } else if (type == 3) {
            store = this.mAdecStore;
        } else {
            store = this.mAdecStore;
        }
        List<ResourceInfo> mlist = store.get(Integer.valueOf(pid));
        if (mlist == null || mlist.size() == 0) {
            return null;
        }
        int[] ret = new int[mlist.size()];
        for (int i = 0; i < mlist.size(); i++) {
            ret[i] = mlist.get(i).framerate;
        }
        return ret;
    }

    public String[] getResourceComponentName(int pid, int type) throws RemoteException {
        Map<Integer, List<ResourceInfo>> store;
        VLog.d(TAG, "getResourceComponentName pid=" + pid);
        if (type == 0) {
            store = this.mVencStore;
        } else if (type == 1) {
            store = this.mVdecStore;
        } else if (type == 3) {
            store = this.mAdecStore;
        } else {
            store = this.mAdecStore;
        }
        List<ResourceInfo> mlist = store.get(Integer.valueOf(pid));
        if (mlist == null || mlist.size() == 0) {
            return null;
        }
        String[] ret = new String[mlist.size()];
        for (int i = 0; i < mlist.size(); i++) {
            ret[i] = mlist.get(i).componentName;
        }
        return ret;
    }

    public String[] getResourceMime(int pid, int type) throws RemoteException {
        Map<Integer, List<ResourceInfo>> store;
        VLog.d(TAG, "getResourceMime pid=" + pid);
        if (type == 0) {
            store = this.mVencStore;
        } else if (type == 1) {
            store = this.mVdecStore;
        } else if (type == 3) {
            store = this.mAdecStore;
        } else {
            store = this.mAdecStore;
        }
        List<ResourceInfo> mlist = store.get(Integer.valueOf(pid));
        if (mlist == null || mlist.size() == 0) {
            return null;
        }
        String[] ret = new String[mlist.size()];
        for (int i = 0; i < mlist.size(); i++) {
            ret[i] = mlist.get(i).mime;
        }
        return ret;
    }

    public String getCurMediaInfo(int type) throws RemoteException {
        Map<Integer, List<ResourceInfo>> store;
        String ret;
        Long iTmpRenderTime;
        Long iCurRenderTime;
        String sCurRenderTime;
        String sCurRenderTime2;
        VLog.d(TAG, "getCurMediaInfo=" + type);
        if (type == 0) {
            Map<Integer, List<ResourceInfo>> store2 = this.mVencStore;
            store = store2;
        } else if (type == 1) {
            Map<Integer, List<ResourceInfo>> store3 = this.mVdecStore;
            store = store3;
        } else if (type == 3) {
            Map<Integer, List<ResourceInfo>> store4 = this.mAdecStore;
            store = store4;
        } else {
            Map<Integer, List<ResourceInfo>> store5 = this.mAdecStore;
            store = store5;
        }
        String ret2 = null;
        String sTmpRenderTime = "0";
        String sTmpRenderTime2 = "0";
        int CurPid = 0;
        int Curindex = 0;
        for (Map.Entry<Integer, List<ResourceInfo>> entry : store.entrySet()) {
            List<ResourceInfo> mlist = store.get(entry.getKey());
            if (mlist == null || mlist.size() == 0) {
                ret2 = ret2;
            } else {
                int i = 0;
                String str = sTmpRenderTime2;
                String sCurRenderTime3 = sTmpRenderTime;
                String sCurRenderTime4 = str;
                while (i < mlist.size()) {
                    String sTmpRenderTime3 = mlist.get(i).getRenderTime();
                    if (sTmpRenderTime3 == null) {
                        ret = ret2;
                        sCurRenderTime = sCurRenderTime3;
                    } else {
                        try {
                            iTmpRenderTime = Long.valueOf(Long.parseLong(sTmpRenderTime3));
                            iCurRenderTime = Long.valueOf(Long.parseLong(sCurRenderTime3));
                            ret = ret2;
                        } catch (Exception e) {
                            e = e;
                            ret = ret2;
                        }
                        if (iTmpRenderTime.longValue() > iCurRenderTime.longValue()) {
                            sCurRenderTime3 = sTmpRenderTime3;
                            if (CurPid == 0) {
                                sCurRenderTime2 = sCurRenderTime3;
                            } else {
                                try {
                                    sCurRenderTime2 = sCurRenderTime3;
                                    try {
                                        VLog.d(TAG, "mkmk clear bit than cur pid: " + entry.getKey() + ", Curindex: " + i + ", lst pid: : " + CurPid + ", lst index: " + Curindex);
                                        store.get(Integer.valueOf(CurPid)).get(Curindex).extParam.remove("render_time");
                                    } catch (Exception e2) {
                                        e = e2;
                                        sCurRenderTime3 = sCurRenderTime2;
                                        VLog.e(TAG, "error parseLong: " + e);
                                        i++;
                                        sCurRenderTime4 = sTmpRenderTime3;
                                        ret2 = ret;
                                    }
                                } catch (Exception e3) {
                                    e = e3;
                                    VLog.e(TAG, "error parseLong: " + e);
                                    i++;
                                    sCurRenderTime4 = sTmpRenderTime3;
                                    ret2 = ret;
                                }
                            }
                            CurPid = entry.getKey().intValue();
                            Curindex = i;
                            sCurRenderTime3 = sCurRenderTime2;
                            i++;
                            sCurRenderTime4 = sTmpRenderTime3;
                            ret2 = ret;
                        } else {
                            sCurRenderTime = sCurRenderTime3;
                            VLog.d(TAG, "mkmk clear small than cur pid: " + entry.getKey() + ", Curindex: " + i + ", lst pid: : " + CurPid + ", lst index: " + Curindex);
                            mlist.get(i).extParam.remove("render_time");
                        }
                    }
                    sCurRenderTime3 = sCurRenderTime;
                    i++;
                    sCurRenderTime4 = sTmpRenderTime3;
                    ret2 = ret;
                }
                String sCurRenderTime5 = sCurRenderTime3;
                sTmpRenderTime2 = sCurRenderTime4;
                sTmpRenderTime = sCurRenderTime5;
            }
        }
        String ret3 = ret2;
        if (CurPid != 0 && !sTmpRenderTime.equals("0")) {
            List<ResourceInfo> mlist2 = store.get(Integer.valueOf(CurPid));
            if (mlist2 == null || mlist2.size() == 0) {
                return null;
            }
            String ret4 = mlist2.get(Curindex).toString();
            return ret4;
        }
        return ret3;
    }

    public void notifyRegisterMonitor(int pid, IBinder remote) throws RemoteException {
        VLog.d(TAG, "notifyRegisterMonitor pid=" + pid);
        if (remote == null) {
            VLog.e(TAG, "notifyRegisterMonitor remote null");
            return;
        }
        synchronized (this.mMonitorTable) {
            DeathRecipient listener = new DeathRecipient(pid);
            remote.linkToDeath(listener, 0);
            this.mMonitorTable.put(Integer.valueOf(pid), remote);
            VLog.d(TAG, "insert mMonitorTable pid= " + pid + " binderdes= " + remote.getInterfaceDescriptor());
        }
        this.mProcessMap.put(Integer.valueOf(pid), remote.getInterfaceDescriptor());
    }

    public int getRemainCodecNum(int type) throws RemoteException {
        Map<Integer, List<ResourceInfo>> store;
        int max;
        int num = 0;
        int maxCodec = MAX_SUPPORT_CODEC_NUM;
        if (type == 0) {
            store = this.mVencStore;
        } else if (type == 1) {
            store = this.mVdecStore;
        } else if (type == 3) {
            store = this.mAdecStore;
        } else {
            store = this.mAdecStore;
        }
        for (Map.Entry<Integer, List<ResourceInfo>> entry : store.entrySet()) {
            List<ResourceInfo> lst = entry.getValue();
            for (int i = 0; i < lst.size(); i++) {
                ResourceInfo info = lst.get(i);
                if (info.extParam.containsKey("max-concurrent-instances") && maxCodec < (max = Integer.parseInt(info.extParam.get("max-concurrent-instances")))) {
                    maxCodec = max;
                }
                num++;
            }
        }
        if (maxCodec >= num) {
            return maxCodec - num;
        }
        return 0;
    }

    public String[] getExpandParamByKey(int pid, int type, String key) throws RemoteException {
        Map<Integer, List<ResourceInfo>> store;
        if (type == 0) {
            store = this.mVencStore;
        } else if (type == 1) {
            store = this.mVdecStore;
        } else if (type == 3) {
            store = this.mAdecStore;
        } else {
            store = this.mAdecStore;
        }
        List<ResourceInfo> lst = store.get(Integer.valueOf(pid));
        if (lst == null || lst.size() == 0) {
            return null;
        }
        String[] ret = new String[lst.size()];
        for (int i = 0; i < lst.size(); i++) {
            if (lst.get(i).extParam == null || !lst.get(i).extParam.containsKey(key)) {
                ret[i] = null;
            } else if (lst.get(i).extParam != null) {
                ret[i] = lst.get(i).extParam.get(key);
            }
        }
        return ret;
    }

    public int getCurrentSenses() throws RemoteException {
        VLog.d(TAG, "getCurrentSenses mCurrentScenes =" + this.mCurrentScenes);
        return this.mCurrentScenes;
    }

    public void isKeepFrozen(int pid, boolean forceUnfreeze, String reason) throws RemoteException {
        VivoSystemServiceFactory vssFactory;
        if (this.mVivoFreezeState == null && (vssFactory = VivoSystemServiceFactory.getSystemServiceFactoryImpl()) != null) {
            this.mVivoFreezeState = vssFactory.createVivoFreezeStateHelper();
        }
        if (this.mVivoFreezeState != null) {
            VLog.d(TAG, "call VivoStats try to unfreeze pid[" + pid + "] while it was frozen");
            this.mVivoFreezeState.isKeepFrozen(pid, forceUnfreeze, reason);
        }
    }

    private class MyBroadcastReceiver extends BroadcastReceiver {
        private MyBroadcastReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (action.equals(VivoMediaResourceService.ACTION_CLOSE_CAMERA)) {
                String packageName = intent.getStringExtra(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME);
                int id = intent.getIntExtra(VivoDragDropReport.REPORT_ID_KEY, 0);
                VLog.d(VivoMediaResourceService.TAG, "close camera packageName:" + packageName + " id:" + id);
                synchronized (VivoMediaResourceService.this.mLock) {
                    if (VivoMediaResourceService.this.mCameraOpenProcess.equals("com.tencent.mm")) {
                        if (VivoMediaResourceService.this.mVcEncodeMonitor != null) {
                            VivoMediaResourceService.this.mVcEncodeMonitor.finish();
                            VivoMediaResourceService.this.mVcEncodeMonitor = null;
                        }
                        if (VivoMediaResourceService.this.mVcDecodeMonitor != null) {
                            VivoMediaResourceService.this.mVcDecodeMonitor.finish();
                            VivoMediaResourceService.this.mVcDecodeMonitor = null;
                        }
                    }
                    VivoMediaResourceService.this.mCameraOpenProcess = "";
                }
                return;
            }
            if (action.equals(VivoMediaResourceService.ACTION_OPEN_CAMERA)) {
                String packageName2 = intent.getStringExtra(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME);
                int id2 = intent.getIntExtra(VivoDragDropReport.REPORT_ID_KEY, 0);
                VLog.d(VivoMediaResourceService.TAG, "open camera packageName:" + packageName2 + " id:" + id2);
                synchronized (VivoMediaResourceService.this.mLock) {
                    VivoMediaResourceService.this.mCameraOpenProcess = packageName2;
                }
            }
        }
    }
}
