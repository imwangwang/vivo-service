package com.android.server.location.vcode;

import android.location.Geocoder;
import android.location.GnssStatus;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.location.LocationResult;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.telephony.CellInfo;
import com.android.internal.os.BackgroundThread;
import com.android.server.display.color.displayenhance.DataReportNova;
import com.android.server.location.VivoLocConf;
import com.android.server.location.VivoLocationDiagnosticManager;
import com.android.server.location.gnss.VivoGnssLocationProviderImpl;
import com.android.server.location.vcode.SystemInfoHelper;
import com.android.server.wm.VivoMultiWindowConfig;
import com.vivo.common.VivoCloudData;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.app.configuration.ContentValuesList;

/* loaded from: classes.dex */
public class TaskGpsSession extends TaskBase {
    private static final long DISTANCE_THRESHOLD = 1000;
    private static final String EVENT_ID = "F500|10024";
    private static final String EVENT_ID_EXT = "F500|10027";
    public static final String EXTYPE = "1002";
    public static final int FAIL_REASON_PGA = 3;
    public static final int FAIL_REASON_SIG = 1;
    public static final int FAIL_REASON_XTRA = 2;
    public static final String INDOOR = "10001";
    public static final String OUTDOOR = "10000";
    private static final String TAG = "TaskGpsSession";
    public LocationManager mLocationManager;
    private GpsSession mSession;
    private static final String mPlatform = SystemProperties.get(ISystemPropKey.PRODUCT_SOLUTION, "unkown");
    private static final String mPlatformName = SystemProperties.get(ISystemPropKey.PRODUCT_PLATFORM, "unkown");
    private static final ArrayList<String> whitelistPlatform = new ArrayList<>(Arrays.asList("SM8750", "SM8635", "SM8650", "SM8550", "SM7675", "SM7550", "SM6450", "SM4450"));
    private static volatile TaskGpsSession sInstance = null;
    private volatile boolean mContinueRunnable = false;
    private Runnable mRunnable = new Runnable() { // from class: com.android.server.location.vcode.TaskGpsSession.1
        @Override // java.lang.Runnable
        public void run() {
            TaskBase.VLog.d(TaskGpsSession.TAG, "Runnable loop");
            TaskGpsSession.this.mLocationManager.removeUpdates(TaskGpsSession.this.mPgaLocationListener);
            if (TaskGpsSession.this.mHandler != null && TaskGpsSession.this.mContinueRunnable) {
                TaskGpsSession.this.mLocationManager.requestLocationUpdates("network", 0L, 0.0f, TaskGpsSession.this.mPgaLocationListener);
                TaskGpsSession.this.mHandler.postDelayed(TaskGpsSession.this.mRunnable, 60000L);
            }
        }
    };
    private final Object mLocationLock = new Object();
    public LocationListener mLocationListener = new AnonymousClass2();
    private List<Location> mPgaNetLocation = new ArrayList();
    public LocationListener mPgaLocationListener = new LocationListener() { // from class: com.android.server.location.vcode.TaskGpsSession.3
        @Override // android.location.LocationListener
        public void onLocationChanged(Location location) {
            if (location != null) {
                if (TaskGpsSession.this.checkCellLocation(location.getExtras())) {
                    TaskBase.VLog.d(TaskGpsSession.TAG, "mPgaLocation from cl");
                } else {
                    synchronized (TaskGpsSession.this.mLocationLock) {
                        TaskGpsSession.this.mPgaNetLocation.add(location);
                    }
                }
            }
            TaskGpsSession.this.mLocationManager.removeUpdates(this);
        }
    };
    public boolean mMapPointerEnable = false;
    public boolean mDoRgc = false;
    public boolean mPoniterDiagnose = false;
    public int mTopSvtriggerTime = 3000;
    private final Object mSessionLock = new Object();
    private final Object mOriLock = new Object();
    private final Object mMagLock = new Object();
    private HashMap<String, String> mSessionHistory = new HashMap<>();
    private String mExtPackageName = VivoMultiWindowConfig.KEY_DEFAULT;
    private int mExtType = 1;
    private float mExtRange = 0.0f;
    private int mCause = 0;
    private boolean ori_flag = false;
    private boolean mSvUpdate = false;
    private int mCountForRgc = 0;

    /* renamed from: com.android.server.location.vcode.TaskGpsSession$2, reason: invalid class name */
    class AnonymousClass2 implements LocationListener {
        AnonymousClass2() {
        }

