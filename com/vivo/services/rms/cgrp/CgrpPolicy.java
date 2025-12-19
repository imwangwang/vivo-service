package com.vivo.services.rms.cgrp;

/* loaded from: classes.dex */
public class CgrpPolicy {
    public static final int BACKGROUND = 2;
    public static final int FOREGROUND = 6;
    public static final int H_BACKGROUND = 4;
    public static final int L_BACKGROUND = 1;
    public static final int L_FOREGROUND = 5;
    public static final int RESTRICTED = 8;
    public static final int SYSTEM_BACKGROUND = 3;
    public static final int TOP_APP = 7;

    public static String group2String(int originGroup) {
        switch (originGroup) {
            case 0:
                return "B";
            case 1:
                return "R";
            case 2:
                return "F";
            case 3:
            case 4:
                return "T";
            default:
                String schedString = String.valueOf(originGroup);
                return schedString;
        }
    }

    public static String policy2String(int cgrpGroup) {
        switch (cgrpGroup) {
            case 1:
                return "LB";
            case 2:
                return "B";
            case 3:
                return "SB";
            case 4:
                return "HB";
            case 5:
                return "LF";
            case 6:
                return "F";
            case 7:
                return "T";
            case 8:
                return "R";
            default:
                return String.valueOf(cgrpGroup);
        }
    }

    public static boolean isSame(int policy, int group) {
        switch (group) {
            case 0:
                if (policy != 2) {
                    break;
                }
                break;
            case 1:
                if (policy != 8) {
                    break;
                }
                break;
            case 2:
            default:
                if (policy != 6) {
                    break;
                }
                break;
            case 3:
            case 4:
                if (policy != 7) {
                    break;
                }
                break;
        }
        return false;
    }

    public static int group2Policy(int group) {
        switch (group) {
            case 0:
                return 2;
            case 1:
                return 8;
            case 2:
            default:
                return 6;
            case 3:
            case 4:
                return 7;
        }
    }
}
