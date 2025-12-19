package com.android.server.power.stats.dev;

import com.android.internal.os.PowerProfile;
import com.android.server.power.stats.CalcControl;
import com.android.server.power.stats.LogUtils;
import com.android.server.power.stats.PowerUtils;
import com.android.server.power.stats.VivoPkgHelper;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.Map;

/* loaded from: classes.dex */
public final class GpuCalc implements CalcControl.Calc {
    private static final double MAX_POWER = 1541700.0d;
    private static final GpuCalc sInstance = new GpuCalc();
    private double[] WEIGHT = new double[0];
    private long[] mLastGpuTime = new long[0];

    private long[] getCurGpuTime() {
        return null;
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void calc(long curTime, long upTime, long period) {
        updateGpuPower();
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void calc(VivoPkgHelper.PkgState forePkg, long curTime, long upTime, boolean change) {
        if (change) {
            updateGpuPower();
        }
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void init(long curTime, long upTime, PowerProfile profile) {
        int len = (int) profile.getAveragePowerOrDefault("gpu.len", 0.0d);
        if (len > 0) {
            this.WEIGHT = new double[len];
            for (int i = 0; i < len; i++) {
                this.WEIGHT[i] = profile.getAveragePowerOrDefault("gpu.freq" + i, 10.0d);
            }
        }
        double power = readDeltaPower();
        LogUtils.w(CalcControl.Calc.TAG, "GpuCalc init curTime = " + curTime + ", power = " + power + ", WEIGHT = " + Arrays.toString(this.WEIGHT));
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void dump(PrintWriter pw) {
        pw.println("GPU: GPU_WEIGHT = " + Arrays.toString(this.WEIGHT));
    }

    private void updateGpuPower() {
        double power = readDeltaPower();
        Map<String, VivoPkgHelper.PkgState> foreList = VivoPkgHelper.getInstance().getForePkgList();
        if (power > 0.0d && foreList.size() > 0 && VivoPkgHelper.StateTime.mForegroundCnt > 0) {
            if (power > MAX_POWER) {
                LogUtils.e(CalcControl.Calc.TAG, "add gpu power too big, so power = " + power + " will to " + MAX_POWER, System.currentTimeMillis(), "data");
                power = MAX_POWER;
            }
            double power2 = power / VivoPkgHelper.StateTime.mForegroundCnt;
            for (VivoPkgHelper.PkgState pkg : foreList.values()) {
                if (pkg != null && pkg.mState.isFg) {
                    if (pkg.power == null) {
                        pkg.power = new PowerUtils.DevPower();
                    }
                    pkg.power.gpuPower += power2;
                    pkg.power.forePower += power2;
                    LogUtils.d(CalcControl.Calc.TAG, "add GPU power pkgName = " + pkg.pkgName + ", uid = " + pkg.uid + ", power = " + power2 + ", is Fg = " + pkg.mState.isFg + ", fore size = " + foreList.size());
                }
            }
        }
    }

    private double readDeltaPower() {
        long[] curs = getCurGpuTime();
        if (curs != null && this.WEIGHT != null) {
            if (curs.length >= this.mLastGpuTime.length && this.WEIGHT.length >= curs.length) {
                int start = 0;
                double power = 0.0d;
                if (this.mLastGpuTime.length > 0) {
                    start = this.mLastGpuTime.length;
                    for (int i = 0; i < start; i++) {
                        if (curs[i] > this.mLastGpuTime[i]) {
                            power += (curs[i] - this.mLastGpuTime[i]) * this.WEIGHT[i];
                        }
                    }
                }
                for (int i2 = start; i2 < curs.length; i2++) {
                    power += curs[i2] * this.WEIGHT[i2];
                }
                return power / 1000.0d;
            }
            this.mLastGpuTime = curs;
            return 0.0d;
        }
        return 0.0d;
    }

    public static GpuCalc getInstance() {
        return sInstance;
    }
}
