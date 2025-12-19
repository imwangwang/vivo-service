package com.android.server.power;

import android.app.ActivityManager;
import android.content.ContentResolver;
import android.content.Context;
import android.hardware.display.DisplayManager;
import android.hardware.input.IInputManager;
import android.multidisplay.MultiDisplayManagerInternal;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.PowerManager;
import android.os.ServiceManager;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.DisplayInfo;
import com.android.server.input.InputManagerService;
import java.io.FileWriter;
import java.io.IOException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoShutdownThreadImpl implements IVivoShutdownThread {
    private static final int BACKLIGHT_STATE_POLL_SLEEP_MSEC = 50;
    private static final int MAX_BLIGHT_OFF_POLL_TIME = 1000;
    private static final String TAG = "VivoShutdownThread";
    private static Handler mDatabaseHandler;
    private static HandlerThread mDatabaseHandlerThread;
    private static MultiDisplayManagerInternal mMultiDisplayManagerInternal;
    private static String savingPasswordValue = "com.bbk.reboot.notify.lock";
    private boolean mBlightOff;
    private ShutdownThread mShutdownThread;
    private Runnable mShutdownException = new Runnable() { // from class: com.android.server.power.VivoShutdownThreadImpl.1
        @Override // java.lang.Runnable
        public void run() {
            VSlog.i(VivoShutdownThreadImpl.TAG, "Enter ShutdownExceptionRunnable.");
            VivoShutdownThreadImpl.this.doSysRq('c');
        }
    };
    private Runnable mForceReboot = new Runnable() { // from class: com.android.server.power.VivoShutdownThreadImpl.2
        @Override // java.lang.Runnable
        public void run() {
            if (ShutdownThread.mReboot) {
                VSlog.i(VivoShutdownThreadImpl.TAG, "Rebooting, reason: max wait time");
                PowerManagerService.lowLevelReboot("maxWaitTime");
            } else {
                VSlog.i(VivoShutdownThreadImpl.TAG, "shutdown, reason: max wait time");
                PowerManagerService.lowLevelShutdown("maxWaitTime");
            }
        }
    };

    public VivoShutdownThreadImpl(ShutdownThread shutdownThread) {
        this.mShutdownThread = shutdownThread;
    }

    public void runPre() {
        SystemProperties.set("persist.sys.shutdowndone", "1");
    }

    public boolean shutdownInnerPre() {
        if (SystemProperties.get("sys.bsptest.monkey", "0").equals("1") && !VivoPowerManagerServiceImpl.mBatteryLow && !VivoPowerManagerServiceImpl.mBatteryHighTemperature) {
            VSlog.d(TAG, "forbit shutdownInner while monkey is running! property = " + SystemProperties.get("sys.bsptest.monkey", "0") + ", mBatteryLow = " + VivoPowerManagerServiceImpl.mBatteryLow + ", mBatteryHighTemperature = " + VivoPowerManagerServiceImpl.mBatteryHighTemperature);
            return true;
        }
        return false;
    }

    public void skipShowShutdownDialog() {
    }

    public void showShutdownPic(String shutdownReason, Context context) {
        PowerManager pm = (PowerManager) context.getSystemService("power");
        if ((!"recovery-update".equals(shutdownReason) && !"silent".equals(shutdownReason)) || pm.isInteractive()) {
            mDatabaseHandler.postDelayed(this.mShutdownException, 15000L);
            try {
                SystemProperties.set("sys.boot.animshutdown", "0");
                VSlog.d(TAG, "enter showShutdownAnimation !");
                SystemProperties.set("service.bootanim.exit", "0");
                SystemProperties.set("ctl.start", "bootanim");
                VSlog.d(TAG, " leave showShutdownAnimation !");
            } catch (Exception e) {
                VSlog.e(TAG, "failed to set up Properties: " + e);
            }
            mDatabaseHandler.removeCallbacks(this.mShutdownException);
            return;
        }
        try {
            SystemProperties.set("sys.boot.animshutdown", "1");
            VSlog.d(TAG, "The shutdownReason is recovery-update and the screen isn't on, skip shutdown animation here!");
        } catch (Exception e2) {
            VSlog.e(TAG, "failed to set up Properties: " + e2);
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:16:0x0047 A[Catch: all -> 0x00b4, PHI: r1
      0x0047: PHI (r1v4 'shutdownAnimationFinished' boolean) = 
      (r1v3 'shutdownAnimationFinished' boolean)
      (r1v3 'shutdownAnimationFinished' boolean)
      (r1v5 'shutdownAnimationFinished' boolean)
     binds: [B:10:0x0024, B:12:0x0035, B:14:0x0044] A[DONT_GENERATE, DONT_INLINE], TryCatch #0 {, blocks: (B:5:0x000e, B:6:0x0016, B:19:0x0086, B:9:0x001e, B:11:0x0026, B:13:0x0037, B:16:0x0047, B:18:0x007e, B:21:0x0088, B:23:0x008c, B:24:0x00a3), top: B:31:0x000e }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void waitForBroadcastAndAnimationDoneLocked(long r9) {
        /*
            r8 = this;
            java.lang.String r0 = "/sys/power/state"
            java.lang.String r1 = "shutdown_flag=1"
            r8.setShutdownFlag(r0, r1)
            com.android.server.power.ShutdownThread r0 = r8.mShutdownThread
            java.lang.Object r0 = r0.mActionDoneSync
            monitor-enter(r0)
            r1 = 0
            java.lang.String r2 = "VivoShutdownThread"
            java.lang.String r3 = "start waiting for shutdown animation!"
            vivo.util.VSlog.i(r2, r3)     // Catch: java.lang.Throwable -> Lb4
        L16:
            com.android.server.power.ShutdownThread r2 = r8.mShutdownThread     // Catch: java.lang.Throwable -> Lb4
            boolean r2 = r2.mActionDone     // Catch: java.lang.Throwable -> Lb4
            if (r2 == 0) goto L1e
            if (r1 != 0) goto L86
        L1e:
            long r2 = android.os.SystemClock.elapsedRealtime()     // Catch: java.lang.Throwable -> Lb4
            long r2 = r9 - r2
            if (r1 != 0) goto L47
            java.lang.String r4 = "sys.boot.animshutdown"
            java.lang.String r5 = "0"
            java.lang.String r4 = android.os.SystemProperties.get(r4, r5)     // Catch: java.lang.Throwable -> Lb4
            java.lang.String r5 = "1"
            boolean r4 = r4.equals(r5)     // Catch: java.lang.Throwable -> Lb4
            if (r4 == 0) goto L47
            java.lang.String r4 = "VivoShutdownThread"
            java.lang.String r5 = "end waiting for shutdown animation!"
            vivo.util.VSlog.i(r4, r5)     // Catch: java.lang.Throwable -> Lb4
            r1 = 1
            com.android.server.power.ShutdownThread r4 = r8.mShutdownThread     // Catch: java.lang.Throwable -> Lb4
            boolean r4 = r4.mActionDone     // Catch: java.lang.Throwable -> Lb4
            if (r4 == 0) goto L47
            goto L86
        L47:
            java.lang.String r4 = "VivoShutdownThread"
            java.lang.StringBuilder r5 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> Lb4
            r5.<init>()     // Catch: java.lang.Throwable -> Lb4
            java.lang.String r6 = "wait delay : "
            java.lang.StringBuilder r5 = r5.append(r6)     // Catch: java.lang.Throwable -> Lb4
            java.lang.StringBuilder r5 = r5.append(r2)     // Catch: java.lang.Throwable -> Lb4
            java.lang.String r6 = ",mActionDone : "
            java.lang.StringBuilder r5 = r5.append(r6)     // Catch: java.lang.Throwable -> Lb4
            com.android.server.power.ShutdownThread r6 = r8.mShutdownThread     // Catch: java.lang.Throwable -> Lb4
            boolean r6 = r6.mActionDone     // Catch: java.lang.Throwable -> Lb4
            java.lang.StringBuilder r5 = r5.append(r6)     // Catch: java.lang.Throwable -> Lb4
            java.lang.String r6 = ", shutdownAnimationFinished : "
            java.lang.StringBuilder r5 = r5.append(r6)     // Catch: java.lang.Throwable -> Lb4
            java.lang.StringBuilder r5 = r5.append(r1)     // Catch: java.lang.Throwable -> Lb4
            java.lang.String r5 = r5.toString()     // Catch: java.lang.Throwable -> Lb4
            vivo.util.VSlog.i(r4, r5)     // Catch: java.lang.Throwable -> Lb4
            r4 = 0
            int r4 = (r2 > r4 ? 1 : (r2 == r4 ? 0 : -1))
            if (r4 > 0) goto L88
            java.lang.String r4 = "VivoShutdownThread"
            java.lang.String r5 = "Shutdown broadcast timed out"
            vivo.util.VSlog.w(r4, r5)     // Catch: java.lang.Throwable -> Lb4
        L86:
            monitor-exit(r0)     // Catch: java.lang.Throwable -> Lb4
            return
        L88:
            boolean r4 = com.android.server.power.ShutdownThread.mRebootHasProgressBar     // Catch: java.lang.Throwable -> Lb4
            if (r4 == 0) goto La3
            r4 = 10000(0x2710, double:4.9407E-320)
            long r4 = r4 - r2
            double r4 = (double) r4     // Catch: java.lang.Throwable -> Lb4
            r6 = 4607182418800017408(0x3ff0000000000000, double:1.0)
            double r4 = r4 * r6
            r6 = 4611686018427387904(0x4000000000000000, double:2.0)
            double r4 = r4 * r6
            r6 = 4666723172467343360(0x40c3880000000000, double:10000.0)
            double r4 = r4 / r6
            int r4 = (int) r4     // Catch: java.lang.Throwable -> Lb4
            com.android.server.power.ShutdownThread r5 = com.android.server.power.ShutdownThread.sInstance     // Catch: java.lang.Throwable -> Lb4
            r6 = 0
            r5.setRebootProgress(r4, r6)     // Catch: java.lang.Throwable -> Lb4
        La3:
            com.android.server.power.ShutdownThread r4 = r8.mShutdownThread     // Catch: java.lang.InterruptedException -> Lb1 java.lang.Throwable -> Lb4
            java.lang.Object r4 = r4.mActionDoneSync     // Catch: java.lang.InterruptedException -> Lb1 java.lang.Throwable -> Lb4
            r5 = 500(0x1f4, double:2.47E-321)
            long r5 = java.lang.Math.min(r2, r5)     // Catch: java.lang.InterruptedException -> Lb1 java.lang.Throwable -> Lb4
            r4.wait(r5)     // Catch: java.lang.InterruptedException -> Lb1 java.lang.Throwable -> Lb4
            goto Lb2
        Lb1:
            r4 = move-exception
        Lb2:
            goto L16
        Lb4:
            r1 = move-exception
            monitor-exit(r0)     // Catch: java.lang.Throwable -> Lb4
            throw r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.power.VivoShutdownThreadImpl.waitForBroadcastAndAnimationDoneLocked(long):void");
    }

    public void notifyShutdown() {
    }

    public boolean isMdmModemType(Context context) {
        return SystemProperties.get("ro.boot.baseband", "unknown").equals("mdm");
    }

    public void dummy() {
    }

    public void initializeDBHandler() {
        mDatabaseHandlerThread = new HandlerThread("mDatabaseHandlerThread");
        mDatabaseHandlerThread.start();
        mDatabaseHandler = mDatabaseHandlerThread.getThreadHandler();
    }

    private boolean isIndia() {
        String countryCode = SystemProperties.get("ro.product.customize.bbk");
        VSlog.i(TAG, "CUR_MODEL:100; countryCode:" + countryCode);
        return "IN".equals(countryCode);
    }

    private void notifySavingPassword(final Context context) {
        if (mDatabaseHandler == null) {
            VSlog.e(TAG, "mDatabaseHander doesn't exist!");
            return;
        }
        if (TextUtils.isEmpty(savingPasswordValue)) {
            VSlog.e(TAG, "The name can't be empty!");
            return;
        }
        int curUserId = ActivityManager.getCurrentUser();
        if (curUserId != 0) {
            VSlog.e(TAG, "userId " + curUserId + " is invalid for saving!");
        } else {
            mDatabaseHandler.post(new Runnable() { // from class: com.android.server.power.VivoShutdownThreadImpl$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    VivoShutdownThreadImpl.lambda$notifySavingPassword$0(context);
                }
            });
        }
    }

    static /* synthetic */ void lambda$notifySavingPassword$0(Context context) {
        try {
            Settings.Global.putInt(context.getContentResolver(), savingPasswordValue, 1);
            VSlog.w(TAG, "put db 1");
        } catch (Exception e) {
            VSlog.e(TAG, "Settings throws an exception:" + e.toString());
        }
    }

    public void fingerprintRecordReboot(Context context, String rebootReason) {
        try {
            SystemProperties.set("sys.nfc.phone.reboot", "yes");
            if ("recovery-update".equals(rebootReason)) {
                ContentResolver resolver = context.getContentResolver();
                if (Settings.Global.getInt(resolver, "com.bbk.updater.silent", 0) == 1) {
                    VSlog.i(TAG, "silent update");
                    SystemProperties.set("persist.vivo.face.reboot", "silent_update");
                    SystemProperties.set("persist.vivo.finger.reboot", "silent_update");
                    Settings.Global.putInt(resolver, "com.bbk.updater.silent", 0);
                    notifySavingPassword(context);
                } else {
                    VSlog.i(TAG, "normal recovery");
                    SystemProperties.set("persist.vivo.face.reboot", "recovery");
                    SystemProperties.set("persist.vivo.finger.reboot", "recovery");
                }
                return;
            }
            if ("recovery".equals(rebootReason)) {
                VSlog.i(TAG, "normal recovery");
                SystemProperties.set("persist.vivo.face.reboot", "recovery");
                SystemProperties.set("persist.vivo.finger.reboot", "recovery");
            } else if ("silent".equals(rebootReason)) {
                notifySavingPassword(context);
                SystemProperties.set("persist.vivo.face.reboot", "silent");
                SystemProperties.set("persist.vivo.finger.reboot", "silent");
            } else {
                SystemProperties.set("persist.vivo.face.reboot", "user");
                SystemProperties.set("persist.vivo.finger.reboot", "user");
            }
        } catch (Exception e) {
            VSlog.e(TAG, "Settings throws an exception:" + e.toString());
        }
    }

    public void setBacklightOff(Context context) {
        if (context == null || this.mBlightOff) {
            return;
        }
        setShutdownFlag("/sys/lcm/shutdown_flag", "1");
        PowerManager pm = (PowerManager) context.getSystemService("power");
        if (pm == null) {
            VSlog.e(TAG, "check PowerManager: PowerManager service is null");
            return;
        }
        this.mBlightOff = true;
        VSlog.d(TAG, "setBacklightBrightness: Off");
        pm.goToSleep(SystemClock.uptimeMillis(), 103, 1);
    }

    public void pollBacklightOff(Context context) {
        if (context == null) {
            return;
        }
        try {
            DisplayManager displayManager = (DisplayManager) context.getSystemService("display");
            DisplayInfo di = new DisplayInfo();
            long endTime = SystemClock.elapsedRealtime() + 1000;
            long timeOut = endTime - SystemClock.elapsedRealtime();
            while (timeOut > 0) {
                displayManager.getDisplay(0).getDisplayInfo(di);
                if (di.state == 1) {
                    break;
                }
                SystemClock.sleep(50L);
                timeOut = endTime - SystemClock.elapsedRealtime();
            }
            VSlog.i(TAG, "Backlight polling take:" + (1000 - timeOut) + " ms");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void setInputDispatchMode(boolean enable) {
        try {
            InputManagerService inputManagerService = IInputManager.Stub.asInterface(ServiceManager.getServiceOrThrow("input"));
            if (inputManagerService != null) {
                inputManagerService.setInputDispatchMode(enable, enable);
            } else {
                VSlog.e(TAG, "InputManagerService can not get");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /*  JADX ERROR: JadxRuntimeException in pass: RegionMakerVisitor
        jadx.core.utils.exceptions.JadxRuntimeException: Can't find top splitter block for handler:B:6:0x0011
        	at jadx.core.utils.BlockUtils.getTopSplitterForHandler(BlockUtils.java:1178)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.collectHandlerRegions(ExcHandlersRegionMaker.java:53)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.process(ExcHandlersRegionMaker.java:38)
        	at jadx.core.dex.visitors.regions.RegionMakerVisitor.visit(RegionMakerVisitor.java:27)
        */
    /* JADX INFO: Access modifiers changed from: private */
    public void doSysRq(char r5) {
        /*
            r4 = this;
            r0 = 0
            java.io.FileWriter r1 = new java.io.FileWriter     // Catch: java.lang.Throwable -> L13 java.io.IOException -> L15
            java.lang.String r2 = "/proc/sysrq-trigger"
            r1.<init>(r2)     // Catch: java.lang.Throwable -> L13 java.io.IOException -> L15
            r0 = r1
            r0.write(r5)     // Catch: java.lang.Throwable -> L13 java.io.IOException -> L15
            r0.close()     // Catch: java.io.IOException -> L11
        L10:
            goto L24
        L11:
            r1 = move-exception
            goto L10
        L13:
            r1 = move-exception
            goto L25
        L15:
            r1 = move-exception
            java.lang.String r2 = "VivoShutdownThread"
            java.lang.String r3 = "Failed to write to /proc/sysrq-trigger"
            vivo.util.VSlog.w(r2, r3, r1)     // Catch: java.lang.Throwable -> L13
            if (r0 == 0) goto L24
            r0.close()     // Catch: java.io.IOException -> L11
            goto L10
        L24:
            return
        L25:
            if (r0 == 0) goto L2d
            r0.close()     // Catch: java.io.IOException -> L2b
        L2a:
            goto L2d
        L2b:
            r2 = move-exception
            goto L2a
        L2d:
            throw r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.power.VivoShutdownThreadImpl.doSysRq(char):void");
    }

    public void setShutdownFlag(String sys_path, String value) {
        try {
            FileWriter shutdown_flag = new FileWriter(sys_path);
            try {
                shutdown_flag.write(value);
                VSlog.d(TAG, "set " + sys_path + ", value = " + value);
                shutdown_flag.close();
                shutdown_flag.close();
            } finally {
            }
        } catch (IOException e) {
            VSlog.w(TAG, "Failed to write to " + sys_path, e);
        }
    }

    public void setMaxRebootWaitTime(long waitTime) {
        if (mDatabaseHandler != null) {
            mDatabaseHandler.postDelayed(this.mForceReboot, waitTime);
        }
    }

    public void cancelMaxRebootWaitTime() {
        if (mDatabaseHandler != null && mDatabaseHandler.hasCallbacks(this.mForceReboot)) {
            mDatabaseHandler.removeCallbacks(this.mForceReboot);
        }
    }
}
