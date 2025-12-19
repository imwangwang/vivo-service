package com.vivo.services.sarpower;

import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.AudioFeatures;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.os.UEventObserver;
import android.provider.Settings;
import android.telephony.ServiceState;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import android.text.TextUtils;
import com.android.server.net.watchlist.vivonetevolve.netsched.NetSchedConfigurator;
import com.vivo.sensor.common.SElog;
import com.vivo.sensor.implement.SensorConfig;
import com.vivo.sensor.implement.VivoSensorImpl;
import com.vivo.sensor.sarpower.VivoSarPowerStateController;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.Iterator;
import java.util.List;
import vivo.app.sarpower.IVivoSarPowerState;

/* loaded from: classes.dex */
public class VivoSarPowerStateService extends IVivoSarPowerState.Stub {
    private static final String ACTION_BOOT_COMPLETE = "android.intent.action.BOOT_COMPLETED";
    private static final String ACTION_CARD_CHANGE = "android.intent.action.SIM_STATE_CHANGED";
    private static final String ACTION_EM_ATCOMMAND_DSI = "android.intent.action.ATCOMMAND_DSI";
    private static final String ACTION_PHONE_STATE = "com.vivo.sensor.PHONE_STATE";
    private static final String ACTION_SAR_POWER_TEST = "android.intent.action.sar_test";
    private static final String ACTION_SCREEN_OFF = "android.intent.action.SCREEN_OFF";
    private static final String ACTION_SCREEN_ON = "android.intent.action.SCREEN_ON";
    private static final String ACTION_SERVICE_STATE_CHANGED = "android.intent.action.SERVICE_STATE";
    private static final String ACTION_SETSARINFO_OFF = "android.intent.action.SETSARINFO_OFF";
    private static final String ACTION_SETSARINFO_ON = "android.intent.action.SETSARINFO_ON";
    private static final String ACTION_UPDATE_DSI = "android.intent.action.UPDATE_DSI";
    private static final int AUDIO = 3;
    public static final int AUDIO_STATE_OFF_FAR = 5;
    public static final int AUDIO_STATE_ON_NEAR = 0;
    private static final int BOARD_VERSION_VALUE = 30;
    private static final String DUMP_MAGIC_WORD = "vivo_sar_dump";
    private static final int ENDC = 13;
    public static final int ENDC_STATE_OFF = 0;
    public static final int ENDC_STATE_ON = 1;
    private static final int GAME = 14;
    private static final String GAME_MODE = "is_game_mode";
    public static final int LIDHALL = 15;
    private static final int MSG_GET_PHONE_STATE = 6;
    private static final int MSG_GET_SATELLITE_STATE = 7;
    private static final int MSG_NOTIFY_SERVICE_STATE_CHANGED = 2;
    private static final int MSG_REGISTER_RESOURCE = 1;
    protected static final int MSG_SAR_BOOT_COMPLETED = 1;
    protected static final int MSG_SAR_CAMERA_ISSUE_DELAY = 3;
    protected static final int MSG_SAR_CAMERA_ISSUE_START = 4;
    private static final int MSG_SAR_EVENT_UPDATE_CARD = 0;
    private static final int MSG_SAR_EVENT_UPDATE_NETWORK_FREQUENCY = 4;
    private static final int MSG_SAR_EVENT_UPDATE_NETWORK_STATE = 3;
    private static final int MSG_SAR_EVENT_UPDATE_WIFI_FREQUENCY = 5;
    protected static final int MSG_SAR_POWER_CHANGE = 0;
    protected static final int MSG_SAR_UPDATE_PARAM = 2;
    public static final int NR_STATE_CONNECTED = 3;
    public static final int NR_STATE_DEFAULT = -1;
    public static final int PHONESTATE = 17;
    private static final int PLATFORM_MTK = 2;
    private static final int PLATFORM_NEW_MTK = 3;
    private static final int PLATFORM_QCOM = 1;
    private static final int PLATFORM_SAMSUNG = 4;
    private static final int PLATFORM_UNKNOWN = 0;
    private static final int PROMIMITY = 0;
    public static final int RIL_STATE_5G = 20;
    private static final int SAR_A = 4;
    private static final int SAR_A_CS0 = 5;
    private static final int SAR_A_CS1 = 6;
    private static final int SAR_A_CS2 = 7;
    private static final int SAR_B = 8;
    private static final int SAR_B_CS0 = 9;
    private static final int SAR_B_CS1 = 10;
    private static final int SAR_B_CS2 = 11;
    private static final String SAR_POWER_STATE_TEST_PARMNAME = "powerState";
    private static final int SAR_REGISTER_FAILED_VALUE = 31;
    private static final int SAR_SENSOR_EXIST = 32;
    public static final int SAR_STATE_FAR = 5;
    public static final int SAR_STATE_NEAR = 0;
    public static final int SATELLITE = 16;
    private static final String SATELLITE_STATE = "vivo_satellite_state";
    public static final int SCREEN_STATE_OFF = 0;
    public static final int SCREEN_STATE_ON = 1;
    private static final String SENSOR_SUB_UEVENT_MATCH = "DEVPATH=/devices/virtual/sensorhub/monitor";
    private static final int SETSARINFO = 88;
    private static final int SIM_CARD_ONE_ID = 0;
    private static final int SIM_CARD_TWO_ID = 1;
    private static final String TAG = "SarPowerStateService";
    private static final int WIFI = 12;
    public static final int WIFI_STATE_OFF = 0;
    public static final int WIFI_STATE_OFF_AIRPLAY_MODE = 3;
    public static final int WIFI_STATE_ON = 1;
    public static final int WIFI_STATE_ON_AIRPLAY_MODE = 2;
    private static Context mContext = null;
    public static final int mSarRegisterFailedValue = -1;
    private static final int mSarSensorExist = 1;
    private static HandlerThread mThread;
    private String ARG;
    private boolean ignoreNextSarFar;
    private AudioFeatureCallback mAudioFeatureCallback;
    private AudioFeatures mAudioFeatures;
    private ContentResolver mContentResolver;
    private int mHOTSPOTState;
    private int mLastEnDcState;
    private Looper mMainLooper;
    private int mPhoneCardId;
    private int mPhoneReceverState;
    private Sensor mProximitySensor;
    private SensorEventListener mProximitySensorListener;
    private ContentResolver mResolver;
    private SarPowerObserver mSarPowerObserver;
    private final BroadcastReceiver mSarPowerTestReceiver;
    private SensorEventListener mSarSensorListener_A;
    private SensorEventListener mSarSensorListener_B;
    private Sensor mSarSensor_A;
    private Sensor mSarSensor_B;
    private UEventObserver mSensorHubObserver;
    private SensorManager mSensorManager;
    private SettingsObserver mSettingObserver;
    private final BroadcastReceiver mStateChangeReceiver;
    private Sensor mStepCounterSensor;
    private SensorEventListener mStepListener;
    private int mTargetPlatformInfo;
    private TelephonyManager mTelephonyManager;
    private VivoCallHoldSideController mVivoCallHoldSideController;
    private VivoGsmStateListener mVivoGsmStateListener;
    private VivoHallStateController mVivoHallStateController;
    private VivoSarPemModeMonitor mVivoSarPemModeMonitor;
    private VivoSarPowerHandler mVivoSarPowerHandler;
    private VivoSarPowerStateController mVivoSarPowerStateController;
    private VivoWifiFrequencyController mVivoWifiFrequencyController;
    private int mWIFIState;
    private static final String platform = SystemProperties.get(ISystemPropKey.PRODUCT_SOLUTION, "unkown").toLowerCase();
    private static final String model = SystemProperties.get("ro.vivo.product.model", "unkown").toLowerCase();
    private static final boolean eu = SystemProperties.get("persist.vivo.sar.aera", "unkown").toLowerCase().equals("eu");
    private static boolean mtk_support_dsi_command = false;
    private static int SAR_UnKonwnStatus = -1;
    private static int SAR_NEAR = 0;
    private static int SAR_FAR = 5;
    private static boolean mSarForceNear = false;

