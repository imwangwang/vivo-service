package com.vivo.services.rms.display;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.os.SystemProperties;
import android.util.SparseArray;
import android.view.InputEvent;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SurfaceControl;
import com.android.server.ServiceThread;
import com.android.server.display.VivoDisplayManagerServiceImpl;
import com.vivo.common.utils.VLog;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.display.color.GrayTrackerManager;
import com.vivo.services.rms.display.idletime.IdleTimeControl;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Iterator;

/* loaded from: classes.dex */
public class RefreshRateAdjuster {
    private static final String KEY_SDK_VERSION = "debug.rms.refresh_rate_adjuster_version";
    private static final int MSG_INIT = 1;
    private static final int MSG_RELEASE_HANDLES = 2;
    private static final int SDK_VERSION = 230409;
    public static final String TAG = "RefreshRateAdjuster";
    private long mCompositeConfigByAdb;
    private Context mContext;
    private int mDFpsSetByAdb;
    private final SparseArray<Long> mFpsSetByAdb;
    private long mFramePacingSetByAdb;
    private MainHandler mHandler;
    private int mInit;
    private boolean mMotionEventUnfinished;
    private ProcessInfo mMyProc;
    private SceneManager mSceneManager;
    private int mVersion;
    private static long sNextId = 0;
    private static boolean sIsStylusInput = false;
    private static final PhysicalDisplayManager DISPLAY_MANAGER = PhysicalDisplayManager.getInstance();
    private static final GrayTrackerManager GRAY_MANAGER = GrayTrackerManager.getInstance();
    private static final IdleTimeControl IDLETIME_CONTROL = IdleTimeControl.getInstance();

    private static class Instance {
        private static final RefreshRateAdjuster INSTANCE = new RefreshRateAdjuster();

        private Instance() {
        }
    }

    public static RefreshRateAdjuster getInstance() {
        return Instance.INSTANCE;
    }

    private RefreshRateAdjuster() {
        this.mFramePacingSetByAdb = -1L;
        this.mCompositeConfigByAdb = -1L;
        this.mVersion = -1;
        this.mInit = -1;
        this.mFpsSetByAdb = new SparseArray<>();
        this.mDFpsSetByAdb = 0;
        this.mMotionEventUnfinished = false;
        ServiceThread adjusterThread = new ServiceThread("RefreshRateAdjuster", -10, false);
        adjusterThread.start();
        this.mHandler = new MainHandler(adjusterThread.getLooper());
        this.mSceneManager = new SceneManager(this.mHandler.getLooper());
    }

    public void initialize(Context context, VivoDisplayManagerServiceImpl vivoDm) {
        this.mContext = context;
        this.mInit = 1;
        SfUtils.enableVivoFrameRate(false);
        try {
            if (DISPLAY_MANAGER.initialize(vivoDm, context, this.mHandler.getLooper())) {
                this.mHandler.sendEmptyMessage(1);
                SystemProperties.set(KEY_SDK_VERSION, String.valueOf(SDK_VERSION));
            }
        } catch (Exception e) {
            this.mInit = -2;
            VLog.d("RefreshRateAdjuster", "initialize" + e.getMessage());
        }
    }

    public SceneManager getSceneManager() {
        return this.mSceneManager;
    }

    public ProcessInfo getSelfProc() {
        return this.mMyProc;
    }

    public long nextHandle() {
        long j;
        synchronized (this) {
            j = sNextId + 1;
            sNextId = j;
        }
        return j;
    }

    public void requestUpdateActiveConfig(boolean immediately) {
        DISPLAY_MANAGER.requestUpdateActiveConfig(immediately);
    }

    public void requestUpdateActiveConfig() {
        DISPLAY_MANAGER.requestUpdateActiveConfig(false);
    }

    public void requesRescheduleUpdate() {
        DISPLAY_MANAGER.requesRescheduleUpdate();
    }

    public void setModeSwitchingType(int newType) {
        DISPLAY_MANAGER.setModeSwitchingType(newType);
    }

