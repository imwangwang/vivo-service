package com.android.server.location.gnss;

import android.app.ActivityManager;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.IVivoProcessObserver;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.location.Location;
import android.location.provider.ProviderRequest;
import android.os.FtBuild;
import android.os.Handler;
import android.os.HandlerExecutor;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.os.WorkSource;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.location.VivoHighAccLocation;
import com.android.server.location.VivoLocConf;
import com.android.server.location.VivoLocMonitorServiceProxy;
import com.android.server.location.VivoLocThread;
import com.android.server.location.VivoLocationDebugPanel;
import com.android.server.location.VivoLocationDiagnosticManager;
import com.android.server.location.VivoLocationFeatureConfig;
import com.android.server.location.VivoLocationLogger;
import com.android.server.location.VivoLocationNetworkMonitor;
import com.android.server.location.VivoLocationNotify;
import com.android.server.location.VivoLowPowerGeofenceManager;
import com.android.server.location.VivoMapsDataTransManager;
import com.android.server.location.VivoNetworkLocationData;
import com.android.server.location.gnss.IVivoGnssLocationProvider;
import com.android.server.location.gnss.VivoCoreLocationManager;
import com.android.server.location.gnss.VivoDRManager;
import com.android.server.location.gnss.VivoGpsPowerMonitor;
import com.android.server.location.scenedetect.VivoLocationForGarage;
import com.android.server.location.scenedetect.VivoWeakSigSceneDetector;
import com.android.server.location.vcode.VivoLocationVCodeManager;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.policy.VivoPolicyConstant;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.VivoCloudData;
import com.vivo.server.adapter.ServiceAdapterFactory;
import com.vivo.server.adapter.location.AbsIZatDCControllerAdapter;
import com.vivo.server.adapter.location.Diagnoster;
import com.vivo.services.autorecover.SystemAutoRecoverService;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.mediametrics.audio.adspcmd.VivoAdspCmdAnchor;
import com.vivo.services.qos.config.QoSConfigConstants;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.app.configuration.ContentValuesList;

