package com.vivo.services.proxy.game;

import android.util.SparseArray;
import com.android.server.am.VivoActiveServiceImpl;
import com.vivo.services.proxy.broadcast.BroadcastConfigs;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.rms.Platform;
import com.vivo.services.rms.cgrp.CgrpUtils;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashSet;

/* loaded from: classes.dex */
public class GameSceneProxyManager {
    public static final int SERVICE_MAX_DELYEED_TIME = 3600000;
    private static VivoActiveServiceImpl sActiveServiceImpl;
    private static final SparseArray<HashSet<String>> PROXY_PROCESSES = new SparseArray<>();
    private static int sProxySize = 0;

    public static void initialize(VivoActiveServiceImpl vas) {
        sActiveServiceImpl = vas;
    }

    public static void addProcessBroadcastProxy(String process, int userId) {
        synchronized (PROXY_PROCESSES) {
            HashSet<String> processes = PROXY_PROCESSES.get(userId);
            if (processes == null) {
                processes = new HashSet<>();
                PROXY_PROCESSES.put(userId, processes);
            }
            if (!processes.contains(process)) {
                processes.add(process);
                sProxySize++;
            }
        }
    }

    public static void onProcessAttached(String process, int userId) {
        rescheduleBroadcast(process, userId);
    }

    public static void onGameExit() {
        rescheduleBroadcast();
        if (sActiveServiceImpl != null) {
            sActiveServiceImpl.rescheduleServiceProxyedByGameScene();
        }
    }

    private static boolean isEnabled(String pkgName) {
        if (!Platform.isOverSeas() && CgrpUtils.isGameSceneOpt()) {
            return QoSInjectorImpl.getInstance().isGameProxyApp(pkgName);
        }
        return false;
    }

    public static boolean isBroadcastAllowRestartLocked(String pkgName, String process) {
        return !isEnabled(pkgName) || BroadcastConfigs.PROCESS_ALLOW_RESTART_IN_GAME.contains(process);
    }

    public static boolean isServiceAllowRestartLocked(String pkgName, String process, String componentName) {
        return !isEnabled(pkgName) || BroadcastConfigs.PROCESS_ALLOW_RESTART_IN_GAME.contains(process) || BroadcastConfigs.COMPONENT_ALLOW_RESTART_IN_GAME.contains(componentName);
    }

    private static void rescheduleBroadcast() {
        SparseArray<ArrayList<String>> processes = null;
        synchronized (PROXY_PROCESSES) {
            if (sProxySize == 0) {
                return;
            }
            for (int i = 0; i < PROXY_PROCESSES.size(); i++) {
                if (!PROXY_PROCESSES.valueAt(i).isEmpty()) {
                    if (processes == null) {
                        processes = new SparseArray<>();
                    }
                    processes.put(PROXY_PROCESSES.keyAt(i), new ArrayList<>(PROXY_PROCESSES.valueAt(i)));
                }
                PROXY_PROCESSES.valueAt(i).clear();
            }
            sProxySize = 0;
        }
    }

    private static void rescheduleBroadcast(String process, int userId) {
        synchronized (PROXY_PROCESSES) {
            HashSet<String> processes = PROXY_PROCESSES.get(userId);
            if (processes != null && processes.contains(process)) {
                sProxySize--;
                processes.remove(process);
            }
        }
    }

    public static void dump(PrintWriter pw) {
        pw.println("GameSceneProxyManager:");
        dumpBroadcast(pw);
        if (sActiveServiceImpl != null) {
            sActiveServiceImpl.dumpServiceProxyedByGameScene(pw);
        }
    }

    public static void dumpBroadcast(PrintWriter pw) {
        SparseArray<HashSet<String>> processes = null;
        synchronized (PROXY_PROCESSES) {
            if (sProxySize == 0) {
                return;
            }
            for (int i = 0; i < PROXY_PROCESSES.size(); i++) {
                if (!PROXY_PROCESSES.valueAt(i).isEmpty()) {
                    if (processes == null) {
                        processes = new SparseArray<>();
                    }
                    processes.put(PROXY_PROCESSES.keyAt(i), new HashSet<>(PROXY_PROCESSES.valueAt(i)));
                }
            }
        }
    }
}
