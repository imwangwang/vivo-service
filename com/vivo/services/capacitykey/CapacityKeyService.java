package com.vivo.services.capacitykey;

import android.app.ActivityManagerNative;
import android.app.IActivityManager;
import android.app.IVivoProcessObserver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.display.DisplayManager;
import android.hardware.display.VivoDisplayModule;
import android.hardware.display.VivoDisplayStateManager;
import android.net.Uri;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Message;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.provider.Settings;
import android.telephony.PhoneStateListener;
import android.telephony.TelephonyManager;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.WindowManager;
import com.android.server.display.color.colormanager.VivoColorModeController;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.touchscreen.touchvcd.VtsVcdLabel;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import vivo.app.capacitykey.ICapacityKey;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class CapacityKeyService extends ICapacityKey.Stub {
    private static final String BBK_LAUNCHER = "com.bbk.launcher2";
    private static final int DISPALY_ID_BACK = 4096;
    private static final int DISPALY_ID_MAIN = 0;
    private static final String DRIVER_CMD_PROX = "vf_prox";
    public static final String KEY_GAME_MODE = "is_game_mode";
    public static final String KEY_GAME_SPACE = "is_game_space";
    public static final String PRESS_ABS = "screen_pressure_coordinate";
    public static final String PRESS_SWITCH = "press_switch";
    public static final String PRESS_TRIGGER_GAMEZONE = "press_trigger_gamezone";
    private static final String TAG = "CapacityKeyService";
    private static final String fwverfilepath = "sys/vforce/fw_version";
    private static IActivityManager mIActivityManager = null;
    private static final String modidfilepath = "sys/vforce/module_id";
    private String firmwareVersion;
    private Handler handler;
    HandlerThread ht;
    private String last_switchinfo;
    public Handler mCapacityCntlHandler;
    public CapacityController mCapacityController;
    private Context mContext;
    private boolean mFactorySwitch;
    private DisplayMonitor mMainDisplayMonitor;
    private ProximitySensorMonitor mProximitySensorMonitor;
    private SensorManager mSensorManager;
    private String modId;
    private int switch_info_left;
    private int switch_info_right;
    private Handler vcodeHandler;
    public LinkedHashMap<String, String> vcodeParams;
    private static final long VCD_DAY_REPORT_PERIOD = SystemProperties.getLong("sys.touch.vcd.period", 24);
    private static boolean last_leftswitch_flag = false;
    private static boolean last_rightswitch_flag = false;
    private String PACKAGE_NAME = null;
    private String PACKAGE_NAME_BACK = null;
    private int package_num = 0;
    private boolean last_lcd_state = false;
    private int lastCameraState = 0;
    private int mMaxWidth = 0;
    private int mMaxHeight = 0;
    private int mSysWidth = 0;
    private int mSysHeight = 0;
    private boolean isGameMode = false;
    private int press_count_right = 0;
    private int press_count_left = 0;
    private int gsp_enter_count = 0;
    private int unexpect_count = 0;
    private int left_abs_sum = 0;
    private int right_abs_sum = 0;
    private final String VCD_TOUCH_MODULE_ID = VtsVcdLabel.Module_Vcode_Vts;
    private final String VCD_VFORCE_INFO_ID = "K322|10038";
    PhoneStateListener mPhoneStateListener = new PhoneStateListener() { // from class: com.vivo.services.capacitykey.CapacityKeyService.1
        @Override // android.telephony.PhoneStateListener
        public void onCallStateChanged(int state, String incomingNumber) {
            VSlog.d(CapacityKeyService.TAG, "onCallStateChanged state is " + state);
            switch (state) {
                case 0:
                    CapacityKeyService.this.SetServiceState("CALL_NONE".getBytes());
                    break;
                case 1:
                case 2:
                    CapacityKeyService.this.SetServiceState("CALLING".getBytes());
                    break;
            }
        }
    };
    private IVivoProcessObserver mProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.vivo.services.capacitykey.CapacityKeyService.4
        public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
            VSlog.d(CapacityKeyService.TAG, "foregroundActivities detected uid=" + uid + " appName=" + packageName + " state=" + foregroundActivities);
            try {
                if (foregroundActivities) {
                    CapacityKeyService.this.PACKAGE_NAME = packageName;
                    VSlog.d(CapacityKeyService.TAG, "foreground: " + CapacityKeyService.this.PACKAGE_NAME);
                    CapacityKeyService.this.package_num++;
                } else {
                    CapacityKeyService.this.PACKAGE_NAME_BACK = packageName;
                    VSlog.d(CapacityKeyService.TAG, "background: " + CapacityKeyService.this.PACKAGE_NAME_BACK);
                    CapacityKeyService.this.package_num++;
                }
                if (CapacityKeyService.this.package_num >= 2 && CapacityKeyService.this.PACKAGE_NAME != CapacityKeyService.this.PACKAGE_NAME_BACK) {
                    CapacityKeyService.this.package_num = 0;
                    if (CapacityKeyService.this.PACKAGE_NAME == "com.bbk.launcher2") {
                        CapacityKeyService.this.SetServiceState("BBK_LAUNCHER".getBytes());
                    } else {
                        CapacityKeyService.this.SetServiceState("NOT_BBK_LAUNCHER".getBytes());
                    }
                }
            } catch (Exception e) {
                VSlog.d(CapacityKeyService.TAG, "Failed in TouchscreenSetAppCode");
            }
        }

        public void onProcessStateChanged(int pid, int uid, int importance) {
        }

        public void onProcessDied(int pid, int uid, String packageName, String processName) {
        }

        public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
        }

        public void onProcessCreated(int pid, int uid, String packageName, String processName) {
        }
    };
    private final ContentObserver mGameModeObserver = new ContentObserver(new Handler()) { // from class: com.vivo.services.capacitykey.CapacityKeyService.5
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (Settings.System.getUriFor("is_game_mode").equals(uri)) {
                if (CapacityKeyService.isInGameMode(CapacityKeyService.this.mContext)) {
                    VSlog.d(CapacityKeyService.TAG, "enter game mode");
                    CapacityKeyService.this.isGameMode = true;
                    CapacityKeyService.this.SetServiceState("GAME_IN".getBytes());
                } else {
                    VSlog.d(CapacityKeyService.TAG, "out game mode");
                    CapacityKeyService.this.isGameMode = false;
                    CapacityKeyService.this.SetServiceState("GAME_OUT".getBytes());
                }
            }
            if (Settings.Global.getUriFor("is_game_space").equals(uri)) {
                if (CapacityKeyService.isInGameSpace(CapacityKeyService.this.mContext)) {
                    VSlog.d(CapacityKeyService.TAG, "enter game space");
                    CapacityKeyService.this.SetServiceState("GAME_SPACE_IN".getBytes());
                } else {
                    VSlog.d(CapacityKeyService.TAG, "out game space");
                    CapacityKeyService.this.SetServiceState("GAME_SPACE_OUT".getBytes());
                }
            }
            if (Settings.Global.getUriFor(CapacityKeyService.PRESS_ABS).equals(uri)) {
                String pressAbs = CapacityKeyService.this.getPressCoordinate(CapacityKeyService.this.mContext);
                VSlog.d(CapacityKeyService.TAG, "get abs :" + pressAbs);
                CapacityKeyService.this.SetServiceState(("ABS" + pressAbs).getBytes());
            }
            if (Settings.System.getUriFor(CapacityKeyService.PRESS_SWITCH).equals(uri)) {
                String switchInfo = CapacityKeyService.parsePressInfo(CapacityKeyService.this.mContext);
                if (switchInfo.charAt(1) != CapacityKeyService.this.last_switchinfo.charAt(1)) {
                    if (switchInfo.charAt(1) == '0' && CapacityKeyService.this.switch_info_right < 10000) {
                        CapacityKeyService.this.switch_info_right++;
                    }
                    if (switchInfo.charAt(1) == '1' && CapacityKeyService.this.switch_info_right < 10000) {
                        CapacityKeyService.this.switch_info_right += 3;
                    }
                }
                if (switchInfo.charAt(0) != CapacityKeyService.this.last_switchinfo.charAt(0)) {
                    if (switchInfo.charAt(0) == '0' && CapacityKeyService.this.switch_info_left < 10000) {
                        CapacityKeyService.this.switch_info_left++;
                    }
                    if (switchInfo.charAt(0) == '1' && CapacityKeyService.this.switch_info_left < 10000) {
                        CapacityKeyService.this.switch_info_left += 3;
                    }
                }
                VSlog.d(CapacityKeyService.TAG, "switch_info_left = " + CapacityKeyService.this.switch_info_left + "switch_info_right = " + CapacityKeyService.this.switch_info_right);
                CapacityKeyService.this.last_switchinfo = switchInfo;
            }
        }
    };

    private class DisplayMonitor implements DisplayManager.DisplayListener, VivoDisplayStateManager.DisplayContentListener {
        private static final String DISPLAY_EVENT_ADD = "display added";
        private static final String DISPLAY_EVENT_CHANGED = "display changed";
        private static final String DISPLAY_EVENT_REMOVE = " display removed";
        private int mDisplayId;
        private DisplayManager mDisplayManager;
        private VivoDisplayStateManager mVivoDisplayStateManager;
        private int mDisplayRotation = -1;
        private int mBrightness = 1;

        private void updateDisplayState(Display display) {
            int rotation = display.getRotation();
            VSlog.d(CapacityKeyService.TAG, "mDisplayId =" + this.mDisplayId + " rotation = " + rotation + " mBrightness =" + this.mBrightness);
            if (this.mDisplayRotation != rotation) {
                if (rotation == 1) {
                    CapacityKeyService.this.SetServiceState("ROTATION:0".getBytes());
                } else if (rotation == 3) {
                    CapacityKeyService.this.SetServiceState("ROTATION:2".getBytes());
                } else {
                    CapacityKeyService.this.SetServiceState("ROTATION:1".getBytes());
                }
                this.mDisplayRotation = rotation;
            }
        }

        public void setBrightness(int brightness) {
            Display display = this.mDisplayManager.getDisplay(this.mDisplayId);
            this.mBrightness = brightness;
            if (display != null) {
                updateDisplayState(display);
            }
        }

        public DisplayMonitor(Context context, int displayId) {
            this.mDisplayManager = (DisplayManager) context.getSystemService("display");
            this.mVivoDisplayStateManager = (VivoDisplayStateManager) context.getSystemService("vivo_display_state");
            this.mDisplayId = displayId;
            if (this.mDisplayManager == null || this.mVivoDisplayStateManager == null) {
                return;
            }
            Display display = this.mDisplayManager.getDisplay(displayId);
            if (display != null) {
                updateDisplayState(display);
            }
            HandlerThread ht = new HandlerThread("DisplayMonitor handler");
            ht.start();
            this.mDisplayManager.registerDisplayListener(this, new Handler(ht.getLooper()));
            this.mVivoDisplayStateManager.registerDisplayContentListener(this);
        }

        private void onProcessDisplayEvent(String event, int displayId) {
            Display display = this.mDisplayManager.getDisplay(displayId);
            if (display == null) {
                VSlog.d(CapacityKeyService.TAG, "display is null, event:" + event + " displayId:" + displayId + " mDisplayId:" + this.mDisplayId);
            } else {
                updateDisplayState(display);
            }
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayRemoved(int displayId) {
            onProcessDisplayEvent(DISPLAY_EVENT_REMOVE, displayId);
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayAdded(int displayId) {
            onProcessDisplayEvent(DISPLAY_EVENT_ADD, displayId);
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayChanged(int displayId) {
            onProcessDisplayEvent(DISPLAY_EVENT_CHANGED, displayId);
        }

        public void onDisplayContentChanged(int displayId, boolean globalVisible, String module, boolean moduleVisible) {
        }

        public void onListenerRegistered(List<VivoDisplayModule> primaryDisplayContent, List<VivoDisplayModule> secondaryDisplayContent) {
        }
    }

    public void CapacityLcdBacklightStateSet(boolean isScreenOn) {
        if (isScreenOn == this.last_lcd_state) {
            return;
        }
        if (isScreenOn) {
            SetServiceState("lcd_std:1".getBytes());
            this.mProximitySensorMonitor.onPause();
        } else {
            SetServiceState("lcd_std:0".getBytes());
            this.mProximitySensorMonitor.onResume();
        }
        this.last_lcd_state = isScreenOn;
    }

    public void transCapacityInfo(String CapacityInfo) {
        if (CapacityInfo.equals(String.valueOf(507))) {
            if (this.isGameMode && this.press_count_left < Integer.MAX_VALUE && this.left_abs_sum > 0) {
                this.press_count_left++;
            } else {
                this.unexpect_count++;
            }
        } else if (CapacityInfo.equals(String.valueOf(VivoColorModeController.VIVO_COLOR_MODE_AOD))) {
            if (this.isGameMode && this.press_count_right < Integer.MAX_VALUE && this.right_abs_sum > 0) {
                this.press_count_right++;
            } else {
                this.unexpect_count++;
            }
        } else if (CapacityInfo.equals(PRESS_TRIGGER_GAMEZONE) && this.gsp_enter_count < Integer.MAX_VALUE) {
            this.gsp_enter_count++;
        }
        VSlog.d(TAG, "count_left = " + this.press_count_left + " count_right = " + this.press_count_right + " gsp_count = " + this.gsp_enter_count + " unexpect_count = " + this.unexpect_count);
    }

    public class VcodeWork implements Runnable {
        public VcodeWork() {
        }

        @Override // java.lang.Runnable
        public void run() {
            CapacityKeyService.this.vcodeHandler.obtainMessage().sendToTarget();
        }
    }

    public String transferToPhysicalCoordinate(String pressAbs) throws NumberFormatException {
        int valueTemp;
        WindowManager wm = (WindowManager) this.mContext.getSystemService(WindowManager.class);
        DisplayMetrics dm = new DisplayMetrics();
        Display display = wm.getDefaultDisplay();
        StringBuffer sb = new StringBuffer();
        display.getRealMetrics(dm);
        this.mSysWidth = Math.min(dm.widthPixels, dm.heightPixels);
        this.mSysHeight = Math.max(dm.widthPixels, dm.heightPixels);
        Display.Mode[] supportMode = display.getSupportedModes();
        if (supportMode.length > 1) {
            for (int i = 0; i < supportMode.length; i++) {
                try {
                    int tempWidth = supportMode[i].getPhysicalWidth();
                    int tempHeight = supportMode[i].getPhysicalHeight();
                    if (tempWidth > this.mMaxWidth) {
                        this.mMaxWidth = tempWidth;
                        this.mMaxHeight = tempHeight;
                    }
                } catch (Exception e) {
                    VSlog.e(TAG, "search max resolution error");
                }
            }
        } else {
            this.mMaxWidth = this.mSysWidth;
            this.mMaxHeight = this.mSysHeight;
        }
        VSlog.d(TAG, "mMaxWidth " + this.mMaxWidth + " mMaxHeight " + this.mMaxHeight + " mSysWidth " + this.mSysWidth + " mSysHeight " + this.mSysHeight);
        String[] s = pressAbs.replace("abs:", "").split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        sb.append("abs:");
        this.left_abs_sum = 0;
        this.right_abs_sum = 0;
        for (int i2 = 0; i2 < s.length; i2++) {
            if (i2 % 2 == 0) {
                int valueTemp2 = (this.mMaxWidth * Integer.parseInt(s[i2])) / this.mSysWidth;
                sb.append(Integer.toString(valueTemp2));
                valueTemp = valueTemp2;
            } else {
                int valueTemp3 = (this.mMaxHeight * Integer.parseInt(s[i2])) / this.mSysHeight;
                sb.append(Integer.toString(valueTemp3));
                valueTemp = valueTemp3;
            }
            if (i2 < s.length - 1) {
                sb.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
            if (i2 < s.length) {
                if (i2 < 4) {
                    this.left_abs_sum += valueTemp;
                } else {
                    this.right_abs_sum += valueTemp;
                }
            }
        }
        return sb.toString();
    }

    private class CapacityController {
        static final int CMD_SET_SENSITIVITY = 0;
        public Handler mCCHandler;

        public CapacityController() {
            HandlerThread hThread = new HandlerThread("SensitivityThread");
            hThread.start();
            this.mCCHandler = new Handler(hThread.getLooper()) { // from class: com.vivo.services.capacitykey.CapacityKeyService.CapacityController.1
                @Override // android.os.Handler
                public void handleMessage(Message msg) throws RemoteException {
                    int cmd = msg.what;
                    switch (cmd) {
                        case 0:
                            int index = msg.arg1;
                            int sensitivity = msg.arg2;
                            CapacityHalInterface.SetSensitivity(index, sensitivity);
                            break;
                        default:
                            VSlog.e(CapacityKeyService.TAG, "undefined msg type:" + msg.what);
                            break;
                    }
                }
            };
        }
    }

    public CapacityKeyService(Context context) {
        this.mFactorySwitch = false;
        this.switch_info_right = 0;
        this.switch_info_left = 0;
        VSlog.d(TAG, "CapacityKeyService constructor");
        this.mContext = context;
        CapacityHalInterface.Init();
        this.mCapacityController = new CapacityController();
        this.handler = this.mCapacityController.mCCHandler;
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor("is_game_mode"), false, this.mGameModeObserver);
        this.mContext.getContentResolver().registerContentObserver(Settings.Global.getUriFor("is_game_space"), false, this.mGameModeObserver);
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(PRESS_SWITCH), false, this.mGameModeObserver);
        this.mContext.getContentResolver().registerContentObserver(Settings.Global.getUriFor(PRESS_ABS), false, this.mGameModeObserver);
        ((TelephonyManager) context.getSystemService("phone")).listen(this.mPhoneStateListener, 32);
        this.mMainDisplayMonitor = new DisplayMonitor(context, 0);
        this.vcodeParams = new LinkedHashMap<>();
        HandlerThread vThread = new HandlerThread("VcodeThread");
        vThread.start();
        this.vcodeHandler = new Handler(vThread.getLooper()) { // from class: com.vivo.services.capacitykey.CapacityKeyService.2
            @Override // android.os.Handler
            public void handleMessage(Message msg) {
                VSlog.d(CapacityKeyService.TAG, "vcode handler");
                CapacityKeyService.this.vcodeParams.put("uuid", UUID.randomUUID().toString());
                CapacityKeyService.this.vcodeParams.put("force_fw", CapacityKeyService.this.firmwareVersion);
                CapacityKeyService.this.vcodeParams.put("modid", CapacityKeyService.this.modId);
                CapacityKeyService.this.vcodeParams.put("switch_right", String.valueOf(CapacityKeyService.this.switch_info_right));
                CapacityKeyService.this.vcodeParams.put("switch_left", String.valueOf(CapacityKeyService.this.switch_info_left));
                CapacityKeyService.this.vcodeParams.put("count_right", String.valueOf(CapacityKeyService.this.press_count_right));
                CapacityKeyService.this.vcodeParams.put("count_left", String.valueOf(CapacityKeyService.this.press_count_left));
                CapacityKeyService.this.vcodeParams.put("gsp_count", String.valueOf(CapacityKeyService.this.gsp_enter_count));
                CapacityKeyService.this.vcodeParams.put("unexpect_count", String.valueOf(CapacityKeyService.this.unexpect_count));
                EventTransfer.getInstance().singleEvent(VtsVcdLabel.Module_Vcode_Vts, "K322|10038", System.currentTimeMillis(), 0L, CapacityKeyService.this.vcodeParams);
                CapacityKeyService.this.switch_info_right &= 1;
                CapacityKeyService.this.switch_info_left &= 1;
                CapacityKeyService.this.press_count_right = 0;
                CapacityKeyService.this.press_count_left = 0;
                CapacityKeyService.this.gsp_enter_count = 0;
                CapacityKeyService.this.unexpect_count = 0;
            }
        };
        this.firmwareVersion = CapacityHalInterface.vforceSysFileRead(fwverfilepath);
        this.modId = CapacityHalInterface.vforceSysFileRead(modidfilepath);
        VcodeWork dailyVcodeWork = new VcodeWork();
        ScheduledExecutorService scheduledExecutorService = Executors.newScheduledThreadPool(2);
        VSlog.d(TAG, "VCD_DAY_REPORT_PERIOD = " + VCD_DAY_REPORT_PERIOD);
        scheduledExecutorService.scheduleAtFixedRate(dailyVcodeWork, VCD_DAY_REPORT_PERIOD, VCD_DAY_REPORT_PERIOD, TimeUnit.HOURS);
        this.mFactorySwitch = SystemProperties.get(LcmProperty.FACTORY_MODE, LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
        if (this.mFactorySwitch) {
            VSlog.d(TAG, "mFactorySwitch:" + this.mFactorySwitch);
            SetServiceState("FACTORY_MODE".getBytes());
        }
        this.last_switchinfo = parsePressInfo(this.mContext);
        this.switch_info_right = this.last_switchinfo.charAt(1) - '0';
        this.switch_info_left = this.last_switchinfo.charAt(0) - '0';
        VSlog.d(TAG, "last_switchinfo :" + this.last_switchinfo);
        String pressAbs = getPressCoordinate(this.mContext);
        VSlog.d(TAG, "get abs :" + pressAbs);
        SetServiceState(("ABS" + pressAbs).getBytes());
        mIActivityManager = ActivityManagerNative.getDefault();
        registerProcessObserver();
        this.mSensorManager = (SensorManager) this.mContext.getSystemService("sensor");
        this.mProximitySensorMonitor = new ProximitySensorMonitor(this.mSensorManager, 8, 0);
    }

    public int setSensitivity(int index, int sensitivity) {
        this.handler.obtainMessage(0, index, sensitivity).sendToTarget();
        return 0;
    }

    private String getAppNameFromUid(int uid) {
        VSlog.d(TAG, "pakage name is " + this.mContext.getPackageManager().getNameForUid(uid) + " with :" + uid);
        return this.mContext.getPackageManager().getNameForUid(uid);
    }

    public int SetServiceState(final byte[] appName) {
        Thread thread = new Thread(new Runnable() { // from class: com.vivo.services.capacitykey.CapacityKeyService.3
            @Override // java.lang.Runnable
            public void run() {
                CapacityHalInterface.SetServiceState(appName);
            }
        });
        thread.start();
        return 0;
    }

    public void notifyCapacityState(String str) throws NumberFormatException {
        VSlog.i(TAG, "notify Capacity state:" + str);
        String[] strArr = str.split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
        int value = 0;
        if (strArr.length != 2) {
            VSlog.e(TAG, "notifyCapacityState str format is incorrect:" + str);
            return;
        }
        try {
            value = Integer.parseInt(strArr[1]);
        } catch (NumberFormatException e) {
            VSlog.e(TAG, "get notifyCapacityState NumberFormatException!");
        }
        if (str.contains("camera_on_state")) {
            if (value != this.lastCameraState) {
                SetServiceState(("camera_std:" + value).getBytes());
                this.lastCameraState = value;
                return;
            }
            return;
        }
        if (str.contains("motor_enable")) {
            SetServiceState(("motor_enable:" + value).getBytes());
        } else if (str.contains("camera landscape")) {
            if (value == 3) {
                value = 1;
            }
            SetServiceState(("camera_landscape:" + value).getBytes());
        }
    }

    private void registerProcessObserver() {
        try {
            if (mIActivityManager != null) {
                mIActivityManager.registerVivoProcessObserver(this.mProcessObserver, 1);
            }
        } catch (RemoteException e) {
            VSlog.d(TAG, "registerVivoProcessObserver failed.");
        }
    }

    public static boolean isInGameMode(Context context) {
        ContentResolver resolver = context.getContentResolver();
        int gameModeValue = Settings.System.getInt(resolver, "is_game_mode", 0);
        return 1 == gameModeValue;
    }

    public static boolean isInGameSpace(Context context) {
        ContentResolver resolver = context.getContentResolver();
        int gameSpaceValue = Settings.Global.getInt(resolver, "is_game_space", 0);
        return 1 == gameSpaceValue;
    }

    public String getPressCoordinate(Context context) {
        ContentResolver resolver = context.getContentResolver();
        String press_coordinate = Settings.Global.getString(resolver, PRESS_ABS);
        if (press_coordinate == null) {
            return "";
        }
        return transferToPhysicalCoordinate(press_coordinate);
    }

    public static String parsePressInfo(Context context) {
        ContentResolver resolver = context.getContentResolver();
        String buttonInfo = Settings.System.getString(resolver, PRESS_SWITCH);
        if (buttonInfo == null || buttonInfo.length() < 2) {
            return "00";
        }
        return buttonInfo;
    }

    private class ProximitySensorMonitor implements SensorEventListener {
        private static final float PROXIMITY_THRESHOLD = 5.0f;
        private int mDisplayId;
        private Sensor mSensor;
        private int mSensorType;
        private int mSensorNear = -1;
        private boolean mRegistered = false;

        private int isSensorNear(float distance) {
            if (distance >= 0.0d && distance < PROXIMITY_THRESHOLD && distance < this.mSensor.getMaximumRange()) {
                return 1;
            }
            return 0;
        }

        public ProximitySensorMonitor(SensorManager sensorManager, int sensorType, int displayId) {
            this.mSensor = sensorManager.getDefaultSensor(sensorType, true);
            this.mDisplayId = displayId;
            this.mSensorType = sensorType;
        }

        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            int sensorNear = isSensorNear(event.values[0]);
            VSlog.i(CapacityKeyService.TAG, " mSensorNear:" + this.mSensorNear + " sensorNear:" + sensorNear + " SensorType:" + this.mSensorType + " mDisplayId:" + this.mDisplayId);
            if (this.mSensorNear != sensorNear) {
                if (sensorNear == 1) {
                    CapacityKeyService.this.SetServiceState("vf_prox:0".getBytes());
                } else {
                    CapacityKeyService.this.SetServiceState("vf_prox:1".getBytes());
                }
                this.mSensorNear = sensorNear;
            }
        }

        protected void onResume() {
            if (!this.mRegistered) {
                CapacityKeyService.this.mSensorManager.registerListener(CapacityKeyService.this.mProximitySensorMonitor, CapacityKeyService.this.mProximitySensorMonitor.mSensor, 3, CapacityKeyService.this.handler);
                CapacityKeyService.this.mProximitySensorMonitor.mRegistered = true;
            }
        }

        protected void onPause() {
            if (this.mRegistered) {
                CapacityKeyService.this.mSensorManager.unregisterListener(this);
                this.mRegistered = false;
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    }
}