/* loaded from: classes.dex */
public class VivoGnssLocationProviderImpl implements IVivoGnssLocationProvider, VivoCoreLocationManager.VivoCoreLocationManagerCallback {
    private static final int CUR_MODEL = 100;
    public static final String EVENT_ID = "00069|012";
    public static final String EXTYPE_ID = "1001";
    public static final String EXTYPE_NAME = "extype";
    private static final int FIX_AVAILABLE = 1;
    private static final int FIX_UNAVAILABLE = 0;
    private static final String GNSS_DEBUG_INTENT = "com.vivo.GNSS_DEBUG";
    private static final String GNSS_TRIGGER_EXCEPTION = "com.vivo.GNSS_EXCEPTION";
    private static final String LOCATION_ID = "203";
    private static final String MAX_CN0_DATA_INTENT = "com.vivo.MAX_CN0_DATA";
    public static final int MODULE_ID = 3900;
    private static final int MSG_CN0_LOST_SUDDENLY = 109;
    private static final int MSG_INIT_FOR_MAX_CN0_DATA = 107;
    private static final int MSG_NO_SV_OR_FIX = 101;
    private static final int MSG_REPORT_REC_DIAGNOSTIC = 112;
    private static final int MSG_RESTART_NAVIGATION = 104;
    private static final int MSG_SAVE_MAX_CN0_PER_DAY = 108;
    private static final int MSG_START_NAVIGATION = 100;
    private static final int MSG_STOP_GPS_REQUEST = 103;
    private static final int MSG_STOP_NAVIGATION = 105;
    private static final int MSG_STRONG_CN0_CONTINUE_BEGIN = 110;
    private static final int MSG_STRONG_CN0_CONTINUE_END = 111;
    private static final int MSG_SV_REPORT = 102;
    private static final long RECENT_FIX_TIMEOUT = 10000;
    private static final String RESTART_GPS_LABEL = "2042";
    public static final String TAG = "IVivoGnssLocationProvider";
    private static final int TIMES_OF_INTERVAL = 12;
    private static boolean hasWhiteListApp;
    private static boolean mAidingMode;
    private static long mJamming;
    private static int mPgaGainL1;
    private static int mPgaGainL5;
    private static VivoGnssLocationProviderImpl sInstance;
    private boolean factory_mode_flag;
    private AlarmManager mAlarmManager;
    private int mCn0JumpToZero;
    private int mCn0LostSuddenly;
    private ProviderRequest mCurrentRequest;
    private Handler mHandler;
    private long mInterval;
    public boolean mIsCode;
    private boolean mIsDrive;
    public volatile boolean mIsInterval;
    public volatile boolean mIsPreInterval;
    private long mLastFixTime;
    private long mLastSvReportTime;
    private int mLastTopCn0;
    private int mMaxCn0;
    private int mMaxCn0PerTime;
    private ArrayList<Integer> mMaxCn0Record;
    private int mMaxDriveCn0;
    private int mMaxDriveCn0PerTime;
    private ArrayList<Integer> mMaxDriveCn0Record;
    private volatile boolean mMeasReqNum;
    private IVivoGnssLocationProvider.IntfReloadProperties mReloadGpsPropertiesCallback;
    private IVivoGnssLocationProvider.IntfRequestPower mRequestPowerCallback;
    private int mStartNaviCount;
    private volatile boolean mStartPower;
    private volatile boolean mStopPower;
    private VivoCn0WeakManager mVivoCn0WeakManager;
    private VivoCoreLocationManager mVivoCoreLocationManager;
    private VivoGpsPowerMonitor mVivoGpsPowerMonitor;
    private VivoLocationFeatureConfig mVivoLocationFeatureConfig;
    private VivoLocationNetworkMonitor mVivoLocationNetworkMonitor;
    private VivoNetworkLocationData mVivomNetworkLocationData;
    private static boolean mGpsEnabled = false;
    private static boolean mGnssTestMode = "CTCC_RWC".equals(SystemProperties.get("ro.vivo.op.entry", LcmProperty.DEFAULT_SYS_LOG_CTRL));
    private static boolean mGnssPowerTestMode = "CTCC_RWC".equals(SystemProperties.get("ro.vivo.op.entry", LcmProperty.DEFAULT_SYS_LOG_CTRL));
    static long ALARM_TRIGGER_INTERVAL = 86400000;
    private static String LOCATION_ID_FOR_SMALL_DATA = "1906";
    private static String MAX_CN0_LABEL = "190602";
    private static int[] mContinueLevel = null;
    private static VivoLocationLogger VLog = VivoLocationLogger.getInstance();
    static final String[] PACKAGE_FILTER_LIST = {"com.baidu.BaiduMap", "com.autonavi.minimap", "com.tencent.map", "com.google.android.apps.maps", "com.sdu.didi.psnger"};
    private AbsIZatDCControllerAdapter mIZatAdapter = null;
    private boolean mDCStart = false;
    private int mCurrentInterval = -1;
    private int mCurrentRestartStatus = 0;
    private List<Integer> mTopSvsList = new ArrayList();
    private int mStrongContinueCount = 0;
    private boolean mScreenState = true;
    private long mLastRestartTime = 0;
    private int mRestartCount = 0;
    private String mRestartType = null;
    private Object mVCD = null;
    private Object mVCF = null;
    PendingIntent mCn0ReportAlarmPI = null;
    private long mNaviStartTime = 0;
    private int mSvReportTime = 0;
    private int mCn0StrongCount = 0;
    private boolean mContinueState = false;
    private long mContinueBegin = 0;
    private int mSvCount = 10;
    private int mCn0StrengthLevel = 35;
    private int mNaviTimeLimit = 300000;
    private String mCn0StrengthRecord = "";
    private VivoDRManager mVivoDRManager = null;
    private VivoLocationForGarage mVivoLocationForGarage = null;
    private WorkSource mWorkSource = null;
    private int mFixStatus = 0;
    private boolean mIsNavigating = false;
    private VivoLocationDiagnosticManager mDiagnoster = VivoLocationDiagnosticManager.getInstance();
    private VivoLocationVCodeManager mVCodeManager = VivoLocationVCodeManager.getInstance();
    private VivoMapsDataTransManager mMapsDataTransManager = VivoMapsDataTransManager.getInstance();
    private String[] mAidingApps = {"cn.com.vivo.vgnss", "vivo.rjyb.gpsautotest", "com.android.cts.verifier", "android.location.cts", "android.location.cts.gnss", "android.location.cts.fine", "android.location.cts.coarse", "com.android.shell", "android.seclocation.cts", "android.seclonglocation.cts", "com.google.android.location.gts", "com.mediatek.ygps", "com.gts.gts", "com.starriver.gnsstester"};
    private Context mContext = null;
    private String mForegroundPackageName = "";
    private AlertDialog tipsDialog = null;
    private boolean mIsCachedLocationOperatingGps = false;
    private final Object mLock = new Object();
    private final ArrayList<Float> topSpeedList = new ArrayList<>(10);
    private final ArrayList<String> mSlowGNSSPosEnabledProduct = new ArrayList<>();
    private JSONObject mSlowGNSSPosJSONObject = new JSONObject();
    private JSONObject mSlowGNSSSvHisAJSONObject = new JSONObject();
    private JSONObject mSlowGNSSSvHisBJSONObject = new JSONObject();
    private JSONObject mSlowGNSSLocHisJSONObject = new JSONObject();
    private JSONObject mSlowGNSSSvHisCJSONObject = new JSONObject();
    private JSONObject mSlowGNSSSvHisDJSONObject = new JSONObject();
    private int mHasOverCnr = 0;
    private long mLastHasOverCnrTime = 0;
    private long mTimeToFirstFix = 0;
    private long mFixRequestTime = 0;
    private int mHasRecOverCnr = 0;
    private boolean hasRecordSvT6 = false;
    private boolean hasRecoverSvT6 = false;
    private boolean hasRecordSvHisA = false;
    private boolean hasRecordSvHisB = false;
    private boolean hasRecordSvHisC = false;
    private boolean hasRecordSvHisD = false;
    private boolean hasRecordLocHis = false;
    private boolean hasReportCDS = false;
    private boolean mSlowGNSSPosEnabled = false;
    private boolean mSlowGNSSPosCdsEnabled = false;
    private boolean mSlowRecEnabled = false;
    private long mSlowFirstLocTime = 0;
    private long mSlowLastLocTime = 0;
    private int mCurrentCnt = 0;
    private float mAvgDriverSpeed = 0.0f;
    private float mMaxDriverSpeed = 0.0f;
    private int mAvgDriverTime = 0;
    private long mSlowRecLocTime = 0;
    private long mSlowSvFixTime = Long.MAX_VALUE;
    private boolean hasTTFF = false;
    private final ArrayList<Long> mRecList = new ArrayList<>(5);
    public double mStartEnergy = 0.0d;
    public long mStartTime = 0;
    public double mStopEnergy = 0.0d;
    public long mStopTime = 0;
    public long mExcepStartTime = 0;
    private long mPreNetTime = 0;
    private volatile int mGpsReqNum = 0;
    private final Object mPowerLock = new Object();
    private Callback mCallback = new Callback();
    private final BroadcastReceiver mBroadcastReceiver = new BroadcastReceiver() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl.1
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            VivoGnssLocationProviderImpl.VLog.d(VivoGnssLocationProviderImpl.TAG, "receive broadcast intent, action: " + action);
            if (action == null) {
                return;
            }
            if (action.equals(VivoGnssLocationProviderImpl.GNSS_DEBUG_INTENT)) {
                VivoGnssLocationProviderImpl.mGnssTestMode = intent.getBooleanExtra("Test", false);
                VivoGnssLocationProviderImpl.mGnssPowerTestMode = intent.getBooleanExtra("PowerTest", false);
                VivoGnssLocationProviderImpl.mAidingMode = intent.getBooleanExtra("ColdStartTest", false);
            } else if (action.equals(VivoGnssLocationProviderImpl.MAX_CN0_DATA_INTENT)) {
                if (VivoGnssLocationProviderImpl.this.mHandler != null) {
                    VivoGnssLocationProviderImpl.this.mHandler.obtainMessage(108, 0, 1, null).sendToTarget();
                }
            } else if (action.equals(VivoGnssLocationProviderImpl.GNSS_TRIGGER_EXCEPTION)) {
                VivoGnssLocationProviderImpl.this.mDiagnoster.reportEvent(0, VivoGnssLocationProviderImpl.VLog.getStackTraceString(new Throwable()));
            }
            if (action.equals(VivoPolicyConstant.ACTION_VIVO_LOG_CHANGED)) {
                String adbStatus = intent.getStringExtra("adblog_status");
                VivoGnssLocationProviderImpl.VLog.d(VivoGnssLocationProviderImpl.TAG, "mBroadcastReceiver adb:" + adbStatus);
                if ("on".equals(adbStatus)) {
                    GnssLocationProvider.DEBUG = true;
                    GnssLocationProvider.VERBOSE = true;
                    VivoGnssLocationProviderImpl.this.setDebug(true);
                    if (VivoGnssLocationProviderImpl.this.mIZatAdapter != null) {
                        VivoGnssLocationProviderImpl.this.mIZatAdapter.setDebug(true);
                    }
                    VivoDRManager.setDebug(true);
                } else {
                    VivoLocationLogger vivoLocationLogger = VivoGnssLocationProviderImpl.VLog;
                    VivoLocationLogger unused = VivoGnssLocationProviderImpl.VLog;
                    GnssLocationProvider.DEBUG = vivoLocationLogger.isLoggable(VivoGnssLocationProviderImpl.TAG, 3);
                    VivoLocationLogger vivoLocationLogger2 = VivoGnssLocationProviderImpl.VLog;
                    VivoLocationLogger unused2 = VivoGnssLocationProviderImpl.VLog;
                    GnssLocationProvider.VERBOSE = vivoLocationLogger2.isLoggable(VivoGnssLocationProviderImpl.TAG, 2);
                    VivoGnssLocationProviderImpl.this.setDebug(false);
                    if (VivoGnssLocationProviderImpl.this.mIZatAdapter != null) {
                        VivoGnssLocationProviderImpl.this.mIZatAdapter.setDebug(false);
                    }
                    VivoDRManager.setDebug(false);
                }
            }
            if (action.equals("android.intent.action.SCREEN_OFF")) {
                VivoGnssLocationProviderImpl.this.mScreenState = false;
                if (VivoGnssLocationProviderImpl.this.mVivoGpsPowerMonitor != null) {
                    VivoGnssLocationProviderImpl.this.mVivoGpsPowerMonitor.setIsScreenOn(false);
                }
            } else if (action.equals("android.intent.action.SCREEN_ON")) {
                VivoGnssLocationProviderImpl.this.mScreenState = true;
                if (VivoGnssLocationProviderImpl.this.mVivoGpsPowerMonitor != null) {
                    VivoGnssLocationProviderImpl.this.mVivoGpsPowerMonitor.setIsScreenOn(true);
                }
            }
            if (action.equals("android.vivo.bbklog.GNSS.CHANGED")) {
                String Gnsslog = intent.getStringExtra("gnsslog_status");
                VivoGnssLocationProviderImpl.VLog.d(VivoGnssLocationProviderImpl.TAG, "call GpsLogSwitch function Gnsslog " + Gnsslog);
                if (Gnsslog != null) {
                    if (Gnsslog.equals("on")) {
                        try {
                            SystemProperties.set("persist.vivo.gnss.hallog", "true");
                            VivoGnssLocationProviderImpl.VLog.d(VivoGnssLocationProviderImpl.TAG, "Gnsslog on ");
                            return;
                        } catch (Exception e) {
                            VivoGnssLocationProviderImpl.VLog.d(VivoGnssLocationProviderImpl.TAG, "set Gnsshal log on Error ");
                            return;
                        }
                    }
                    try {
                        SystemProperties.set("persist.vivo.gnss.hallog", "false");
                        VivoGnssLocationProviderImpl.VLog.d(VivoGnssLocationProviderImpl.TAG, "Gnsslog off ");
                    } catch (Exception e2) {
                        VivoGnssLocationProviderImpl.VLog.d(VivoGnssLocationProviderImpl.TAG, "set Gnsshal log off Error ");
                    }
                }
            }
        }
    };
    private IVivoProcessObserver mVivoProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl.4
        public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
            if (foregroundActivities) {
                String topAppName = cpn != null ? cpn.getPackageName() : "";
                VivoGnssLocationProviderImpl.this.mForegroundPackageName = packageName != null ? packageName : topAppName;
                VivoGnssLocationProviderImpl.VLog.d(VivoGnssLocationProviderImpl.TAG, "mForegroundPackageName:" + VivoGnssLocationProviderImpl.this.mForegroundPackageName);
            }
        }

        public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
        }

        public void onProcessDied(int pid, int uid, String packageName, String processName) {
            VivoGnssLocationProviderImpl.VLog.d(VivoGnssLocationProviderImpl.TAG, "packageName:" + packageName);
        }

        public void onProcessCreated(int pid, int uid, String packageName, String processName) {
        }
    };
    private DialogInterface.OnClickListener dialogListen = new DialogInterface.OnClickListener() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl.7
        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialog, int which) {
            switch (which) {
                case -1:
                    VivoGnssLocationProviderImpl.this.factory_mode_flag = false;
                    VivoGnssLocationProviderImpl.this.unRegisterProcessObserver();
                    break;
            }
        }
    };

    private enum SlowGNSSPosEnum {
        DISABLE,
        FACTORY,
        NO_FIX,
        NO_SV,
        GPM_EN,
        GPM_DIS,
        BIG,
        REQUEST,
        UPDATE,
        START,
        LOC_IN,
        SV_6ST,
        TOP_ERR,
        SV_HIS_B,
        SV_HIS_A,
        SV_HIS_C,
        SV_HIS_D,
        FIX,
        LOC_HIS,
        SP_MAX,
        STOP,
        REMOVE,
        BASE,
        ERT,
        BDS,
        BDS_L5,
        GPS,
        GPS_L5,
        GLO,
        GAL,
        GPS_SCO,
        NET_SCO,
        EPH,
        ALM,
        NET,
        NET_TP,
        RSSI,
        SP_PS,
        BEAR_PS,
        TTFF,
        SV_6REC,
        REC_TTFF,
        REC_VEL
    }

    static {
        mAidingMode = "CTCC_RWC".equals(SystemProperties.get("ro.vivo.op.entry", LcmProperty.DEFAULT_SYS_LOG_CTRL)) || "on".equals(SystemProperties.get("persist.vivo.aiding", SystemAutoRecoverService.VALUE_SWITCH_OFF));
        hasWhiteListApp = false;
        mJamming = 0L;
        mPgaGainL1 = 0;
        mPgaGainL5 = 0;
    }

    private class Callback {
        IVivoGnssLocationProvider.IntfEnableGps mEnableGpsCallback;
        IVivoGnssLocationProvider.IntfReportLocation mReportLocationCallback;

        public Callback() {
        }

        public void setEnableGpsCallback(IVivoGnssLocationProvider.IntfEnableGps callback) {
            this.mEnableGpsCallback = callback;
        }

        public void setReportLocationCallback(IVivoGnssLocationProvider.IntfReportLocation callback) {
            this.mReportLocationCallback = callback;
        }

        public void enableGps(boolean enable, boolean preStart) {
            if (this.mEnableGpsCallback != null) {
                this.mEnableGpsCallback.enableGps(enable, preStart);
            }
        }

        public void reportLocation(Location location) {
            if (this.mReportLocationCallback != null) {
                this.mReportLocationCallback.reportLocation(location);
            }
        }
    }

    public static synchronized VivoGnssLocationProviderImpl getInstance() {
        if (sInstance == null) {
            sInstance = new VivoGnssLocationProviderImpl();
        }
        return sInstance;
    }

    private VivoGnssLocationProviderImpl() {
    }

    @Override // com.android.server.location.gnss.VivoCoreLocationManager.VivoCoreLocationManagerCallback
    /* renamed from: reportFusedLocation, reason: merged with bridge method [inline-methods] and merged with bridge method [inline-methods] */
    public void lambda$initialize$3(Location location) {
        this.mCallback.reportLocation(location);
    }

    @Override // com.android.server.location.gnss.VivoCoreLocationManager.VivoCoreLocationManagerCallback
    /* renamed from: enableGps, reason: merged with bridge method [inline-methods] */
    public void lambda$initialize$0(boolean enable) {
        this.mCallback.enableGps(enable, false);
        if (this.mSlowGNSSPosEnabled) {
            if (enable) {
                putJsonArray(this.mSlowGNSSPosJSONObject, SlowGNSSPosEnum.GPM_EN.name(), String.valueOf(System.currentTimeMillis()));
            } else {
                putJsonArray(this.mSlowGNSSPosJSONObject, SlowGNSSPosEnum.GPM_DIS.name(), String.valueOf(System.currentTimeMillis()));
            }
        }
    }

    @Override // com.android.server.location.gnss.VivoCoreLocationManager.VivoCoreLocationManagerCallback
    public void enableGps(boolean enable, boolean preStart) {
        if (this.mCurrentRequest == null || (enable && !VivoLocationNotify.getInstance(this.mContext).getLocationMode())) {
            VLog.d(TAG, "skip_vivo_start, enable:" + enable + " preStart:" + preStart + " curReq:" + this.mCurrentRequest, true);
            return;
        }
        this.mIsCachedLocationOperatingGps = preStart;
        this.mCallback.enableGps(enable, preStart);
        this.mIsCachedLocationOperatingGps = false;
    }

    public Executor getVivoExecutor() {
        if (this.mHandler == null) {
            this.mHandler = new VivoGnssLocationProviderExtHandler(VivoLocThread.getInstance().getGnssProviderLooper());
        }
        return new HandlerExecutor(this.mHandler);
    }

    public Looper getVivoLooper() {
        return VivoLocThread.getInstance().getGnssProviderLooper();
    }

    public void initialize(final Context context, IVivoGnssLocationProvider.IntfReportLocation reportLocationCallback, IVivoGnssLocationProvider.IntfEnableGps enableGpsCallback, IVivoGnssLocationProvider.IntfReloadProperties reloadGpsPropertiesCallback, IVivoGnssLocationProvider.IntfRequestPower requestPowerCallback) {
        this.mCallback.setReportLocationCallback(reportLocationCallback);
        this.mCallback.setEnableGpsCallback(enableGpsCallback);
        this.mContext = context;
        this.mReloadGpsPropertiesCallback = reloadGpsPropertiesCallback;
        this.mRequestPowerCallback = requestPowerCallback;
        this.mVivoLocationFeatureConfig = VivoLocationFeatureConfig.getInstance();
        this.mVivoGpsPowerMonitor = new VivoGpsPowerMonitor(context, new VivoGpsPowerMonitor.GnssLocationProviderCallback() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl$$ExternalSyntheticLambda2
            @Override // com.android.server.location.gnss.VivoGpsPowerMonitor.GnssLocationProviderCallback
            public final void enableGps(boolean z) {
                this.f$0.lambda$initialize$0(z);
            }
        }, VivoLocThread.getInstance().getGnssProviderLooper());
        this.mHandler.post(new Runnable() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl.2
            @Override // java.lang.Runnable
            public void run() {
                IntentFilter intentFilter = new IntentFilter();
                intentFilter.addAction(VivoGnssLocationProviderImpl.GNSS_DEBUG_INTENT);
                intentFilter.addAction(VivoPolicyConstant.ACTION_VIVO_LOG_CHANGED);
                intentFilter.addAction("android.intent.action.SCREEN_OFF");
                intentFilter.addAction("android.intent.action.SCREEN_ON");
                intentFilter.addAction(VivoGnssLocationProviderImpl.MAX_CN0_DATA_INTENT);
                intentFilter.addAction(VivoGnssLocationProviderImpl.GNSS_TRIGGER_EXCEPTION);
                intentFilter.addAction("android.vivo.bbklog.GNSS.CHANGED");
                context.registerReceiverAsUser(VivoGnssLocationProviderImpl.this.mBroadcastReceiver, UserHandle.ALL, intentFilter, null, VivoGnssLocationProviderImpl.this.mHandler, 2);
            }
        });
        this.mStartNaviCount = 0;
        this.mLastTopCn0 = 0;
        this.mLastSvReportTime = 0L;
        this.mCn0LostSuddenly = 0;
        this.mCn0JumpToZero = 0;
        this.mVivomNetworkLocationData = new VivoNetworkLocationData(context);
        this.mVivoCoreLocationManager = new VivoCoreLocationManager(context, this);
        ServiceAdapterFactory serviceAdapterFactory = ServiceAdapterFactory.getServiceAdapterFactory();
        if (serviceAdapterFactory == null) {
            VLog.e(TAG, "null = serviceAdapterFactory");
        } else {
            this.mIZatAdapter = ServiceAdapterFactory.getServiceAdapterFactory().getIZatDCControllerAdapter();
            if (this.mIZatAdapter == null) {
                VLog.e(TAG, "mIZatAdapter = null");
            } else {
                if (!this.mDCStart) {
                    this.mDCStart = this.mIZatAdapter.initDC(this.mContext);
                    VLog.w(TAG, "initDC");
                    this.mIZatAdapter.setVCodeIntf(new AbsIZatDCControllerAdapter.IntfVCode() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl$$ExternalSyntheticLambda3
                        public final void reportVCode(String str, HashMap map) {
                            VivoLocationDebugPanel.getInstance().reportVCode(str, map);
                        }
                    });
                }
                this.mIZatAdapter.setDiagnosticCallback(new Diagnoster() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl.3
                    public void Log(String log) {
                        VivoGnssLocationProviderImpl.VLog.i("IZatAdapter", log, true);
                    }

                    public void addKeyValue(String key, String value) {
                        VivoGnssLocationProviderImpl.this.mDiagnoster.addKeyValue(key, value);
                    }

                    public void reportEvent(int type, String stack) {
                        VivoGnssLocationProviderImpl.this.mDiagnoster.reportEvent(type, stack);
                    }

                    public void updateXtraStatus(boolean valid, long updateTime) {
                        VivoGnssLocationProviderImpl.this.mDiagnoster.updateXtraStatus(valid, updateTime);
                        VivoGnssLocationProviderImpl.this.mVCodeManager.updateXtraStatus(valid, updateTime);
                        VivoGnssLocationProviderImpl.this.mMapsDataTransManager.updateXtraStatus(valid);
                    }

                    public void updateRefLocStatus(Location refLoc, long updateTime) {
                        VivoGnssLocationProviderImpl.this.mDiagnoster.updateRefLocStatus(refLoc, updateTime);
                        VivoGnssLocationProviderImpl.this.mVCodeManager.updateRefLocStatus(refLoc, updateTime);
                        VivoGnssLocationProviderImpl.this.mMapsDataTransManager.injectLocation();
                    }

                    public void updateRefTimeStatus(boolean valid, String type, long updateTime, String bootType) {
                        VivoGnssLocationProviderImpl.this.mDiagnoster.updateRefTimeStatus(valid, type, updateTime);
                        VivoGnssLocationProviderImpl.this.mVCodeManager.updateRefTimeStatus(valid, type, updateTime, bootType);
                        VivoGnssLocationProviderImpl.this.mMapsDataTransManager.updateRefTimeStatus(valid);
                    }

                    public void updatePgaGain(int pgaGainL1, int pgaGainL5) {
                        VivoGnssLocationProviderImpl.this.mVCodeManager.updatePgaGain(pgaGainL1, pgaGainL5);
                        VivoGnssLocationProviderImpl.this.mMapsDataTransManager.updatePgaGain(pgaGainL1, pgaGainL5);
                        VivoGnssLocationProviderImpl.mPgaGainL1 = pgaGainL1;
                        VivoGnssLocationProviderImpl.mPgaGainL5 = pgaGainL5;
                    }

                    public void updateJammedSignalsMask(long jammedSignalsMask) {
                        VivoGnssLocationProviderImpl.this.mVCodeManager.updateJammedSignalsMask(jammedSignalsMask);
                        VivoGnssLocationProviderImpl.mJamming = jammedSignalsMask;
                    }
                });
                VLog.w(TAG, "set diag callback to adapter");
                if (VivoHighAccLocation.getInstance() != null && this.mIZatAdapter != null) {
                    VivoHighAccLocation.getInstance().setIzatDC(this.mIZatAdapter);
                }
            }
        }
        this.mVCD = getVCD(context);
        this.mVCF = getVCF();
        this.mVivoCn0WeakManager = new VivoCn0WeakManager(this.mContext);
        this.mAlarmManager = (AlarmManager) this.mContext.getSystemService("alarm");
        this.mMaxCn0Record = new ArrayList<>();
        this.mMaxDriveCn0Record = new ArrayList<>();
        this.mCn0ReportAlarmPI = null;
        this.mMaxCn0 = 0;
        this.mMaxDriveCn0 = 0;
        this.mIsDrive = false;
        if (this.mHandler != null) {
            this.mHandler.sendEmptyMessage(107);
        }
        this.mCn0StrengthRecord = "";
        this.mNaviStartTime = 0L;
        this.mSvReportTime = 0;
        this.mCn0StrongCount = 0;
        this.mContinueState = false;
        this.mContinueBegin = 0L;
        mContinueLevel = new int[6];
        this.mNaviStartTime = SystemClock.elapsedRealtime();
        VivoLocConf.getInstance().registerListener(VivoLocConf.CN0_STRENGTH, new VivoLocConf.ContentValuesListChangedListener() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl$$ExternalSyntheticLambda4
            @Override // com.android.server.location.VivoLocConf.ContentValuesListChangedListener
            public final void onConfigChanged(ContentValuesList contentValuesList) {
                this.f$0.parseCn0StrengthConfig(contentValuesList);
            }
        });
        VivoLocConf.getInstance().registerListener(VivoLocConf.CLK_PARAMS, new VivoLocConf.ContentValuesListChangedListener() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl$$ExternalSyntheticLambda5
            @Override // com.android.server.location.VivoLocConf.ContentValuesListChangedListener
            public final void onConfigChanged(ContentValuesList contentValuesList) throws NumberFormatException {
                this.f$0.parseClkParamsConfig(contentValuesList);
            }
        });
        this.mVivoDRManager = new VivoDRManager(this.mContext, new VivoDRManager.VivoGnssLocationProviderExtCallback() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl$$ExternalSyntheticLambda6
            @Override // com.android.server.location.gnss.VivoDRManager.VivoGnssLocationProviderExtCallback
            public final void reportDRLocation(Location location) {
                this.f$0.lambda$initialize$2(location);
            }
        });
        VivoLocationDebugPanel.getInstance().addDebugStringCallback("Gnss丢星规避", new VivoLocationDebugPanel.DebugStringCallback() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl$$ExternalSyntheticLambda7
            @Override // com.android.server.location.VivoLocationDebugPanel.DebugStringCallback
            public final String getDebugString() {
                return this.f$0.getDebugString();
            }
        });
        VivoLowPowerGeofenceManager.getInstance(this.mContext).setReportLocCallback(new VivoLowPowerGeofenceManager.VivoGnssLocationProviderExtCallback() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl$$ExternalSyntheticLambda8
            @Override // com.android.server.location.VivoLowPowerGeofenceManager.VivoGnssLocationProviderExtCallback
            public final void reportScpLocation(Location location) {
                this.f$0.lambda$initialize$3(location);
            }
        });
        if (this.mVCodeManager != null) {
            this.mVCodeManager.addSlowTTFFConfigCallback(new VivoLocationVCodeManager.SlowTTFFConfigCallback() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl$$ExternalSyntheticLambda9
                @Override // com.android.server.location.vcode.VivoLocationVCodeManager.SlowTTFFConfigCallback
                public final void configChanged(boolean z, boolean z2, boolean z3) {
                    this.f$0.updateSlowTTFFConfig(z, z2, z3);
                }
            });
        }
        this.factory_mode_flag = true;
        if ("yes".equals(SystemProperties.get(LcmProperty.FACTORY_MODE, LcmProperty.DEFAULT_SYS_LOG_CTRL)) && "0".equals(SystemProperties.get("sys.bsptest.gps", "0"))) {
            registerProcessObserver();
        }
    }

    private void registerProcessObserver() {
        try {
            VLog.d(TAG, "registerProcessObserver");
            ActivityManager.getService().registerVivoProcessObserver(this.mVivoProcessObserver, 5);
        } catch (Exception e) {
            VLog.e(TAG, "error registerProcessObserver " + e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void unRegisterProcessObserver() {
        try {
            VLog.d(TAG, "unRegisterProcessObserver");
            ActivityManager.getService().unregisterVivoProcessObserver(this.mVivoProcessObserver);
        } catch (Exception e) {
            VLog.e(TAG, "error unRegisterProcessObserver " + e);
        }
    }

    public void updateEnabled(boolean enable) {
        mGpsEnabled = enable;
        VLog.i(TAG, "updateEnabled:" + enable, true);
        if (!enable && this.mSlowGNSSPosEnabled) {
            putJsonArray(this.mSlowGNSSPosJSONObject, SlowGNSSPosEnum.DISABLE.name(), String.valueOf(System.currentTimeMillis()));
        }
    }

    public void onStartNavigating(int interval) {
        if (this.mSlowGNSSPosEnabled) {
            long time = System.currentTimeMillis();
            putJsonArray(this.mSlowGNSSPosJSONObject, SlowGNSSPosEnum.START.name(), String.valueOf(time));
            if (this.mVivoLocationNetworkMonitor != null) {
                putJsonArray(this.mSlowGNSSPosJSONObject, SlowGNSSPosEnum.NET.name(), putJsonObjectValue(new JSONObject(), String.valueOf(time), String.valueOf(this.mVivoLocationNetworkMonitor.getIsNetworkAvailable())));
            }
        }
        this.mDiagnoster.startNavigation(interval);
        this.mVCodeManager.startNavigating();
        this.mMapsDataTransManager.startNavigating();
        if (!mGnssTestMode && !mGnssPowerTestMode) {
            this.mVivoGpsPowerMonitor.startGpsPowerMonitor();
        }
        this.mVivoCoreLocationManager.onStartNavigating();
        long now = System.currentTimeMillis();
        this.mVivomNetworkLocationData.startNavigating();
        if (this.mIZatAdapter != null) {
            if (!this.mDCStart) {
                this.mDCStart = this.mIZatAdapter.initDC(this.mContext);
            }
            if (this.mDCStart) {
                this.mIZatAdapter.startNavigating(now, hasWhiteListApp);
            }
        }
        if (VivoCn0WeakManager.isCn0WeakManagerOn() && this.mVivoCn0WeakManager != null) {
            this.mVivoCn0WeakManager.startNavigating(now);
        }
        this.mLastFixTime = 0L;
        this.mFixStatus = 0;
        VivoWeakSigSceneDetector vivoWeakSigSceneDetector = VivoWeakSigSceneDetector.getInstance(this.mContext);
        if (vivoWeakSigSceneDetector != null) {
            vivoWeakSigSceneDetector.updateFixAvailable(false);
        }
        VivoLocMonitorServiceProxy vivoLocMonitorServiceProxy = VivoLocMonitorServiceProxy.getInstance(this.mContext);
        vivoLocMonitorServiceProxy.onNavigatingStatusChanged(true);
        this.mIsDrive = false;
        this.mHandler.obtainMessage(100, interval, 1, null).sendToTarget();
        if (this.mVivoDRManager != null) {
            this.mVivoDRManager.startVPDR();
        }
        try {
            this.mIsNavigating = true;
            SystemProperties.set("persist.sys.gnss.start", "1");
        } catch (Exception e) {
            VLog.e(TAG, "Exception: " + e);
        }
        if (vivoWeakSigSceneDetector != null) {
            vivoWeakSigSceneDetector.updateNavigatingState(true);
        }
    }

    public void onStopNavigating() {
        VLog.i(TAG, "onStopNavigating", true);
        if (this.mSlowGNSSPosEnabled) {
            putJsonArray(this.mSlowGNSSPosJSONObject, SlowGNSSPosEnum.STOP.name(), String.valueOf(System.currentTimeMillis()));
        }
        this.mMapsDataTransManager.stopNavigating();
        if (this.mIsCachedLocationOperatingGps) {
            this.mVivoGpsPowerMonitor.stopGpsPowerMonitor();
        }
        VivoWeakSigSceneDetector vivoWeakSigSceneDetector = VivoWeakSigSceneDetector.getInstance(this.mContext);
        this.mVivoCoreLocationManager.onStopNavigating();
        this.mVivomNetworkLocationData.stopNavigating();
        long now = System.currentTimeMillis();
        if (VivoCn0WeakManager.isCn0WeakManagerOn() && this.mVivoCn0WeakManager != null) {
            this.mVivoCn0WeakManager.stopNavigating(now);
        }
        if (this.mIZatAdapter != null && this.mDCStart) {
            this.mIZatAdapter.stopNavigating(now, hasWhiteListApp);
            if (this.mWorkSource == null || (this.mWorkSource != null && this.mWorkSource.size() == 0)) {
                hasWhiteListApp = false;
            }
        }
        this.mFixStatus = 0;
        if (vivoWeakSigSceneDetector != null) {
            vivoWeakSigSceneDetector.updateFixAvailable(false);
        }
        VivoLocMonitorServiceProxy vivoLocMonitorServiceProxy = VivoLocMonitorServiceProxy.getInstance(this.mContext);
        vivoLocMonitorServiceProxy.onNavigatingStatusChanged(false);
        if (this.mVivoDRManager != null) {
            this.mVivoDRManager.stopVPDR();
        }
        if (vivoWeakSigSceneDetector != null) {
            vivoWeakSigSceneDetector.updateNavigatingState(false);
        }
        this.mDiagnoster.stopNavigating();
        this.mLastFixTime = 0L;
        this.mHandler.obtainMessage(105, 0, 1, null).sendToTarget();
    }

    public void stopNavigating() {
        VLog.i(TAG, "stopNavigating", true);
        this.mVCodeManager.stopNavigating();
        this.mVivoGpsPowerMonitor.stopGpsPowerMonitor();
        this.mHandler.removeMessages(109);
        this.mHandler.obtainMessage(103, 0, 1, null).sendToTarget();
        try {
            this.mIsNavigating = false;
            SystemProperties.set("persist.sys.gnss.start", "0");
        } catch (Exception e) {
            VLog.e(TAG, "Exception: " + e);
        }
    }

    public boolean onSetRequest(ProviderRequest request) {
        int satelliteState;
        this.mCurrentRequest = request;
        final WorkSource source = request.getWorkSource();
        this.mInterval = request.getIntervalMillis();
        VLog.i(TAG, "onSetRequest:" + request + " worksource:" + source + "Interval:" + this.mInterval, true);
        this.mWorkSource = source;
        if (this.mSlowGNSSPosEnabled) {
            long time = SystemClock.elapsedRealtime();
            if (request.isActive()) {
                if (!this.mIsNavigating) {
                    slowGNSSInit();
                    this.mFixRequestTime = time;
                    JSONObject mTempJSON = putJsonObjectValue(new JSONObject(), String.valueOf(System.currentTimeMillis()), String.valueOf(request));
                    putJsonObjectValue(mTempJSON, SlowGNSSPosEnum.ERT.name(), String.valueOf(this.mFixRequestTime));
                    putJsonArray(this.mSlowGNSSPosJSONObject, SlowGNSSPosEnum.REQUEST.name(), mTempJSON);
                }
            } else {
                JSONObject mTempJson = putJsonObjectValue(new JSONObject(), String.valueOf(System.currentTimeMillis()), String.valueOf(request));
                putJsonObjectValue(mTempJson, SlowGNSSPosEnum.REMOVE.name(), String.valueOf(time - this.mFixRequestTime));
                putJsonObjectValue(mTempJson, SlowGNSSPosEnum.ERT.name(), String.valueOf(time));
                putJsonArray(this.mSlowGNSSPosJSONObject, SlowGNSSPosEnum.REMOVE.name(), mTempJson);
                VLog.d(TAG, "ready to report the slow data");
                reportSlowGNSS();
            }
        }
        VivoWeakSigSceneDetector vivoWeakSigSceneDetector = VivoWeakSigSceneDetector.getInstance(this.mContext);
        if (vivoWeakSigSceneDetector != null) {
            vivoWeakSigSceneDetector.updateLocationPkg(source);
        }
        int satelliteSupport = SystemProperties.getInt("ro.boot.vivo.satellite.support", 0);
        if (satelliteSupport > 0 && request != ProviderRequest.EMPTY_REQUEST && (satelliteState = Settings.Global.getInt(this.mContext.getContentResolver(), "vivo_satellite_state", 0)) > 0) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() throws SecurityException {
                    this.f$0.lambda$onSetRequest$4(source);
                }
            });
            VLog.d(TAG, "on satellite_mode:" + satelliteSupport + VivoWmsFoldUiUtil.COMMA_SEPARATOR + satelliteState, true);
            return false;
        }
        if (this.factory_mode_flag && "yes".equals(SystemProperties.get(LcmProperty.FACTORY_MODE, LcmProperty.DEFAULT_SYS_LOG_CTRL)) && "0".equals(SystemProperties.get("sys.bsptest.gps", "0")) && request.isActive()) {
            VLog.d(TAG, "Now in factory mode do not allow APP to call GPS moudle");
            if (this.mSlowGNSSPosEnabled) {
                putJsonArray(this.mSlowGNSSPosJSONObject, SlowGNSSPosEnum.FACTORY.name(), String.valueOf(System.currentTimeMillis()));
            }
            if (source != null) {
                String tempSource = source.toString();
                if (tempSource.contains(this.mForegroundPackageName)) {
                    popOutSuggestion();
                }
            }
            return false;
        }
        this.mVivoCoreLocationManager.onSetRequest(request.isActive(), source);
        if (VivoCn0WeakManager.isCn0WeakManagerOn() && this.mVivoCn0WeakManager == null) {
            VLog.d(TAG, "VivoCn0WeakManager + isCn0WeakManagerOn");
            this.mVivoCn0WeakManager = new VivoCn0WeakManager(this.mContext);
        }
        if (VivoCn0WeakManager.isCn0WeakManagerOn() && this.mVivoCn0WeakManager != null && request != null && request.isActive() && source != null) {
            long requestTime = System.currentTimeMillis();
            this.mVivoCn0WeakManager.handleSetRequest(source, requestTime);
        }
        if (this.mVivoDRManager != null) {
            this.mVivoDRManager.onSetRequest(request.isActive(), source);
        }
        if (request != null && source != null && source.size() > 0) {
            if (isHasWhiteListApp(source)) {
                if (this.mIZatAdapter != null && this.mDCStart) {
                    this.mIZatAdapter.onSetRequest(request.toString(), source.toString());
                    if (request.isActive()) {
                        hasWhiteListApp = true;
                    }
                }
            } else {
                hasWhiteListApp = false;
            }
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onSetRequest$4(WorkSource source) throws SecurityException {
        String forePackageName = null;
        try {
            ActivityManager am = (ActivityManager) this.mContext.getSystemService(VivoFirewall.TYPE_ACTIVITY);
            List<ActivityManager.RunningTaskInfo> taskInfo = am.getRunningTasks(1);
            ComponentName componentName = taskInfo.get(0).topActivity;
            forePackageName = componentName.getPackageName();
        } catch (Exception e) {
            VLog.e(TAG, e.toString());
        }
        if (source != null && forePackageName != null && !QoSConfigConstants.TAG_PHONE.equals(forePackageName) && source.toString().contains(forePackageName)) {
            Toast.makeText(this.mContext, 51250369, 0).show();
        }
        VLog.d(TAG, "request:" + source + ", fore:" + forePackageName, true);
    }

    public void onReportGpsLocation(boolean started, Location location) throws Throwable {
        Object obj;
        int index;
        if (this.mSlowGNSSPosEnabled) {
            Object obj2 = this.mLock;
            synchronized (obj2) {
                try {
                    try {
                        long time = System.currentTimeMillis();
                        if (this.mTimeToFirstFix == 0 && started) {
                            this.mTimeToFirstFix = SystemClock.elapsedRealtime();
                            JSONObject mTempJson = putJsonObjectValue(new JSONObject(), SlowGNSSPosEnum.TTFF.name(), String.valueOf(this.mTimeToFirstFix - this.mFixRequestTime));
                            putJsonObjectValue(mTempJson, String.valueOf(time), String.valueOf(this.mTimeToFirstFix));
                            putJsonArray(this.mSlowGNSSPosJSONObject, SlowGNSSPosEnum.FIX.name(), mTempJson);
                            obj = obj2;
                            VLog.d(TAG, "real ttff is " + (this.mTimeToFirstFix - this.mFixRequestTime));
                            if (this.mHasOverCnr > 0) {
                                putJsonArray(this.mSlowGNSSPosJSONObject, SlowGNSSPosEnum.TOP_ERR.name(), putJsonObjectValue(new JSONObject(), String.valueOf(time), String.valueOf(this.mHasOverCnr)));
                                this.mHasOverCnr = 0;
                                this.mLastHasOverCnrTime = 0L;
                            }
                        } else {
                            obj = obj2;
                        }
                        JSONObject mJSONObject = new JSONObject();
                        if (location.hasSpeed() && location.getSpeed() > 0.0f) {
                            float speed = location.getSpeed();
                            if (this.topSpeedList.size() < 10) {
                                this.topSpeedList.add(Float.valueOf(speed));
                            } else {
                                float min = ((Float) Collections.min(this.topSpeedList)).floatValue();
                                if (speed > min && (index = this.topSpeedList.indexOf(Float.valueOf(min))) >= 0 && index < 10) {
                                    this.topSpeedList.set(index, Float.valueOf(speed));
                                }
                            }
                        }
                        if (this.mSlowGNSSLocHisJSONObject.length() < 10) {
                            if (location.hasSpeed() && location.getSpeed() > 0.0f) {
                                putJsonObjectValue(mJSONObject, SlowGNSSPosEnum.SP_PS.name(), String.valueOf(location.getSpeed()));
                            }
                            if (location.hasBearing()) {
                                putJsonObjectValue(mJSONObject, SlowGNSSPosEnum.BEAR_PS.name(), String.valueOf(location.getBearing()));
                            }
                            if (mJSONObject.length() > 0) {
                                putJsonObjectValue(this.mSlowGNSSLocHisJSONObject, String.valueOf(time), mJSONObject);
                            }
                        } else if (!this.hasRecordLocHis) {
                            putJsonArray(this.mSlowGNSSPosJSONObject, SlowGNSSPosEnum.LOC_HIS.name(), this.mSlowGNSSLocHisJSONObject);
                            this.hasRecordLocHis = true;
                        }
                        if (this.mSlowRecEnabled) {
                            VLog.d(TAG, "recovery reportlocation time:" + this.mSlowLastLocTime + VivoWmsFoldUiUtil.COMMA_SEPARATOR + (time - this.mSlowLastLocTime));
                            if (this.mSlowLastLocTime != 0 && time - this.mSlowLastLocTime > 10000) {
                                this.mSlowFirstLocTime = time;
                                this.mSlowRecLocTime = time;
                                this.hasRecordSvHisC = false;
                                this.hasRecordSvHisD = false;
                                this.mCurrentCnt++;
                            }
                            this.mSlowLastLocTime = time;
                            if (location.hasSpeed() && location.getSpeed() > 0.0f) {
                                this.mAvgDriverTime++;
                                this.mAvgDriverSpeed += location.getSpeed();
                                this.mMaxDriverSpeed = Math.max(this.mMaxDriverSpeed, location.getSpeed());
                            }
                        }
                    } catch (Throwable th) {
                        th = th;
                        throw th;
                    }
                } catch (Throwable th2) {
                    th = th2;
                    throw th;
                }
            }
            throw th;
        }
        VivoWeakSigSceneDetector vivoWeakSigSceneDetector = VivoWeakSigSceneDetector.getInstance(this.mContext);
        if (started && this.mFixStatus != 1) {
            this.mFixStatus = 1;
            if (vivoWeakSigSceneDetector != null) {
                vivoWeakSigSceneDetector.updateFixAvailable(true);
            }
        }
        if (VivoHighAccLocation.getInstance() != null) {
            VivoHighAccLocation.getInstance().onReportGpsLocation(location);
        }
        if (this.mVivoLocationForGarage == null) {
            this.mVivoLocationForGarage = VivoLocationForGarage.getInstance();
        }
        if (this.mVivoLocationForGarage != null) {
            this.mVivoLocationForGarage.onGNSSLocationChanged(location);
        }
        onReportGpsLocation(location);
        if (vivoWeakSigSceneDetector != null) {
            vivoWeakSigSceneDetector.onReportGpsLocation(location);
        }
        VivoLocMonitorServiceProxy vivoLocMonitorServiceProxy = VivoLocMonitorServiceProxy.getInstance(this.mContext);
        vivoLocMonitorServiceProxy.onReportGpsLocation(started, location);
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Removed duplicated region for block: B:152:0x04ab  */
    /* JADX WARN: Removed duplicated region for block: B:305:0x0376 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Type inference failed for: r39v17 */
    /* JADX WARN: Type inference failed for: r39v19 */
    /* JADX WARN: Type inference failed for: r39v21 */
    /* JADX WARN: Type inference failed for: r39v22 */
    /* JADX WARN: Type inference failed for: r39v23 */
    /* JADX WARN: Type inference failed for: r39v24 */
    /* JADX WARN: Type inference failed for: r39v25 */
    /* JADX WARN: Type inference failed for: r39v5, types: [com.android.server.location.gnss.VivoGnssLocationProviderImpl$SlowGNSSPosEnum] */
    /* JADX WARN: Type inference failed for: r39v7 */
    /* JADX WARN: Type inference failed for: r46v0, types: [com.android.server.location.gnss.VivoGnssLocationProviderImpl] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void onReportSvStatus(android.location.GnssStatus r47) {
        /*
            Method dump skipped, instructions count: 2444
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.location.gnss.VivoGnssLocationProviderImpl.onReportSvStatus(android.location.GnssStatus):void");
    }

    public void onNlpPassiveLocation(Location location) {
        if (this.mIZatAdapter != null && this.mDCStart && hasWhiteListApp) {
            this.mIZatAdapter.onNlpPassiveLocation(location.getTime(), location.getLongitude(), location.getLatitude());
        }
        VLog.loopLog(TAG, "onNlpPassiveLocation:" + location);
        if (this.mSlowGNSSPosEnabled) {
            synchronized (this.mLock) {
                if (!this.mSlowGNSSPosJSONObject.has(SlowGNSSPosEnum.LOC_IN.name())) {
                    putJsonArray(this.mSlowGNSSPosJSONObject, SlowGNSSPosEnum.LOC_IN.name(), putJsonObjectValue(new JSONObject(), String.valueOf(System.currentTimeMillis()), String.valueOf(SystemClock.elapsedRealtime())));
                }
            }
        }
        this.mVCodeManager.injectLocation();
    }

    public void onNetworkChange(boolean data) {
        if (this.mIZatAdapter != null && this.mDCStart && hasWhiteListApp) {
            this.mIZatAdapter.setNetwork(data);
        }
        VLog.i(TAG, "onNetworkChange,data:" + data, true);
    }

    public void reloadGpsProperties() {
        if (this.mReloadGpsPropertiesCallback != null) {
            this.mReloadGpsPropertiesCallback.reloadGpsProperties();
        }
    }

    class VivoGnssLocationProviderExtHandler extends Handler {
        public VivoGnssLocationProviderExtHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            VivoGnssLocationProviderImpl.VLog.d(VivoGnssLocationProviderImpl.TAG, "handleMessage " + msg.what);
            try {
                switch (msg.what) {
                    case 100:
                        VivoGnssLocationProviderImpl.this.mCurrentInterval = msg.arg1;
                        if (VivoGnssLocationProviderImpl.this.mCurrentInterval >= 0 && VivoGnssLocationProviderImpl.this.mCurrentInterval < 1000) {
                            VivoGnssLocationProviderImpl.this.mCurrentInterval = 1000;
                        }
                        VivoGnssLocationProviderImpl.this.mStrongContinueCount = 0;
                        VivoGnssLocationProviderImpl.this.mLastTopCn0 = 0;
                        VivoGnssLocationProviderImpl.this.mLastSvReportTime = 0L;
                        VivoGnssLocationProviderImpl.VLog.d(VivoGnssLocationProviderImpl.TAG, "currentInterval: " + VivoGnssLocationProviderImpl.this.mCurrentInterval + " mCurrentRestartStatus: " + VivoGnssLocationProviderImpl.this.mCurrentRestartStatus);
                        VivoGnssLocationProviderImpl.this.mHandler.removeMessages(101);
                        VivoGnssLocationProviderImpl.this.mHandler.removeMessages(104);
                        if (VivoGnssLocationProviderImpl.this.mCurrentInterval > 0 && VivoGnssLocationProviderImpl.this.mCurrentInterval <= 10000) {
                            if (!VivoGnssLocationProviderImpl.mGnssTestMode && VivoGnssLocationProviderImpl.this.mRestartCount < 5) {
                                VivoGnssLocationProviderImpl.this.mCurrentRestartStatus = 1;
                                VivoGnssLocationProviderImpl.this.mHandler.sendMessageDelayed(Message.obtain(VivoGnssLocationProviderImpl.this.mHandler, 101, 1, 0), VivoGnssLocationProviderImpl.this.mCurrentInterval * 12);
                            } else {
                                VivoGnssLocationProviderImpl.VLog.d(VivoGnssLocationProviderImpl.TAG, "in Gnss Test Mode , skip GPS restart ");
                            }
                        }
                        VivoGnssLocationProviderImpl.this.mStartNaviCount++;
                        VivoGnssLocationProviderImpl.this.mNaviStartTime = 0L;
                        VivoGnssLocationProviderImpl.this.mSvReportTime = 0;
                        VivoGnssLocationProviderImpl.this.mCn0StrongCount = 0;
                        VivoGnssLocationProviderImpl.this.mContinueState = false;
                        VivoGnssLocationProviderImpl.this.mContinueBegin = 0L;
                        VivoGnssLocationProviderImpl.mContinueLevel = new int[6];
                        VivoGnssLocationProviderImpl.this.mNaviStartTime = SystemClock.elapsedRealtime();
                        VivoGnssLocationProviderImpl.this.mMaxCn0PerTime = 0;
                        VivoGnssLocationProviderImpl.this.mMaxDriveCn0PerTime = 0;
                        return;
                    case 101:
                        VivoGnssLocationProviderImpl.this.mHandler.removeMessages(101);
                        if (VivoGnssLocationProviderImpl.this.mCurrentRestartStatus == 1 && VivoGnssLocationProviderImpl.this.mScreenState) {
                            int type = msg.arg1;
                            if (type == 0) {
                                VivoGnssLocationProviderImpl.this.mRestartType = "no_fix";
                                VivoGnssLocationProviderImpl.this.mDiagnoster.reportEvent(0, VivoGnssLocationProviderImpl.VLog.getStackTraceString(new Throwable()));
                                if (VivoGnssLocationProviderImpl.this.mSlowGNSSPosEnabled) {
                                    VivoGnssLocationProviderImpl.this.putJsonArray(VivoGnssLocationProviderImpl.this.mSlowGNSSPosJSONObject, SlowGNSSPosEnum.NO_FIX.name(), String.valueOf(System.currentTimeMillis()));
                                }
                            } else if (type == 1) {
                                VivoGnssLocationProviderImpl.this.mRestartType = "no_sv";
                                if (VivoGnssLocationProviderImpl.this.mSlowGNSSPosEnabled) {
                                    VivoGnssLocationProviderImpl.this.putJsonArray(VivoGnssLocationProviderImpl.this.mSlowGNSSPosJSONObject, SlowGNSSPosEnum.NO_SV.name(), String.valueOf(System.currentTimeMillis()));
                                }
                            }
                            VivoGnssLocationProviderImpl.this.lambda$initialize$0(false);
                            VivoGnssLocationProviderImpl.this.mVCodeManager.hasNoSvOrFix();
                            VivoGnssLocationProviderImpl.this.mHandler.sendEmptyMessageDelayed(104, 1000L);
                            return;
                        }
                        return;
                    case 102:
                        int topCn0 = ((Integer) msg.obj).intValue();
                        if (topCn0 > VivoGnssLocationProviderImpl.this.mMaxCn0) {
                            VivoGnssLocationProviderImpl.this.mMaxCn0 = topCn0;
                        }
                        if (topCn0 > VivoGnssLocationProviderImpl.this.mMaxCn0PerTime) {
                            VivoGnssLocationProviderImpl.this.mMaxCn0PerTime = topCn0;
                        }
                        if (VivoGnssLocationProviderImpl.this.mIsDrive && topCn0 > VivoGnssLocationProviderImpl.this.mMaxDriveCn0) {
                            VivoGnssLocationProviderImpl.this.mMaxDriveCn0 = topCn0;
                        }
                        if (VivoGnssLocationProviderImpl.this.mIsDrive && topCn0 > VivoGnssLocationProviderImpl.this.mMaxDriveCn0PerTime) {
                            VivoGnssLocationProviderImpl.this.mMaxDriveCn0PerTime = topCn0;
                        }
                        long now = SystemClock.elapsedRealtime();
                        if (topCn0 == 0 && VivoGnssLocationProviderImpl.this.mLastTopCn0 > 25 && now - VivoGnssLocationProviderImpl.this.mLastSvReportTime < VivoNetEvolve.RETRY_INTERVAL_UNIT) {
                            VivoGnssLocationProviderImpl.this.mCn0JumpToZero++;
                            VivoGnssLocationProviderImpl.VLog.i(VivoGnssLocationProviderImpl.TAG, "CN0 jump to 0.", true);
                        }
                        VivoGnssLocationProviderImpl.this.mLastTopCn0 = topCn0;
                        VivoGnssLocationProviderImpl.this.mLastSvReportTime = now;
                        VivoGnssLocationProviderImpl.this.mHandler.removeMessages(101);
                        try {
                            if (VivoGnssLocationProviderImpl.this.mCurrentInterval > 0 && VivoGnssLocationProviderImpl.this.mCurrentInterval <= 10000 && VivoGnssLocationProviderImpl.this.mCurrentRestartStatus == 1 && VivoGnssLocationProviderImpl.this.mRestartCount < 5 && !VivoGnssLocationProviderImpl.mGnssTestMode && SystemClock.elapsedRealtime() - VivoGnssLocationProviderImpl.this.mLastRestartTime > 180000) {
                                if (msg.arg1 >= 6 && ((Integer) msg.obj).intValue() >= 30) {
                                    VivoGnssLocationProviderImpl.this.mStrongContinueCount++;
                                    if (VivoGnssLocationProviderImpl.this.mStrongContinueCount > 8) {
                                        VivoGnssLocationProviderImpl.this.mStrongContinueCount = 8;
                                    }
                                } else {
                                    VivoGnssLocationProviderImpl.this.mStrongContinueCount--;
                                    if (VivoGnssLocationProviderImpl.this.mStrongContinueCount < 0) {
                                        VivoGnssLocationProviderImpl.this.mStrongContinueCount = 0;
                                    }
                                }
                                if (VivoGnssLocationProviderImpl.this.mLastFixTime < 0 || SystemClock.elapsedRealtime() - VivoGnssLocationProviderImpl.this.mLastFixTime < VivoGnssLocationProviderImpl.this.mCurrentInterval * 5 || VivoGnssLocationProviderImpl.this.mStrongContinueCount < 5 || SystemClock.elapsedRealtime() - VivoGnssLocationProviderImpl.this.mNaviStartTime <= VivoBackupCommonUtil.RETRY_BIND_INTERVAL) {
                                    VivoGnssLocationProviderImpl.this.mHandler.sendMessageDelayed(Message.obtain(VivoGnssLocationProviderImpl.this.mHandler, 101, 1, 0), VivoGnssLocationProviderImpl.this.mCurrentInterval * 12);
                                    return;
                                } else {
                                    VivoGnssLocationProviderImpl.this.mHandler.sendMessage(Message.obtain(VivoGnssLocationProviderImpl.this.mHandler, 101, 0, 0));
                                    VivoGnssLocationProviderImpl.VLog.i(VivoGnssLocationProviderImpl.TAG, "mStrongContinueCount>=5 and mNaviStartTime>5s and no fix mNaviStartTime:" + (SystemClock.elapsedRealtime() - VivoGnssLocationProviderImpl.this.mNaviStartTime) + " mStrongContinueCount:" + VivoGnssLocationProviderImpl.this.mStrongContinueCount);
                                    return;
                                }
                            }
                            if (VivoGnssLocationProviderImpl.mGnssTestMode) {
                                VivoGnssLocationProviderImpl.VLog.d(VivoGnssLocationProviderImpl.TAG, "MSG_SV_REPORT  In Test mode, skip");
                                return;
                            }
                            return;
                        } catch (Exception e) {
                            e.printStackTrace();
                            return;
                        }
                    case 103:
                        VivoGnssLocationProviderImpl.this.mHandler.removeMessages(101);
                        VivoGnssLocationProviderImpl.this.mHandler.removeMessages(104);
                        VivoGnssLocationProviderImpl.this.mCurrentInterval = -1;
                        VivoGnssLocationProviderImpl.this.mCurrentRestartStatus = 0;
                        VivoGnssLocationProviderImpl.this.mStrongContinueCount = 0;
                        VivoGnssLocationProviderImpl.this.mLastRestartTime = 0L;
                        VivoGnssLocationProviderImpl.this.mRestartCount = 0;
                        return;
                    case 104:
                        VivoGnssLocationProviderImpl.VLog.d(VivoGnssLocationProviderImpl.TAG, "restart navigation after 10 times interval ");
                        VivoGnssLocationProviderImpl.this.mCurrentRestartStatus = 2;
                        VivoGnssLocationProviderImpl.this.mLastRestartTime = SystemClock.elapsedRealtime();
                        VivoGnssLocationProviderImpl.this.mRestartCount++;
                        VivoGnssLocationProviderImpl.this.lambda$initialize$0(true);
                        String buf = "RestartType:" + VivoGnssLocationProviderImpl.this.mRestartType + ",count:" + VivoGnssLocationProviderImpl.this.mRestartCount;
                        VivoGnssLocationProviderImpl.VLog.i(VivoGnssLocationProviderImpl.TAG, "MSG_RESTART_NAVIGATION," + buf);
                        return;
                    case 105:
                        VivoGnssLocationProviderImpl.this.mHandler.removeMessages(101);
                        VivoGnssLocationProviderImpl.this.mCurrentInterval = -1;
                        VivoGnssLocationProviderImpl.this.mCurrentRestartStatus = 0;
                        VivoGnssLocationProviderImpl.this.mStrongContinueCount = 0;
                        long naviTime = SystemClock.elapsedRealtime() - VivoGnssLocationProviderImpl.this.mNaviStartTime;
                        if (naviTime > VivoGnssLocationProviderImpl.this.mNaviTimeLimit && VivoGnssLocationProviderImpl.this.mCn0StrengthRecord.length() < 500) {
                            String cn0Continue = VivoGnssLocationProviderImpl.mContinueLevel[0] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + VivoGnssLocationProviderImpl.mContinueLevel[1] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + VivoGnssLocationProviderImpl.mContinueLevel[3] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + VivoGnssLocationProviderImpl.mContinueLevel[4] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + VivoGnssLocationProviderImpl.mContinueLevel[5] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + VivoGnssLocationProviderImpl.this.mMaxCn0PerTime + VivoWmsFoldUiUtil.COMMA_SEPARATOR + VivoGnssLocationProviderImpl.this.mMaxDriveCn0PerTime + "|" + VivoGnssLocationProviderImpl.this.mSvCount + VivoWmsFoldUiUtil.COMMA_SEPARATOR + VivoGnssLocationProviderImpl.this.mCn0StrengthLevel + VivoWmsFoldUiUtil.COMMA_SEPARATOR + VivoGnssLocationProviderImpl.this.mNaviTimeLimit;
                            StringBuilder sb = new StringBuilder();
                            VivoGnssLocationProviderImpl vivoGnssLocationProviderImpl = VivoGnssLocationProviderImpl.this;
                            vivoGnssLocationProviderImpl.mCn0StrengthRecord = sb.append(vivoGnssLocationProviderImpl.mCn0StrengthRecord).append(cn0Continue).append(";").toString();
                            return;
                        }
                        return;
                    case 106:
                    default:
                        return;
                    case 107:
                        VivoGnssLocationProviderImpl.this.setAlarmManagerForMaxCn0();
                        return;
                    case 108:
                        VivoGnssLocationProviderImpl.this.mMaxCn0Record.add(Integer.valueOf(VivoGnssLocationProviderImpl.this.mMaxCn0));
                        VivoGnssLocationProviderImpl.this.mMaxDriveCn0Record.add(Integer.valueOf(VivoGnssLocationProviderImpl.this.mMaxDriveCn0));
                        VivoGnssLocationProviderImpl.this.mMaxCn0 = 0;
                        VivoGnssLocationProviderImpl.this.mMaxDriveCn0 = 0;
                        if (VivoGnssLocationProviderImpl.this.mMaxCn0Record.size() == 7) {
                            int tempMax = 0;
                            Iterator it = VivoGnssLocationProviderImpl.this.mMaxCn0Record.iterator();
                            while (it.hasNext()) {
                                Integer cn0 = (Integer) it.next();
                                if (cn0.intValue() > tempMax) {
                                    tempMax = cn0.intValue();
                                }
                            }
                            int tempDriveMax = 0;
                            Iterator it2 = VivoGnssLocationProviderImpl.this.mMaxDriveCn0Record.iterator();
                            while (it2.hasNext()) {
                                Integer cn02 = (Integer) it2.next();
                                if (cn02.intValue() > tempDriveMax) {
                                    tempDriveMax = cn02.intValue();
                                }
                            }
                            String cn0Record = VivoGnssLocationProviderImpl.this.mCn0StrengthRecord;
                            VivoGnssLocationProviderImpl.this.saveToDataFile(tempMax, tempDriveMax, VivoGnssLocationProviderImpl.this.mStartNaviCount, VivoGnssLocationProviderImpl.this.mCn0LostSuddenly, VivoGnssLocationProviderImpl.this.mCn0JumpToZero, cn0Record);
                            VivoGnssLocationProviderImpl.this.mMaxCn0Record = new ArrayList();
                            VivoGnssLocationProviderImpl.this.mMaxDriveCn0Record = new ArrayList();
                            VivoGnssLocationProviderImpl.this.mStartNaviCount = 0;
                            VivoGnssLocationProviderImpl.this.mCn0LostSuddenly = 0;
                            VivoGnssLocationProviderImpl.this.mCn0JumpToZero = 0;
                            VivoGnssLocationProviderImpl.this.mCn0StrengthRecord = "";
                            return;
                        }
                        return;
                    case 109:
                        VivoGnssLocationProviderImpl.VLog.d(VivoGnssLocationProviderImpl.TAG, "Lost suddenly");
                        VivoGnssLocationProviderImpl.this.mCn0LostSuddenly++;
                        return;
                    case 110:
                        VivoGnssLocationProviderImpl.this.mContinueState = true;
                        VivoGnssLocationProviderImpl.this.mContinueBegin = SystemClock.elapsedRealtime();
                        VivoGnssLocationProviderImpl.VLog.d(VivoGnssLocationProviderImpl.TAG, "Cn0 Strength CN0_CONTINUE_BEGIN");
                        return;
                    case 111:
                        VivoGnssLocationProviderImpl.this.mContinueState = false;
                        int continueLast = (int) (SystemClock.elapsedRealtime() - VivoGnssLocationProviderImpl.this.mContinueBegin);
                        if (continueLast > 0) {
                            if (continueLast > 100000) {
                                int[] iArr = VivoGnssLocationProviderImpl.mContinueLevel;
                                iArr[5] = iArr[5] + 1;
                            } else {
                                int[] iArr2 = VivoGnssLocationProviderImpl.mContinueLevel;
                                int i = continueLast / 20000;
                                iArr2[i] = iArr2[i] + 1;
                            }
                        }
                        VivoGnssLocationProviderImpl.VLog.d(VivoGnssLocationProviderImpl.TAG, "Cn0 Strength CN0_CONTINUE_END" + continueLast);
                        return;
                    case 112:
                        VivoGnssLocationProviderImpl.this.mDiagnoster.reportEvent(4, VivoGnssLocationProviderImpl.VLog.getStackTraceString(new Throwable()));
                        VivoGnssLocationProviderImpl.VLog.loopLog(VivoGnssLocationProviderImpl.TAG, "MSG_REPORT_REC_DIAGNOSTIC report Cloud Diagnostic finish");
                        return;
                }
            } catch (Exception e2) {
                VivoGnssLocationProviderImpl.VLog.e(VivoGnssLocationProviderImpl.TAG, VivoGnssLocationProviderImpl.VLog.getStackTraceString(e2));
            }
            VivoGnssLocationProviderImpl.VLog.e(VivoGnssLocationProviderImpl.TAG, VivoGnssLocationProviderImpl.VLog.getStackTraceString(e2));
        }
    }

    private Object getVCD(Context context) {
        return null;
    }

    private Object getVCF() {
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setAlarmManagerForMaxCn0() {
        Intent intent = new Intent(MAX_CN0_DATA_INTENT);
        if (this.mCn0ReportAlarmPI == null) {
            this.mCn0ReportAlarmPI = PendingIntent.getBroadcast(this.mContext, 0, intent, 201326592);
        }
        this.mAlarmManager.cancel(this.mCn0ReportAlarmPI);
        long triggerAtMillis = ALARM_TRIGGER_INTERVAL;
        this.mAlarmManager.setRepeating(2, triggerAtMillis, triggerAtMillis, this.mCn0ReportAlarmPI);
    }

    public void onLostLocation() {
        if (this.mIZatAdapter != null && this.mDCStart && hasWhiteListApp) {
            this.mIZatAdapter.lostLocation();
        }
        VLog.i(TAG, "onLostLocation", true);
    }

    private void onReportGpsLocation(Location location) {
        VLog.loopLog(TAG, "GPS:" + location);
        this.mLastFixTime = SystemClock.elapsedRealtime();
        if (!this.mIsDrive && ((int) location.getSpeed()) > 10) {
            this.mIsDrive = true;
        }
        if (this.mVivoDRManager != null && this.mVivoDRManager.isDRStarted()) {
            this.mVivoDRManager.updateLocationChanged(location);
        } else {
            this.mVivoCoreLocationManager.onReportGpsLocation(location);
        }
        if (VivoCn0WeakManager.isCn0WeakManagerOn() && this.mVivoCn0WeakManager != null) {
            this.mVivoCn0WeakManager.handleReportLocation((int) location.getSpeed());
        }
        if (this.mIZatAdapter != null && this.mDCStart && hasWhiteListApp) {
            this.mIZatAdapter.onReportLocation(location);
        }
        this.mMapsDataTransManager.onReportLocation(location);
    }

    public void reportDRLocation(Location location) {
        VLog.w(TAG, "DR:" + location, true);
        this.mLastFixTime = SystemClock.elapsedRealtime();
        this.mVivoCoreLocationManager.onReportGpsLocation(location);
    }

    private boolean isHasWhiteListApp(WorkSource source) {
        VLog.d(TAG, "IzatDC " + source.size());
        ArrayList<String> wPkgList = new ArrayList<>(VivoGpsStateMachine.getGnssWhiteList());
        int i = 0;
        while (true) {
            if (i >= source.size()) {
                return false;
            }
            String packageName = source.getName(i);
            if (packageName != null) {
                if (wPkgList.size() > 0) {
                    Iterator<String> it = wPkgList.iterator();
                    while (it.hasNext()) {
                        String pkgTemp = it.next();
                        if (pkgTemp != null && packageName.contains(pkgTemp)) {
                            VLog.d(TAG, "in wPkg list");
                            return true;
                        }
                    }
                }
                if (PACKAGE_FILTER_LIST != null) {
                    for (String pkg : PACKAGE_FILTER_LIST) {
                        if (pkg.equals(packageName)) {
                            VLog.d(TAG, packageName + " in  V_W_Inner_Config List");
                            return true;
                        }
                    }
                }
                VLog.d(TAG, "pkg " + packageName + " check Failed! Not in W_List");
            }
            i++;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void saveToDataFile(final int maxCn0, final int maxDriveCn0, final int startNaviCount, final int cn0LostSuddenly, final int cn0JumpToZero, final String cn0StrengthRecord) {
        new Thread(new Runnable() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl.6
            @Override // java.lang.Runnable
            public void run() {
                try {
                    String cn0Ab = startNaviCount + VivoWmsFoldUiUtil.COMMA_SEPARATOR + cn0LostSuddenly + VivoWmsFoldUiUtil.COMMA_SEPARATOR + cn0JumpToZero;
                    HashMap<String, String> params = new HashMap<>();
                    params.clear();
                    params.put("MC", String.valueOf(maxCn0));
                    params.put("MDCW", String.valueOf(maxDriveCn0));
                    params.put("CA", cn0Ab);
                    params.put("CR", cn0StrengthRecord);
                    VivoGnssLocationProviderImpl.VLog.i(VivoGnssLocationProviderImpl.TAG, "Cn0 data collect: " + params.toString());
                    HashMap<String, String> params1 = new HashMap<>(3);
                    params1.put("uuid", UUID.randomUUID().toString());
                    params1.put("MC", String.valueOf(maxCn0));
                    params1.put("MDCW", String.valueOf(maxDriveCn0));
                    params1.put("CA", cn0Ab);
                    params1.put("CR", cn0StrengthRecord);
                    EventTransfer.getInstance().singleEvent("F500", "F500|10010", System.currentTimeMillis(), 0L, params1);
                    VivoLocationDebugPanel.getInstance().reportVCode("F500|10010", params1);
                } catch (Exception e) {
                    VivoGnssLocationProviderImpl.VLog.e(VivoGnssLocationProviderImpl.TAG, VivoGnssLocationProviderImpl.VLog.getStackTraceString(e));
                }
            }
        }).start();
    }

    private void onRestartGpsData(String buf) {
        try {
            HashMap<String, String> params = new HashMap<>();
            params.clear();
            params.put("vivoRestartGps", buf);
            EventTransfer.getInstance().singleEvent("F500", "F500|10011", System.currentTimeMillis(), 0L, params);
            VivoLocationDebugPanel.getInstance().reportVCode("F500|10011", params);
        } catch (Exception e) {
            VLog.e(TAG, "Exception: " + e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void parseCn0StrengthConfig(ContentValuesList list) {
        this.mSvCount = Integer.parseInt(list.getValue("SvCount"));
        this.mCn0StrengthLevel = Integer.parseInt(list.getValue("Cn0StrengthLevel"));
        this.mNaviTimeLimit = Integer.parseInt(list.getValue("NaviTimeLimit"));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void parseClkParamsConfig(ContentValuesList list) throws NumberFormatException {
        String projects = list.getValue("project");
        boolean isClkBigdataSupported = Boolean.parseBoolean(list.getValue("support"));
        long clkAveSnr = Long.parseLong(list.getValue("clkAveSnrThreshold"));
        long clkDriftBias = Long.parseLong(list.getValue("clkDriftBias"));
        double clkTemperatureBias = Double.parseDouble(list.getValue("clkTemperatureBias"));
        long clkMaxTimeThreshold = Long.parseLong(list.getValue("clkMaxTimeThreshold"));
        if (this.mIZatAdapter != null) {
            VLog.d(TAG, "set clk params to adapter");
            this.mIZatAdapter.setProjectList(projects);
            this.mIZatAdapter.setClkBigdateSwitch(isClkBigdataSupported);
            this.mIZatAdapter.setAveSnr(clkAveSnr);
            this.mIZatAdapter.setDriftThreshold(clkDriftBias);
            this.mIZatAdapter.setTemperatureThreshold(clkTemperatureBias);
            this.mIZatAdapter.setTimeThreshold(clkMaxTimeThreshold);
        }
        StringBuilder sb = new StringBuilder();
        sb.append("projectList:" + projects).append(", isClkBigdataSupported:" + isClkBigdataSupported).append(", clkAveSnr:" + clkAveSnr).append(", clkDriftBias:" + clkDriftBias).append(", clkTemperatureBias:" + clkTemperatureBias).append(", clkMaxTimeThreshold:" + clkMaxTimeThreshold);
        VLog.d(TAG, sb.toString());
        VLog.d(TAG, "clk params parse end");
    }

    public void updateVCodeConfig(boolean vcodeenable) {
        VLog.d(TAG, "updateVCodeConfig, vcodeenable:" + vcodeenable);
        if (this.mIZatAdapter != null) {
            this.mIZatAdapter.setVcodeDebug(vcodeenable);
        }
    }

    public void setDebug(boolean debug) {
        this.mVivoCoreLocationManager.setDebug(debug);
    }

    private String messageIdAsString(int message) {
        switch (message) {
            case 100:
                return "MSG_START_NAVIGATION";
            case 101:
                return "MSG_NO_SV_OR_FIX";
            case 102:
                return "MSG_SV_REPORT";
            case 103:
                return "MSG_STOP_GPS_REQUEST";
            case 104:
                return "MSG_RESTART_NAVIGATION";
            case 105:
                return "MSG_STOP_NAVIGATION";
            default:
                return "<Unknown>";
        }
    }

    public void popOutSuggestion() {
        LayoutInflater inflater = LayoutInflater.from(this.mContext);
        View view = inflater.inflate(50528572, (ViewGroup) null);
        if (this.tipsDialog == null) {
            this.tipsDialog = new AlertDialog.Builder(this.mContext, 51314692).setCancelable(false).setTitle(51250206).setView(view).setPositiveButton(51250204, this.dialogListen).create();
            this.tipsDialog.getWindow().setType(VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE);
            this.tipsDialog.show();
        }
    }

    public JSONObject getSlowTTFFJSON() {
        return this.mSlowGNSSPosJSONObject;
    }

    public void initDiagnosterForUnitTestOnly() {
        if (this.mDiagnoster != null && this.mContext != null) {
            this.mDiagnoster.init(this.mContext);
        }
    }

    public void updateSlowTTFFConfig(boolean enabled, boolean cdsEnabled, boolean recEnabled) {
        this.mSlowGNSSPosEnabled = enabled;
        this.mSlowGNSSPosCdsEnabled = cdsEnabled;
        this.mSlowRecEnabled = recEnabled;
        VLog.d(TAG, "update slow ttff config " + enabled + ", " + cdsEnabled + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.mSlowRecEnabled);
        if (this.mVivoLocationNetworkMonitor == null && enabled) {
            this.mVivoLocationNetworkMonitor = VivoLocationNetworkMonitor.getInstance(this.mContext);
        }
        if (!enabled) {
            this.mVivoLocationNetworkMonitor = null;
            slowGNSSInit();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public JSONObject putJsonArray(JSONObject mJSONObject, String key, Object value) {
        synchronized (this.mLock) {
            if (mJSONObject == null) {
                try {
                    mJSONObject = new JSONObject();
                } catch (Throwable th) {
                    throw th;
                }
            }
            if (value == null || !this.mSlowGNSSPosEnabled) {
                return mJSONObject;
            }
            JSONArray mJSONArray = null;
            try {
                if (mJSONObject.has(key)) {
                    mJSONArray = mJSONObject.getJSONArray(key);
                }
                if (mJSONArray == null) {
                    mJSONArray = new JSONArray();
                }
                int length = mJSONArray.length();
                if (length <= 30) {
                    mJSONArray.put(value);
                    mJSONObject.put(key, mJSONArray);
                } else {
                    VLog.e(TAG, "json array is too large " + key + VivoWmsFoldUiUtil.COLON_SEPARATOR + length);
                }
            } catch (JSONException mE) {
                VLog.e(TAG, "put value to json failed because of ", mE);
            }
            return mJSONObject;
        }
    }

    private JSONObject putJsonObjectValue(JSONObject mJSONObject, String key, Object value) {
        synchronized (this.mLock) {
            if (mJSONObject == null) {
                try {
                    mJSONObject = new JSONObject();
                } catch (Throwable th) {
                    throw th;
                }
            }
            if (value == null || !this.mSlowGNSSPosEnabled) {
                return mJSONObject;
            }
            try {
                int length = mJSONObject.length();
                if (length <= 30) {
                    mJSONObject.put(key, value);
                } else {
                    VLog.e(TAG, "json object is too large " + key + VivoWmsFoldUiUtil.COLON_SEPARATOR + length);
                }
            } catch (JSONException mE) {
                VLog.e(TAG, "put value to json failed because of ", mE);
            }
            return mJSONObject;
        }
    }

    private void slowGNSSInit() {
        synchronized (this.mLock) {
            this.mSlowGNSSPosJSONObject = new JSONObject();
            this.mSlowGNSSSvHisAJSONObject = new JSONObject();
            this.mSlowGNSSSvHisBJSONObject = new JSONObject();
            this.mSlowGNSSLocHisJSONObject = new JSONObject();
            this.mSlowGNSSSvHisCJSONObject = new JSONObject();
            this.mSlowGNSSSvHisDJSONObject = new JSONObject();
            this.topSpeedList.clear();
            this.mRecList.clear();
        }
        this.mHasOverCnr = 0;
        this.mLastHasOverCnrTime = 0L;
        this.mHasRecOverCnr = 0;
        this.mTimeToFirstFix = 0L;
        this.mFixRequestTime = 0L;
        this.hasRecordSvT6 = false;
        this.hasRecoverSvT6 = false;
        this.hasRecordSvHisA = false;
        this.hasRecordSvHisB = false;
        this.hasRecordSvHisC = false;
        this.hasRecordSvHisD = false;
        this.hasRecordLocHis = false;
        this.hasReportCDS = false;
        this.mSlowFirstLocTime = 0L;
        this.mSlowLastLocTime = 0L;
        this.mCurrentCnt = 0;
        this.mAvgDriverSpeed = 0.0f;
        this.mMaxDriverSpeed = 0.0f;
        this.mAvgDriverTime = 0;
        this.mSlowRecLocTime = 0L;
        this.mSlowSvFixTime = Long.MAX_VALUE;
        this.hasTTFF = false;
    }

    private void reportSlowGNSS() {
        if (this.mVCodeManager != null && this.mSlowGNSSPosEnabled) {
            long time = System.currentTimeMillis();
            synchronized (this.mLock) {
                if (this.mSlowGNSSPosJSONObject != null && this.mSlowGNSSPosJSONObject.has(SlowGNSSPosEnum.REQUEST.name())) {
                    if (this.mSlowGNSSPosCdsEnabled && !this.hasReportCDS && this.mHasOverCnr >= 8 && this.mDiagnoster != null) {
                        this.mDiagnoster.reportEvent(4, VLog.getStackTraceString(new Throwable()));
                        VLog.d(TAG, "report slow ttff event");
                        this.hasReportCDS = true;
                    }
                } else {
                    VLog.e(TAG, "unexpected sv report when off");
                }
                if (!this.hasRecordSvHisA && this.mSlowGNSSSvHisAJSONObject.length() > 0) {
                    this.mSlowGNSSSvHisAJSONObject = compressSvHisJSONObject(this.mSlowGNSSSvHisAJSONObject);
                    putJsonArray(this.mSlowGNSSPosJSONObject, SlowGNSSPosEnum.SV_HIS_A.name(), this.mSlowGNSSSvHisAJSONObject);
                    this.hasRecordSvHisA = true;
                }
                if (!this.hasRecordSvHisB && this.mSlowGNSSSvHisBJSONObject.length() > 0) {
                    this.mSlowGNSSSvHisBJSONObject = compressSvHisJSONObject(this.mSlowGNSSSvHisBJSONObject);
                    putJsonArray(this.mSlowGNSSPosJSONObject, SlowGNSSPosEnum.SV_HIS_B.name(), this.mSlowGNSSSvHisBJSONObject);
                    this.hasRecordSvHisB = true;
                }
                if (!this.hasRecordLocHis && this.mSlowGNSSLocHisJSONObject.length() > 0) {
                    putJsonArray(this.mSlowGNSSPosJSONObject, SlowGNSSPosEnum.LOC_HIS.name(), this.mSlowGNSSLocHisJSONObject);
                    this.hasRecordLocHis = true;
                }
                for (int i = 0; i < this.topSpeedList.size() && i < 10; i++) {
                    putJsonArray(this.mSlowGNSSPosJSONObject, SlowGNSSPosEnum.SP_MAX.name(), String.valueOf(this.topSpeedList.get(i)));
                }
                if (this.mSlowRecEnabled) {
                    if (!this.hasRecordSvHisC && this.mSlowGNSSSvHisCJSONObject.length() > 0) {
                        this.mSlowGNSSSvHisCJSONObject = compressSvHisJSONObject(this.mSlowGNSSSvHisCJSONObject);
                        putJsonArray(this.mSlowGNSSPosJSONObject, SlowGNSSPosEnum.SV_HIS_C.name(), this.mSlowGNSSSvHisCJSONObject);
                        this.hasRecordSvHisC = true;
                    }
                    if (!this.hasRecordSvHisD && this.mSlowGNSSSvHisDJSONObject.length() > 0) {
                        this.mSlowGNSSSvHisDJSONObject = compressSvHisJSONObject(this.mSlowGNSSSvHisDJSONObject);
                        putJsonArray(this.mSlowGNSSPosJSONObject, SlowGNSSPosEnum.SV_HIS_D.name(), this.mSlowGNSSSvHisDJSONObject);
                        this.hasRecordSvHisD = true;
                    }
                    if (this.mSlowLastLocTime != 0 && this.mSlowRecLocTime == 0 && !this.hasTTFF) {
                        String avgVel = (this.mAvgDriverSpeed / this.mAvgDriverTime) + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.mMaxDriverSpeed;
                        putJsonArray(this.mSlowGNSSPosJSONObject, SlowGNSSPosEnum.REC_VEL.name(), putJsonObjectValue(new JSONObject(), String.valueOf(time), avgVel));
                        putJsonArray(this.mSlowGNSSPosJSONObject, SlowGNSSPosEnum.REC_TTFF.name(), putJsonObjectValue(new JSONObject(), String.valueOf(time), String.valueOf(this.mSlowLastLocTime / 1000)));
                        this.hasTTFF = true;
                    }
                    for (int i2 = 0; i2 < this.mRecList.size(); i2++) {
                        putJsonArray(this.mSlowGNSSPosJSONObject, SlowGNSSPosEnum.SV_6REC.name(), String.valueOf(this.mRecList.get(i2)));
                    }
                }
                String json = this.mSlowGNSSPosJSONObject.toString();
                int size = json == null ? 0 : json.getBytes().length;
                if (json != null && !json.isBlank()) {
                    this.mVCodeManager.recordTTFFHistory(json);
                }
                if (FtBuild.isOverSeas()) {
                    VivoCloudData vivoCloudData = VivoCloudData.getInstance(this.mContext);
                    ArrayList<String> data = new ArrayList<>();
                    putJsonObjectValue(this.mSlowGNSSPosJSONObject, "extype", EXTYPE_ID);
                    data.add(VivoCloudData.initOneData(EVENT_ID, this.mSlowGNSSPosJSONObject));
                    if (vivoCloudData != null) {
                        VLog.d(TAG, "Slow GNSS POS enter" + data.toString());
                        vivoCloudData.sendDataForSDA(MODULE_ID, data);
                    }
                }
                this.mSlowGNSSPosJSONObject = new JSONObject();
                VLog.d(TAG, "Slow GNSS POS, size = " + size + ", content =" + json);
            }
        }
    }

    private void getTop4(ArrayList<Float> list, float value) {
        int index;
        if (list == null) {
            list = new ArrayList<>();
        }
        if (value <= 0.0f || !this.mSlowGNSSPosEnabled) {
            return;
        }
        if (list.size() < 4) {
            list.add(Float.valueOf(value));
            return;
        }
        float min = ((Float) Collections.min(list)).floatValue();
        if (value > min && (index = list.indexOf(Float.valueOf(min))) >= 0 && index < 4) {
            list.set(index, Float.valueOf(value));
        }
    }

    private void updateEphAlm(int[] count, boolean hasEph, boolean hasAlm) {
        if (!this.mSlowGNSSPosEnabled || count == null || count.length != 3) {
            return;
        }
        count[0] = count[0] + 1;
        if (hasEph) {
            count[1] = count[1] + 1;
        }
        if (hasAlm) {
            count[2] = count[2] + 1;
        }
    }

    private void updateEphAlm(int[] count, int count_index, String[] result, int result_index) {
        if (!this.mSlowGNSSPosEnabled || count == null || count.length != 3 || result == null || result.length != 4 || result_index >= result.length || count_index >= count.length || count_index == 0) {
            return;
        }
        if (count[0] != 0) {
            result[result_index] = String.format(Locale.ROOT, "%.1f", Float.valueOf(count[count_index] / count[0]));
        } else {
            result[result_index] = "-1";
        }
    }

    private void updateEphAlm(int[] count, String[] result_eph, String[] result_alm, int result_index) {
        if (!this.mSlowGNSSPosEnabled) {
            return;
        }
        updateEphAlm(count, 1, result_eph, result_index);
        updateEphAlm(count, 2, result_alm, result_index);
    }

    private boolean checkSameSvData(String key, String value, JSONObject mJSONObject) {
        if (!this.mSlowGNSSPosEnabled) {
            return false;
        }
        synchronized (this.mLock) {
            if (mJSONObject != null && key != null && value != null) {
                try {
                    if (mJSONObject.has(key)) {
                        if (value.equals(mJSONObject.getString(key))) {
                            return true;
                        }
                    }
                } catch (Exception e) {
                    VLog.e(TAG, "check sv data failed", e);
                }
            }
            return false;
        }
    }

    private JSONObject compressSvHisJSONObject(JSONObject json) {
        synchronized (this.mLock) {
            if (json != null) {
                if (json.length() != 0 && this.mSlowGNSSPosEnabled) {
                    try {
                        JSONObject mJSONObject = new JSONObject(json.toString());
                        String minKey = (String) Collections.min(mJSONObject.keySet(), new Comparator() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl$$ExternalSyntheticLambda1
                            @Override // java.util.Comparator
                            public final int compare(Object obj, Object obj2) {
                                return Long.compare(Long.parseLong((String) obj), Long.parseLong((String) obj2));
                            }
                        });
                        for (String key : mJSONObject.keySet()) {
                            if (key != null && !key.equals(minKey)) {
                                JSONObject tmpJson = mJSONObject.getJSONObject(key);
                                if (tmpJson != null) {
                                    Iterator<String> mKeysIterator = tmpJson.keys();
                                    while (mKeysIterator.hasNext()) {
                                        String subKey = mKeysIterator.next();
                                        if (checkSameSvData(subKey, tmpJson.getString(subKey), mJSONObject.getJSONObject(minKey))) {
                                            mKeysIterator.remove();
                                        }
                                    }
                                }
                            }
                        }
                        VLog.d(TAG, "compress by the min key " + minKey);
                        return mJSONObject;
                    } catch (Exception e) {
                        VLog.e(TAG, "compress json failed ", e);
                        return json;
                    }
                }
            }
            return json;
        }
    }

    private JSONObject getSvStatus(ArrayList<Float> BDS_TOP4, ArrayList<Float> BDS_L5_TOP4, ArrayList<Float> GPS_TOP4, ArrayList<Float> GPS_L5_TOP4, ArrayList<Float> GLO_TOP4, ArrayList<Float> GAL_TOP4, int[] fusedScore, String[] eph, String[] alm) throws JSONException {
        if (!this.mSlowGNSSPosEnabled) {
            return null;
        }
        try {
            JSONObject tmpJson = new JSONObject();
            if (BDS_TOP4 != null && BDS_TOP4.size() > 0) {
                String bdsStr = (String) BDS_TOP4.stream().filter(new Predicate() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl$$ExternalSyntheticLambda10
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return Objects.nonNull((Float) obj);
                    }
                }).map(new Function() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl$$ExternalSyntheticLambda12
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return String.format("%.1f", (Float) obj);
                    }
                }).collect(Collectors.joining(VivoWmsFoldUiUtil.COMMA_SEPARATOR));
                tmpJson.put(SlowGNSSPosEnum.BDS.name(), bdsStr);
            }
            if (BDS_L5_TOP4 != null && BDS_L5_TOP4.size() > 0) {
                String bdsL5Str = (String) BDS_L5_TOP4.stream().filter(new Predicate() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl$$ExternalSyntheticLambda10
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return Objects.nonNull((Float) obj);
                    }
                }).map(new Function() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl$$ExternalSyntheticLambda13
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return String.format("%.1f", (Float) obj);
                    }
                }).collect(Collectors.joining(VivoWmsFoldUiUtil.COMMA_SEPARATOR));
                tmpJson.put(SlowGNSSPosEnum.BDS_L5.name(), bdsL5Str);
            }
            if (GPS_TOP4 != null && GPS_TOP4.size() > 0) {
                String gpsStr = (String) GPS_TOP4.stream().filter(new Predicate() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl$$ExternalSyntheticLambda10
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return Objects.nonNull((Float) obj);
                    }
                }).map(new Function() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl$$ExternalSyntheticLambda14
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return String.format("%.1f", (Float) obj);
                    }
                }).collect(Collectors.joining(VivoWmsFoldUiUtil.COMMA_SEPARATOR));
                tmpJson.put(SlowGNSSPosEnum.GPS.name(), gpsStr);
            }
            if (GPS_L5_TOP4 != null && GPS_L5_TOP4.size() > 0) {
                String gpsL5Str = (String) GPS_L5_TOP4.stream().filter(new Predicate() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl$$ExternalSyntheticLambda10
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return Objects.nonNull((Float) obj);
                    }
                }).map(new Function() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl$$ExternalSyntheticLambda15
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return String.format("%.1f", (Float) obj);
                    }
                }).collect(Collectors.joining(VivoWmsFoldUiUtil.COMMA_SEPARATOR));
                tmpJson.put(SlowGNSSPosEnum.GPS.name(), gpsL5Str);
            }
            if (GLO_TOP4 != null && GLO_TOP4.size() > 0) {
                String gloStr = (String) GLO_TOP4.stream().filter(new Predicate() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl$$ExternalSyntheticLambda10
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return Objects.nonNull((Float) obj);
                    }
                }).map(new Function() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl$$ExternalSyntheticLambda16
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return String.format("%.1f", (Float) obj);
                    }
                }).collect(Collectors.joining(VivoWmsFoldUiUtil.COMMA_SEPARATOR));
                tmpJson.put(SlowGNSSPosEnum.GLO.name(), gloStr);
            }
            if (GAL_TOP4 != null && GAL_TOP4.size() > 0) {
                String galStr = (String) GAL_TOP4.stream().filter(new Predicate() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl$$ExternalSyntheticLambda10
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return Objects.nonNull((Float) obj);
                    }
                }).map(new Function() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl$$ExternalSyntheticLambda11
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return String.format("%.1f", (Float) obj);
                    }
                }).collect(Collectors.joining(VivoWmsFoldUiUtil.COMMA_SEPARATOR));
                tmpJson.put(SlowGNSSPosEnum.GAL.name(), galStr);
            }
            int netRssi = 0;
            if (fusedScore != null && fusedScore.length == 2) {
                if (fusedScore[0] != 0) {
                    tmpJson.put(SlowGNSSPosEnum.GPS_SCO.name(), String.valueOf(fusedScore[0]));
                }
                if (fusedScore[1] != 0) {
                    tmpJson.put(SlowGNSSPosEnum.NET_SCO.name(), String.valueOf(fusedScore[1]));
                }
            }
            String netType = this.mVivoLocationNetworkMonitor != null ? this.mVivoLocationNetworkMonitor.getCurrentNetwork() : null;
            if (netType != null) {
                tmpJson.put(SlowGNSSPosEnum.NET_TP.name(), netType);
            }
            if (this.mVivoLocationNetworkMonitor != null) {
                netRssi = this.mVivoLocationNetworkMonitor.getCurrentRssi();
            }
            if (netRssi != 0) {
                tmpJson.put(SlowGNSSPosEnum.RSSI.name(), String.valueOf(netRssi));
            }
            if (eph != null && eph.length == 4) {
                String ephStr = Arrays.toString(eph).replaceAll("\\[|\\]", "");
                tmpJson.put(SlowGNSSPosEnum.EPH.name(), ephStr);
            }
            if (alm != null && alm.length == 4) {
                String almStr = Arrays.toString(alm).replaceAll("\\[|\\]", "");
                tmpJson.put(SlowGNSSPosEnum.ALM.name(), almStr);
            }
            return tmpJson;
        } catch (Exception mE) {
            VLog.e(TAG, " create new sv json failed ", mE);
            return null;
        }
    }

    public void setMeasStatus(int status) {
        if (this.mVivoLocationFeatureConfig.getPowerStats()) {
            synchronized (this.mPowerLock) {
                try {
                    if (status == 1) {
                        this.mMeasReqNum = true;
                        if (this.mGpsReqNum <= 0) {
                            this.mStartPower = true;
                            updateInterval();
                            this.mIsInterval = true;
                            requestPower();
                        }
                    } else if (status == 2) {
                        this.mMeasReqNum = false;
                        this.mPreNetTime = SystemClock.elapsedRealtime();
                        if (this.mGpsReqNum <= 0) {
                            this.mStopPower = true;
                            updateInterval();
                            this.mIsInterval = false;
                            requestPower();
                        }
                    }
                } finally {
                }
            }
        }
    }

    public void updateInterval() {
        this.mIsPreInterval = this.mIsInterval;
    }

    public void reprotExceptionCode(long excepTime, double energy, long excepStart) {
        HashMap<String, String> params = new HashMap<>(5);
        params.put("excepStart", String.valueOf(excepStart));
        params.put("excepTime", String.valueOf(excepTime));
        params.put("excepEnergy", String.valueOf(energy));
        EventTransfer.getInstance().singleEvent("F500", "F500|10039", System.currentTimeMillis(), 0L, params);
        VLog.d(TAG, "getProviderRequest reprotExceptionCode:" + excepTime + "***" + excepStart);
    }

    public void reprotPowerStats(double energy, long time) {
        VLog.d(TAG, "getProviderRequest reprotPowerStats:" + energy + "***" + time + "***" + this.mStartPower + "***" + this.mStopPower + "***" + this.mIsPreInterval + "***" + this.mIsInterval);
        if (this.mStopPower) {
            this.mStopEnergy = energy / 1000.0d;
            this.mStopTime = time / 1000000000;
            this.mExcepStartTime = System.currentTimeMillis() / 1000;
            this.mStopPower = false;
            this.mIsCode = true;
        }
        if (this.mStartPower) {
            this.mStartEnergy = energy / 1000.0d;
            this.mStartTime = time / 1000000000;
            if (this.mStopEnergy != 0.0d && this.mStartEnergy > this.mStopEnergy && Math.abs(this.mStartTime - this.mStopTime) > 5 && this.mIsPreInterval != this.mIsInterval) {
                final long excepTime = Math.abs(this.mStartTime - this.mStopTime);
                final double excepEnergy = Math.abs(this.mStartEnergy - this.mStopEnergy);
                if (this.mIsCode) {
                    this.mHandler.post(new Runnable() { // from class: com.android.server.location.gnss.VivoGnssLocationProviderImpl.8
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoGnssLocationProviderImpl.this.reprotExceptionCode(excepTime, excepEnergy, VivoGnssLocationProviderImpl.this.mExcepStartTime);
                            if (Math.abs(VivoGnssLocationProviderImpl.this.mStartEnergy - VivoGnssLocationProviderImpl.this.mStopEnergy) > 200.0d) {
                                VivoGnssLocationProviderImpl.this.mDiagnoster.reportEvent(5, VivoGnssLocationProviderImpl.VLog.getStackTraceString(new Throwable()));
                            }
                        }
                    });
                    this.mIsCode = false;
                }
            }
            this.mStartPower = false;
        }
        VLog.d(TAG, "getProviderRequest reprotPowerStats mStartTime:" + this.mStartTime + ",mStopTime:" + this.mStopTime + ",mStartEnergy" + this.mStartEnergy + ",mStopEnergy" + this.mStopEnergy);
    }

    public void getProviderRequest(ProviderRequest request, String provider) {
        if (this.mVivoLocationFeatureConfig == null || !this.mVivoLocationFeatureConfig.getPowerStats()) {
            return;
        }
        if (request != null && request.isActive()) {
            if ("network".equals(provider)) {
                if (this.mPreNetTime != 0 && Math.abs(SystemClock.elapsedRealtime() - this.mPreNetTime) / 1000 > 3600 && this.mGpsReqNum == 0) {
                    this.mStartPower = true;
                    updateInterval();
                    this.mIsInterval = true;
                    requestPower();
                    this.mPreNetTime = 0L;
                    return;
                }
                return;
            }
            if ("gps".equals(provider)) {
                synchronized (this.mPowerLock) {
                    this.mGpsReqNum++;
                    if (this.mGpsReqNum <= 1 && !this.mMeasReqNum) {
                        this.mStartPower = true;
                        updateInterval();
                        this.mIsInterval = true;
                        requestPower();
                    }
                }
                return;
            }
            return;
        }
        if (request != null && request.getWorkSource().size() == 0) {
            synchronized (this.mPowerLock) {
                if ("gps".equals(provider)) {
                    this.mPreNetTime = SystemClock.elapsedRealtime();
                    this.mStopPower = true;
                    requestPower();
                    this.mGpsReqNum = 0;
                }
                updateInterval();
                this.mIsInterval = false;
            }
        }
    }

    public void requestPower() {
        if (this.mRequestPowerCallback != null) {
            this.mRequestPowerCallback.requestPower();
        }
    }

    public boolean onExtraCommand(int uid) {
        if (mAidingMode) {
            return true;
        }
        String pkgList = this.mVivoLocationFeatureConfig.getAidingListPkg();
        if (pkgList != null && pkgList.length() > 0) {
            this.mAidingApps = pkgList.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        }
        String[] curPkgs = this.mContext.getPackageManager().getPackagesForUid(uid);
        if (curPkgs == null) {
            return false;
        }
        for (String curPkg : curPkgs) {
            if (isAidingPkg(curPkg)) {
                return true;
            }
        }
        return false;
    }

    public boolean isAidingPkg(String pkg) {
        for (String st : this.mAidingApps) {
            if (st.equals(pkg)) {
                return true;
            }
        }
        return false;
    }

    public boolean isL1Sv(float carrierFreq) {
        return ((double) carrierFreq) >= 1.559E9d && ((double) carrierFreq) <= 1.61E9d;
    }

    public boolean isL5Sv(float carrierFreq) {
        return ((double) carrierFreq) >= 1.164E9d && ((double) carrierFreq) <= 1.189E9d;
    }

    public String getDebugString() {
        StringBuffer sbuf = new StringBuffer();
        sbuf.append("mGpsEnabled:").append(mGpsEnabled).append("\n");
        sbuf.append("mIsNavigating:").append(this.mIsNavigating).append("\n");
        sbuf.append("mCurrentInterval:").append(this.mCurrentInterval).append("\n");
        sbuf.append("mCurrentRestartStatus:").append(this.mCurrentRestartStatus).append("\n");
        sbuf.append("Last RestartType:").append(this.mRestartType).append("\n");
        sbuf.append("mRestartCount:").append(this.mRestartCount).append("\n");
        sbuf.append("mGnssTestMode:").append(mGnssTestMode).append("\n");
        sbuf.append("mStrongContinueCount:").append(this.mStrongContinueCount).append("\n");
        sbuf.append("mJamming:").append(mJamming).append("\n");
        sbuf.append("mPgaGainL1:").append(mPgaGainL1).append("\n");
        sbuf.append("mPgaGainL5:").append(mPgaGainL5).append("\n");
        sbuf.append("mAidingMode:").append(mAidingMode).append("\n");
        return sbuf.toString();
    }
}