        @Override // android.location.LocationListener
        public void onLocationChanged(final Location location) {
            if (location != null) {
                BackgroundThread.getHandler().post(new Runnable() { // from class: com.android.server.location.vcode.TaskGpsSession.2.1
                    @Override // java.lang.Runnable
                    public void run() {
                        new Geocoder(TaskGpsSession.this.mContext).getFromLocation(location.getLatitude(), location.getLongitude(), 1, new Geocoder.GeocodeListener() { // from class: com.android.server.location.vcode.TaskGpsSession.2.1.1
                            /* JADX WARN: Removed duplicated region for block: B:17:0x009b A[Catch: all -> 0x00a7, TryCatch #0 {, blocks: (B:5:0x000d, B:7:0x0013, B:9:0x001f, B:11:0x0029, B:13:0x002f, B:15:0x0043, B:16:0x0072, B:18:0x00a5, B:17:0x009b), top: B:23:0x000d }] */
                            @Override // android.location.Geocoder.GeocodeListener
                            /*
                                Code decompiled incorrectly, please refer to instructions dump.
                                To view partially-correct code enable 'Show inconsistent code' option in preferences
                            */
                            public void onGeocode(java.util.List<android.location.Address> r7) {
                                /*
                                    r6 = this;
                                    com.android.server.location.vcode.TaskGpsSession$2$1 r0 = com.android.server.location.vcode.TaskGpsSession.AnonymousClass2.AnonymousClass1.this
                                    com.android.server.location.vcode.TaskGpsSession$2 r0 = com.android.server.location.vcode.TaskGpsSession.AnonymousClass2.this
                                    com.android.server.location.vcode.TaskGpsSession r0 = com.android.server.location.vcode.TaskGpsSession.this
                                    java.lang.Object r0 = com.android.server.location.vcode.TaskGpsSession.m2668$$Nest$fgetmSessionLock(r0)
                                    monitor-enter(r0)
                                    if (r7 == 0) goto L9b
                                    boolean r1 = r7.isEmpty()     // Catch: java.lang.Throwable -> La7
                                    if (r1 != 0) goto L9b
                                    com.android.server.location.vcode.TaskGpsSession$2$1 r1 = com.android.server.location.vcode.TaskGpsSession.AnonymousClass2.AnonymousClass1.this     // Catch: java.lang.Throwable -> La7
                                    com.android.server.location.vcode.TaskGpsSession$2 r1 = com.android.server.location.vcode.TaskGpsSession.AnonymousClass2.this     // Catch: java.lang.Throwable -> La7
                                    com.android.server.location.vcode.TaskGpsSession r1 = com.android.server.location.vcode.TaskGpsSession.this     // Catch: java.lang.Throwable -> La7
                                    com.android.server.location.vcode.TaskGpsSession$GpsSession r1 = com.android.server.location.vcode.TaskGpsSession.m2667$$Nest$fgetmSession(r1)     // Catch: java.lang.Throwable -> La7
                                    if (r1 == 0) goto L9b
                                    com.android.server.location.vcode.TaskRGC r1 = com.android.server.location.vcode.TaskRGC.getInstance()     // Catch: java.lang.Throwable -> La7
                                    java.lang.String r1 = r1.getScene()     // Catch: java.lang.Throwable -> La7
                                    if (r1 == 0) goto L72
                                    boolean r2 = r1.isEmpty()     // Catch: java.lang.Throwable -> La7
                                    if (r2 != 0) goto L72
                                    com.android.server.location.vcode.TaskGpsSession$2$1 r2 = com.android.server.location.vcode.TaskGpsSession.AnonymousClass2.AnonymousClass1.this     // Catch: java.lang.Throwable -> La7
                                    com.android.server.location.vcode.TaskGpsSession$2 r2 = com.android.server.location.vcode.TaskGpsSession.AnonymousClass2.this     // Catch: java.lang.Throwable -> La7
                                    com.android.server.location.vcode.TaskGpsSession r2 = com.android.server.location.vcode.TaskGpsSession.this     // Catch: java.lang.Throwable -> La7
                                    com.android.server.location.vcode.TaskGpsSession$GpsSession r2 = com.android.server.location.vcode.TaskGpsSession.m2667$$Nest$fgetmSession(r2)     // Catch: java.lang.Throwable -> La7
                                    java.lang.String r2 = r2.mSceneRGC     // Catch: java.lang.Throwable -> La7
                                    java.lang.String r3 = "-"
                                    boolean r2 = r2.contains(r3)     // Catch: java.lang.Throwable -> La7
                                    if (r2 != 0) goto L72
                                    com.android.server.location.vcode.TaskGpsSession$2$1 r2 = com.android.server.location.vcode.TaskGpsSession.AnonymousClass2.AnonymousClass1.this     // Catch: java.lang.Throwable -> La7
                                    com.android.server.location.vcode.TaskGpsSession$2 r2 = com.android.server.location.vcode.TaskGpsSession.AnonymousClass2.this     // Catch: java.lang.Throwable -> La7
                                    com.android.server.location.vcode.TaskGpsSession r2 = com.android.server.location.vcode.TaskGpsSession.this     // Catch: java.lang.Throwable -> La7
                                    com.android.server.location.vcode.TaskGpsSession$GpsSession r2 = com.android.server.location.vcode.TaskGpsSession.m2667$$Nest$fgetmSession(r2)     // Catch: java.lang.Throwable -> La7
                                    java.lang.StringBuilder r3 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> La7
                                    r3.<init>()     // Catch: java.lang.Throwable -> La7
                                    com.android.server.location.vcode.TaskGpsSession$2$1 r4 = com.android.server.location.vcode.TaskGpsSession.AnonymousClass2.AnonymousClass1.this     // Catch: java.lang.Throwable -> La7
                                    com.android.server.location.vcode.TaskGpsSession$2 r4 = com.android.server.location.vcode.TaskGpsSession.AnonymousClass2.this     // Catch: java.lang.Throwable -> La7
                                    com.android.server.location.vcode.TaskGpsSession r4 = com.android.server.location.vcode.TaskGpsSession.this     // Catch: java.lang.Throwable -> La7
                                    com.android.server.location.vcode.TaskGpsSession$GpsSession r4 = com.android.server.location.vcode.TaskGpsSession.m2667$$Nest$fgetmSession(r4)     // Catch: java.lang.Throwable -> La7
                                    java.lang.String r4 = r4.mSceneRGC     // Catch: java.lang.Throwable -> La7
                                    java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> La7
                                    java.lang.String r4 = "-"
                                    java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> La7
                                    java.lang.StringBuilder r3 = r3.append(r1)     // Catch: java.lang.Throwable -> La7
                                    java.lang.String r3 = r3.toString()     // Catch: java.lang.Throwable -> La7
                                    r2.mSceneRGC = r3     // Catch: java.lang.Throwable -> La7
                                L72:
                                    com.android.server.location.VivoLocationLogger r2 = com.android.server.location.vcode.TaskBase.VLog     // Catch: java.lang.Throwable -> La7
                                    java.lang.String r3 = "TaskGpsSession"
                                    java.lang.StringBuilder r4 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> La7
                                    r4.<init>()     // Catch: java.lang.Throwable -> La7
                                    java.lang.String r5 = "mSceneRGC:"
                                    java.lang.StringBuilder r4 = r4.append(r5)     // Catch: java.lang.Throwable -> La7
                                    com.android.server.location.vcode.TaskGpsSession$2$1 r5 = com.android.server.location.vcode.TaskGpsSession.AnonymousClass2.AnonymousClass1.this     // Catch: java.lang.Throwable -> La7
                                    com.android.server.location.vcode.TaskGpsSession$2 r5 = com.android.server.location.vcode.TaskGpsSession.AnonymousClass2.this     // Catch: java.lang.Throwable -> La7
                                    com.android.server.location.vcode.TaskGpsSession r5 = com.android.server.location.vcode.TaskGpsSession.this     // Catch: java.lang.Throwable -> La7
                                    com.android.server.location.vcode.TaskGpsSession$GpsSession r5 = com.android.server.location.vcode.TaskGpsSession.m2667$$Nest$fgetmSession(r5)     // Catch: java.lang.Throwable -> La7
                                    java.lang.String r5 = r5.mSceneRGC     // Catch: java.lang.Throwable -> La7
                                    java.lang.StringBuilder r4 = r4.append(r5)     // Catch: java.lang.Throwable -> La7
                                    java.lang.String r4 = r4.toString()     // Catch: java.lang.Throwable -> La7
                                    r2.d(r3, r4)     // Catch: java.lang.Throwable -> La7
                                    goto La5
                                L9b:
                                    com.android.server.location.VivoLocationLogger r1 = com.android.server.location.vcode.TaskBase.VLog     // Catch: java.lang.Throwable -> La7
                                    java.lang.String r2 = "TaskGpsSession"
                                    java.lang.String r3 = "onGeocode: addresses null"
                                    r1.d(r2, r3)     // Catch: java.lang.Throwable -> La7
                                La5:
                                    monitor-exit(r0)     // Catch: java.lang.Throwable -> La7
                                    return
                                La7:
                                    r1 = move-exception
                                    monitor-exit(r0)     // Catch: java.lang.Throwable -> La7
                                    throw r1
                                */
                                throw new UnsupportedOperationException("Method not decompiled: com.android.server.location.vcode.TaskGpsSession.AnonymousClass2.AnonymousClass1.C00021.onGeocode(java.util.List):void");
                            }
                        });
                    }
                });
            }
            TaskGpsSession.this.mLocationManager.removeUpdates(this);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean checkCellLocation(Bundle mBundle) {
        if (mBundle == null || "cl".equals(mBundle.getString("netType")) || "3".equals(mBundle.getString("reType"))) {
            return true;
        }
        if ("vivo_nlp".equals(mBundle.getString(QoSConstants.BUNDLE_KEY_COMPILE_SOURCE))) {
            if ("2".equals(mBundle.getString("type")) || "3".equals(mBundle.getString("type")) || !"new".equals(mBundle.getString("fuse_type"))) {
                return true;
            }
            return false;
        }
        return false;
    }

    class SV {
        public int meanCn0;
        public int svCnt;
        public int top6Cn0;

        public SV(int top, int mean, int cnt) {
            this.top6Cn0 = top;
            this.meanCn0 = mean;
            this.svCnt = cnt;
        }
    }

    class GpsSession {
        public static final int ASSIST_FLAG__REF_LOCATION = 1;
        public static final int ASSIST_FLAG__REF_TIME = 4;
        public static final int ASSIST_FLAG__REF_XTRA = 2;
        public static final int EXCEPTION_TYPE_STATIC_DRIFT = 1;
        public static final int STATUS_DEFAULT = 0;
        public static final int STATUS_MAP = 1;
        public static final int STATUS_MAP_NAV = 2;
        public String mAllPga;
        public int mSceneWifiCount;
        public long mStartTime;
        private String mTTFFHisJson;
        public String mWorkSource;
        public boolean sensor_flag;
        public String mSessionId = "";
        public long mDuration = 0;
        public long mTTFF = 0;
        public int mAssistDataFlag = 0;
        public int mPgaGainJammRate = -1;
        public int mPgaGainMin = -1;
        public int mPgaGainMax = -1;
        public int mPgaGainMean = -1;
        public int mPgaGainDeviation = -1;
        public float mCn0Top6Min = -1.0f;
        public float mCn0Top6Max = -1.0f;
        public float mCn0Top6Mean = -1.0f;
        public float mCn0Top6Deviation = -1.0f;
        public float mCn0MeanMin = -1.0f;
        public float mCn0MeanMax = -1.0f;
        public float mCn0MeanMean = -1.0f;
        public float mCn0MeanDeviation = -1.0f;
        public float mCn0CountMean = -1.0f;
        public String mSceneRGC = TaskGpsSession.INDOOR;
        public int mSceneCellCount = -1;
        public int mStatus = 0;
        public float mStatusSpeed = -1.0f;
        public boolean mStatusInCharge = false;
        public int mTenLocationIndex = 0;
        public Location[] mLastTenLocations = new Location[10];
        private long mLastSensorDataPrintTimeMs = 0;
        private final long MIN_SENSOR_DATA_PRINT_INTERVAL_MS = 1000;
        private String mBootType = "";
        private long m1SvTime = 0;
        private String m1SvCn0s = "";
        private long m1TopSvTime = 0;
        private String m1SvTopCn0s = "";
        private long m4SvTime = 0;
        private String m4SvCn0s = "";
        private long m4TopSvTime = 0;
        private String m4SvTopCn0s = "";
        private long mInjectLocationTime = 0;
        private long mUpdateXtraTime = 0;
        private long mUpdateRefTime = 0;
        public ArrayList<SV> mSvRecords = new ArrayList<>();
        public ArrayList<Integer> mPgaGainListL1 = new ArrayList<>();
        public ArrayList<Integer> mPgaGainListL5 = new ArrayList<>();
        public ArrayList<Float> mSpeedList = new ArrayList<>();
        public ArrayList<Float> mCurSpeedList = new ArrayList<>();
        public ArrayList<Float> mGpsOriList = new ArrayList<>();
        public ArrayList<Float> mSensorYawList = new ArrayList<>();
        public ArrayList<Float> mSensorPitchList = new ArrayList<>();
        public ArrayList<Float> mSensorRollList = new ArrayList<>();
        public ArrayList<Float> mSensorMagxList = new ArrayList<>();
        public ArrayList<Float> mSensorMagyList = new ArrayList<>();
        public ArrayList<Float> mSensorMagzList = new ArrayList<>();
        public ArrayList<Integer> mGpsScoreList = new ArrayList<>();
        public ArrayList<Float> mRateOfCn0AndOthers = new ArrayList<>();
        public ArrayList<Float> mBearList = new ArrayList<>();
        public Location lastLocation = null;
        public float[] mLast3RateOfCn0AndOthers = new float[3];
        public int[] mLast3GpsScore = new int[3];
        public int mGpsReportCount = 0;
        public int tempGpsScore = 0;
        public float tempRateOfCn0AndOthers = 0.0f;
        public float temp2pointsAngle = 0.0f;
        public float tempBearing = 0.0f;
        public float tempSpeed = 0.0f;
        public float mMeanStepRate = 0.0f;
        public float mMaxStepRate = 0.0f;
        public float mCurrentStepRate = 0.0f;
        public int mFirstStepCnt = 0;
        public int mCurretStepCnt = 0;
        public long mFirstStepTime = 0;
        public long mCurrentStepTime = 0;
        public Map<Long, Long> mPgaMap = new LinkedHashMap();
        public Map<Long, Long> mJammingMap = new LinkedHashMap();
        public Map<Long, Location> mLocationMap = new LinkedHashMap();
        public Map<Long, Integer> mCarrierFrequencies = new HashMap();
        public Map<Long, Integer> mUsedSv = new LinkedHashMap();
        public ArrayList<Long> mPgaDataList = new ArrayList<>();
        public ArrayList<Long> mJammedSignalsMaskList = new ArrayList<>();
        public long mPgaCnt = 0;
        public int mIsPga = 0;
        public int mIsL5OnlyValid = 0;
        public float mMaxSpeed = Float.MIN_VALUE;
        public float mMaxDistance = Float.MIN_VALUE;
        public SystemInfoHelper.CellListener mCellListener = new SystemInfoHelper.CellListener() { // from class: com.android.server.location.vcode.TaskGpsSession.GpsSession.1
            @Override // com.android.server.location.vcode.SystemInfoHelper.CellListener
            public void onCellInfoUpdated(List<CellInfo> cellInfo) {
                if (cellInfo == null) {
                    GpsSession.this.mSceneCellCount = 0;
                } else {
                    GpsSession.this.mSceneCellCount = cellInfo.size();
                }
            }
        };
        public SystemInfoHelper.StepListener mStepListener = new SystemInfoHelper.StepListener() { // from class: com.android.server.location.vcode.TaskGpsSession.GpsSession.2
            @Override // com.android.server.location.vcode.SystemInfoHelper.StepListener
            public void onStepChanged(int curStep) {
                if (GpsSession.this.mFirstStepTime == 0) {
                    GpsSession.this.mFirstStepCnt = curStep;
                    GpsSession.this.mFirstStepTime = System.currentTimeMillis();
                    GpsSession.this.mCurretStepCnt = curStep;
                    GpsSession.this.mCurrentStepTime = GpsSession.this.mFirstStepTime;
                    return;
                }
                long now = System.currentTimeMillis();
                if (now == GpsSession.this.mFirstStepTime || now == GpsSession.this.mCurrentStepTime) {
                    return;
                }
                int i = curStep - GpsSession.this.mCurretStepCnt;
                GpsSession.this.mMeanStepRate = (curStep - GpsSession.this.mFirstStepCnt) / (now - GpsSession.this.mFirstStepTime);
                GpsSession.this.mCurrentStepRate = (curStep - GpsSession.this.mCurretStepCnt) / (now - GpsSession.this.mCurrentStepTime);
                if (GpsSession.this.mCurrentStepRate > GpsSession.this.mMaxStepRate) {
                    GpsSession.this.mMaxStepRate = GpsSession.this.mCurrentStepRate;
                }
                GpsSession.this.mCurretStepCnt = curStep;
                GpsSession.this.mCurrentStepTime = now;
            }
        };
        public float mOrientationX = -1.0f;
        public float mOrientationY = -1.0f;
        public float mOrientationZ = -1.0f;
        public SystemInfoHelper.OrientationListener mOrientationListener = new SystemInfoHelper.OrientationListener() { // from class: com.android.server.location.vcode.TaskGpsSession.GpsSession.3
            @Override // com.android.server.location.vcode.SystemInfoHelper.OrientationListener
            public void onOrientationChanged(float x, float y, float z) {
                float bear;
                float speed;
                float ponitsBear;
                int score;
                float rate;
                if (GpsSession.this.mOrientationX == -1.0f && GpsSession.this.mOrientationY == -1.0f && GpsSession.this.mOrientationZ == -1.0f) {
                    GpsSession.this.mOrientationX = x;
                    GpsSession.this.mOrientationY = y;
                    GpsSession.this.mOrientationZ = z;
                    long now = SystemClock.elapsedRealtime();
                    if (GpsSession.this.mLastSensorDataPrintTimeMs == 0 || now - GpsSession.this.mLastSensorDataPrintTimeMs > 1000) {
                        StringBuffer sb = new StringBuffer("sensor realtime,yaw,").append(x).append(",pitch,").append(y).append(",roll,").append(z);
                        TaskBase.VLog.d(TaskGpsSession.TAG, sb.toString(), true);
                        GpsSession.this.mLastSensorDataPrintTimeMs = now;
                    }
                }
                if (TaskGpsSession.this.mMapPointerEnable && Math.abs(System.currentTimeMillis() - GpsSession.this.mStartTime) < 180000) {
                    synchronized (TaskGpsSession.this.mOriLock) {
                        GpsSession.this.mSensorYawList.add(Float.valueOf(x));
                        GpsSession.this.mSensorPitchList.add(Float.valueOf(y));
                        GpsSession.this.mSensorRollList.add(Float.valueOf(z));
                        if (TaskGpsSession.this.ori_flag) {
                            bear = GpsSession.this.tempBearing;
                            speed = GpsSession.this.tempSpeed;
                            ponitsBear = GpsSession.this.temp2pointsAngle;
                            TaskGpsSession.this.ori_flag = false;
                        } else {
                            bear = -2.0f;
                            speed = -1.0f;
                            ponitsBear = -2.0f;
                        }
                        if (TaskGpsSession.this.mSvUpdate) {
                            score = GpsSession.this.tempGpsScore;
                            rate = GpsSession.this.tempRateOfCn0AndOthers;
                            TaskGpsSession.this.mSvUpdate = false;
                        } else {
                            score = -1;
                            rate = -1.0f;
                        }
                        GpsSession.this.mGpsOriList.add(Float.valueOf(bear));
                        GpsSession.this.mCurSpeedList.add(Float.valueOf(speed));
                        GpsSession.this.mBearList.add(Float.valueOf(ponitsBear));
                        GpsSession.this.mGpsScoreList.add(Integer.valueOf(score));
                        GpsSession.this.mRateOfCn0AndOthers.add(Float.valueOf(rate));
                        TaskBase.VLog.d(TaskGpsSession.TAG, "sensor yaw:" + x + ",pitch:" + y + ",roll:" + z + ",bearing:" + bear + ",speed:" + speed + ",pointsBear:" + ponitsBear + ",score:" + score + ",rate:" + rate);
                    }
                }
            }
        };
        public SystemInfoHelper.MagneticListener mMagneticListener = new SystemInfoHelper.MagneticListener() { // from class: com.android.server.location.vcode.TaskGpsSession.GpsSession.4
            @Override // com.android.server.location.vcode.SystemInfoHelper.MagneticListener
            public void onMagneticChanged(float x, float y, float z) {
                if (Math.abs(System.currentTimeMillis() - GpsSession.this.mStartTime) < 180000) {
                    synchronized (TaskGpsSession.this.mMagLock) {
                        GpsSession.this.mSensorMagxList.add(Float.valueOf(x));
                        GpsSession.this.mSensorMagyList.add(Float.valueOf(y));
                        GpsSession.this.mSensorMagzList.add(Float.valueOf(z));
                        TaskBase.VLog.d(TaskGpsSession.TAG, "sensor magx:" + x + ",magy:" + y + ",magz:" + z);
                    }
                }
            }
        };
        public int mStartBatLevel = -1;
        public int mStopBatLevel = -1;
        public int mBatterryStatus = -1;
        public int mBatterryPlugged = -1;
        public SystemInfoHelper.BatteryListener mBatteryListener = new SystemInfoHelper.BatteryListener() { // from class: com.android.server.location.vcode.TaskGpsSession.GpsSession.5
            @Override // com.android.server.location.vcode.SystemInfoHelper.BatteryListener
            public void onBatteryStatusChanged(int level, int scale, int status, int plugged, int temp) {
                if (scale == 0) {
                    return;
                }
                GpsSession.this.mBatterryStatus = status;
                GpsSession.this.mBatterryPlugged = plugged;
                if (GpsSession.this.mStartBatLevel == -1) {
                    GpsSession.this.mStartBatLevel = (level * 100) / scale;
                }
                GpsSession.this.mStopBatLevel = (level * 100) / scale;
            }
        };
        public int mIsNoSvOrFix = 0;

        public GpsSession() {
            this.mWorkSource = "";
            this.mStartTime = 0L;
            this.mSceneWifiCount = -1;
            this.sensor_flag = false;
            this.mStartTime = System.currentTimeMillis();
            this.mWorkSource = TaskAppRequest.getInstance().getWorkSource("gps");
            this.mSceneWifiCount = SystemInfoHelper.getInstance().getCurrentWifiCnt();
            SystemInfoHelper.getInstance().addListener(this.mCellListener);
            SystemInfoHelper.getInstance().addListener(this.mStepListener);
            if (TaskGpsSession.this.mMapPointerEnable && (this.mWorkSource.contains("com.autonavi.minimap") || this.mWorkSource.contains("com.baidu.BaiduMap") || this.mWorkSource.contains("com.tencent.map"))) {
                this.sensor_flag = true;
                SystemInfoHelper.getInstance().addListener(this.mOrientationListener);
                SystemInfoHelper.getInstance().addListener(this.mMagneticListener);
            }
            SystemInfoHelper.getInstance().addListener(this.mBatteryListener);
        }

        public void stopNavigating() {
            this.mDuration = System.currentTimeMillis() - this.mStartTime;
            this.mIsNoSvOrFix = 0;
            SystemInfoHelper.getInstance().removeListener(this.mCellListener);
            SystemInfoHelper.getInstance().removeListener(this.mStepListener);
            SystemInfoHelper.getInstance().removeListener(this.mBatteryListener);
            if (this.sensor_flag) {
                TaskBase.VLog.d(TaskGpsSession.TAG, "sensor:" + this.sensor_flag);
                SystemInfoHelper.getInstance().removeListener(this.mOrientationListener);
                SystemInfoHelper.getInstance().removeListener(this.mMagneticListener);
                this.sensor_flag = false;
            }
            calDistance();
            getPgaData();
            isL5OnlyValid();
            if (this.mDuration >= VivoBackupCommonUtil.RETRY_BIND_INTERVAL && this.mTTFF == 0 && this.m4TopSvTime != 0 && System.currentTimeMillis() - this.m4TopSvTime >= TaskGpsSession.this.mTopSvtriggerTime) {
                VivoLocationDiagnosticManager.getInstance().Log("loc failed after 4Sv cn0s over 28");
                VivoLocationDiagnosticManager.getInstance().reportEvent(1, TaskBase.VLog.getStackTraceString(new Throwable()));
            }
        }

        public void calDistance() {
            synchronized (TaskGpsSession.this.mLocationLock) {
                TaskBase.VLog.d(TaskGpsSession.TAG, "mPgaNetLocation size:" + TaskGpsSession.this.mPgaNetLocation.size());
                if (TaskGpsSession.this.mPgaNetLocation.size() >= 2 && this.mMaxSpeed == Float.MIN_VALUE) {
                    for (int i = 0; i < TaskGpsSession.this.mPgaNetLocation.size(); i++) {
                        this.mMaxDistance = Math.max(this.mMaxDistance, ((Location) TaskGpsSession.this.mPgaNetLocation.get(i)).distanceTo((Location) TaskGpsSession.this.mPgaNetLocation.get(0)));
                    }
                } else if (this.mMaxSpeed != Float.MIN_VALUE) {
                    this.mMaxDistance = 1000.0f;
                }
                TaskGpsSession.this.mPgaNetLocation = new ArrayList();
            }
        }

        /* JADX WARN: Removed duplicated region for block: B:104:0x0192 A[ADDED_TO_REGION, REMOVE, SYNTHETIC] */
        /* JADX WARN: Removed duplicated region for block: B:63:0x0169  */
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public void getPgaData() {
            /*
                Method dump skipped, instructions count: 555
                To view this dump change 'Code comments level' option to 'DEBUG'
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.location.vcode.TaskGpsSession.GpsSession.getPgaData():void");
        }

        public void isL5OnlyValid() {
            int validCount = 0;
            long curTime = 0;
            boolean isLast = true;
            long j = 15;
            if (TaskGpsSession.whitelistPlatform.contains(TaskGpsSession.mPlatformName)) {
                Iterator<Map.Entry<Long, Long>> it = this.mJammingMap.entrySet().iterator();
                while (true) {
                    if (!it.hasNext()) {
                        break;
                    }
                    Map.Entry<Long, Long> entry = it.next();
                    long pgaTime = entry.getKey().longValue();
                    long pgaData = entry.getValue().longValue();
                    if (pgaData != 0 && isLast) {
                        curTime = pgaTime;
                        isLast = false;
                    }
                    if (pgaData != 0 && Math.abs(pgaTime - curTime) <= j) {
                        if (this.mLocationMap.containsKey(Long.valueOf(pgaTime)) && this.mCarrierFrequencies.containsKey(Long.valueOf(pgaTime)) && this.mCarrierFrequencies.get(Long.valueOf(pgaTime)) == this.mUsedSv.get(Long.valueOf(pgaTime))) {
                            validCount++;
                        } else {
                            validCount = 0;
                            isLast = true;
                        }
                        if (validCount >= 10) {
                            TaskBase.VLog.d(TaskGpsSession.TAG, "validCount:" + validCount);
                            break;
                        }
                    }
                    j = 15;
                }
            } else {
                Iterator<Map.Entry<Long, Long>> it2 = this.mPgaMap.entrySet().iterator();
                while (true) {
                    if (!it2.hasNext()) {
                        break;
                    }
                    Map.Entry<Long, Long> entry2 = it2.next();
                    long pgaTime2 = entry2.getKey().longValue();
                    long pgaData2 = entry2.getValue().longValue();
                    if (("QCOM".equals(TaskGpsSession.mPlatform) && pgaData2 <= -12) || ("MTK".equals(TaskGpsSession.mPlatform) && pgaData2 <= 6 && isLast)) {
                        curTime = pgaTime2;
                        isLast = false;
                    }
                    if (!"QCOM".equals(TaskGpsSession.mPlatform) || pgaData2 > -12) {
                        if ("MTK".equals(TaskGpsSession.mPlatform) && pgaData2 <= 6) {
                            if (Math.abs(pgaTime2 - curTime) > 15) {
                                continue;
                            }
                        }
                    }
                    if (this.mLocationMap.containsKey(Long.valueOf(pgaTime2)) && this.mCarrierFrequencies.containsKey(Long.valueOf(pgaTime2)) && this.mCarrierFrequencies.get(Long.valueOf(pgaTime2)) == this.mUsedSv.get(Long.valueOf(pgaTime2))) {
                        validCount++;
                    } else {
                        validCount = 0;
                        isLast = true;
                    }
                    if (validCount >= 10) {
                        TaskBase.VLog.d(TaskGpsSession.TAG, "validCount:" + validCount);
                        break;
                    }
                }
            }
            if (validCount >= 10) {
                this.mIsL5OnlyValid = 1;
            } else {
                this.mIsL5OnlyValid = 0;
            }
            TaskBase.VLog.d(TaskGpsSession.TAG, "isL5OnlyValid:" + this.mIsL5OnlyValid);
        }

        public void updateSvScore(int svCount, float[] mCn0s, float[] mSvElevations, float[] mSvAzimuths) {
            int mCn0Score;
            int mAziScore;
            List<Integer> mTopCn0List = new ArrayList<>();
            List<Integer> mTopAziList = new ArrayList<>();
            this.mGpsReportCount++;
            int countOfEleScore = 0;
            for (int countOfEleScore2 = 0; countOfEleScore2 < svCount; countOfEleScore2++) {
                if (mSvElevations[countOfEleScore2] >= 30.0d) {
                    if (mCn0s[countOfEleScore2] > 0.0f) {
                        mTopCn0List.add(Integer.valueOf((int) mCn0s[countOfEleScore2]));
                    }
                    if (mCn0s[countOfEleScore2] > 10.0f) {
                        mTopAziList.add(Integer.valueOf((int) mSvAzimuths[countOfEleScore2]));
                        if (mSvElevations[countOfEleScore2] > 40.0d) {
                            countOfEleScore++;
                        }
                    }
                }
            }
            try {
                Comparator comparator = new Comparator<Integer>() { // from class: com.android.server.location.vcode.TaskGpsSession.GpsSession.6
                    @Override // java.util.Comparator
                    public int compare(Integer o1, Integer o2) {
                        return o2.compareTo(o1);
                    }
                };
                mTopCn0List.sort(comparator);
                mTopAziList.sort(comparator);
            } catch (Exception e) {
                TaskBase.VLog.e(TaskGpsSession.TAG, "sort failed", e);
            }
            int mCn0Score2 = 0;
            if (mTopCn0List.size() >= 8) {
                for (int i = 2; i < 8; i++) {
                    mCn0Score2 += mTopCn0List.get(i).intValue();
                }
            }
            int mAziScore2 = 0;
            if (mTopAziList.size() >= 2) {
                for (int i2 = 0; i2 < mTopAziList.size(); i2++) {
                    if (i2 < mTopAziList.size() - 1) {
                        int tempDiffAzi = mTopAziList.get(i2).intValue() - mTopAziList.get(i2 + 1).intValue();
                        if (tempDiffAzi > mAziScore2) {
                            mAziScore2 = tempDiffAzi;
                        }
                    } else {
                        int tempDiffAzi2 = (360 - mTopAziList.get(0).intValue()) + mTopAziList.get(i2).intValue();
                        if (tempDiffAzi2 > mAziScore2) {
                            mAziScore2 = tempDiffAzi2;
                        }
                    }
                }
            }
            TaskBase.VLog.d(TaskGpsSession.TAG, "calculateOriginalScore Cn0Score: " + mCn0Score2 + " EleScore: " + countOfEleScore + " AziScore: " + mAziScore2);
            int countOfEleScore3 = countOfEleScore <= 10 ? countOfEleScore : 10;
            int mCn0Score3 = mCn0Score2 / 6;
            if (mCn0Score3 >= 15) {
                int mCn0Score4 = (mCn0Score3 * 4) - 60;
                mCn0Score = mCn0Score4 <= 60 ? mCn0Score4 : 60;
            } else {
                mCn0Score = 0;
            }
            if (mAziScore2 <= 0 || mAziScore2 > 120) {
                mAziScore = 0;
            } else if (mAziScore2 > 40) {
                mAziScore = (int) (((mAziScore2 - 40) * (-0.375d)) + 30.0d);
            } else {
                mAziScore = 30;
            }
            TaskBase.VLog.d(TaskGpsSession.TAG, "calculateGpsScore Cn0Score: " + mCn0Score + " EleScore: " + countOfEleScore3 + " AziScore: " + mAziScore);
            if (mCn0Score > 0) {
                this.tempRateOfCn0AndOthers = calculateAverageRate(((countOfEleScore3 + mAziScore) * 1.0f) / mCn0Score);
            } else {
                this.tempRateOfCn0AndOthers = 0.0f;
            }
            this.tempGpsScore = calculateAverageGpsScore(mCn0Score + countOfEleScore3 + mAziScore);
        }

        public int calculateAverageGpsScore(int gpsScore) {
            if (this.mGpsReportCount == 1) {
                this.mLast3GpsScore[0] = gpsScore;
                return gpsScore;
            }
            if (this.mGpsReportCount == 2) {
                this.mLast3GpsScore[1] = gpsScore;
                return (this.mLast3GpsScore[0] + this.mLast3GpsScore[1]) / 2;
            }
            if (this.mGpsReportCount == 3) {
                this.mLast3GpsScore[2] = gpsScore;
                return ((this.mLast3GpsScore[0] + this.mLast3GpsScore[1]) + this.mLast3GpsScore[2]) / 3;
            }
            if (this.mGpsReportCount > 3) {
                this.mLast3GpsScore[0] = this.mLast3GpsScore[1];
                this.mLast3GpsScore[1] = this.mLast3GpsScore[2];
                this.mLast3GpsScore[2] = gpsScore;
                return ((this.mLast3GpsScore[0] + this.mLast3GpsScore[1]) + this.mLast3GpsScore[2]) / 3;
            }
            return gpsScore;
        }

        public float calculateAverageRate(float rate) {
            if (this.mGpsReportCount == 1) {
                this.mLast3RateOfCn0AndOthers[0] = rate;
                return rate;
            }
            if (this.mGpsReportCount == 2) {
                this.mLast3RateOfCn0AndOthers[1] = rate;
                return (this.mLast3RateOfCn0AndOthers[0] + this.mLast3RateOfCn0AndOthers[1]) / 2.0f;
            }
            if (this.mGpsReportCount == 3) {
                this.mLast3RateOfCn0AndOthers[2] = rate;
                return ((this.mLast3RateOfCn0AndOthers[0] + this.mLast3RateOfCn0AndOthers[1]) + this.mLast3RateOfCn0AndOthers[2]) / 3.0f;
            }
            if (this.mGpsReportCount > 3) {
                this.mLast3RateOfCn0AndOthers[0] = this.mLast3RateOfCn0AndOthers[1];
                this.mLast3RateOfCn0AndOthers[1] = this.mLast3RateOfCn0AndOthers[2];
                this.mLast3RateOfCn0AndOthers[2] = rate;
                return ((this.mLast3RateOfCn0AndOthers[0] + this.mLast3RateOfCn0AndOthers[1]) + this.mLast3RateOfCn0AndOthers[2]) / 3.0f;
            }
            return rate;
        }

        public void onSvStatusChanged(int top, int mean, int cnt) {
            this.mSvRecords.add(TaskGpsSession.this.new SV(top, mean, cnt));
            if (top == 0) {
                TaskGpsSession.this.setFailReason(1);
            } else if (top > 20 && TaskGpsSession.this.mCause == 1) {
                TaskGpsSession.this.mCause = 0;
            }
            if (top > 0 && cnt >= 4 && this.mSceneRGC.contains(TaskGpsSession.INDOOR)) {
                if (this.mSceneRGC.contains("-")) {
                    String[] mScene = this.mSceneRGC.split("-");
                    this.mSceneRGC = "10000-" + mScene[1];
                } else {
                    this.mSceneRGC = TaskGpsSession.OUTDOOR;
                }
                TaskBase.VLog.d(TaskGpsSession.TAG, "outdoor set mSceneRGC:10000");
            }
        }

        public void updatePgaGain(int pgaGainL1, int pgaGainL5) {
            if (pgaGainL1 != Integer.MIN_VALUE) {
                this.mPgaGainListL1.add(new Integer(pgaGainL1));
            }
            if (pgaGainL5 != Integer.MIN_VALUE) {
                this.mPgaGainListL5.add(new Integer(pgaGainL5));
            }
            if (pgaGainL1 == -12 || pgaGainL5 == -12) {
                TaskGpsSession.this.mCause = 3;
            }
            this.mPgaMap.put(Long.valueOf(System.currentTimeMillis() / 1000), new Long(pgaGainL1));
        }

        public void updateJammedSignalsMask(long jammedSignalsMask) {
            this.mJammingMap.put(Long.valueOf(System.currentTimeMillis() / 1000), new Long(jammedSignalsMask));
        }

        public void hasNoSvOrFix() {
            this.mIsNoSvOrFix++;
        }

        public void onReportLocation(Location location) {
            if (location != null) {
                Location[] locationArr = this.mLastTenLocations;
                int i = this.mTenLocationIndex;
                this.mTenLocationIndex = i + 1;
                locationArr[i] = location;
                if (this.mTenLocationIndex > 9) {
                    this.mTenLocationIndex = 0;
                }
                checkStaticDrift();
            }
        }

        public void checkStaticDrift() {
            for (int i = 0; i < 9; i++) {
                Location loc = this.mLastTenLocations[i];
                if (loc != null && loc.getSpeed() > 0.0f) {
                    return;
                }
            }
            if (this.mCurrentStepRate > 0.0f) {
                return;
            }
            float maxDistance = 0.0f;
            for (int i2 = 0; i2 < 9; i2++) {
                Location loc1 = this.mLastTenLocations[i2];
                for (int j = 0; j < 9; j++) {
                    Location loc2 = this.mLastTenLocations[j];
                    if (loc1 != null && loc2 != null && i2 != j) {
                        float distance = loc1.distanceTo(loc2);
                        if (distance > maxDistance) {
                            maxDistance = distance;
                        }
                    }
                }
            }
            if (maxDistance < 10.0f) {
                return;
            }
            TaskBase.VLog.d(TaskGpsSession.TAG, "detect static drift.");
            TaskGpsSession.this.mExtPackageName = this.mWorkSource;
            TaskGpsSession.this.mExtType = 1;
            TaskGpsSession.this.mExtRange = maxDistance;
            TaskGpsSession.this.reportGpsException();
        }

        public String getTime() {
            return String.valueOf(this.mStartTime);
        }

        public String getCn0Statistic() {
            if (this.mSvRecords.size() == 0) {
                return "none";
            }
            int[] top6Records = new int[this.mSvRecords.size()];
            int[] meanRecords = new int[this.mSvRecords.size()];
            int totalCnt = 0;
            int i = 0;
            Iterator<SV> it = this.mSvRecords.iterator();
            while (it.hasNext()) {
                SV sv = it.next();
                top6Records[i] = sv.top6Cn0;
                meanRecords[i] = sv.meanCn0;
                totalCnt += sv.svCnt;
                i++;
            }
            String top6Str = Utils.getStatistic(top6Records);
            String meanStr = Utils.getStatistic(meanRecords);
            return "" + (totalCnt / this.mSvRecords.size()) + "*" + top6Str + "*" + meanStr;
        }

        public String getPgaGainDesc() {
            return "L1:" + Utils.getStatisticInt(this.mPgaGainListL1) + "L5:" + Utils.getStatisticInt(this.mPgaGainListL5);
        }

        public String getAssistDesc() {
            String result = (this.mAssistDataFlag & 1) == 1 ? "*has_ref_location" : "";
            if ((this.mAssistDataFlag & 4) == 4) {
                result = result + "*has_ref_time";
            }
            if ((this.mAssistDataFlag & 2) == 2) {
                return result + "*has_sv_data";
            }
            return result;
        }

        public String getData() throws JSONException {
            StringBuffer sb = new StringBuffer();
            sb.append("et:").append(this.mStartTime).append(";");
            sb.append("ws:").append(this.mWorkSource).append(";");
            sb.append("dur:").append(this.mDuration).append(";");
            sb.append("ttff:").append(this.mTTFF).append(";");
            sb.append("assist:").append(this.mAssistDataFlag).append(";");
            sb.append("paggain_L5:").append(Utils.getStatisticInt(this.mPgaGainListL5)).append(";");
            sb.append("paggain_L1:").append(Utils.getStatisticInt(this.mPgaGainListL1)).append(";");
            sb.append("cn0:").append(getCn0Statistic()).append(";");
            sb.append("scene:").append(this.mSceneRGC).append(";");
            sb.append("wifi_cnt:").append(this.mSceneWifiCount).append(";");
            sb.append("cell_cnt:").append(this.mSceneCellCount).append(";");
            sb.append("nav:").append(this.mStatus).append(";");
            sb.append("speed:").append(Utils.getStatisticFloat(this.mSpeedList)).append(";");
            sb.append("step_rate:").append(this.mMeanStepRate).append("*").append(this.mMaxStepRate).append(";");
            sb.append("charging:").append(this.mStartBatLevel).append("*").append(this.mStopBatLevel).append("*").append(this.mBatterryStatus).append("*").append(this.mBatterryPlugged).append(";");
            sb.append("orientation:").append(this.mOrientationX).append("*").append(this.mOrientationY).append("*").append(this.mOrientationZ).append(";");
            sb.append("ext:").append(TaskGpsSession.this.mExtType).append("*").append(TaskGpsSession.this.getFailReason()).append(";");
            sb.append("no_sv_or_fix:").append(this.mIsNoSvOrFix).append(";");
            sb.append("max_speed:").append(this.mMaxSpeed).append(";");
            sb.append("pga:").append(this.mAllPga).append(";");
            sb.append("is_pga:").append(this.mIsPga).append(";");
            sb.append("pga_cnt:").append(this.mPgaCnt).append(";");
            sb.append("pga_allCnt:").append(this.mPgaDataList.size()).append(";");
            sb.append("pgaType:").append(Utils.getPgaType(this.mJammedSignalsMaskList)).append(";");
            sb.append("L5_valid:").append(this.mIsL5OnlyValid).append(";");
            sb.append("distance:").append(this.mMaxDistance).append(";");
            if (FtBuild.isOverSeas()) {
                VivoCloudData vivoCloudData = VivoCloudData.getInstance(TaskGpsSession.this.mContext);
                ArrayList<String> data = new ArrayList<>();
                JSONObject dt = new JSONObject();
                try {
                    dt.put("pkg", this.mWorkSource);
                    dt.put(DataReportNova.REPORT_APP_END_TIME_KEY, this.mStartTime);
                    dt.put("dur", this.mDuration);
                    dt.put("ttff", this.mTTFF);
                    dt.put("cn0", getCn0Statistic());
                    dt.put("extype", TaskGpsSession.EXTYPE);
                } catch (JSONException e) {
                    TaskBase.VLog.e(TaskGpsSession.TAG, "put value to json failed because of ", e);
                }
                data.add(VivoCloudData.initOneData(VivoGnssLocationProviderImpl.EVENT_ID, dt));
                if (vivoCloudData != null) {
                    TaskBase.VLog.d(TaskGpsSession.TAG, "vivoCloudData:" + data.toString());
                    vivoCloudData.sendDataForSDA(VivoGnssLocationProviderImpl.MODULE_ID, data);
                }
            }
            if (TaskGpsSession.this.mMapPointerEnable) {
                synchronized (TaskGpsSession.this.mOriLock) {
                    sb.append("oriGps:").append(Utils.getSensorData(this.mGpsOriList)).append(";");
                    sb.append("cur_speed:").append(Utils.getSensorData(this.mCurSpeedList)).append(";");
                    sb.append("gps_score:").append(Utils.getIntegerData(this.mGpsScoreList)).append(";");
                    sb.append("score_rate:").append(Utils.getSensorData(this.mRateOfCn0AndOthers)).append(";");
                    sb.append("points_bear:").append(Utils.getSensorData(this.mBearList)).append(";");
                    sb.append("yaw:").append(Utils.getSensorData(this.mSensorYawList)).append(";");
                    sb.append("pitch:").append(Utils.getSensorData(this.mSensorPitchList)).append(";");
                    sb.append("roll:").append(Utils.getSensorData(this.mSensorRollList)).append(";");
                }
                synchronized (TaskGpsSession.this.mMagLock) {
                    sb.append("magx:").append(Utils.getSensorData(this.mSensorMagxList)).append(";");
                    sb.append("magy:").append(Utils.getSensorData(this.mSensorMagyList)).append(";");
                    sb.append("magz:").append(Utils.getSensorData(this.mSensorMagzList)).append(";");
                }
            }
            sb.append("bootType:").append(this.mBootType).append(";");
            sb.append("1SvTime:").append(this.m1SvTime).append("*").append(this.m1SvCn0s).append(";");
            sb.append("1TopSvTime:").append(this.m1TopSvTime).append("*").append(this.m1SvTopCn0s).append(";");
            sb.append("4SvTime:").append(this.m4SvTime).append("*").append(this.m4SvCn0s).append(";");
            sb.append("4TopSvTime:").append(this.m4TopSvTime).append("*").append(this.m4SvTopCn0s).append(";");
            sb.append("injectTime:").append(this.mInjectLocationTime).append(";");
            sb.append("xtraTime:").append(this.mUpdateXtraTime).append(";");
            sb.append("refTime:").append(this.mUpdateRefTime).append(";");
            sb.append("ttffHistory:").append(this.mTTFFHisJson).append(";");
            TaskBase.VLog.d(TaskGpsSession.TAG, "mMapPointerEnable:" + TaskGpsSession.this.mMapPointerEnable);
            return sb.toString();
        }
    }

    public static TaskGpsSession getInstance() {
        if (sInstance == null) {
            synchronized (TaskGpsSession.class) {
                if (sInstance == null) {
                    sInstance = new TaskGpsSession();
                }
            }
        }
        return sInstance;
    }

    private TaskGpsSession() {
        VivoLocConf.getInstance().registerListener(VivoLocConf.MAP_POINTER_CONFIG, new VivoLocConf.ContentValuesListChangedListener() { // from class: com.android.server.location.vcode.TaskGpsSession$$ExternalSyntheticLambda0
            @Override // com.android.server.location.VivoLocConf.ContentValuesListChangedListener
            public final void onConfigChanged(ContentValuesList contentValuesList) {
                this.f$0.updateMapPointerConfig(contentValuesList);
            }
        });
        this.mLocationManager = (LocationManager) this.mContext.getSystemService("location");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateMapPointerConfig(ContentValuesList list) {
        this.mMapPointerEnable = "on".equals(list.getValue("switchState"));
        this.mDoRgc = "on".equals(list.getValue("doRGC"));
        this.mPoniterDiagnose = "on".equals(list.getValue("pointerDiagnose"));
        VLog.d(TAG, "updateMapPointerConfig, mMapPointerEnable:" + this.mMapPointerEnable + ", mDoRgc:" + this.mDoRgc + ", pointerDiagnose:" + this.mPoniterDiagnose);
        TaskMaps.getInstance().updateConfig(this.mMapPointerEnable);
        if (list.getValue("TopSvtriggerTime") != null) {
            this.mTopSvtriggerTime = Integer.parseInt(list.getValue("TopSvtriggerTime"));
        }
    }

    public boolean getPoniterDiagnose() {
        return this.mPoniterDiagnose;
    }

    public String getFailReason() {
        switch (this.mCause) {
            case 1:
                return "no_signal";
            case 2:
                return "no_assist";
            case 3:
                return "paggain_ext";
            default:
                return "none";
        }
    }

    public void setFailReason(int reason) {
        if (reason > this.mCause) {
            this.mCause = reason;
        }
    }

    public void recordTTFFHistory(String json) {
        if (this.mSession != null) {
            this.mSession.mTTFFHisJson = json;
        }
    }

    private synchronized int checkDataSize() {
        int length;
        length = 0;
        HashMap<String, String> params = new HashMap<>(this.mSessionHistory);
        if (!params.isEmpty()) {
            for (String key : params.keySet()) {
                if (!key.isEmpty()) {
                    length += key.getBytes().length;
                }
                String value = params.get(key);
                if (!value.isEmpty()) {
                    length += value.getBytes().length;
                }
            }
        }
        VLog.d(TAG, "current map size is " + length);
        return length;
    }

    public synchronized void startNavigating() {
        if (this.mSession == null) {
            this.mSession = new GpsSession();
            this.mPgaNetLocation = new ArrayList();
            if ((this.mSession.mWorkSource.contains("com.autonavi.minimap") || this.mSession.mWorkSource.contains("com.baidu.BaiduMap") || this.mSession.mWorkSource.contains("com.tencent.map") || this.mSession.mWorkSource.contains("com.google.android.apps.maps")) && this.mHandler != null && !this.mHandler.hasCallbacks(this.mRunnable)) {
                this.mContinueRunnable = true;
                this.mHandler.postDelayed(this.mRunnable, 1000L);
            }
        }
        if (!this.mDoRgc) {
            String tempScene = TaskRGC.getInstance().getScene();
            if (tempScene != null && !tempScene.isEmpty()) {
                this.mSession.mSceneRGC += "-" + tempScene;
            }
            VLog.d(TAG, "mSceneRGC:" + this.mSession.mSceneRGC + ",mDoRgc:" + this.mDoRgc);
        } else if (this.mSession.mWorkSource.contains("com.autonavi.minimap") || this.mSession.mWorkSource.contains("com.baidu.BaiduMap") || this.mSession.mWorkSource.contains("com.tencent.map")) {
            this.mLocationManager.requestLocationUpdates("network", 0L, 0.0f, this.mLocationListener);
        }
        this.mExtPackageName = VivoMultiWindowConfig.KEY_DEFAULT;
        this.mExtType = 1;
        this.mExtRange = 0.0f;
        this.mCountForRgc = 0;
        this.mCause = 0;
        this.ori_flag = false;
    }

    public synchronized void stopNavigating() {
        synchronized (this.mSessionLock) {
            try {
                this.mHandler.post(new Runnable() { // from class: com.android.server.location.vcode.TaskGpsSession$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$stopNavigating$0();
                    }
                });
                if (this.mSession != null) {
                    if (this.mSession.mWorkSource.contains("com.autonavi.minimap") || this.mSession.mWorkSource.contains("com.baidu.BaiduMap") || this.mSession.mWorkSource.contains("com.tencent.map") || this.mSession.mWorkSource.contains("com.google.android.apps.maps")) {
                        this.mHandler.removeCallbacks(this.mRunnable);
                        this.mContinueRunnable = false;
                        this.mHandler.post(new Runnable() { // from class: com.android.server.location.vcode.TaskGpsSession$$ExternalSyntheticLambda2
                            @Override // java.lang.Runnable
                            public final void run() {
                                this.f$0.lambda$stopNavigating$1();
                            }
                        });
                    }
                    this.mSession.stopNavigating();
                    this.mSessionHistory.put(this.mSession.getTime(), this.mSession.getData());
                    this.mSession = null;
                    this.ori_flag = false;
                    if (checkDataSize() > 5120) {
                        reportGpsSession();
                    }
                }
            } finally {
                th = th;
                while (true) {
                    try {
                    } catch (Throwable th) {
                        th = th;
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$stopNavigating$0() {
        this.mLocationManager.removeUpdates(this.mLocationListener);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$stopNavigating$1() {
        this.mLocationManager.removeUpdates(this.mPgaLocationListener);
    }

    public synchronized void onReportLocation(LocationResult locationResult) {
        if (this.mSession != null && locationResult != null) {
            if (this.mSession.mTTFF == 0) {
                this.mSession.mTTFF = Math.abs(System.currentTimeMillis() - this.mSession.mStartTime);
                if (this.mSession.m4TopSvTime != 0 && this.mSession.mTTFF > VivoBackupCommonUtil.RETRY_BIND_INTERVAL && this.mSession.mTTFF - this.mSession.m4TopSvTime >= this.mTopSvtriggerTime) {
                    VivoLocationDiagnosticManager.getInstance().Log("TTFF over 5s after 4Sv cn0s over 28 ");
                    VivoLocationDiagnosticManager.getInstance().reportEvent(1, VLog.getStackTraceString(new Throwable()));
                }
            }
            final Location location = locationResult.get(0);
            this.mSession.mLocationMap.put(Long.valueOf(System.currentTimeMillis() / 1000), location);
            this.mSession.mSpeedList.add(new Float(location.getSpeed()));
            this.ori_flag = true;
            this.mSession.tempBearing = location.getBearing();
            this.mSession.tempSpeed = location.getSpeed();
            this.mSession.mMaxSpeed = Math.max(this.mSession.mMaxSpeed, this.mSession.tempSpeed);
            if (this.mSession.lastLocation == null) {
                this.mSession.temp2pointsAngle = -1.0f;
            } else {
                float pb = this.mSession.lastLocation.bearingTo(location);
                this.mSession.temp2pointsAngle = pb < 0.0f ? 360.0f + pb : pb;
            }
            this.mSession.lastLocation = location;
            this.mCountForRgc++;
            if (this.mDoRgc && this.mCountForRgc == 3 && (this.mSession.mWorkSource.contains("com.autonavi.minimap") || this.mSession.mWorkSource.contains("com.baidu.BaiduMap") || this.mSession.mWorkSource.contains("com.tencent.map"))) {
                Bundle bundle = location.getExtras();
                if (bundle != null && !"fk".equals(bundle.getString("src", null)) && bundle.getString("pkg", null) == null) {
                    VLog.d(TAG, "get third gps postion, do Rgc");
                    BackgroundThread.getHandler().post(new Runnable() { // from class: com.android.server.location.vcode.TaskGpsSession.4
                        @Override // java.lang.Runnable
                        public void run() {
                            new Geocoder(TaskGpsSession.this.mContext).getFromLocation(location.getLatitude(), location.getLongitude(), 1, new Geocoder.GeocodeListener() { // from class: com.android.server.location.vcode.TaskGpsSession.4.1
                                /* JADX WARN: Removed duplicated region for block: B:15:0x006f A[Catch: all -> 0x007b, TryCatch #0 {, blocks: (B:5:0x000b, B:7:0x0011, B:9:0x001b, B:11:0x0025, B:13:0x002b, B:14:0x0048, B:16:0x0079, B:15:0x006f), top: B:21:0x000b }] */
                                @Override // android.location.Geocoder.GeocodeListener
                                /*
                                    Code decompiled incorrectly, please refer to instructions dump.
                                    To view partially-correct code enable 'Show inconsistent code' option in preferences
                                */
                                public void onGeocode(java.util.List<android.location.Address> r7) {
                                    /*
                                        r6 = this;
                                        com.android.server.location.vcode.TaskGpsSession$4 r0 = com.android.server.location.vcode.TaskGpsSession.AnonymousClass4.this
                                        com.android.server.location.vcode.TaskGpsSession r0 = com.android.server.location.vcode.TaskGpsSession.this
                                        java.lang.Object r0 = com.android.server.location.vcode.TaskGpsSession.m2668$$Nest$fgetmSessionLock(r0)
                                        monitor-enter(r0)
                                        if (r7 == 0) goto L6f
                                        boolean r1 = r7.isEmpty()     // Catch: java.lang.Throwable -> L7b
                                        if (r1 != 0) goto L6f
                                        com.android.server.location.vcode.TaskGpsSession$4 r1 = com.android.server.location.vcode.TaskGpsSession.AnonymousClass4.this     // Catch: java.lang.Throwable -> L7b
                                        com.android.server.location.vcode.TaskGpsSession r1 = com.android.server.location.vcode.TaskGpsSession.this     // Catch: java.lang.Throwable -> L7b
                                        com.android.server.location.vcode.TaskGpsSession$GpsSession r1 = com.android.server.location.vcode.TaskGpsSession.m2667$$Nest$fgetmSession(r1)     // Catch: java.lang.Throwable -> L7b
                                        if (r1 == 0) goto L6f
                                        com.android.server.location.vcode.TaskRGC r1 = com.android.server.location.vcode.TaskRGC.getInstance()     // Catch: java.lang.Throwable -> L7b
                                        java.lang.String r1 = r1.getScene()     // Catch: java.lang.Throwable -> L7b
                                        if (r1 == 0) goto L48
                                        boolean r2 = r1.isEmpty()     // Catch: java.lang.Throwable -> L7b
                                        if (r2 != 0) goto L48
                                        com.android.server.location.vcode.TaskGpsSession$4 r2 = com.android.server.location.vcode.TaskGpsSession.AnonymousClass4.this     // Catch: java.lang.Throwable -> L7b
                                        com.android.server.location.vcode.TaskGpsSession r2 = com.android.server.location.vcode.TaskGpsSession.this     // Catch: java.lang.Throwable -> L7b
                                        com.android.server.location.vcode.TaskGpsSession$GpsSession r2 = com.android.server.location.vcode.TaskGpsSession.m2667$$Nest$fgetmSession(r2)     // Catch: java.lang.Throwable -> L7b
                                        java.lang.StringBuilder r3 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> L7b
                                        r3.<init>()     // Catch: java.lang.Throwable -> L7b
                                        java.lang.String r4 = "10000-"
                                        java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> L7b
                                        java.lang.StringBuilder r3 = r3.append(r1)     // Catch: java.lang.Throwable -> L7b
                                        java.lang.String r3 = r3.toString()     // Catch: java.lang.Throwable -> L7b
                                        r2.mSceneRGC = r3     // Catch: java.lang.Throwable -> L7b
                                    L48:
                                        com.android.server.location.VivoLocationLogger r2 = com.android.server.location.vcode.TaskBase.VLog     // Catch: java.lang.Throwable -> L7b
                                        java.lang.String r3 = "TaskGpsSession"
                                        java.lang.StringBuilder r4 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> L7b
                                        r4.<init>()     // Catch: java.lang.Throwable -> L7b
                                        java.lang.String r5 = "mSceneRGC:"
                                        java.lang.StringBuilder r4 = r4.append(r5)     // Catch: java.lang.Throwable -> L7b
                                        com.android.server.location.vcode.TaskGpsSession$4 r5 = com.android.server.location.vcode.TaskGpsSession.AnonymousClass4.this     // Catch: java.lang.Throwable -> L7b
                                        com.android.server.location.vcode.TaskGpsSession r5 = com.android.server.location.vcode.TaskGpsSession.this     // Catch: java.lang.Throwable -> L7b
                                        com.android.server.location.vcode.TaskGpsSession$GpsSession r5 = com.android.server.location.vcode.TaskGpsSession.m2667$$Nest$fgetmSession(r5)     // Catch: java.lang.Throwable -> L7b
                                        java.lang.String r5 = r5.mSceneRGC     // Catch: java.lang.Throwable -> L7b
                                        java.lang.StringBuilder r4 = r4.append(r5)     // Catch: java.lang.Throwable -> L7b
                                        java.lang.String r4 = r4.toString()     // Catch: java.lang.Throwable -> L7b
                                        r2.d(r3, r4)     // Catch: java.lang.Throwable -> L7b
                                        goto L79
                                    L6f:
                                        com.android.server.location.VivoLocationLogger r1 = com.android.server.location.vcode.TaskBase.VLog     // Catch: java.lang.Throwable -> L7b
                                        java.lang.String r2 = "TaskGpsSession"
                                        java.lang.String r3 = "onGeocode: addresses null"
                                        r1.d(r2, r3)     // Catch: java.lang.Throwable -> L7b
                                    L79:
                                        monitor-exit(r0)     // Catch: java.lang.Throwable -> L7b
                                        return
                                    L7b:
                                        r1 = move-exception
                                        monitor-exit(r0)     // Catch: java.lang.Throwable -> L7b
                                        throw r1
                                    */
                                    throw new UnsupportedOperationException("Method not decompiled: com.android.server.location.vcode.TaskGpsSession.AnonymousClass4.AnonymousClass1.onGeocode(java.util.List):void");
                                }
                            });
                        }
                    });
                }
            }
        }
    }

    public synchronized void injectLocation() {
        if (this.mSession != null) {
            if (this.mSession.mInjectLocationTime == 0) {
                this.mSession.mInjectLocationTime = Math.abs(System.currentTimeMillis() - this.mSession.mStartTime);
            }
            this.mSession.mAssistDataFlag |= 1;
        }
    }

    public synchronized void updateXtraStatus(boolean valid) {
        if (this.mSession != null) {
            if (valid) {
                if (this.mSession.mUpdateXtraTime == 0) {
                    this.mSession.mUpdateXtraTime = Math.abs(System.currentTimeMillis() - this.mSession.mStartTime);
                }
                this.mSession.mAssistDataFlag |= 2;
            } else {
                this.mSession.mAssistDataFlag &= -3;
            }
        }
    }

    public synchronized void updateRefTimeStatus(boolean valid, String bootType) {
        if (this.mSession != null) {
            if ("".equals(this.mSession.mBootType)) {
                this.mSession.mBootType = bootType;
            }
            if (valid) {
                if (this.mSession.mUpdateRefTime == 0) {
                    this.mSession.mUpdateRefTime = Math.abs(System.currentTimeMillis() - this.mSession.mStartTime);
                }
                this.mSession.mAssistDataFlag |= 4;
            } else {
                this.mSession.mAssistDataFlag &= -5;
            }
        }
    }

    public synchronized void onReportSvStatus(GnssStatus gnssStatus) {
        boolean isUsed;
        int L5Cnt;
        if (gnssStatus == null) {
            return;
        }
        int svCount = gnssStatus.getSatelliteCount();
        float[] cn0s = new float[svCount];
        float[] svElevations = new float[svCount];
        float[] svAzimuths = new float[svCount];
        boolean isUsed2 = false;
        int usedSvCnt = 0;
        int L5Cnt2 = 0;
        for (int i = 0; i < svCount; i++) {
            cn0s[i] = gnssStatus.getCn0DbHz(i);
            svElevations[i] = gnssStatus.getElevationDegrees(i);
            svAzimuths[i] = gnssStatus.getAzimuthDegrees(i);
            isUsed2 = gnssStatus.usedInFix(i);
            if (isUsed2) {
                usedSvCnt++;
                String carrierFrequencyHz = gnssStatus.getCarrierFrequencyHz(i) + "";
                if (carrierFrequencyHz.contains("1.176")) {
                    L5Cnt2++;
                }
            }
        }
        long svTime = System.currentTimeMillis() / 1000;
        if (this.mSession != null) {
            this.mSession.mUsedSv.put(Long.valueOf(svTime), Integer.valueOf(usedSvCnt));
            this.mSession.mCarrierFrequencies.put(Long.valueOf(svTime), Integer.valueOf(L5Cnt2));
        }
        ArrayList<Integer> topSvsList = new ArrayList<>();
        for (int i2 = 0; i2 < svCount; i2++) {
            if (cn0s[i2] > 0.0f) {
                topSvsList.add(Integer.valueOf((int) cn0s[i2]));
            }
        }
        try {
            topSvsList.sort(new Comparator<Integer>() { // from class: com.android.server.location.vcode.TaskGpsSession.5
                @Override // java.util.Comparator
                public int compare(Integer o1, Integer o2) {
                    return o2.compareTo(o1);
                }
            });
        } catch (Exception e) {
            VLog.e(TAG, "sv sort failed", e);
        }
        if (this.mSession != null) {
            if (topSvsList.size() >= 1) {
                if (this.mSession.m1SvTime == 0) {
                    this.mSession.m1SvTime = Math.abs(System.currentTimeMillis() - this.mSession.mStartTime);
                    this.mSession.m1SvCn0s = topSvsList.toString();
                }
                if (this.mSession.m1TopSvTime == 0) {
                    Iterator<Integer> it = topSvsList.iterator();
                    while (it.hasNext()) {
                        float cn0 = it.next().intValue();
                        if (cn0 < 28.0f) {
                            isUsed = isUsed2;
                            L5Cnt = L5Cnt2;
                        } else {
                            isUsed = isUsed2;
                            L5Cnt = L5Cnt2;
                            this.mSession.m1TopSvTime = Math.abs(System.currentTimeMillis() - this.mSession.mStartTime);
                            this.mSession.m1SvTopCn0s = topSvsList.toString();
                        }
                        isUsed2 = isUsed;
                        L5Cnt2 = L5Cnt;
                    }
                }
            }
            if (topSvsList.size() >= 4) {
                if (this.mSession.m4SvTime == 0) {
                    this.mSession.m4SvTime = Math.abs(System.currentTimeMillis() - this.mSession.mStartTime);
                    this.mSession.m4SvCn0s = topSvsList.toString();
                }
                if (this.mSession.m4TopSvTime == 0) {
                    int count = 0;
                    Iterator<Integer> it2 = topSvsList.iterator();
                    while (true) {
                        if (!it2.hasNext()) {
                            break;
                        }
                        float cn02 = it2.next().intValue();
                        if (cn02 >= 28.0f) {
                            count++;
                        }
                        if (count == 4) {
                            this.mSession.m4TopSvTime = Math.abs(System.currentTimeMillis() - this.mSession.mStartTime);
                            this.mSession.m4SvTopCn0s = topSvsList.toString();
                            break;
                        }
                    }
                }
            }
        }
        int topCn0 = 0;
        if (topSvsList.size() >= 6) {
            int i3 = 0;
            Iterator<Integer> it3 = topSvsList.iterator();
            while (it3.hasNext()) {
                float cn03 = it3.next().intValue();
                if (i3 == 6) {
                    break;
                }
                topCn0 = (int) (topCn0 + cn03);
                i3++;
            }
        }
        int i4 = topCn0 / 6;
        float meanCn0 = 0.0f;
        Iterator<Integer> it4 = topSvsList.iterator();
        while (it4.hasNext()) {
            float cn04 = it4.next().intValue();
            meanCn0 += cn04;
        }
        float meanCn02 = topSvsList.size() == 0 ? 0.0f : meanCn0 / topSvsList.size();
        if (this.mSession != null) {
            this.mSession.onSvStatusChanged(i4, (int) meanCn02, topSvsList.size());
            if (this.mMapPointerEnable && Math.abs(System.currentTimeMillis() - this.mSession.mStartTime) < 180000) {
                this.mSession.updateSvScore(svCount, cn0s, svElevations, svAzimuths);
                this.mSvUpdate = true;
            }
        }
        TaskNetworkSession.getInstance().onSvStatusChanged(i4);
    }

    public synchronized void updatePgaGain(int pgaGainL1, int pgaGainL5) {
        if (this.mSession != null) {
            this.mSession.updatePgaGain(pgaGainL1, pgaGainL5);
        }
    }

    public synchronized void updateJammedSignalsMask(long jammedSignalsMask) {
        if (this.mSession != null) {
            this.mSession.updateJammedSignalsMask(jammedSignalsMask);
        }
    }

    public synchronized void hasNoSvOrFix() {
        if (this.mSession != null) {
            this.mSession.hasNoSvOrFix();
        }
    }

    public void updateMapNavStatus(boolean isNav) {
        if (this.mSession != null) {
            this.mSession.mStatus = 2;
        }
    }

    public synchronized void setMapReportInfo(Bundle extra) {
        if (this.mSession != null) {
            extra.putString("pgaGain", this.mSession.getPgaGainDesc());
            extra.putString("assistData", this.mSession.getAssistDesc());
        }
    }

    public synchronized void reportGpsSession() {
        HashMap<String, String> content = new HashMap<>();
        content.put("info", this.mSessionHistory.toString());
        reportVCode(EVENT_ID, content);
        this.mSessionHistory.clear();
    }

    public synchronized void reportGpsException() {
        HashMap<String, String> content = new HashMap<>();
        content.put("pkg", this.mExtPackageName);
        content.put("type", String.valueOf(this.mExtType));
        content.put("range", String.valueOf(this.mExtRange));
        reportVCode(EVENT_ID_EXT, content);
    }

    public void debugReportEvent(String eventId) {
        if (EVENT_ID.contains(eventId)) {
            reportGpsSession();
        }
        if (EVENT_ID_EXT.contains(eventId)) {
            reportGpsException();
        }
    }
}
