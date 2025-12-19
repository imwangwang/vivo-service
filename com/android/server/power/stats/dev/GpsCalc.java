package com.android.server.power.stats.dev;

import android.os.SystemClock;
import com.android.internal.os.PowerProfile;
import com.android.server.power.stats.CalcControl;
import com.android.server.power.stats.LogUtils;
import com.android.server.power.stats.PowerUtils;
import com.android.server.power.stats.VivoPkgHelper;
import java.io.PrintWriter;

/* loaded from: classes.dex */
public final class GpsCalc implements CalcControl.Calc {
    private static final double MAX_POWER = 27000.0d;
    private static final GpsCalc sInstance = new GpsCalc();
    private long mTotalTime = 0;
    private double GPS_WEIGHT = 12.0d;
    private double mTotalPower = 0.0d;
    private final PowerUtils.CountWatchTime mWatch = new PowerUtils.CountWatchTime();

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void calc(long curTime, long upTime, long period) {
        this.mTotalTime = 0L;
        long total = this.mWatch.readDeltaTime(curTime);
        if (total <= 0) {
            return;
        }
        for (VivoPkgHelper.UidState uidState : VivoPkgHelper.getInstance().getAllUidState().values()) {
            if (uidState != null) {
                if (uidState.multiPkg && uidState.pkgList != null) {
                    for (VivoPkgHelper.PkgState pkgState : uidState.pkgList.values()) {
                        if (pkgState != null && pkgState.dev != null && pkgState.dev.gpsWatch != null) {
                            this.mTotalTime += pkgState.dev.gpsWatch.readDeltaTimeTmp(curTime);
                        }
                    }
                } else if (uidState.curPkg.dev != null && uidState.curPkg.dev.gpsWatch != null) {
                    this.mTotalTime += uidState.curPkg.dev.gpsWatch.readDeltaTimeTmp(curTime);
                }
            }
        }
        if (total > this.mTotalTime) {
            total = this.mTotalTime;
        }
        this.mTotalPower = (total * this.GPS_WEIGHT) / 1000.0d;
        if (this.mTotalPower > MAX_POWER) {
            LogUtils.e(CalcControl.Calc.TAG, "add gps power too big, so mTotalPower = " + this.mTotalPower + " will to " + MAX_POWER, System.currentTimeMillis(), "data");
            this.mTotalPower = MAX_POWER;
        }
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void calc(VivoPkgHelper.PkgState pkgState, long curTime, long upTime, long period) {
        if (this.mTotalTime > 0 && pkgState.dev != null && pkgState.dev.gpsWatch != null) {
            long time = pkgState.dev.gpsWatch.readDeltaTime(curTime);
            if (time > 0) {
                addPower(pkgState, time);
            }
        }
    }

    private void addPower(VivoPkgHelper.PkgState pkgState, long time) {
        double power = (time * this.mTotalPower) / this.mTotalTime;
        if (pkgState.power == null) {
            pkgState.power = new PowerUtils.DevPower();
        }
        pkgState.power.gpsPower += power;
        if (pkgState.mState.isFg) {
            pkgState.power.forePower += power;
        }
        LogUtils.d(CalcControl.Calc.TAG, "add gps power pkgName = " + pkgState.pkgName + ", uid = " + pkgState.uid + ", power = " + power + ", time = " + time + ", totalTime = " + this.mTotalTime + ", totalPower = " + this.mTotalPower + ", is Fg = " + pkgState.mState.isFg);
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void calc(VivoPkgHelper.PkgState forePkg, long curTime, long upTime, boolean change) {
        if (forePkg.dev != null && forePkg.dev.gpsWatch != null) {
            calc(curTime, upTime, 0L);
            if (this.mTotalTime > 0) {
                for (VivoPkgHelper.UidState uidState : VivoPkgHelper.getInstance().getAllUidState().values()) {
                    if (uidState != null) {
                        if (uidState.multiPkg && uidState.pkgList != null) {
                            for (VivoPkgHelper.PkgState pkgState : uidState.pkgList.values()) {
                                if (pkgState != null && pkgState.dev != null && pkgState.dev.gpsWatch != null) {
                                    long time = pkgState.dev.gpsWatch.readDeltaTime(curTime);
                                    if (time > 0) {
                                        addPower(pkgState, time);
                                    }
                                }
                            }
                        } else if (uidState.curPkg.dev != null && uidState.curPkg.dev.gpsWatch != null) {
                            long time2 = uidState.curPkg.dev.gpsWatch.readDeltaTime(curTime);
                            if (time2 > 0) {
                                addPower(uidState.curPkg, time2);
                            }
                        }
                    }
                }
            }
        }
    }

    public void noteGpsStart(int uid, String pkgName) {
        if (uid < 1000) {
            return;
        }
        VivoPkgHelper.PkgState pkgState = VivoPkgHelper.getInstance().getUidState(uid, pkgName).getPkgState(pkgName);
        if (pkgState != null) {
            if (pkgState.dev == null) {
                pkgState.dev = new PowerUtils.DevData();
            }
            if (pkgState.dev.gpsWatch == null) {
                pkgState.dev.gpsWatch = new PowerUtils.CountWatchTime();
            }
            long curTime = SystemClock.elapsedRealtime();
            this.mWatch.increase(curTime);
            pkgState.dev.gpsWatch.increase(curTime);
        }
        LogUtils.i(CalcControl.Calc.TAG, "noteGpsStart uid = " + uid + ", pkgName = " + pkgName);
    }

    public void noteGpsStop(int uid, String pkgName) {
        VivoPkgHelper.PkgState pkgState;
        if (uid < 1000) {
            return;
        }
        VivoPkgHelper.UidState uidState = VivoPkgHelper.getInstance().getUidStateOrNull(uid);
        if (uidState != null && (pkgState = uidState.getPkgState(pkgName)) != null && pkgState.dev != null && pkgState.dev.gpsWatch != null) {
            long curTime = SystemClock.elapsedRealtime();
            this.mWatch.reduce(curTime);
            pkgState.dev.gpsWatch.reduce(curTime);
        }
        LogUtils.i(CalcControl.Calc.TAG, "noteGpsStop uid = " + uid + ", pkgName = " + pkgName);
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void init(long curTime, long upTime, PowerProfile profile) {
        this.mWatch.init(curTime, 0);
        this.GPS_WEIGHT = profile.getAveragePowerOrDefault("gps.on", 8.0d);
        LogUtils.w(CalcControl.Calc.TAG, "GpsCalc init curTime = " + curTime + ", GPS_WEIGHT = " + this.GPS_WEIGHT);
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void dump(PrintWriter pw) {
        pw.println("GPS: GPS_WEIGHT = " + this.GPS_WEIGHT);
    }

    public static GpsCalc getInstance() {
        return sInstance;
    }
}
