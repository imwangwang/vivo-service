package com.vivo.services.rms;

import android.os.SystemProperties;
import com.android.internal.os.PerfThread;
import com.vivo.common.utils.VLog;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.cgrp.CgrpUtils;
import com.vivo.services.vivo4dgamevibrator.Vivo4DGameVibratorService;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/* loaded from: classes.dex */
public class GameOptManager {
    public static final String GAME_WATCH_PKGNAME = "com.vivo.gamewatch";
    public static final String TAG = "GameOpt";
    private static String sName;
    private static int sPid;
    private static int sUid;
    private static final boolean GAME_SDK_DEBUG = SystemProperties.getBoolean("persist.rms.gamesdk.debug", false);
    private static volatile boolean sPlaying = false;
    private static volatile boolean sFreeformPlaying = false;
    private static List<String> sFreeformGameList = new CopyOnWriteArrayList();
    private static boolean mIsLimitRes = false;
    private static int[] sCpulimit = {QoSConstants.VPERF_VIVO_CPU_LIMIT_CONTROL, 88000003};
    private static final Set<GameSdkInfoListener> GAME_SDK_INFO_LISTENERS = new HashSet();
    private static ArrayList<String> mGameList = new ArrayList<String>() { // from class: com.vivo.services.rms.GameOptManager.1
        {
            add("com.miHoYo.ys");
            add("com.miHoYo.Yuanshen");
            add("com.netease.party.vivo");
            add("com.netease.party");
            add("com.miHoYo.hkrpg");
            add("com.mobile.legends");
            add(Vivo4DGameVibratorService.PUBG_PKG);
            add(Vivo4DGameVibratorService.BGMI_PKG);
        }
    };

    public interface GameSdkInfoListener {
        void onGameSdkInfoChange(String str, int i, int i2, String str2);
    }

    public static boolean isGamePlaying() {
        return sPlaying;
    }

    public static boolean isFreeformGamePlaying() {
        return sFreeformPlaying;
    }

    public static int getGamingUid() {
        return sUid;
    }