    private static native int nativeHandleSarPowerEnable(int i);

    /* JADX INFO: Access modifiers changed from: private */
    public static native int nativeInitSarPowerState();

    private class SarPowerObserver extends UEventObserver {
        private static final String TAG = "SarPowerStateService";

        public SarPowerObserver() {
            startObserving(VivoSarPowerStateController.getUeventPath());
            VivoSarPowerStateService.this.sarPowerSwitchEnable(1);
            int mSarPowerRfDetectState = VivoSarPowerStateService.nativeInitSarPowerState();
            SElog.d(TAG, "init mSarPowerRfDetectState = " + mSarPowerRfDetectState);
            VivoSarPowerStateService.this.mVivoSarPowerStateController.notifySarPowerRfDetectState(mSarPowerRfDetectState);
        }

        public void onUEvent(UEventObserver.UEvent event) throws NumberFormatException {
            try {
                int mSarPowerRfDetectState = Integer.parseInt(event.get("SWITCH_STATE"));
                VivoSarPowerStateService.this.mVivoSarPowerStateController.notifySarPowerRfDetectState(mSarPowerRfDetectState);
                VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                SElog.d(TAG, "onUEvent mSarPowerRfDetectState = " + mSarPowerRfDetectState);
            } catch (NumberFormatException e) {
                SElog.d(TAG, "onUEvent e:" + e);
            }
        }
    }

    private class AudioFeatureCallback extends AudioFeatures.AudioFeatureCallback {
        AudioFeatureCallback(Context context, String arg0, Object obj) {
            super(context, arg0, obj);
        }

        public String onCallback(String ReceiveAudioState, Object obj) {
            SElog.d(VivoSarPowerStateService.TAG, "onCallback: " + ReceiveAudioState);
            try {
                int statePosition = ReceiveAudioState.indexOf("state=");
                int devicePosition = ReceiveAudioState.indexOf("device=");
                int length = ReceiveAudioState.length();
                String state = ReceiveAudioState.substring(statePosition + 6, devicePosition - 1);
                String device = ReceiveAudioState.substring(devicePosition + 7, length - 1);
                if (state.equals("1") && device.equals("1")) {
                    VivoSarPowerStateService.this.mPhoneReceverState = 1;
                    VivoSarPowerStateService.mSarForceNear = false;
                    VivoHallStateController.cancelForceSarNear();
                    SElog.d(VivoSarPowerStateService.TAG, "audio cancelForceSarNear");
                } else {
                    VivoSarPowerStateService.this.mPhoneReceverState = 0;
                }
                if (VivoSarPowerStateService.this.mVivoSarPowerStateController != null) {
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(VivoSarPowerStateService.this.mPhoneReceverState, 3);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                }
                if (VivoSarPowerStateService.this.mVivoCallHoldSideController != null) {
                    VivoSarPowerStateService.this.mVivoCallHoldSideController.updateInfo(VivoSarPowerStateService.this.mPhoneReceverState, 1);
                }
                return null;
            } catch (Exception e) {
                SElog.e(VivoSarPowerStateService.TAG, "parse onCallback exception");
                return null;
            }
        }
    }

    public final class VivoSarPowerHandler extends Handler {
        public VivoSarPowerHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 0:
                    Bundle bundle = msg.getData();
                    int slotNum = bundle.getInt("slotNum");
                    String iccStateExtra = bundle.getString("iccState");
                    boolean isWhiteCardInsert = true;
                    SElog.d(VivoSarPowerStateService.TAG, "VivoSarPowerHandler: slotNum " + slotNum + ",icc:" + iccStateExtra);
                    if (slotNum == 0) {
                        VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyCardInsert(true, VivoSarPowerStateService.this.mTelephonyManager.hasIccCard(slotNum));
                    } else if (1 == slotNum) {
                        VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyCardInsert(false, VivoSarPowerStateService.this.mTelephonyManager.hasIccCard(slotNum));
                    }
                    if ("LOADED".equals(iccStateExtra)) {
                        VivoSarPowerStateService.this.mPhoneCardId = slotNum;
                    }
                    if ((VivoSarPowerStateService.this.mTargetPlatformInfo == 1 || VivoSarPowerStateService.this.mTargetPlatformInfo == 4) && "LOADED".equals(iccStateExtra)) {
                        isWhiteCardInsert = VivoSarPowerStateService.this.isWhiteCard(slotNum) && !VivoSarPowerStateService.this.isVSim(slotNum);
                        if (isWhiteCardInsert) {
                            if (slotNum == 0) {
                                VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyCardState(true, 1);
                            } else if (1 == slotNum) {
                                VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyCardState(false, 1);
                            }
                        } else if (slotNum == 0) {
                            VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyCardState(true, 0);
                        } else if (1 == slotNum) {
                            VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyCardState(false, 0);
                        }
                    } else if (VivoSarPowerStateService.this.mTargetPlatformInfo == 2 && "LOADED".equals(iccStateExtra)) {
                        String iccid = VivoSarPowerStateService.this.getSimIccid(slotNum);
                        if (iccid == "null") {
                            isWhiteCardInsert = true;
                            SElog.d(VivoSarPowerStateService.TAG, "iccid null, white card");
                        } else {
                            isWhiteCardInsert = VivoSarPowerStateService.this.isWhiteCard(slotNum) && !VivoSarPowerStateService.isVSim(iccid);
                        }
                        if (isWhiteCardInsert) {
                            if (slotNum == 0) {
                                VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyCardState(true, 1);
                            } else if (1 == slotNum) {
                                VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyCardState(false, 1);
                            }
                        } else if (slotNum == 0) {
                            VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyCardState(true, 0);
                        } else if (1 == slotNum) {
                            VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyCardState(false, 0);
                        }
                    } else if (!VivoSarPowerStateService.this.mTelephonyManager.hasIccCard(slotNum)) {
                        if (slotNum == 0) {
                            VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyCardState(true, 0);
                        } else if (1 == slotNum) {
                            VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyCardState(false, 0);
                        }
                    }
                    if ("LOADED".equals(iccStateExtra) && VivoSarPowerStateService.this.mTargetPlatformInfo == 2) {
                        SElog.d(VivoSarPowerStateService.TAG, "notifyForceUpdateState");
                        VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyForceUpdateState();
                    }
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 500);
                    if (VivoSarPowerStateService.this.mVivoCallHoldSideController != null) {
                        VivoSarPowerStateService.this.mVivoCallHoldSideController.updateInfo(isWhiteCardInsert ? 1 : 0, 0);
                        break;
                    }
                    break;
                case 1:
                    VivoSarPowerStateService.this.registerResources();
                    break;
                case 2:
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyServiceStateChanged();
                    break;
                case 3:
                    VivoSarPowerStateService.this.getNetworkFrequencyNSA();
                    break;
                case 4:
                    VivoSarPowerStateService.this.getNetworkFrequencyNSA();
                    break;
                case 5:
                    VivoSarPowerStateService.this.getWifiFrequency();
                    break;
                case 6:
                default:
                    SElog.d(VivoSarPowerStateService.TAG, "VivoSarPowerHandler default, msg:" + msg.what);
                    break;
                case 7:
                    int satelliteState = Settings.Global.getInt(VivoSarPowerStateService.this.mResolver, VivoSarPowerStateService.SATELLITE_STATE, 0);
                    SElog.d(VivoSarPowerStateService.TAG, "satellite state change to " + satelliteState);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(satelliteState, 16);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyForceUpdateState();
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerResources() {
        this.mVivoSarPowerStateController.registerResource();
        if (this.mVivoSarPowerStateController.isSupportWifiFrequency() && this.mVivoWifiFrequencyController != null) {
            this.mVivoWifiFrequencyController.registerSoftAp();
        }
    }

