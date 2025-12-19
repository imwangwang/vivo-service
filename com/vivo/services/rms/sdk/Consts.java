package com.vivo.services.rms.sdk;

import android.util.SparseArray;

/* loaded from: classes.dex */
public class Consts {

    public static class ProcessEvent {
        public static final int ADD = 5;
        public static final int ADD_DEPPKG = 8;
        public static final int ADD_PKG = 9;
        public static final int NOTIFY_SPECIAL = 12;
        public static final int REMOVE = 6;
        public static final int RMS_PROCESS_EXCEPTION = 16;
        public static final int RMS_SCENE_CHANGE = 15;
        public static final int SET_ADJ = 0;
        public static final int SET_ADJTYPE = 3;
        public static final int SET_CONFIG = 10;
        public static final int SET_OOM = 4;
        public static final int SET_SCHEDGROUP = 2;
        public static final int SET_STATES = 1;
        public static final int START_ACTIVITY = 7;
        public static final int START_ACTIVITY_2 = 13;
        public static final int START_ACTIVITY_ON_VD = 11;
    }

    public static class ProcessException {
        public static final int ID_BLOCK_GC = 1;
    }

    public static class SystemEvent {
        public static final int SET_APP_LIST = 0;
        public static final int SET_BUNDLE = 1;
    }

    public static class ProcessStates {
        public static final String FGACTIVITIES_NAME = "fgActivity";
        public static final int FGACTIVITY = 1;
        public static final int FGFORCE = 2;
        public static final String FGFORCE_NAME = "fgForce";
        public static final int FGSERVICE = 4;
        public static final String FGSERVICES_NAME = "fgService";
        public static final int FOCUS = 1024;
        public static final String FOCUS_NAME = "focus";
        public static final int FREEFORM = 4096;
        public static final String FREEFORM_NAME = "freeform";
        public static final int HASACTIVITY = 64;
        public static final String HASACTIVITY_NAME = "hasActivity";
        public static final int HASNOTIFICATION = 256;
        public static final String HASNOTIFICATION_NAME = "hasNoti";
        public static final int HASSERVICE = 128;
        public static final String HASSERVICE_NAME = "hasService";
        public static final int HASSHOWNUI = 32;
        public static final String HASSHOWNUI_NAME = "hasShown";
        public static final int PAUSING = 512;
        public static final String PAUSING_NAME = "pausing";
        public static final int SPLIT_SCREEN = 8192;
        public static final String SPLIT_SCREEN_NAME = "splitscreen";
        public static final SparseArray<String> STATES_NAMES = new SparseArray<>();
        public static final int VIRTUAL_DISPLAY = 2048;
        public static final String VIRTUAL_DISPLAY_NAME = "virtual";
        public static final int VISIBLE = 8;
        public static final String VISIBLE_NAME = "visible";
        public static final int WORKING = 16;
        public static final String WORKING_NAME = "working";

        static {
            STATES_NAMES.put(1, FGACTIVITIES_NAME);
            STATES_NAMES.put(2, FGFORCE_NAME);
            STATES_NAMES.put(4, FGSERVICES_NAME);
            STATES_NAMES.put(8, VISIBLE_NAME);
            STATES_NAMES.put(16, WORKING_NAME);
            STATES_NAMES.put(32, HASSHOWNUI_NAME);
            STATES_NAMES.put(256, HASNOTIFICATION_NAME);
            STATES_NAMES.put(64, HASACTIVITY_NAME);
            STATES_NAMES.put(128, HASSERVICE_NAME);
            STATES_NAMES.put(512, PAUSING_NAME);
            STATES_NAMES.put(1024, FOCUS_NAME);
            STATES_NAMES.put(2048, VIRTUAL_DISPLAY_NAME);
            STATES_NAMES.put(4096, "freeform");
            STATES_NAMES.put(8192, SPLIT_SCREEN_NAME);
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
}