    public void setAlwaysRespectAppRequestedMode(boolean enabled) {
        DISPLAY_MANAGER.setAlwaysRespectAppRequestedMode(enabled);
    }

    public boolean rejectDisplayMode(SurfaceControl.DisplayMode mode) {
        return DISPLAY_MANAGER.rejectDisplayMode(mode);
    }

    public float getActiveRefreshRate() {
        PhysicalDisplay display;
        if (GlobalConfigs.isFeatureSupported() && (display = PhysicalDisplayManager.getInstance().getPhysicalDisplay(0)) != null) {
            return display.getActiveFps();
        }
        return 0.0f;
    }

    public void clearDeathHandles(int caller, ArrayList<String> handles) {
        VLog.d("RefreshRateAdjuster", String.format("clearDeathHandles caller=%d handles=%s", Integer.valueOf(caller), handles));
        releaseHandles(handles);
    }

    public void releaseHandles(ArrayList<String> handles) {
        if (GlobalConfigs.isFeatureSupported() && handles != null && !handles.isEmpty()) {
            this.mHandler.obtainMessage(2, 0, 0, handles).sendToTarget();
        }
    }

    public long acquireRefreshRate(long handle, String sceneName, String reason, int reqDisplay, int reqResolution, int reqFps, int reqDFps, int reqConfigBits, int reqStates, int priority, int duration, int caller, int client, int flags, int arg1, int arg2) {
        ProcessInfo callerApp;
        if (GlobalConfigs.isFeatureSupported() && handle > 0) {
            if (caller <= 0) {
                callerApp = this.mMyProc;
            } else {
                callerApp = AppManager.getInstance().getProcessInfo(caller);
            }
            if (callerApp == null) {
                VLog.e("RefreshRateAdjuster", "acquireRefreshRate callerApp not found " + caller);
                return -1L;
            }
            ProcessInfo clientApp = AppManager.getInstance().getProcessInfo(client);
            if (client > 0 && clientApp == null) {
                VLog.e("RefreshRateAdjuster", "acquireRefreshRate clientApp not found " + client);
                return -1L;
            }
            if (this.mSceneManager.acquireRefreshRate(String.format("%d_%d", Integer.valueOf(callerApp.mPid), Long.valueOf(handle)), sceneName, reason, reqDisplay, reqResolution, reqFps, reqDFps, reqConfigBits, reqStates, priority, duration, callerApp, clientApp, flags, arg1, arg2)) {
                return handle;
            }
        }
        return -1L;
    }

    public long acquireRefreshRate(String sceneName, String reason, int reqDisplay, int reqResolution, int reqFps, int reqDFps, int reqConfigBits, int reqStates, int priority, int duration, int caller, int client, int flags) {
        return acquireRefreshRate(nextHandle(), sceneName, reason, reqDisplay, reqResolution, reqFps, reqDFps, reqConfigBits, reqStates, priority, duration, caller, client, flags, 0, 0);
    }

    public long acquireRefreshRate(String sceneName, String reason, int reqDisplay, int reqResolution, int reqFps, int reqDFps, int reqConfigBits, int reqStates, int priority, int duration, int caller, int client, int flags, int arg1, int arg2) {
        return acquireRefreshRate(nextHandle(), sceneName, reason, reqDisplay, reqResolution, reqFps, reqDFps, reqConfigBits, reqStates, priority, duration, caller, client, flags, arg1, arg2);
    }

    @Deprecated
    public long acquireRefreshRate(long handle, String sceneName, String reason, int fps, int priority, int duration, int caller, int client, int states, boolean dfps, int extra) {
        int extra2;
        int reqConfigBits = 0;
        int reqDFps = 0;
        int flags = dfps ? 4 : 0;
        if ((extra & 1) != 0) {
            flags |= 2;
        }
        if ((extra & 2) == 0) {
            extra2 = extra;
        } else {
            reqDFps = (extra >> 16) & 255;
            extra2 = extra & (-3);
        }
        if ((extra2 & 4) != 0) {
            reqConfigBits = (extra2 >> 8) & 255;
            extra2 &= -5;
        }
        if ((extra2 & 8) != 0) {
            flags |= 1;
        }
        if ((extra2 & 16) != 0) {
            flags |= 8;
        }
        return acquireRefreshRate(handle, sceneName, reason, -1, 0, fps, reqDFps, reqConfigBits, states, priority, duration, caller, client, flags, 0, 0);
    }