    public void registerStepCounter() {
        this.mStepCounterSensor = this.mSensorManager.getDefaultSensor(19);
        if (mSarForceNear && this.mStepCounterSensor != null) {
            this.mSensorManager.registerListener(this.mStepListener, this.mStepCounterSensor, 0);
        } else {
            SElog.d(TAG, "step counter null or mSarForceNear " + mSarForceNear);
        }
    }

    private boolean isAirPlaneModeOn() throws Settings.SettingNotFoundException {
        int mode = 0;
        try {
            mode = Settings.Global.getInt(mContext.getContentResolver(), "airplane_mode_on");
        } catch (Exception e) {
            e.printStackTrace();
        }
        return mode == 1;
    }

    public void registerSarSensorSarA() {
        this.mSarSensor_A = this.mSensorManager.getDefaultSensor(66559, true);
        if (this.mSarSensor_A != null) {
            SElog.d(TAG, "register SarSensor_A");
            this.mSensorManager.registerListener(this.mSarSensorListener_A, this.mSarSensor_A, 3);
            this.mVivoSarPowerStateController.notifyStateChange(1, 32);
        } else {
            SElog.d(TAG, "SarSensor_A == null");
            this.mVivoSarPowerStateController.notifyStateChange(-1, 31);
            this.mVivoSarPowerStateController.handleSarMessage(0, 0);
            VivoSensorImpl.getInstance(mContext).notifyRegisterSarFailed(1);
        }
    }

    public void registerSarSensorSarB() {
        this.mSarSensor_B = this.mSensorManager.getDefaultSensor(66560, true);
        if (this.mSarSensor_B != null) {
            SElog.d(TAG, "register SarSensor_B");
            this.mSensorManager.registerListener(this.mSarSensorListener_B, this.mSarSensor_B, 3);
            this.mVivoSarPowerStateController.notifyStateChange(1, 32);
        } else {
            SElog.d(TAG, "SarSensor_B == null");
            this.mVivoSarPowerStateController.notifyStateChange(-1, 31);
            this.mVivoSarPowerStateController.handleSarMessage(0, 0);
            VivoSensorImpl.getInstance(mContext).notifyRegisterSarFailed(2);
        }
    }

    public void registerSarSensor() {
        this.mSarSensor_A = this.mSensorManager.getDefaultSensor(66559, true);
        this.mSarSensor_B = this.mSensorManager.getDefaultSensor(66560, true);
        if (this.mSarSensor_A != null) {
            SElog.d(TAG, "register SarSensor_A");
            this.mSensorManager.registerListener(this.mSarSensorListener_A, this.mSarSensor_A, 3);
            this.mVivoSarPowerStateController.notifyStateChange(1, 32);
        } else {
            SElog.d(TAG, "SarSensor_A == null");
            this.mVivoSarPowerStateController.notifyStateChange(-1, 31);
            this.mVivoSarPowerStateController.handleSarMessage(0, 0);
        }
        if (this.mSarSensor_B != null) {
            SElog.d(TAG, "register SarSensor_B");
            this.mSensorManager.registerListener(this.mSarSensorListener_B, this.mSarSensor_B, 3);
            this.mVivoSarPowerStateController.notifyStateChange(1, 32);
        } else {
            SElog.d(TAG, "SarSensor_B == null");
            this.mVivoSarPowerStateController.notifyStateChange(-1, 31);
            this.mVivoSarPowerStateController.handleSarMessage(0, 0);
        }
    }

    void unregisterSarSensor() {
        if (this.mSarSensor_A != null) {
            SElog.d(TAG, "unregister SarSensor_A");
            this.mSensorManager.unregisterListener(this.mSarSensorListener_A);
        }
        if (this.mSarSensor_B != null) {
            SElog.d(TAG, "unregister SarSensor_B");
            this.mSensorManager.unregisterListener(this.mSarSensorListener_B);
        }
    }

    public void setAudioCallBack() {
        try {
            this.mAudioFeatureCallback = new AudioFeatureCallback(mContext, this.ARG, new Object());
            this.mAudioFeatures = new AudioFeatures(mContext, this.ARG, (Object) null);
            this.mAudioFeatures.registerAudioFeatureCallback(this.mAudioFeatureCallback, this.ARG, (Object) null);
            SElog.d(TAG, "mAudioFeatures registerAudioFeatureCallback successed!");
        } catch (Exception e) {
            SElog.e(TAG, "construct error--Audio!");
        }
    }

