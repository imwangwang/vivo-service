package com.vivo.services.qos.scene.list;

import android.app.ActivityManager;
import android.app.ActivityTaskManager;
import android.app.AppGlobals;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.ApplicationInfo;
import android.net.Credentials;
import android.net.LocalServerSocket;
import android.net.LocalSocket;
import android.os.BatteryManagerInternal;
import android.os.Binder;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.util.FtDeviceInfo;
import android.util.JsonReader;
import android.util.JsonToken;
import android.util.JsonWriter;
import com.android.internal.os.SomeArgs;
import com.android.server.LocalServices;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.appstatistic.IAppTopUsageManager;
import com.vivo.services.autorecover.HomeKeyTracker;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.QoSCoreThread;
import com.vivo.services.qos.scene.BaseScene;
import com.vivo.services.qos.util.DeviceUtils;
import com.vivo.vcodetransbase.EventTransfer;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class CompileScene extends BaseScene {
    private static final int COMPILE_LIST_MAX_SIZE;
    private static final int DEX_OPT_CANCELLED = 2;
    private static final int DEX_OPT_FAILED = -1;
    private static final int DEX_OPT_PERFORMED = 1;
    private static final int DEX_OPT_SKIPPED = 0;
    private static final long MINIMUM_PROFILE_SIZE_FOR_DEXOPT = 1024;
    public static final int REASON_AB_OTA = 10;
    public static final int REASON_BACKGROUND_DEXOPT = 9;
    public static final int REASON_BOOT_AFTER_MAINLINE_UPDATE = 13;
    public static final int REASON_BOOT_AFTER_OTA = 1;
    public static final int REASON_CMDLINE = 12;
    public static final int REASON_DEXOPT_AFTER_EASY_SHARE = 103;
    public static final int REASON_FIRST_BOOT = 0;
    public static final int REASON_INACTIVE_PACKAGE_DOWNGRADE = 11;
    public static final int REASON_INSTALL = 3;
    public static final int REASON_INSTALL_BULK = 5;
    public static final int REASON_INSTALL_BULK_DOWNGRADED = 7;
    public static final int REASON_INSTALL_BULK_SECONDARY = 6;
    public static final int REASON_INSTALL_BULK_SECONDARY_DOWNGRADED = 8;
    public static final int REASON_INSTALL_FAST = 4;
    public static final int REASON_ON_DEMAND = 104;
    public static final int REASON_POST_BOOT = 2;
    public static final int REASON_SCREEN_OFF = 102;
    public static final int REASON_SHARED = 14;
    public static final int REASON_START_APP = 101;
    public static final int REASON_UNKNOWN = -1;
    private static final int STATE_OFF = 1;
    private static final int STATE_ON = 2;
    private static final int STATE_UNKNOWN = 0;
    public static final String TAG = "PerfQoS[CompileScene]";
    private static final ThreadPoolExecutor sDexoptListenerExecutor;
    private IAppTopUsageManager mAppTopUsageManager;
    private BatteryManagerInternal mBatteryManagerInternal;
    private int mBatteryPlugType;
    private int mBatteryStartLevel;
    private int mBoardStartTemp;
    private final AtomicBoolean mCompileInfoListToReportRunning;
    private Context mContext;
    private int[] mCpuFreq;
    private final File mDataDir;
    private LocalServerSocket mDexoptListenerServer;
    private boolean mIsBootCompleted;
    private final int mLastFilter;
    private int mScreenState;
    private int mStartCompileBatteryLevel;
    private long mStartTime;
    private boolean mSystemReady;
    private String mTopAppName;
    private int mUid;
    private static final boolean IS_PERF_BIGDATA_ENABLE = SystemProperties.getBoolean("persist.rms.bigdata_enable", true);
    private static final SimpleDateFormat mDateformat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
    private static final ConcurrentLinkedDeque<String> mCompileList = new ConcurrentLinkedDeque<>();
    private static final ConcurrentLinkedDeque<CompileInfo> mCompileInfoListToReport = new ConcurrentLinkedDeque<>();
    private static final List<String> sFailedPackageNamesPrimary = new ArrayList();
    private static final List<String> sExtractPackageNamesPrimary = new ArrayList();
    private static final List<String> sVerifyPackageNamesPrimary = new ArrayList();
    private static final HashMap<String, Integer> mVerifyPriorityCompileMap = new HashMap<>();
    private static final ConcurrentHashMap<String, StartCompileInfo> mStartCompileInfoMap = new ConcurrentHashMap<>();
    private static final boolean IS_DEBUG = SystemProperties.getBoolean("persist.screenoff.compile.debug", false);

    public static class DexoptResult {
        public static final int DEXOPT_CANCELLED = 40;
        public static final int DEXOPT_FAILED = 30;
        public static final int DEXOPT_PERFORMED = 20;
        public static final int DEXOPT_SKIPPED = 10;
    }

    public static class ReasonMapping {
        public static final String REASON_BG_DEXOPT = "bg-dexopt";
        public static final String REASON_BOOT_AFTER_MAINLINE_UPDATE = "boot-after-mainline-update";
        public static final String REASON_BOOT_AFTER_OTA = "boot-after-ota";
        public static final String REASON_CMDLINE = "cmdline";
        public static final String REASON_DEXOPT_AFTER_EASY_SHARE = "after-easyshare";
        public static final String REASON_FIRST_BOOT = "first-boot";
        public static final String REASON_INACTIVE = "inactive";
        public static final String REASON_INSTALL = "install";
        public static final String REASON_INSTALL_BULK = "install-bulk";
        public static final String REASON_INSTALL_BULK_DOWNGRADED = "install-bulk-downgraded";
        public static final String REASON_INSTALL_BULK_SECONDARY = "install-bulk-secondary";
        public static final String REASON_INSTALL_BULK_SECONDARY_DOWNGRADED = "install-bulk-secondary-downgraded";
        public static final String REASON_INSTALL_FAST = "install-fast";
        public static final String REASON_ON_DEMAND = "on-demand";
        public static final String REASON_PRE_REBOOT_DEXOPT = "ab-ota";
        public static final String REASON_SCREEN_OFF = "screen-off";
        public static final String REASON_START_APP = "start-app";
    }

    static {
        COMPILE_LIST_MAX_SIZE = IS_DEBUG ? 100 : 10;
        sDexoptListenerExecutor = new ThreadPoolExecutor(1, 1, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue());
    }

    public CompileScene(int sceneId, String sceneName, Context context) {
        super(sceneId, sceneName, context);
        this.mDataDir = Environment.getDataDirectory();
        this.mCompileInfoListToReportRunning = new AtomicBoolean(false);
        this.mSystemReady = false;
        this.mAppTopUsageManager = null;
        this.mLastFilter = -1;
        setScheduler(new H(QoSCoreThread.getInstance().getLooper()));
        this.mBatteryManagerInternal = (BatteryManagerInternal) LocalServices.getService(BatteryManagerInternal.class);
        if (!DeviceUtils.isOverSea()) {
            try {
                this.mDexoptListenerServer = new LocalServerSocket("dexopt_compile_listen_to_report");
                sDexoptListenerExecutor.execute(new Runnable() { // from class: com.vivo.services.qos.scene.list.CompileScene.1
                    @Override // java.lang.Runnable
                    public void run() throws IOException {
                        while (CompileScene.this.mDexoptListenerServer != null) {
                            LocalSocket receiver = null;
                            InputStream is = null;
                            try {
                                try {
                                    receiver = CompileScene.this.mDexoptListenerServer.accept();
                                } finally {
                                }
                            } catch (Exception e) {
                                VSlog.e(CompileScene.TAG, e.getMessage());
                                if (receiver != null) {
                                    try {
                                        receiver.close();
                                    } catch (IOException e2) {
                                    }
                                }
                                if (0 != 0) {
                                    is.close();
                                }
                            }
                            if (receiver != null) {
                                receiver.setSoTimeout(100);
                                Credentials pc = receiver.getPeerCredentials();
                                int pid = pc.getPid();
                                int uid = pc.getUid();
                                if (uid != 1000) {
                                    VSlog.e(CompileScene.TAG, "Should be system user");
                                    if (receiver != null) {
                                        try {
                                            receiver.close();
                                        } catch (IOException e3) {
                                        }
                                    }
                                    if (0 != 0) {
                                        try {
                                            is.close();
                                        } catch (IOException e4) {
                                        }
                                    }
                                } else {
                                    is = receiver.getInputStream();
                                    byte[] bytes = is.readAllBytes();
                                    String rawStr = new String(bytes);
                                    if (CompileScene.IS_DEBUG) {
                                        VSlog.d(CompileScene.TAG, "Get InputStream on dexoptListener: " + rawStr + " uid=" + uid + " pid=" + pid);
                                    }
                                    String[] rawArr = rawStr.split(" ");
                                    if (rawArr.length >= 2) {
                                        if ("start".equals(rawArr[0]) && rawArr.length == 5) {
                                            String uuid = rawArr[1];
                                            String packageName = rawArr[2];
                                            String compilerFilter = rawArr[3];
                                            String reason = rawArr[4];
                                            boolean isBootCompleted = SystemProperties.get("dev.bootcomplete", "0").equals("1");
                                            CompileScene.this.notifyStartCompileScene(uuid, isBootCompleted, packageName, compilerFilter, reason);
                                        } else if ("done".equals(rawArr[0]) && rawArr.length == 6) {
                                            String uuid2 = rawArr[1];
                                            String packageName2 = rawArr[2];
                                            String compilerFilter2 = rawArr[3];
                                            String reason2 = rawArr[4];
                                            String statusRaw = rawArr[5];
                                            try {
                                                int status = Integer.parseInt(statusRaw);
                                                CompileScene.this.reportCompileAppInfo(uuid2, packageName2, false, compilerFilter2, reason2, status);
                                            } catch (NumberFormatException nfe) {
                                                VSlog.e(CompileScene.TAG, nfe.getMessage());
                                            }
                                        }
                                    }
                                }
                            }
                            if (receiver != null) {
                                try {
                                    receiver.close();
                                } catch (IOException e5) {
                                }
                            }
                            if (is != null) {
                                try {
                                    is.close();
                                } catch (IOException e6) {
                                }
                            }
                        }
                    }
                });
            } catch (IOException e) {
                VSlog.e(TAG, "Failed to new LocalServerSocket dexopt_compile_listen_to_report", e);
            }
        }
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void active() {
        systemReady();
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void inactive() {
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (mCompileList != null) {
            synchronized (mCompileList) {
                int count = 0;
                Iterator<String> it = mCompileList.iterator();
                while (it.hasNext()) {
                    String compileInfo = it.next();
                    count++;
                    pw.println("#:" + count + VivoWmsFoldUiUtil.COLON_SEPARATOR + compileInfo);
                }
            }
        }
        if (!sFailedPackageNamesPrimary.isEmpty()) {
            pw.println(" sFailedPackageNamesPrimary ");
            pw.println(sFailedPackageNamesPrimary);
        }
        if (!sVerifyPackageNamesPrimary.isEmpty()) {
            pw.println(" sVerifyPackageNamesPrimary ");
            pw.println(sVerifyPackageNamesPrimary);
        }
        if (!sExtractPackageNamesPrimary.isEmpty()) {
            pw.println(" sExtractPackageNamesPrimary ");
            pw.println(sExtractPackageNamesPrimary);
        }
    }

    public void notifyScreenState(int state) {
        if (this.mScreenState == state) {
            return;
        }
        this.mScreenState = state;
    }

    public void reportDexOptEndInternal(boolean done, int dexOptScene, boolean isForPrimaryDex, int numAll, int numDexOpt, int abortReason, int bbl, int ebl, int bbt, int ebt) {
        long usableSpace;
        double usableSpacePercent;
        if (IS_DEBUG) {
            VSlog.d(TAG, "reportDexOptEnd: done= " + done + ", dexOptScene=" + dexOptScene + ", isForPrimaryDex= " + isForPrimaryDex + ", numAll=" + numAll + ", numDexOpt=" + numDexOpt + ", abortReason=" + abortReason + ", bbl= " + bbl + ", ebl= " + ebl + ", bbt= " + bbt + ", ebt= " + ebt);
        }
        if (this.mBatteryManagerInternal == null) {
            this.mBatteryManagerInternal = (BatteryManagerInternal) LocalServices.getService(BatteryManagerInternal.class);
        }
        if (IS_PERF_BIGDATA_ENABLE) {
            int chargeMode = this.mBatteryManagerInternal.getPlugType() == 0 ? 0 : 1;
            long usableSpace2 = this.mDataDir.getUsableSpace();
            long totalSpace = this.mDataDir.getTotalSpace();
            if (totalSpace == 0) {
                usableSpacePercent = -1.0d;
                usableSpace = usableSpace2;
            } else {
                usableSpace = usableSpace2;
                usableSpacePercent = usableSpace / totalSpace;
            }
            int result = done ? 1 : 2;
            HashMap<String, String> params = new HashMap<>();
            params.put("result", String.valueOf(result));
            params.put(QoSConstants.BUNDLE_KEY_COMPILE_SOURCE, String.valueOf(dexOptScene));
            params.put("app_total", String.valueOf(numAll));
            params.put("app_suc", String.valueOf(numDexOpt));
            params.put("interrupt_rea", String.valueOf(abortReason));
            params.put("bite", String.valueOf(usableSpace));
            params.put("free_rom", String.format("%.4f", Double.valueOf(usableSpacePercent)));
            params.put("bbl", String.valueOf(bbl));
            params.put("ebl", String.valueOf(ebl));
            params.put("bbt", String.valueOf(bbt));
            params.put("ebt", String.valueOf(ebt));
            params.put("screen_state", String.valueOf(this.mScreenState));
            params.put("charge_mode", String.valueOf(chargeMode));
            EventTransfer.getInstance().singleEvent("F798", "F798|10001", System.currentTimeMillis(), 0L, params);
        }
    }

    public void reportCompileAppInfo(String packageName, boolean isSystemApp, String filter, int source, int failReason) {
        SomeArgs args = SomeArgs.obtain();
        args.arg1 = packageName;
        args.argi1 = failReason;
        args.argi2 = source;
        args.arg2 = filter;
        args.arg3 = Boolean.valueOf(isSystemApp);
        this.mScheduler.obtainMessage(1, args).sendToTarget();
    }

    public void notifyStartCompileScene(boolean isBootCompleted) {
        this.mIsBootCompleted = isBootCompleted;
        this.mUid = Binder.getCallingUid();
        this.mBoardStartTemp = FtDeviceInfo.getBoardTempure();
        this.mStartTime = System.currentTimeMillis();
        this.mCpuFreq = getCpuFreq();
        this.mBatteryPlugType = getPlugType();
        this.mBatteryStartLevel = getBatteryLevel();
        this.mTopAppName = getTopApp();
    }

    private void systemReady() {
        this.mSystemReady = true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyStartCompileScene(String uuid, boolean isBootCompleted, String packageName, String filter, String reason) {
        notifyDex2oatScene(reason, true);
        int uid = Binder.getCallingUid();
        int boardStartTemp = FtDeviceInfo.getBoardTempure();
        long startTime = System.currentTimeMillis();
        int[] cpuFreq = getCpuFreq();
        int batteryPlugType = getPlugType();
        int batteryStartLevel = getBatteryLevel();
        String topAppName = getTopApp();
        StartCompileInfo startCompileInfo = new StartCompileInfo(uuid, isBootCompleted, uid, boardStartTemp, startTime, cpuFreq, batteryPlugType, batteryStartLevel, topAppName);
        if (mStartCompileInfoMap.size() > 1000) {
            mStartCompileInfoMap.clear();
        }
        mStartCompileInfoMap.put(uuid, startCompileInfo);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:44:0x009d  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void notifyDex2oatScene(java.lang.String r3, boolean r4) {
        /*
            r2 = this;
            int r0 = r3.hashCode()
            r1 = 1
            switch(r0) {
                case -2130464202: goto L92;
                case -1968171580: goto L88;
                case -1425983632: goto L7e;
                case -646618516: goto L74;
                case -587828592: goto L6a;
                case -418526066: goto L5f;
                case -380846599: goto L54;
                case 17118443: goto L48;
                case 1558537393: goto L3c;
                case 1957569947: goto L31;
                case 1988662788: goto L24;
                case 1988762958: goto L17;
                case 2005174776: goto La;
                default: goto L8;
            }
        L8:
            goto L9d
        La:
            java.lang.String r0 = "install-bulk-downgraded"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L8
            r0 = 10
            goto L9e
        L17:
            java.lang.String r0 = "install-fast"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L8
            r0 = 9
            goto L9e
        L24:
            java.lang.String r0 = "install-bulk"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L8
            r0 = 8
            goto L9e
        L31:
            java.lang.String r0 = "install"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L8
            r0 = 7
            goto L9e
        L3c:
            java.lang.String r0 = "install-bulk-secondary-downgraded"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L8
            r0 = 12
            goto L9e
        L48:
            java.lang.String r0 = "install-bulk-secondary"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L8
            r0 = 11
            goto L9e
        L54:
            java.lang.String r0 = "on-demand"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L8
            r0 = 5
            goto L9e
        L5f:
            java.lang.String r0 = "screen-off"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L8
            r0 = 2
            goto L9e
        L6a:
            java.lang.String r0 = "boot-after-ota"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L8
            r0 = 3
            goto L9e
        L74:
            java.lang.String r0 = "after-easyshare"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L8
            r0 = 4
            goto L9e
        L7e:
            java.lang.String r0 = "ab-ota"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L8
            r0 = 6
            goto L9e
        L88:
            java.lang.String r0 = "bg-dexopt"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L8
            r0 = 0
            goto L9e
        L92:
            java.lang.String r0 = "start-app"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L8
            r0 = r1
            goto L9e
        L9d:
            r0 = -1
        L9e:
            switch(r0) {
                case 0: goto Lb2;
                case 1: goto Lb1;
                case 2: goto Lb0;
                case 3: goto Laf;
                case 4: goto Lae;
                case 5: goto Lad;
                case 6: goto La3;
                case 7: goto La2;
                case 8: goto La2;
                case 9: goto La2;
                case 10: goto La2;
                case 11: goto La2;
                case 12: goto La2;
                default: goto La1;
            }
        La1:
            goto Lba
        La2:
            goto Lba
        La3:
            com.vivo.services.qos.QoSInjectorImpl r0 = com.vivo.services.qos.QoSInjectorImpl.getInstance()
            r1 = 128(0x80, float:1.794E-43)
            r0.notifyDex2oatScene(r1, r4)
            goto Lba
        Lad:
            goto Lba
        Lae:
            goto Lba
        Laf:
            goto Lba
        Lb0:
            goto Lba
        Lb1:
            goto Lba
        Lb2:
            com.vivo.services.qos.QoSInjectorImpl r0 = com.vivo.services.qos.QoSInjectorImpl.getInstance()
            r0.notifyDex2oatScene(r1, r4)
        Lba:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.qos.scene.list.CompileScene.notifyDex2oatScene(java.lang.String, boolean):void");
    }

    private static class StartCompileInfo {
        public int batteryPlugType;
        public int batteryStartLevel;
        public int boardStartTemp;
        public int[] cpuFreq;
        public boolean isBootCompleted;
        public long startTime;
        public String topAppName;
        public int uid;
        public String uuid;

        public StartCompileInfo(String uuid, boolean isBootCompleted, int uid, int boardStartTemp, long startTime, int[] cpuFreq, int batteryPlugType, int batteryStartLevel, String topAppName) {
            this.uuid = uuid;
            this.isBootCompleted = isBootCompleted;
            this.uid = uid;
            this.boardStartTemp = boardStartTemp;
            this.startTime = startTime;
            this.cpuFreq = cpuFreq;
            this.batteryPlugType = batteryPlugType;
            this.batteryStartLevel = batteryStartLevel;
            this.topAppName = topAppName;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reportCompileAppInfo(String uuid, String packageName, boolean isSystemApp, String filter, String reason, int dexoptResult) {
        notifyDex2oatScene(reason, false);
        SomeArgs args = SomeArgs.obtain();
        args.arg1 = packageName;
        args.arg2 = Boolean.valueOf(isSystemApp);
        args.arg3 = filter;
        args.arg4 = reason;
        args.arg5 = uuid;
        args.argi1 = dexoptResult;
        this.mScheduler.obtainMessage(2, args).sendToTarget();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void addAppCompileInfArtServiceLocked(String pkgName, boolean isSystemApp, String filter, String reason, String uuid, int dexoptResult) throws InterruptedException, IOException {
        int reasonIntValue = getCompilationReasonIntValue(reason);
        int failreason = getFailReasonFromArtServiceDexoptResult(dexoptResult);
        boolean isSystem = isSystemApp(pkgName);
        addAppCompileInfLocked(uuid, pkgName, failreason, filter, reasonIntValue, isSystem);
    }

    private boolean isSystemApp(String packageName) {
        try {
            ApplicationInfo appInfo = AppGlobals.getPackageManager().getApplicationInfo(packageName, 0L, UserHandle.getCallingUserId());
            if (appInfo != null) {
                if ((appInfo.flags & 1) == 0 && (appInfo.flags & 128) == 0) {
                    if (appInfo.uid != 1000) {
                        return false;
                    }
                }
                return true;
            }
        } catch (Exception e) {
            VSlog.e(TAG, "isSystemApp: " + e.getMessage());
        }
        return false;
    }

    private int getFailReasonFromArtServiceDexoptResult(int dexoptResult) {
        switch (dexoptResult) {
            case 10:
                return 0;
            case 20:
                return 1;
            case 30:
                return -1;
            case 40:
                return 2;
            default:
                return dexoptResult;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void addAppCompileInfLocked(String str, String str2, int i, String str3, int i2, boolean z) throws InterruptedException, IOException {
        int i3;
        long j;
        int[] iArr;
        int i4;
        int i5;
        String str4;
        String str5;
        Throwable th;
        int i6 = this.mUid;
        int i7 = this.mBoardStartTemp;
        long j2 = this.mStartTime;
        int[] iArr2 = this.mCpuFreq;
        int i8 = this.mBatteryPlugType;
        int i9 = this.mBatteryStartLevel;
        String str6 = this.mTopAppName;
        if (str != null) {
            StartCompileInfo startCompileInfo = mStartCompileInfoMap.get(str);
            if (startCompileInfo == null) {
                return;
            }
            int i10 = startCompileInfo.uid;
            int i11 = startCompileInfo.boardStartTemp;
            long j3 = startCompileInfo.startTime;
            int[] iArr3 = startCompileInfo.cpuFreq;
            int i12 = startCompileInfo.batteryPlugType;
            int i13 = startCompileInfo.batteryStartLevel;
            String str7 = startCompileInfo.topAppName;
            mStartCompileInfoMap.remove(str);
            i3 = i11;
            j = j3;
            iArr = iArr3;
            i4 = i12;
            i5 = i13;
            str4 = str7;
        } else {
            i3 = i7;
            j = j2;
            iArr = iArr2;
            i4 = i8;
            i5 = i9;
            str4 = str6;
        }
        collectPriorityCompilePackage(str2, i, str3, i2);
        boolean zCheckArtProfExist = checkArtProfExist(str2);
        int artProfSize = getArtProfSize(str2);
        int iCurrentTimeMillis = (int) (System.currentTimeMillis() - j);
        int boardTempure = FtDeviceInfo.getBoardTempure();
        int batteryLevel = getBatteryLevel();
        int i14 = (i == 1 || i == 20) ? 1 : 0;
        long freeMemory = Process.getFreeMemory();
        List<String> aiTopPkgs = getAiTopPkgs(50);
        CompileInfo compileInfo = new CompileInfo(str2, z, getCGroup(i2), str4, -1, zCheckArtProfExist ? 1 : 0, artProfSize, getCompilationFilterTronValue(str3), i2, j, i5, i3, iCurrentTimeMillis, iArr, i14, i, i4, batteryLevel, this.mScreenState, boardTempure, freeMemory, (aiTopPkgs == null || !aiTopPkgs.contains(str2)) ? 0 : 1);
        addCompileListRecord(compileInfo);
        if (!IS_PERF_BIGDATA_ENABLE) {
            return;
        }
        mCompileInfoListToReport.addLast(compileInfo);
        if (!this.mSystemReady || mCompileInfoListToReport.size() < 20) {
            return;
        }
        try {
            try {
                ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                try {
                    JsonWriter jsonWriter = new JsonWriter(new OutputStreamWriter(byteArrayOutputStream, StandardCharsets.UTF_8));
                    try {
                        jsonWriter.beginArray();
                        Iterator<CompileInfo> it = mCompileInfoListToReport.iterator();
                        while (it.hasNext()) {
                            try {
                                CompileInfo next = it.next();
                                jsonWriter.beginObject();
                                jsonWriter.name("pkg").value(next.pkgName);
                                jsonWriter.name("sys_app").value(next.isSystemApp);
                                jsonWriter.name("cgroup").value(next.cgroup);
                                jsonWriter.name("top_pkg").value(next.topAppName);
                                jsonWriter.name("last_filter").value(next.lastFilter);
                                jsonWriter.name("prof_exists").value(next.profileExist);
                                jsonWriter.name("prof_size").value(next.profileSize);
                                jsonWriter.name(QoSConstants.BUNDLE_KEY_COMPILE_FILTER).value(next.compilerFilter);
                                jsonWriter.name(QoSConstants.BUNDLE_KEY_COMPILE_SOURCE).value(next.source);
                                jsonWriter.name(VivoMediaMetricsHWContent.ThreadExceptionInfo.STARTTIME).value(next.startTime);
                                jsonWriter.name("start_bat_lvl").value(next.batteryStartLevel);
                                jsonWriter.name("start_board_temp").value(next.boardStartTemp);
                                jsonWriter.name("total").value(next.total);
                                if (next.cpuFreq == null) {
                                    jsonWriter.name("cpufreq").nullValue();
                                } else {
                                    jsonWriter.name("cpufreq");
                                    jsonWriter.beginArray();
                                    int length = next.cpuFreq.length;
                                    for (int i15 = 0; i15 < length; i15++) {
                                        jsonWriter.value(r10[i15]);
                                    }
                                    jsonWriter.endArray();
                                }
                                jsonWriter.name("result").value(next.result);
                                jsonWriter.name("fail_reason").value(next.failReason);
                                jsonWriter.name("bat_plug_type").value(next.batteryPlugType);
                                jsonWriter.name("end_bat_lvl").value(next.endBatteryLevel);
                                jsonWriter.name("scr_state").value(next.screenState);
                                jsonWriter.name("end_board_temp").value(next.boardEndTemp);
                                jsonWriter.name("free").value(next.freeMemory);
                                jsonWriter.name("top_label").value(compileInfo.isTopApp);
                                jsonWriter.endObject();
                            } catch (Throwable th2) {
                                th = th2;
                                str5 = TAG;
                                try {
                                    try {
                                        jsonWriter.close();
                                        throw th;
                                    } catch (Throwable th3) {
                                        th.addSuppressed(th3);
                                        throw th;
                                    }
                                } catch (Throwable th4) {
                                    th = th4;
                                    Throwable th5 = th;
                                    try {
                                        byteArrayOutputStream.close();
                                        throw th5;
                                    } catch (Throwable th6) {
                                        try {
                                            th5.addSuppressed(th6);
                                            throw th5;
                                        } catch (IOException e) {
                                            e = e;
                                            VSlog.e(str5, e.getMessage());
                                            return;
                                        }
                                    }
                                }
                            }
                        }
                        jsonWriter.endArray();
                        jsonWriter.flush();
                        String string = byteArrayOutputStream.toString(StandardCharsets.UTF_8);
                        jsonWriter.close();
                        byteArrayOutputStream.close();
                        mCompileInfoListToReport.clear();
                        String strZipString = zipString(string);
                        if (strZipString == null) {
                            return;
                        }
                        if (IS_DEBUG) {
                            VSlog.d(TAG, "compileInfoToReport: " + string);
                            VSlog.d(TAG, "compileInfoToReportZip: " + strZipString);
                            testUnzipStringAndJsonReader(strZipString);
                        }
                        HashMap map = new HashMap();
                        map.put("compress_data", strZipString);
                        EventTransfer.getInstance().singleEvent("F798", "F798|10002", System.currentTimeMillis(), 0L, map);
                    } catch (Throwable th7) {
                        str5 = TAG;
                        th = th7;
                    }
                } catch (Throwable th8) {
                    th = th8;
                    str5 = TAG;
                }
            } catch (IOException e2) {
                e = e2;
                str5 = TAG;
            }
        } finally {
            mCompileInfoListToReport.clear();
        }
    }

    private void testUnzipStringAndJsonReader(String compileInfoToReportZip) throws IOException {
        JsonReader reader = null;
        try {
            try {
                try {
                    try {
                        String str = unzipString(compileInfoToReportZip);
                        VSlog.d(TAG, "compileInfoToReportZip after unzip: " + str);
                        reader = new JsonReader(new StringReader(str));
                        reader.beginArray();
                        while (reader.hasNext()) {
                            reader.beginObject();
                            while (reader.hasNext()) {
                                String name = reader.nextName();
                                if (name.equals("pkg")) {
                                    String pkg = reader.nextString();
                                    VSlog.d(TAG, "pkg: " + pkg);
                                } else if (name.equals("cpufreq")) {
                                    ArrayList<Integer> cpufreq = null;
                                    if (reader.peek() != JsonToken.NULL) {
                                        cpufreq = new ArrayList<>();
                                        reader.beginArray();
                                        while (reader.hasNext()) {
                                            cpufreq.add(Integer.valueOf(reader.nextInt()));
                                        }
                                        reader.endArray();
                                    } else {
                                        reader.nextNull();
                                    }
                                    VSlog.d(TAG, "cpufreq: " + cpufreq);
                                } else {
                                    VSlog.d(TAG, name + ": ");
                                    reader.skipValue();
                                }
                            }
                            reader.endObject();
                        }
                        reader.endArray();
                        reader.close();
                    } catch (IOException e) {
                        VSlog.e(TAG, "failed to read json from compileInfoToReportZip: " + e.getMessage());
                        if (reader != null) {
                            reader.close();
                        }
                    }
                } catch (IllegalArgumentException | DataFormatException e2) {
                    VSlog.e(TAG, "failed to unzip compileInfoToReportZip: " + e2.getMessage());
                    if (reader != null) {
                        reader.close();
                    }
                }
            } catch (IOException e3) {
            }
        } catch (Throwable th) {
            if (0 != 0) {
                try {
                    reader.close();
                } catch (IOException e4) {
                }
            }
            throw th;
        }
    }

    private String unzipString(String zipString) throws DataFormatException, IllegalArgumentException {
        byte[] decode = Base64.getDecoder().decode(zipString);
        Inflater inflater = new Inflater();
        inflater.setInput(decode);
        byte[] bytes = new byte[256];
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream(256);
        while (!inflater.finished()) {
            try {
                int length = inflater.inflate(bytes);
                outputStream.write(bytes, 0, length);
            } catch (Throwable th) {
                inflater.end();
                throw th;
            }
        }
        inflater.end();
        return outputStream.toString();
    }

    private String zipString(String unzipString) {
        Deflater deflater = new Deflater(9);
        try {
            try {
                deflater.setInput(unzipString.getBytes());
                deflater.finish();
                byte[] bytes = new byte[256];
                ByteArrayOutputStream outputStream = new ByteArrayOutputStream(256);
                while (!deflater.finished()) {
                    int length = deflater.deflate(bytes);
                    outputStream.write(bytes, 0, length);
                }
                String output = Base64.getEncoder().encodeToString(outputStream.toByteArray());
                return output;
            } catch (Exception e) {
                VSlog.e(TAG, "failed to zip string: " + e.getMessage());
                deflater.end();
                return null;
            }
        } finally {
            deflater.end();
        }
    }

    private static class CompileInfo {
        int batteryPlugType;
        int batteryStartLevel;
        int boardEndTemp;
        int boardStartTemp;
        String cgroup;
        int compilerFilter;
        int[] cpuFreq;
        int endBatteryLevel;
        int failReason;
        long freeMemory;
        boolean isSystemApp;
        int isTopApp;
        int lastFilter;
        String pkgName;
        int profileExist;
        int profileSize;
        int result;
        int screenState;
        int source;
        long startTime;
        String topAppName;
        int total;

        public CompileInfo(String pkgName, boolean isSystemApp, String cgroup, String topAppName, int lastFilter, int profileExist, int profileSize, int compilerFilter, int source, long startTime, int batteryStartLevel, int boardStartTemp, int total, int[] cpuFreq, int result, int failReason, int batteryPlugType, int endBatteryLevel, int screenState, int boardEndTemp, long freeMemory, int isTopApp) {
            this.pkgName = pkgName;
            this.isSystemApp = isSystemApp;
            this.cgroup = cgroup;
            this.topAppName = topAppName;
            this.lastFilter = lastFilter;
            this.profileExist = profileExist;
            this.profileSize = profileSize;
            this.compilerFilter = compilerFilter;
            this.source = source;
            this.startTime = startTime;
            this.batteryStartLevel = batteryStartLevel;
            this.boardStartTemp = boardStartTemp;
            this.total = total;
            this.cpuFreq = cpuFreq;
            this.result = result;
            this.failReason = failReason;
            this.batteryPlugType = batteryPlugType;
            this.endBatteryLevel = endBatteryLevel;
            this.screenState = screenState;
            this.boardEndTemp = boardEndTemp;
            this.freeMemory = freeMemory;
            this.isTopApp = isTopApp;
        }

        public String toString() {
            return "CompileInfo{pkgName='" + this.pkgName + "', isSystemApp=" + this.isSystemApp + ", cgroup='" + this.cgroup + "', topAppName='" + this.topAppName + "', lastFilter=" + this.lastFilter + ", profileExist=" + this.profileExist + ", profileSize=" + this.profileSize + ", compilerFilter=" + this.compilerFilter + ", source=" + this.source + ", startTime=" + this.startTime + ", batteryStartLevel=" + this.batteryStartLevel + ", boardStartTemp=" + this.boardStartTemp + ", total=" + this.total + ", cpuFreq=" + Arrays.toString(this.cpuFreq) + ", result=" + this.result + ", failReason=" + this.failReason + ", batteryPlugType=" + this.batteryPlugType + ", endBatteryLevel=" + this.endBatteryLevel + ", screenState=" + this.screenState + ", boardEndTemp=" + this.boardEndTemp + ", freeMemory=" + this.freeMemory + '}';
        }
    }

    private List<String> getAiTopPkgs(int n) throws InterruptedException {
        if (!this.mSystemReady) {
            return null;
        }
        if (this.mAppTopUsageManager == null) {
            final CountDownLatch appTopUsageManagerConnectLatch = new CountDownLatch(1);
            Intent intent = new Intent();
            intent.setAction("com.vivo.appstatistic.AppTopUsageService");
            intent.setPackage("com.vivo.abe");
            if (this.mContext != null) {
                this.mContext.bindServiceAsUser(intent, new ServiceConnection() { // from class: com.vivo.services.qos.scene.list.CompileScene.2
                    @Override // android.content.ServiceConnection
                    public void onServiceDisconnected(ComponentName name) {
                        CompileScene.this.mAppTopUsageManager = null;
                        VSlog.d(CompileScene.TAG, "AppTopUsageManager service disconnected.");
                    }

                    @Override // android.content.ServiceConnection
                    public void onServiceConnected(ComponentName name, IBinder service) {
                        VSlog.d(CompileScene.TAG, "AppTopUsageManager service connected.");
                        CompileScene.this.mAppTopUsageManager = IAppTopUsageManager.Stub.asInterface(service);
                        appTopUsageManagerConnectLatch.countDown();
                    }
                }, 1, UserHandle.CURRENT);
                try {
                    appTopUsageManagerConnectLatch.await(2L, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    VSlog.e(TAG, "Interrupted while waiting for connecting to AppTopUsageManager: " + e.getMessage());
                }
            }
        }
        if (this.mAppTopUsageManager == null) {
            return null;
        }
        try {
            List<String> aiTopPkgs = this.mAppTopUsageManager.getTopFgTimeList(n);
            return aiTopPkgs;
        } catch (Exception e2) {
            VSlog.e(TAG, "Error occured while getting top fg usage apps: " + e2.getMessage());
            return null;
        }
    }

    private void addCompileListRecord(CompileInfo compileInfo) {
        if (compileInfo == null) {
            return;
        }
        synchronized (mCompileList) {
            if (mCompileList.size() > COMPILE_LIST_MAX_SIZE) {
                mCompileList.removeLast();
            }
            mCompileList.addFirst(compileInfo.toString());
        }
    }

    private int getPlugType() {
        if (this.mBatteryManagerInternal == null) {
            this.mBatteryManagerInternal = (BatteryManagerInternal) LocalServices.getService(BatteryManagerInternal.class);
        }
        return this.mBatteryManagerInternal.getPlugType();
    }

    private int getBatteryLevel() {
        if (this.mBatteryManagerInternal == null) {
            this.mBatteryManagerInternal = (BatteryManagerInternal) LocalServices.getService(BatteryManagerInternal.class);
        }
        return this.mBatteryManagerInternal.getBatteryLevel();
    }

    private void collectPriorityCompilePackage(String pkgname, int result, String filter, int source) {
        int compilerFilter = getCompilationFilterTronValue(filter);
        switch (result) {
            case -1:
            case 30:
                if (!sFailedPackageNamesPrimary.contains(pkgname)) {
                    sFailedPackageNamesPrimary.add(pkgname);
                    break;
                }
                break;
            case 1:
            case 20:
                sFailedPackageNamesPrimary.remove(pkgname);
                if (compilerFilter == 4 && !sVerifyPackageNamesPrimary.contains(pkgname)) {
                    sVerifyPackageNamesPrimary.add(pkgname);
                } else if (compilerFilter == 9 || compilerFilter == 8) {
                    sVerifyPackageNamesPrimary.remove(pkgname);
                }
                if (compilerFilter == 3 && !sExtractPackageNamesPrimary.contains(pkgname)) {
                    sExtractPackageNamesPrimary.add(pkgname);
                    break;
                } else if (compilerFilter == 9 || compilerFilter == 8) {
                    sExtractPackageNamesPrimary.remove(pkgname);
                    break;
                }
                break;
        }
        Bundle bundle = new Bundle();
        bundle.putString("pkg", pkgname);
        bundle.putInt("result", result);
        bundle.putInt(QoSConstants.BUNDLE_KEY_COMPILE_FILTER, getCompilationFilterTronValue(filter));
        bundle.putInt(QoSConstants.BUNDLE_KEY_COMPILE_SOURCE, source);
        onSceneChangeNotify(bundle);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:47:0x00bd  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private int getCompilationFilterTronValue(java.lang.String r17) {
        /*
            Method dump skipped, instructions count: 312
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.qos.scene.list.CompileScene.getCompilationFilterTronValue(java.lang.String):int");
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:53:0x00cf  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private int getCompilationReasonIntValue(java.lang.String r14) {
        /*
            Method dump skipped, instructions count: 350
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.qos.scene.list.CompileScene.getCompilationReasonIntValue(java.lang.String):int");
    }

    private String getCompilationSourceTronString(int source) {
        switch (source) {
            case 0:
                return "FIRST_BOOT";
            case 1:
                return "BOOT_AFTER_OTA";
            case 2:
                return "POST_BOOT";
            case 3:
                return "INSTALL";
            case 4:
                return "INSTALL_FAST";
            case 5:
                return "INSTALL_BULK";
            case 6:
                return "INSTALL_BULK_SECONDARY";
            case 7:
                return "INSTALL_BULK_DOWNGRADED";
            case 8:
                return "INSTALL_BULK_SECONDARY_DOWNGRADED";
            case 9:
                return "BACKGROUND_DEXOPT";
            case 10:
                return "AB_OTA";
            case 11:
                return "INACTIVE_PACKAGE_DOWNGRADE";
            case 12:
                return "CMDLINE";
            case 13:
                return "SHARED";
            default:
                return HomeKeyTracker.INTERCEPT_REASON_UNKNOWN;
        }
    }

    private boolean checkArtProfExist(String packageName) {
        if (packageName != null) {
            try {
                String profilePath = "/data/misc/profiles/ref/" + packageName + "/primary.prof";
                File profileFile = new File(profilePath);
                if (profileFile.exists() && profileFile.length() > 0) {
                    return true;
                }
                String curProfilePath = "/data/misc/profiles/cur/0/" + packageName + "/primary.prof";
                File curProfileFile = new File(curProfilePath);
                if (curProfileFile.exists()) {
                    return curProfileFile.length() > 0;
                }
                return false;
            } catch (Exception e) {
                VSlog.d(TAG, "checkArtProfExist:" + e);
                return false;
            }
        }
        return false;
    }

    private int getArtProfSize(String packageName) {
        if (packageName != null) {
            try {
                String profilePath = "/data/misc/profiles/ref/" + packageName + "/primary.prof";
                File profileFile = new File(profilePath);
                if (profileFile.exists()) {
                    return (int) profileFile.length();
                }
                return -1;
            } catch (Exception e) {
                VSlog.d(TAG, "checkArtProfExist:" + e);
                return -1;
            }
        }
        return -1;
    }

    private String getCGroup(int reason) {
        boolean isUpgradeBgDexopt = SystemProperties.getBoolean("sys.vivo.is.upgrade_bg_dexopt", false);
        boolean isCeAvailable = SystemProperties.getBoolean("sys.user.0.ce_available", false);
        String reasonStr = getCompilationSourceTronString(reason);
        if (!isUpgradeBgDexopt) {
            if (!reasonStr.contains("INSTALL") || this.mIsBootCompleted) {
                if (reasonStr.contains("BOOT") && !isCeAvailable) {
                    return "fg";
                }
                return "bg";
            }
            return "fg";
        }
        return "fg";
    }

    private static int[] getCpuFreq() {
        return null;
    }

    private String getTopApp() {
        List<ActivityManager.RunningTaskInfo> runningTasks = ActivityTaskManager.getInstance().getTasks(1);
        if (runningTasks == null || runningTasks.isEmpty()) {
            return "";
        }
        ActivityManager.RunningTaskInfo taskInfo = runningTasks.get(0);
        String topActivity = taskInfo.baseActivity.getPackageName();
        return topActivity;
    }

    private class H extends Handler {
        private static final int MSG_COLLECT_APP_COMPILE_INFO = 1;
        private static final int MSG_COLLECT_APP_COMPILE_INFO_ART_SERVICE = 2;

        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws InterruptedException, IOException {
            switch (msg.what) {
                case 1:
                    SomeArgs args1 = (SomeArgs) msg.obj;
                    CompileScene.this.addAppCompileInfLocked(null, (String) args1.arg1, args1.argi1, (String) args1.arg2, args1.argi2, ((Boolean) args1.arg3).booleanValue());
                    break;
                case 2:
                    SomeArgs args = (SomeArgs) msg.obj;
                    CompileScene.this.addAppCompileInfArtServiceLocked((String) args.arg1, ((Boolean) args.arg2).booleanValue(), (String) args.arg3, (String) args.arg4, (String) args.arg5, args.argi1);
                    break;
            }
        }
    }
}
