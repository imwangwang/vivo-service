package com.android.server.vibrator;

import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.provider.Settings;
import android.text.TextUtils;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.vibrator.IVivoVibratorService;
import com.vivo.services.vivo4dgamevibrator.Vivo4DGameVibratorService;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoVibratorServiceImpl implements IVivoVibratorService {
    private static final int GEAR_PRESS_KEY_INTENSITY_HIGH = 3;
    private static final int GEAR_PRESS_KEY_INTENSITY_LOW = 1;
    private static final int GEAR_PRESS_KEY_INTENSITY_MIDDLE = 2;
    private static final int GEAR_PRESS_KEY_INTENSITY_OFF = 0;
    private static final String KEY_VIBRATOR_MAP = "vibrator_map";
    private static final int LEFT_MOTOR = 1;
    private static final int MSG_ABNORMAL_C_D = 2;
    private static final int MSG_NORMAL_C_D = 1;
    private static final String PRESS_KEY_LEFT_INTENSITY = "haptic_left_pressure_button_intensity";
    private static final String PRESS_KEY_RIGHT_INTENSITY = "haptic_right_pressure_button_intensity";
    public static final int RICHTAP_ALGO_AAC = 2;
    public static final int RICHTAP_ALGO_NONE = 0;
    public static final int RICHTAP_ALGO_VIVO = 1;
    private static final int RIGHT_MOTOR = 0;
    private static final String SPLIT_COMMA = ",";
    private static final String SPLIT_SEMICOLON = ";";
    private static final String TAG = "VivoVibratorServiceImpl";
    private static final String VCD_THREAD_NAME = "VCD";
    private static final String XSPACE_PROCESS_KEEP_LIST = "xspace_process_keep_list";
    private CDHandler mCDHandler;
    private HandlerThread mCDThread;
    private final Context mContext;
    private final Handler mH;
    private int mLastLeftPressKeyIntensity;
    private int mLastRightPressKeyIntensity;
    private int mLeftPressKeyIntensity;
    private int mRightPressKeyIntensity;
    private SettingsVibrationObserver mSettingObserver;
    private static final int IS_LINER_MOTOR = SystemProperties.getInt(Vivo4DGameVibratorService.PROP_DEVICE_SUPPORT_GAME_EFFECT, 0);
    private static final String PROJECT_NAME = SystemProperties.get(LcmProperty.VIVO_PRODUCT_MODEL_BBK);
    private final Object mIntensitySettingLock = new Object();
    private final Object mIdCheckLock = new Object();
    private VCDMap normalMap = new VCDMap(1);
    private VCDMap abnormalMap = new VCDMap(2);
    private List<String> mDisableVibrators = new ArrayList();

    static native void SetCameraVibrator(int i);

    static native void SetTriggerVibrateIntensity(int i, int i2);

    static native void cancelAacRichtap();

    static native void cancelVivoRichtap();

    static native int getVibrationInfo(int i, int i2);

    static native void init(IVivoVibratorService.OnRichtapVibrationListener onRichtapVibrationListener);

    static native boolean isEffectNoSupported(int i);

    static native boolean performAacRichtap(int i, int i2, int i3, int i4, int[] iArr);

    static native int performVivoRichtap(long j, int i, int i2, int i3, int i4, int[] iArr);

    static native void sendParameterToNative(int i, int i2, int i3);

    public VivoVibratorServiceImpl(Handler handler, Context context) {
        this.mH = handler;
        this.mContext = context;
        this.mSettingObserver = new SettingsVibrationObserver(this.mH);
        updateVibratorSetting(true);
        registerVibratorIntensityObserver();
        this.mCDThread = new HandlerThread(VCD_THREAD_NAME);
        this.mCDThread.start();
        this.mCDHandler = new CDHandler(this.mCDThread.getLooper());
        registerXspaceContentObserver(this.mH);
        String xspaceProcessKeepList = Settings.Secure.getString(this.mContext.getContentResolver(), "xspace_process_keep_list");
        analysisDisableVibratorInfos(xspaceProcessKeepList);
    }

    private void registerVibratorIntensityObserver() {
        registerSettingsObserver(Settings.System.getUriFor(PRESS_KEY_RIGHT_INTENSITY));
        registerSettingsObserver(Settings.System.getUriFor(PRESS_KEY_LEFT_INTENSITY));
    }

    private void registerSettingsObserver(Uri settingUri) {
        this.mContext.getContentResolver().registerContentObserver(settingUri, true, this.mSettingObserver, -1);
    }

    private void setPressKeyIntensityToNative(int mLeftPressKeyIntensity, int mRightPressKeyIntensity) {
        if (IS_LINER_MOTOR != 1) {
            VSlog.e(TAG, "Not support vibrator setting");
            return;
        }
        VSlog.d(TAG, "mLeftPressKeyIntensity:" + mLeftPressKeyIntensity + "  mLastLeftPressKeyIntensity:" + this.mLastLeftPressKeyIntensity + "  mRightPressKeyIntensity:" + mRightPressKeyIntensity + "  mLastRightPressKeyIntensity:" + this.mLastRightPressKeyIntensity);
        int left_idx = 1;
        int right_idx = 0;
        if ("PD2049".equals(PROJECT_NAME) || "PD2049F_EX".equals(PROJECT_NAME)) {
            left_idx = 0;
            right_idx = 1;
        }
        if (mLeftPressKeyIntensity != this.mLastLeftPressKeyIntensity) {
            if (mLeftPressKeyIntensity > 3 || mLeftPressKeyIntensity < 0) {
                mLeftPressKeyIntensity = 0;
            }
            SetTriggerVibrateIntensity(left_idx, mLeftPressKeyIntensity);
            this.mLastLeftPressKeyIntensity = mLeftPressKeyIntensity;
        }
        if (mRightPressKeyIntensity != this.mLastRightPressKeyIntensity) {
            if (mRightPressKeyIntensity > 3 || mRightPressKeyIntensity < 0) {
                mRightPressKeyIntensity = 0;
            }
            SetTriggerVibrateIntensity(right_idx, mRightPressKeyIntensity);
            this.mLastRightPressKeyIntensity = mRightPressKeyIntensity;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateVibratorSetting(boolean isBoot) {
        synchronized (this.mIntensitySettingLock) {
            if (isBoot) {
                boolean leftRet = Settings.System.putIntForUser(this.mContext.getContentResolver(), PRESS_KEY_LEFT_INTENSITY, -1, -2);
                boolean rightRet = Settings.System.putIntForUser(this.mContext.getContentResolver(), PRESS_KEY_RIGHT_INTENSITY, -1, -2);
                VSlog.d(TAG, "On boot, leftRet ---> " + (leftRet ? "true" : "false") + "  rightRet ---> " + (rightRet ? "true" : "false"));
                setPressKeyIntensityToNative(-1, -1);
            } else {
                this.mLeftPressKeyIntensity = Settings.System.getIntForUser(this.mContext.getContentResolver(), PRESS_KEY_LEFT_INTENSITY, 0, -2);
                this.mRightPressKeyIntensity = Settings.System.getIntForUser(this.mContext.getContentResolver(), PRESS_KEY_RIGHT_INTENSITY, 0, -2);
                setPressKeyIntensityToNative(this.mLeftPressKeyIntensity, this.mRightPressKeyIntensity);
            }
        }
    }

    private final class SettingsVibrationObserver extends ContentObserver {
        public SettingsVibrationObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean SelfChange) {
            VivoVibratorServiceImpl.this.updateVibratorSetting(false);
        }
    }

    public int passParameterToNative(int vibId, int type, int value) {
        sendParameterToNative(vibId, type, value);
        return 0;
    }

    public int getVibrationInfoFromNative(int vibId, int type) {
        return getVibrationInfo(vibId, type);
    }

    public int initHe(IVivoVibratorService.OnRichtapVibrationListener callback) {
        init(callback);
        return 0;
    }

    public boolean isEffectIdSupported(int effectID) {
        boolean ret;
        synchronized (this.mIdCheckLock) {
            ret = isEffectNoSupported(effectID);
        }
        return ret;
    }

    public void lraplaySetCamera(int val) {
        VSlog.e(TAG, "lraplaySetCamera" + val);
        SetCameraVibrator(val);
    }

    public int startRichtapVibration(int amp, int freq, int[] pattern, int algo, long vibId) {
        if (pattern != null && pattern.length != 0) {
            switch (algo) {
                case 1:
                    int len = performVivoRichtap(vibId, 1, 0, amp, freq, pattern);
                    return len;
                case 2:
                    performAacRichtap(1, 0, amp, freq, pattern);
                    return -1;
                default:
                    return -1;
            }
        }
        VSlog.e(TAG, "Pattern null error");
        return 0;
    }

    public void cancelRichtapVibration(int algo) {
        switch (algo) {
            case 1:
                cancelVivoRichtap();
                break;
            case 2:
                cancelAacRichtap();
                break;
        }
    }

    public void systemToSendMessage(HashMap<String, String> vibratorMap, int msg_type) {
        if (vibratorMap == null) {
            VSlog.e(TAG, "VCD data error");
            return;
        }
        if (msg_type != 1 && msg_type != 2) {
            VSlog.e(TAG, "Invalid msg tyep: " + msg_type);
            return;
        }
        Message msg = this.mCDHandler.obtainMessage(msg_type);
        Bundle bundle = new Bundle();
        bundle.putSerializable(KEY_VIBRATOR_MAP, vibratorMap);
        msg.setData(bundle);
        this.mCDHandler.sendMessageDelayed(msg, 0L);
    }

    private class CDHandler extends Handler {
        public CDHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    VivoVibratorServiceImpl.this.normalMap.reportMsg(msg);
                    break;
                case 2:
                    VivoVibratorServiceImpl.this.abnormalMap.reportMsg(msg);
                    break;
                default:
                    VSlog.d(VivoVibratorServiceImpl.TAG, "Invalid message type");
                    break;
            }
        }
    }

    private final class VCDMap {
        private static final String END_TIME = "end_time";
        private static final String MODULE_ID = "F321";
        private static final String SHOCK = "shock";
        private static final String START_TIME = "start_time";
        private List<HashMap<String, String>> VIBRATOR_LIST = new ArrayList();
        private String eventId;
        private int msgType;
        private long startTime;

        public VCDMap(int msgType) {
            this.msgType = msgType;
            if (msgType == 1) {
                this.eventId = "F321|10001";
            } else {
                this.eventId = "F321|10003";
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void reportMsg(Message message) {
            try {
                if (this.VIBRATOR_LIST.size() == 0) {
                    this.startTime = System.currentTimeMillis();
                }
                HashMap<String, String> vibratorMap = (HashMap) message.getData().getSerializable(VivoVibratorServiceImpl.KEY_VIBRATOR_MAP);
                this.VIBRATOR_LIST.add(vibratorMap);
                if (this.VIBRATOR_LIST.size() == 10) {
                    HashMap<String, String> uploadMap = new HashMap<>();
                    uploadMap.put("start_time", String.valueOf(this.startTime));
                    uploadMap.put("end_time", String.valueOf(System.currentTimeMillis()));
                    if (this.msgType == 1) {
                        uploadMap.put("uuid", UUID.randomUUID().toString());
                        uploadMap.put(SHOCK, this.VIBRATOR_LIST.toString());
                        VSlog.d(VivoVibratorServiceImpl.TAG, "VCD full, vibrator Map=" + uploadMap);
                    } else {
                        List<JSONObject> VIBRTOR_JSON_LIST = new ArrayList<>();
                        for (HashMap<String, String> element : this.VIBRATOR_LIST) {
                            VIBRTOR_JSON_LIST.add(new JSONObject(element));
                        }
                        uploadMap.put(SHOCK, VIBRTOR_JSON_LIST.toString());
                        VSlog.d(VivoVibratorServiceImpl.TAG, "Full json == " + uploadMap);
                    }
                    EventTransfer.getInstance().singleEvent(MODULE_ID, this.eventId, System.currentTimeMillis(), 0L, uploadMap);
                }
                VSlog.d(VivoVibratorServiceImpl.TAG, "VCD vibrator map ==" + vibratorMap);
                if (this.VIBRATOR_LIST.size() >= 10) {
                    this.VIBRATOR_LIST.clear();
                }
            } catch (Exception e) {
                VSlog.e(VivoVibratorServiceImpl.TAG, "set VCD vibrator error;" + e);
                if (this.VIBRATOR_LIST.size() >= 10) {
                    this.VIBRATOR_LIST.clear();
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void analysisDisableVibratorInfos(String info) {
        this.mDisableVibrators.clear();
        VSlog.d(TAG, "info = " + info);
        if (TextUtils.isEmpty(info)) {
            return;
        }
        String[] singleInfos = info.split(SPLIT_SEMICOLON);
        for (String singleInfo : singleInfos) {
            if (!TextUtils.isEmpty(singleInfo) && singleInfo.contains(",")) {
                this.mDisableVibrators.add(singleInfo);
            }
        }
    }

    public boolean isDisableByUidAndPackage(String pkg, String uid) {
        if (TextUtils.isEmpty(pkg) || TextUtils.isEmpty(uid)) {
            return false;
        }
        String packageAndUid = pkg + "," + uid;
        return this.mDisableVibrators.contains(packageAndUid);
    }

    private void registerXspaceContentObserver(Handler handler) {
        ContentObserver xspaceContentObserver = new ContentObserver(handler) { // from class: com.android.server.vibrator.VivoVibratorServiceImpl.1
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange) {
                String xspaceProcessKeepList = Settings.Secure.getString(VivoVibratorServiceImpl.this.mContext.getContentResolver(), "xspace_process_keep_list");
                VivoVibratorServiceImpl.this.analysisDisableVibratorInfos(xspaceProcessKeepList);
            }
        };
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor("xspace_process_keep_list"), false, xspaceContentObserver);
    }
}
