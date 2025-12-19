package com.vivo.services.rms.appmng;

import android.util.SparseArray;

/* loaded from: classes.dex */
public class WorkingState {
    public static final int AUDIO = 2;
    public static final String AUDIO_NAME = "audio";
    public static final int DOWNLOAD = 4;
    public static final String DOWNLOAD_NAME = "download";
    public static final int NAVIGATION = 16;
    public static final String NAVIGATION_NAME = "navigation";
    public static final int NONE = 0;
    public static final String NONE_NAME = "none";
    public static final int RECORD = 1;
    public static final String RECORD_NAME = "record";
    public static final SparseArray<String> STATES_NAMES = new SparseArray<>();

    static {
        STATES_NAMES.put(1, "record");
        STATES_NAMES.put(2, "audio");
        STATES_NAMES.put(4, "download");
        STATES_NAMES.put(16, "navigation");
    }

    public static void notifyWorkingState(String pkgName, int uid, int mask, boolean state) {
        if (isCareMask(mask)) {
            AppManager.getInstance().updateWorkingState(pkgName, uid, mask, state);
        }
    }

    private static boolean isCareMask(int mask) {
        return (mask & 3) == 0;
    }

    public static void resetWorkingState() {
        AppManager.getInstance().resetWorkingState();
    }

    public static String getName(int state) {
        if (state == 0) {
            return "";
        }
        StringBuilder builder = new StringBuilder(24);
        for (int i = 0; i < STATES_NAMES.size(); i++) {
            if ((STATES_NAMES.keyAt(i) & state) != 0) {
                builder.append(STATES_NAMES.valueAt(i));
                builder.append(" ");
            }
        }
        int i2 = builder.length();
        return builder.substring(0, i2 - 1);
    }
}
