package com.vivo.services.proxy.appstart;

import android.util.SparseArray;
import com.vivo.services.proxy.broadcast.BroadcastConfigs;
import com.vivo.services.qos.QoSInjectorImpl;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashSet;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AppStartSceneProxyManager {
    private static final String TAG = "AppStartSceneProxyManager";
    private static final SparseArray<HashSet<String>> PROXY_PROCESSES = new SparseArray<>();
    private static int sProxySize = 0;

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

    public static void onAppStartEnd() {
        rescheduleBroadcast();
    }

    private static boolean isEnabled(String pkgName, int uid) {
        boolean delay = QoSInjectorImpl.getInstance().delayProcStartForQoS(3, pkgName, uid);
        if (delay) {
            VSlog.i(TAG, "delayProcStartForQoS: broadcast, pkg=" + pkgName + ", uid=" + uid);
        }
        return delay;
    }

    public static boolean isBroadcastAllowRestartLocked(String pkgName, String process, int uid) {
        return !isEnabled(pkgName, uid) || BroadcastConfigs.PROCESS_ALLOW_RESTART_IN_APPSTART.contains(process);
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
        pw.println("AppStartSceneProxyManager:");
        dumpBroadcast(pw);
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
