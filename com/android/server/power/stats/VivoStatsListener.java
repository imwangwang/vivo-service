package com.android.server.power.stats;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.hardware.devicestate.DeviceState;
import android.hardware.devicestate.DeviceStateManager;
import android.os.Handler;
import android.os.HandlerExecutor;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.view.Display;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.power.stats.CalcControl;
import com.android.server.power.stats.dev.AudioCalc;
import com.android.server.power.stats.dev.BatteryLevelInfo;
import com.android.server.power.stats.dev.CameraCalc;
import com.android.server.power.stats.dev.GpsCalc;
import com.android.server.power.stats.dev.ScreenCalc;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.qos.event.VBoostEventConstants;
import java.util.HashMap;
import java.util.Map;
import org.json.JSONObject;
import vivo.app.pem.IVivoEventCallback;
import vivo.app.pem.IVivoEventService;

/* loaded from: classes.dex */
public final class VivoStatsListener {
    private static final VivoStatsListener sInstance = new VivoStatsListener();
    private int curLevel;
    private Handler mHandler;
    private final String TAG = CalcControl.Calc.TAG;
    private final String ACTION_ALARM = "com.vivo.vivo_stats.alarm";
    private final String FREEZE = "vivo.intent.action.PACKAGE_FREEZE";
    private final String UNFREEZE = "vivo.intent.action.PACKAGE_UNFREEZE";
    private boolean mInit = false;
    private boolean isBatteryFull = false;
    private boolean lastBatteryChargingStatus = false;
    private final int MSG_FREEZE = 1000;
    private final int MSG_UNFREEZE = 1001;
    private final int MSG_GPS_REMOVE = 1002;
    private final int MSG_GPS_REQUEST = 1003;
    private final int MSG_TIME_CHANGE = 1004;
    private final int MSG_DATE_CHANGE = 1005;
    private final int MSG_CAMERA_STATE = 1006;
    private final int MSG_ALARM_TRIGGER = 1007;
    private final int MSG_TIMEZONE_CHANGED = 1008;
    private final int MSG_BATTERY_FULL = 1009;
    private final int MSG_SHUTDOWN_TIME = 1010;
    private final IVivoEventCallback.Stub mVivoEventCallback = new IVivoEventCallback.Stub() { // from class: com.android.server.power.stats.VivoStatsListener.1
        /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
        /* JADX WARN: Removed duplicated region for block: B:14:0x0026  */
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public void onEvent(java.lang.String r3, java.lang.String r4) throws java.lang.NumberFormatException {
            /*
                r2 = this;
                int r0 = r3.hashCode()
                switch(r0) {
                    case -1793132511: goto L1c;
                    case 39850403: goto L12;
                    case 1239219504: goto L8;
                    default: goto L7;
                }
            L7:
                goto L26
            L8:
                java.lang.String r0 = "POWER_ID_GPS_REQUEST"
                boolean r0 = r3.equals(r0)
                if (r0 == 0) goto L7
                r0 = 1
                goto L27
            L12:
                java.lang.String r0 = "POWER_ID_GPS_REMOVE"
                boolean r0 = r3.equals(r0)
                if (r0 == 0) goto L7
                r0 = 0
                goto L27
            L1c:
                java.lang.String r0 = "POWER_ID_CAMERA_STATE"
                boolean r0 = r3.equals(r0)
                if (r0 == 0) goto L7
                r0 = 2
                goto L27
            L26:
                r0 = -1
            L27:
                switch(r0) {
                    case 0: goto L6d;
                    case 1: goto L5d;
                    case 2: goto L4d;
                    default: goto L2a;
                }
            L2a:
                java.lang.StringBuilder r0 = new java.lang.StringBuilder
                r0.<init>()
                java.lang.String r1 = "can not match event: "
                java.lang.StringBuilder r0 = r0.append(r1)
                java.lang.StringBuilder r0 = r0.append(r3)
                java.lang.String r1 = ", ctx: "
                java.lang.StringBuilder r0 = r0.append(r1)
                java.lang.StringBuilder r0 = r0.append(r4)
                java.lang.String r0 = r0.toString()
                java.lang.String r1 = "VivoBatteryStats"
                com.android.server.power.stats.LogUtils.w(r1, r0)
                goto L7c
            L4d:
                com.android.server.power.stats.VivoStatsListener r0 = com.android.server.power.stats.VivoStatsListener.this
                boolean r0 = com.android.server.power.stats.VivoStatsListener.m3769$$Nest$fgetmInit(r0)
                if (r0 == 0) goto L7c
                if (r4 == 0) goto L7c
                com.android.server.power.stats.VivoStatsListener r0 = com.android.server.power.stats.VivoStatsListener.this
                com.android.server.power.stats.VivoStatsListener.m3773$$Nest$msendCameraMessage(r0, r4)
                goto L7c
            L5d:
                com.android.server.power.stats.VivoStatsListener r0 = com.android.server.power.stats.VivoStatsListener.this
                boolean r0 = com.android.server.power.stats.VivoStatsListener.m3769$$Nest$fgetmInit(r0)
                if (r0 == 0) goto L7c
                com.android.server.power.stats.VivoStatsListener r0 = com.android.server.power.stats.VivoStatsListener.this
                r1 = 1003(0x3eb, float:1.406E-42)
                com.android.server.power.stats.VivoStatsListener.m3774$$Nest$msendGpsMessage(r0, r1, r4)
                goto L7c
            L6d:
                com.android.server.power.stats.VivoStatsListener r0 = com.android.server.power.stats.VivoStatsListener.this
                boolean r0 = com.android.server.power.stats.VivoStatsListener.m3769$$Nest$fgetmInit(r0)
                if (r0 == 0) goto L7c
                com.android.server.power.stats.VivoStatsListener r0 = com.android.server.power.stats.VivoStatsListener.this
                r1 = 1002(0x3ea, float:1.404E-42)
                com.android.server.power.stats.VivoStatsListener.m3774$$Nest$msendGpsMessage(r0, r1, r4)
            L7c:
                return
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.power.stats.VivoStatsListener.AnonymousClass1.onEvent(java.lang.String, java.lang.String):void");
        }
    };
    private final BroadcastReceiver mBroadcastReceiver = new BroadcastReceiver() { // from class: com.android.server.power.stats.VivoStatsListener.2
        /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
        /* JADX WARN: Removed duplicated region for block: B:30:0x005f  */
        @Override // android.content.BroadcastReceiver
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public void onReceive(android.content.Context r12, android.content.Intent r13) {
            /*
                Method dump skipped, instructions count: 448
                To view this dump change 'Code comments level' option to 'DEBUG'
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.power.stats.VivoStatsListener.AnonymousClass2.onReceive(android.content.Context, android.content.Intent):void");
        }
    };

    private final class VivoStatsHandler extends Handler {
        public VivoStatsHandler(Looper looper) {
            super(looper, null);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws PackageManager.NameNotFoundException, NumberFormatException {
            switch (msg.what) {
                case 0:
                    VivoStatsListener.this.ready(msg.arg1, msg.arg2, ((Long) msg.obj).longValue());
                    break;
                case 1:
                    if (VivoStatsListener.this.mInit) {
                        CalcControl.getInstance().noteShutdown();
                        break;
                    }
                    break;
                case 2:
                    if (VivoStatsListener.this.mInit) {
                        boolean on = Display.isOnState(msg.arg1);
                        CalcControl.getInstance().noteScreenState(on);
                        ScreenCalc.getInstance().noteScreenState(on, msg.arg2);
                        break;
                    }
                    break;
                case 3:
                    if (VivoStatsListener.this.mInit) {
                        BatteryLevelInfo.getInstance().noteBatteryState(msg.arg1, msg.arg2);
                        break;
                    }
                    break;
                case 4:
                    if (VivoStatsListener.this.mInit) {
                        AudioCalc.getInstance().noteAudioStop(msg.arg1, msg.arg2);
                        break;
                    }
                    break;
                case 5:
                    if (VivoStatsListener.this.mInit) {
                        AudioCalc.getInstance().noteAudioStart(msg.arg1, msg.arg2);
                        break;
                    }
                    break;
                case 6:
                    if (VivoStatsListener.this.mInit) {
                        VivoPkgHelper.getInstance().notePackageInstalled((String) msg.obj);
                        break;
                    }
                    break;
                case 7:
                    if (VivoStatsListener.this.mInit) {
                        if (msg.arg2 > 0) {
                            CameraCalc.getInstance().noteCameraStart(msg.arg1);
                            break;
                        } else {
                            CameraCalc.getInstance().noteCameraStop(msg.arg1);
                            break;
                        }
                    }
                    break;
                case 8:
                    VivoPkgHelper.getInstance().addIsolatedUid(msg.arg1, msg.arg2);
                    break;
                case 9:
                    VivoPkgHelper.getInstance().removeIsolatedUid(msg.arg1);
                    break;
                case 10:
                    ScreenCalc.getInstance().noteBrightness(msg.arg1, msg.arg2, ((Long) msg.obj).longValue());
                    break;
                case 1000:
                    VivoPkgHelper.getInstance().notePkgFrozen(msg.arg1, (String) msg.obj);
                    break;
                case 1001:
                    VivoPkgHelper.getInstance().notePkgUnFrozen(msg.arg1, (String) msg.obj);
                    break;
                case 1002:
                    GpsCalc.getInstance().noteGpsStop(msg.arg1, (String) msg.obj);
                    break;
                case 1003:
                    GpsCalc.getInstance().noteGpsStart(msg.arg1, (String) msg.obj);
                    break;
                case 1004:
                    CalcControl.getInstance().noteTimeChange();
                    break;
                case 1005:
                    CalcControl.getInstance().noteDateChange();
                    break;
                case 1006:
                    if (msg.arg1 > 0) {
                        CameraCalc.getInstance().noteCameraStart((String) msg.obj);
                        break;
                    } else {
                        CameraCalc.getInstance().noteCameraStop((String) msg.obj);
                        break;
                    }
                case 1007:
                    CalcControl.getInstance().noteAlarmTrigger();
                    break;
                case 1008:
                    CalcControl.getInstance().noteTimezoneChange();
                    VivoStatsListener.this.mHandler.removeMessages(1005);
                    break;
                case 1009:
                    CalcControl.getInstance().noteBatteryFullTime();
                    break;
                case 1010:
                    CalcControl.getInstance().noteShutdownTime(VivoStatsListener.this.isBatteryFull, VivoStatsListener.this.curLevel);
                    break;
                default:
                    LogUtils.w(CalcControl.Calc.TAG, "handleMessage what = " + msg.what + ", arg1 = " + msg.arg1 + ", arg2 = " + msg.arg2);
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendGpsMessage(int what, String ctx) {
        try {
            String[] strings = ctx.split(VivoWmsFoldUiUtil.COLON_SEPARATOR, 2);
            if (strings.length == 2) {
                JSONObject obj = new JSONObject(strings[1]);
                if ("gps".equals(obj.optString("Type", "null"))) {
                    int uid = obj.optInt("Uid");
                    String pkg = obj.optString("Package", "null");
                    this.mHandler.sendMessage(this.mHandler.obtainMessage(what, uid, 0, pkg));
                }
            }
        } catch (Exception e) {
            LogUtils.e(CalcControl.Calc.TAG, "sendGpsMessage ctx = " + ctx + ", error: " + e, System.currentTimeMillis(), "event");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendCameraMessage(String ctx) throws NumberFormatException {
        try {
            String[] str = ctx.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            Map<String, String> map = new HashMap<>();
            for (String tmp : str) {
                if (tmp != null) {
                    String[] stt = tmp.split("=");
                    if (stt.length == 2) {
                        map.put(stt[0], stt[1]);
                    }
                }
            }
            int isOpen = Integer.parseInt(map.get("isOpen"));
            String pkgName = map.get(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME);
            this.mHandler.sendMessage(this.mHandler.obtainMessage(1006, isOpen, 0, pkgName));
        } catch (Exception e) {
            LogUtils.e(CalcControl.Calc.TAG, "sendCameraMessage failed:" + e, System.currentTimeMillis(), "event");
        }
    }

    public void clearDataForDump() {
        if (this.mInit) {
            this.mHandler.sendEmptyMessage(1008);
        }
    }

    private void startBroadcastReceiver() {
        IntentFilter filter = new IntentFilter();
        filter.addAction("vivo.intent.action.PACKAGE_FREEZE");
        filter.addAction("vivo.intent.action.PACKAGE_UNFREEZE");
        filter.addAction("com.vivo.vivo_stats.alarm");
        filter.addAction("android.intent.action.TIME_SET");
        filter.addAction("android.intent.action.DATE_CHANGED");
        filter.addAction("android.intent.action.BATTERY_CHANGED");
        filter.addAction("android.intent.action.ACTION_SHUTDOWN");
        VivoBatteryStats.getInstance().getContext().registerReceiver(this.mBroadcastReceiver, filter, 2);
        LogUtils.w(CalcControl.Calc.TAG, "startBroadcastReceiver for stats");
    }

    public PendingIntent getAlarmPendingIntent() {
        Intent intent = new Intent("com.vivo.vivo_stats.alarm");
        return PendingIntent.getBroadcast(VivoBatteryStats.getInstance().getContext(), 0, intent, VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
    }

    private void startEventCallback() {
        IVivoEventService mService;
        try {
            IBinder b = ServiceManager.getService("vivo_event_service");
            if (b != null && (mService = IVivoEventService.Stub.asInterface(b)) != null) {
                Map<String, String> events = new HashMap<>();
                events.put("POWER_ID_GPS_REMOVE", "POWER_ID_GPS_REMOVE");
                events.put("POWER_ID_GPS_REQUEST", "POWER_ID_GPS_REQUEST");
                events.put("POWER_ID_CAMERA_STATE", "POWER_ID_CAMERA_STATE");
                mService.registerEventsListener(CalcControl.Calc.TAG, (String[]) events.keySet().toArray(new String[0]), this.mVivoEventCallback);
                LogUtils.w(CalcControl.Calc.TAG, "startEventCallback ok");
                return;
            }
        } catch (Exception e) {
        }
        LogUtils.e(CalcControl.Calc.TAG, "startEventCallback fail!", System.currentTimeMillis(), "init");
    }

    private void initFoldState() {
        DeviceStateManager deviceStateManager;
        boolean flip = "flip".equals(SystemProperties.get(LcmProperty.VIVO_DEVICE_TYPE, "phone"));
        if ((flip || "foldable".equals(SystemProperties.get(LcmProperty.VIVO_DEVICE_TYPE, "phone"))) && (deviceStateManager = (DeviceStateManager) VivoBatteryStats.getInstance().getContext().getSystemService(DeviceStateManager.class)) != null) {
            deviceStateManager.registerCallback(new HandlerExecutor(this.mHandler), new DeviceStateManager.DeviceStateCallback() { // from class: com.android.server.power.stats.VivoStatsListener$$ExternalSyntheticLambda0
                public final void onDeviceStateChanged(DeviceState deviceState) {
                    VivoStatsListener.lambda$initFoldState$0(deviceState);
                }
            });
            LogUtils.w(CalcControl.Calc.TAG, "initFoldState registerCallback DeviceStateManager OK, flip = " + flip);
        }
    }

    static /* synthetic */ void lambda$initFoldState$0(DeviceState state) {
    }

    public Handler init() {
        if (this.mHandler == null) {
            HandlerThread thread = new HandlerThread(CalcControl.Calc.TAG);
            thread.start();
            this.mHandler = new VivoStatsHandler(thread.getLooper());
        }
        return this.mHandler;
    }

    public void ready(int screenState, int level, long plug) throws NumberFormatException {
        if (this.mHandler != null) {
            StoreControl.getInstance().init();
            startEventCallback();
            VivoPkgHelper.getInstance().init(this.mHandler, Display.isOnState(screenState));
            BatteryLevelInfo.getInstance().initLevelInfo(level, plug);
            CalcControl.getInstance().init(this.mHandler);
            startBroadcastReceiver();
            initFoldState();
            this.mInit = true;
            if (plug > 0) {
                this.lastBatteryChargingStatus = true;
            }
        }
        LogUtils.w(CalcControl.Calc.TAG, "ready mInit = " + this.mInit + ", screenState = " + screenState + ", level = " + level + ", plug = " + plug);
    }

    public static VivoStatsListener getInstance() {
        return sInstance;
    }
}
