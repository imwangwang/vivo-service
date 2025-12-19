package com.android.server.power.stats.dev;

import android.os.SystemProperties;
import com.android.internal.os.PowerProfile;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.power.stats.CalcControl;
import com.android.server.power.stats.LogUtils;
import com.android.server.power.stats.PowerUtils;
import com.android.server.power.stats.StoreUtils;
import com.android.server.wm.VivoWmsFoldUiUtil;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.Map;

/* loaded from: classes.dex */
public final class SpecialCalc {
    public static final String POWER_MEMC_HARD = "hardware.memc";
    public static final String POWER_MEMC_LARGE = "memc.large";
    public static final String POWER_MEMC_MEDIUM = "memc.medium";
    public static final String POWER_MEMC_SUPER = "memc.super";
    public static final String POWER_SDR_HDR = "hardware.sdr2hdr";
    public static final String POWER_SUPER_RESOLUTION = "superresolution";
    private static final SpecialCalc sInstance = new SpecialCalc();
    private final String TAG = CalcControl.Calc.TAG;
    private double SUPER_RESOLUTION_WEIGHT = 150.0d;
    private final double[] MEMC_WEIGHT = {37.0d, 75.0d, 214.0d};
    private double MEMC_HARD_WEIGHT = 100.0d;
    private double SDR_HDR_WEIGHT = 60.0d;
    private long mLastSrTime = 0;
    private final long[] mLastMemcTime = {0, 0, 0};
    private long mLastHardwareMemcTime = 0;
    private long mLastSdrHdrTime = 0;

    public void init(PowerProfile profile) throws NumberFormatException {
        this.SUPER_RESOLUTION_WEIGHT = profile.getAveragePowerOrDefault(POWER_SUPER_RESOLUTION, 150.0d);
        this.MEMC_WEIGHT[0] = profile.getAveragePowerOrDefault(POWER_MEMC_MEDIUM, 37.0d);
        this.MEMC_WEIGHT[1] = profile.getAveragePowerOrDefault(POWER_MEMC_LARGE, 75.0d);
        this.MEMC_WEIGHT[2] = profile.getAveragePowerOrDefault(POWER_MEMC_SUPER, 214.0d);
        this.MEMC_HARD_WEIGHT = profile.getAveragePowerOrDefault(POWER_MEMC_HARD, 100.0d);
        this.SDR_HDR_WEIGHT = profile.getAveragePowerOrDefault(POWER_SDR_HDR, 60.0d);
        LogUtils.i(CalcControl.Calc.TAG, "init SUPER_RESOLUTION_WEIGHT = " + this.SUPER_RESOLUTION_WEIGHT + ", MEMC_WEIGHT = " + Arrays.toString(this.MEMC_WEIGHT) + ", MEMC_HARD_WEIGHT = " + this.MEMC_HARD_WEIGHT + ", SDR_HDR_WEIGHT = " + this.SDR_HDR_WEIGHT);
        getSrTime();
        getMemcTime();
        getHardwareMemcTime();
        getSdrHdrTime();
    }

    public void calcSpecialWritePkg(Map<String, StoreUtils.WritePkg> pkgMap) throws NumberFormatException {
        long srTime = getSrTime();
        if (srTime > 0) {
            long srTime2 = Math.min(srTime, 900000L);
            double srPower = (srTime2 * this.SUPER_RESOLUTION_WEIGHT) / 1000.0d;
            calcSpecialWritePkgInner(pkgMap, srTime2, srPower, "ULTRA_HD", 13);
        }
        long[] memcTime = getMemcTime();
        long memcTimeSum = memcTime[0] + memcTime[1] + memcTime[2];
        if (memcTimeSum > 0) {
            long memcTimeSum2 = Math.min(memcTimeSum, 900000L);
            double memcPower = (((memcTime[0] * this.MEMC_WEIGHT[0]) + (memcTime[1] * this.MEMC_WEIGHT[1])) + (memcTime[2] * this.MEMC_WEIGHT[2])) / 1000.0d;
            calcSpecialWritePkgInner(pkgMap, memcTimeSum2, memcPower, "Dynamic_Compensation", 14);
        }
        long hardwareMemcTime = getHardwareMemcTime();
        if (hardwareMemcTime > 0) {
            long hardwareMemcTime2 = Math.min(hardwareMemcTime, 900000L);
            double hardwareMemcPower = (hardwareMemcTime2 * this.MEMC_HARD_WEIGHT) / 1000.0d;
            calcSpecialWritePkgInner(pkgMap, hardwareMemcTime2, hardwareMemcPower, "VIDEO_FRAME_HARDWARE", 15);
        }
        long sdrHdrTime = getSdrHdrTime();
        if (sdrHdrTime > 0) {
            long sdrHdrTime2 = Math.min(sdrHdrTime, 900000L);
            double sdrHdrPower = (sdrHdrTime2 * this.SDR_HDR_WEIGHT) / 1000.0d;
            calcSpecialWritePkgInner(pkgMap, sdrHdrTime2, sdrHdrPower, "ENHANCED_DISPLAY", 16);
        }
    }

    private void calcSpecialWritePkgInner(Map<String, StoreUtils.WritePkg> pkgMap, long usageTime, double power, String name, int drainType) {
        PowerUtils.DevPower devPower = new PowerUtils.DevPower();
        devPower.power = power;
        StoreUtils.WritePkg write = new StoreUtils.WritePkg(-1000, name, devPower, drainType);
        write.usageTime = usageTime;
        pkgMap.put(name + "-1000", write);
    }

