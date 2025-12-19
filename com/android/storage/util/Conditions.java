package com.android.storage.util;

/* loaded from: classes.dex */
public final class Conditions {
    private Conditions() {
    }

    public static void checkArgInRange(String valueName, int value, int minIncl, int maxIncl) {
        if (minIncl > value || value > maxIncl) {
            throw new IllegalArgumentException(valueName + "=" + value + " must be between " + minIncl + " and " + maxIncl);
        }
    }

    public static void checkArgInRange(String valueName, int value, String minName, int minIncl, String maxName, int maxIncl) {
        if (minIncl > value || value > maxIncl) {
            throw new IllegalArgumentException(valueName + "=" + value + " must be between " + minName + "=" + minIncl + " and " + maxName + "=" + maxIncl);
        }
    }

    public static void checkStateInRange(String valueName, int value, String minName, int minIncl, String maxName, int maxIncl) {
        if (minIncl > value || value > maxIncl) {
            throw new IllegalStateException(valueName + "=" + value + " must be between " + minName + "=" + minIncl + " and " + maxName + "=" + maxIncl);
        }
    }
}
