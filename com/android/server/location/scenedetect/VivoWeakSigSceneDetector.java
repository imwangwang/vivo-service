package com.android.server.location.scenedetect;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.GnssStatus;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.WorkSource;
import android.widget.Toast;
import com.android.server.location.VivoLocThread;
import com.android.server.location.VivoLocationDebugPanel;
import com.android.server.location.VivoLocationDiagnosticManager;
import com.android.server.location.VivoLocationLogger;
import com.android.server.location.scenedetect.VivoLocationForGarage;
import com.android.server.location.scenedetect.VivoSceneDetectLib;
import com.android.server.location.vcode.TaskAppWeakSig;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.autorecover.HomeKeyTracker;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.qos.QoSConstants;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import vendor.mediatek.hardware.gpuserv.ICodeEnum;
import vivo.app.configuration.ContentValuesList;

/* loaded from: classes.dex */
public class VivoWeakSigSceneDetector {
    private static final String ACTION_IGNORE_DETECT_TIME = "vivo.intent.action.WEAK_SIG_SCENE_DETECT_DEBUG_IGNORE_DETECT_TIME";
    public static final int ACT_DETECT_MODE_AMD = 2;
    public static final int ACT_DETECT_MODE_AR_QCOM = 1;
    public static final int ACT_DETECT_MODE_VIVO = 3;
    public static final int ACT_UNKNOWN = 0;
    private static final int AI_DEFAULT = -1;
    private static final int AI_INIT = 0;
    private static final long AI_REGIESTER_DELAY = 5000;
    private static final int AI_START = 1;
    private static final int AI_SUCCESS = 2;
    public static final int AMAP_SCENE_DRIVING = 5;
    public static final int AMAP_SCENE_RIDING = 6;
    public static final int AMAP_SCENE_UNKNOWN = -1;
    public static final int AMAP_SCENE_WALKING = 7;
    public static final int AMAP_WEAK_SIG_CHECK_TIME = 40000;
    public static final int AMD_DRIVING = 200;
    public static final int AMD_STILL = 201;
    public static final int AR_DRIVING = 8;
    public static final int AR_MOTOR = 4;
    public static final int AR_NON_MOTOR = 3;
    public static final int AR_RIDING = 7;
    public static final int AR_RUNNING = 6;
    public static final int AR_STILL = 1;
    public static final int AR_STROLL = 5;
    public static final int AR_WALKING = 2;
    private static final String CMD_AMAP_GPS_RECOVER = "send_gps_recover";
    private static final String CMD_AMAP_SCENE_CHANGE = "send_scene_changed";
    private static final String CMD_AMAP_SCENE_INDOOR = "send_scene_indoor";
    private static final String CMD_AMAP_START_NAVI = "send_navi_start";
    private static final String CMD_AMAP_STOP_NAVI = "send_navi_stop";
    private static final String CMD_AMAP_WEAK_SIG = "send_gps_timeout";
    private static final long DEFAULT_TIME = 0;
    private static final long DETECT_EXPANDED_TIME = 15000;
    public static final int ENV_GARAGE = 4;
    public static final int ENV_INDOOR = 2;
    public static final int ENV_OUTDOOR = 3;
    public static final int ENV_TUNNEL = 1;
    public static final int ENV_UNKNOWN = 0;
    private static final int EVENT_TYPE_MAP_WEAK_SIG = 3;
    public static final int FIX_CHECK_TIME = 3000;
    public static final int FREQ_L1 = 1;
    public static final int FREQ_L2 = 2;
    public static final int FREQ_L5 = 5;
    public static final int FREQ_UNKNOWN = -1;
    private static final long INDOOR_CHECK_DELAY = 10000;
    private static final float INDOOR_CHECK_DISTANCE_THRESHOLD = 30.0f;
    private static final int INDOOR_CHECK_SUCC_TIMES = 1;
    private static final long INDOOR_CHECK_TIMEOUT = 5000;
    private static final int INDOOR_CHECK_TIMES = 3;
    private static final long INDOOR_DETECT_TIMER_DELAY = 60000;
    public static final String KEY_SCENE = "scene";
    public static final int LIGHT_CNT_THRESHOLD = 50;
    public static final float LIGHT_GARAGE = 40.0f;
    private static final String MAP_BAIDU = "com.baidu.BaiduMap";
    private static final String MAP_TENCENT = "com.tencent.map";
    private static final int MIN_AMAP_WEAK_SIG_CMD_GAP_TIME = 1000;
    private static final long MIN_CLOUD_DIAGNOSTIC_TIME_GAP = 0;
    private static final long MIN_DETECT_TIME_GAP = 6000;
    private static final int MIN_FIX_SV_NUM = 4;
    private static final float MIN_VALID_NAVIGATION_DISTANCE_THRESHOLD = 2000.0f;
    private static final long MIN_VIVO_ACT_SENSOR_UPDATE_TIME = 17;
    private static final int MIN_WIFI_SCAN_GAP_TIME = 30000;
    public static final int MOVE_CNT_THRESHOLD = 4;
    public static final int MSG_AI_DETECT_OUT_GARAGE = 125;
    public static final int MSG_AI_REGISTER = 121;
    public static final int MSG_AI_UNREGISTER = 122;
    public static final int MSG_AMAP_GPS_RECOVER = 137;
    public static final int MSG_AMAP_INDOOR = 109;
    public static final int MSG_AMAP_TUNNEL_RECOVER = 133;
    public static final int MSG_AMAP_WEAK_SIG = 108;
    public static final int MSG_AMAP_WEAK_SIG_CHECK = 117;
    public static final int MSG_AUTO_DUMP_INFO = 143;
    public static final int MSG_DETECT_GET_INDOOR = 126;
    public static final int MSG_DETECT_GET_OUTDOOR = 127;
    public static final int MSG_DETECT_STEP = 136;
    public static final int MSG_INDOOR_DETECT_LOC = 119;
    public static final int MSG_INDOOR_DETECT_START = 118;
    public static final int MSG_INDOOR_DETECT_TIMEOUT = 120;
    public static final int MSG_INDOOR_DETECT_TIMER = 132;
    public static final int MSG_IS_EXITED_GARAGE = 116;
    public static final int MSG_IS_EXITING_GARAGE = 115;
    public static final int MSG_LOCATION_REPORT = 104;
    public static final int MSG_LOCATION_REPORT_DELAY_CHECK = 145;
    public static final int MSG_LOST_L1_SV = 106;
    public static final int MSG_LOST_LOC = 107;
    public static final int MSG_LOST_SV = 105;
    public static final int MSG_NO_SIG_CHECK = 114;
    public static final int MSG_OUTDOOR_MOVE_LOC = 144;
    public static final int MSG_OUT_GARAGE_WEAK_SIG_DELAY_ABNORMAL = 124;
    public static final int MSG_OUT_GARAGE_WEAK_SIG_DELAY_GARAGE = 123;
    public static final int MSG_REPORT_CLOUD_DIAGNOSTIC = 142;
    public static final int MSG_START_NAVI = 101;
    public static final int MSG_STOP_NAVI = 102;
    public static final int MSG_STRONG_SIG_CHECK = 112;
    public static final int MSG_SV_REPORT = 103;
    public static final int MSG_UPDATE_AI_SENSOR_DATA = 139;
    public static final int MSG_UPDATE_AMD = 134;
    public static final int MSG_UPDATE_AR_ACT_STATE = 130;
    public static final int MSG_UPDATE_GARAGE_STATE = 128;
    public static final int MSG_UPDATE_INDOOR = 129;
    public static final int MSG_UPDATE_LIGHT_STATE = 131;
    public static final int MSG_UPDATE_STEP = 135;
    public static final int MSG_UPDATE_VIVO_ACT_DETECT_STATE = 138;
    public static final int MSG_UPDATE_WHITE_LIST_PKG_START = 140;
    public static final int MSG_UPDATE_WHITE_LIST_PKG_STOP = 141;
    public static final int MSG_WEAK_SIG_CHECK = 113;
    private static final int NETWORK_OVERWRITE_LAST_GNSS_LOCATION_TIME_GAP = 30000;
    private static final int OUTDOOR_MOVE_CHECK_THRESHOLD = 3;
    private static final float OUTDOOR_MOVE_DISTANCE_THRESHOLD = 200.0f;
    private static final int REPORT_CLOUD_DIAGNOSTIC_DELAY = 600000;
    public static final int SCENE_ACTION_GARAGE_OUT_GARAGE_EXITED = 4;
    public static final int SCENE_ACTION_GARAGE_OUT_GARAGE_EXITING = 3;
    private static final int SCENE_GARAGE_BACK_GARAGE = 1;
    private static final int SCENE_GARAGE_DEFAULT_GARAGE = -1;
    private static final int SCENE_GARAGE_IN_GARAGE = 0;
    private static final int SCENE_GARAGE_OUT_GARAGE = 2;
    public static final int SENSOR_ACC = 1;
    public static final int SENSOR_AMD = 33171006;
    public static final int SENSOR_AMD_MOTIONLESS = 1;
    public static final int SENSOR_AMD_MOVING = 2;
    public static final int SENSOR_AR = 28;
    public static final int SENSOR_GYRO = 4;
    public static final int SENSOR_LIGHT = 5;
    public static final int SENSOR_STEP = 18;
    public static final int SIG_CHECK_TIME = 5000;
    public static final int STEP_DETECT_THRESHOLD = 1;
    private static final long STEP_DETECT_TIME = 5000;
    public static final int STILL_CNT_THRESHOLD = 2;
    private static final int STRONG_CNR_THRESHOLD = 28;
    public static final String TAG = "VivoWeakSigSceneDetector";
    private static final int UPDATE_WHITE_LIST_PKG_DELAY = 3000;
    public static final int VIVO_ACT_RUN_FAST = 9;
    public static final int VIVO_ACT_RUN_NORMAL = 8;
    public static final int VIVO_ACT_RUN_SLOWLY = 7;
    public static final int VIVO_ACT_RUN_SPRINT = 10;
    public static final int VIVO_ACT_STAY_ROCK_NO_STEP = 2;
    public static final int VIVO_ACT_STILL = 1;
    public static final int VIVO_ACT_VEHICLE_BICYLE = 11;
    public static final int VIVO_ACT_VEHICLE_MOTORCAR = 33;
    public static final int VIVO_ACT_VEHICLE_MOTORCAR_HOLD_IN_HAND = 36;
    public static final int VIVO_ACT_VEHICLE_MOTORCAR_ON_HOLDER_OR_SEAT = 38;
    public static final int VIVO_ACT_VEHICLE_MOTORCAR_SPEED_UP = 34;
    public static final int VIVO_ACT_WALK_FAST = 5;
    public static final int VIVO_ACT_WALK_NORMAL = 4;
    public static final int VIVO_ACT_WALK_RUN_ON_FOOT = 6;
    public static final int VIVO_ACT_WALK_SLOWLY = 3;
    private static final int WEAK_CNR_THRESHOLD = 10;
    private static final int WEAK_SIG_ABNORMAL = -5;
    private static final int WEAK_SIG_DEFAULT = -100;
    private static final int WIFI_MAX_NUM = 50;
    private static final int WIFI_MIN_LEVEL = -80;
    private static final int WIFI_MIN_NUM = 5;
    private static volatile VivoWeakSigSceneDetector sInstance;
    private List<TaskAppWeakSig.AppWeakEvent> mAppWeakEvents;
    private volatile boolean mCarBtConnected;
    private VivoWeakSigSceneDetectConfiguration mConfig;
    private Context mContext;
    private volatile float mCurrGpsDistanceGap;
    private volatile float mCurrLightLux;
    private volatile int mIndoorCheckCnt;
    private volatile int mIndoorCheckMoveCnt;
    private volatile long mLastAiDetectElapsedRealtimeMs;
    private volatile long mLastAiDetectSystemTimeMs;
    private volatile long mLastFixUpdateTimeMs;
    private volatile Location mLastGpsLocation;
    private volatile Location mLastLocation;
    private volatile Location mLastNetworkLocation;
    private volatile Location mLastNlpLocationForIndoor;
    private LocationManager mLm;
    private volatile float mMaxCnr;
    private volatile float mMaxDis;
    private volatile float mMeanCnr;
    private volatile float mMeanL1Cnr;
    private volatile float mMeanL5Cnr;
    private volatile float mMeanTop4Cnr;
    private volatile float mMeanTop4L1Cnr;
    private volatile float mMeanTop4L5Cnr;
    private volatile int mOutdoorMoveCnt;
    private volatile List<Location> mOutdoorMoveLocations;
    private SensorManager mSm;
    private volatile int mSvL1Num;
    private volatile int mSvL5Num;
    private volatile int mSvNum;
    private volatile int mSvOver0dBNum;
    private volatile int mSvUsedNum;
    private TaskAppWeakSig mTaskAppWeakSig;
    private volatile boolean mVivoActDetectStart;
    private VivoSceneDetectLib mVivoActSceneDetector;
    private VivoLocationForGarage mVivoLocationForGarage;
    private volatile boolean mWifiConnected;
    private List<String> mWifiList;
    private WifiManager mWm;
    public static boolean DBG = true;
    private static VivoLocationLogger VLog = VivoLocationLogger.getInstance();
    private static final String MAP_AMAP = "com.autonavi.minimap";
    static final String[] PACKAGE_FILTER_LIST = {MAP_AMAP};
    private static String[] ARState = {"未知", "静止", "步行", "非机动车", "机动车", "慢走", "跑步", "自行车", "汽车"};
    private SimpleDateFormat mFormat = new SimpleDateFormat("yyyy-MM-dd,HH:mm:ss");
    private HandlerThread mVivoWeakSigSceneDetectAssistThread = null;
    private volatile boolean mIgnoreDetectTime = false;
    private VivoLocationDiagnosticManager mDiagnoster = VivoLocationDiagnosticManager.getInstance();
    private LocationListener mIndoorDetectLocationListener = new LocationListener() { // from class: com.android.server.location.scenedetect.VivoWeakSigSceneDetector.1
        @Override // android.location.LocationListener
        public void onLocationChanged(Location location) {
            if (VivoWeakSigSceneDetector.this.mHandler != null) {
                VivoWeakSigSceneDetector.this.mHandler.sendMessage(Message.obtain(VivoWeakSigSceneDetector.this.mHandler, 119, location));
            }
        }
    };
    private LocationListener mOutdoorMoveLocationListener = new LocationListener() { // from class: com.android.server.location.scenedetect.VivoWeakSigSceneDetector.2
        @Override // android.location.LocationListener
        public void onLocationChanged(Location location) {
            if (VivoWeakSigSceneDetector.this.mHandler != null) {
                VivoWeakSigSceneDetector.this.mHandler.sendMessage(Message.obtain(VivoWeakSigSceneDetector.this.mHandler, 144, location));
            }
        }
    };
    private VivoLocationForGarage.OnGarageStatusChanged mGarageListener = new VivoLocationForGarage.OnGarageStatusChanged() { // from class: com.android.server.location.scenedetect.VivoWeakSigSceneDetector.3
        @Override // com.android.server.location.scenedetect.VivoLocationForGarage.OnGarageStatusChanged
        public void inGarage() {
            if (VivoWeakSigSceneDetector.this.mHandler != null) {
                if (VivoWeakSigSceneDetector.this.mConfig == null || !VivoWeakSigSceneDetector.this.mConfig.getIsEnableWeakSigSceneDetect()) {
                    if (VivoWeakSigSceneDetector.DBG) {
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "inGarage WeakSigSceneDetect disabled");
                    }
                } else {
                    if (!VivoWeakSigSceneDetector.this.mHasWhiteListApp) {
                        if (VivoWeakSigSceneDetector.DBG) {
                            VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "inGarage no white list APP, skip");
                            return;
                        }
                        return;
                    }
                    VivoWeakSigSceneDetector.this.mHandler.sendMessage(Message.obtain(VivoWeakSigSceneDetector.this.mHandler, 128, 0));
                }
            }
        }

        @Override // com.android.server.location.scenedetect.VivoLocationForGarage.OnGarageStatusChanged
        public void backGarage() {
            if (VivoWeakSigSceneDetector.this.mHandler != null) {
                if (VivoWeakSigSceneDetector.this.mConfig == null || !VivoWeakSigSceneDetector.this.mConfig.getIsEnableWeakSigSceneDetect()) {
                    if (VivoWeakSigSceneDetector.DBG) {
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "backGarage WeakSigSceneDetect disabled");
                    }
                } else {
                    if (!VivoWeakSigSceneDetector.this.mHasWhiteListApp) {
                        if (VivoWeakSigSceneDetector.DBG) {
                            VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "backGarage no white list APP, skip");
                            return;
                        }
                        return;
                    }
                    VivoWeakSigSceneDetector.this.mHandler.sendMessage(Message.obtain(VivoWeakSigSceneDetector.this.mHandler, 128, 1));
                }
            }
        }

        @Override // com.android.server.location.scenedetect.VivoLocationForGarage.OnGarageStatusChanged
        public void outGarage() {
            if (VivoWeakSigSceneDetector.this.mHandler != null) {
                if (VivoWeakSigSceneDetector.this.mConfig == null || !VivoWeakSigSceneDetector.this.mConfig.getIsEnableWeakSigSceneDetect()) {
                    if (VivoWeakSigSceneDetector.DBG) {
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "outGarage WeakSigSceneDetect disabled");
                    }
                } else {
                    if (!VivoWeakSigSceneDetector.this.mHasWhiteListApp) {
                        if (VivoWeakSigSceneDetector.DBG) {
                            VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "outGarage no white list APP, skip");
                            return;
                        }
                        return;
                    }
                    VivoWeakSigSceneDetector.this.mHandler.sendMessage(Message.obtain(VivoWeakSigSceneDetector.this.mHandler, 128, 2));
                }
            }
        }

        @Override // com.android.server.location.scenedetect.VivoLocationForGarage.OnGarageStatusChanged
        public void outGarageTimeout() {
            if (VivoWeakSigSceneDetector.this.mHandler != null) {
                if (VivoWeakSigSceneDetector.this.mConfig == null || !VivoWeakSigSceneDetector.this.mConfig.getIsEnableWeakSigSceneDetect()) {
                    if (VivoWeakSigSceneDetector.DBG) {
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "outGarageTimeout WeakSigSceneDetect disabled");
                    }
                } else {
                    if (!VivoWeakSigSceneDetector.this.mHasWhiteListApp) {
                        if (VivoWeakSigSceneDetector.DBG) {
                            VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "outGarageTimeout no white list APP, skip");
                            return;
                        }
                        return;
                    }
                    VivoWeakSigSceneDetector.this.mHandler.sendMessage(Message.obtain(VivoWeakSigSceneDetector.this.mHandler, 128, -1));
                }
            }
        }
    };
    private SensorEventListener mSensorListener = new SensorEventListener() { // from class: com.android.server.location.scenedetect.VivoWeakSigSceneDetector.4
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent sensorEvent) {
            if (VivoWeakSigSceneDetector.this.mConfig == null || !VivoWeakSigSceneDetector.this.mConfig.getIsEnableWeakSigSceneDetect() || !VivoWeakSigSceneDetector.this.mHasWhiteListApp) {
                return;
            }
            int sensorType = sensorEvent.sensor.getType();
            if (sensorType == 28) {
                for (int i = 0; i < sensorEvent.values.length; i++) {
                    if (i == 0 || sensorEvent.values[i] > 0.0f) {
                        int act = (int) sensorEvent.values[i];
                        if (VivoWeakSigSceneDetector.DBG) {
                            String action = String.format(" %s[%d]", VivoWeakSigSceneDetector.ARState[act], Integer.valueOf(act));
                            VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "onSensorChanged[AR]：" + action);
                        }
                        if (VivoWeakSigSceneDetector.this.mHandler != null) {
                            VivoWeakSigSceneDetector.this.mHandler.sendMessage(Message.obtain(VivoWeakSigSceneDetector.this.mHandler, 130, Integer.valueOf(act)));
                        }
                    }
                }
                return;
            }
            if (sensorType == 5) {
                float lux = sensorEvent.values[0];
                if (VivoWeakSigSceneDetector.this.mHandler != null) {
                    VivoWeakSigSceneDetector.this.mHandler.sendMessage(Message.obtain(VivoWeakSigSceneDetector.this.mHandler, 131, 0, 0, Float.valueOf(lux)));
                    return;
                }
                return;
            }
            if (sensorType == 33171006) {
                float amdRes = sensorEvent.values[0];
                int amdStatus = 1;
                if (amdRes == 2.0f) {
                    amdStatus = 2;
                }
                if (VivoWeakSigSceneDetector.this.mHandler != null) {
                    VivoWeakSigSceneDetector.this.mHandler.sendMessage(Message.obtain(VivoWeakSigSceneDetector.this.mHandler, 134, 0, 0, Integer.valueOf(amdStatus)));
                    return;
                }
                return;
            }
            if (sensorType == 18) {
                if (sensorEvent.values[0] == 1.0f && VivoWeakSigSceneDetector.this.mHandler != null) {
                    VivoWeakSigSceneDetector.this.mHandler.sendEmptyMessage(135);
                    return;
                }
                return;
            }
            if (sensorType == 1) {
                sendToVivoActDetect(sensorEvent, 1);
            } else if (sensorType == 4) {
                sendToVivoActDetect(sensorEvent, 4);
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int i) {
            VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "onAccuracyChanged ");
        }

        private void sendToVivoActDetect(SensorEvent sensorEvent, int type) {
            long now = SystemClock.elapsedRealtime();
            if (type == 1) {
                if (VivoWeakSigSceneDetector.this.mLastAccReportTimeMs != 0 && now - VivoWeakSigSceneDetector.this.mLastAccReportTimeMs <= VivoWeakSigSceneDetector.MIN_VIVO_ACT_SENSOR_UPDATE_TIME) {
                    return;
                } else {
                    VivoWeakSigSceneDetector.this.mLastAccReportTimeMs = now;
                }
            } else if (type == 4) {
                if (VivoWeakSigSceneDetector.this.mLastGyroReportTimeMs != 0 && now - VivoWeakSigSceneDetector.this.mLastGyroReportTimeMs <= VivoWeakSigSceneDetector.MIN_VIVO_ACT_SENSOR_UPDATE_TIME) {
                    return;
                } else {
                    VivoWeakSigSceneDetector.this.mLastGyroReportTimeMs = now;
                }
            }
            if (VivoWeakSigSceneDetector.this.mVivoActSceneDetector != null) {
                VivoSceneDetectLib.SensorData sensorData = new VivoSceneDetectLib.SensorData();
                float[] data = {sensorEvent.values[0], sensorEvent.values[1], sensorEvent.values[2]};
                sensorData.sensor_type = type;
                sensorData.sensor_data = data;
                sensorData.timestamp = SystemClock.elapsedRealtime();
                try {
                    if (VivoWeakSigSceneDetector.this.mVivoActDetectStart) {
                        VivoWeakSigSceneDetector.this.mVivoActSceneDetector.MotionDetectForFPIcon(sensorData);
                    }
                } catch (Error e) {
                    VivoWeakSigSceneDetector.VLog.e(VivoWeakSigSceneDetector.TAG, "MotionDetectForFPIcon error");
                    VivoWeakSigSceneDetector.this.updateNavigatingState(false);
                } catch (Exception e2) {
                    VivoWeakSigSceneDetector.VLog.e(VivoWeakSigSceneDetector.TAG, "MotionDetectForFPIcon exception");
                } catch (UnsatisfiedLinkError e3) {
                    VivoWeakSigSceneDetector.VLog.e(VivoWeakSigSceneDetector.TAG, "MotionDetectForFPIcon: scenedetect_jni not found");
                    VivoWeakSigSceneDetector.this.updateNavigatingState(false);
                }
            }
        }
    };
    private final BroadcastReceiver mBroadcastReceiver = new BroadcastReceiver() { // from class: com.android.server.location.scenedetect.VivoWeakSigSceneDetector.8
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            List<ScanResult> scanResults;
            try {
                String action = intent.getAction();
                VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "received broadcast " + action);
                if ("android.net.wifi.SCAN_RESULTS".equals(action)) {
                    if (VivoWeakSigSceneDetector.this.mConfig != null && VivoWeakSigSceneDetector.this.mConfig.getIsEnableWeakSigSceneDetect()) {
                        if (!VivoWeakSigSceneDetector.this.mIsNavigating) {
                            if (VivoWeakSigSceneDetector.DBG) {
                                VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "SCAN_RESULTS_AVAILABLE_ACTION not navigating, skip");
                                return;
                            }
                            return;
                        }
                        if (!VivoWeakSigSceneDetector.this.mHasWhiteListApp) {
                            if (VivoWeakSigSceneDetector.DBG) {
                                VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "SCAN_RESULTS_AVAILABLE_ACTION no white list APP, skip");
                                return;
                            }
                            return;
                        }
                        boolean success = intent.getBooleanExtra("resultsUpdated", false);
                        if (success && VivoWeakSigSceneDetector.this.mWm != null && (scanResults = VivoWeakSigSceneDetector.this.mWm.getScanResults()) != null && !scanResults.isEmpty()) {
                            ArrayList<String> arrayList = new ArrayList<>();
                            for (int i = 0; i < scanResults.size(); i++) {
                                ScanResult scanResult = scanResults.get(i);
                                if (VivoWeakSigSceneDetector.DBG) {
                                    VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "scanResults: " + scanResults);
                                }
                                if (scanResult.level > (VivoWeakSigSceneDetector.this.mConfig != null ? VivoWeakSigSceneDetector.this.mConfig.getWifiMinLevel() : VivoWeakSigSceneDetector.WIFI_MIN_LEVEL)) {
                                    arrayList.add(scanResult.BSSID);
                                }
                            }
                            float repeatRatio = VivoWeakSigSceneDetector.this.checkWifiRepeatRatio(arrayList);
                            long now = SystemClock.elapsedRealtime();
                            synchronized (this) {
                                VivoWeakSigSceneDetector.this.mWifiList = arrayList;
                                VivoWeakSigSceneDetector.this.mCurrWifiCacheNum = scanResults.size();
                                VivoWeakSigSceneDetector.this.mCurrWifiAvailableNum = arrayList.size();
                                VivoWeakSigSceneDetector.this.mCurrWifiRepeatRatio = repeatRatio;
                                if (VivoWeakSigSceneDetector.this.mCurrWifiCacheNum >= (VivoWeakSigSceneDetector.this.mConfig != null ? VivoWeakSigSceneDetector.this.mConfig.getMaxWifiNum() : 50) && VivoWeakSigSceneDetector.this.mIsNavigating) {
                                    VivoWeakSigSceneDetector.this.mLastMoreThanMaxWifiNumTimeMs = now;
                                }
                                if (VivoWeakSigSceneDetector.this.mCurrWifiCacheNum >= (VivoWeakSigSceneDetector.this.mConfig != null ? VivoWeakSigSceneDetector.this.mConfig.getMinWifiNum() : 5) && VivoWeakSigSceneDetector.this.mIsNavigating) {
                                    VivoWeakSigSceneDetector.this.mLastLowerThanMinWifiNumTimeMs = now;
                                }
                            }
                            VivoWeakSigSceneDetector.this.indoorDetectWithWifiGps();
                        }
                        return;
                    }
                    if (VivoWeakSigSceneDetector.DBG) {
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "SCAN_RESULTS_AVAILABLE_ACTION WeakSigSceneDetect disabled");
                        return;
                    }
                    return;
                }
                if (VivoWeakSigSceneDetector.ACTION_IGNORE_DETECT_TIME.equals(action)) {
                    VivoWeakSigSceneDetector.this.mIgnoreDetectTime = VivoWeakSigSceneDetector.this.mIgnoreDetectTime ? false : true;
                }
            } catch (Exception e) {
                VivoWeakSigSceneDetector.VLog.e(VivoWeakSigSceneDetector.TAG, e.toString());
            }
        }
    };
    private Runnable mRunnable = new Runnable() { // from class: com.android.server.location.scenedetect.VivoWeakSigSceneDetector.9
        @Override // java.lang.Runnable
        public void run() {
            boolean succ = false;
            if (VivoWeakSigSceneDetector.this.mWm != null) {
                succ = VivoWeakSigSceneDetector.this.mWm.startScan();
            }
            VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "start New Scan:" + succ);
            VivoWeakSigSceneDetector.this.mLastWifiScanTimeMs = SystemClock.elapsedRealtime();
        }
    };
    private volatile boolean mIsActMonitorStart = false;
    private volatile boolean mFixAvailable = false;
    private volatile boolean mIsNavigating = false;
    private volatile boolean mIsIndoorDetecting = false;
    private volatile boolean mCurrIsGarageLight = false;
    private volatile boolean mCurrIsOutdoorLight = false;
    private volatile boolean mIsInTunnel = false;
    private volatile boolean mOnMapWeakSig = false;
    private volatile boolean mIsMoving = false;
    private volatile boolean mHasWhiteListApp = false;
    private volatile boolean mOutdoorMoveDetecting = false;
    private volatile float mSpeed = 0.0f;
    private volatile float mCurrDistanceGap = 0.0f;
    private volatile int mCurrWifiCacheNum = 0;
    private volatile int mCurrWifiAvailableNum = 0;
    private volatile float mCurrWifiRepeatRatio = 0.0f;
    private volatile int mCurrGarageLightCnt = 0;
    private volatile int mCurrOutdoorLightCnt = 0;
    private volatile int mCurrStep = 0;
    private volatile int mLastStillStep = 0;
    private volatile int mCurrMoveCnt = 0;
    private int mCurrEnv = 0;
    private int mLastEnv = 0;
    private int mCurrActState = 0;
    private int mLastActState = 0;
    private volatile int mGarageState = -1;
    private volatile int mLastAmapScene = -1;
    private volatile int mAmdStatus = 1;
    private volatile int mActDetectMode = 2;
    private volatile int mAiStatus = -1;
    private volatile Location mLastStartNavigationLocation = null;
    private List<SceneEvent> mSceneRecorder = new CopyOnWriteArrayList();
    private VivoSceneInfoCollectorHandler mHandler = new VivoSceneInfoCollectorHandler(VivoLocThread.getInstance().getGnssProviderLooper());
    private volatile long mLastSvUpdateTimeMs = 0;
    private volatile long mLastStartNavigationTimeMs = 0;
    private volatile long mLastStopNavigationTimeMs = 0;
    private volatile long mCurrSvUpdateTimeGapMs = 0;
    private volatile long mCurrFixUpdateTimeGapMs = 0;
    private volatile long mLastSvOver0dBTimeMs = 0;
    private volatile long mCurrSvOver0dBTimeGapMs = 0;
    private volatile long mLastMoreThanStrongCn0TimeMs = 0;
    private volatile long mLastLowerThanWeakCn0TimeMs = 0;
    private volatile long mLastLocationUpdateTimeMs = 0;
    private volatile long mLastFixAvailableStartTimeMs = 0;
    private volatile long mLastAmapWeakSigTimeMs = 0;
    private volatile long mLastAmapCornerWeakTime = 0;
    private volatile long mLastActStateUpdateTimeMs = 0;
    private volatile long mLastNotGarageLightTimeMs = 0;
    private volatile long mLastNotGarageLightStartTimeMs = 0;
    private volatile long mLastOutdoorLightStartTimeMs = 0;
    private volatile long mLastStartGarageLightTimeMs = 0;
    private volatile long mLastDrivingStepDetectTimeMs = 0;
    private volatile long mLastAmdUpdateTimeMs = 0;
    private volatile long mLastAccReportTimeMs = 0;
    private volatile long mLastGyroReportTimeMs = 0;
    private volatile long mLastEnvUpdateTimeMs = 0;
    private volatile long mLastInGarageTime = 0;
    private volatile long mLastOutGarageTime = 0;
    private volatile long mLastIndoorTime = 0;
    private volatile long mLastIndoorDetectStartTime = 0;
    private volatile long mLastMoreThanMaxWifiNumTimeMs = 0;
    private volatile long mLastLowerThanMinWifiNumTimeMs = 0;
    private volatile long mLastWifiScanTimeMs = 0;
    private volatile long mLastDrivingTimeMs = 0;
    private volatile long mLastDiagnosticReportTime = 0;

    private VivoWeakSigSceneDetector(Context context) {
        this.mConfig = new VivoWeakSigSceneDetectConfiguration();
        this.mOutdoorMoveLocations = null;
        this.mOutdoorMoveCnt = 0;
        this.mMaxDis = 0.0f;
        this.mVivoActDetectStart = false;
        this.mTaskAppWeakSig = null;
        this.mAppWeakEvents = null;
        this.mContext = context;
        this.mConfig = new VivoWeakSigSceneDetectConfiguration();
        this.mVivoActDetectStart = false;
        this.mOutdoorMoveCnt = 0;
        this.mMaxDis = 0.0f;
        this.mOutdoorMoveLocations = new ArrayList();
        this.mVivoLocationForGarage = VivoLocationForGarage.getInstance(context);
        this.mWm = (WifiManager) this.mContext.getSystemService("wifi");
        this.mLm = (LocationManager) this.mContext.getSystemService("location");
        this.mSm = (SensorManager) this.mContext.getSystemService("sensor");
        this.mLastFixUpdateTimeMs = 0L;
        this.mLastFixUpdateTimeMs = 0L;
        VivoLocationDebugPanel.getInstance().addDebugStringCallback("场景检测要素", new VivoLocationDebugPanel.DebugStringCallback() { // from class: com.android.server.location.scenedetect.VivoWeakSigSceneDetector$$ExternalSyntheticLambda0
            @Override // com.android.server.location.VivoLocationDebugPanel.DebugStringCallback
            public final String getDebugString() {
                return this.f$0.getDebugString();
            }
        });
        VivoLocationDebugPanel.getInstance().addDebugStringCallback("高德地图信号弱场景检测", new VivoLocationDebugPanel.DebugStringCallback() { // from class: com.android.server.location.scenedetect.VivoWeakSigSceneDetector$$ExternalSyntheticLambda1
            @Override // com.android.server.location.VivoLocationDebugPanel.DebugStringCallback
            public final String getDebugString() {
                return this.f$0.getAmapWeakSigDebugString();
            }
        });
        VivoLocationDebugPanel.getInstance().addDebugStringCallback("场景检测", new VivoLocationDebugPanel.DebugStringCallback() { // from class: com.android.server.location.scenedetect.VivoWeakSigSceneDetector$$ExternalSyntheticLambda2
            @Override // com.android.server.location.VivoLocationDebugPanel.DebugStringCallback
            public final String getDebugString() {
                return this.f$0.getEnvString();
            }
        });
        VivoLocationDebugPanel.getInstance().addDebugStringCallback("应用信号弱事件", new VivoLocationDebugPanel.DebugStringCallback() { // from class: com.android.server.location.scenedetect.VivoWeakSigSceneDetector$$ExternalSyntheticLambda3
            @Override // com.android.server.location.VivoLocationDebugPanel.DebugStringCallback
            public final String getDebugString() {
                return this.f$0.getAppWeakEventString();
            }
        });
        this.mTaskAppWeakSig = TaskAppWeakSig.getInstance();
        this.mAppWeakEvents = new CopyOnWriteArrayList();
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.net.wifi.SCAN_RESULTS");
        intentFilter.addAction("android.net.wifi.STATE_CHANGE");
        intentFilter.addAction(ACTION_IGNORE_DETECT_TIME);
        if (this.mHandler != null) {
            this.mContext.registerReceiver(this.mBroadcastReceiver, intentFilter, null, this.mHandler, 2);
        }
        reloadConfig();
    }

    public static VivoWeakSigSceneDetector getInstance(Context context) {
        if (sInstance == null) {
            synchronized (VivoWeakSigSceneDetector.class) {
                if (sInstance == null) {
                    sInstance = new VivoWeakSigSceneDetector(context);
                }
            }
        }
        return sInstance;
    }

    public VivoWeakSigSceneDetectConfiguration getConfig() {
        return this.mConfig;
    }

    public void reloadConfig() {
        if (this.mConfig != null) {
            this.mActDetectMode = this.mConfig.getActDetectMode();
        } else {
            VLog.d(TAG, "reloadConfig: mConfig is null");
        }
    }

    public void startActMonitoring() {
        if (this.mIsActMonitorStart) {
            if (DBG) {
                VLog.d(TAG, "startMonitoring already");
                return;
            }
            return;
        }
        if (DBG) {
            VLog.d(TAG, "startMonitoring:" + getActModeName(this.mActDetectMode));
        }
        List<Sensor> list = this.mSm.getSensorList(-1);
        if (DBG) {
            VLog.d(TAG, "list size " + list.size());
        }
        switch (this.mActDetectMode) {
            case 1:
                registerSensor(list, 28);
                break;
            case 2:
            default:
                registerSensor(list, SENSOR_AMD);
                registerSensor(list, 18);
                break;
            case 3:
                registerSensor(list, 1, 1);
                registerSensor(list, 4, 1);
                registerVivoActSceneDetector();
                break;
        }
        registerSensor(list, 5);
        synchronized (this) {
            this.mIsActMonitorStart = true;
        }
    }

    private void registerSensor(List<Sensor> list, int sensorType, int delay) {
        for (int i = 0; i < list.size(); i++) {
            Sensor sensor = list.get(i);
            if (sensor.getType() == sensorType) {
                if (this.mSm != null) {
                    if (this.mVivoWeakSigSceneDetectAssistThread != null) {
                        Handler workHandler = new Handler(this.mVivoWeakSigSceneDetectAssistThread.getLooper());
                        this.mSm.registerListener(this.mSensorListener, sensor, delay, workHandler);
                    } else if (DBG) {
                        VLog.d(TAG, "work thread do not exist");
                    }
                    if (DBG) {
                        VLog.d(TAG, "startActMonitoring succ: " + sensorType);
                        return;
                    }
                    return;
                }
                return;
            }
        }
    }

    private void registerSensor(List<Sensor> list, int sensorType) {
        registerSensor(list, sensorType, 3);
    }

    private void registerVivoActSceneDetector() {
        if (this.mVivoActSceneDetector == null) {
            this.mVivoActSceneDetector = VivoSceneDetectLib.getInstance();
        }
        if (this.mVivoActSceneDetector != null) {
            this.mVivoActSceneDetector.setCallback(new VivoSceneDetectLib.SceneResultCallback() { // from class: com.android.server.location.scenedetect.VivoWeakSigSceneDetector.5
                @Override // com.android.server.location.scenedetect.VivoSceneDetectLib.SceneResultCallback
                public void onSceneChanged(float[] featureArray, int m_status) {
                    if (featureArray != null && featureArray.length >= 2 && VivoWeakSigSceneDetector.this.mHandler != null) {
                        VivoWeakSigSceneDetector.this.mHandler.sendMessage(Message.obtain(VivoWeakSigSceneDetector.this.mHandler, 138, 0, 0, Integer.valueOf((int) featureArray[2])));
                        if (VivoWeakSigSceneDetector.DBG) {
                            VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "onSceneChanged:" + ((int) featureArray[2]));
                        }
                    }
                }
            });
            try {
                this.mVivoActSceneDetector.new_file_initial_WalkRunVehicle();
                this.mVivoActDetectStart = true;
                VLog.d(TAG, "registerVivoActSceneDetector version: " + this.mVivoActSceneDetector.ShowFPIcon_Get_Lib_Version());
                return;
            } catch (UnsatisfiedLinkError e) {
                VLog.e(TAG, "registerVivoActSceneDetector: scenedetect_jni not found");
                updateNavigatingState(false);
                return;
            } catch (Error e2) {
                VLog.e(TAG, "registerVivoActSceneDetector error: " + e2.getMessage());
                updateNavigatingState(false);
                return;
            } catch (Exception e3) {
                VLog.e(TAG, "registerVivoActSceneDetector exception: " + e3.getMessage());
                return;
            }
        }
        VLog.d(TAG, "registerVivoActSceneDetector failed");
    }

    public void stopActMonitoring() {
        if (!this.mIsActMonitorStart) {
            if (DBG) {
                VLog.d(TAG, "stopMonitoring already");
            }
        } else {
            if (DBG) {
                VLog.d(TAG, "stopMonitoring");
            }
            if (this.mSm != null) {
                this.mSm.unregisterListener(this.mSensorListener);
            }
            synchronized (this) {
                this.mIsActMonitorStart = false;
            }
        }
    }

    public void onReportSvStatus(GnssStatus gnssStatus) throws Throwable {
        float[] cn0s;
        if (this.mConfig == null || !this.mConfig.getIsEnableWeakSigSceneDetect()) {
            if (DBG) {
                VLog.d(TAG, "onReportSvStatus WeakSigSceneDetect disabled");
                return;
            }
            return;
        }
        if (!this.mHasWhiteListApp) {
            if (DBG) {
                VLog.d(TAG, "onReportSvStatus no white list APP, skip");
                return;
            }
            return;
        }
        int svCount = gnssStatus.getSatelliteCount();
        float[] cn0s2 = new float[svCount];
        float[] svElevations = new float[svCount];
        float[] svAzimuths = new float[svCount];
        float[] svFreqHz = new float[svCount];
        int svUsedInFixCnt = 0;
        for (int svUsedInFixCnt2 = 0; svUsedInFixCnt2 < svCount; svUsedInFixCnt2++) {
            cn0s2[svUsedInFixCnt2] = gnssStatus.getCn0DbHz(svUsedInFixCnt2);
            svElevations[svUsedInFixCnt2] = gnssStatus.getElevationDegrees(svUsedInFixCnt2);
            svAzimuths[svUsedInFixCnt2] = gnssStatus.getAzimuthDegrees(svUsedInFixCnt2);
            svFreqHz[svUsedInFixCnt2] = gnssStatus.getCarrierFrequencyHz(svUsedInFixCnt2);
            if (gnssStatus.usedInFix(svUsedInFixCnt2)) {
                svUsedInFixCnt++;
            }
        }
        List<Integer> topSvsList = new ArrayList<>();
        List<Integer> topL1SvsList = new ArrayList<>();
        List<Integer> topL5SvsList = new ArrayList<>();
        int strongCn0Count = 0;
        int strongCn0Count2 = 0;
        while (strongCn0Count2 < svCount) {
            if (cn0s2[strongCn0Count2] > (this.mConfig != null ? this.mConfig.getStrongCnrThreshold() : 28)) {
                strongCn0Count++;
            }
            if (cn0s2[strongCn0Count2] <= 0.0f) {
                cn0s = cn0s2;
            } else {
                topSvsList.add(Integer.valueOf((int) cn0s2[strongCn0Count2]));
                int fq = getSvFrequency(svFreqHz[strongCn0Count2]);
                switch (fq) {
                    case 1:
                        topL1SvsList.add(Integer.valueOf((int) cn0s2[strongCn0Count2]));
                        cn0s = cn0s2;
                        break;
                    case 5:
                        topL5SvsList.add(Integer.valueOf((int) cn0s2[strongCn0Count2]));
                        cn0s = cn0s2;
                        break;
                    default:
                        cn0s = cn0s2;
                        VLog.e(TAG, "sv freq info err:" + String.valueOf(svFreqHz[strongCn0Count2]));
                        break;
                }
            }
            strongCn0Count2++;
            cn0s2 = cn0s;
        }
        try {
            Comparator<Integer> comparator = new Comparator<Integer>() { // from class: com.android.server.location.scenedetect.VivoWeakSigSceneDetector.6
                @Override // java.util.Comparator
                public int compare(Integer o1, Integer o2) {
                    return o2.compareTo(o1);
                }
            };
            topSvsList.sort(comparator);
            topL1SvsList.sort(comparator);
            topL5SvsList.sort(comparator);
        } catch (Exception e) {
            VLog.e(TAG, "sv sort failed", e);
        }
        float[] allSvMeanCnr = calculateCnr(topSvsList);
        float[] L1SvMeanCnr = calculateCnr(topL1SvsList);
        float[] L5SvMeanCnr = calculateCnr(topL5SvsList);
        long now = SystemClock.elapsedRealtime();
        synchronized (this) {
            try {
                try {
                    this.mSvNum = svCount;
                    this.mSvOver0dBNum = topSvsList.size();
                    this.mSvUsedNum = svUsedInFixCnt;
                    this.mSvL1Num = topL1SvsList.size();
                    this.mSvL5Num = topL5SvsList.size();
                    try {
                        this.mMeanCnr = allSvMeanCnr[0];
                        this.mMeanTop4Cnr = allSvMeanCnr[1];
                        this.mMeanL1Cnr = L1SvMeanCnr[0];
                        this.mMeanTop4L1Cnr = L1SvMeanCnr[1];
                        this.mMeanL5Cnr = L5SvMeanCnr[0];
                        this.mMeanTop4L5Cnr = L5SvMeanCnr[1];
                        if (!topSvsList.isEmpty()) {
                            try {
                                this.mMaxCnr = topSvsList.get(0).intValue();
                            } catch (Throwable th) {
                                th = th;
                                throw th;
                            }
                        } else {
                            this.mMaxCnr = 0.0f;
                        }
                        if (this.mLastSvUpdateTimeMs != 0) {
                            this.mCurrSvUpdateTimeGapMs = now - this.mLastSvUpdateTimeMs;
                        }
                        if (this.mMeanCnr > 0.0f) {
                            if (this.mLastSvOver0dBTimeMs != 0) {
                                this.mCurrSvOver0dBTimeGapMs = now - this.mLastSvOver0dBTimeMs;
                            }
                            this.mLastSvOver0dBTimeMs = now;
                        }
                        this.mLastSvUpdateTimeMs = now;
                        if (this.mMeanTop4Cnr >= (this.mConfig != null ? this.mConfig.getStrongCnrThreshold() : 28) && this.mIsNavigating) {
                            this.mLastMoreThanStrongCn0TimeMs = now;
                        }
                        if (this.mMeanTop4Cnr <= (this.mConfig != null ? this.mConfig.getWeakCnrThreshold() : 10) && this.mIsNavigating) {
                            this.mLastLowerThanWeakCn0TimeMs = now;
                        }
                        indoorDetectWithWifiGps();
                        if (this.mHandler != null) {
                            this.mHandler.sendEmptyMessage(103);
                        }
                    } catch (Throwable th2) {
                        th = th2;
                    }
                } catch (Throwable th3) {
                    th = th3;
                }
            } catch (Throwable th4) {
                th = th4;
            }
        }
    }

    private static float[] calculateCnr(List<Integer> svList) {
        float[] res = new float[2];
        float meanCnr = 0.0f;
        float meanTop4Cnr = 0.0f;
        if (svList != null && !svList.isEmpty()) {
            int i = 0;
            while (i < svList.size()) {
                meanCnr += svList.get(i).intValue();
                if (i < 4) {
                    meanTop4Cnr += svList.get(i).intValue();
                }
                i++;
            }
            if (i > 0) {
                meanCnr /= i;
                meanTop4Cnr /= Math.min(i, 4);
            }
        }
        res[0] = meanCnr;
        res[1] = meanTop4Cnr;
        return res;
    }

    public void onReportGpsLocation(Location location) {
        if (this.mConfig == null || !this.mConfig.getIsEnableWeakSigSceneDetect()) {
            if (DBG) {
                VLog.d(TAG, "onReportGpsLocation WeakSigSceneDetect disabled");
                return;
            }
            return;
        }
        if (!this.mHasWhiteListApp) {
            if (DBG) {
                VLog.d(TAG, "onReportGpsLocation no white list APP, skip");
                return;
            }
            return;
        }
        if (location == null) {
            return;
        }
        long now = SystemClock.elapsedRealtime();
        synchronized (this) {
            this.mSpeed = location.getSpeed();
            if (this.mLastFixUpdateTimeMs != 0) {
                this.mCurrFixUpdateTimeGapMs = now - this.mLastFixUpdateTimeMs;
            }
            this.mLastFixUpdateTimeMs = now;
            if (this.mLastGpsLocation != null) {
                this.mCurrGpsDistanceGap = location.distanceTo(this.mLastGpsLocation);
            }
            this.mLastGpsLocation = location;
            updateLastLocation(location);
        }
        if (this.mHandler != null) {
            this.mHandler.sendEmptyMessage(104);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateLastLocation(Location loc) {
        if (loc == null) {
            VLog.d(TAG, "updateLastLocation null, skip");
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (this.mLastLocation == null) {
            updateLastLocationInternal(loc, now);
        } else {
            String currProvider = loc.getProvider();
            String lastProvider = this.mLastLocation.getProvider();
            if ("network".equals(currProvider)) {
                this.mLastNetworkLocation = loc;
                if ("network".equals(lastProvider)) {
                    updateLastLocationInternal(loc, now);
                } else {
                    long threshold = VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL;
                    if (this.mConfig != null) {
                        threshold = this.mConfig.getNetworkOverwriteLastGnssLocationGapTime();
                    }
                    long gap = now - this.mLastLocationUpdateTimeMs;
                    if (this.mLastLocationUpdateTimeMs != 0 && gap > threshold) {
                        updateLastLocationInternal(loc, now);
                    } else if (DBG) {
                        VLog.d(TAG, "updateLastLocation: last GNSS location not expired, update skip: " + gap);
                    }
                }
            } else if ("gps".equals(currProvider)) {
                updateLastLocationInternal(loc, now);
            } else if (DBG) {
                VLog.d(TAG, "updateLastLocation not network or gps location, skip: " + loc);
            }
        }
        if (this.mLastStartNavigationLocation == null) {
            this.mLastStartNavigationLocation = this.mLastLocation;
        }
        if (this.mLastStartNavigationLocation != null && this.mLastLocation != null && this.mLastStartNavigationTimeMs < this.mLastLocationUpdateTimeMs) {
            this.mMaxDis = Math.max(this.mMaxDis, this.mLastStartNavigationLocation.distanceTo(this.mLastLocation));
        }
    }

    private void updateLastLocationInternal(Location loc, long now) {
        if (DBG) {
            VLog.d(TAG, "updateLastLocationInternal: " + loc);
        }
        if (this.mLastLocation != null) {
            this.mCurrDistanceGap = loc.distanceTo(this.mLastLocation);
        }
        this.mLastLocation = loc;
        this.mLastLocationUpdateTimeMs = now;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean isDriving(int act, int actDetectMode) {
        switch (actDetectMode) {
            case 1:
                if (act != 8 && act != 4) {
                    break;
                }
                break;
            case 2:
                if (act != 200) {
                    break;
                }
                break;
            case 3:
                if (act != 33 && act != 36 && act != 38 && act != 34) {
                    break;
                }
                break;
            default:
                VLog.d(TAG, "isDriving unknwon mode: " + actDetectMode);
                break;
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean isStill(int act, int actDetectMode) {
        switch (actDetectMode) {
            case 1:
                return act == 1;
            case 2:
                return act == 201;
            case 3:
                return act == 1 || act == 2;
            default:
                VLog.d(TAG, "isStill unknwon mode: " + actDetectMode);
                return false;
        }
    }

    private static boolean isDrivingOrStill(int act, int actDetectMode) {
        return isDriving(act, actDetectMode) || isStill(act, actDetectMode);
    }

    public void sendExtraCommand(String[] strArr, String str, String str2, Bundle bundle) throws Throwable {
        int i;
        int i2;
        char c;
        if (bundle == null) {
            return;
        }
        if (this.mConfig == null || !this.mConfig.getIsEnableWeakSigSceneDetect()) {
            if (DBG) {
                VLog.d(TAG, "sendExtraCommand WeakSigSceneDetect disabled");
                return;
            }
            return;
        }
        if (!this.mIsNavigating) {
            if (DBG) {
                VLog.d(TAG, "sendExtraCommand not navigating, skip");
                return;
            }
            return;
        }
        if (!this.mHasWhiteListApp) {
            if (DBG) {
                VLog.d(TAG, "sendExtraCommand no white list APP, skip");
                return;
            }
            return;
        }
        char c2 = 0;
        int i3 = 0;
        for (int length = strArr.length; i3 < length; length = i) {
            String str3 = strArr[i3];
            if (!MAP_AMAP.equals(str3) || !"gps".equals(str)) {
                i = length;
                i2 = i3;
            } else {
                StringBuffer stringBuffer = new StringBuffer("CMD ");
                stringBuffer.append("pkg:").append(strArr[c2]).append(";");
                stringBuffer.append("provider:").append(str).append(";");
                stringBuffer.append("cmd:").append(str2).append(";");
                stringBuffer.append("extras ");
                for (String str4 : bundle.keySet()) {
                    stringBuffer.append(str4).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(bundle.get(str4)).append(";");
                }
                VLog.d(TAG, stringBuffer.toString());
                int i4 = bundle.getInt("scene", -1);
                if (i4 != -1) {
                    this.mLastAmapScene = i4;
                }
                this.mLastAmapCornerWeakTime = bundle.getLong("cornerWeakTime", -1L);
                if (CMD_AMAP_WEAK_SIG.equals(str2)) {
                    long jElapsedRealtime = SystemClock.elapsedRealtime();
                    long minAmapWeakSigCmdGapTime = 1000;
                    if (this.mConfig != null) {
                        minAmapWeakSigCmdGapTime = this.mConfig.getMinAmapWeakSigCmdGapTime();
                    }
                    i2 = i3;
                    if (this.mLastAmapWeakSigTimeMs != 0 && jElapsedRealtime - this.mLastAmapWeakSigTimeMs < minAmapWeakSigCmdGapTime && DBG) {
                        VLog.d(TAG, "Amap sends " + str2 + " too fast, skip");
                        return;
                    }
                    synchronized (sInstance) {
                        try {
                            this.mLastAmapWeakSigTimeMs = jElapsedRealtime;
                            if (!isDrivingOrStill(this.mCurrActState, this.mActDetectMode)) {
                                try {
                                    String str5 = "not driving or still currently, skip: " + String.valueOf(this.mCurrActState);
                                    VLog.d(TAG, str5);
                                    toastLog(str5);
                                    return;
                                } catch (Throwable th) {
                                    th = th;
                                    while (true) {
                                        try {
                                            throw th;
                                        } catch (Throwable th2) {
                                            th = th2;
                                        }
                                    }
                                }
                            }
                        } catch (Throwable th3) {
                            th = th3;
                        }
                    }
                    boolean z = bundle.getBoolean("matchTunnel", false);
                    boolean z2 = bundle.getBoolean("networktrace", false);
                    if (this.mHandler != null) {
                        i = length;
                        this.mHandler.sendMessage(Message.obtain(this.mHandler, 108, z ? 1 : 0, z2 ? 1 : 0));
                        if (!z2) {
                            VLog.d(TAG, "AMAP send_gps_timeout not network trace, trigger indoor detection");
                            this.mHandler.sendMessage(Message.obtain(this.mHandler, 129, 0, 0, Long.valueOf(SystemClock.elapsedRealtime())));
                        }
                    } else {
                        i = length;
                        VLog.d(TAG, "send_gps_timeout there is no handler");
                    }
                } else {
                    i = length;
                    i2 = i3;
                    if (!CMD_AMAP_START_NAVI.equals(str2) && !CMD_AMAP_STOP_NAVI.equals(str2) && !CMD_AMAP_SCENE_INDOOR.equals(str2) && !CMD_AMAP_SCENE_CHANGE.equals(str2) && CMD_AMAP_GPS_RECOVER.equals(str2) && this.mHandler != null) {
                        this.mHandler.sendEmptyMessage(137);
                    }
                }
            }
            if (!MAP_BAIDU.equals(str3) || !"gps".equals(str)) {
                c = 0;
            } else {
                StringBuffer stringBuffer2 = new StringBuffer("CMD ");
                c = 0;
                stringBuffer2.append("pkg:").append(strArr[0]).append(";");
                stringBuffer2.append("provider:").append(str).append(";");
                stringBuffer2.append("cmd:").append(str2).append(";");
                if (bundle != null) {
                    stringBuffer2.append("extras ");
                    for (String str6 : bundle.keySet()) {
                        stringBuffer2.append(str6).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(bundle.get(str6)).append(";");
                    }
                }
                VLog.d(TAG, stringBuffer2.toString());
            }
            c2 = c;
            i3 = i2 + 1;
        }
    }

    public synchronized void updateFixAvailable(boolean available) {
        if (!this.mFixAvailable && available) {
            this.mLastFixAvailableStartTimeMs = SystemClock.elapsedRealtime();
        }
        this.mFixAvailable = available;
    }

    public synchronized void updateNavigatingState(boolean isNavigating) {
        VLog.d(TAG, "updateNavigatingState: " + isNavigating);
        if (isNavigating && !this.mHasWhiteListApp) {
            VLog.d(TAG, "updateNavigatingState no white list APP, skip");
            return;
        }
        if (isNavigating && this.mConfig != null && !this.mConfig.getIsEnableWeakSigSceneDetect()) {
            if (DBG) {
                VLog.d(TAG, "updateNavigatingState Config disable weak signal scene detect, skip");
            }
            return;
        }
        this.mIsNavigating = isNavigating;
        long now = SystemClock.elapsedRealtime();
        if (isNavigating) {
            this.mLastStartNavigationTimeMs = now;
            if (this.mHandler != null) {
                this.mHandler.removeMessages(101);
                this.mHandler.sendEmptyMessage(101);
            }
            if (this.mVivoWeakSigSceneDetectAssistThread == null) {
                this.mVivoWeakSigSceneDetectAssistThread = new HandlerThread(TAG);
            }
            this.mVivoWeakSigSceneDetectAssistThread.start();
            this.mCurrActState = 0;
            this.mLastActState = 0;
            this.mVivoActDetectStart = false;
            reloadConfig();
            startActMonitoring();
            this.mLastMoreThanStrongCn0TimeMs = now;
            this.mLastLowerThanWeakCn0TimeMs = now;
            this.mLastMoreThanMaxWifiNumTimeMs = now;
            this.mLastLowerThanMinWifiNumTimeMs = now;
            this.mLastStartNavigationLocation = null;
            this.mMaxDis = 0.0f;
            indoorDetect();
        } else {
            this.mVivoActDetectStart = false;
            stopActMonitoring();
            this.mLastStopNavigationTimeMs = now;
            if (this.mHandler != null) {
                this.mHandler.removeMessages(102);
                this.mHandler.sendEmptyMessage(102);
            }
            if (this.mVivoWeakSigSceneDetectAssistThread != null) {
                this.mVivoWeakSigSceneDetectAssistThread.quitSafely();
                this.mVivoWeakSigSceneDetectAssistThread = null;
            }
            this.mLastFixUpdateTimeMs = 0L;
            this.mLastSvOver0dBTimeMs = 0L;
            this.mLastSvUpdateTimeMs = 0L;
            this.mCurrActState = 0;
            this.mLastActStateUpdateTimeMs = now;
            this.mLastGpsLocation = null;
        }
    }

    public synchronized void updateLocationPkg(WorkSource workSource) {
        String[] whiteListApps;
        if (this.mConfig != null && this.mConfig.getIsEnableWeakSigSceneDetect()) {
            boolean res = false;
            if (workSource != null) {
                new ArrayList();
                for (int i = 0; i < workSource.size(); i++) {
                    String packageName = workSource.getName(i);
                    if (packageName != null && !"".equals(packageName)) {
                        if (PACKAGE_FILTER_LIST != null) {
                            String[] strArr = PACKAGE_FILTER_LIST;
                            int length = strArr.length;
                            int i2 = 0;
                            while (true) {
                                if (i2 >= length) {
                                    break;
                                }
                                String pkg = strArr[i2];
                                if (!pkg.equals(packageName)) {
                                    i2++;
                                } else {
                                    VLog.d(TAG, packageName + " in weak sig scene detect PACKAGE_FILTER_LIST");
                                    res = true;
                                    break;
                                }
                            }
                        }
                        if (this.mConfig != null && (whiteListApps = this.mConfig.getWhiteListPkgs()) != null && whiteListApps.length > 0) {
                            int length2 = whiteListApps.length;
                            int i3 = 0;
                            while (true) {
                                if (i3 >= length2) {
                                    break;
                                }
                                String pkg2 = whiteListApps[i3];
                                if (!pkg2.equals(packageName)) {
                                    i3++;
                                } else {
                                    VLog.d(TAG, packageName + " in weak sig scene detect white List");
                                    res = true;
                                    break;
                                }
                            }
                        }
                        if (res) {
                            break;
                        }
                    }
                }
                if (res) {
                    VLog.d(TAG, "has weak sig scene detect white list APP");
                    this.mHasWhiteListApp = true;
                } else {
                    VLog.d(TAG, "there is no weak sig scene detect white list APP");
                    this.mHasWhiteListApp = false;
                    if (this.mIsNavigating) {
                        updateNavigatingState(false);
                    }
                }
            }
            if (this.mHandler != null) {
                if (res && !this.mIsNavigating) {
                    this.mHandler.removeMessages(140);
                    this.mHandler.sendEmptyMessageDelayed(140, 3000L);
                } else if (!res && this.mIsNavigating) {
                    this.mHandler.removeMessages(141);
                    this.mHandler.sendEmptyMessageDelayed(141, 3000L);
                }
            }
            return;
        }
        if (DBG) {
            VLog.d(TAG, "updateLocationPkg WeakSigSceneDetect disabled");
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:20:0x0045  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private static int getSvFrequency(float r6) {
        /*
            java.lang.String r0 = java.lang.String.valueOf(r6)
            r1 = 0
            r2 = 5
            java.lang.String r0 = r0.substring(r1, r2)
            int r3 = r0.hashCode()
            r4 = 1
            r5 = -1
            switch(r3) {
                case 46671763: goto L3b;
                case 46672508: goto L31;
                case 46675571: goto L27;
                case 46675606: goto L1e;
                case 46676347: goto L14;
                default: goto L13;
            }
        L13:
            goto L45
        L14:
            java.lang.String r1 = "1.602"
            boolean r1 = r0.equals(r1)
            if (r1 == 0) goto L13
            r1 = r4
            goto L46
        L1e:
            java.lang.String r3 = "1.575"
            boolean r3 = r0.equals(r3)
            if (r3 == 0) goto L13
            goto L46
        L27:
            java.lang.String r1 = "1.561"
            boolean r1 = r0.equals(r1)
            if (r1 == 0) goto L13
            r1 = 2
            goto L46
        L31:
            java.lang.String r1 = "1.207"
            boolean r1 = r0.equals(r1)
            if (r1 == 0) goto L13
            r1 = 4
            goto L46
        L3b:
            java.lang.String r1 = "1.176"
            boolean r1 = r0.equals(r1)
            if (r1 == 0) goto L13
            r1 = 3
            goto L46
        L45:
            r1 = r5
        L46:
            switch(r1) {
                case 0: goto L4b;
                case 1: goto L4b;
                case 2: goto L4b;
                case 3: goto L4a;
                case 4: goto L4a;
                default: goto L49;
            }
        L49:
            return r5
        L4a:
            return r2
        L4b:
            return r4
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.location.scenedetect.VivoWeakSigSceneDetector.getSvFrequency(float):int");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void indoorDetect() {
        VLog.d(TAG, "indoorDetect: " + this.mIsIndoorDetecting, true);
        if (this.mConfig == null || !this.mConfig.getIsEnableWeakSigSceneDetect()) {
            if (DBG) {
                VLog.d(TAG, "indoorDetect WeakSigSceneDetect disabled");
                return;
            }
            return;
        }
        if (!this.mIsNavigating) {
            VLog.d(TAG, "indoorDetect not navigating, skip");
            if (this.mHandler != null) {
                this.mHandler.removeMessages(118);
                this.mHandler.removeMessages(119);
                this.mHandler.removeMessages(120);
                return;
            }
            return;
        }
        if (this.mHandler != null && !this.mHandler.hasMessages(118) && !this.mIsIndoorDetecting) {
            VLog.d(TAG, "indoorDetect detecting...");
            this.mLastIndoorDetectStartTime = SystemClock.elapsedRealtime();
            this.mIsIndoorDetecting = true;
            this.mIndoorCheckCnt = 0;
            this.mIndoorCheckMoveCnt = 0;
            this.mLastNlpLocationForIndoor = null;
            this.mHandler.sendEmptyMessage(118);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void indoorDetectWithWifiGps() {
        if (this.mLastMoreThanStrongCn0TimeMs == 0 || this.mLastMoreThanStrongCn0TimeMs == this.mLastStartNavigationTimeMs || this.mLastMoreThanMaxWifiNumTimeMs == 0 || this.mLastMoreThanMaxWifiNumTimeMs == this.mLastStartNavigationTimeMs || this.mLastLowerThanWeakCn0TimeMs == 0 || this.mLastLowerThanWeakCn0TimeMs == this.mLastStartNavigationTimeMs || this.mLastLowerThanMinWifiNumTimeMs == 0 || this.mLastLowerThanMinWifiNumTimeMs == this.mLastStartNavigationTimeMs) {
            if (DBG) {
                VLog.d(TAG, "indoorDetectWithWifiGps skip");
            }
        } else if (checkIndoor(true)) {
            if (this.mHandler != null) {
                this.mHandler.sendEmptyMessage(126);
            }
        } else if (checkIndoor(false) && this.mHandler != null && !this.mCurrIsGarageLight && this.mCurrIsOutdoorLight) {
            this.mHandler.sendEmptyMessage(127);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean checkIndoor(boolean isIndoor) {
        return isIndoor ? Math.abs(this.mLastLowerThanMinWifiNumTimeMs - this.mLastLowerThanWeakCn0TimeMs) <= VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL : Math.abs(this.mLastMoreThanMaxWifiNumTimeMs - this.mLastMoreThanStrongCn0TimeMs) <= VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL;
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

    /* JADX INFO: Access modifiers changed from: private */
    public void initAiDetection() {
        this.mHandler.removeMessages(121);
        this.mHandler.removeMessages(122);
        if (DBG) {
            VLog.d(TAG, "initAiDetect: mAiStatus: " + this.mAiStatus);
        }
        if (this.mAiStatus == -1) {
            VLog.d(TAG, "AieAbilityManager create and init");
            this.mAiStatus = 0;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startAiDetection() {
        if (DBG) {
            VLog.d(TAG, "startAiDetection: mAiStatus: " + this.mAiStatus);
        }
        this.mHandler.removeMessages(121);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Incorrect condition in loop: B:110:0x0368 */
    /* JADX WARN: Removed duplicated region for block: B:106:0x034c A[Catch: all -> 0x0476, TryCatch #3 {, blocks: (B:4:0x0003, B:6:0x0007, B:10:0x0012, B:16:0x0046, B:18:0x007e, B:19:0x008a, B:21:0x0090, B:23:0x0098, B:25:0x00ad, B:29:0x00c4, B:31:0x00cb, B:32:0x00d2, B:33:0x00df, B:35:0x00e8, B:36:0x00f6, B:40:0x0101, B:42:0x010a, B:45:0x0123, B:97:0x030d, B:47:0x0148, B:49:0x017e, B:52:0x0184, B:95:0x0304, B:53:0x018f, B:55:0x019b, B:57:0x01a7, B:59:0x01af, B:61:0x01bd, B:63:0x01cb, B:66:0x01dc, B:67:0x0207, B:70:0x0218, B:72:0x0246, B:75:0x0254, B:78:0x025a, B:79:0x027a, B:81:0x0288, B:84:0x0299, B:85:0x02c4, B:88:0x02ca, B:90:0x02ed, B:93:0x02f6, B:98:0x0313, B:100:0x0319, B:104:0x0346, B:106:0x034c, B:108:0x0355, B:109:0x0364, B:111:0x036a, B:114:0x0379, B:119:0x0386, B:121:0x039e, B:124:0x03a4, B:125:0x03c5, B:127:0x03cb, B:130:0x03d1, B:131:0x03f1, B:132:0x03f8, B:134:0x03fe, B:136:0x0404, B:139:0x040a, B:140:0x042a, B:142:0x0433, B:144:0x0437, B:147:0x0445, B:103:0x0327, B:28:0x00ba, B:15:0x0027, B:150:0x0466, B:152:0x046a), top: B:164:0x0003, inners: #0, #1, #2, #4 }] */
    /* JADX WARN: Removed duplicated region for block: B:107:0x0353  */
    /* JADX WARN: Removed duplicated region for block: B:111:0x036a A[Catch: all -> 0x0476, TryCatch #3 {, blocks: (B:4:0x0003, B:6:0x0007, B:10:0x0012, B:16:0x0046, B:18:0x007e, B:19:0x008a, B:21:0x0090, B:23:0x0098, B:25:0x00ad, B:29:0x00c4, B:31:0x00cb, B:32:0x00d2, B:33:0x00df, B:35:0x00e8, B:36:0x00f6, B:40:0x0101, B:42:0x010a, B:45:0x0123, B:97:0x030d, B:47:0x0148, B:49:0x017e, B:52:0x0184, B:95:0x0304, B:53:0x018f, B:55:0x019b, B:57:0x01a7, B:59:0x01af, B:61:0x01bd, B:63:0x01cb, B:66:0x01dc, B:67:0x0207, B:70:0x0218, B:72:0x0246, B:75:0x0254, B:78:0x025a, B:79:0x027a, B:81:0x0288, B:84:0x0299, B:85:0x02c4, B:88:0x02ca, B:90:0x02ed, B:93:0x02f6, B:98:0x0313, B:100:0x0319, B:104:0x0346, B:106:0x034c, B:108:0x0355, B:109:0x0364, B:111:0x036a, B:114:0x0379, B:119:0x0386, B:121:0x039e, B:124:0x03a4, B:125:0x03c5, B:127:0x03cb, B:130:0x03d1, B:131:0x03f1, B:132:0x03f8, B:134:0x03fe, B:136:0x0404, B:139:0x040a, B:140:0x042a, B:142:0x0433, B:144:0x0437, B:147:0x0445, B:103:0x0327, B:28:0x00ba, B:15:0x0027, B:150:0x0466, B:152:0x046a), top: B:164:0x0003, inners: #0, #1, #2, #4 }] */
    /* JADX WARN: Removed duplicated region for block: B:160:0x0437 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public synchronized void matchWeakSigEventEnv() {
        /*
            Method dump skipped, instructions count: 1145
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.location.scenedetect.VivoWeakSigSceneDetector.matchWeakSigEventEnv():void");
    }

    private StringBuilder logLogRec(StringBuilder inSb, String log, boolean loopLog) {
        StringBuilder sb = inSb;
        if (log == null) {
            return sb;
        }
        if (sb == null) {
            sb = new StringBuilder();
        }
        if (sb.length() + log.length() >= 536870911) {
            try {
                VLog.d(TAG, sb.toString(), loopLog);
            } catch (OutOfMemoryError e) {
            }
            sb = new StringBuilder();
        }
        try {
            sb.append(log);
        } catch (OutOfMemoryError e2) {
        }
        return sb;
    }

    class VivoSceneInfoCollectorHandler extends Handler {
        public VivoSceneInfoCollectorHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            int garageState;
            int minFixSvNum;
            int minFixSvNum2;
            float sunriseLightThreshold;
            float sunriseLightThreshold2;
            int stepDetectThreshold;
            float indoorCheckDistanceThreshold;
            int indoorCheckSuccTimes;
            int indoorCheckSuccTimes2;
            int i;
            boolean z;
            long now = SystemClock.elapsedRealtime();
            VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "message " + getMessageName(msg) + " received, now: " + now);
            synchronized (VivoWeakSigSceneDetector.sInstance) {
                garageState = VivoWeakSigSceneDetector.this.mGarageState;
            }
            long indoorCheckDelay = 10000;
            if (VivoWeakSigSceneDetector.this.mConfig == null) {
                minFixSvNum = 4;
                minFixSvNum2 = 50;
                sunriseLightThreshold = 400.0f;
                sunriseLightThreshold2 = 40.0f;
                stepDetectThreshold = 1;
                indoorCheckDistanceThreshold = 30.0f;
                indoorCheckSuccTimes = 1;
                indoorCheckSuccTimes2 = 3;
            } else {
                int indoorCheckTimes = VivoWeakSigSceneDetector.this.mConfig.getIndoorCheckTimes();
                int indoorCheckSuccTimes3 = VivoWeakSigSceneDetector.this.mConfig.getIndoorCheckSuccTimes();
                float indoorCheckDistanceThreshold2 = VivoWeakSigSceneDetector.this.mConfig.getIndoorCheckDistanceThreashold();
                int stepDetectThreshold2 = VivoWeakSigSceneDetector.this.mConfig.getStepDetectThreshold();
                float garageLightThreshold = VivoWeakSigSceneDetector.this.mConfig.getLightGarageThreshold();
                float sunriseLightThreshold3 = VivoWeakSigSceneDetector.this.mConfig.getLightSunriseThreshold();
                int lightCntThreshold = VivoWeakSigSceneDetector.this.mConfig.getLightCntThreshold();
                int minFixSvNum3 = VivoWeakSigSceneDetector.this.mConfig.getMinFixSvNum();
                minFixSvNum = minFixSvNum3;
                minFixSvNum2 = lightCntThreshold;
                sunriseLightThreshold = sunriseLightThreshold3;
                sunriseLightThreshold2 = garageLightThreshold;
                stepDetectThreshold = stepDetectThreshold2;
                indoorCheckDistanceThreshold = indoorCheckDistanceThreshold2;
                indoorCheckSuccTimes = indoorCheckSuccTimes3;
                indoorCheckSuccTimes2 = indoorCheckTimes;
            }
            int indoorCheckTimes2 = msg.what;
            int minFixSvNum4 = minFixSvNum;
            int indoorCheckSuccTimes4 = indoorCheckSuccTimes;
            switch (indoorCheckTimes2) {
                case 101:
                    VivoWeakSigSceneDetector.this.startScan();
                    startStopCheck(now);
                    VivoWeakSigSceneDetector.this.initAiDetection();
                    VivoWeakSigSceneDetector.this.mCurrGarageLightCnt = 0;
                    VivoWeakSigSceneDetector.this.mCurrOutdoorLightCnt = 0;
                    VivoWeakSigSceneDetector.this.mCurrStep = 0;
                    VivoWeakSigSceneDetector.this.mLastStillStep = 0;
                    VivoWeakSigSceneDetector.this.mCurrMoveCnt = 0;
                    VivoWeakSigSceneDetector.this.mCurrActState = 0;
                    VivoWeakSigSceneDetector.this.mCurrEnv = 0;
                    VivoWeakSigSceneDetector.this.mLastActStateUpdateTimeMs = 0L;
                    VivoWeakSigSceneDetector.this.mLastNotGarageLightTimeMs = 0L;
                    VivoWeakSigSceneDetector.this.mLastNotGarageLightStartTimeMs = 0L;
                    VivoWeakSigSceneDetector.this.mLastStartGarageLightTimeMs = 0L;
                    VivoWeakSigSceneDetector.this.mLastOutdoorLightStartTimeMs = 0L;
                    VivoWeakSigSceneDetector.this.mAmdStatus = 1;
                    VivoWeakSigSceneDetector.this.mIsInTunnel = false;
                    VivoWeakSigSceneDetector.this.mOnMapWeakSig = false;
                    VivoWeakSigSceneDetector.this.mIsMoving = false;
                    VivoWeakSigSceneDetector.this.mCurrGpsDistanceGap = 0.0f;
                    VivoWeakSigSceneDetector.this.mCurrDistanceGap = 0.0f;
                    VivoWeakSigSceneDetector.this.mAppWeakEvents.clear();
                    VivoWeakSigSceneDetector.this.mSceneRecorder.clear();
                    VivoWeakSigSceneDetector.this.mHandler.removeMessages(107);
                    VivoWeakSigSceneDetector.this.mHandler.removeMessages(140);
                    VivoWeakSigSceneDetector.this.mHandler.sendEmptyMessageDelayed(107, 3000L);
                    VivoWeakSigSceneDetector.this.mHandler.sendEmptyMessageDelayed(105, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                    if (VivoWeakSigSceneDetector.DBG) {
                        VivoWeakSigSceneDetector.this.mHandler.sendEmptyMessage(143);
                    }
                    if (!VivoWeakSigSceneDetector.this.mHandler.hasMessages(121)) {
                        if (VivoWeakSigSceneDetector.DBG) {
                            VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "send MSG_AI_REGISTER");
                        }
                        VivoWeakSigSceneDetector.this.mHandler.sendEmptyMessage(121);
                    } else if (VivoWeakSigSceneDetector.DBG) {
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_AI_REGISTER already send");
                    }
                    if (VivoWeakSigSceneDetector.this.mVivoLocationForGarage != null) {
                        VivoWeakSigSceneDetector.this.mVivoLocationForGarage.addListener(VivoWeakSigSceneDetector.this.mGarageListener);
                    }
                    VivoWeakSigSceneDetector.this.mHandler.sendEmptyMessage(132);
                    if (VivoWeakSigSceneDetector.this.mTaskAppWeakSig == null) {
                        VivoWeakSigSceneDetector.this.mTaskAppWeakSig = TaskAppWeakSig.getInstance();
                    }
                    if (VivoWeakSigSceneDetector.this.mTaskAppWeakSig != null) {
                        VivoWeakSigSceneDetector.this.mTaskAppWeakSig.reportStartNavigating();
                        return;
                    }
                    return;
                case 102:
                    if (VivoWeakSigSceneDetector.this.mOnMapWeakSig) {
                        if (VivoWeakSigSceneDetector.this.mAppWeakEvents != null && !VivoWeakSigSceneDetector.this.mAppWeakEvents.isEmpty()) {
                            TaskAppWeakSig.AppWeakEvent event = (TaskAppWeakSig.AppWeakEvent) VivoWeakSigSceneDetector.this.mAppWeakEvents.get(VivoWeakSigSceneDetector.this.mAppWeakEvents.size() - 1);
                            event.stopWeakSig();
                        }
                        VivoWeakSigSceneDetector.this.mOnMapWeakSig = false;
                    }
                    VivoWeakSigSceneDetector.this.startScan();
                    startStopCheck(now);
                    VivoWeakSigSceneDetector.this.matchWeakSigEventEnv();
                    float minValidNavigationDistance = VivoWeakSigSceneDetector.this.mConfig != null ? VivoWeakSigSceneDetector.this.mConfig.getMinValidNavigationDistanceThreshold() : VivoWeakSigSceneDetector.MIN_VALID_NAVIGATION_DISTANCE_THRESHOLD;
                    boolean isOverValidNavigationDistance = false;
                    if (VivoWeakSigSceneDetector.this.mMaxDis <= minValidNavigationDistance) {
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_STOP_NAVI there was no enough moving distance in navigation: " + VivoWeakSigSceneDetector.this.mMaxDis + " min: " + minValidNavigationDistance);
                    } else {
                        isOverValidNavigationDistance = true;
                    }
                    if (isOverValidNavigationDistance) {
                        if (VivoWeakSigSceneDetector.this.mTaskAppWeakSig == null) {
                            VivoWeakSigSceneDetector.this.mTaskAppWeakSig = TaskAppWeakSig.getInstance();
                        }
                        if (VivoWeakSigSceneDetector.this.mTaskAppWeakSig != null) {
                            VivoWeakSigSceneDetector.this.mTaskAppWeakSig.reportWeakSigEvents(VivoWeakSigSceneDetector.this.mAppWeakEvents);
                        }
                    }
                    VivoWeakSigSceneDetector.this.mCurrGarageLightCnt = 0;
                    VivoWeakSigSceneDetector.this.mCurrOutdoorLightCnt = 0;
                    VivoWeakSigSceneDetector.this.mCurrActState = 0;
                    VivoWeakSigSceneDetector.this.mLastActStateUpdateTimeMs = 0L;
                    VivoWeakSigSceneDetector.this.mHandler.removeMessages(121);
                    VivoWeakSigSceneDetector.this.mHandler.removeMessages(132);
                    VivoWeakSigSceneDetector.this.mHandler.removeMessages(118);
                    VivoWeakSigSceneDetector.this.mHandler.removeMessages(119);
                    VivoWeakSigSceneDetector.this.mHandler.removeMessages(141);
                    VivoWeakSigSceneDetector.this.mHandler.removeMessages(143);
                    VivoWeakSigSceneDetector.this.mIsIndoorDetecting = false;
                    if (VivoWeakSigSceneDetector.this.mOutdoorMoveDetecting) {
                        stopOutdoorMoveDetect();
                    }
                    if (!VivoWeakSigSceneDetector.this.mHandler.hasMessages(122)) {
                        VivoWeakSigSceneDetector.this.mHandler.sendEmptyMessage(122);
                    }
                    if (VivoWeakSigSceneDetector.this.mVivoLocationForGarage != null) {
                        VivoWeakSigSceneDetector.this.mVivoLocationForGarage.removeListener(VivoWeakSigSceneDetector.this.mGarageListener);
                        return;
                    }
                    return;
                case 103:
                    if (VivoWeakSigSceneDetector.this.mSvOver0dBNum >= minFixSvNum4 && (VivoWeakSigSceneDetector.this.mCurrIsOutdoorLight || VivoWeakSigSceneDetector.this.mMeanTop4Cnr >= 28.0f)) {
                        updateEnv(3, now);
                        VivoWeakSigSceneDetector.this.mHandler.removeMessages(105);
                        VivoWeakSigSceneDetector.this.mHandler.sendEmptyMessageDelayed(105, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                    }
                    if (VivoWeakSigSceneDetector.this.mSvOver0dBNum < minFixSvNum4 && VivoWeakSigSceneDetector.this.mCurrIsGarageLight && !VivoWeakSigSceneDetector.this.mIsInTunnel && VivoWeakSigSceneDetector.this.mCurrEnv != 4) {
                        VivoWeakSigSceneDetector.this.indoorDetect();
                        return;
                    }
                    return;
                case 104:
                    if (VivoWeakSigSceneDetector.this.mHandler != null) {
                        VivoWeakSigSceneDetector.this.mHandler.removeMessages(107);
                        VivoWeakSigSceneDetector.this.mHandler.sendEmptyMessageDelayed(107, 3000L);
                    }
                    if (VivoWeakSigSceneDetector.this.mOnMapWeakSig && VivoWeakSigSceneDetector.this.mHandler != null) {
                        VivoWeakSigSceneDetector.this.mHandler.removeMessages(145);
                        VivoWeakSigSceneDetector.this.mHandler.sendEmptyMessageDelayed(145, 3000L);
                        return;
                    }
                    return;
                case 105:
                    VivoWeakSigSceneDetector.this.mHandler.removeMessages(105);
                    break;
                case 106:
                case 107:
                    break;
                case 108:
                    VivoWeakSigSceneDetector.this.startScan();
                    boolean isTunnel = msg.arg1 == 1;
                    boolean isNetworkTrace = msg.arg2 == 1;
                    if (VivoWeakSigSceneDetector.this.mOnMapWeakSig) {
                        if (!VivoWeakSigSceneDetector.this.mAppWeakEvents.isEmpty()) {
                            TaskAppWeakSig.AppWeakEvent currWeakEvent = (TaskAppWeakSig.AppWeakEvent) VivoWeakSigSceneDetector.this.mAppWeakEvents.get(VivoWeakSigSceneDetector.this.mAppWeakEvents.size() - 1);
                            currWeakEvent.setNetworkTrace(isNetworkTrace);
                            if (VivoWeakSigSceneDetector.DBG) {
                                VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_AMAP_WEAK_SIG update networkTrace: " + currWeakEvent);
                            }
                        }
                    } else {
                        VivoWeakSigSceneDetector.this.mOnMapWeakSig = true;
                        boolean inDetectTime = isInDetectTime();
                        int scene = VivoWeakSigSceneDetector.this.mCurrEnv;
                        Location loc = VivoWeakSigSceneDetector.this.mLastLocation;
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_AMAP_WEAK_SIG report Cloud Diagnostic: " + VivoWeakSigSceneDetector.getEnvName(VivoWeakSigSceneDetector.this.mCurrEnv) + "  inDetectTime:" + inDetectTime);
                        boolean enableCloudDiagnostic = VivoWeakSigSceneDetector.this.mConfig == null || VivoWeakSigSceneDetector.this.mConfig.getIsEnableCloudDiagnostic();
                        if (VivoWeakSigSceneDetector.this.mDiagnoster != null && enableCloudDiagnostic && isAfterDiagnosticReportTimeGap(now)) {
                            if (!inDetectTime || (inDetectTime && VivoWeakSigSceneDetector.this.mCurrEnv == 3)) {
                                VivoWeakSigSceneDetector.this.mLastDiagnosticReportTime = now;
                                VivoWeakSigSceneDetector.this.mDiagnoster.addKeyValue("mapType", VivoWeakSigSceneDetector.MAP_AMAP);
                                VivoWeakSigSceneDetector.this.mDiagnoster.addKeyValue("scene", String.valueOf(scene));
                                VivoWeakSigSceneDetector.this.mDiagnoster.addKeyValue("inDetectTime", String.valueOf(inDetectTime));
                                if (loc != null) {
                                    VivoWeakSigSceneDetector.this.mDiagnoster.addKeyValue("lastLat", String.valueOf(loc.getLatitude()));
                                    VivoWeakSigSceneDetector.this.mDiagnoster.addKeyValue("lastLon", String.valueOf(loc.getLongitude()));
                                }
                                StringBuffer sb = new StringBuffer();
                                sb.append("APP GNSS WEAK:").append(VivoWeakSigSceneDetector.MAP_AMAP).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(scene).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(inDetectTime).append("\n").append(VivoWeakSigSceneDetector.VLog.getStackTraceString(new Throwable()));
                                if (!VivoWeakSigSceneDetector.this.mHandler.hasMessages(142)) {
                                    long cloudDiagnosticDelay = VivoWeakSigSceneDetector.this.mConfig != null ? VivoWeakSigSceneDetector.this.mConfig.getReportCloudDiagnosticDelay() : 600000L;
                                    VivoWeakSigSceneDetector.this.mHandler.sendMessageDelayed(Message.obtain(VivoWeakSigSceneDetector.this.mHandler, 142, 0, 0, sb.toString()), cloudDiagnosticDelay);
                                }
                            }
                        }
                        boolean isValidDetectLight = VivoWeakSigSceneDetector.this.mLastOutdoorLightStartTimeMs > 0;
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_AMAP_WEAK_SIG has been OUTDOOR light: " + isValidDetectLight);
                        if (isValidDetectLight && (inDetectTime || VivoWeakSigSceneDetector.this.mIgnoreDetectTime)) {
                            if (VivoWeakSigSceneDetector.this.mAppWeakEvents == null) {
                                VivoWeakSigSceneDetector.this.mAppWeakEvents = new CopyOnWriteArrayList();
                            }
                            VivoWeakSigSceneDetector.this.mAppWeakEvents.add(new TaskAppWeakSig.AppWeakEvent(VivoWeakSigSceneDetector.MAP_AMAP, loc != null ? loc.getLongitude() : -1.0d, loc != null ? loc.getLatitude() : -1.0d, isNetworkTrace));
                            VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_AMAP_WEAK_SIG add new AppWeakEvent:" + VivoWeakSigSceneDetector.this.mAppWeakEvents.get(VivoWeakSigSceneDetector.this.mAppWeakEvents.size() - 1));
                            VivoWeakSigSceneDetector.this.toastLog("添加新信号弱事件");
                            if (VivoWeakSigSceneDetector.this.mOutdoorMoveDetecting) {
                                stopOutdoorMoveDetect();
                            }
                            if (!VivoWeakSigSceneDetector.this.mOutdoorMoveDetecting && VivoWeakSigSceneDetector.this.mLm != null) {
                                VivoWeakSigSceneDetector.this.mOutdoorMoveLocations.clear();
                                VivoWeakSigSceneDetector.this.mOutdoorMoveCnt = 0;
                                VivoWeakSigSceneDetector.this.mLm.requestLocationUpdates("passive", 0L, 0.0f, VivoWeakSigSceneDetector.this.mOutdoorMoveLocationListener);
                                VivoWeakSigSceneDetector.this.mOutdoorMoveDetecting = true;
                                VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_AMAP_WEAK_SIG start outdoor move detection");
                            }
                        }
                    }
                    VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_AMAP_WEAK_SIG isTunnel: " + isTunnel + "  isNetworkTrace: " + isNetworkTrace);
                    if (isTunnel) {
                        VivoWeakSigSceneDetector.this.mIsInTunnel = true;
                        updateEnv(1, VivoWeakSigSceneDetector.this.mLastNotGarageLightTimeMs);
                        return;
                    }
                    if (!isNetworkTrace) {
                        if (VivoWeakSigSceneDetector.this.mSvOver0dBNum <= 0) {
                            if ((now - VivoWeakSigSceneDetector.this.mLastDrivingTimeMs <= 30 && VivoWeakSigSceneDetector.this.mLastDrivingTimeMs != 0 && VivoWeakSigSceneDetector.this.mCurrLightLux >= sunriseLightThreshold) || VivoWeakSigSceneDetector.isDriving(VivoWeakSigSceneDetector.this.mCurrActState, VivoWeakSigSceneDetector.this.mActDetectMode)) {
                                return;
                            }
                        } else {
                            return;
                        }
                    }
                    if (VivoWeakSigSceneDetector.isDriving(VivoWeakSigSceneDetector.this.mCurrActState, VivoWeakSigSceneDetector.this.mActDetectMode) && (garageState == 0 || garageState == 1 || VivoWeakSigSceneDetector.this.mCurrEnv == 2)) {
                        return;
                    }
                    VivoWeakSigSceneDetector.this.indoorDetect();
                    VivoWeakSigSceneDetector.this.mHandler.sendEmptyMessageDelayed(117, 40000L);
                    return;
                case 109:
                    VivoWeakSigSceneDetector.this.mHandler.sendMessage(Message.obtain(VivoWeakSigSceneDetector.this.mHandler, 129, 0, 0, Long.valueOf(now)));
                    return;
                case 110:
                case 111:
                default:
                    VivoWeakSigSceneDetector.VLog.e(VivoWeakSigSceneDetector.TAG, "unknown msg " + msg.what);
                    return;
                case 112:
                    return;
                case 113:
                    return;
                case 114:
                    return;
                case 115:
                    synchronized (VivoWeakSigSceneDetector.sInstance) {
                        if (VivoWeakSigSceneDetector.this.checkIndoor(true)) {
                            VivoWeakSigSceneDetector.this.mGarageState = 2;
                        } else {
                            VivoWeakSigSceneDetector.this.mHandler.sendEmptyMessage(116);
                        }
                    }
                    return;
                case 116:
                    synchronized (VivoWeakSigSceneDetector.sInstance) {
                        VivoWeakSigSceneDetector.this.mGarageState = -1;
                    }
                    return;
                case 117:
                    if (!VivoWeakSigSceneDetector.this.mHandler.hasMessages(123)) {
                        if (VivoWeakSigSceneDetector.this.mLastSvOver0dBTimeMs + 40000 < now && VivoWeakSigSceneDetector.this.mCurrEnv != 3 && VivoWeakSigSceneDetector.this.mCurrLightLux < sunriseLightThreshold) {
                            if ((VivoWeakSigSceneDetector.this.mLastIndoorTime + 40000 >= now && VivoWeakSigSceneDetector.this.mLastIndoorTime > VivoWeakSigSceneDetector.this.mLastInGarageTime) || VivoWeakSigSceneDetector.this.mCurrEnv == 2) {
                                if (VivoWeakSigSceneDetector.DBG) {
                                    VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_AMAP_WEAK_SIG_CHECK, indoor");
                                }
                                if (VivoWeakSigSceneDetector.isDriving(VivoWeakSigSceneDetector.this.mCurrActState, VivoWeakSigSceneDetector.this.mActDetectMode) || ((VivoWeakSigSceneDetector.isStill(VivoWeakSigSceneDetector.this.mCurrActState, VivoWeakSigSceneDetector.this.mActDetectMode) || VivoWeakSigSceneDetector.this.mCurrActState == 5 || VivoWeakSigSceneDetector.this.mCurrActState == 2) && VivoWeakSigSceneDetector.this.mCurrWifiCacheNum <= 5)) {
                                    if (VivoWeakSigSceneDetector.DBG) {
                                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "indoor but driving or in few wifi env");
                                    }
                                } else {
                                    return;
                                }
                            }
                            if (VivoWeakSigSceneDetector.this.mLastInGarageTime + 40000 < now && VivoWeakSigSceneDetector.this.mCurrEnv != 4 && VivoWeakSigSceneDetector.this.mLastInGarageTime <= VivoWeakSigSceneDetector.this.mLastOutGarageTime) {
                                if (VivoWeakSigSceneDetector.this.mLastOutGarageTime + 40000 >= now || VivoWeakSigSceneDetector.this.mCurrEnv == 4) {
                                    if (VivoWeakSigSceneDetector.DBG) {
                                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_AMAP_WEAK_SIG_CHECK, out garage (1)");
                                        return;
                                    }
                                    return;
                                } else {
                                    if (VivoWeakSigSceneDetector.this.mLastOutGarageTime != 0) {
                                        long unused = VivoWeakSigSceneDetector.this.mLastOutGarageTime;
                                        long unused2 = VivoWeakSigSceneDetector.this.mLastInGarageTime;
                                        return;
                                    }
                                    return;
                                }
                            }
                            if (VivoWeakSigSceneDetector.DBG) {
                                VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_AMAP_WEAK_SIG_CHECK, in garage");
                                return;
                            }
                            return;
                        }
                        if (VivoWeakSigSceneDetector.DBG) {
                            VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_AMAP_WEAK_SIG_CHECK, outdoor");
                            return;
                        }
                        return;
                    }
                    VivoWeakSigSceneDetector.this.mHandler.removeMessages(123);
                    if (VivoWeakSigSceneDetector.DBG) {
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "receiving a new send_gps_timeout while waiting for leaving garage exit delay check, ABNORMAL directly");
                        return;
                    }
                    return;
                case 118:
                    if (VivoWeakSigSceneDetector.this.mIndoorCheckCnt < indoorCheckSuccTimes2) {
                        if (VivoWeakSigSceneDetector.this.mCurrWifiCacheNum <= (VivoWeakSigSceneDetector.this.mConfig != null ? VivoWeakSigSceneDetector.this.mConfig.getMinWifiNum() : 5)) {
                            VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_INDOOR_DETECT_START no enough available wifi:" + VivoWeakSigSceneDetector.this.mCurrWifiCacheNum, true);
                            VivoWeakSigSceneDetector.this.mHandler.sendEmptyMessageDelayed(118, VivoWeakSigSceneDetector.this.mConfig != null ? VivoWeakSigSceneDetector.this.mConfig.getIndoorCheckDelay() : 10000L);
                            return;
                        }
                    }
                    if (!goOnIndoorDetect()) {
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_INDOOR_DETECT_START detect outdoor, skip", true);
                        initIndoorDetect();
                        return;
                    }
                    if (VivoWeakSigSceneDetector.this.mIndoorCheckMoveCnt > indoorCheckSuccTimes4) {
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_INDOOR_DETECT_START detect move, skip: " + VivoWeakSigSceneDetector.this.mIndoorCheckMoveCnt, true);
                        initIndoorDetect();
                        return;
                    }
                    int possibleMaxMoveCnt = (indoorCheckSuccTimes2 - VivoWeakSigSceneDetector.this.mIndoorCheckCnt) + VivoWeakSigSceneDetector.this.mIndoorCheckMoveCnt;
                    if (possibleMaxMoveCnt <= indoorCheckSuccTimes4) {
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_INDOOR_DETECT_START it is impossible move: " + possibleMaxMoveCnt, true);
                        VivoWeakSigSceneDetector.this.toastLog("MSG_INDOOR_DETECT_START it is impossible move: " + possibleMaxMoveCnt);
                        initIndoorDetect();
                        if (VivoWeakSigSceneDetector.this.mHandler != null) {
                            VivoWeakSigSceneDetector.this.mHandler.removeMessages(118);
                            VivoWeakSigSceneDetector.this.mHandler.sendMessage(Message.obtain(VivoWeakSigSceneDetector.this.mHandler, 129, 0, 0, Long.valueOf(VivoWeakSigSceneDetector.this.mLastIndoorDetectStartTime)));
                            return;
                        }
                        return;
                    }
                    if (VivoWeakSigSceneDetector.this.mIndoorCheckCnt < indoorCheckSuccTimes2) {
                        if (VivoWeakSigSceneDetector.this.mLm != null) {
                            VivoWeakSigSceneDetector.this.mLm.requestLocationUpdates("network", 0L, 0.0f, VivoWeakSigSceneDetector.this.mIndoorDetectLocationListener);
                        }
                        VivoWeakSigSceneDetector.this.mHandler.removeMessages(120);
                        VivoWeakSigSceneDetector.this.mHandler.sendEmptyMessageDelayed(120, VivoWeakSigSceneDetector.this.mConfig != null ? VivoWeakSigSceneDetector.this.mConfig.getIndoorCheckTimeout() : VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                        return;
                    }
                    initIndoorDetect();
                    if (VivoWeakSigSceneDetector.this.mIndoorCheckMoveCnt <= indoorCheckSuccTimes4) {
                        VivoWeakSigSceneDetector.this.mHandler.sendMessage(Message.obtain(VivoWeakSigSceneDetector.this.mHandler, 129, 0, 0, Long.valueOf(VivoWeakSigSceneDetector.this.mLastIndoorDetectStartTime)));
                        return;
                    }
                    return;
                case 119:
                    float indoorCheckDistanceThreshold3 = indoorCheckDistanceThreshold;
                    if (VivoWeakSigSceneDetector.this.mLm != null) {
                        VivoWeakSigSceneDetector.this.mLm.removeUpdates(VivoWeakSigSceneDetector.this.mIndoorDetectLocationListener);
                    }
                    VivoWeakSigSceneDetector.this.mHandler.removeMessages(120);
                    Location loc2 = (Location) msg.obj;
                    if (loc2 == null || VivoWeakSigSceneDetector.this.checkCellLocation(loc2.getExtras())) {
                        long indoorCheckDelay2 = 10000;
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_INDOOR_DETECT_LOC loc failed or receive a cell position");
                        VivoWeakSigSceneDetector.this.toastLog("空位置或基站位置，本次重新定位检测");
                        VivoWeakSigSceneDetector.this.mHandler.removeMessages(118);
                        VivoWeakSigSceneDetector.this.mHandler.sendEmptyMessageDelayed(118, 1000L);
                        return;
                    }
                    VivoWeakSigSceneDetector.this.updateLastLocation(loc2);
                    if (VivoWeakSigSceneDetector.this.mLastNlpLocationForIndoor == null) {
                        VivoWeakSigSceneDetector.this.mLastNlpLocationForIndoor = loc2;
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_INDOOR_DETECT_LOC: the first loc: " + loc2);
                        i = 1;
                    } else {
                        float curr = VivoWeakSigSceneDetector.this.mLastNlpLocationForIndoor.distanceTo(loc2);
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_INDOOR_DETECT_LOC: curr: " + curr + "  over threshold: " + String.valueOf(curr > indoorCheckDistanceThreshold3));
                        if (curr <= indoorCheckDistanceThreshold3) {
                            i = 1;
                        } else {
                            i = 1;
                            VivoWeakSigSceneDetector.this.mIndoorCheckMoveCnt++;
                        }
                    }
                    VivoWeakSigSceneDetector.this.mIndoorCheckCnt += i;
                    VivoWeakSigSceneDetector.this.mHandler.removeMessages(118);
                    if (VivoWeakSigSceneDetector.this.mIndoorCheckCnt >= indoorCheckSuccTimes2) {
                        VivoWeakSigSceneDetector.this.mHandler.sendEmptyMessage(118);
                        return;
                    } else {
                        VivoWeakSigSceneDetector.this.mHandler.sendEmptyMessageDelayed(118, 10000L);
                        return;
                    }
                case 120:
                    if (VivoWeakSigSceneDetector.this.mLm != null) {
                        VivoWeakSigSceneDetector.this.mLm.removeUpdates(VivoWeakSigSceneDetector.this.mIndoorDetectLocationListener);
                    }
                    VivoWeakSigSceneDetector.this.mHandler.removeMessages(118);
                    VivoWeakSigSceneDetector.this.mHandler.sendEmptyMessage(118);
                    return;
                case 121:
                    VivoWeakSigSceneDetector.this.startAiDetection();
                    return;
                case 122:
                    if (VivoWeakSigSceneDetector.DBG) {
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "unregister AbilityManager, mAiStatus:" + VivoWeakSigSceneDetector.this.mAiStatus);
                    }
                    VivoWeakSigSceneDetector.this.mHandler.removeMessages(139);
                    return;
                case 123:
                    VivoWeakSigSceneDetector.this.mHandler.removeMessages(124);
                    updateEnv(3, now);
                    return;
                case 124:
                    updateEnv(3, now);
                    return;
                case 125:
                    VivoWeakSigSceneDetector.this.mLastAiDetectElapsedRealtimeMs = SystemClock.elapsedRealtime();
                    VivoWeakSigSceneDetector.this.mLastAiDetectSystemTimeMs = System.currentTimeMillis();
                    VivoWeakSigSceneDetector.this.mLastOutGarageTime = VivoWeakSigSceneDetector.this.mLastAiDetectElapsedRealtimeMs;
                    if (VivoWeakSigSceneDetector.this.mCurrIsGarageLight && !VivoWeakSigSceneDetector.this.mIsInTunnel) {
                        updateEnv(4, now);
                    } else {
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "not garage light or in tunnel");
                    }
                    VivoWeakSigSceneDetector.this.mGarageState = 2;
                    recheckGarage();
                    return;
                case 126:
                    VivoWeakSigSceneDetector.this.indoorDetect();
                    return;
                case 127:
                    updateEnv(3, now);
                    return;
                case 128:
                    VivoWeakSigSceneDetector.this.mGarageState = ((Integer) msg.obj).intValue();
                    if (VivoWeakSigSceneDetector.DBG) {
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_UPDATE_GARAGE_STATE: " + VivoWeakSigSceneDetector.this.mGarageState);
                    }
                    switch (msg.arg1) {
                        case -1:
                            updateEnv(3, now);
                            return;
                        case 0:
                        case 1:
                            VivoWeakSigSceneDetector.this.mLastInGarageTime = now;
                            updateEnv(4, now);
                            return;
                        case 2:
                            VivoWeakSigSceneDetector.this.mLastOutGarageTime = now;
                            updateEnv(4, now);
                            recheckGarage();
                            return;
                        default:
                            VivoWeakSigSceneDetector.VLog.e(VivoWeakSigSceneDetector.TAG, "unknwon arg " + msg.arg1);
                            return;
                    }
                case 129:
                    long timeStamp = ((Long) msg.obj).longValue();
                    if (VivoWeakSigSceneDetector.this.mCurrIsGarageLight) {
                        timeStamp = Math.min(timeStamp, VivoWeakSigSceneDetector.this.mLastNotGarageLightTimeMs);
                    }
                    VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_UPDATE_INDOOR timeStamp: " + timeStamp);
                    if (!VivoWeakSigSceneDetector.isDriving(VivoWeakSigSceneDetector.this.mCurrActState, VivoWeakSigSceneDetector.this.mActDetectMode) || VivoWeakSigSceneDetector.this.mCurrLightLux > sunriseLightThreshold2 || VivoWeakSigSceneDetector.this.mIsInTunnel) {
                        if (!VivoWeakSigSceneDetector.isStill(VivoWeakSigSceneDetector.this.mCurrActState, VivoWeakSigSceneDetector.this.mActDetectMode) || VivoWeakSigSceneDetector.this.mIsInTunnel || ((VivoWeakSigSceneDetector.this.mCurrWifiCacheNum > 5 || now - VivoWeakSigSceneDetector.this.mLastDrivingTimeMs > 600000 || VivoWeakSigSceneDetector.this.mLastDrivingTimeMs == 0 || VivoWeakSigSceneDetector.this.mLastInGarageTime <= VivoWeakSigSceneDetector.this.mLastOutGarageTime || VivoWeakSigSceneDetector.this.mLastOutGarageTime == 0) && ((now - VivoWeakSigSceneDetector.this.mLastDrivingTimeMs > 60000 || VivoWeakSigSceneDetector.this.mLastDrivingTimeMs == 0 || !VivoWeakSigSceneDetector.this.mCurrIsGarageLight) && (!VivoWeakSigSceneDetector.this.mCurrIsGarageLight || VivoWeakSigSceneDetector.this.mLastAmapScene != 5)))) {
                            if (now - VivoWeakSigSceneDetector.this.mLastDrivingTimeMs <= 600000 && VivoWeakSigSceneDetector.this.mLastDrivingTimeMs != 0 && (((now - VivoWeakSigSceneDetector.this.mLastSvOver0dBTimeMs <= 40000 && VivoWeakSigSceneDetector.this.mLastSvOver0dBTimeMs != 0) || VivoWeakSigSceneDetector.this.mCurrLightLux >= sunriseLightThreshold) && !VivoWeakSigSceneDetector.this.mIsInTunnel)) {
                                updateEnv(3, timeStamp);
                                return;
                            } else {
                                VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_UPDATE_INDOOR  no match scene");
                                return;
                            }
                        }
                        updateEnv(4, timeStamp);
                        if (now - VivoWeakSigSceneDetector.this.mLastInGarageTime > 180000) {
                            VivoWeakSigSceneDetector.this.mLastInGarageTime = now;
                            return;
                        }
                        return;
                    }
                    updateEnv(4, timeStamp);
                    if (now - VivoWeakSigSceneDetector.this.mLastInGarageTime > 180000) {
                        VivoWeakSigSceneDetector.this.mLastInGarageTime = now;
                        return;
                    }
                    return;
                case 130:
                    int newARAct = ((Integer) msg.obj).intValue();
                    VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_UPDATE_AR_ACT_STATE curr:" + VivoWeakSigSceneDetector.this.mCurrActState + "  new:" + newARAct);
                    if (newARAct != VivoWeakSigSceneDetector.this.mCurrActState) {
                        VivoWeakSigSceneDetector.this.mLastActState = VivoWeakSigSceneDetector.this.mCurrActState;
                        VivoWeakSigSceneDetector.this.mCurrActState = newARAct;
                        VivoWeakSigSceneDetector.this.mLastActStateUpdateTimeMs = now;
                    }
                    if (VivoWeakSigSceneDetector.isDriving(VivoWeakSigSceneDetector.this.mCurrActState, VivoWeakSigSceneDetector.this.mActDetectMode)) {
                        VivoWeakSigSceneDetector.this.mLastDrivingTimeMs = now;
                    }
                    if (VivoWeakSigSceneDetector.isDriving(VivoWeakSigSceneDetector.this.mLastActState, VivoWeakSigSceneDetector.this.mActDetectMode) && !VivoWeakSigSceneDetector.isDriving(VivoWeakSigSceneDetector.this.mCurrActState, VivoWeakSigSceneDetector.this.mActDetectMode)) {
                        VivoWeakSigSceneDetector.this.mLastDrivingTimeMs = Math.max(now - 1000, VivoWeakSigSceneDetector.this.mLastDrivingTimeMs);
                        return;
                    }
                    return;
                case 131:
                    VivoWeakSigSceneDetector.this.mCurrLightLux = ((Float) msg.obj).floatValue();
                    if (VivoWeakSigSceneDetector.this.mCurrLightLux <= sunriseLightThreshold2) {
                        if (VivoWeakSigSceneDetector.this.mCurrGarageLightCnt <= minFixSvNum2) {
                            VivoWeakSigSceneDetector.this.mCurrGarageLightCnt++;
                        }
                    } else if (VivoWeakSigSceneDetector.this.mCurrGarageLightCnt > 0) {
                        if (VivoWeakSigSceneDetector.this.mCurrGarageLightCnt >= minFixSvNum2) {
                            VivoWeakSigSceneDetector.this.mCurrGarageLightCnt = minFixSvNum2;
                        }
                        VivoWeakSigSceneDetector.this.mCurrGarageLightCnt--;
                    }
                    if (VivoWeakSigSceneDetector.this.mCurrGarageLightCnt == minFixSvNum2) {
                        if (!VivoWeakSigSceneDetector.DBG) {
                            z = true;
                        } else {
                            z = true;
                            VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_UPDATE_LIGHT_STATE light trigger indoorDetect", true);
                        }
                        VivoWeakSigSceneDetector.this.mCurrIsGarageLight = z;
                        VivoWeakSigSceneDetector.this.mCurrIsOutdoorLight = false;
                        VivoWeakSigSceneDetector.this.mLastStartGarageLightTimeMs = now;
                        VivoWeakSigSceneDetector.this.indoorDetect();
                    }
                    if (VivoWeakSigSceneDetector.this.mCurrGarageLightCnt == 0) {
                        if (VivoWeakSigSceneDetector.this.mCurrIsGarageLight) {
                            VivoWeakSigSceneDetector.this.mLastNotGarageLightStartTimeMs = now;
                        }
                        VivoWeakSigSceneDetector.this.mCurrIsGarageLight = false;
                    }
                    if (VivoWeakSigSceneDetector.this.mCurrLightLux >= sunriseLightThreshold2) {
                        VivoWeakSigSceneDetector.this.mLastNotGarageLightTimeMs = now;
                    }
                    if (VivoWeakSigSceneDetector.this.mCurrLightLux >= sunriseLightThreshold) {
                        if (VivoWeakSigSceneDetector.this.mCurrOutdoorLightCnt <= minFixSvNum2) {
                            VivoWeakSigSceneDetector.this.mCurrOutdoorLightCnt++;
                        }
                    } else if (VivoWeakSigSceneDetector.this.mCurrOutdoorLightCnt > 0) {
                        if (VivoWeakSigSceneDetector.this.mCurrOutdoorLightCnt >= minFixSvNum2) {
                            VivoWeakSigSceneDetector.this.mCurrOutdoorLightCnt = minFixSvNum2;
                        }
                        VivoWeakSigSceneDetector.this.mCurrOutdoorLightCnt--;
                    }
                    if (VivoWeakSigSceneDetector.this.mCurrOutdoorLightCnt == minFixSvNum2) {
                        if (VivoWeakSigSceneDetector.DBG) {
                            VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_UPDATE_LIGHT_STATE light trigger outdoor detect", true);
                        }
                        if (VivoWeakSigSceneDetector.this.mCurrLightLux >= sunriseLightThreshold) {
                            if (VivoWeakSigSceneDetector.this.mCurrIsGarageLight) {
                                VivoWeakSigSceneDetector.this.mLastNotGarageLightStartTimeMs = now;
                            }
                            VivoWeakSigSceneDetector.this.mCurrIsGarageLight = false;
                            VivoWeakSigSceneDetector.this.mCurrIsOutdoorLight = true;
                            VivoWeakSigSceneDetector.this.mLastOutdoorLightStartTimeMs = now;
                            int total = VivoWeakSigSceneDetector.this.mSceneRecorder.size();
                            VivoWeakSigSceneDetector.this.mIsInTunnel = false;
                            if (VivoWeakSigSceneDetector.isDriving(VivoWeakSigSceneDetector.this.mCurrActState, VivoWeakSigSceneDetector.this.mActDetectMode) || (total - 1 >= 0 && ((SceneEvent) VivoWeakSigSceneDetector.this.mSceneRecorder.get(total - 1)).getScene().intValue() == 1)) {
                                updateEnv(3, now);
                            }
                            return;
                        }
                        return;
                    }
                    if (VivoWeakSigSceneDetector.this.mCurrOutdoorLightCnt == 0) {
                        VivoWeakSigSceneDetector.this.mCurrIsOutdoorLight = false;
                        return;
                    }
                    return;
                case 132:
                    VivoWeakSigSceneDetector.this.indoorDetect();
                    VivoWeakSigSceneDetector.this.mHandler.sendEmptyMessageDelayed(132, VivoWeakSigSceneDetector.this.mConfig != null ? VivoWeakSigSceneDetector.this.mConfig.getIndoorCheckTimerDelay() : 60000L);
                    return;
                case 133:
                    updateEnv(3, now);
                    VivoWeakSigSceneDetector.this.mIsInTunnel = false;
                    return;
                case 134:
                    VivoWeakSigSceneDetector.this.mLastAmdUpdateTimeMs = now;
                    int newAmdStatus = ((Integer) msg.obj).intValue();
                    if (VivoWeakSigSceneDetector.this.mAmdStatus == newAmdStatus) {
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_UPDATE_AMD status not change");
                        return;
                    }
                    VivoWeakSigSceneDetector.this.mAmdStatus = newAmdStatus;
                    VivoWeakSigSceneDetector.this.mIsMoving = VivoWeakSigSceneDetector.this.mAmdStatus == 2;
                    if (!VivoWeakSigSceneDetector.this.mIsMoving) {
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_UPDATE_AMD SENSOR_AMD_MOTIONLESS");
                        VivoWeakSigSceneDetector.this.mLastStillStep = VivoWeakSigSceneDetector.this.mCurrStep;
                        updateActModeAmdStatus(false, now);
                        return;
                    }
                    VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_UPDATE_AMD SENSOR_AMD_MOVE");
                    if (VivoWeakSigSceneDetector.this.mLastAmapScene == 5 && VivoWeakSigSceneDetector.this.mActDetectMode == 2 && (VivoWeakSigSceneDetector.this.mLastDrivingStepDetectTimeMs == 0 || now - VivoWeakSigSceneDetector.this.mLastDrivingStepDetectTimeMs > VivoWeakSigSceneDetector.MIN_DETECT_TIME_GAP)) {
                        updateActModeAmdStatus(true, now);
                        VivoWeakSigSceneDetector.this.mLastDrivingStepDetectTimeMs = now;
                        if (!VivoWeakSigSceneDetector.this.mHandler.hasMessages(136)) {
                            VivoWeakSigSceneDetector.this.mHandler.sendMessageDelayed(Message.obtain(VivoWeakSigSceneDetector.this.mHandler, 136, VivoWeakSigSceneDetector.this.mCurrStep, 0), VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                            VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_UPDATE_AMD -> MSG_DETECT_STEP");
                            return;
                        } else {
                            VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_UPDATE_AMD -> MSG_DETECT_STEP: already");
                            return;
                        }
                    }
                    return;
                case 135:
                    VivoWeakSigSceneDetector.this.mCurrStep++;
                    return;
                case 136:
                    int beforeStep = msg.arg1;
                    int gap = VivoWeakSigSceneDetector.this.mCurrStep - beforeStep;
                    VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_DETECT_STEP  gap:" + gap);
                    if (gap >= 0 && gap <= stepDetectThreshold) {
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_DETECT_STEP mAmdStatus:" + (VivoWeakSigSceneDetector.this.mAmdStatus == 2));
                        updateActModeAmdStatus(true, now);
                        return;
                    } else {
                        if (gap > stepDetectThreshold) {
                            VivoWeakSigSceneDetector.this.mLastActState = VivoWeakSigSceneDetector.this.mCurrActState;
                            VivoWeakSigSceneDetector.this.mLastActStateUpdateTimeMs = now;
                            VivoWeakSigSceneDetector.this.mCurrActState = 0;
                            return;
                        }
                        return;
                    }
                case 137:
                    if (!VivoWeakSigSceneDetector.this.mOnMapWeakSig) {
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_AMAP_GPS_RECOVER already recover, skip");
                    }
                    if (VivoWeakSigSceneDetector.this.mCurrIsOutdoorLight || VivoWeakSigSceneDetector.this.mSvOver0dBNum > 4) {
                        updateEnv(3, now);
                    } else {
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_AMAP_GPS_RECOVER not outdoor light or no enough SV to fix, not outdoor");
                    }
                    VivoWeakSigSceneDetector.this.mIsInTunnel = false;
                    VivoWeakSigSceneDetector.this.mOnMapWeakSig = false;
                    if (VivoWeakSigSceneDetector.this.mAppWeakEvents != null && !VivoWeakSigSceneDetector.this.mAppWeakEvents.isEmpty()) {
                        TaskAppWeakSig.AppWeakEvent event2 = (TaskAppWeakSig.AppWeakEvent) VivoWeakSigSceneDetector.this.mAppWeakEvents.get(VivoWeakSigSceneDetector.this.mAppWeakEvents.size() - 1);
                        event2.stopWeakSig();
                    }
                    if (VivoWeakSigSceneDetector.this.mOutdoorMoveDetecting) {
                        stopOutdoorMoveDetect();
                    }
                    VivoWeakSigSceneDetector.this.mHandler.removeMessages(145);
                    return;
                case 138:
                    int newVivoAct = ((Integer) msg.obj).intValue();
                    if (VivoWeakSigSceneDetector.DBG) {
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_UPDATE_VIVO_ACT_DETECT_STATE curr:" + VivoWeakSigSceneDetector.this.mCurrActState + "  new:" + newVivoAct);
                    }
                    if (newVivoAct != VivoWeakSigSceneDetector.this.mCurrActState) {
                        VivoWeakSigSceneDetector.this.mLastActState = VivoWeakSigSceneDetector.this.mCurrActState;
                        VivoWeakSigSceneDetector.this.mCurrActState = newVivoAct;
                        VivoWeakSigSceneDetector.this.mLastActStateUpdateTimeMs = now;
                    }
                    if (VivoWeakSigSceneDetector.isDriving(VivoWeakSigSceneDetector.this.mCurrActState, VivoWeakSigSceneDetector.this.mActDetectMode)) {
                        VivoWeakSigSceneDetector.this.mLastDrivingTimeMs = now;
                    }
                    if (VivoWeakSigSceneDetector.isDriving(VivoWeakSigSceneDetector.this.mLastActState, VivoWeakSigSceneDetector.this.mActDetectMode) && !VivoWeakSigSceneDetector.isDriving(VivoWeakSigSceneDetector.this.mCurrActState, VivoWeakSigSceneDetector.this.mActDetectMode)) {
                        VivoWeakSigSceneDetector.this.mLastDrivingTimeMs = Math.max(now - 1000, VivoWeakSigSceneDetector.this.mLastDrivingTimeMs);
                        return;
                    }
                    return;
                case 139:
                    return;
                case 140:
                    VivoWeakSigSceneDetector.this.updateNavigatingState(true);
                    return;
                case 141:
                    VivoWeakSigSceneDetector.this.updateNavigatingState(false);
                    return;
                case 142:
                    String str = (String) msg.obj;
                    VivoWeakSigSceneDetector.this.mDiagnoster.reportEvent(3, str);
                    VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_REPORT_CLOUD_DIAGNOSTIC report Cloud Diagnostic finish");
                    VivoWeakSigSceneDetector.this.toastLog("已触发上传云诊断");
                    return;
                case 143:
                    if (VivoWeakSigSceneDetector.DBG) {
                        VivoWeakSigSceneDetector.this.dumpInfo(true);
                        VivoWeakSigSceneDetector.this.mHandler.removeMessages(143);
                        VivoWeakSigSceneDetector.this.mHandler.sendEmptyMessageDelayed(143, 1000L);
                        return;
                    }
                    return;
                case 144:
                    Location outdoorMoveLoc = (Location) msg.obj;
                    if (outdoorMoveLoc == null || ("network".equals(outdoorMoveLoc.getProvider()) && VivoWeakSigSceneDetector.this.checkCellLocation(outdoorMoveLoc.getExtras()))) {
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_OUTDOOR_MOVE_LOC loc failed or receive a cell position");
                        VivoWeakSigSceneDetector.this.toastLog("空位置或基站位置，本次重新定位检测");
                        return;
                    }
                    if (VivoWeakSigSceneDetector.this.mOutdoorMoveLocations == null) {
                        VivoWeakSigSceneDetector.this.mOutdoorMoveLocations = new ArrayList();
                        VivoWeakSigSceneDetector.this.mOutdoorMoveCnt = 0;
                    }
                    VivoWeakSigSceneDetector.this.mOutdoorMoveLocations.add(outdoorMoveLoc);
                    if (VivoWeakSigSceneDetector.this.mOutdoorMoveLocations.size() > 1) {
                        float minOutDoorMoveDistance = VivoWeakSigSceneDetector.this.mConfig != null ? VivoWeakSigSceneDetector.this.mConfig.getOutdoorMoveDistanceThreshold() : VivoWeakSigSceneDetector.OUTDOOR_MOVE_DISTANCE_THRESHOLD;
                        int outdoorMoveCheckThreshold = VivoWeakSigSceneDetector.this.mConfig != null ? VivoWeakSigSceneDetector.this.mConfig.getOutdoorMoveCheckThreshold() : 3;
                        int i2 = 0;
                        while (true) {
                            long indoorCheckDelay3 = indoorCheckDelay;
                            if (i2 < VivoWeakSigSceneDetector.this.mOutdoorMoveLocations.size() - 1) {
                                Location currLoc = (Location) VivoWeakSigSceneDetector.this.mOutdoorMoveLocations.get(i2);
                                if (outdoorMoveLoc.distanceTo(currLoc) < minOutDoorMoveDistance) {
                                    i2++;
                                    indoorCheckDelay = indoorCheckDelay3;
                                } else {
                                    VivoWeakSigSceneDetector.this.mOutdoorMoveCnt++;
                                    if (VivoWeakSigSceneDetector.this.mOutdoorMoveCnt >= outdoorMoveCheckThreshold) {
                                        if (!VivoWeakSigSceneDetector.this.mAppWeakEvents.isEmpty()) {
                                            TaskAppWeakSig.AppWeakEvent currEvent = (TaskAppWeakSig.AppWeakEvent) VivoWeakSigSceneDetector.this.mAppWeakEvents.get(VivoWeakSigSceneDetector.this.mAppWeakEvents.size() - 1);
                                            currEvent.setHasOutdoorMove(true);
                                            if (VivoWeakSigSceneDetector.DBG) {
                                                VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_OUTDOOR_MOVE_LOC has outdoor move: " + currEvent, true);
                                            }
                                        }
                                        if (VivoWeakSigSceneDetector.this.mCurrEnv == 4 && !VivoWeakSigSceneDetector.this.mIsInTunnel) {
                                            if (VivoWeakSigSceneDetector.DBG) {
                                                VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "MSG_OUTDOOR_MOVE_LOC has outdoor move, exit GARAGE state", true);
                                            }
                                            updateEnv(3, now);
                                        }
                                        stopOutdoorMoveDetect();
                                        return;
                                    }
                                }
                            }
                        }
                        return;
                    }
                    return;
                case 145:
                    if (VivoWeakSigSceneDetector.this.mOnMapWeakSig) {
                        VivoWeakSigSceneDetector.this.mHandler.removeMessages(137);
                        VivoWeakSigSceneDetector.this.mHandler.sendEmptyMessage(137);
                        return;
                    }
                    return;
            }
            VivoWeakSigSceneDetector.this.startScan();
            VivoWeakSigSceneDetector.this.indoorDetect();
        }

        private void stopOutdoorMoveDetect() {
            if (VivoWeakSigSceneDetector.this.mLm != null) {
                VivoWeakSigSceneDetector.this.mLm.removeUpdates(VivoWeakSigSceneDetector.this.mOutdoorMoveLocationListener);
                VivoWeakSigSceneDetector.this.mOutdoorMoveDetecting = false;
                VivoWeakSigSceneDetector.this.mOutdoorMoveLocations.clear();
                VivoWeakSigSceneDetector.this.mOutdoorMoveCnt = 0;
                if (VivoWeakSigSceneDetector.DBG) {
                    VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "stopOutdoorMoveDetect");
                }
            }
        }

        private void updateActModeAmdStatus(boolean isDriving, long now) {
            if (VivoWeakSigSceneDetector.this.mLastAmapScene == 5 && VivoWeakSigSceneDetector.this.mActDetectMode == 2) {
                VivoWeakSigSceneDetector.this.mLastActState = VivoWeakSigSceneDetector.this.mCurrActState;
                VivoWeakSigSceneDetector.this.mLastActStateUpdateTimeMs = now;
                if (isDriving) {
                    VivoWeakSigSceneDetector.this.mCurrActState = 200;
                    VivoWeakSigSceneDetector.this.mLastDrivingTimeMs = now;
                    return;
                }
                VivoWeakSigSceneDetector.this.mLastStillStep = VivoWeakSigSceneDetector.this.mCurrStep;
                if (VivoWeakSigSceneDetector.isDriving(VivoWeakSigSceneDetector.this.mCurrActState, VivoWeakSigSceneDetector.this.mActDetectMode)) {
                    VivoWeakSigSceneDetector.this.mLastDrivingTimeMs = Math.max(now - 1000, VivoWeakSigSceneDetector.this.mLastDrivingTimeMs);
                }
                VivoWeakSigSceneDetector.this.mCurrActState = 201;
                VivoWeakSigSceneDetector.this.mHandler.removeMessages(136);
            }
        }

        private boolean isAfterDiagnosticReportTimeGap(long now) {
            long gap = now - VivoWeakSigSceneDetector.this.mLastDiagnosticReportTime;
            long minCloudDiagnosticTimeGap = 0;
            if (VivoWeakSigSceneDetector.this.mConfig != null) {
                minCloudDiagnosticTimeGap = VivoWeakSigSceneDetector.this.mConfig.getMinCloudDiagnosticTimeGap();
            }
            boolean res = gap > minCloudDiagnosticTimeGap;
            if (now <= minCloudDiagnosticTimeGap || VivoWeakSigSceneDetector.this.mLastDiagnosticReportTime == 0) {
                res = true;
            }
            VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "isAfterDiagnosticReportTimeGap:" + res);
            if (!res) {
                VivoWeakSigSceneDetector.this.toastLog(String.valueOf(minCloudDiagnosticTimeGap / 60000) + "分钟内上传过云诊断，跳过");
            }
            return res;
        }

        private boolean isInDetectTime() {
            int startHour = 8;
            int startMin = 0;
            int stopHour = 18;
            int stopMin = 0;
            if (VivoWeakSigSceneDetector.this.mConfig != null) {
                startHour = VivoWeakSigSceneDetector.this.mConfig.getStartDetectHour();
                startMin = VivoWeakSigSceneDetector.this.mConfig.getStartDetectMin();
                stopHour = VivoWeakSigSceneDetector.this.mConfig.getStopDetectHour();
                stopMin = VivoWeakSigSceneDetector.this.mConfig.getStopDetectMin();
            }
            return VivoSceneDetectUtil.isCurrentInTimeScope(startHour, startMin, stopHour, stopMin);
        }

        private boolean goOnIndoorDetect() {
            VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "goOnIndoorDetect mSvOver0dBNum:" + VivoWeakSigSceneDetector.this.mSvOver0dBNum + " mIsInTunnel:" + VivoWeakSigSceneDetector.this.mIsInTunnel + " mCurrIsGarageLight:" + VivoWeakSigSceneDetector.this.mCurrIsGarageLight);
            if (VivoWeakSigSceneDetector.this.mSvOver0dBNum >= (VivoWeakSigSceneDetector.this.mConfig != null ? VivoWeakSigSceneDetector.this.mConfig.getMinFixSvNum() : 4) || VivoWeakSigSceneDetector.this.mIsInTunnel) {
                return false;
            }
            return VivoWeakSigSceneDetector.this.mCurrIsGarageLight;
        }

        private void initIndoorDetect() {
            VivoWeakSigSceneDetector.this.mIndoorCheckCnt = 0;
            VivoWeakSigSceneDetector.this.mIndoorCheckMoveCnt = 0;
            VivoWeakSigSceneDetector.this.mIsIndoorDetecting = false;
            if (VivoWeakSigSceneDetector.this.mHandler != null) {
                VivoWeakSigSceneDetector.this.mHandler.removeMessages(118);
            }
        }

        private void updateEnv(int newEnv, long now) {
            if (VivoWeakSigSceneDetector.this.mCurrEnv == newEnv) {
                return;
            }
            long currT = SystemClock.elapsedRealtime();
            long gap = currT - now;
            VivoWeakSigSceneDetector.this.mLastEnv = VivoWeakSigSceneDetector.this.mCurrEnv;
            VivoWeakSigSceneDetector.this.mCurrEnv = newEnv;
            VivoWeakSigSceneDetector.this.mLastEnvUpdateTimeMs = now;
            SceneEvent last = null;
            int i = 1;
            if (VivoWeakSigSceneDetector.this.mSceneRecorder == null) {
                VivoWeakSigSceneDetector.VLog.e(VivoWeakSigSceneDetector.TAG, "updateEnv mSceneRecorder is null", true);
                return;
            }
            if (!VivoWeakSigSceneDetector.this.mSceneRecorder.isEmpty()) {
                last = (SceneEvent) VivoWeakSigSceneDetector.this.mSceneRecorder.get(VivoWeakSigSceneDetector.this.mSceneRecorder.size() - 1);
                VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "updateEnv last et:" + last.getElapsedRealtime(), true);
            }
            if (newEnv == 1) {
                boolean hasUpdate = false;
                int i2 = VivoWeakSigSceneDetector.this.mSceneRecorder.size() - 1;
                while (true) {
                    if (i2 < 0) {
                        break;
                    }
                    SceneEvent currScene = (SceneEvent) VivoWeakSigSceneDetector.this.mSceneRecorder.get(i2);
                    int oldScene = currScene.getScene().intValue();
                    if (oldScene != 3) {
                        currScene.setScene(i);
                        String tmp = "updateEnv update " + currScene + " From " + VivoWeakSigSceneDetector.getEnvName(oldScene) + " to TUNNEL";
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, tmp, true);
                        VivoWeakSigSceneDetector.this.toastLog(tmp);
                        i2--;
                        hasUpdate = true;
                        i = 1;
                    } else if (hasUpdate) {
                        return;
                    }
                }
            }
            if (last != null) {
                if (Math.abs(now - last.getElapsedRealtime().longValue()) <= (VivoWeakSigSceneDetector.this.mConfig != null ? VivoWeakSigSceneDetector.this.mConfig.getDetectExpandedTime() : VivoWeakSigSceneDetector.DETECT_EXPANDED_TIME)) {
                    last.setScene(newEnv);
                    if (VivoWeakSigSceneDetector.DBG) {
                        VivoWeakSigSceneDetector.this.dumpInfo();
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "updateEnv, last to " + VivoWeakSigSceneDetector.this.mCurrEnv, true);
                    }
                    VivoWeakSigSceneDetector.this.toastLog("updateEnv: last to " + VivoWeakSigSceneDetector.getEnvName(VivoWeakSigSceneDetector.this.mCurrEnv));
                    return;
                }
            }
            if (gap <= VivoBackupCommonUtil.RETRY_BIND_INTERVAL) {
                VivoWeakSigSceneDetector.this.mSceneRecorder.add(VivoWeakSigSceneDetector.this.new SceneEvent(Integer.valueOf(newEnv)));
                if (VivoWeakSigSceneDetector.DBG) {
                    VivoWeakSigSceneDetector.this.dumpInfo();
                    VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "updateEnv," + VivoWeakSigSceneDetector.this.mLastEnv + VivoWmsFoldUiUtil.COMMA_SEPARATOR + VivoWeakSigSceneDetector.this.mCurrEnv, true);
                    VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "Ignore time gap", true);
                }
            } else if (last == null || currT - gap > last.getElapsedRealtime().longValue()) {
                VivoWeakSigSceneDetector.this.mSceneRecorder.add(VivoWeakSigSceneDetector.this.new SceneEvent(Integer.valueOf(newEnv), gap));
                if (VivoWeakSigSceneDetector.DBG) {
                    VivoWeakSigSceneDetector.this.dumpInfo();
                    VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "updateEnv," + VivoWeakSigSceneDetector.this.mLastEnv + VivoWmsFoldUiUtil.COMMA_SEPARATOR + VivoWeakSigSceneDetector.this.mCurrEnv, true);
                    VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "Has time gap", true);
                }
            } else {
                last.setScene(newEnv);
                if (VivoWeakSigSceneDetector.DBG) {
                    VivoWeakSigSceneDetector.this.dumpInfo();
                    VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "updateEnv, last env from" + VivoWeakSigSceneDetector.this.mLastEnv + "to" + VivoWeakSigSceneDetector.this.mCurrEnv, true);
                }
            }
            VivoWeakSigSceneDetector.this.toastLog("updateEnv: " + VivoWeakSigSceneDetector.getEnvName(VivoWeakSigSceneDetector.this.mLastEnv) + " --> " + VivoWeakSigSceneDetector.getEnvName(VivoWeakSigSceneDetector.this.mCurrEnv));
        }

        private void startStopCheck(long now) {
            synchronized (VivoWeakSigSceneDetector.sInstance) {
                int i = VivoWeakSigSceneDetector.this.mGarageState;
            }
        }

        private void recheckGarage() {
            if (VivoWeakSigSceneDetector.this.mSceneRecorder == null || VivoWeakSigSceneDetector.this.mSceneRecorder.isEmpty()) {
                return;
            }
            if (VivoWeakSigSceneDetector.DBG) {
                VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "recheckGarage");
            }
            int idx = VivoWeakSigSceneDetector.this.mSceneRecorder.size() - 1;
            while (idx >= 0 && ((SceneEvent) VivoWeakSigSceneDetector.this.mSceneRecorder.get(idx)).getScene().intValue() == 3) {
                idx--;
            }
            long now = SystemClock.elapsedRealtime();
            while (idx >= 0) {
                SceneEvent curr = (SceneEvent) VivoWeakSigSceneDetector.this.mSceneRecorder.get(idx);
                long detectExpandedTime = VivoWeakSigSceneDetector.this.mConfig != null ? VivoWeakSigSceneDetector.this.mConfig.getDetectExpandedTime() : VivoWeakSigSceneDetector.DETECT_EXPANDED_TIME;
                if (curr.getScene().intValue() == 3 && now - curr.getElapsedRealtime().longValue() > detectExpandedTime) {
                    if (curr.getElapsedRealtime().longValue() < VivoWeakSigSceneDetector.this.mLastStartGarageLightTimeMs && !VivoWeakSigSceneDetector.this.mIsInTunnel && VivoWeakSigSceneDetector.this.mLastStartGarageLightTimeMs > VivoWeakSigSceneDetector.this.mLastNotGarageLightStartTimeMs && VivoWeakSigSceneDetector.this.mLastStartGarageLightTimeMs > VivoWeakSigSceneDetector.this.mLastFixAvailableStartTimeMs - detectExpandedTime) {
                        updateEnv(4, VivoWeakSigSceneDetector.this.mLastStartGarageLightTimeMs);
                        return;
                    }
                    return;
                }
                if (curr.getScene().intValue() != 4 && curr.getScene().intValue() != 1) {
                    if (VivoWeakSigSceneDetector.DBG) {
                        VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "recheckGarage update to garage, old: " + curr);
                    }
                    curr.setScene(4);
                }
                idx--;
            }
        }

        @Override // android.os.Handler
        public String getMessageName(Message msg) {
            switch (msg.what) {
                case 101:
                    return "MSG_START_NAVI";
                case 102:
                    return "MSG_STOP_NAVI";
                case 103:
                    return "MSG_SV_REPORT";
                case 104:
                    return "MSG_LOCATION_REPORT";
                case 105:
                    return "MSG_LOST_SV";
                case 106:
                    return "MSG_LOST_L1_SV";
                case 107:
                    return "MSG_LOST_LOC";
                case 108:
                    return "MSG_AMAP_WEAK_SIG";
                case 109:
                    return "MSG_AMAP_INDOOR";
                case 110:
                case 111:
                default:
                    return "";
                case 112:
                    return "MSG_STRONG_SIG_CHECK";
                case 113:
                    return "MSG_WEAK_SIG_CHECK";
                case 114:
                    return "MSG_NO_SIG_CHECK";
                case 115:
                    return "MSG_IS_EXITING_GARAGE";
                case 116:
                    return "MSG_IS_EXITED_GARAGE";
                case 117:
                    return "MSG_AMAP_WEAK_SIG_CHECK";
                case 118:
                    return "MSG_INDOOR_DETECT_START";
                case 119:
                    return "MSG_INDOOR_DETECT_LOC";
                case 120:
                    return "MSG_INDOOR_DETECT_TIMEOUT";
                case 121:
                    return "MSG_AI_REGISTER";
                case 122:
                    return "MSG_AI_UNREGISTER";
                case 123:
                    return "MSG_OUT_GARAGE_WEAK_SIG_DELAY_DETECT";
                case 124:
                    return "MSG_OUT_GARAGE_WEAK_SIG_DELAY_CHECK";
                case 125:
                    return "MSG_AI_DETECT_OUT_GARAGE";
                case 126:
                    return "MSG_DETECT_GET_INDOOR";
                case 127:
                    return "MSG_DETECT_GET_OUTDOOR";
                case 128:
                    return "MSG_UPDATE_GARAGE_STATE";
                case 129:
                    return "MSG_UPDATE_INDOOR";
                case 130:
                    return "MSG_UPDATE_AR_ACT_STATE";
                case 131:
                    return "MSG_UPDATE_LIGHT_STATE";
                case 132:
                    return "MSG_INDOOR_DETECT_TIMER";
                case 133:
                    return "MSG_AMAP_TUNNEL_RECOVER";
                case 134:
                    return "MSG_UPDATE_AMD";
                case 135:
                    return "MSG_UPDATE_STEP";
                case 136:
                    return "MSG_DETECT_STEP";
                case 137:
                    return "MSG_AMAP_GPS_RECOVER";
                case 138:
                    return "MSG_UPDATE_VIVO_ACT_DETECT_STATE";
                case 139:
                    return "MSG_UPDATE_AI_SENSOR_DATA";
                case 140:
                    return "MSG_UPDATE_WHITE_LIST_PKG_START";
                case 141:
                    return "MSG_UPDATE_WHITE_LIST_PKG_STOP";
                case 142:
                    return "MSG_REPORT_CLOUD_DIAGNOSTIC";
                case 143:
                    return "MSG_AUTO_DUMP_INFO";
                case 144:
                    return "MSG_OUTDOOR_MOVE_LOC";
                case 145:
                    return "MSG_LOCATION_REPORT_DELAY_CHECK";
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void toastLog(String content) {
        try {
            if (SystemProperties.get("persist.sys.location.panel", "").equals("true")) {
                Toast.makeText(this.mContext, content, 0).show();
            }
        } catch (Exception e) {
            VLog.e(TAG, "toast failed: " + content);
        }
    }

    private String getAmapWeakSigEnv(int i) {
        switch (i) {
            case -5:
            case 3:
                return "OUTDOOR";
            case ICodeEnum.ERROR_OUT_OF_MEMORY /* -4 */:
            case ICodeEnum.ERROR_NOT_READY /* -3 */:
            case -2:
            case -1:
            default:
                return HomeKeyTracker.INTERCEPT_REASON_UNKNOWN;
            case 0:
                return "UNKNWON";
            case 1:
                return "TUNNEL";
            case 2:
                return "INDOOR";
            case 4:
                return "GARAGE";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startScan() {
        if (this.mConfig == null || !this.mConfig.getIsEnableWeakSigSceneDetect()) {
            if (DBG) {
                VLog.d(TAG, "startScan WeakSigSceneDetect disabled");
                return;
            }
            return;
        }
        long minScanTimeGap = VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL;
        if (this.mConfig != null) {
            minScanTimeGap = this.mConfig.getMinWifiScanGapTime();
        }
        long now = SystemClock.elapsedRealtime();
        if (this.mLastWifiScanTimeMs != 0 && now - this.mLastWifiScanTimeMs < minScanTimeGap) {
            if (DBG) {
                VLog.d(TAG, "wifi scan too fast, skip");
            }
        } else if (this.mHandler != null && !this.mHandler.hasCallbacks(this.mRunnable)) {
            this.mHandler.post(this.mRunnable);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public float checkWifiRepeatRatio(List<String> newWifiList) {
        if (newWifiList == null || newWifiList.isEmpty()) {
            return 0.0f;
        }
        int repeatCnt = 0;
        int oldSize = 0;
        synchronized (this) {
            if (this.mWifiList != null) {
                oldSize = this.mWifiList.size();
            }
            if (oldSize == 0) {
                return 0.0f;
            }
            for (String curr : newWifiList) {
                if (this.mWifiList.contains(curr)) {
                    repeatCnt++;
                }
            }
            return repeatCnt / oldSize;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void dumpInfo() {
        dumpInfo(false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void dumpInfo(boolean isOnlyVal) {
        StringBuffer sb = new StringBuffer();
        if (!isOnlyVal) {
            sb.append("key,").append("mSvNum").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mSvUsedNum").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mSvOver0dBNum").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mSvL1Num").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mSvL5Num").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mMeanCnr").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mMeanL1Cnr").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mMeanL5Cnr").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mMeanTop4Cnr").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mMeanTop4L1Cnr").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mMeanTop4L5Cnr").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mWifiConnected").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mCarBtConnected").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mFixAvailable").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastFixAvailableStartTimeMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mIsNavigating").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastSvUpdateTimeMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mCurrSvUpdateTimeGapMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastSvOver0dBTimeMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mCurrSvOver0dBTimeGapMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastFixUpdateTimeMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mCurrFixUpdateTimeGapMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastStartNavigationTimeMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastStopNavigationTimeMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mSpeed").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mCurrDistanceGap").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastAmapWeakSigTimeMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mCurrEnv").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastEnv").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mCurrActState").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastActState").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mCurrSensorType").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastSensorType").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastActStateUpdateTimeMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mCurrActStateUpdateTimeGapMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastEnvUpdateTimeMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastGpsLocation.lat").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastGpsLocation.lon").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastNetworkLocation.lat").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastNetworkLocation.lon").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastLocation.lat").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastLocation.lon").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastLocationUpdateTimeMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mCurrWifiCacheNum").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mCurrWifiAvailableNum").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mCurrWifiRepeatRatio").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mGarageState").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastGarageTime").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastIndoorTime").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mIndoorCheckCnt").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mIndoorCheckMoveCnt").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastAiDetectSystemTimeMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastMoreThanStrongCn0TimeMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastLowerThanWeakCn0TimeMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastMoreThanMaxWifiNumTimeMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastLowerThanMinWifiNumTimeMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mCurrLightLux").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mIsIndoorDetecting").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mCurrGarageLightCnt").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mCurrOutdoorLightCnt").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastDrivingTimeMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastIndoorDetectStartTime").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mCurrIsGarageLight").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mIsInTunnel").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastNotGarageLightTimeMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastNotGarageLightStartTimeMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastStartGarageLightTimeMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastOutdoorLightStartTimeMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastAmapCornerWeakTime").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastAmapScene").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mAmdStatus").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mCurrStep").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastStillStep").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mOnMapWeakSig").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastDiagnosticReportTime").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mCurrMoveCnt").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mIsMoving").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastAmdUpdateTimeMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mActDetectMode").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mHasWhiteListApp").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastAccReportTimeMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastGyroReportTimeMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mLastWifiScanTimeMs").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mOutdoorMoveCnt").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("mMaxDis");
            VLog.d(TAG, sb.toString(), true);
            sb = new StringBuffer();
        }
        sb.append("val,").append(this.mSvNum).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mSvUsedNum).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mSvOver0dBNum).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mSvL1Num).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mSvL5Num).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mMeanCnr).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mMeanL1Cnr).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mMeanL5Cnr).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mMeanTop4Cnr).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mMeanTop4L1Cnr).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mMeanTop4L5Cnr).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mWifiConnected).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mCarBtConnected).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mFixAvailable).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastFixAvailableStartTimeMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mIsNavigating).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastSvUpdateTimeMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mCurrSvUpdateTimeGapMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastSvOver0dBTimeMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mCurrSvOver0dBTimeGapMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastFixUpdateTimeMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mCurrFixUpdateTimeGapMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastStartNavigationTimeMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastStopNavigationTimeMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mSpeed).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mCurrGpsDistanceGap).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastAmapWeakSigTimeMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mCurrEnv).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastEnv).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mCurrActState).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastActState).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastActStateUpdateTimeMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastEnvUpdateTimeMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastGpsLocation != null ? Double.valueOf(this.mLastGpsLocation.getLatitude()) : "").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastGpsLocation != null ? Double.valueOf(this.mLastGpsLocation.getLongitude()) : "").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastNetworkLocation != null ? Double.valueOf(this.mLastNetworkLocation.getLatitude()) : "").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastNetworkLocation != null ? Double.valueOf(this.mLastNetworkLocation.getLongitude()) : "").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastLocation != null ? Double.valueOf(this.mLastLocation.getLatitude()) : "").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastLocation != null ? Double.valueOf(this.mLastLocation.getLongitude()) : "").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastLocationUpdateTimeMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mCurrWifiCacheNum).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mCurrWifiAvailableNum).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mCurrWifiRepeatRatio).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mGarageState).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastInGarageTime).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastOutGarageTime).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastIndoorTime).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mIndoorCheckCnt).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mIndoorCheckMoveCnt).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mFormat.format(new Date(this.mLastAiDetectSystemTimeMs))).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastMoreThanStrongCn0TimeMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastLowerThanWeakCn0TimeMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastMoreThanMaxWifiNumTimeMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastLowerThanMinWifiNumTimeMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mCurrLightLux).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mIsIndoorDetecting).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mCurrGarageLightCnt).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mCurrOutdoorLightCnt).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastDrivingTimeMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastIndoorDetectStartTime).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mCurrIsGarageLight).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mCurrIsOutdoorLight).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mIsInTunnel).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastNotGarageLightTimeMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastNotGarageLightStartTimeMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastStartGarageLightTimeMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastOutdoorLightStartTimeMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastAmapCornerWeakTime).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastAmapScene).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mAmdStatus).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mCurrStep).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastStillStep).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastDrivingStepDetectTimeMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mOnMapWeakSig).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastDiagnosticReportTime).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mCurrMoveCnt).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mIsMoving).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastAmdUpdateTimeMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mActDetectMode).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mHasWhiteListApp).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastAccReportTimeMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastGyroReportTimeMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mLastWifiScanTimeMs).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mOutdoorMoveCnt).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(this.mMaxDis);
        VLog.d(TAG, sb.toString(), true);
    }

    public String getDebugString() {
        StringBuffer sb = new StringBuffer();
        sb.append("当前时间:").append(this.mFormat.format(new Date(System.currentTimeMillis()))).append("\n\n").append("now et:").append(SystemClock.elapsedRealtime()).append("\n").append("mSvNum:").append(this.mSvNum).append("\n").append("mSvUsedNum:").append(this.mSvUsedNum).append("\n").append("mSvOver0dBNum:").append(this.mSvOver0dBNum).append("\n").append("mSvL1Num:").append(this.mSvL1Num).append("\n").append("mSvL5Num:").append(this.mSvL5Num).append("\n").append("mMeanCnr:").append(this.mMeanCnr).append("\n").append("mMeanL1Cnr:").append(this.mMeanL1Cnr).append("\n").append("mMeanL5Cnr:").append(this.mMeanL5Cnr).append("\n").append("mMeanTop4Cnr:").append(this.mMeanTop4Cnr).append("\n").append("mMeanTop4L1Cnr:").append(this.mMeanTop4L1Cnr).append("\n").append("mMeanTop4L5Cnr:").append(this.mMeanTop4L5Cnr).append("\n").append("mWifiConnected:").append(this.mWifiConnected).append("\n").append("mCarBtConnected:").append(this.mCarBtConnected).append("\n").append("mFixAvailable:").append(this.mFixAvailable).append("\n").append("mLastFixAvailableStartTimeMs:").append(this.mLastFixAvailableStartTimeMs).append("\n").append("mIsNavigating:").append(this.mIsNavigating).append("\n").append("mLastSvUpdateTimeMs:").append(this.mLastSvUpdateTimeMs).append("\n").append("mCurrSvUpdateTimeGapMs:").append(this.mCurrSvUpdateTimeGapMs).append("\n").append("mLastSvOver0dBTimeMs:").append(this.mLastSvOver0dBTimeMs).append("\n").append("mCurrSvOver0dBTimeGapMs:").append(this.mCurrSvOver0dBTimeGapMs).append("\n").append("mLastFixUpdateTimeMs:").append(this.mLastFixUpdateTimeMs).append("\n").append("mCurrFixUpdateTimeGapMs:").append(this.mCurrFixUpdateTimeGapMs).append("\n").append("mLastStartNavigationTimeMs:").append(this.mLastStartNavigationTimeMs).append("\n").append("mLastStopNavigationTimeMs:").append(this.mLastStopNavigationTimeMs).append("\n").append("mSpeed:").append(this.mSpeed).append("\n").append("mCurrGpsDistanceGap:").append(this.mCurrGpsDistanceGap).append("\n").append("mCurrDistanceGap:").append(this.mCurrDistanceGap).append("\n").append("mLastAmapWeakSigTimeMs:").append(this.mLastAmapWeakSigTimeMs).append("\n").append("mCurrEnv:").append(this.mCurrEnv).append("\n").append("mLastEnv:").append(this.mLastEnv).append("\n").append("mCurrActState:").append(this.mCurrActState).append("\n").append("mLastActState:").append(this.mLastActState).append("\n").append("mLastActStateUpdateTimeMs:").append(this.mLastActStateUpdateTimeMs).append("\n").append("mLastEnvUpdateTimeMs:").append(this.mLastEnvUpdateTimeMs).append("\n").append("mLastGpsLocation.lat:").append(this.mLastGpsLocation != null ? Double.valueOf(this.mLastGpsLocation.getLatitude()) : "").append("\n").append("mLastGpsLocation.lon:").append(this.mLastGpsLocation != null ? Double.valueOf(this.mLastGpsLocation.getLongitude()) : "").append("\n").append("mLastNetworkLocation.lat:").append(this.mLastNetworkLocation != null ? Double.valueOf(this.mLastNetworkLocation.getLatitude()) : "").append("\n").append("mLastNetworkLocation.lon:").append(this.mLastNetworkLocation != null ? Double.valueOf(this.mLastNetworkLocation.getLongitude()) : "").append("\n").append("mLastLocation.lat:").append(this.mLastLocation != null ? Double.valueOf(this.mLastLocation.getLatitude()) : "").append("\n").append("mLastLocation.lon:").append(this.mLastLocation != null ? Double.valueOf(this.mLastLocation.getLongitude()) : "").append("\n").append("mLastLocationUpdateTimeMs:").append(this.mLastLocationUpdateTimeMs).append("\n").append("mCurrWifiCacheNum:").append(this.mCurrWifiCacheNum).append("\n").append("mCurrWifiAvailableNum:").append(this.mCurrWifiAvailableNum).append("\n").append("mCurrWifiRepeatRatio:").append(this.mCurrWifiRepeatRatio).append("\n").append("mGarageState:").append(this.mGarageState).append("\n").append("mLastInGarageTime:").append(this.mLastInGarageTime).append("\n").append("mLastOutGarageTime:").append(this.mLastOutGarageTime).append("\n").append("mLastIndoorTime:").append(this.mLastIndoorTime).append("\n").append("mIndoorCheckCnt:").append(this.mIndoorCheckCnt).append("\n").append("mIndoorCheckMoveCnt:").append(this.mIndoorCheckMoveCnt).append("\n").append("mLastAiDetectSystemTimeMs:").append(this.mFormat.format(new Date(this.mLastAiDetectSystemTimeMs))).append("\n").append("mLastMoreThanStrongCn0TimeMs:").append(this.mLastMoreThanStrongCn0TimeMs).append("\n").append("mLastLowerThanWeakCn0TimeMs:").append(this.mLastLowerThanWeakCn0TimeMs).append("\n").append("mLastMoreThanMaxWifiNumTimeMs:").append(this.mLastMoreThanMaxWifiNumTimeMs).append("\n").append("mLastLowerThanMinWifiNumTimeMs:").append(this.mLastLowerThanMinWifiNumTimeMs).append("\n").append("mCurrLightLux:").append(this.mCurrLightLux).append("\n").append("mIsIndoorDetecting:").append(this.mIsIndoorDetecting).append("\n").append("mCurrGarageLightCnt:").append(this.mCurrGarageLightCnt).append("\n").append("mCurrOutdoorLightCnt:").append(this.mCurrOutdoorLightCnt).append("\n").append("mLastIndoorDetectStartTime:").append(this.mLastIndoorDetectStartTime).append("\n").append("mLastDrivingTimeMs:").append(this.mLastDrivingTimeMs).append("\n").append("mCurrIsGarageLight:").append(this.mCurrIsGarageLight).append("\n").append("mCurrIsOutdoorLight:").append(this.mCurrIsOutdoorLight).append("\n").append("mIsInTunnel:").append(this.mIsInTunnel).append("\n").append("mLastNotGarageLightTimeMs:").append(this.mLastNotGarageLightTimeMs).append("\n").append("mLastNotGarageLightStartTimeMs:").append(this.mLastNotGarageLightStartTimeMs).append("\n").append("mLastStartGarageLightTimeMs:").append(this.mLastStartGarageLightTimeMs).append("\n").append("mLastOutdoorLightStartTimeMs:").append(this.mLastOutdoorLightStartTimeMs).append("\n").append("mLastAmapCornerWeakTime:").append(this.mLastAmapCornerWeakTime).append("\n").append("mLastAmapScene:").append(this.mLastAmapScene).append("\n").append("mAmdStatus:").append(this.mAmdStatus).append("\n").append("mCurrStep:").append(this.mCurrStep).append("\n").append("mLastStillStep:").append(this.mLastStillStep).append("\n").append("mLastDrivingStepDetectTimeMs:").append(this.mLastDrivingStepDetectTimeMs).append("\n").append("mOnMapWeakSig:").append(this.mOnMapWeakSig).append("\n").append("mLastDiagnosticReportTime:").append(this.mLastDiagnosticReportTime).append("\n").append("mCurrMoveCnt:").append(this.mCurrMoveCnt).append("\n").append("mIsMoving:").append(this.mIsMoving).append("\n").append("mLastAmdUpdateTimeMs:").append(this.mLastAmdUpdateTimeMs).append("\n").append("mActDetectMode:").append(this.mActDetectMode).append("\n").append("mHasWhiteListApp:").append(this.mHasWhiteListApp).append("\n").append("mLastAccReportTimeMs:").append(this.mLastAccReportTimeMs).append("\n").append("mLastGyroReportTimeMs:").append(this.mLastGyroReportTimeMs).append("\n").append("mLastWifiScanTimeMs:").append(this.mLastWifiScanTimeMs).append("\n").append("mOutdoorMoveCnt:").append(this.mOutdoorMoveCnt).append("\n").append("mMaxDis:").append(this.mMaxDis).append("\n");
        VLog.d(TAG, sb.toString());
        return sb.toString();
    }

    public String getAmapWeakSigDebugString() {
        StringBuffer sb = new StringBuffer();
        sb.append("当前时间:").append(this.mFormat.format(new Date(System.currentTimeMillis()))).append("\n\n").append("启用弱信号场景检测功能:").append(this.mConfig != null && this.mConfig.getIsEnableWeakSigSceneDetect()).append("\n").append("版本:2023033101\n").append("mSvNum:").append(this.mSvNum).append("\n").append("mSvUsedNum:").append(this.mSvUsedNum).append("\n").append("mSvOver0dBNum:").append(this.mSvOver0dBNum).append("\n").append("mSvL1Num:").append(this.mSvL1Num).append("\n").append("mSvL5Num:").append(this.mSvL5Num).append("\n").append("mMeanCnr:").append(this.mMeanCnr).append("\n").append("mMeanL1Cnr:").append(this.mMeanL1Cnr).append("\n").append("mMeanL5Cnr:").append(this.mMeanL5Cnr).append("\n").append("mMeanTop4Cnr:").append(this.mMeanTop4Cnr).append("\n").append("mMeanTop4L1Cnr:").append(this.mMeanTop4L1Cnr).append("\n").append("mMeanTop4L5Cnr:").append(this.mMeanTop4L5Cnr).append("\n").append("当前高德导航模式:").append(this.mLastAmapScene).append("\n").append("当前环境:").append(getEnvName(this.mCurrEnv)).append("\n").append("当前动作检测模式:").append(getActModeName(this.mActDetectMode)).append("\n").append("当前动作:").append(this.mCurrActState).append("\n").append("当前AMD:").append(this.mAmdStatus).append("\n").append("当前AMD 运动计数:").append(this.mCurrMoveCnt).append("\n").append("是否在运动:").append(this.mIsMoving).append("\n").append("当前计步:").append(this.mCurrStep).append("\n").append("当前光强:").append(this.mCurrLightLux).append("\n").append("当前车库光强计数:").append(this.mCurrGarageLightCnt).append("\n").append("当前室外光强计数:").append(this.mCurrOutdoorLightCnt).append("\n").append("当前车库状态:").append(this.mGarageState).append("\n").append("正在室内检测: ").append(this.mIsIndoorDetecting).append("\n").append("当前室内检测计数: ").append(this.mIndoorCheckCnt).append("\n").append("室内检测移动计数: ").append(this.mIndoorCheckMoveCnt).append("\n").append("忽略检测时间: ").append(this.mIgnoreDetectTime).append("\n").append("_______________\n").append("高德地图信号弱次数: ").append(this.mAppWeakEvents != null ? this.mAppWeakEvents.size() : 0).append("\n");
        VLog.d(TAG, sb.toString());
        return sb.toString();
    }

    public String getAppWeakEventString() {
        StringBuffer sb = new StringBuffer();
        if (this.mAppWeakEvents != null) {
            sb.append("当前高德信号弱事件数：").append(this.mAppWeakEvents.size()).append("\n").append("_______________\n");
            for (TaskAppWeakSig.AppWeakEvent event : this.mAppWeakEvents) {
                sb.append(this.mFormat.format(new Date(event.getStartTime()))).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append(getEnvName(event.getScene())).append("\n");
            }
        }
        VLog.d(TAG, sb.toString());
        return sb.toString();
    }

    public String getEnvString() {
        StringBuffer sb = new StringBuffer();
        if (this.mSceneRecorder != null) {
            for (SceneEvent sceneEvent : this.mSceneRecorder) {
                sb.append(sceneEvent.toString()).append("\n");
            }
        }
        VLog.d(TAG, sb.toString());
        return sb.toString();
    }

    public static String getEnvName(int scene) {
        switch (scene) {
            case 1:
                return "TUNNEL";
            case 2:
                return "INDOOR";
            case 3:
                return "OUTDOOR";
            case 4:
                return "GARAGE";
            default:
                return HomeKeyTracker.INTERCEPT_REASON_UNKNOWN;
        }
    }

    public static String getActModeName(int scene) {
        switch (scene) {
            case 1:
                return "AR_QCOM";
            case 2:
                return "AMD";
            case 3:
                return "VIVO";
            default:
                return HomeKeyTracker.INTERCEPT_REASON_UNKNOWN;
        }
    }

    class SceneEvent {
        public static final int ENV_GARAGE = 4;
        public static final int ENV_INDOOR = 2;
        public static final int ENV_OUTDOOR = 3;
        public static final int ENV_TUNNEL = 1;
        public static final int ENV_UNKNOWN = 0;
        private Long currentTimeMillis;
        private Long elapsedRealtime;
        private Integer scene;

        public SceneEvent(Integer scene) {
            this.elapsedRealtime = Long.valueOf(SystemClock.elapsedRealtime());
            this.currentTimeMillis = Long.valueOf(System.currentTimeMillis());
            this.scene = scene;
        }

        public SceneEvent(Integer scene, long gap) {
            this.elapsedRealtime = Long.valueOf(SystemClock.elapsedRealtime() - gap);
            this.currentTimeMillis = Long.valueOf(System.currentTimeMillis() - gap);
            this.scene = scene;
        }

        public Integer getScene() {
            return this.scene;
        }

        public Long getElapsedRealtime() {
            return this.elapsedRealtime;
        }

        public Long getCurrentTimeMillis() {
            return this.currentTimeMillis;
        }

        public void setScene(int scene) {
            this.scene = Integer.valueOf(scene);
        }

        public String getEnvName() {
            switch (this.scene.intValue()) {
                case 1:
                    return "TUNNEL";
                case 2:
                    return "INDOOR";
                case 3:
                    return "OUTDOOR";
                case 4:
                    return "GARAGE";
                default:
                    return HomeKeyTracker.INTERCEPT_REASON_UNKNOWN;
            }
        }

        public String toString() {
            return "SceneEvent," + VivoWeakSigSceneDetector.this.mFormat.format(new Date(this.currentTimeMillis.longValue())) + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.scene + VivoWmsFoldUiUtil.COMMA_SEPARATOR + getEnvName() + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.elapsedRealtime;
        }
    }

    public class VivoWeakSigSceneDetectConfiguration {
        private boolean mIsEnableWeakSigSceneDetect = false;
        private boolean mIsEnableCloudDiagnostic = true;
        private int mActDetectMode = 2;
        private int mStepDetectThreshold = 1;
        private int mIndoorCheckTimes = 3;
        private int mIndoorCheckSuccTimes = 1;
        private long mIndoorCheckTimeout = VivoBackupCommonUtil.RETRY_BIND_INTERVAL;
        private long mIndoorCheckDelay = 10000;
        private long mIndoorCheckTimerDelay = 60000;
        private float mIndoorCheckDistanceThreshold = VivoWeakSigSceneDetector.INDOOR_CHECK_DISTANCE_THRESHOLD;
        private float mOutdoorMoveDistanceThreshold = VivoWeakSigSceneDetector.OUTDOOR_MOVE_DISTANCE_THRESHOLD;
        private float mMinValidNavigationDistanceThreshold = VivoWeakSigSceneDetector.MIN_VALID_NAVIGATION_DISTANCE_THRESHOLD;
        private int mOutdoorMoveCheckThreshold = 3;
        private int mWifiMinLevel = VivoWeakSigSceneDetector.WIFI_MIN_LEVEL;
        private int mMinWifiNum = 5;
        private int mMaxWifiNum = 50;
        private long mMinWifiScanGapTime = VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL;
        private float mLightGarageThreshold = 40.0f;
        private float mLightSunriseThreshold = 400.0f;
        private int mLightCntThreshold = 50;
        private int mWeakCnrThreshold = 10;
        private int mStrongCnrThreshold = 28;
        private int mMinFixSvNum = 4;
        private int mStartDetectHour = 8;
        private int mStartDetectMin = 0;
        private int mStopDetectHour = 18;
        private int mStopDetectMin = 0;
        private long mMinCloudDiagnosticTimeGap = 0;
        private long mReportCloudDiagnosticDelay = 600000;
        private long mDetectExpandedTime = VivoWeakSigSceneDetector.DETECT_EXPANDED_TIME;
        private long mMinAmapWeakSigCmdGapTime = 1000;
        private long mNetworkOverwriteLastGnssLocationGapTime = VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL;
        private String[] mWhiteListPkgs = VivoWeakSigSceneDetector.PACKAGE_FILTER_LIST;

        public VivoWeakSigSceneDetectConfiguration() {
        }

        public int getActDetectMode() {
            return this.mActDetectMode;
        }

        public int getStepDetectThreshold() {
            return this.mStepDetectThreshold;
        }

        public int getIndoorCheckTimes() {
            return this.mIndoorCheckTimes;
        }

        public int getIndoorCheckSuccTimes() {
            return this.mIndoorCheckSuccTimes;
        }

        public long getIndoorCheckTimeout() {
            return this.mIndoorCheckTimeout;
        }

        public long getIndoorCheckDelay() {
            return this.mIndoorCheckDelay;
        }

        public long getIndoorCheckTimerDelay() {
            return this.mIndoorCheckTimerDelay;
        }

        public float getIndoorCheckDistanceThreashold() {
            return this.mIndoorCheckDistanceThreshold;
        }

        public int getOutdoorMoveCheckThreshold() {
            return this.mOutdoorMoveCheckThreshold;
        }

        public float getOutdoorMoveDistanceThreshold() {
            return this.mOutdoorMoveDistanceThreshold;
        }

        public int getWifiMinLevel() {
            return this.mWifiMinLevel;
        }

        public int getMinWifiNum() {
            return this.mMinWifiNum;
        }

        public int getMaxWifiNum() {
            return this.mMaxWifiNum;
        }

        public long getMinWifiScanGapTime() {
            return this.mMinWifiScanGapTime;
        }

        public float getLightGarageThreshold() {
            return this.mLightGarageThreshold;
        }

        public float getLightSunriseThreshold() {
            return this.mLightSunriseThreshold;
        }

        public int getLightCntThreshold() {
            return this.mLightCntThreshold;
        }

        public int getWeakCnrThreshold() {
            return this.mWeakCnrThreshold;
        }

        public int getStrongCnrThreshold() {
            return this.mStrongCnrThreshold;
        }

        public int getMinFixSvNum() {
            return this.mMinFixSvNum;
        }

        public int getStartDetectHour() {
            return this.mStartDetectHour;
        }

        public int getStartDetectMin() {
            return this.mStartDetectMin;
        }

        public int getStopDetectHour() {
            return this.mStopDetectHour;
        }

        public int getStopDetectMin() {
            return this.mStopDetectMin;
        }

        public long getDetectExpandedTime() {
            return this.mDetectExpandedTime;
        }

        public long getMinCloudDiagnosticTimeGap() {
            return this.mMinCloudDiagnosticTimeGap;
        }

        public long getMinAmapWeakSigCmdGapTime() {
            return this.mMinAmapWeakSigCmdGapTime;
        }

        public long getNetworkOverwriteLastGnssLocationGapTime() {
            return this.mNetworkOverwriteLastGnssLocationGapTime;
        }

        public long getReportCloudDiagnosticDelay() {
            return this.mReportCloudDiagnosticDelay;
        }

        public String[] getWhiteListPkgs() {
            return this.mWhiteListPkgs;
        }

        public boolean getIsEnableWeakSigSceneDetect() {
            return this.mIsEnableWeakSigSceneDetect;
        }

        public boolean getIsEnableCloudDiagnostic() {
            return this.mIsEnableCloudDiagnostic;
        }

        public float getMinValidNavigationDistanceThreshold() {
            return this.mMinValidNavigationDistanceThreshold;
        }

        public void updateWeakSigSceneDetectConfig(ContentValuesList list) {
            if (list == null) {
                VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "updateWeakSigSceneDetectConfig null");
                return;
            }
            this.mIsEnableWeakSigSceneDetect = VivoSceneDetectUtil.parseBooleanWithDefaultValue(list.getValue("IsEnableWeakSigSceneDetect"), false);
            this.mIsEnableCloudDiagnostic = VivoSceneDetectUtil.parseBooleanWithDefaultValue(list.getValue("IsEnableCloudDiagnostic"), true);
            this.mActDetectMode = VivoSceneDetectUtil.parseIntWithDefaultValue(list.getValue("ActDetectMode"), 2);
            this.mStepDetectThreshold = VivoSceneDetectUtil.parseIntWithDefaultValue(list.getValue("StepDetectThreshold"), 1);
            this.mIndoorCheckTimes = VivoSceneDetectUtil.parseIntWithDefaultValue(list.getValue("IndoorCheckTimes"), 3);
            this.mIndoorCheckSuccTimes = VivoSceneDetectUtil.parseIntWithDefaultValue(list.getValue("IndoorCheckSuccTimes"), 1);
            this.mIndoorCheckTimeout = VivoSceneDetectUtil.parseLongWithDefaultValue(list.getValue("IndoorCheckTimeout"), VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
            this.mIndoorCheckDelay = VivoSceneDetectUtil.parseLongWithDefaultValue(list.getValue("IndoorCheckDelay"), 10000L);
            this.mIndoorCheckTimerDelay = VivoSceneDetectUtil.parseLongWithDefaultValue(list.getValue("IndoorCheckTimerDelay"), 60000L);
            this.mIndoorCheckDistanceThreshold = VivoSceneDetectUtil.parseFloatWithDefaultValue(list.getValue("IndoorCheckDistanceThreshold"), VivoWeakSigSceneDetector.INDOOR_CHECK_DISTANCE_THRESHOLD);
            this.mOutdoorMoveDistanceThreshold = VivoSceneDetectUtil.parseFloatWithDefaultValue(list.getValue("OutdoorMoveDistanceThreshold"), VivoWeakSigSceneDetector.OUTDOOR_MOVE_DISTANCE_THRESHOLD);
            this.mMinValidNavigationDistanceThreshold = VivoSceneDetectUtil.parseFloatWithDefaultValue(list.getValue("MinValidNavigationDistanceThreshold"), VivoWeakSigSceneDetector.MIN_VALID_NAVIGATION_DISTANCE_THRESHOLD);
            this.mOutdoorMoveCheckThreshold = VivoSceneDetectUtil.parseIntWithDefaultValue(list.getValue("OutdoorMoveCheckThreshold"), 3);
            this.mWifiMinLevel = VivoSceneDetectUtil.parseIntWithDefaultValue(list.getValue("WifiMinLevel"), VivoWeakSigSceneDetector.WIFI_MIN_LEVEL);
            this.mMinWifiNum = VivoSceneDetectUtil.parseIntWithDefaultValue(list.getValue("MinWifiNum"), 5);
            this.mMaxWifiNum = VivoSceneDetectUtil.parseIntWithDefaultValue(list.getValue("MaxWifiNum"), 50);
            this.mMinWifiScanGapTime = VivoSceneDetectUtil.parseLongWithDefaultValue(list.getValue("MinWifiScanGapTime"), VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
            this.mLightGarageThreshold = VivoSceneDetectUtil.parseFloatWithDefaultValue(list.getValue("LightGarageThreshold"), 40.0f);
            this.mLightSunriseThreshold = VivoSceneDetectUtil.parseFloatWithDefaultValue(list.getValue("LightSunriseThreshold"), 400.0f);
            this.mLightCntThreshold = VivoSceneDetectUtil.parseIntWithDefaultValue(list.getValue("LightCntThreshold"), 50);
            this.mWeakCnrThreshold = VivoSceneDetectUtil.parseIntWithDefaultValue(list.getValue("WeakCnrThreshold"), 10);
            this.mStrongCnrThreshold = VivoSceneDetectUtil.parseIntWithDefaultValue(list.getValue("StrongCnrThreshold"), 28);
            this.mMinFixSvNum = VivoSceneDetectUtil.parseIntWithDefaultValue(list.getValue("MinFixSvNum"), 4);
            this.mStartDetectHour = VivoSceneDetectUtil.parseIntWithDefaultValue(list.getValue("StartDetectHour"), 8);
            this.mStartDetectMin = VivoSceneDetectUtil.parseIntWithDefaultValue(list.getValue("StartDetectMin"), 0);
            this.mStopDetectHour = VivoSceneDetectUtil.parseIntWithDefaultValue(list.getValue("StopDetectHour"), 18);
            this.mStopDetectMin = VivoSceneDetectUtil.parseIntWithDefaultValue(list.getValue("StopDetectMin"), 0);
            this.mDetectExpandedTime = VivoSceneDetectUtil.parseLongWithDefaultValue(list.getValue("DetectExpendedTime"), VivoWeakSigSceneDetector.DETECT_EXPANDED_TIME);
            this.mMinCloudDiagnosticTimeGap = VivoSceneDetectUtil.parseLongWithDefaultValue(list.getValue("MinCloudDiagnosticTimeGap"), 0L);
            this.mReportCloudDiagnosticDelay = VivoSceneDetectUtil.parseLongWithDefaultValue(list.getValue("ReportCloudDiagnosticDelay"), 600000L);
            this.mMinAmapWeakSigCmdGapTime = VivoSceneDetectUtil.parseLongWithDefaultValue(list.getValue("MinAmapWeakSigCmdGapTime"), 1000L);
            this.mNetworkOverwriteLastGnssLocationGapTime = VivoSceneDetectUtil.parseLongWithDefaultValue(list.getValue("NetworkOverwriteLastGnssLocationGapTime"), VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
            String tmpWhiteListAppStr = list.getValue("WhiteListPkgs");
            String[] tmpWhiteListApps = null;
            if (tmpWhiteListAppStr != null && !"".equals(tmpWhiteListAppStr)) {
                tmpWhiteListApps = tmpWhiteListAppStr.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
            if (tmpWhiteListApps != null && tmpWhiteListApps.length > 0) {
                this.mWhiteListPkgs = tmpWhiteListApps;
            }
            VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, "updateWeakSigSceneDetectConfig");
            dump();
        }

        public void dump() {
            StringBuffer sb = new StringBuffer();
            sb.append("------VivoWeakSigSceneDetectConfiguration start-----\n").append("mIsEnableWeakSigSceneDetect:").append(this.mIsEnableWeakSigSceneDetect).append("\n").append("mIsEnableCloudDiagnostic:").append(this.mIsEnableCloudDiagnostic).append("\n").append("mActDetectMode:").append(this.mActDetectMode).append("\n").append("mStepDetectThreshold:").append(this.mStepDetectThreshold).append("\n").append("mIndoorCheckTimes:").append(this.mIndoorCheckTimes).append("\n").append("mIndoorCheckSuccTimes:").append(this.mIndoorCheckSuccTimes).append("\n").append("mIndoorCheckTimeout:").append(this.mIndoorCheckTimeout).append("\n").append("mIndoorCheckDelay:").append(this.mIndoorCheckDelay).append("\n").append("mIndoorCheckTimerDelay:").append(this.mIndoorCheckTimerDelay).append("\n").append("mIndoorCheckDistanceThreshold:").append(this.mIndoorCheckDistanceThreshold).append("\n").append("mOutdoorMoveCheckThreshold:").append(this.mOutdoorMoveCheckThreshold).append("\n").append("mOutdoorMoveDistanceThreshold:").append(this.mOutdoorMoveDistanceThreshold).append("\n").append("mMinValidNavigationDistanceThreshold:").append(this.mMinValidNavigationDistanceThreshold).append("\n").append("mWifiMinLevel:").append(this.mWifiMinLevel).append("\n").append("mMinWifiNum:").append(this.mMinWifiNum).append("\n").append("mMaxWifiNum:").append(this.mMaxWifiNum).append("\n").append("mMinWifiScanGapTime:").append(this.mMinWifiScanGapTime).append("\n").append("mLightGarageThreshold:").append(this.mLightGarageThreshold).append("\n").append("mLightSunriseThreshold:").append(this.mLightSunriseThreshold).append("\n").append("mLightCntThreshold:").append(this.mLightCntThreshold).append("\n").append("mWeakCnrThreshold:").append(this.mWeakCnrThreshold).append("\n").append("mStrongCnrThreshold:").append(this.mStrongCnrThreshold).append("\n").append("mMinFixSvNum:").append(this.mMinFixSvNum).append("\n").append("mStartDetectHour:").append(this.mStartDetectHour).append("\n").append("mStartDetectMin:").append(this.mStartDetectMin).append("\n").append("mStopDetectHour:").append(this.mStopDetectHour).append("\n").append("mStopDetectMin:").append(this.mStopDetectMin).append("\n").append("mDetectExpendedTime:").append(this.mDetectExpandedTime).append("\n").append("mMinCloudDiagnosticTimeGap:").append(this.mMinCloudDiagnosticTimeGap).append("\n").append("mReportCloudDiagnosticDelay:").append(this.mReportCloudDiagnosticDelay).append("\n").append("mMinAmapWeakSigCmdGapTime:").append(this.mMinAmapWeakSigCmdGapTime).append("\n").append("mNetworkOverwriteLastGnssLocationGapTime:").append(this.mNetworkOverwriteLastGnssLocationGapTime).append("\n").append("mWhiteListPkgs:").append(this.mWhiteListPkgs).append("\n").append("------VivoWeakSigSceneDetectConfiguration end-----");
            VivoWeakSigSceneDetector.VLog.d(VivoWeakSigSceneDetector.TAG, sb.toString());
        }
    }
}