    public boolean releaseRefreshRate(int caller, long handle) {
        if (GlobalConfigs.isFeatureSupported()) {
            if (caller <= 0) {
                if (this.mMyProc != null) {
                    caller = this.mMyProc.mPid;
                } else {
                    VLog.e("RefreshRateAdjuster", "mMyProc is null ");
                }
            }
            return this.mSceneManager.releaseRefreshRate(String.format("%d_%d", Integer.valueOf(caller), Long.valueOf(handle)));
        }
        return false;
    }

    public boolean releaseRefreshRate(long handle) {
        return releaseRefreshRate(0, handle);
    }

    public boolean createScene(String name, int priority, boolean powerFirst) {
        if (GlobalConfigs.isFeatureSupported()) {
            return this.mSceneManager.createScene(name, priority, powerFirst);
        }
        return false;
    }

    public int getFixedRefreshRateConfigBits(int fps, int hop) {
        PhysicalDisplay display;
        if (!GlobalConfigs.isFeatureSupported() || (display = PhysicalDisplayManager.getInstance().getPhysicalDisplay(0)) == null) {
            return 0;
        }
        return display.getFixedRefreshRateConfigBits(fps, hop);
    }

    @Deprecated
    public void setConfigBits(int caller, int configBits, int configMasks) {
    }