    private long getSrTime() throws NumberFormatException {
        String srTimeStr;
        long diffTime = 0;
        try {
            srTimeStr = SystemProperties.get("persist.sys.superresolution.accu_time", (String) null);
        } catch (Exception e) {
            LogUtils.e(CalcControl.Calc.TAG, "getSrTime exception!");
        }
        if (srTimeStr != null) {
            LogUtils.d(CalcControl.Calc.TAG, "srTimeStr = " + srTimeStr);
            long srTime = Long.parseLong(srTimeStr);
            diffTime = srTime - this.mLastSrTime;
            if (diffTime > 0) {
                LogUtils.d(CalcControl.Calc.TAG, "srTime = " + srTime + ", mLastSrTime = " + this.mLastSrTime);
                this.mLastSrTime = srTime;
            }
            return 1000 * diffTime;
        }
        return 0L;
    }

    private long[] getMemcTime() throws NumberFormatException {
        String memcTimeStr;
        long[] diffTime = {0, 0, 0};
        try {
            memcTimeStr = SystemProperties.get("persist.sys.memc.accu_time", (String) null);
        } catch (Exception e) {
            LogUtils.e(CalcControl.Calc.TAG, "getMemcTime exception");
        }
        if (memcTimeStr == null) {
            LogUtils.w(CalcControl.Calc.TAG, "getMemcTime persist.sys.memc.accu_time is null");
            return diffTime;
        }
        LogUtils.d(CalcControl.Calc.TAG, "memcTimeStr = " + memcTimeStr);
        String[] memcTimeStrArr = memcTimeStr.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        if (memcTimeStrArr.length >= 3) {
            long memcMediumTime = Long.parseLong(memcTimeStrArr[0]);
            long memcLargeTime = Long.parseLong(memcTimeStrArr[1]);
            long memcSuperTime = Long.parseLong(memcTimeStrArr[2]);
            diffTime[0] = memcMediumTime - this.mLastMemcTime[0];
            diffTime[1] = memcLargeTime - this.mLastMemcTime[1];
            diffTime[2] = memcSuperTime - this.mLastMemcTime[2];
            if (diffTime[0] >= 0 && diffTime[1] >= 0 && diffTime[2] >= 0) {
                LogUtils.d(CalcControl.Calc.TAG, "memcDiffTime = " + Arrays.toString(diffTime));
                this.mLastMemcTime[0] = memcMediumTime;
                this.mLastMemcTime[1] = memcLargeTime;
                this.mLastMemcTime[2] = memcSuperTime;
            }
        }
        return diffTime;
    }

    private long getHardwareMemcTime() throws NumberFormatException {
        String hardwareMemcTimeStr;
        long diffTime = 0;
        try {
            hardwareMemcTimeStr = SystemProperties.get(LcmProperty.MEMC_ACCU_TIME, (String) null);
        } catch (Exception e) {
            LogUtils.w(CalcControl.Calc.TAG, "getHardwareMemcTime exception");
        }
        if (hardwareMemcTimeStr == null) {
            LogUtils.w(CalcControl.Calc.TAG, "getHardwareMemcTime persist.sys.hardware.memc.accu_time is null!");
            return 0L;
        }
        LogUtils.d(CalcControl.Calc.TAG, "hardwareMemcTimeStr = " + hardwareMemcTimeStr);
        long hardwareMemcTime = Long.parseLong(hardwareMemcTimeStr);
        diffTime = hardwareMemcTime - this.mLastHardwareMemcTime;
        if (diffTime > 0) {
            LogUtils.d(CalcControl.Calc.TAG, "hardwareMemcTime = " + hardwareMemcTime + ", mLastHardwareMemcTime = " + this.mLastHardwareMemcTime);
            this.mLastHardwareMemcTime = hardwareMemcTime;
        }
        return diffTime;
    }

    private long getSdrHdrTime() throws NumberFormatException {
        String sdrHdrTimeStr;
        long diffTime = 0;
        try {
            sdrHdrTimeStr = SystemProperties.get(LcmProperty.SDR2HDR_ACCU_TIME, (String) null);
        } catch (Exception e) {
            LogUtils.w(CalcControl.Calc.TAG, "geteSdrHdrTime exception");
        }
        if (sdrHdrTimeStr == null) {
            LogUtils.w(CalcControl.Calc.TAG, "geteSdrHdrTime persist.sys.video.sdr2hdr.accu_time is null");
            return 0L;
        }
        long sdrHdrTime = Long.parseLong(sdrHdrTimeStr);
        diffTime = sdrHdrTime - this.mLastSdrHdrTime;
        if (diffTime > 0) {
            LogUtils.d(CalcControl.Calc.TAG, "sdrHdrTime = " + sdrHdrTime + ", mLastSdrHdrTime = " + this.mLastSdrHdrTime);
            this.mLastSdrHdrTime = sdrHdrTime;
        }
        return diffTime;
    }

    public void dump(PrintWriter pw) {
        pw.println("SPEICAL: SUPER_RESOLUTION_WEIGHT = " + this.SUPER_RESOLUTION_WEIGHT + ", MEMC_WEIGHT = " + Arrays.toString(this.MEMC_WEIGHT) + ", MEMC_HARD_WEIGHT = " + this.MEMC_HARD_WEIGHT + ", SDR_HDR_WEIGHT = " + this.SDR_HDR_WEIGHT);
        pw.println("SPEICAL: SdrHdrTime = " + SystemProperties.get(LcmProperty.SDR2HDR_ACCU_TIME, "null"));
        pw.println("SPEICAL: HardwareMemcTime = " + SystemProperties.get(LcmProperty.MEMC_ACCU_TIME, "null"));
        pw.println("SPEICAL: MemcTime = " + SystemProperties.get("persist.sys.memc.accu_time", "null"));
        pw.println("SPEICAL: SrTime = " + SystemProperties.get("persist.sys.superresolution.accu_time", "null"));
    }

    public static SpecialCalc getInstance() {
        return sInstance;
    }
}
