package com.vivo.services.rms.cgrp;

import android.os.Bundle;
import android.os.ServiceManager;
import android.os.SystemProperties;
import com.android.server.display.common.config.LcmContext;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.vivo.services.daemon.VivoDmServiceProxy;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.config.QoSConfigConstants;
import com.vivo.services.rms.GameOptManager;
import com.vivo.services.rms.Platform;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.VspaConfigs;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.util.JniTool;
import com.vivo.services.vboost.utils.CpuInfoUtils;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import libcore.io.IoUtils;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class CgrpUtils {
    public static final String CGROUP_PROCS_FMT;
    private static final String CGROUP_PROCS_FMT_ACCT = "/sys/fs/cgroup/uid_%d/pid_%d/cgroup.procs";
    private static final String CGROUP_PROCS_FMT_MEMCG = "/dev/memcg/apps/uid_%d/pid_%d/cgroup.procs";
    public static final String CGROUP_ROOT_FMT;
    private static final String CGROUP_ROOT_FMT_ACCT = "/sys/fs/cgroup/uid_%d/pid_%d";
    private static final String CGROUP_ROOT_FMT_MEMCG = "/dev/memcg/apps/uid_%d/pid_%d";
    static boolean DEBUG = false;
    private static final String KEY_32BIT_LIMIT_ENABLE = "key_32bit_limit_enable";
    private static final String KEY_FEATURE_ENABLE = "key_feature_enable";
    private static final String KEY_GAME_FG_LIST = "key_game_fg_list";
    private static final String KEY_GAME_SCENE_OPT_ENABLE = "key_game_scene_opt_enable";
    private static final String KEY_IGNORE_FIFO_IN_GAME = "key_ignore_fifo_in_game";
    private static final String KEY_KEEP_FG_LIST = "key_keep_fg_list";
    private static final String KEY_MAX_CG_FG_RECENT_TIME = "key_max_cg_fg_recent_time";
    private static final String KEY_MOVE_BG_LITTLECORE = "key_move_bg_littlecore";
    private static final String KEY_SET_CGRP_AS_SVP_ENABLE = "key_set_cgrp_as_svp_enable";
    private static final String KEY_SYSTEM_BG_LIST = "key_system_bg_list";
    private static final String KEY_SYSTEM_FG_LIST = "key_system_fg_list";
    private static final String KEY_SYSTEM_SERVER_BG_IN_GAMESCENE = "key_system_server_bg_in_game_scene";
    private static final String KEY_TID_KERNEL_POLICY_ENABLE = "key_tid_kernel_policy_enable";
    private static final String KEY_TOP_SCHED_APP_LIST = "key_top_sched_app_list";
    private static final String KEY_TOP_SLEEPING_LIST = "key_top_sleeping_list";
    private static final String KEY_TOP_USED_APP_LIST = "key_top_app_list";
    private static final String RSC_KSWAPD_PATH = "sys/rsc/svp/kswapd_affinity_limit";
    private static final String RSC_SVP_PATH = "/sys/rsc/rsc_svp";
    static final String TAG = "CgrpController";
    private static boolean s32BitLimitEnable;
    private static boolean sFeatureEnabled;
    private static boolean sGameSceneOptEnabled;
    private static boolean sIgnoreFifoInGame;
    private static boolean sKswapdLimitInGameScene;
    private static int sMaxCgFgRecentTime;
    private static boolean sMoveBg2LittleCore;
    private static boolean sPlatformSupported;
    private static FileWriter sRscSVPWriter;
    private static boolean sSetCgrpAsSVPEnabled;
    private static boolean sSystemServerBgInGameScene;
    private static boolean sTidKernelPolicyEnable;
    private static VivoDmServiceProxy sVivoDmSrvProxy;
    private static final List<String> SYSTEM_FG_LIST = new ArrayList();
    private static final List<String> SYSTEM_BG_LIST = new ArrayList();
    private static final List<String> KEEP_FG_LIST = new ArrayList();
    private static final List<String> GAME_FG_LIST = new ArrayList();
    private static final List<String> TOP_SLEEPING_LIST = new ArrayList();
    private static final List<String> TOP_USED_APP_LIST = new ArrayList();
    private static final List<String> TOP_SCHED_APP_LIST = new ArrayList();
    private static final boolean RSC_SVP_SUPPORTED = new File("/sys/rsc/rsc_svp").exists();
    public static final boolean USE_PER_APP_MEMCG = SystemProperties.getBoolean("ro.config.per_app_memcg", false);

    static {
        CGROUP_PROCS_FMT = USE_PER_APP_MEMCG ? CGROUP_PROCS_FMT_MEMCG : CGROUP_PROCS_FMT_ACCT;
        CGROUP_ROOT_FMT = USE_PER_APP_MEMCG ? CGROUP_ROOT_FMT_MEMCG : CGROUP_ROOT_FMT_ACCT;
        sMaxCgFgRecentTime = 30000;
        sGameSceneOptEnabled = SystemProperties.getBoolean("persist.sys.cgroup.game_opt", true);
        sSystemServerBgInGameScene = SystemProperties.getBoolean("persist.sys.cgroup.ss_bg_in_game", true);
        s32BitLimitEnable = SystemProperties.getBoolean("persist.sys.cgroup.32bit_limit", Platform.is32BitLimitDevice());
        sTidKernelPolicyEnable = false;
        sPlatformSupported = false;
        sFeatureEnabled = false;
        sMoveBg2LittleCore = true;
        sIgnoreFifoInGame = true;
        sSetCgrpAsSVPEnabled = false;
        sKswapdLimitInGameScene = false;
        sVivoDmSrvProxy = null;
        DEBUG = SystemProperties.getBoolean("persist.sys.cgroup.debug", false);
        TOP_USED_APP_LIST.add("com.tencent.mm");
        TOP_SCHED_APP_LIST.add("com.vivo.systemblur.server");
        TOP_SCHED_APP_LIST.add("com.google.android.marvin.talkback");
        TOP_SCHED_APP_LIST.add("org.chromium.latency.walt");
        TOP_SCHED_APP_LIST.add("com.vivo.upslide");
        TOP_SCHED_APP_LIST.add(PivotConstant.PKG_AI_COPILOT);
        TOP_SLEEPING_LIST.add("com.vivo.wallet");
        SYSTEM_FG_LIST.add("com.vivo.voicewakeup");
        SYSTEM_FG_LIST.add(QoSConfigConstants.TAG_ANDROID_MEDIA_MODULE_OVERSEAR);
        SYSTEM_FG_LIST.add(QoSConfigConstants.TAG_ANDROID_MEDIA_MODULE);
        SYSTEM_FG_LIST.add("com.baidu.carlife.vivo");
        SYSTEM_FG_LIST.add("com.android.systemui");
        SYSTEM_FG_LIST.add("com.vivo.anywherecontrol");
        SYSTEM_FG_LIST.add("com.vivo.vdfs");
        KEEP_FG_LIST.add("com.vivo.easyshare");
        KEEP_FG_LIST.add("android.libcore.runner");
        KEEP_FG_LIST.add("com.vivo.screenagent");
        GAME_FG_LIST.add("com.vivo.gamekit");
        GAME_FG_LIST.add(QoSConstants.PROCESS_NAME_BIOMETRICS);
    }

    public static void initialize() {
        sPlatformSupported = initCgrpConfigs();
        boolean z = false;
        sFeatureEnabled = sPlatformSupported && SystemProperties.getBoolean("persist.sys.enable_cgroup", false);
        File file = new File("/sys/rsc/rsc_cgroup");
        sTidKernelPolicyEnable = file.exists() && SystemProperties.getBoolean("persist.sys.cgroup.tid_kernel_policy", true);
        if (RSC_SVP_SUPPORTED) {
            try {
                sRscSVPWriter = new FileWriter("/sys/rsc/rsc_svp");
            } catch (IOException e) {
            }
        }
        sSetCgrpAsSVPEnabled = RSC_SVP_SUPPORTED && sRscSVPWriter != null;
        VSlog.i(TAG, "initialize isSupported=" + sPlatformSupported + " cluster=" + Platform.getCpuCluster());
        if (new File(RSC_KSWAPD_PATH).exists() && SystemProperties.getBoolean("persist.sys.cgroup.game_opt", true)) {
            z = true;
        }
        sKswapdLimitInGameScene = z;
        sVivoDmSrvProxy = VivoDmServiceProxy.asInterface(ServiceManager.getService("vivo_daemon.service"));
    }

    public static boolean initCgrpConfigs() {
        boolean r3;
        boolean r0;
        boolean r1;
        boolean r2;
        boolean r4;
        boolean r5;
        int cluster = Platform.getCpuCluster();
        if (cluster == -1) {
            return false;
        }
        File file = new File("/dev/cpuset/l-background");
        if (!file.exists()) {
            return false;
        }
        boolean r6 = false;
        boolean r7 = false;
        if (cluster == 0) {
            return false;
        }
        if (cluster == 6) {
            r0 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_L_BACKGROUND, "0-1");
            boolean r12 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_H_BACKGROUND, "0-1 5-6");
            boolean r22 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_L_FOREGROUND, "0-2 5-6");
            r3 = writeCpusetConfigs("/dev/cpuset/foreground/cpus", "0-7");
            r4 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_RESTRICTED, "0-7");
            r5 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_BACKGROUND, "0-1 5-6");
            r6 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_TOP_APP, "0-7");
            r7 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_SYSTEM_BACKGROUND, "0-1 5-6");
            r2 = r22;
            r1 = r12;
        } else if (cluster == 5) {
            r0 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_L_BACKGROUND, "1-2");
            boolean r13 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_H_BACKGROUND, "0-4");
            r2 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_L_FOREGROUND, "0-5");
            r3 = writeCpusetConfigs("/dev/cpuset/foreground/cpus", "0-7");
            r4 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_RESTRICTED, "0-7");
            r5 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_BACKGROUND, "0-2");
            r6 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_TOP_APP, "0-7");
            r7 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_SYSTEM_BACKGROUND, "0-2");
            r1 = r13;
        } else if (cluster == 1) {
            r0 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_L_BACKGROUND, "2-3");
            boolean r14 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_H_BACKGROUND, "0-4");
            boolean r23 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_L_FOREGROUND, "0-5");
            boolean r32 = writeCpusetConfigs("/dev/cpuset/foreground/cpus", "0-7");
            boolean r42 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_RESTRICTED, "0-7");
            r5 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_BACKGROUND, "0-3");
            r6 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_TOP_APP, "0-7");
            r7 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_SYSTEM_BACKGROUND, "0-3");
            r1 = r14;
            r2 = r23;
            r3 = r32;
            r4 = r42;
        } else if (cluster == 2) {
            r0 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_L_BACKGROUND, "2-4");
            boolean r15 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_H_BACKGROUND, "0-5");
            boolean r24 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_L_FOREGROUND, "0-6");
            boolean r33 = writeCpusetConfigs("/dev/cpuset/foreground/cpus", "0-7");
            boolean r43 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_RESTRICTED, "0-7");
            r5 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_BACKGROUND, "0-3");
            r6 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_TOP_APP, "0-7");
            r7 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_SYSTEM_BACKGROUND, "0-3");
            r1 = r15;
            r2 = r24;
            r3 = r33;
            r4 = r43;
        } else if (cluster == 3) {
            r0 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_L_BACKGROUND, "4-5");
            boolean r16 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_H_BACKGROUND, "3-7");
            r2 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_L_FOREGROUND, "2-7");
            r3 = writeCpusetConfigs("/dev/cpuset/foreground/cpus", "0-7");
            r4 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_RESTRICTED, "0-7");
            boolean r52 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_BACKGROUND, "4-7");
            r6 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_TOP_APP, "0-7");
            r7 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_SYSTEM_BACKGROUND, "4-7");
            r1 = r16;
            r5 = r52;
        } else if (cluster == 4) {
            r0 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_L_BACKGROUND, "3-5");
            boolean r17 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_H_BACKGROUND, "2-7");
            r2 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_L_FOREGROUND, "1-7");
            r3 = writeCpusetConfigs("/dev/cpuset/foreground/cpus", "0-7");
            r4 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_RESTRICTED, "0-7");
            boolean r53 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_BACKGROUND, "4-7");
            r6 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_TOP_APP, "0-7");
            r7 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_SYSTEM_BACKGROUND, "4-7");
            r1 = r17;
            r5 = r53;
        } else if (cluster != 7) {
            r3 = false;
            r0 = false;
            r1 = false;
            r2 = false;
            r4 = false;
            r5 = false;
        } else {
            r0 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_L_BACKGROUND, "0-5");
            boolean r18 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_H_BACKGROUND, "0-5");
            r2 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_L_FOREGROUND, "0-5");
            r3 = writeCpusetConfigs("/dev/cpuset/foreground/cpus", "0-7");
            boolean r44 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_RESTRICTED, "0-7");
            r5 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_BACKGROUND, "0-5");
            r6 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_TOP_APP, "0-7");
            r7 = writeCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_SYSTEM_BACKGROUND, "0-5");
            r1 = r18;
            r4 = r44;
        }
        return r0 && r1 && r2 && r3 && r4 && r5 && r6 && r7;
    }

    public static void setConfigs(Bundle data) {
        if (data == null) {
            return;
        }
        synchronized (AppManager.getInstance()) {
            initList(TOP_SLEEPING_LIST, data.getStringArrayList(KEY_TOP_SLEEPING_LIST));
            List<String> list = data.getStringArrayList(KEY_SYSTEM_FG_LIST);
            if (list != null) {
                initList(SYSTEM_FG_LIST, list);
                SYSTEM_FG_LIST.add(QoSConfigConstants.TAG_ANDROID_MEDIA_MODULE_OVERSEAR);
                SYSTEM_FG_LIST.add(QoSConfigConstants.TAG_ANDROID_MEDIA_MODULE);
                SYSTEM_FG_LIST.add("com.baidu.carlife.vivo");
                SYSTEM_FG_LIST.add("com.android.systemui");
                SYSTEM_FG_LIST.add("com.vivo.anywherecontrol");
                SYSTEM_FG_LIST.add("com.vivo.vdfs");
            }
            initList(SYSTEM_BG_LIST, data.getStringArrayList(KEY_SYSTEM_BG_LIST));
            initList(KEEP_FG_LIST, data.getStringArrayList(KEY_KEEP_FG_LIST));
            initList(GAME_FG_LIST, data.getStringArrayList(KEY_GAME_FG_LIST));
            initList(TOP_USED_APP_LIST, data.getStringArrayList(KEY_TOP_USED_APP_LIST));
            initList(TOP_SCHED_APP_LIST, data.getStringArrayList(KEY_TOP_SCHED_APP_LIST));
            sMaxCgFgRecentTime = data.getInt(KEY_MAX_CG_FG_RECENT_TIME, sMaxCgFgRecentTime);
            sSystemServerBgInGameScene = data.getBoolean(KEY_SYSTEM_SERVER_BG_IN_GAMESCENE, sSystemServerBgInGameScene);
            sGameSceneOptEnabled = data.getBoolean(KEY_GAME_SCENE_OPT_ENABLE, sGameSceneOptEnabled);
            File file = new File("/sys/rsc/rsc_cgroup");
            boolean z = true;
            sTidKernelPolicyEnable = file.exists() && SystemProperties.getBoolean("persist.sys.cgroup.tid_kernel_policy", data.getBoolean(KEY_TID_KERNEL_POLICY_ENABLE, sTidKernelPolicyEnable));
            s32BitLimitEnable = Platform.is32BitLimitDevice() && data.getBoolean(KEY_32BIT_LIMIT_ENABLE, s32BitLimitEnable);
            sIgnoreFifoInGame = data.getBoolean(KEY_IGNORE_FIFO_IN_GAME, sIgnoreFifoInGame);
            sMoveBg2LittleCore = data.getBoolean(KEY_MOVE_BG_LITTLECORE, sMoveBg2LittleCore);
            if (!RSC_SVP_SUPPORTED || sRscSVPWriter == null || !data.getBoolean(KEY_SET_CGRP_AS_SVP_ENABLE, sSetCgrpAsSVPEnabled)) {
                z = false;
            }
            sSetCgrpAsSVPEnabled = z;
            setFeatureEnale(data.getBoolean(KEY_FEATURE_ENABLE, sFeatureEnabled));
        }
        BinderGroupController.getInstance().setConfigs(data);
    }

    private static void setFeatureEnale(boolean enable) {
        boolean featureEnable = sPlatformSupported && enable;
        if (featureEnable != sFeatureEnabled) {
            sFeatureEnabled = featureEnable;
            AppManager.getInstance().requestUpdateCgrp("update-cgrp-configs");
        }
    }

    public static boolean isAllowDump() {
        return SystemProperties.getBoolean("persist.rms.allow_dump", false);
    }

    public static void dump(PrintWriter pw, String[] args) {
        if (!isAllowDump()) {
            return;
        }
        synchronized (AppManager.getInstance()) {
            if (args.length >= 2 && LcmContext.LCM_JSON_DEBUG_OBJ.equals(args[0])) {
                DEBUG = Boolean.valueOf(args[1]).booleanValue();
                pw.println("DEBUG = " + DEBUG);
                return;
            }
            if (args.length >= 2 && VivoMultiLandsConstants.CLIENT_ENABLE.equals(args[0])) {
                boolean enable = Boolean.valueOf(args[1]).booleanValue();
                setFeatureEnale(enable);
                pw.println("FeatureEnabled = " + sFeatureEnabled);
                return;
            }
            pw.println("FEATURE_ENABLED = " + sFeatureEnabled);
            pw.println("PLATFORM_SUPPORTED = " + sPlatformSupported);
            pw.println("DEBUG = " + DEBUG);
            if (sFeatureEnabled) {
                dumpList(pw, TOP_SLEEPING_LIST, "TOP_SLEEPING_LIST");
                dumpList(pw, SYSTEM_FG_LIST, "SYSTEM_FG_LIST");
                dumpList(pw, SYSTEM_BG_LIST, "SYSTEM_BG_LIST");
                dumpList(pw, KEEP_FG_LIST, "KEEP_FG_LIST");
                dumpList(pw, TOP_USED_APP_LIST, "TOP_USED_APP_LIST");
                dumpList(pw, TOP_SCHED_APP_LIST, "TOP_SCHED_APP_LIST");
                dumpList(pw, GAME_FG_LIST, "GAME_FG_LIST");
                pw.println("GameSceneOptEnabled = " + sGameSceneOptEnabled);
                pw.println("SystemServerBgInGameScene = " + sSystemServerBgInGameScene);
                pw.println("GameSceneOpt = " + isGameSceneOpt());
                pw.println("IgnoreFifoInGame = " + sIgnoreFifoInGame);
                pw.println("sMoveBg2LittleCore = " + sMoveBg2LittleCore);
                pw.println("TidKernelPolicyEnable = " + sTidKernelPolicyEnable);
                pw.println("32BitLimitEnable = " + s32BitLimitEnable);
                pw.println("SetCgrpAsSVPEnabled = " + sSetCgrpAsSVPEnabled);
                pw.print("/dev/cpuset/l-background/cpus->" + readCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_L_BACKGROUND));
                pw.print("/dev/cpuset/background/cpus->" + readCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_BACKGROUND));
                pw.print("/dev/cpuset/system-background/cpus->" + readCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_SYSTEM_BACKGROUND));
                pw.print("/dev/cpuset/h-background/cpus->" + readCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_H_BACKGROUND));
                pw.print("/dev/cpuset/l-foreground/cpus->" + readCpusetConfigs(CpuInfoUtils.CPU_SET_NODE_L_FOREGROUND));
            }
        }
    }

    public static boolean isIgnoreFifoInGame() {
        return isGameSceneOpt() && sIgnoreFifoInGame;
    }

    public static boolean isMoveBg2LittleCore() {
        return sMoveBg2LittleCore;
    }

    public static boolean isSetCgrpAsSVPEnabled() {
        return sSetCgrpAsSVPEnabled;
    }

    private static String readCpusetConfigs(String fileName) {
        File file = new File(fileName);
        if (file.exists() && file.canRead()) {
            byte[] buffer = new byte[64];
            return readLine(file, buffer);
        }
        return "?";
    }

    public static boolean isSystemFg(String pkgName) {
        return SYSTEM_FG_LIST.contains(pkgName);
    }

    public static boolean isTopUsedApp(String pkgName) {
        return TOP_USED_APP_LIST.contains(pkgName);
    }

    public static boolean isTopSchedApp(String pkgName) {
        return TOP_SCHED_APP_LIST.contains(pkgName);
    }

    public static boolean isSystemBg(String pkgName) {
        return SYSTEM_BG_LIST.contains(pkgName);
    }

    public static boolean isTopSleeping(String pkgName) {
        return TOP_SLEEPING_LIST.contains(pkgName);
    }

    public static boolean isKeepFg(String pkgName) {
        return KEEP_FG_LIST.contains(pkgName);
    }

    public static boolean isGameFg(String pkgName) {
        return GAME_FG_LIST.contains(pkgName);
    }

    public static void initList(List<String> targetList, List<String> list) {
        if (list == null) {
            return;
        }
        synchronized (targetList) {
            targetList.clear();
            targetList.addAll(list);
        }
    }

    public static void dumpList(PrintWriter pw, List<String> list, String tag) {
        if (list == null) {
            return;
        }
        synchronized (list) {
            pw.print(tag);
            pw.print("=");
            pw.println(list);
        }
    }

    public static boolean systemServerBgInGameScene() {
        return sSystemServerBgInGameScene;
    }

    public static boolean islimitKswapdInGameScene() {
        return sKswapdLimitInGameScene;
    }

    public static int maxCgFgRecentTime() {
        return sMaxCgFgRecentTime;
    }

    public static boolean isGameSceneOpt() {
        return GameOptManager.isGamePlaying() && isGameSceneEnable() && VspaConfigs.isGameOpt(GameOptManager.getGameName());
    }

    public static boolean isGamePlayingLimitApp(ProcessInfo pi) {
        if (!GameOptManager.isGamePlaying() || pi.mPkgName.equals(GameOptManager.getGameName())) {
            return false;
        }
        return (("com.android.systemui".equals(pi.mProcName) && pi.hasFocus()) || pi.mPid == AppManager.getInstance().getHomeProcessPid() || (pi.mCgrpSVP && !GameOptManager.isPlayInFreeform(pi))) ? false : true;
    }

    public static boolean isFeatureEnable() {
        return sFeatureEnabled;
    }

    public static boolean isGameSceneEnable() {
        return sGameSceneOptEnabled;
    }

    public static boolean isTidKernelPolicyEnable() {
        return sTidKernelPolicyEnable;
    }

    public static boolean is32BitLimitEnable() {
        return s32BitLimitEnable;
    }

    public static int setProcessChildCgrp(ProcessInfo pi, int group) {
        String pkgName = pi.mPkgName;
        int pid = pi.mPid;
        int uid = pi.mUid;
        int tSize = 0;
        File file = new File(String.format(getCgroupProcsPath(uid, pid), new Object[0]));
        if (!file.exists()) {
            return 0;
        }
        BufferedReader reader = null;
        try {
            try {
                reader = new BufferedReader(new FileReader(file), 512);
                while (true) {
                    String line = reader.readLine();
                    if (line == null) {
                        break;
                    }
                    int child = Integer.parseInt(line);
                    if (child != pid) {
                        if (DEBUG) {
                            VSlog.i(TAG, String.format("setProcessChildCgrp %s child=%d", pkgName, Integer.valueOf(child)));
                        }
                        tSize += JniTool.setProcessGroupByRsc(child, group, 0);
                    }
                }
            } catch (Exception e) {
                VSlog.e(TAG, "setProcessChildCgrp error" + e);
            }
            return tSize;
        } finally {
            IoUtils.closeQuietly(reader);
        }
    }

    private static String readLine(File file, byte[] buffer) {
        FileInputStream is = null;
        try {
            is = new FileInputStream(file);
            int len = is.read(buffer);
            if (len > 0) {
                int i = 0;
                while (true) {
                    if (i >= len) {
                        break;
                    }
                    if (buffer[i] != 0) {
                        i++;
                    } else {
                        i--;
                        break;
                    }
                }
                if (i >= 0) {
                    String str = new String(buffer, 0, i);
                    IoUtils.closeQuietly(is);
                    return str;
                }
            }
        } catch (FileNotFoundException e) {
        } catch (IOException e2) {
        } catch (Throwable th) {
            IoUtils.closeQuietly(is);
            throw th;
        }
        IoUtils.closeQuietly(is);
        return null;
    }

    private static boolean writeCpusetConfigs(String path, String value) {
        PrintWriter pw = null;
        try {
            try {
                pw = new PrintWriter(new FileOutputStream(path));
                pw.write(value);
                pw.flush();
                IoUtils.closeQuietly(pw);
                return true;
            } catch (Exception e) {
                VSlog.d(TAG, String.format("writeCpuset %s %s error=%s", path, value, e.getMessage()));
                IoUtils.closeQuietly(pw);
                return false;
            }
        } catch (Throwable th) {
            IoUtils.closeQuietly(pw);
            throw th;
        }
    }

    public static void setkswapdLimitInGame(boolean start) {
        FileWriter fileWriter = null;
        if (sKswapdLimitInGameScene) {
            if (!start && GameOptManager.isGamePlaying()) {
                return;
            }
            try {
                try {
                    fileWriter = new FileWriter(RSC_KSWAPD_PATH);
                    String kswapdLimit = start ? "1 1f" : "0";
                    fileWriter.write(kswapdLimit);
                } catch (IOException e) {
                    VSlog.w(TAG, "Failed to write to kswapd_affinity_limit fail", e);
                }
            } finally {
                IoUtils.closeQuietly(fileWriter);
            }
        }
    }

    public static void setVivoDaemonLimitInGame(boolean start) {
        int cluster;
        String cmd_bind_cpu;
        try {
            if (sVivoDmSrvProxy == null) {
                sVivoDmSrvProxy = VivoDmServiceProxy.asInterface(ServiceManager.getService("vivo_daemon.service"));
            }
            if (sVivoDmSrvProxy == null || (cluster = Platform.getCpuCluster()) == -1) {
                return;
            }
            if (cluster == 3 || cluster == 4) {
                cmd_bind_cpu = start ? "kyoPueoraqKwXcaqUOtXZFfVZUodZ8YKcyij8GjPWqHNKK3Sa0NPJqOm3hUcZaTf1Ix2hBtwJuaU8tEt891BsRcpJC+EcvbZ/dG+qCIyMEOaFtwN2UPyI5iLf7hLP+zOQey5ttj7a1NVpShO+0KfZ3kqiTB9URuhv8XlAMbzlHJC6REid0t0bAfzgclBabp//xGNJrR2Gb2TYtm9v0X+Vu440HsMOYmy86xtw3dUgj+CnBDg5zuH5gBUIle2RnzEf2kQF4pbKa2sBJsS388KYbLPCe3IS259b72X8dsyOswr9eqwaIhmlaz7YdywFCMksJpY/raMHF/r0JkZdHCrKQ==" : "cyGIvXmtdslRb9YdZIsvKfDbX6fQZR0a/G80MKcENQ+D8e4o6ApSEeOAiutELZthbUJZ93hoGQgmqalITVNcaRhlCExoweEpqNZtd0u/OOhqZ8ZAeuEm3YFdHSu81b/i4ZES8qQ0n8zVcG8cMG7Oj71e15esuMfkRSU4AwILx31nIu3iT4QDt/8S+ch1ykmersgAEJWsYWEEpql2BGL8/y22QiVd0zr0c2zlGXkQZ7yD3viJa6PXoEoLQmNOkJSCFefkm8hvdwNaMRFmJiWNFpU5NyXCYjjIAj0P0eQFGmr1EnkPCV9j7sAGny3Wn417vPpM10YURMKa1lag1e2dow==";
            } else {
                cmd_bind_cpu = start ? "EvZ6tKGGISXmLxRcHDubq5ttm+v5KmYMD8NHzARDFXD8wbfjEIQqXEY93CS13J6u0LRp94sqQ1hio1IAry0wIDt9mti/DdHtlxT1Af+ZDBsONQO9eNIFj66r7jDn+Fp6WodQNpCH4bVbFDVZBFOTtcN3SCeJF1T/nMhtSm84dOHILDIqPM5m3c20u5V3t+KyWMxQv7ToNi/iZDT6lQxxgauTocjufzghpOhHpEHHzZ3t2eARZOQuz1i0icfuPe81DUng1yzIjiMFLG1v6k1EyeFZ37T01RzIvbVF/fQ2Qtu/gfiyNNEQSVd0FsxZOpAdbDt3OdwRNihb7hjgqp1lqA==" : "eQ7ckpKwqGYxtG1Kz0J5eEB50zGD5Jars1mWUPgR7vIZCO7bC0RF0S+RDV07GIDjf1tgQY0GYJgPXdqTeapM1HMmStX4BhBCM8LPTTO4fJ7PIZm6JhWCjQWoK1gOTIFA7CK6UKU5Aa5SFZliUwNI5ffqL2BICHjPl/UsGx1fi4Kko+tjdeLhI/UunHO0Tuyjg6oSztLX0u+05aSlGF9+ZnyZKFIw3nWy4sTdI35VbPTfuJcI4mZJm73v8n4IegX8/WjNrovWWGcx4vZdYpFZaFPmtLrcukF0BPxFfIDr1IP0oO+nR0ur7zvcdt7Eg7dO6QJkoLRXAEDjXUkFxcQHJw==";
            }
            sVivoDmSrvProxy.runShell(cmd_bind_cpu);
        } catch (Throwable th) {
            VSlog.e(TAG, "taskset -ap 1f `pidof vivo_daemon`:", th);
        }
    }

    public static String getCgroupProcsPath(int uid, int pid) {
        return String.format(Locale.getDefault(), CGROUP_PROCS_FMT, Integer.valueOf(uid), Integer.valueOf(pid));
    }

    public static String getCgroupRoot(int uid, int pid) {
        return String.format(Locale.getDefault(), CGROUP_ROOT_FMT, Integer.valueOf(uid), Integer.valueOf(pid));
    }
}
