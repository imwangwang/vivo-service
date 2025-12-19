package com.vivo.services.rms.appmng.namelist;

import android.os.Process;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.appmng.oom.OomManager;
import java.util.ArrayList;

/* loaded from: classes.dex */
public class OomPreviousList {
    private static final int ADJ_STEP = 2;
    private static final int MAX_PREVIOUS_APPS = 40;
    private static int TIME_OUT = -1;
    private static final ArrayList<String> EXCLUDED_LIST = new ArrayList<>();
    private static final long sTotalMem = Process.getTotalMemory();

    public static void restore() {
        int idx = 0 + 1;
        put(0, ProcessList.FIRST_VERY_PREVIOUS_APP_ADJ, -1);
        int idx2 = idx + 1;
        put(idx, ProcessList.SECOND_VERY_PREVIOUS_APP_ADJ, -1);
        int i = 0;
        while (i < 38) {
            int expectedAdj = (i * 2) + ProcessList.FIRST_NORMAL_PREVIOUS_APP_ADJ;
            if (expectedAdj > 778) {
                expectedAdj = ProcessList.LAST_NORMAL_PREVIOUS_APP_ADJ;
            }
            put(idx2, expectedAdj, -1);
            i++;
            idx2++;
        }
    }

    private static void clear() {
        OomManager.getInstance().clear(OomManager.OOM_TYPE_RECENT, true);
        OomManager.getInstance().clear(OomManager.OOM_TYPE_RECENT, false);
    }

    private static void put(int index, int adj, int state) {
        OomManager.getInstance().addPolicy(OomManager.OOM_TYPE_RECENT, -1, null, null, index, 429, adj, adj, state, -1, TIME_OUT, false);
        OomManager.getInstance().addPolicy(OomManager.OOM_TYPE_RECENT, -1, null, null, index, adj, 1002, adj, state, -1, TIME_OUT, true);
    }

    public static void apply(String policy, ArrayList<Integer> adjs, ArrayList<Integer> states) {
        if (VivoMediaMetricsHWContent.SubsystemCrashInfo.RESTORE.equals(policy)) {
            clear();
            restore();
        } else if ("replace".equals(policy)) {
            apply(adjs, states);
        }
    }

    public static void apply(ArrayList<Integer> adjs, ArrayList<Integer> states) {
        if (adjs == null || states == null || adjs.size() != states.size()) {
            return;
        }
        clear();
        for (int i = 0; i < adjs.size(); i++) {
            put(i, adjs.get(i).intValue(), states.get(i).intValue());
        }
        AppManager.getInstance().getRecentTask().setSize(adjs.size());
    }

    public static void updateExcludedList(ArrayList<String> lists) {
        synchronized (EXCLUDED_LIST) {
            EXCLUDED_LIST.clear();
            EXCLUDED_LIST.addAll(lists);
        }
    }

    public static boolean excluded(String process) {
        boolean zContains;
        if (process == null) {
            return false;
        }
        synchronized (EXCLUDED_LIST) {
            zContains = EXCLUDED_LIST.contains(process);
        }
        return zContains;
    }

    public static void restoreExcludedList() {
        synchronized (EXCLUDED_LIST) {
            EXCLUDED_LIST.clear();
        }
    }
}
