package com.vivo.services.rms.display.color;

import com.vivo.common.utils.VLog;
import java.lang.reflect.Method;

/* loaded from: classes.dex */
public class BrightnessUtils {
    private static final String TAG = "BrightnessUtils";
    private static Method sMethodBr255ToNit = null;
    public static int[] bri2nitArray = new int[300];
    private static final int NIT_TO_BRI_LEN = 560;
    public static int[] nit2BriArray = new int[NIT_TO_BRI_LEN];

    static {
        initMethodForBr255ToNit();
        initBr255ToNitArray();
    }

    public static void initBr255ToNitArray() {
        if (sMethodBr255ToNit != null) {
            for (int i = 0; i <= 255; i++) {
                int curNit = Math.max(br255ToNit(i), 0);
                bri2nitArray[i] = curNit;
                initToBriArray(i, curNit);
            }
        }
    }

    private static void initToBriArray(int curBri, int curNit) {
        if (nit2BriArray == null) {
            VLog.e(TAG, "initToBriArray, nit2BriArray is null!");
            return;
        }
        if (nit2BriArray.length <= curNit) {
            VLog.e(TAG, "initToBriArray, err ! nit2BriArray_len=" + nit2BriArray.length + ",curNit=" + curNit);
            return;
        }
        nit2BriArray[curNit] = curBri;
        int lastNit = curBri > 0 ? bri2nitArray[curBri - 1] : 0;
        if (curBri > 0 && lastNit < curNit) {
            for (int j = lastNit + 1; j < curNit; j++) {
                nit2BriArray[j] = curBri - 1;
            }
        }
    }

    public static int getBriToNit(int br255) {
        if (br255 < 0 || br255 > 255) {
            return 0;
        }
        return bri2nitArray[br255];
    }

    public static void initMethodForBr255ToNit() throws ClassNotFoundException {
        try {
            if (sMethodBr255ToNit == null) {
                Class cls = Class.forName("com.vivo.sensor.implement.SensorConfig");
                sMethodBr255ToNit = cls.getDeclaredMethod("br255ToNit", Integer.TYPE);
            }
        } catch (Exception ex) {
            VLog.e(TAG, "getMethodForBr255ToNit, " + ex.getMessage());
        }
    }

    public static int br255ToNit(int br255) {
        try {
            if (sMethodBr255ToNit == null) {
                return 0;
            }
            double nitInDouble = ((Double) sMethodBr255ToNit.invoke(null, Integer.valueOf(br255))).doubleValue();
            int nit = (int) nitInDouble;
            return nit;
        } catch (Exception ex) {
            VLog.e(TAG, "br255ToNit, " + ex.getMessage());
            return 0;
        }
    }

    public static int getBriByNit(int nit) {
        if (nit2BriArray == null || nit2BriArray.length == 0) {
            if (nit2BriArray == null) {
                nit2BriArray = new int[NIT_TO_BRI_LEN];
            }
            initBr255ToNitArray();
        }
        if (nit < 0 || nit2BriArray.length <= 0 || nit >= nit2BriArray.length) {
            VLog.e(TAG, "getBriByNit, error ! nit= " + nit);
            return -1;
        }
        int bri = nit2BriArray[nit];
        VLog.v(TAG, "getBriByNit,ok ; bri= " + bri);
        return bri;
    }
}
