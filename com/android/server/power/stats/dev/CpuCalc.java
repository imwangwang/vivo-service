package com.android.server.power.stats.dev;

import android.os.Handler;
import com.android.internal.os.KernelCpuUidTimeReader;
import com.android.internal.os.PowerProfile;
import com.android.internal.os.ProcessCpuTracker;
import com.android.server.power.stats.CalcControl;
import com.android.server.power.stats.LogUtils;
import com.android.server.power.stats.PowerUtils;
import com.android.server.power.stats.VivoBatteryStats;
import com.android.server.power.stats.VivoPkgHelper;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/* loaded from: classes.dex */
public final class CpuCalc implements CalcControl.Calc {
    private static final double MAX_POWER = 1062900.0d;
    private static final CpuCalc sInstance = new CpuCalc();
    private static final KernelCpuUidTimeReader.KernelCpuUidFreqTimeReader sUidReader = new KernelCpuUidTimeReader.KernelCpuUidFreqTimeReader(true);
    private Handler mHandler;
    private boolean mInit = false;
    private double[] CPU_WEIGHT = null;
    private final long DELAY_TIME = 10000;
    private final ProcessCpuTracker mTracker = new ProcessCpuTracker(false);
    private final Map<Integer, VivoPkgHelper.UidState> mSharedUid = new HashMap();
    private final Runnable mCpuRunnable = new Runnable() { // from class: com.android.server.power.stats.dev.CpuCalc.1
        @Override // java.lang.Runnable
        public void run() {
            CpuCalc.this.updateSharedPower();
            CpuCalc.this.mHandler.postDelayed(CpuCalc.this.mCpuRunnable, 10000L);
        }
    };

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void calc(long curTime, long upTime, long period) {
        updateUidPower();
        resetCpuRunnable();
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void calc(VivoPkgHelper.PkgState forePkg, long curTime, long upTime, boolean change) {
        if (change) {
            updateUidPower();
        }
    }

    public void foreUpdateForShared(VivoPkgHelper.UidState uidState) {
        if (this.mInit) {
            updateUidPower();
            resetCpuRunnable();
        }
        this.mSharedUid.put(Integer.valueOf(uidState.uid), uidState);
    }

    private void updateUidPower() {
        try {
            sUidReader.readDelta(true, new KernelCpuUidTimeReader.Callback() { // from class: com.android.server.power.stats.dev.CpuCalc$$ExternalSyntheticLambda0
                public final void onUidCpuTime(int i, Object obj) {
                    this.f$0.lambda$updateUidPower$0(i, (long[]) obj);
                }
            });
        } catch (Exception e) {
            LogUtils.e(CalcControl.Calc.TAG, "CpuCalc updateUidPower error: " + e, System.currentTimeMillis(), "event");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateUidPower$0(int uid, long[] cpuFreqTimeMs) {
        VivoPkgHelper.UidState uidState;
        double power = calculatePower(cpuFreqTimeMs);
        if (power > 0.0d && (uidState = VivoPkgHelper.getInstance().getUidState(uid)) != null) {
            if (uidState.pkgList == null || uidState.pkgList.size() <= 1) {
                updatePowerForPkg(uidState.curPkg, power);
            } else if (uidState.multiPkg) {
                updateMultiPkg(uidState, power, cpuFreqTimeMs);
            }
        }
    }

    private void updateMultiPkg(VivoPkgHelper.UidState uidState, double power, long[] cpuFreqTimeMs) {
        if (uidState.pkgList == null) {
            return;
        }
        updateUsTime(uidState);
        long totalTime = 0;
        if (uidState.appId == 1000) {
            if (cpuFreqTimeMs != null) {
                for (long cpuFreqTimeM : cpuFreqTimeMs) {
                    if (cpuFreqTimeM > 0) {
                        totalTime += cpuFreqTimeM;
                    }
                }
            }
        } else {
            for (VivoPkgHelper.PkgState pkgState : uidState.pkgList.values()) {
                if (pkgState != null && pkgState.dev != null && pkgState.dev.sharedNetActive != null && pkgState.dev.sharedNetActive.totalCpuTime > 0) {
                    totalTime += pkgState.dev.sharedNetActive.totalCpuTime;
                }
            }
        }
        if (totalTime > 0) {
            for (VivoPkgHelper.PkgState pkgState2 : uidState.pkgList.values()) {
                if (pkgState2 != null && pkgState2.dev != null && pkgState2.dev.sharedNetActive != null && pkgState2.dev.sharedNetActive.totalCpuTime > 0) {
                    double curPower = (pkgState2.dev.sharedNetActive.totalCpuTime * power) / totalTime;
                    LogUtils.v(CalcControl.Calc.TAG, pkgState2.pkgName + ", uid = " + uidState.uid + ", totalTime = " + totalTime + ", pkgCpuTime = " + pkgState2.dev.sharedNetActive.totalCpuTime + ", power = " + power);
                    pkgState2.dev.sharedNetActive.totalCpuTime = 0L;
                    updatePowerForPkg(pkgState2, curPower);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSharedPower() {
        for (VivoPkgHelper.UidState uidState : this.mSharedUid.values()) {
            if (uidState != null && uidState.multiPkg) {
                updateUsTime(uidState);
            }
        }
    }

    private void updateUsTime(VivoPkgHelper.UidState uidState) {
        if (uidState.pkgList == null) {
            return;
        }
        for (VivoPkgHelper.PkgState pkgState : uidState.pkgList.values()) {
            if (pkgState != null && pkgState.pidList.size() > 0) {
                if (pkgState.dev == null) {
                    pkgState.dev = new PowerUtils.DevData();
                }
                if (pkgState.dev.sharedNetActive == null) {
                    pkgState.dev.sharedNetActive = new PowerUtils.SharedNetActive();
                }
                for (Map.Entry<Integer, VivoPkgHelper.ProcessState> ent : pkgState.pidList.entrySet()) {
                    VivoPkgHelper.ProcessState processState = ent.getValue();
                    long time = this.mTracker.getCpuTimeForPid(ent.getKey().intValue());
                    if (time > processState.lastCpuTime) {
                        pkgState.dev.sharedNetActive.totalCpuTime += time - processState.lastCpuTime;
                    }
                    processState.lastCpuTime = time;
                }
                if (pkgState.dev.sharedNetActive.totalCpuTime > 0) {
                    LogUtils.v(CalcControl.Calc.TAG, pkgState.pkgName + ", uid = " + pkgState.uid + " cpu time to " + pkgState.dev.sharedNetActive.totalCpuTime);
                }
            }
        }
    }

    private void updatePowerForPkg(VivoPkgHelper.PkgState pkgState, double power) {
        if (power > MAX_POWER) {
            LogUtils.e(CalcControl.Calc.TAG, "add cpu power too big, so pkgName = " + pkgState.pkgName + ", uid = " + pkgState.uid + ", power = " + power + " will to " + MAX_POWER, System.currentTimeMillis(), "data");
            power = MAX_POWER;
        }
        if (pkgState.power == null) {
            pkgState.power = new PowerUtils.DevPower();
        }
        pkgState.power.cpuPower += power;
        if (pkgState.mState.isFg) {
            pkgState.power.forePower += power;
        }
        LogUtils.v(CalcControl.Calc.TAG, "add CPU power pkgName = " + pkgState.pkgName + ", uid = " + pkgState.uid + ", power = " + power + ", is Fg = " + pkgState.mState.isFg + ", shared = " + pkgState.shared);
    }

    private double calculatePower(long[] cpuFreqTimeMs) {
        if (this.CPU_WEIGHT == null || cpuFreqTimeMs == null) {
            LogUtils.e(CalcControl.Calc.TAG, "CpuCalc CPU_WEIGHT or cpuFreqTimeMs is null", System.currentTimeMillis(), "data");
            return 0.0d;
        }
        int freqTimeMsLength = cpuFreqTimeMs.length;
        if (freqTimeMsLength > this.CPU_WEIGHT.length) {
            freqTimeMsLength = this.CPU_WEIGHT.length;
            LogUtils.e(CalcControl.Calc.TAG, "cpuFreqTimeMs.length > CPU_WEIGHT.length, cpuFreqTimeMs = " + (cpuFreqTimeMs == null ? "null" : cpuFreqTimeMs.length + " times = " + Arrays.toString(cpuFreqTimeMs)) + ",  CPU_WEIGHT.length = " + (this.CPU_WEIGHT != null ? Integer.valueOf(this.CPU_WEIGHT.length) : "null"), System.currentTimeMillis(), "data");
        }
        double cpuPower = 0.0d;
        for (int i = 0; i < freqTimeMsLength; i++) {
            if (cpuFreqTimeMs[i] > 0) {
                cpuPower += cpuFreqTimeMs[i] * this.CPU_WEIGHT[i];
            }
        }
        return cpuPower / 1000.0d;
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void init(long curTime, long upTime, PowerProfile profile) {
        for (VivoPkgHelper.UidState uidState : VivoPkgHelper.getInstance().getAllUidState().values()) {
            if (uidState != null && uidState.multiPkg) {
                this.mSharedUid.put(Integer.valueOf(uidState.uid), uidState);
            }
        }
        initCpuWeight(profile);
        this.mInit = true;
        LogUtils.w(CalcControl.Calc.TAG, "CpuCalc init, CPU_WEIGHT = " + Arrays.toString(this.CPU_WEIGHT));
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void dump(PrintWriter pw) {
        pw.println("CPU: CPU_WEIGHT = " + Arrays.toString(this.CPU_WEIGHT));
    }

    private void newCpuWeight(long[] readFreq, PowerProfile profile) {
        if (readFreq != null && readFreq.length > 0) {
            this.CPU_WEIGHT = new double[readFreq.length];
            Arrays.fill(this.CPU_WEIGHT, 0.0d);
            LogUtils.w(CalcControl.Calc.TAG, "newCpuWeight freqs = " + Arrays.toString(readFreq));
            return;
        }
        int numClusters = profile.getNumCpuClusters();
        int len = 0;
        for (int cluster = 0; cluster < numClusters; cluster++) {
            len += profile.getNumSpeedStepsInCpuCluster(cluster);
        }
        this.CPU_WEIGHT = new double[len];
        Arrays.fill(this.CPU_WEIGHT, 0.0d);
    }

    private void initCpuWeight(PowerProfile profile) {
        try {
            long[] readFreq = sUidReader.readFreqs(VivoBatteryStats.getInstance().getProfile());
            newCpuWeight(readFreq, profile);
            int numClusters = profile.getNumCpuClusters();
            if (readFreq != null && readFreq.length > 0) {
                int clusters = 0;
                int speedsForCluster = profile.getNumSpeedStepsInCpuCluster(0);
                int i = 0;
                int step = 0;
                while (i < readFreq.length) {
                    if (i > 0 && readFreq[i - 1] > readFreq[i]) {
                        step = 0;
                        clusters++;
                        if (clusters < numClusters) {
                            speedsForCluster = profile.getNumSpeedStepsInCpuCluster(clusters);
                        }
                    }
                    if (clusters < numClusters && step < speedsForCluster) {
                        this.CPU_WEIGHT[i] = profile.getAveragePowerForCpuCore(clusters, step);
                    } else if (step == 0) {
                        this.CPU_WEIGHT[i] = (clusters + 1) * 8;
                    } else if (clusters == 0) {
                        this.CPU_WEIGHT[i] = this.CPU_WEIGHT[i - 1] + 5.0d;
                    } else if (clusters == 1) {
                        this.CPU_WEIGHT[i] = this.CPU_WEIGHT[i - 1] + 10.0d;
                    } else if (clusters == 2) {
                        this.CPU_WEIGHT[i] = this.CPU_WEIGHT[i - 1] + 15.0d;
                    } else {
                        this.CPU_WEIGHT[i] = this.CPU_WEIGHT[i - 1] + 20.0d;
                    }
                    i++;
                    step++;
                }
                return;
            }
            int i2 = 0;
            for (int cluster = 0; cluster < numClusters; cluster++) {
                int speedsForCluster2 = profile.getNumSpeedStepsInCpuCluster(cluster);
                int speed = 0;
                while (speed < speedsForCluster2) {
                    int i3 = i2 + 1;
                    this.CPU_WEIGHT[i2] = profile.getAveragePowerForCpuCore(cluster, speed);
                    speed++;
                    i2 = i3;
                }
            }
        } catch (Exception e) {
            LogUtils.e(CalcControl.Calc.TAG, "CpuCalc init error: " + e, System.currentTimeMillis(), "init");
        }
    }

    public void startMonitor(Handler handler) {
        if (handler == null) {
            return;
        }
        this.mHandler = handler;
        this.mHandler.postDelayed(this.mCpuRunnable, 10000L);
    }

    private void resetCpuRunnable() {
        if (this.mHandler != null) {
            this.mHandler.removeCallbacks(this.mCpuRunnable);
            this.mHandler.postDelayed(this.mCpuRunnable, 10000L);
        }
    }

    public static CpuCalc getInstance() {
        return sInstance;
    }
}