    public static void onProcDeath(String pkgName) {
        if ("com.vivo.gamewatch".equals(pkgName)) {
            if (sName != null && !mGameList.contains(sName)) {
                exitGame(sName, sPid);
            }
            if (!sFreeformGameList.isEmpty()) {
                sFreeformGameList.removeIf(new Predicate() { // from class: com.vivo.services.rms.GameOptManager$$ExternalSyntheticLambda0
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return GameOptManager.lambda$onProcDeath$0((String) obj);
                    }
                });
                if (sFreeformGameList.isEmpty()) {
                    sFreeformPlaying = false;
                }
            }
            VLog.i(TAG, "gamewatch death clear game");
        }
    }

    static /* synthetic */ boolean lambda$onProcDeath$0(String gameName) {
        return (gameName.contains(mGameList.get(0)) || gameName.contains(mGameList.get(1))) ? false : true;
    }

    public static void enterGame(String pkg, int pid) {
        ProcessInfo info = AppManager.getInstance().getProcessInfo(pid);
        if (info == null || isGameHangUp(pid)) {
            return;
        }
        if (isPlayInFreeform(info)) {
            if (sFreeformGameList.contains(generateKey(pid, pkg))) {
                return;
            }
            sFreeformPlaying = true;
            sFreeformGameList.add(generateKey(pid, pkg));
            VLog.i(TAG, String.format("enterFreeformGame pkg=%s pid=%d", pkg, Integer.valueOf(pid)));
            return;
        }
        if (!sPlaying && info.mPkgName.equals(pkg)) {
            startGameInternal(pkg, pid, info.mUid);
            VLog.i(TAG, String.format("enterGame pkg=%s pid=%d", pkg, Integer.valueOf(pid)));
        }
    }

    public static void exitGame(final String pkg, int pid) {
        if (pid == 0) {
            if (sPlaying && sName != null && sName.equals(pkg)) {
                exitGameInternal(pkg, 0);
                VLog.i(TAG, String.format("exitGame pkg=%s pid=%d", pkg, Integer.valueOf(pid)));
            }
            if (sFreeformPlaying && !sFreeformGameList.isEmpty()) {
                sFreeformGameList.removeIf(new Predicate() { // from class: com.vivo.services.rms.GameOptManager$$ExternalSyntheticLambda2
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return ((String) obj).contains(pkg);
                    }
                });
                if (sFreeformGameList.isEmpty()) {
                    sFreeformPlaying = false;
                }
                VLog.i(TAG, String.format("exitFreeformGame pkg=%s pid=%d", pkg, Integer.valueOf(pid)));
                return;
            }
            return;
        }
        if (sPlaying && sName != null && sName.equals(pkg) && sPid == pid) {
            exitGameInternal(pkg, pid);
            VLog.i(TAG, String.format("exitGame pkg=%s pid=%d", pkg, Integer.valueOf(pid)));
        } else if (sFreeformPlaying && sFreeformGameList.contains(generateKey(pid, pkg))) {
            sFreeformGameList.remove(generateKey(pid, pkg));
            if (sFreeformGameList.isEmpty()) {
                sFreeformPlaying = false;
            }
            VLog.i(TAG, String.format("exitFreeformGame pkg=%s pid=%d", pkg, Integer.valueOf(pid)));
        }
    }

    private static void startGameInternal(final String pkg, final int pid, int uid) {
        sUid = uid;
        sPid = pid;
        sName = pkg;
        sPlaying = true;
        QoSInjectorImpl.getInstance().notifyGameStateChanged(pkg, pid, uid, true);
        PerfThread.getHandler().post(new Runnable() { // from class: com.vivo.services.rms.GameOptManager$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                GameOptManager.lambda$startGameInternal$2(pkg, pid);
            }
        });
    }

    static /* synthetic */ void lambda$startGameInternal$2(String pkg, int pid) {
        if (CgrpUtils.isGameSceneEnable() && VspaConfigs.isGameOpt(pkg)) {
            mIsLimitRes = true;
            CgrpUtils.setkswapdLimitInGame(true);
            CgrpUtils.setVivoDaemonLimitInGame(true);
        }
        RmsInjectorImpl.getInstance().updateGameScene(pkg, pid, true);
    }

    private static void exitGameInternal(final String pkg, final int pid) {
        sPlaying = false;
        sName = null;
        sPid = -1;
        sUid = -1;
        QoSInjectorImpl.getInstance().notifyGameStateChanged(pkg, pid, -1, false);
        PerfThread.getHandler().post(new Runnable() { // from class: com.vivo.services.rms.GameOptManager$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                GameOptManager.lambda$exitGameInternal$3(pkg, pid);
            }
        });
    }

    static /* synthetic */ void lambda$exitGameInternal$3(String pkg, int pid) {
        if (mIsLimitRes) {
            mIsLimitRes = false;
            CgrpUtils.setkswapdLimitInGame(false);
            CgrpUtils.setVivoDaemonLimitInGame(false);
        }
        RmsInjectorImpl.getInstance().updateGameScene(pkg, pid, false);
    }

    public static void smartWindow2fullScreen(String pkg, int pid) {
        if (sFreeformPlaying && !sFreeformGameList.isEmpty() && sFreeformGameList.contains(generateKey(pid, pkg))) {
            sFreeformGameList.remove(generateKey(pid, pkg));
            if (sFreeformGameList.isEmpty()) {
                sFreeformPlaying = false;
            }
            if (sPlaying) {
                exitGameInternal(sName, sPid);
                VLog.i(TAG, String.format(" fullScreenExitGame pkg=%s pid=%d", pkg, Integer.valueOf(pid)));
            }
            ProcessInfo info = AppManager.getInstance().getProcessInfo(pid);
            if (info != null && info.mPkgName.equals(pkg)) {
                startGameInternal(pkg, pid, info.mUid);
            }
            VLog.i(TAG, String.format("pkg=%s 2fullScreen pid=%d", pkg, Integer.valueOf(pid)));
        }
    }

    public static void fullScreen2smartWindow(String pkg, int pid) {
        if (sPlaying && sName != null && sName.equals(pkg)) {
            sFreeformGameList.add(generateKey(pid, pkg));
            sFreeformPlaying = true;
            exitGameInternal(pkg, pid);
            VLog.i(TAG, String.format("pkg=%s 2smartWindow pid=%d", pkg, Integer.valueOf(pid)));
        }
    }

    public static void resetStatus() {
        PerfThread.getHandler().post(new Runnable() { // from class: com.vivo.services.rms.GameOptManager$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                GameOptManager.lambda$resetStatus$4();
            }
        });
    }

    static /* synthetic */ void lambda$resetStatus$4() {
        if (CgrpUtils.isGameSceneEnable()) {
            VLog.i(TAG, "resetStatus");
            CgrpUtils.setkswapdLimitInGame(false);
            CgrpUtils.setVivoDaemonLimitInGame(false);
        }
    }

    public static void onActivityStart(int requestUid, int requestPid, String requestPkgName, String requestProcName, ProcessInfo pi) {
        if (!sPlaying || requestPkgName.equals(sName)) {
            return;
        }
        ProcessInfo info = AppManager.getInstance().getProcessInfo(sPid);
        if (info != null && info.isVisible()) {
            return;
        }
        exitGameInternal(sName, sPid);
        VLog.i(TAG, "game not visible, exit game scene");
    }

    public static int getGamePid() {
        return sPid;
    }

    public static String getGameName() {
        return sName;
    }

    public static boolean isPlayInFreeform(ProcessInfo info) {
        if (info != null) {
            return !info.isWindowInMainScreen();
        }
        return false;
    }

    public static boolean isGameHangUp(int pid) {
        boolean gameHangUpState = QoSInjectorImpl.getInstance().isGameHangUp(pid);
        if (gameHangUpState) {
            QoSInjectorImpl.getInstance().notifyGameHangUpStatus(1, 0, pid, true);
        }
        VLog.i(TAG, "isGameHangUp=" + gameHangUpState);
        return gameHangUpState;
    }

    private static String generateKey(int pid, String pkgName) {
        return String.format(Locale.US, "%d_%s", Integer.valueOf(pid), pkgName);
    }

    static void dealGameSdkInfo(String pkg, int pid, int event, String value) {
        if (GAME_SDK_DEBUG) {
            VLog.d(TAG, "dealGameSdkInfo " + pkg + "_" + pid + " " + event + " " + value);
        }
        synchronized (GAME_SDK_INFO_LISTENERS) {
            for (GameSdkInfoListener gameSdkInfoListener : GAME_SDK_INFO_LISTENERS) {
                gameSdkInfoListener.onGameSdkInfoChange(pkg, pid, event, value);
            }
        }
    }

    public static void dump(PrintWriter pw) {
        pw.println("GameOpt Information:");
        pw.println();
        pw.println("sPlaying=" + sPlaying);
        pw.println("sName=" + sName);
        pw.println("sFreeformPlaying=" + sFreeformPlaying);
        if (sFreeformGameList != null) {
            pw.println("sFreeformGameList=" + sFreeformGameList);
        }
    }

    public static void addGameSdkInfoListener(GameSdkInfoListener gameSdkInfoListener) {
        synchronized (GAME_SDK_INFO_LISTENERS) {
            GAME_SDK_INFO_LISTENERS.add(gameSdkInfoListener);
        }
    }

    public static void removeGameSdkInfoListener(GameSdkInfoListener gameSdkInfoListener) {
        synchronized (GAME_SDK_INFO_LISTENERS) {
            GAME_SDK_INFO_LISTENERS.remove(gameSdkInfoListener);
        }
    }
}
