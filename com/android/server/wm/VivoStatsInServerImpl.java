package com.android.server.wm;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.hardware.display.DisplayManager;
import android.net.NetworkInfo;
import android.os.Handler;
import android.os.PowerManager;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.os.WorkSource;
import android.provider.Settings;
import android.util.FtDeviceInfo;
import android.view.MotionEvent;
import android.view.WindowManager;
import com.android.internal.display.BrightnessSynchronizer;
import com.android.server.IVivoStats;
import com.android.server.LocalServices;
import com.android.server.am.ProcessRecord;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.power.stats.StoreUtils;
import com.vivo.common.utils.VLog;
import com.vivo.framework.pem.VivoStats;
import com.vivo.framework.pem.VivoStatsImpl;
import com.vivo.sensor.implement.SensorConfig;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.app.pem.VivoEventManagerInternal;

/* loaded from: classes.dex */
public final class VivoStatsInServerImpl extends VivoStatsImpl implements IVivoStats {
    private static final int CUR_ENTER_SPLIT_MODE = 1;
    private static final int CUR_EXIT_SPLIT_MODE = 0;
    private static final int MSG_ADD_WIN = 31;
    private static final int MSG_ANDROID_PIP = 51;
    private static final int MSG_DOCKED = 40;
    private static final int MSG_PIP = 45;
    private static final int MSG_REMOVE_WIN = 32;
    private static final int MSG_VPN = 46;
    private static final int MSG_WIN_HIDE = 34;
    private static final int MSG_WIN_SHOW = 33;
    private static final String SPLIT_PANEL_MODE_CHANGE_URI = "in_multi_window";
    private static final int WHICH_ACTIVITY = 48;
    private static final int WHICH_PID_DEL = 42;
    private static VivoStatsInServerImpl _instanceExt;
    private boolean hasRegisterSplitScreenModeObserver;
    private final boolean isFlipDevice;
    private ContentResolver mContentResolver;
    private DisplayManager mDisplayManager;
    private boolean mFirstTouch;
    private volatile int mLastHashCore;
    private int mLastTouchAction;
    private boolean mPipMode;
    private int mPipPid;
    private int mPipUid;
    private PowerManager mPowerManager;
    private int mScreenState;
    private VivoEventManagerInternal mVivoEventManager;
    private WindowManagerService mWms;
    private static final boolean mArdRPem = SystemProperties.get("persist.vivo.ArdR_Pem", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private static long lastNetdCountTime = 0;
    private static long nowNetdCountTime = 0;
    private static ConcurrentHashMap<Integer, Integer> netCountMap = new ConcurrentHashMap<>();

    private VivoStatsInServerImpl() {
        super(1);
        this.mLastHashCore = 0;
        this.mFirstTouch = false;
        this.mLastTouchAction = -1;
        this.mScreenState = 2;
        this.mPipMode = false;
        this.mPipPid = -1;
        this.mPipUid = -1;
        this.isFlipDevice = "flip".equals(FtDeviceInfo.getDeviceType());
        this.mContentResolver = null;
        this.hasRegisterSplitScreenModeObserver = false;
    }

    public static VivoStatsInServerImpl getInstance() {
        return InstanceHolder.mInstance;
    }

    private static class InstanceHolder {
        private static final VivoStatsInServerImpl mInstance = new VivoStatsInServerImpl();

        private InstanceHolder() {
        }
    }

    public void publish(Context context) {
        mHandler = VivoStats.getInstance().publish(context);
    }

    public int note(int what, int arg1, int arg2) {
        if (what < 60) {
            if (run[what]) {
                mHandler.sendMessage(mHandler.obtainMessage(what, arg1, arg2));
            }
            if (DEBUG) {
                VLog.v("VivoStats", "note what = " + what + ", arg1 = " + arg1 + ", arg2 = " + arg2);
                return 0;
            }
            return 0;
        }
        return VivoStats.getInstance().noteInner(what, arg1, arg2);
    }

    public int note(int what, int arg1, long arg2) {
        if (what < 60) {
            if (run[what]) {
                mHandler.sendMessage(mHandler.obtainMessage(what, arg1, 0, Long.valueOf(arg2)));
            }
            if (DEBUG) {
                VLog.v("VivoStats", "note what = " + what + ", arg1 = " + arg1 + ", arg2 = " + arg2);
            }
            return 0;
        }
        return VivoStats.getInstance().noteInner(what, arg1, arg2);
    }

    public void noteGpsChanged(WorkSource oldWs, WorkSource newWs) {
        ArrayList<Integer> oldUids = new ArrayList<>();
        ArrayList<Integer> newUids = new ArrayList<>();
        for (int i = 0; i < oldWs.size(); i++) {
            int uid = oldWs.getUid(i);
            if (UserHandle.isApp(uid)) {
                oldUids.add(Integer.valueOf(uid));
            }
        }
        for (int i2 = 0; i2 < newWs.size(); i2++) {
            int uid2 = newWs.getUid(i2);
            if (UserHandle.isApp(uid2)) {
                newUids.add(Integer.valueOf(uid2));
            }
        }
        for (int i3 = 0; i3 < oldUids.size(); i3++) {
            int uid3 = oldUids.get(i3).intValue();
            if (!newUids.contains(Integer.valueOf(uid3))) {
                note(11, 0, uid3);
                if (this.mVivoEventManager != null) {
                    String content = "uid=" + uid3 + ",start=0";
                    this.mVivoEventManager.noteEvent("POWER_ID_GPS", content);
                }
            }
        }
        for (int i4 = 0; i4 < newUids.size(); i4++) {
            int uid4 = newUids.get(i4).intValue();
            if (!oldUids.contains(Integer.valueOf(uid4))) {
                note(11, 1, uid4);
                if (this.mVivoEventManager != null) {
                    String content2 = "uid=" + uid4 + ",start=1";
                    this.mVivoEventManager.noteEvent("POWER_ID_GPS", content2);
                }
            }
        }
    }

    public void setWhichDocked(boolean z) {
        if (VivoStats.mDocked != z) {
            VivoStats.mDocked = z;
            if (this.mVivoEventManager != null) {
                this.mVivoEventManager.noteEvent("POWER_ID_DOCKED", obtainEvent("exist=" + z, "stackId=" + VivoStats.mStackId, "lastUid=" + VivoStats.mLastUid, "activity=" + VivoStats.mActivity_name, "pkgName=" + VivoStats.mPkgName));
            }
            if (run[40]) {
                mHandler.post(new VivoStats.WhichMsgRunThreeIntTwo(40, z ? 1 : 0, VivoStats.mStackId, VivoStats.mLastUid, VivoStats.mActivity_name, VivoStats.mPkgName));
            }
            if (DEBUG) {
                VLog.v("VivoStats", "noteWhichDockedState exist = " + z + ", mStackId = " + VivoStats.mStackId + ", mLastUid = " + VivoStats.mLastUid + ", pkg = " + VivoStats.mPkgName + ", activity = " + VivoStats.mActivity_name);
            }
        }
    }

    public void noteHoldVpn(NetworkInfo.DetailedState detailedState, String reason, int ownerUID) {
        if (DEBUG) {
            VLog.v("VivoStats", "noteHoldVpn uid = " + ownerUID + ", detailedState = " + detailedState + ", reason = " + reason);
        }
        String content = obtainEvent("ownerUid=" + ownerUID, "reason=" + reason);
        if (detailedState == NetworkInfo.DetailedState.CONNECTED) {
            if (this.mVivoEventManager != null) {
                this.mVivoEventManager.noteEvent("POWER_ID_VPN", obtainEvent(content, "state=1"));
            }
            if (run[46]) {
                mHandler.post(new VivoStats.WhichMsgRun(46, ownerUID, 1, reason));
                return;
            }
            return;
        }
        if (detailedState == NetworkInfo.DetailedState.DISCONNECTED) {
            if (this.mVivoEventManager != null) {
                this.mVivoEventManager.noteEvent("POWER_ID_VPN", obtainEvent(content, "state=0"));
            }
            if (run[46]) {
                mHandler.post(new VivoStats.WhichMsgRun(46, ownerUID, 0, reason));
            }
        }
    }

    public void removeOldProcessLocked(ProcessRecord app, int uid) {
        if (app != null) {
            if (run[42]) {
                mHandler.post(new VivoStats.WhichMsgRun(42, app.mPid, uid, "startold"));
            }
            if (DEBUG) {
                VLog.v("VivoStats", "removeOldProcessLocked, pid = " + app.mPid + ", uid = " + uid + ", reason = startold");
            }
        }
    }

    public void noteProcessDied(int pid, int uid, String reason, ProcessRecord app) {
        noteWhich(42, pid, uid, reason);
        if (this.mVivoEventManager != null) {
            String content = obtainEvent("pid=" + pid, "uid=" + uid, "reason=" + reason);
            this.mVivoEventManager.noteEvent("POWER_ID_PROCESS_REMOVE", content);
        }
        if (this.mPipPid != -1 && pid == this.mPipPid) {
            notePipModeChanged(false, null);
        }
    }

    public void noteProcessAdd(int pid, int uid, String processName, String packageName, String reason) {
        noteWhich(41, pid, uid, processName, packageName);
        if (this.mVivoEventManager != null) {
            String content = obtainEvent("pid=" + pid, "uid=" + uid, "name=" + processName, "pkgName=" + packageName, "reason=" + reason);
            this.mVivoEventManager.noteEvent("POWER_ID_PROCESS_ADD", content);
        }
    }

    public void noteProcessCreate(int pid, int uid, String processName, String packageName, String reason) {
        noteWhich(41, pid, uid, processName, packageName);
        if (this.mVivoEventManager != null) {
            String content = obtainEvent("pid=" + pid, "uid=" + uid, "name=" + processName, "pkgName=" + packageName, "reason=" + reason);
            this.mVivoEventManager.noteEvent("POWER_ID_PROCESS_ADD", content);
        }
    }

    public boolean getFirstTouch() {
        return this.mFirstTouch;
    }

    public void setFirstTouch(boolean firstTouch) {
        this.mFirstTouch = firstTouch;
    }

    public void noteInput(int event, int uid) {
        if (this.mFirstTouch && event == 2) {
            this.mFirstTouch = false;
            note(17, -1, uid);
            if (this.mVivoEventManager != null) {
                String content = obtainEvent("uid=" + uid, "keycode=-1");
                this.mVivoEventManager.noteEvent("POWER_ID_INPUT", content);
            }
        }
    }

    public void noteInput(int i, boolean z, boolean z2) {
        if (z2) {
            note(17, i, z ? 1 : 0);
            if (this.mVivoEventManager != null) {
                this.mVivoEventManager.noteEvent("POWER_ID_INPUT", obtainEvent("flag=" + z, "keycode=" + i));
            }
        }
    }

    public void onInputEvent(MotionEvent motionEvent) {
        int action = motionEvent.getAction();
        int event = 0;
        if (action != 0) {
            if (action == 1 || action == 3) {
                note(23, 2, 0);
                event = 2;
            } else if (action == 2 && this.mLastTouchAction != action) {
                note(23, 3, 0);
                event = 3;
            }
        } else {
            note(23, 1, 0);
            event = 1;
        }
        if (event != 0) {
            String content = "action=" + event;
            if (this.mVivoEventManager != null) {
                this.mVivoEventManager.noteEvent("POWER_ID_TOUCH", content);
                this.mVivoEventManager.noteInputEvent(event);
            }
        }
        this.mLastTouchAction = action;
    }

    public void noteAddWindow(WindowManager.LayoutParams attrs, int pid, int uid) {
        if (attrs != null && attrs.type >= 2000 && attrs.type <= 2999) {
            String content = obtainEvent("type=" + attrs.type, "uid=" + uid, "pid=" + pid, "pkgName=" + attrs.packageName);
            if (this.mVivoEventManager != null) {
                this.mVivoEventManager.noteEvent("POWER_ID_ADD_WIN", content);
            }
            if (run[31]) {
                mHandler.post(new VivoStats.WhichMsgRunThreeInt(31, attrs.type, uid, pid, attrs.packageName));
                if (DEBUG) {
                    VLog.v("VivoStats", "noteAddWindow, pid = " + pid + ", uid = " + uid + ", attrs.type = " + attrs.type + ", pkg = " + attrs.packageName);
                }
            }
        }
    }

    public void removeWindow(WindowManager.LayoutParams attrs, int pid, int uid) {
        if (attrs != null && attrs.type >= 2000 && attrs.type <= 2999) {
            String content = obtainEvent("type=" + attrs.type, "uid=" + uid, "pid=" + pid, "pkgName=" + attrs.packageName);
            if (this.mVivoEventManager != null) {
                this.mVivoEventManager.noteEvent("POWER_ID_REMOVE_WIN", content);
            }
            if (run[32]) {
                mHandler.post(new VivoStats.WhichMsgRunThreeInt(32, attrs.type, uid, pid, attrs.packageName));
                if (DEBUG) {
                    VLog.v("VivoStats", "removeWindow, pid = " + pid + ", uid = " + uid + ", attrs.type = " + attrs.type + ", pkg = " + attrs.packageName);
                }
            }
        }
    }

    public void noteWindowShow(WindowManager.LayoutParams attrs, WindowState win, int pid, int uid, int W, int H) {
        if (win.getNeedNote() && attrs.type >= 2000 && attrs.type <= 2999 && W >= 10 && H >= 10) {
            win.setNeedNote(false);
            String content = obtainEvent("type=" + attrs.type, "uid=" + uid, "pid=" + pid, "pkgName=" + attrs.packageName);
            if (this.mVivoEventManager != null) {
                this.mVivoEventManager.noteEvent("POWER_ID_WIN_SHOW", content);
            }
            if (run[33]) {
                mHandler.post(new VivoStats.WhichMsgRunThreeInt(33, attrs.type, uid, pid, attrs.packageName));
                if (DEBUG) {
                    VLog.v("VivoStats", "noteWindowShow, pid = " + pid + ", uid = " + uid + ", attrs.type = " + attrs.type + ", pkg = " + attrs.packageName);
                }
            }
        }
    }

    public void noteWindowHide(WindowManager.LayoutParams attrs, WindowState win, int pid, int uid, int W, int H) {
        if (attrs.type >= 2000 && attrs.type <= 2999 && W >= 10 && H >= 10) {
            win.setNeedNote(true);
            String content = obtainEvent("type=" + attrs.type, "uid=" + uid, "pid=" + pid, "pkgName=" + attrs.packageName);
            if (this.mVivoEventManager != null) {
                this.mVivoEventManager.noteEvent("POWER_ID_WIN_HIDE", content);
            }
            if (run[34]) {
                mHandler.post(new VivoStats.WhichMsgRunThreeInt(34, attrs.type, uid, pid, attrs.packageName));
                if (DEBUG) {
                    VLog.v("VivoStats", "noteWindowHide, pid = " + pid + ", uid = " + uid + ", attrs.type = " + attrs.type + ", pkg = " + attrs.packageName);
                }
            }
        }
    }

    public void noteWallpaper(int uid) {
        try {
            if (VivoStats.sWallpaperUid != uid) {
                VivoStats.sWallpaperUid = uid;
                note(18, uid, 0);
                String content = obtainEvent("uid=" + uid);
                if (this.mVivoEventManager != null) {
                    this.mVivoEventManager.noteEvent("POWER_ID_WALLPAPER", content);
                }
                if (DEBUG) {
                    VLog.i("VivoStats", "noteWallpaper: uid = " + uid);
                }
            }
        } catch (Exception e) {
            VLog.e("VivoStats", "noteWallpaper:", e);
        }
    }

    public void noteWhichActivity(ActivityRecord next, int windowMode, boolean isResumed) {
        if (VivoStats.mSupportPemSystemStatus && next != null) {
            int displayId = next.getDisplayId();
            if (next.mActivityComponent != null && next.info != null && next.info.applicationInfo != null) {
                mHandler.post(new WhichActivityRun(next, windowMode, displayId, isResumed));
            }
        }
    }

    public void noteScreenBrightness(int br) {
        int brightness;
        if (mArdRPem) {
            brightness = SensorConfig.algoMap255(BrightnessSynchronizer.brightnessIntToFloat(br));
        } else {
            brightness = br;
        }
        if (DEBUG) {
            VLog.v("VivoStats", "noteScreenBrightness google br = " + br + "; pem br = " + brightness);
        }
        String content = "brightness=" + brightness + ",nit=" + ((int) SensorConfig.br255ToNit(brightness));
        if (this.mVivoEventManager != null) {
            this.mVivoEventManager.noteEvent("POWER_ID_BRIGHTNESS", content);
        }
        if (run[2]) {
            mHandler.sendMessage(mHandler.obtainMessage(2, brightness, 0));
        }
        VivoStats.mBrightness = brightness;
    }

    public void noteBatteryState(int plugType, int level) {
        if (VivoStats.mPlugType != plugType) {
            VivoStats.mPlugType = plugType;
            if (run[9]) {
                mHandler.sendMessage(mHandler.obtainMessage(9, plugType, level));
            }
            if (DEBUG) {
                VLog.v("VivoStats", "noteBatteryState plugType = " + plugType + ", level = " + level);
            }
            String content = "plugType=" + plugType + ",level=" + level;
            if (this.mVivoEventManager != null) {
                this.mVivoEventManager.noteEvent("POWER_ID_CHARGE_STATE", content);
            }
        }
        if (VivoStats.mLevel != level) {
            VivoStats.mLevel = level;
            if (run[10]) {
                mHandler.sendMessage(mHandler.obtainMessage(10, plugType, level));
            }
            if (DEBUG) {
                VLog.v("VivoStats", "noteBatteryState plugType = " + plugType + ", level = " + level);
            }
            String content2 = "plugType=" + plugType + ",level=" + level;
            if (this.mVivoEventManager != null) {
                this.mVivoEventManager.noteEvent("POWER_ID_BATTERY_LEVEL", content2);
            }
        }
    }

    public void noteFreeformStatus(ActivityRecord activityRecord, boolean z) {
        if (activityRecord == null || activityRecord.info == null || activityRecord.info.applicationInfo == null) {
            return;
        }
        String str = activityRecord.info.applicationInfo.packageName;
        String className = activityRecord.mActivityComponent.getClassName();
        int i = activityRecord.info.applicationInfo.uid;
        if (run[45] && VivoStats.mPIP != z) {
            VivoStats.mPIP = z;
            mHandler.post(new VivoStats.WhichMsgRunThreeIntTwo(45, z ? 1 : 0, 1, i, className, str));
        }
        if (this.mVivoEventManager != null) {
            this.mVivoEventManager.noteEvent("POWER_ID_FREEFORM", "state=" + z + ",uid=" + i + ",pkgName=" + str + ",activity=" + className);
        }
        VLog.v("VivoStats", "noteFreeformStatus: state=" + z + ", uid=" + i + ", pkg=" + str + ", activity=" + className);
    }

    public void notePipModeChanged(boolean z, ActivityRecord activityRecord) {
        int rootTaskId = -1;
        String className = null;
        String str = null;
        if (this.mPipMode == z) {
            return;
        }
        this.mPipMode = z;
        this.mPipPid = -1;
        if (activityRecord != null) {
            this.mPipPid = activityRecord.getPid();
            rootTaskId = activityRecord.getRootTaskId();
            this.mPipUid = activityRecord.getUid();
            if (activityRecord.mActivityComponent != null) {
                className = activityRecord.mActivityComponent.getClassName();
            }
            if (activityRecord.info != null) {
                str = activityRecord.info.packageName;
            }
        }
        if (run[51]) {
            mHandler.post(new VivoStats.WhichMsgRunThreeIntTwo(51, z ? 1 : 0, rootTaskId, this.mPipUid, className, str));
        }
        if (this.mVivoEventManager != null) {
            this.mVivoEventManager.noteEvent("POWER_ID_PIP", "state=" + z + ",uid=" + this.mPipUid + ",pkgName=" + str + ",activity=" + className);
        }
        VLog.v("VivoStats", "notePipModeChanged: pipMode = " + z + ", taskId = " + rootTaskId + ", uid = " + this.mPipUid + ", pkgName = " + str + ", activity = " + className);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String obtainEvent(String... args) {
        StringBuilder sb = new StringBuilder();
        int length = args.length;
        for (int i = 0; i < length; i++) {
            sb.append(args[i]);
            if (i < length - 1) {
                sb.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
        }
        return sb.toString();
    }

    public void systemReady() {
        registerSplitScreenModeObserver();
        registerDisplayListener();
        this.mVivoEventManager = (VivoEventManagerInternal) LocalServices.getService(VivoEventManagerInternal.class);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerDisplayListener() {
        if (this.mWms == null) {
            mHandler.postDelayed(new Runnable() { // from class: com.android.server.wm.VivoStatsInServerImpl$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.registerDisplayListener();
                }
            }, 1000L);
        }
        try {
            if (this.mDisplayManager == null) {
                this.mDisplayManager = (DisplayManager) this.mWms.mContext.getSystemService(DisplayManager.class);
            }
            if (this.mPowerManager == null) {
                this.mPowerManager = (PowerManager) this.mWms.mContext.getSystemService(PowerManager.class);
            }
            this.mDisplayManager.registerDisplayListener(new DisplayListenerImpl(), mHandler);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private final class DisplayListenerImpl implements DisplayManager.DisplayListener {
        private DisplayListenerImpl() {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayAdded(int displayId) {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayRemoved(int displayId) {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayChanged(int displayId) {
            int newState = VivoStatsInServerImpl.this.mPowerManager.isInteractive() ? 2 : 1;
            if (VivoStatsInServerImpl.this.mScreenState != newState) {
                int oldState = VivoStatsInServerImpl.this.mScreenState;
                VivoStatsInServerImpl.this.mScreenState = newState;
                VivoStats.note(8, newState, oldState);
            }
        }
    }

    public void registerSplitScreenModeObserver() {
        if (!this.hasRegisterSplitScreenModeObserver) {
            if (this.mWms == null) {
                VLog.e("VivoStats", "need to wait ams init finished.");
            } else {
                this.mContentResolver = this.mWms.mContext.getContentResolver();
                if (this.mContentResolver != null) {
                    SplitScreenModeObserver splitScreenModeObserver = new SplitScreenModeObserver(mHandler);
                    this.mContentResolver.registerContentObserver(Settings.System.getUriFor(SPLIT_PANEL_MODE_CHANGE_URI), true, splitScreenModeObserver);
                    this.hasRegisterSplitScreenModeObserver = true;
                    VLog.i("VivoStats", "register split screen mode observer successed.");
                    return;
                }
                VLog.e("VivoStats", "ContentResolver is null.");
            }
            mHandler.postDelayed(new Runnable() { // from class: com.android.server.wm.VivoStatsInServerImpl.1
                @Override // java.lang.Runnable
                public void run() {
                    VivoStatsInServerImpl.this.registerSplitScreenModeObserver();
                }
            }, 1000L);
        }
        VLog.i("VivoStats", "register split screen mode observer:" + this.hasRegisterSplitScreenModeObserver);
    }

    private class SplitScreenModeObserver extends ContentObserver {
        public SplitScreenModeObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            try {
                boolean isSplitMode = Settings.System.getInt(VivoStatsInServerImpl.this.mContentResolver, VivoStatsInServerImpl.SPLIT_PANEL_MODE_CHANGE_URI, 0) == 1;
                VLog.d("VivoStats", "cur is in split mode:" + isSplitMode);
                VivoStatsInServerImpl.this.setWhichDocked(isSplitMode);
            } catch (Exception e) {
                VLog.e("VivoStats", "Split Mode Observer error cause:" + e);
            }
        }
    }

    public void initForWms(WindowManagerService wms) {
        this.mWms = wms;
    }

    public void startPemService() {
        VivoStats.getInstance().startPemService();
    }

    public boolean checkIsReset(int level, boolean reset) {
        boolean reset2 = level >= 100 || (VivoStats.mRestart && level >= 99);
        VivoStats.mRestart = false;
        return reset2;
    }

    private final class WhichActivityRun implements Runnable {
        private final ActivityRecord activityRecord;
        private int mDisplayId;
        private boolean mIsResumed;
        private int mWindowMode;

        public WhichActivityRun(ActivityRecord next, int windowMode, int displayId, boolean isResumed) {
            this.activityRecord = next;
            this.mWindowMode = windowMode;
            this.mDisplayId = displayId;
            this.mIsResumed = isResumed;
        }

        /* JADX WARN: Removed duplicated region for block: B:19:0x0105  */
        @Override // java.lang.Runnable
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public void run() {
            /*
                Method dump skipped, instructions count: 631
                To view this dump change 'Code comments level' option to 'DEBUG'
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoStatsInServerImpl.WhichActivityRun.run():void");
        }
    }

    public void noteNetConnect(int netId, int error, int latencyMs, String ipAddr, int port, int uid, long timestamp) {
        nowNetdCountTime = timestamp;
        try {
            if (lastNetdCountTime == 0) {
                lastNetdCountTime = timestamp;
            }
            if (netCountMap.containsKey(Integer.valueOf(uid))) {
                netCountMap.put(Integer.valueOf(uid), Integer.valueOf(netCountMap.get(Integer.valueOf(uid)).intValue() + 1));
            } else {
                netCountMap.put(Integer.valueOf(uid), 1);
            }
        } catch (Exception e) {
            VLog.e("VivoStats", "pie netd count error = " + e);
        }
        if (timestamp - lastNetdCountTime > StoreUtils.MILLIS_PER_HOUR) {
            netCountMap.clear();
            lastNetdCountTime = timestamp;
        }
    }

    public String getNetdCountForPie() throws JSONException {
        String jsonString = null;
        try {
            JSONObject netCountMapJson = new JSONObject();
            for (Map.Entry<Integer, Integer> entry : netCountMap.entrySet()) {
                netCountMapJson.put(String.valueOf(entry.getKey()), entry.getValue());
            }
            jsonString = netCountMapJson.toString();
            if (this.mVivoEventManager != null) {
                this.mVivoEventManager.noteEvent("POWER_ID_NETD_TIME", jsonString);
            }
            VLog.d("VivoStats", "pie netd count eventValue: jsonString = " + jsonString);
            netCountMap.clear();
            lastNetdCountTime = nowNetdCountTime;
        } catch (Exception e) {
            VLog.e("VivoStats", "pie netd count error = " + e);
        }
        return jsonString;
    }
}