    protected void setResolution(final int width, final int height) {
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.rms.display.RefreshRateAdjuster.1
            @Override // java.lang.Runnable
            public void run() {
                RefreshRateAdjuster.DISPLAY_MANAGER.setResolution(width, height);
            }
        });
    }

    public void setConfigs(Bundle bundle) {
        int version;
        if (bundle != null && (version = bundle.getInt(GlobalConfigs.KEY_VERSION, this.mVersion)) != this.mVersion) {
            this.mVersion = version;
            Bundle sceneConfigs = bundle.getBundle(GlobalConfigs.KEY_SCENE_CONFIGS);
            if (this.mSceneManager != null && sceneConfigs != null) {
                this.mSceneManager.setConfigs(sceneConfigs);
            }
            GlobalConfigs.setConfigs(bundle);
        }
    }

    public void notifyInputEvent(InputEvent event) {
        if (event == null) {
        }
        if (!GlobalConfigs.isFeatureSupported() || DISPLAY_MANAGER.isRespectAppRequestedMode()) {
            DISPLAY_MANAGER.releaseTouchHandler(event.getDisplayId());
            return;
        }
        if (event instanceof MotionEvent) {
            MotionEvent motionEvent = (MotionEvent) event;
            int action = motionEvent.getActionMasked();
            switch (action) {
                case 0:
                    this.mMotionEventUnfinished = true;
                    DISPLAY_MANAGER.onUserTouchEvent(event.getDisplayId(), false, false);
                    if (motionEvent.getToolType(((MotionEvent) event).getActionIndex()) == 2) {
                        sIsStylusInput = true;
                        requestUpdateActiveConfig(true);
                        break;
                    }
                    break;
                case 1:
                case 3:
                    this.mMotionEventUnfinished = false;
                    DISPLAY_MANAGER.onUserTouchEvent(event.getDisplayId(), false, true);
                    sIsStylusInput = false;
                    requestUpdateActiveConfig(true);
                    break;
            }
        }
        if (event instanceof KeyEvent) {
            KeyEvent keyEvent = (KeyEvent) event;
            int action2 = keyEvent.getAction();
            switch (action2) {
                case 0:
                case 1:
                    DISPLAY_MANAGER.onUserTouchEvent(event.getDisplayId(), false, true ^ this.mMotionEventUnfinished);
                    break;
            }
        }
    }

    public boolean isMotionEventUnfinished() {
        return this.mMotionEventUnfinished;
    }

    public boolean isStylusInput() {
        return sIsStylusInput;
    }

    private class MainHandler extends Handler {
        private MainHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    setThreadQos();
                    performInit();
                    break;
                case 2:
                    performReleaseHandles((ArrayList) msg.obj);
                    break;
            }
        }

        private void setThreadQos() {
            RefreshRateAdjuster.this.mHandler.postDelayed(new Runnable() { // from class: com.vivo.services.rms.display.RefreshRateAdjuster.MainHandler.1
                @Override // java.lang.Runnable
                public void run() {
                    QoSInjectorImpl.getInstance().setThreadQoS(Process.myTid(), 160, true);
                    VLog.d("RefreshRateAdjuster", "MSG_INIT:" + Process.myTid());
                }
            }, 25000L);
        }

        private void performInit() {
            RefreshRateAdjuster.this.mMyProc = AppManager.getInstance().getProcessInfo(Process.myPid());
            if (RefreshRateAdjuster.DISPLAY_MANAGER.isMultiConfig() || SystemProperties.getBoolean("persist.sys.vivo.refreshrate_force_open", false)) {
                RefreshRateAdjuster.GRAY_MANAGER.initialize(RefreshRateAdjuster.this.mContext);
                RefreshRateAdjuster.IDLETIME_CONTROL.initialize(RefreshRateAdjuster.this.mContext);
                GlobalConfigs.initialize(RefreshRateAdjuster.this.mContext, RefreshRateAdjuster.this.mHandler.getLooper());
                PromotionSettings.initialize(RefreshRateAdjuster.this.mContext, RefreshRateAdjuster.this.mHandler.getLooper());
                RefreshRateAdjuster.this.requestUpdateActiveConfig();
                return;
            }
            GlobalConfigs.setFeatureSupported(false);
        }

        private void performReleaseHandles(ArrayList<String> handles) {
            Iterator<String> it = handles.iterator();
            while (it.hasNext()) {
                String handle = it.next();
                RefreshRateAdjuster.this.mSceneManager.releaseRefreshRate(handle);
            }
        }
    }

    public int getDFpsSetByAdb() {
        return this.mDFpsSetByAdb;
    }

    /* JADX WARN: Removed duplicated region for block: B:11:0x002a  */
    /* JADX WARN: Removed duplicated region for block: B:26:0x0071  */
    /* JADX WARN: Unreachable blocks removed: 2, instructions: 4 */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void setFpsByShell(java.io.PrintWriter r20, int r21, int r22, int r23, int r24) throws java.lang.Throwable {
        /*
            r19 = this;
            r15 = r19
            r14 = r21
            android.util.SparseArray<java.lang.Long> r13 = r15.mFpsSetByAdb
            monitor-enter(r13)
            android.util.SparseArray<java.lang.Long> r0 = r15.mFpsSetByAdb     // Catch: java.lang.Throwable -> L9c
            java.lang.Object r0 = r0.get(r14)     // Catch: java.lang.Throwable -> L9c
            java.lang.Long r0 = (java.lang.Long) r0     // Catch: java.lang.Throwable -> L9c
            if (r0 == 0) goto L28
            long r1 = r0.longValue()     // Catch: java.lang.Throwable -> L1e
            r15.releaseRefreshRate(r1)     // Catch: java.lang.Throwable -> L1e
            android.util.SparseArray<java.lang.Long> r1 = r15.mFpsSetByAdb     // Catch: java.lang.Throwable -> L1e
            r1.remove(r14)     // Catch: java.lang.Throwable -> L1e
            goto L28
        L1e:
            r0 = move-exception
            r2 = r20
            r16 = r24
            r18 = r13
            r5 = r14
            goto La4
        L28:
            if (r22 <= 0) goto L71
            if (r24 > 0) goto L31
            r1 = 15
            r16 = r1
            goto L33
        L31:
            r16 = r24
        L33:
            java.lang.String r2 = "FixRate"
            java.lang.String r3 = "setFpsByAdb"
            r12 = 0
            r17 = 0
            r5 = 0
            r7 = 0
            r9 = 0
            r10 = 100
            r11 = 0
            r1 = r19
            r4 = r21
            r6 = r22
            r8 = r23
            r18 = r13
            r13 = r17
            r14 = r16
            long r1 = r1.acquireRefreshRate(r2, r3, r4, r5, r6, r7, r8, r9, r10, r11, r12, r13, r14)     // Catch: java.lang.Throwable -> L68
            r3 = 0
            int r3 = (r1 > r3 ? 1 : (r1 == r3 ? 0 : -1))
            if (r3 <= 0) goto L65
            android.util.SparseArray<java.lang.Long> r3 = r15.mFpsSetByAdb     // Catch: java.lang.Throwable -> L68
            java.lang.Long r4 = java.lang.Long.valueOf(r1)     // Catch: java.lang.Throwable -> L68
            r5 = r21
            r3.put(r5, r4)     // Catch: java.lang.Throwable -> L98
            goto L76
        L65:
            r5 = r21
            goto L76
        L68:
            r0 = move-exception
            r5 = r21
            goto L99
        L6c:
            r0 = move-exception
            r18 = r13
            r5 = r14
            goto L99
        L71:
            r18 = r13
            r5 = r14
            r16 = r24
        L76:
            java.lang.String r1 = "setFpsByShell display=%d fps=%d configBits=0X%x flags=0X%x"
            java.lang.Integer r2 = java.lang.Integer.valueOf(r21)     // Catch: java.lang.Throwable -> L98
            java.lang.Integer r3 = java.lang.Integer.valueOf(r22)     // Catch: java.lang.Throwable -> L98
            java.lang.Integer r4 = java.lang.Integer.valueOf(r23)     // Catch: java.lang.Throwable -> L98
            java.lang.Integer r6 = java.lang.Integer.valueOf(r16)     // Catch: java.lang.Throwable -> L98
            java.lang.Object[] r2 = new java.lang.Object[]{r2, r3, r4, r6}     // Catch: java.lang.Throwable -> L98
            java.lang.String r1 = java.lang.String.format(r1, r2)     // Catch: java.lang.Throwable -> L98
            r2 = r20
            r2.println(r1)     // Catch: java.lang.Throwable -> La6
            monitor-exit(r18)     // Catch: java.lang.Throwable -> La6
            return
        L98:
            r0 = move-exception
        L99:
            r2 = r20
            goto La4
        L9c:
            r0 = move-exception
            r2 = r20
            r18 = r13
            r5 = r14
            r16 = r24
        La4:
            monitor-exit(r18)     // Catch: java.lang.Throwable -> La6
            throw r0
        La6:
            r0 = move-exception
            goto La4
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.rms.display.RefreshRateAdjuster.setFpsByShell(java.io.PrintWriter, int, int, int, int):void");
    }

    private void setFramePacingByAdb(int pid, int appFps, int limitFps, int flags, int masks) {
        int appFps2;
        int limitFps2;
        if (this.mFramePacingSetByAdb > 0) {
            releaseRefreshRate(this.mFramePacingSetByAdb);
            this.mFramePacingSetByAdb = -1L;
        }
        if (appFps != 0 || limitFps != 0 || flags != 0 || masks != 0) {
            int acquireFlags = 0;
            if (appFps >= 0) {
                acquireFlags = 0 | 128;
                appFps2 = appFps;
            } else {
                appFps2 = 0;
            }
            if (limitFps >= 0) {
                acquireFlags |= 256;
                limitFps2 = limitFps;
            } else {
                limitFps2 = 0;
            }
            if (masks > 0) {
                acquireFlags |= 512;
            }
            if (acquireFlags == 0) {
                return;
            }
            int arg1 = (appFps2 & 255) | (limitFps2 << 8);
            int arg2 = (flags & 65535) | (masks << 16);
            this.mFramePacingSetByAdb = acquireRefreshRate(nextHandle(), SceneManager.FIX_RATE_SCENE, "FramePacingSetByAdb", -1, 0, appFps2, 0, 0, 0, 100, 0, 0, pid, acquireFlags | 64, arg1, arg2);
        }
    }

    private void setCompositeConfigByAdb(int id, int fps, int supportPhysicalDisplay) {
        int fps2;
        if (this.mCompositeConfigByAdb > 0) {
            releaseRefreshRate(this.mCompositeConfigByAdb);
            this.mCompositeConfigByAdb = -1L;
        }
        if (fps >= 0) {
            fps2 = fps;
        } else {
            fps2 = 0;
        }
        this.mCompositeConfigByAdb = acquireRefreshRate(nextHandle(), SceneManager.FIX_RATE_SCENE, "CompositeConfigByAdb", -1, 0, fps2, 0, 0, 0, 100, 0, 0, 0, 2048, id, supportPhysicalDisplay);
    }

    public void dump(PrintWriter pw, String[] args) throws Throwable {
        int flags;
        int masks;
        int configBits;
        int flags2;
        int configBits2;
        int flags3;
        if (!GlobalConfigs.isAllowDump()) {
            pw.println("Please setprop <persist.rms.allow_dump> or <persist.sys.rms.allow_dump> to true");
            return;
        }
        if (!GlobalConfigs.IS_SUPPORTED) {
            pw.println("Feature not Supported.");
            pw.println("Prop:" + SystemProperties.getBoolean("persist.sys.vivo.refresh_rate_adjuster", true));
            return;
        }
        if (args.length >= 2 && "--debug".equals(args[0])) {
            boolean debug = Boolean.valueOf(args[1]).booleanValue();
            GlobalConfigs.setDebug(debug);
            pw.println("DEBUG=" + debug);
            return;
        }
        if (args.length >= 1 && "--window-settings".equals(args[0])) {
            String title = null;
            if (args.length >= 3 && "--title".equals(args[1])) {
                title = args[2];
            }
            WindowRequestManager.getInstance().dump(pw, title);
            return;
        }
        if (args.length >= 1 && "--config-bits".equals(args[0])) {
            pw.println("ConfigBits:");
            ConfigBitsManager.getInstance().dump(pw, "  ");
            return;
        }
        if (args.length >= 2 && "--set-fps".equals(args[0])) {
            int argsLen = args.length - 1;
            if (argsLen == 4) {
                int display = Integer.parseInt(args[1]);
                int fps = Integer.parseInt(args[2]);
                int configBits3 = GlobalConfigs.parseInteger(args[3]);
                int flags4 = GlobalConfigs.parseInteger(args[4]);
                configBits = configBits3;
                flags2 = flags4;
                configBits2 = fps;
                flags3 = display;
            } else if (argsLen == 3) {
                int display2 = Integer.parseInt(args[1]);
                int fps2 = Integer.parseInt(args[2]);
                int configBits4 = GlobalConfigs.parseInteger(args[3]);
                configBits = configBits4;
                flags2 = 0;
                configBits2 = fps2;
                flags3 = display2;
            } else if (argsLen == 2) {
                int display3 = Integer.parseInt(args[1]);
                configBits = 0;
                flags2 = 0;
                configBits2 = Integer.parseInt(args[2]);
                flags3 = display3;
            } else if (argsLen == 1) {
                configBits = 0;
                flags2 = 0;
                configBits2 = Integer.parseInt(args[1]);
                flags3 = -1;
            } else {
                configBits = 0;
                flags2 = 0;
                configBits2 = 0;
                flags3 = -1;
            }
            setFpsByShell(pw, flags3, configBits2, configBits, flags2);
            return;
        }
        if (args.length >= 2 && "--set-dfps".equals(args[0])) {
            int dfps = Integer.parseInt(args[1]);
            PhysicalDisplay display4 = DISPLAY_MANAGER.getMainPhysicalDisplay();
            if (dfps > 0) {
                this.mDFpsSetByAdb = Math.min(dfps, display4.getMaxRefreshRate());
            } else {
                this.mDFpsSetByAdb = 0;
            }
            requestUpdateActiveConfig();
            pw.println(String.format("setDFpsByAdb dfps=%d", Integer.valueOf(this.mDFpsSetByAdb)));
            return;
        }
        if (args.length >= 3 && "--set-resolution".equals(args[0])) {
            int width = Integer.parseInt(args[1]);
            int height = Integer.parseInt(args[2]);
            pw.println(String.format("setResolution %dx%d", Integer.valueOf(width), Integer.valueOf(height)));
            setResolution(width, height);
            return;
        }
        if (args.length >= 2 && "--set-flags".equals(args[0])) {
            int flags5 = GlobalConfigs.parseInteger(args[1]);
            pw.println(String.format("setFlags 0x%x", Integer.valueOf(flags5)));
            WindowRequestManager.getInstance().setFlags(flags5);
            return;
        }
        int flags6 = args.length;
        if (flags6 >= 2 && "--set-switch-type".equals(args[0])) {
            int newType = Integer.parseInt(args[1]);
            setModeSwitchingType(newType);
            pw.println(String.format("setModeSwitchingType %s", args[1]));
            return;
        }
        int newType2 = args.length;
        if (newType2 >= 2 && "--respect-app-request".equals(args[0])) {
            boolean enabled = Boolean.parseBoolean(args[1]);
            setAlwaysRespectAppRequestedMode(enabled);
            pw.println(String.format("setAlwaysRespectAppRequestedMode %s", args[1]));
            return;
        }
        if (args.length >= 2 && "--set-supported".equals(args[0])) {
            GlobalConfigs.setFeatureSupported(Boolean.parseBoolean(args[1]));
            pw.println(String.format("setFeatureSupported to %s", args[1]));
            return;
        }
        if (args.length >= 4 && "--set-frame-pacing".equals(args[0])) {
            int pid = Integer.parseInt(args[1]);
            int appFps = Integer.parseInt(args[2]);
            int limitFps = Integer.parseInt(args[3]);
            if (args.length < 6) {
                flags = 0;
                masks = 0;
            } else {
                int flags7 = GlobalConfigs.parseInteger(args[4]);
                int masks2 = GlobalConfigs.parseInteger(args[5]);
                flags = flags7;
                masks = masks2;
            }
            setFramePacingByAdb(pid, appFps, limitFps, flags, masks);
            pw.println(String.format("setFramePacingByAdb pid=%d appFps=%d limitFps=%d flags=0x%x masks=0x%x", Integer.valueOf(pid), Integer.valueOf(appFps), Integer.valueOf(limitFps), Integer.valueOf(flags), Integer.valueOf(masks)));
            return;
        }
        if (args.length >= 4 && "--set-composite-config".equals(args[0])) {
            int id = Integer.parseInt(args[1]);
            int fps3 = Integer.parseInt(args[2]);
            int supportPhysicalDisplay = Integer.parseInt(args[3]);
            setCompositeConfigByAdb(id, fps3, supportPhysicalDisplay);
            pw.println(String.format("setCompositeConfigByAdb id=%d fps=%d supportPhysicalDisplay=%d", Integer.valueOf(id), Integer.valueOf(fps3), Integer.valueOf(supportPhysicalDisplay)));
            return;
        }
        if (args.length >= 1 && "--vivoVsyncRate".equals(args[0])) {
            VivoVsyncRateManager.getInstance().dump(pw);
            return;
        }
        if (args.length < 1 || !"--bigdata".equals(args[0])) {
            pw.println("Version:" + this.mVersion);
            pw.println("mInit: " + this.mInit);
            pw.println();
            this.mSceneManager.dumpScenes(pw);
            DISPLAY_MANAGER.dump(pw);
            return;
        }
        Iterator<PhysicalDisplay> it = DISPLAY_MANAGER.getPhysicalDisplays().iterator();
        while (it.hasNext()) {
            PhysicalDisplay display5 = it.next();
            display5.mDataCollector.dump(pw);
        }
    }
}