    public void registerProximity() {
        this.mSensorManager.registerListener(this.mProximitySensorListener, this.mProximitySensor, 3);
        SElog.i(TAG, "registerProximity");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getSimIccid(int slotNum) {
        String iccid = "null";
        List<SubscriptionInfo> activeSubInfoList = SubscriptionManager.from(mContext).getActiveSubscriptionInfoList();
        String[] strArr = {"", ""};
        if (activeSubInfoList != null) {
            Iterator<SubscriptionInfo> it = activeSubInfoList.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                SubscriptionInfo subInfo = it.next();
                if (subInfo != null && subInfo.getSimSlotIndex() == slotNum) {
                    iccid = subInfo.getIccId();
                    break;
                }
            }
        }
        SElog.e(TAG, "getSimIccid activeSubInfoList " + activeSubInfoList + "iccid " + iccid);
        return iccid;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean isVSim(String iccid) {
        if (iccid == null) {
            return false;
        }
        if (!iccid.startsWith("89860000000000000001") && !iccid.startsWith("89886920556000843550") && !iccid.startsWith("89862320100000000131")) {
            return false;
        }
        SElog.d(TAG, "Is virtul S");
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isVSim(int slotNum) {
        if (slotNum == 0 && virtualSIMFlagIsTrue()) {
            SElog.d(TAG, "Is virtul");
            return true;
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isWhiteCard(int slotNum) {
        int[] subIds = SubscriptionManager.getSubId(slotNum);
        if (subIds == null || subIds.length <= 0) {
            SElog.d(TAG, "Sub is null");
            return false;
        }
        int subId = subIds[0];
        String imsi = this.mTelephonyManager.createForSubscriptionId(subId).getSubscriberId();
        if (TextUtils.isEmpty(imsi)) {
            return false;
        }
        if (TextUtils.isEmpty(imsi) || !isTestImsi(imsi)) {
            SElog.d(TAG, "is not white S" + slotNum);
            return false;
        }
        SElog.d(TAG, "is white S" + slotNum);
        return true;
    }

    private static boolean isTestImsi(String imsi) {
        return imsi.startsWith("44201") || imsi.startsWith("46099") || imsi.startsWith("001") || imsi.startsWith("002") || imsi.startsWith("003") || imsi.startsWith("004") || imsi.startsWith("005") || imsi.startsWith("006") || imsi.startsWith("007") || imsi.startsWith("008") || imsi.startsWith("009") || imsi.startsWith("010") || imsi.startsWith("011") || imsi.startsWith("012");
    }

    private boolean virtualSIMFlagIsTrue() {
        try {
            int readFlag = SystemProperties.getInt("sys.vivo.factory.virtualsim", 9);
            SElog.d(TAG, "flag = " + readFlag);
            return readFlag == 1;
        } catch (Exception e) {
            SElog.e(TAG, "vs judge throws exception");
            e.printStackTrace();
            return false;
        }
    }

    public VivoSarPowerStateService() {
        this.mProximitySensor = null;
        this.mSarSensor_A = null;
        this.mSarSensor_B = null;
        this.ARG = "ReceiveAudioState";
        this.mPhoneReceverState = -1;
        this.mVivoSarPowerStateController = null;
        this.mVivoGsmStateListener = null;
        this.mVivoWifiFrequencyController = null;
        this.mVivoHallStateController = null;
        this.mVivoCallHoldSideController = null;
        this.mVivoSarPemModeMonitor = null;
        this.mTargetPlatformInfo = 0;
        this.mLastEnDcState = -1;
        this.mContentResolver = null;
        this.mWIFIState = 0;
        this.mHOTSPOTState = 0;
        this.mPhoneCardId = -1;
        this.ignoreNextSarFar = false;
        this.mStepCounterSensor = null;
        this.mProximitySensorListener = new SensorEventListener() { // from class: com.vivo.services.sarpower.VivoSarPowerStateService.1
            @Override // android.hardware.SensorEventListener
            public void onSensorChanged(SensorEvent event) {
                int proximityState = (int) event.values[0];
                SElog.d(VivoSarPowerStateService.TAG, "prox event: " + proximityState);
                VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(proximityState, 0);
                VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
            }

            @Override // android.hardware.SensorEventListener
            public void onAccuracyChanged(Sensor sensor, int accuracy) {
            }
        };
        this.mSarSensorListener_A = new SensorEventListener() { // from class: com.vivo.services.sarpower.VivoSarPowerStateService.2
            @Override // android.hardware.SensorEventListener
            public void onSensorChanged(SensorEvent event) {
                int sarAState = (int) event.values[0];
                int sarAState_CS0 = (int) event.values[1];
                int sarAState_CS1 = (int) event.values[2];
                int sarAState_CS2 = (int) event.values[3];
                if (VivoSarPowerStateService.this.ignoreNextSarFar && sarAState != VivoSarPowerStateService.SAR_NEAR) {
                    SElog.d(VivoSarPowerStateService.TAG, "sar_A event ignoreNextSarFar " + VivoSarPowerStateService.this.ignoreNextSarFar + ", sarAState = " + sarAState);
                    return;
                }
                VivoSarPowerStateService.this.ignoreNextSarFar = false;
                if (VivoSarPowerStateService.mSarForceNear || VivoHallStateController.isForceSarNearByLid()) {
                    if (sarAState == VivoSarPowerStateService.SAR_FAR) {
                        sarAState = VivoSarPowerStateService.SAR_NEAR;
                    }
                    if (sarAState_CS0 == VivoSarPowerStateService.SAR_FAR) {
                        sarAState_CS0 = VivoSarPowerStateService.SAR_NEAR;
                    }
                    if (sarAState_CS1 == VivoSarPowerStateService.SAR_FAR) {
                        sarAState_CS1 = VivoSarPowerStateService.SAR_NEAR;
                    }
                    if (sarAState_CS2 == VivoSarPowerStateService.SAR_FAR) {
                        sarAState_CS2 = VivoSarPowerStateService.SAR_NEAR;
                    }
                    SElog.d(VivoSarPowerStateService.TAG, "force sar to near!");
                }
                if (VivoSarPowerStateService.this.mVivoSarPemModeMonitor != null) {
                    VivoSarPowerStateService.this.mVivoSarPemModeMonitor.sarSenRpt(event);
                }
                VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(sarAState, 4);
                VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(sarAState_CS0, 5);
                VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(sarAState_CS1, 6);
                VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(sarAState_CS2, 7);
                SElog.d(VivoSarPowerStateService.TAG, "sar_A event: " + sarAState + " " + sarAState_CS0 + " " + sarAState_CS1 + " " + sarAState_CS2);
                VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
            }

            @Override // android.hardware.SensorEventListener
            public void onAccuracyChanged(Sensor sensor, int accuracy) {
            }
        };
        this.mSarSensorListener_B = new SensorEventListener() { // from class: com.vivo.services.sarpower.VivoSarPowerStateService.3
            @Override // android.hardware.SensorEventListener
            public void onSensorChanged(SensorEvent event) {
                int sarBState = (int) event.values[0];
                int sarBState_CS0 = (int) event.values[1];
                int sarBState_CS1 = (int) event.values[2];
                int sarBState_CS2 = (int) event.values[3];
                if (VivoSarPowerStateService.this.ignoreNextSarFar && sarBState != VivoSarPowerStateService.SAR_NEAR) {
                    SElog.d(VivoSarPowerStateService.TAG, "sar_B event ignoreNextSarFar " + VivoSarPowerStateService.this.ignoreNextSarFar + ", sarBState = " + sarBState);
                    return;
                }
                VivoSarPowerStateService.this.ignoreNextSarFar = false;
                if (VivoSarPowerStateService.mSarForceNear || VivoHallStateController.isForceSarNearByLid()) {
                    if (sarBState == VivoSarPowerStateService.SAR_FAR) {
                        sarBState = VivoSarPowerStateService.SAR_NEAR;
                    }
                    if (sarBState_CS0 == VivoSarPowerStateService.SAR_FAR) {
                        sarBState_CS0 = VivoSarPowerStateService.SAR_NEAR;
                    }
                    if (sarBState_CS1 == VivoSarPowerStateService.SAR_FAR) {
                        sarBState_CS1 = VivoSarPowerStateService.SAR_NEAR;
                    }
                    if (sarBState_CS2 == VivoSarPowerStateService.SAR_FAR) {
                        sarBState_CS2 = VivoSarPowerStateService.SAR_NEAR;
                    }
                    SElog.d(VivoSarPowerStateService.TAG, "force sar to near!");
                }
                VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(sarBState, 8);
                VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(sarBState_CS0, 9);
                VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(sarBState_CS1, 10);
                VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(sarBState_CS2, 11);
                SElog.d(VivoSarPowerStateService.TAG, "sar_B event: " + sarBState + " " + sarBState_CS0 + " " + sarBState_CS1 + " " + sarBState_CS2);
                VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
            }

            @Override // android.hardware.SensorEventListener
            public void onAccuracyChanged(Sensor sensor, int accuracy) {
            }
        };
        this.mStateChangeReceiver = new BroadcastReceiver() { // from class: com.vivo.services.sarpower.VivoSarPowerStateService.4
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                SElog.d(VivoSarPowerStateService.TAG, "SAR mStateChangeReceiver action:" + action);
                if ("android.intent.action.AIRPLANE_MODE".equals(action)) {
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyForceUpdateState();
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                    return;
                }
                if (VivoSarPowerStateService.ACTION_CARD_CHANGE.equals(action)) {
                    int slotNum = intent.getIntExtra("phone", -1);
                    String iccStateExtra = intent.getStringExtra("ss");
                    SElog.d(VivoSarPowerStateService.TAG, "mCardChangeReceiver: slotNum " + slotNum + ",icc:" + iccStateExtra);
                    Message msg = VivoSarPowerStateService.this.mVivoSarPowerHandler.obtainMessage();
                    msg.what = 0;
                    Bundle bundle = new Bundle();
                    bundle.putInt("slotNum", slotNum);
                    bundle.putString("iccState", iccStateExtra);
                    msg.setData(bundle);
                    VivoSarPowerStateService.this.mVivoSarPowerHandler.sendMessage(msg);
                    return;
                }
                if (VivoSarPowerStateService.ACTION_SCREEN_OFF.equals(action)) {
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyScreenState(0);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                    return;
                }
                if (VivoSarPowerStateService.ACTION_SCREEN_ON.equals(action)) {
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyScreenState(1);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                    return;
                }
                if (VivoSarPowerStateService.ACTION_BOOT_COMPLETE.equals(action)) {
                    if (!VivoSarPowerStateService.platform.equals(NetSchedConfigurator.SOLUTION_SAMSUNG)) {
                        VivoSarPowerStateService.this.mSarPowerObserver = VivoSarPowerStateService.this.new SarPowerObserver();
                    }
                    VivoSarPowerStateService.this.initialPowerState();
                    if (VivoSarPowerStateService.this.mVivoCallHoldSideController != null) {
                        VivoSarPowerStateService.this.mVivoCallHoldSideController.init();
                    }
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyBootCompleted();
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 1500);
                    return;
                }
                if (VivoSarPowerStateService.ACTION_SERVICE_STATE_CHANGED.equals(action)) {
                    ServiceState ss = ServiceState.newFromBundle(intent.getExtras());
                    int currentRilState = ss.getNrState();
                    VivoSarPowerStateService.this.mVivoSarPowerHandler.sendEmptyMessage(2);
                    if (VivoSarPowerStateService.this.mVivoSarPowerStateController.isSupportWifiFrequency() && VivoSarPowerStateService.this.mVivoWifiFrequencyController != null) {
                        VivoSarPowerStateService.this.mVivoWifiFrequencyController.getNetworkFrequencySA(ss);
                    }
                    SElog.d(VivoSarPowerStateService.TAG, "received service state changed, currentRil State: " + currentRilState + " mLastEnDcState=" + VivoSarPowerStateService.this.mLastEnDcState);
                    if (currentRilState == 3 && VivoSarPowerStateService.this.mLastEnDcState != 3) {
                        SElog.d(VivoSarPowerStateService.TAG, "current endc state: 1");
                        VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyForceUpdateState();
                        VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyNeedReset();
                        VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                        VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(1, 13);
                        VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                        VivoSarPowerStateService.this.mVivoSarPowerHandler.sendEmptyMessageDelayed(3, 0L);
                    } else if (currentRilState != 3 && VivoSarPowerStateService.this.mLastEnDcState == 3) {
                        SElog.d(VivoSarPowerStateService.TAG, "current endc state: 0");
                        VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyForceUpdateState();
                        VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyNeedReset();
                        VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                        VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(0, 13);
                        VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                    }
                    if (currentRilState == 3) {
                        VivoSarPowerStateService.this.mVivoSarPowerHandler.removeMessages(4);
                        VivoSarPowerStateService.this.mVivoSarPowerHandler.sendEmptyMessageDelayed(4, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                    }
                    VivoSarPowerStateService.this.mLastEnDcState = currentRilState;
                    return;
                }
                if ("android.net.wifi.STATE_CHANGE".equals(action)) {
                    NetworkInfo info = (NetworkInfo) intent.getParcelableExtra("networkInfo");
                    if (VivoSarPowerStateService.this.mVivoSarPowerStateController.isSupportWifiFrequency()) {
                        VivoSarPowerStateService.this.mVivoSarPowerHandler.sendEmptyMessage(5);
                    }
                    if (info != null && !info.isConnected()) {
                        VivoSarPowerStateService.this.mWIFIState = 0;
                    } else {
                        VivoSarPowerStateService.this.mWIFIState = 1;
                    }
                    SElog.d(VivoSarPowerStateService.TAG, "mWS change to : " + VivoSarPowerStateService.this.mWIFIState);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(VivoSarPowerStateService.this.mWIFIState + VivoSarPowerStateService.this.mHOTSPOTState, 12);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                    return;
                }
                if ("android.net.wifi.WIFI_AP_STATE_CHANGED".equals(action)) {
                    int state = intent.getIntExtra("wifi_state", 14);
                    if (state == 13) {
                        VivoSarPowerStateService.this.mHOTSPOTState = 1;
                    } else {
                        SElog.e(VivoSarPowerStateService.TAG, "SoftAP start failed");
                        VivoSarPowerStateService.this.mHOTSPOTState = 0;
                    }
                    SElog.d(VivoSarPowerStateService.TAG, "mHOTSS change to : " + VivoSarPowerStateService.this.mHOTSPOTState);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(VivoSarPowerStateService.this.mHOTSPOTState + VivoSarPowerStateService.this.mWIFIState, 12);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                    return;
                }
                if (VivoSarPowerStateService.ACTION_SETSARINFO_ON.equals(action)) {
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(1, 88);
                    return;
                }
                if (VivoSarPowerStateService.ACTION_SETSARINFO_OFF.equals(action)) {
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(0, 88);
                    return;
                }
                if (VivoSarPowerStateService.ACTION_EM_ATCOMMAND_DSI.equals(action)) {
                    byte atCommandDsi = (byte) intent.getIntExtra("atCommandDsi", -1);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyForceUpdateState();
                    SElog.d(VivoSarPowerStateService.TAG, "atCommandDsi=" + ((int) atCommandDsi));
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.setATCommandDsi(Byte.valueOf(atCommandDsi));
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                    return;
                }
                if ("android.intent.action.ACTION_POWER_CONNECTED".equals(action)) {
                    VivoSarPowerStateService.mSarForceNear = false;
                    VivoHallStateController.cancelForceSarNear();
                    SElog.d(VivoSarPowerStateService.TAG, "power cancelForceSarNear");
                } else if (VivoSarPowerStateService.ACTION_UPDATE_DSI.equals(action)) {
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyForceUpdateState();
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                } else if (VivoSarPowerStateService.ACTION_PHONE_STATE.equals(action)) {
                    int phoneState = intent.getIntExtra("phoneState", 0);
                    SElog.d(VivoSarPowerStateService.TAG, "phoneState = " + phoneState);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(phoneState, 17);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                }
            }
        };
        this.mSarPowerTestReceiver = new BroadcastReceiver() { // from class: com.vivo.services.sarpower.VivoSarPowerStateService.5
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                SElog.d(VivoSarPowerStateService.TAG, "mSarPowerTestReceiver action:" + action);
                if (VivoSarPowerStateService.ACTION_SAR_POWER_TEST.equals(action)) {
                    int tmpPowerState = intent.getIntExtra(VivoSarPowerStateService.SAR_POWER_STATE_TEST_PARMNAME, -1);
                    SElog.d(VivoSarPowerStateService.TAG, "receiver the powerState:" + tmpPowerState);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifySarPowerTest(tmpPowerState);
                }
            }
        };
        this.mSensorHubObserver = new UEventObserver() { // from class: com.vivo.services.sarpower.VivoSarPowerStateService.6
            public void onUEvent(UEventObserver.UEvent event) {
                try {
                    String state = event.get("SENSOR_HUB_STATE");
                    SElog.d(VivoSarPowerStateService.TAG, "onUEvent state = " + state);
                    if (state.equals("restart") || state.equals("on")) {
                        VivoSarPowerStateService.this.sensorHubReset();
                    }
                } catch (Exception e) {
                    SElog.e(VivoSarPowerStateService.TAG, "onUEvent e:" + e);
                }
            }
        };
        this.mStepListener = new SensorEventListener() { // from class: com.vivo.services.sarpower.VivoSarPowerStateService.7
            @Override // android.hardware.SensorEventListener
            public void onSensorChanged(SensorEvent event) {
                int currentStepCounts = (int) event.values[0];
                SElog.d(VivoSarPowerStateService.TAG, "current StepCounts = " + currentStepCounts);
                if (currentStepCounts >= 10) {
                    VivoSarPowerStateService.mSarForceNear = false;
                    VivoSarPowerStateService.this.mSensorManager.unregisterListener(VivoSarPowerStateService.this.mStepListener);
                }
            }

            @Override // android.hardware.SensorEventListener
            public void onAccuracyChanged(Sensor sensor, int accuracy) {
            }
        };
    }

    public VivoSarPowerStateService(Context context) {
        this.mProximitySensor = null;
        this.mSarSensor_A = null;
        this.mSarSensor_B = null;
        this.ARG = "ReceiveAudioState";
        this.mPhoneReceverState = -1;
        this.mVivoSarPowerStateController = null;
        this.mVivoGsmStateListener = null;
        this.mVivoWifiFrequencyController = null;
        this.mVivoHallStateController = null;
        this.mVivoCallHoldSideController = null;
        this.mVivoSarPemModeMonitor = null;
        this.mTargetPlatformInfo = 0;
        this.mLastEnDcState = -1;
        this.mContentResolver = null;
        this.mWIFIState = 0;
        this.mHOTSPOTState = 0;
        this.mPhoneCardId = -1;
        this.ignoreNextSarFar = false;
        this.mStepCounterSensor = null;
        this.mProximitySensorListener = new SensorEventListener() { // from class: com.vivo.services.sarpower.VivoSarPowerStateService.1
            @Override // android.hardware.SensorEventListener
            public void onSensorChanged(SensorEvent event) {
                int proximityState = (int) event.values[0];
                SElog.d(VivoSarPowerStateService.TAG, "prox event: " + proximityState);
                VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(proximityState, 0);
                VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
            }

            @Override // android.hardware.SensorEventListener
            public void onAccuracyChanged(Sensor sensor, int accuracy) {
            }
        };
        this.mSarSensorListener_A = new SensorEventListener() { // from class: com.vivo.services.sarpower.VivoSarPowerStateService.2
            @Override // android.hardware.SensorEventListener
            public void onSensorChanged(SensorEvent event) {
                int sarAState = (int) event.values[0];
                int sarAState_CS0 = (int) event.values[1];
                int sarAState_CS1 = (int) event.values[2];
                int sarAState_CS2 = (int) event.values[3];
                if (VivoSarPowerStateService.this.ignoreNextSarFar && sarAState != VivoSarPowerStateService.SAR_NEAR) {
                    SElog.d(VivoSarPowerStateService.TAG, "sar_A event ignoreNextSarFar " + VivoSarPowerStateService.this.ignoreNextSarFar + ", sarAState = " + sarAState);
                    return;
                }
                VivoSarPowerStateService.this.ignoreNextSarFar = false;
                if (VivoSarPowerStateService.mSarForceNear || VivoHallStateController.isForceSarNearByLid()) {
                    if (sarAState == VivoSarPowerStateService.SAR_FAR) {
                        sarAState = VivoSarPowerStateService.SAR_NEAR;
                    }
                    if (sarAState_CS0 == VivoSarPowerStateService.SAR_FAR) {
                        sarAState_CS0 = VivoSarPowerStateService.SAR_NEAR;
                    }
                    if (sarAState_CS1 == VivoSarPowerStateService.SAR_FAR) {
                        sarAState_CS1 = VivoSarPowerStateService.SAR_NEAR;
                    }
                    if (sarAState_CS2 == VivoSarPowerStateService.SAR_FAR) {
                        sarAState_CS2 = VivoSarPowerStateService.SAR_NEAR;
                    }
                    SElog.d(VivoSarPowerStateService.TAG, "force sar to near!");
                }
                if (VivoSarPowerStateService.this.mVivoSarPemModeMonitor != null) {
                    VivoSarPowerStateService.this.mVivoSarPemModeMonitor.sarSenRpt(event);
                }
                VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(sarAState, 4);
                VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(sarAState_CS0, 5);
                VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(sarAState_CS1, 6);
                VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(sarAState_CS2, 7);
                SElog.d(VivoSarPowerStateService.TAG, "sar_A event: " + sarAState + " " + sarAState_CS0 + " " + sarAState_CS1 + " " + sarAState_CS2);
                VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
            }

            @Override // android.hardware.SensorEventListener
            public void onAccuracyChanged(Sensor sensor, int accuracy) {
            }
        };
        this.mSarSensorListener_B = new SensorEventListener() { // from class: com.vivo.services.sarpower.VivoSarPowerStateService.3
            @Override // android.hardware.SensorEventListener
            public void onSensorChanged(SensorEvent event) {
                int sarBState = (int) event.values[0];
                int sarBState_CS0 = (int) event.values[1];
                int sarBState_CS1 = (int) event.values[2];
                int sarBState_CS2 = (int) event.values[3];
                if (VivoSarPowerStateService.this.ignoreNextSarFar && sarBState != VivoSarPowerStateService.SAR_NEAR) {
                    SElog.d(VivoSarPowerStateService.TAG, "sar_B event ignoreNextSarFar " + VivoSarPowerStateService.this.ignoreNextSarFar + ", sarBState = " + sarBState);
                    return;
                }
                VivoSarPowerStateService.this.ignoreNextSarFar = false;
                if (VivoSarPowerStateService.mSarForceNear || VivoHallStateController.isForceSarNearByLid()) {
                    if (sarBState == VivoSarPowerStateService.SAR_FAR) {
                        sarBState = VivoSarPowerStateService.SAR_NEAR;
                    }
                    if (sarBState_CS0 == VivoSarPowerStateService.SAR_FAR) {
                        sarBState_CS0 = VivoSarPowerStateService.SAR_NEAR;
                    }
                    if (sarBState_CS1 == VivoSarPowerStateService.SAR_FAR) {
                        sarBState_CS1 = VivoSarPowerStateService.SAR_NEAR;
                    }
                    if (sarBState_CS2 == VivoSarPowerStateService.SAR_FAR) {
                        sarBState_CS2 = VivoSarPowerStateService.SAR_NEAR;
                    }
                    SElog.d(VivoSarPowerStateService.TAG, "force sar to near!");
                }
                VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(sarBState, 8);
                VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(sarBState_CS0, 9);
                VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(sarBState_CS1, 10);
                VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(sarBState_CS2, 11);
                SElog.d(VivoSarPowerStateService.TAG, "sar_B event: " + sarBState + " " + sarBState_CS0 + " " + sarBState_CS1 + " " + sarBState_CS2);
                VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
            }

            @Override // android.hardware.SensorEventListener
            public void onAccuracyChanged(Sensor sensor, int accuracy) {
            }
        };
        this.mStateChangeReceiver = new BroadcastReceiver() { // from class: com.vivo.services.sarpower.VivoSarPowerStateService.4
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                String action = intent.getAction();
                SElog.d(VivoSarPowerStateService.TAG, "SAR mStateChangeReceiver action:" + action);
                if ("android.intent.action.AIRPLANE_MODE".equals(action)) {
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyForceUpdateState();
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                    return;
                }
                if (VivoSarPowerStateService.ACTION_CARD_CHANGE.equals(action)) {
                    int slotNum = intent.getIntExtra("phone", -1);
                    String iccStateExtra = intent.getStringExtra("ss");
                    SElog.d(VivoSarPowerStateService.TAG, "mCardChangeReceiver: slotNum " + slotNum + ",icc:" + iccStateExtra);
                    Message msg = VivoSarPowerStateService.this.mVivoSarPowerHandler.obtainMessage();
                    msg.what = 0;
                    Bundle bundle = new Bundle();
                    bundle.putInt("slotNum", slotNum);
                    bundle.putString("iccState", iccStateExtra);
                    msg.setData(bundle);
                    VivoSarPowerStateService.this.mVivoSarPowerHandler.sendMessage(msg);
                    return;
                }
                if (VivoSarPowerStateService.ACTION_SCREEN_OFF.equals(action)) {
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyScreenState(0);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                    return;
                }
                if (VivoSarPowerStateService.ACTION_SCREEN_ON.equals(action)) {
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyScreenState(1);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                    return;
                }
                if (VivoSarPowerStateService.ACTION_BOOT_COMPLETE.equals(action)) {
                    if (!VivoSarPowerStateService.platform.equals(NetSchedConfigurator.SOLUTION_SAMSUNG)) {
                        VivoSarPowerStateService.this.mSarPowerObserver = VivoSarPowerStateService.this.new SarPowerObserver();
                    }
                    VivoSarPowerStateService.this.initialPowerState();
                    if (VivoSarPowerStateService.this.mVivoCallHoldSideController != null) {
                        VivoSarPowerStateService.this.mVivoCallHoldSideController.init();
                    }
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyBootCompleted();
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 1500);
                    return;
                }
                if (VivoSarPowerStateService.ACTION_SERVICE_STATE_CHANGED.equals(action)) {
                    ServiceState ss = ServiceState.newFromBundle(intent.getExtras());
                    int currentRilState = ss.getNrState();
                    VivoSarPowerStateService.this.mVivoSarPowerHandler.sendEmptyMessage(2);
                    if (VivoSarPowerStateService.this.mVivoSarPowerStateController.isSupportWifiFrequency() && VivoSarPowerStateService.this.mVivoWifiFrequencyController != null) {
                        VivoSarPowerStateService.this.mVivoWifiFrequencyController.getNetworkFrequencySA(ss);
                    }
                    SElog.d(VivoSarPowerStateService.TAG, "received service state changed, currentRil State: " + currentRilState + " mLastEnDcState=" + VivoSarPowerStateService.this.mLastEnDcState);
                    if (currentRilState == 3 && VivoSarPowerStateService.this.mLastEnDcState != 3) {
                        SElog.d(VivoSarPowerStateService.TAG, "current endc state: 1");
                        VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyForceUpdateState();
                        VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyNeedReset();
                        VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                        VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(1, 13);
                        VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                        VivoSarPowerStateService.this.mVivoSarPowerHandler.sendEmptyMessageDelayed(3, 0L);
                    } else if (currentRilState != 3 && VivoSarPowerStateService.this.mLastEnDcState == 3) {
                        SElog.d(VivoSarPowerStateService.TAG, "current endc state: 0");
                        VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyForceUpdateState();
                        VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyNeedReset();
                        VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                        VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(0, 13);
                        VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                    }
                    if (currentRilState == 3) {
                        VivoSarPowerStateService.this.mVivoSarPowerHandler.removeMessages(4);
                        VivoSarPowerStateService.this.mVivoSarPowerHandler.sendEmptyMessageDelayed(4, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                    }
                    VivoSarPowerStateService.this.mLastEnDcState = currentRilState;
                    return;
                }
                if ("android.net.wifi.STATE_CHANGE".equals(action)) {
                    NetworkInfo info = (NetworkInfo) intent.getParcelableExtra("networkInfo");
                    if (VivoSarPowerStateService.this.mVivoSarPowerStateController.isSupportWifiFrequency()) {
                        VivoSarPowerStateService.this.mVivoSarPowerHandler.sendEmptyMessage(5);
                    }
                    if (info != null && !info.isConnected()) {
                        VivoSarPowerStateService.this.mWIFIState = 0;
                    } else {
                        VivoSarPowerStateService.this.mWIFIState = 1;
                    }
                    SElog.d(VivoSarPowerStateService.TAG, "mWS change to : " + VivoSarPowerStateService.this.mWIFIState);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(VivoSarPowerStateService.this.mWIFIState + VivoSarPowerStateService.this.mHOTSPOTState, 12);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                    return;
                }
                if ("android.net.wifi.WIFI_AP_STATE_CHANGED".equals(action)) {
                    int state = intent.getIntExtra("wifi_state", 14);
                    if (state == 13) {
                        VivoSarPowerStateService.this.mHOTSPOTState = 1;
                    } else {
                        SElog.e(VivoSarPowerStateService.TAG, "SoftAP start failed");
                        VivoSarPowerStateService.this.mHOTSPOTState = 0;
                    }
                    SElog.d(VivoSarPowerStateService.TAG, "mHOTSS change to : " + VivoSarPowerStateService.this.mHOTSPOTState);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(VivoSarPowerStateService.this.mHOTSPOTState + VivoSarPowerStateService.this.mWIFIState, 12);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                    return;
                }
                if (VivoSarPowerStateService.ACTION_SETSARINFO_ON.equals(action)) {
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(1, 88);
                    return;
                }
                if (VivoSarPowerStateService.ACTION_SETSARINFO_OFF.equals(action)) {
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(0, 88);
                    return;
                }
                if (VivoSarPowerStateService.ACTION_EM_ATCOMMAND_DSI.equals(action)) {
                    byte atCommandDsi = (byte) intent.getIntExtra("atCommandDsi", -1);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyForceUpdateState();
                    SElog.d(VivoSarPowerStateService.TAG, "atCommandDsi=" + ((int) atCommandDsi));
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.setATCommandDsi(Byte.valueOf(atCommandDsi));
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                    return;
                }
                if ("android.intent.action.ACTION_POWER_CONNECTED".equals(action)) {
                    VivoSarPowerStateService.mSarForceNear = false;
                    VivoHallStateController.cancelForceSarNear();
                    SElog.d(VivoSarPowerStateService.TAG, "power cancelForceSarNear");
                } else if (VivoSarPowerStateService.ACTION_UPDATE_DSI.equals(action)) {
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyForceUpdateState();
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                } else if (VivoSarPowerStateService.ACTION_PHONE_STATE.equals(action)) {
                    int phoneState = intent.getIntExtra("phoneState", 0);
                    SElog.d(VivoSarPowerStateService.TAG, "phoneState = " + phoneState);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(phoneState, 17);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                }
            }
        };
        this.mSarPowerTestReceiver = new BroadcastReceiver() { // from class: com.vivo.services.sarpower.VivoSarPowerStateService.5
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                String action = intent.getAction();
                SElog.d(VivoSarPowerStateService.TAG, "mSarPowerTestReceiver action:" + action);
                if (VivoSarPowerStateService.ACTION_SAR_POWER_TEST.equals(action)) {
                    int tmpPowerState = intent.getIntExtra(VivoSarPowerStateService.SAR_POWER_STATE_TEST_PARMNAME, -1);
                    SElog.d(VivoSarPowerStateService.TAG, "receiver the powerState:" + tmpPowerState);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifySarPowerTest(tmpPowerState);
                }
            }
        };
        this.mSensorHubObserver = new UEventObserver() { // from class: com.vivo.services.sarpower.VivoSarPowerStateService.6
            public void onUEvent(UEventObserver.UEvent event) {
                try {
                    String state = event.get("SENSOR_HUB_STATE");
                    SElog.d(VivoSarPowerStateService.TAG, "onUEvent state = " + state);
                    if (state.equals("restart") || state.equals("on")) {
                        VivoSarPowerStateService.this.sensorHubReset();
                    }
                } catch (Exception e) {
                    SElog.e(VivoSarPowerStateService.TAG, "onUEvent e:" + e);
                }
            }
        };
        this.mStepListener = new SensorEventListener() { // from class: com.vivo.services.sarpower.VivoSarPowerStateService.7
            @Override // android.hardware.SensorEventListener
            public void onSensorChanged(SensorEvent event) {
                int currentStepCounts = (int) event.values[0];
                SElog.d(VivoSarPowerStateService.TAG, "current StepCounts = " + currentStepCounts);
                if (currentStepCounts >= 10) {
                    VivoSarPowerStateService.mSarForceNear = false;
                    VivoSarPowerStateService.this.mSensorManager.unregisterListener(VivoSarPowerStateService.this.mStepListener);
                }
            }

            @Override // android.hardware.SensorEventListener
            public void onAccuracyChanged(Sensor sensor, int accuracy) {
            }
        };
        mContext = context;
        if (VivoSarPowerStateController.isSupportSar()) {
            this.mSensorManager = (SensorManager) mContext.getSystemService("sensor");
            this.mProximitySensor = this.mSensorManager.getDefaultSensor(8);
            this.mTelephonyManager = (TelephonyManager) mContext.getSystemService(TelephonyManager.class);
            SystemProperties.set("sys.sar.dsi", String.valueOf(0));
            if (platform.equals(NetSchedConfigurator.SOLUTION_QCOM)) {
                this.mTargetPlatformInfo = 1;
                this.mVivoSarPowerStateController = new VivoQcomSarPowerStateController(this, context);
            } else if (platform.equals(NetSchedConfigurator.SOLUTION_SAMSUNG)) {
                this.mTargetPlatformInfo = 4;
                this.mVivoSarPowerStateController = new VivoSamsungSarPowerStateController(this, context);
            } else if (SensorConfig.isMtkSupportDsiCommand()) {
                this.mTargetPlatformInfo = 2;
                this.mVivoSarPowerStateController = new VivoMtkNewSarPowerStateController(this, context);
            } else {
                this.mTargetPlatformInfo = 2;
                this.mVivoSarPowerStateController = new VivoMtkSarPowerStateController(this, context);
            }
            if (SensorConfig.isUseGsm900()) {
                this.mVivoGsmStateListener = new VivoGsmStateListener(context, this.mVivoSarPowerStateController);
            }
            mSarForceNear = this.mVivoSarPowerStateController.bootForceSarNear();
            IntentFilter mStateChangeFilter = new IntentFilter();
            mStateChangeFilter.addAction(ACTION_BOOT_COMPLETE);
            mStateChangeFilter.addAction("android.intent.action.AIRPLANE_MODE");
            mStateChangeFilter.addAction(ACTION_SCREEN_ON);
            mStateChangeFilter.addAction(ACTION_SCREEN_OFF);
            mStateChangeFilter.addAction(ACTION_CARD_CHANGE);
            mStateChangeFilter.addAction(ACTION_SERVICE_STATE_CHANGED);
            mStateChangeFilter.addAction(ACTION_UPDATE_DSI);
            mStateChangeFilter.addAction("android.net.wifi.STATE_CHANGE");
            mStateChangeFilter.addAction("android.net.wifi.WIFI_AP_STATE_CHANGED");
            mThread = new HandlerThread(TAG);
            mThread.start();
            this.mMainLooper = mThread.getLooper();
            this.mVivoSarPowerHandler = new VivoSarPowerHandler(this.mMainLooper);
            this.mVivoSarPowerHandler.sendEmptyMessage(1);
            mStateChangeFilter.addAction(ACTION_SETSARINFO_ON);
            mStateChangeFilter.addAction(ACTION_SETSARINFO_OFF);
            mStateChangeFilter.addAction(ACTION_EM_ATCOMMAND_DSI);
            mStateChangeFilter.addAction("android.intent.action.ACTION_POWER_CONNECTED");
            if (this.mVivoSarPowerStateController.isSupportSattlite()) {
                mStateChangeFilter.addAction(ACTION_PHONE_STATE);
            }
            mContext.registerReceiver(this.mStateChangeReceiver, mStateChangeFilter, 2);
            try {
                ServiceState servicestate = new ServiceState();
                int currentRilState = servicestate.getNrState();
                SElog.d(TAG, "received service state changed, currentRil State: " + currentRilState);
                if (currentRilState == 3) {
                    SElog.d(TAG, "mLastEnDcState: " + this.mLastEnDcState + ", force sar and reset");
                    this.mVivoSarPowerStateController.notifyForceUpdateState();
                    this.mVivoSarPowerStateController.notifyNeedReset();
                    this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                    this.mVivoSarPowerStateController.notifyStateChange(1, 13);
                    this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                } else if (currentRilState != 3) {
                    SElog.d(TAG, "mLastEnDcState: " + this.mLastEnDcState + ", force sar and reset");
                    this.mVivoSarPowerStateController.notifyForceUpdateState();
                    this.mVivoSarPowerStateController.notifyNeedReset();
                    this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                    this.mVivoSarPowerStateController.notifyStateChange(0, 13);
                    this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                }
                this.mLastEnDcState = currentRilState;
            } catch (Exception e) {
                SElog.e(TAG, "servicestate has some error");
            }
            if (this.mVivoSarPowerStateController.isSupportWifiFrequency()) {
                this.mVivoWifiFrequencyController = new VivoWifiFrequencyController(mContext, this.mVivoSarPowerStateController, this.mVivoSarPowerHandler);
            }
            this.mSensorHubObserver.startObserving(SENSOR_SUB_UEVENT_MATCH);
            if (this.mVivoSarPowerStateController.isAdaptHall()) {
                this.mVivoHallStateController = new VivoHallStateController(mContext, this.mVivoSarPowerStateController, this.mMainLooper);
            }
            this.mVivoCallHoldSideController = new VivoCallHoldSideController(mContext, this.mVivoSarPowerStateController, this.mMainLooper);
            this.mVivoSarPemModeMonitor = new VivoSarPemModeMonitor(mContext, this.mVivoSarPowerStateController, this.mMainLooper);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initialPowerState() {
        if (this.mVivoSarPowerStateController.initialPowerState()) {
            IntentFilter filterSarPowerTest = new IntentFilter();
            filterSarPowerTest.addAction(ACTION_SAR_POWER_TEST);
            mContext.registerReceiver(this.mSarPowerTestReceiver, filterSarPowerTest, 2);
        } else if (!platform.equals(NetSchedConfigurator.SOLUTION_SAMSUNG)) {
            sarPowerSwitchEnable(0);
        }
    }

    public int sarPowerSwitchEnable(int enable) {
        int ret = nativeHandleSarPowerEnable(enable);
        if (ret < 0) {
            SElog.d(TAG, "SarPowerSwitchEnable write fail : " + ret);
        }
        SElog.d(TAG, "SarPowerSwitchEnable write enable : " + enable);
        return 0;
    }

    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (args != null && args.length > 0 && DUMP_MAGIC_WORD.equals(args[0])) {
            this.mVivoSarPowerStateController.dump(pw);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getNetworkFrequencyNSA() {
        if (this.mVivoSarPowerStateController.isSupportWifiFrequency() && this.mVivoWifiFrequencyController != null) {
            this.mVivoWifiFrequencyController.getNetworkFrequencyNSA(this.mPhoneCardId);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getWifiFrequency() {
        if (this.mVivoSarPowerStateController.isSupportWifiFrequency() && this.mVivoWifiFrequencyController != null) {
            this.mVivoWifiFrequencyController.getWifiFrequency();
        }
    }

    public void sensorHubReset() {
        this.ignoreNextSarFar = true;
        int sarAState = SAR_UnKonwnStatus;
        int sarAState_CS0 = SAR_UnKonwnStatus;
        int sarAState_CS1 = SAR_UnKonwnStatus;
        int sarAState_CS2 = SAR_UnKonwnStatus;
        this.mVivoSarPowerStateController.notifyStateChange(sarAState, 4);
        this.mVivoSarPowerStateController.notifyStateChange(sarAState_CS0, 5);
        this.mVivoSarPowerStateController.notifyStateChange(sarAState_CS1, 6);
        this.mVivoSarPowerStateController.notifyStateChange(sarAState_CS2, 7);
        SElog.d(TAG, "sar_A event: " + sarAState + " " + sarAState_CS0 + " " + sarAState_CS1 + " " + sarAState_CS2);
        this.mVivoSarPowerStateController.handleSarMessage(0, 0);
        if (this.mVivoCallHoldSideController != null) {
            this.mVivoCallHoldSideController.updateInfo(0, 2);
        }
        if (this.mVivoSarPemModeMonitor != null) {
            this.mVivoSarPemModeMonitor.sensorHubReset();
        }
    }

    public void monitorGameMode() {
        if (this.mResolver == null) {
            this.mResolver = mContext.getContentResolver();
        }
        if (this.mSettingObserver == null) {
            this.mSettingObserver = new SettingsObserver(this.mVivoSarPowerHandler);
        }
        if (this.mResolver != null && this.mSettingObserver != null) {
            this.mResolver.registerContentObserver(Settings.System.getUriFor("is_game_mode"), true, this.mSettingObserver, -1);
        }
    }

    public void monitorSatelliteMode() {
        if (this.mResolver == null) {
            this.mResolver = mContext.getContentResolver();
        }
        if (this.mSettingObserver == null) {
            this.mSettingObserver = new SettingsObserver(this.mVivoSarPowerHandler);
        }
        if (this.mResolver != null && this.mSettingObserver != null) {
            this.mResolver.registerContentObserver(Settings.Global.getUriFor(SATELLITE_STATE), true, this.mSettingObserver, -1);
        }
    }

    private final class SettingsObserver extends ContentObserver {
        public SettingsObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            try {
                if (Settings.System.getUriFor("is_game_mode").equals(uri)) {
                    int i = 1;
                    if (Settings.System.getIntForUser(VivoSarPowerStateService.this.mResolver, "is_game_mode", 0, ActivityManager.getCurrentUser()) != 1) {
                        i = 0;
                    }
                    int mode = i;
                    SElog.e(VivoSarPowerStateService.TAG, "gameMode: " + mode);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.notifyStateChange(mode, 14);
                    VivoSarPowerStateService.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                } else if (Settings.Global.getUriFor(VivoSarPowerStateService.SATELLITE_STATE).equals(uri)) {
                    VivoSarPowerStateService.this.mVivoSarPowerHandler.removeMessages(7);
                    VivoSarPowerStateService.this.mVivoSarPowerHandler.sendEmptyMessageDelayed(7, 7000L);
                }
            } catch (Exception e) {
                SElog.e(VivoSarPowerStateService.TAG, "SettingsObserver failed: " + e);
            }
        }
    }
}
