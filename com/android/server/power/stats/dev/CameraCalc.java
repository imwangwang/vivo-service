package com.android.server.power.stats.dev;

import android.os.SystemClock;
import com.android.internal.os.PowerProfile;
import com.android.server.power.stats.CalcControl;
import com.android.server.power.stats.LogUtils;
import com.android.server.power.stats.PowerUtils;
import com.android.server.power.stats.VivoPkgHelper;
import java.io.PrintWriter;

/* loaded from: classes.dex */
public final class CameraCalc implements CalcControl.Calc {
    private static final double MAX_POWER = 360000.0d;
    private static final CameraCalc sInstance = new CameraCalc();
    private String mLastPkg = null;
    private double CAMERA_WEIGHT = 200.0d;
    private VivoPkgHelper.PkgState mLastStartPkg = null;
    private VivoPkgHelper.UidState mLastUidState = null;

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void calc(VivoPkgHelper.PkgState pkgState, long curTime, long upTime, long period) {
        if (pkgState.dev != null && pkgState.dev.cameraWatch != null) {
            double power = pkgState.dev.cameraWatch.readDeltaPower(curTime, this.CAMERA_WEIGHT);
            if (power > 0.0d) {
                if (power > MAX_POWER) {
                    LogUtils.e(CalcControl.Calc.TAG, "add camera power too big, so pkgName = " + pkgState.pkgName + ", uid = " + pkgState.uid + ", power = " + power + " will to " + MAX_POWER, System.currentTimeMillis(), "data");
                    power = MAX_POWER;
                }
                if (pkgState.power == null) {
                    pkgState.power = new PowerUtils.DevPower();
                }
                pkgState.power.cameraPower += power;
                if (pkgState.mState.isFg) {
                    pkgState.power.forePower += power;
                }
                LogUtils.d(CalcControl.Calc.TAG, "add camera power pkgName = " + pkgState.pkgName + ", uid = " + pkgState.uid + ", power = " + power + ", is Fg = " + pkgState.mState.isFg);
            }
        }
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void calc(VivoPkgHelper.PkgState forePkg, long curTime, long upTime, boolean change) {
        calc(forePkg, curTime, upTime, 0L);
    }

    public void noteCameraStart(String pkgName) {
        VivoPkgHelper.PkgState pkgState;
        this.mLastPkg = pkgName;
        if (this.mLastPkg == null || this.mLastUidState == null || !this.mLastUidState.multiPkg || this.mLastUidState.pkgList == null || (pkgState = this.mLastUidState.pkgList.get(this.mLastPkg)) == null) {
            return;
        }
        startCamera(pkgState);
    }

    public void noteCameraStart(int uid) {
        VivoPkgHelper.PkgState pkgState;
        this.mLastUidState = VivoPkgHelper.getInstance().getUidState(uid);
        if (this.mLastUidState != null) {
            if (this.mLastUidState.multiPkg && this.mLastUidState.pkgList != null) {
                if (this.mLastPkg == null || (pkgState = this.mLastUidState.pkgList.get(this.mLastPkg)) == null) {
                    return;
                }
                startCamera(pkgState);
                return;
            }
            startCamera(this.mLastUidState.curPkg);
        }
    }

    public void noteCameraStop(String pkgName) {
        VivoPkgHelper.PkgState pkgState;
        if (this.mLastPkg != null && this.mLastUidState != null && this.mLastUidState.multiPkg && this.mLastUidState.pkgList != null && (pkgState = this.mLastUidState.pkgList.get(pkgName)) != null && pkgState.dev != null && pkgState.dev.cameraWatch != null) {
            if (pkgState == this.mLastStartPkg) {
                this.mLastStartPkg = null;
            }
            pkgState.dev.cameraWatch.stop(SystemClock.elapsedRealtime());
            LogUtils.i(CalcControl.Calc.TAG, "pkg noteCameraStop uid = " + pkgState.uid + ", pkgName = " + pkgName);
        }
        this.mLastPkg = null;
    }

    public void noteCameraStop(int uid) {
        this.mLastUidState = VivoPkgHelper.getInstance().getUidState(uid);
        if (this.mLastUidState != null) {
            VivoPkgHelper.PkgState pkgState = null;
            if (this.mLastUidState.multiPkg && this.mLastUidState.pkgList != null) {
                if (this.mLastPkg != null) {
                    VivoPkgHelper.PkgState pkgState2 = this.mLastUidState.pkgList.get(this.mLastPkg);
                    pkgState = pkgState2;
                    this.mLastPkg = null;
                }
            } else {
                pkgState = this.mLastUidState.curPkg;
            }
            if (pkgState != null && pkgState.dev != null && pkgState.dev.cameraWatch != null) {
                if (pkgState == this.mLastStartPkg) {
                    this.mLastStartPkg = null;
                }
                pkgState.dev.cameraWatch.stop(SystemClock.elapsedRealtime());
                LogUtils.i(CalcControl.Calc.TAG, "uid noteCameraStop uid = " + pkgState.uid + ", pkgName = " + pkgState.pkgName);
            }
        }
    }

    private void startCamera(VivoPkgHelper.PkgState pkgState) {
        long curTime = SystemClock.elapsedRealtime();
        if (this.mLastStartPkg != null && this.mLastStartPkg.dev.cameraWatch.isRun()) {
            this.mLastStartPkg.dev.cameraWatch.stop(curTime);
            LogUtils.i(CalcControl.Calc.TAG, "uid noteCameraStop uid = " + this.mLastStartPkg.uid + ", pkgName = " + this.mLastStartPkg.pkgName);
            this.mLastStartPkg = null;
        }
        if (pkgState.dev == null) {
            pkgState.dev = new PowerUtils.DevData();
        }
        if (pkgState.dev.cameraWatch == null) {
            pkgState.dev.cameraWatch = new PowerUtils.StopWatchPower();
        }
        pkgState.dev.cameraWatch.start(curTime);
        this.mLastStartPkg = pkgState;
        LogUtils.i(CalcControl.Calc.TAG, "noteCameraStart uid = " + pkgState.uid + ", pkgName = " + pkgState.pkgName);
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void init(long curTime, long upTime, PowerProfile profile) {
        this.CAMERA_WEIGHT = profile.getAveragePowerOrDefault("camera.avg", 200.0d);
        LogUtils.w(CalcControl.Calc.TAG, "CameraCalc init curTime = " + curTime);
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void dump(PrintWriter pw) {
        pw.println("CAMERA: CAMERA_WEIGHT = " + this.CAMERA_WEIGHT);
    }

    public static CameraCalc getInstance() {
        return sInstance;
    }
}
