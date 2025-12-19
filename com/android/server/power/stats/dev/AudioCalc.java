package com.android.server.power.stats.dev;

import android.os.SystemClock;
import com.android.internal.os.PowerProfile;
import com.android.server.power.stats.CalcControl;
import com.android.server.power.stats.LogUtils;
import com.android.server.power.stats.PowerUtils;
import com.android.server.power.stats.VivoPkgHelper;
import java.io.PrintWriter;

/* loaded from: classes.dex */
public final class AudioCalc implements CalcControl.Calc {
    private static final double MAX_POWER = 18000.0d;
    private static final AudioCalc sInstance = new AudioCalc();
    private double AUDIO_WEIGHT = 15.0d;

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void calc(VivoPkgHelper.PkgState pkgState, long curTime, long upTime, long period) {
        if (pkgState.dev != null && pkgState.dev.audioWatch != null) {
            double power = pkgState.dev.audioWatch.readDeltaPower(curTime, this.AUDIO_WEIGHT);
            if (power > 0.0d) {
                if (power > MAX_POWER) {
                    LogUtils.e(CalcControl.Calc.TAG, "add audio power too big, so pkgName = " + pkgState.pkgName + ", uid = " + pkgState.uid + ", power = " + power + " will to " + MAX_POWER, System.currentTimeMillis(), "data");
                    power = MAX_POWER;
                    pkgState.dev.audioWatch.stop(curTime);
                    LogUtils.i(CalcControl.Calc.TAG, "force noteAudioStop uid = " + pkgState.uid + ", pkgName = " + pkgState.pkgName);
                }
                if (pkgState.power == null) {
                    pkgState.power = new PowerUtils.DevPower();
                }
                pkgState.power.audioPower += power;
                if (pkgState.mState.isFg) {
                    pkgState.power.forePower += power;
                }
                LogUtils.d(CalcControl.Calc.TAG, "add audio power pkgName = " + pkgState.pkgName + ", uid = " + pkgState.uid + ", power = " + power + ", is Fg = " + pkgState.mState.isFg);
            }
        }
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void calc(VivoPkgHelper.PkgState forePkg, long curTime, long upTime, boolean change) {
        calc(forePkg, curTime, upTime, 0L);
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void init(long curTime, long upTime, PowerProfile profile) {
        this.AUDIO_WEIGHT = profile.getAveragePowerOrDefault("audio", 10.0d);
        if (this.AUDIO_WEIGHT > 15.0d) {
            this.AUDIO_WEIGHT = 15.0d;
        }
        LogUtils.w(CalcControl.Calc.TAG, "AudioCalc init curTime = " + curTime + ", AUDIO_WEIGHT = " + this.AUDIO_WEIGHT);
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void dump(PrintWriter pw) {
        pw.println("AUDIO: AUDIO_WEIGHT = " + this.AUDIO_WEIGHT);
    }

    public void noteAudioStart(int uid, int pid) {
        if (uid < 10000) {
            return;
        }
        VivoPkgHelper.UidState uidState = VivoPkgHelper.getInstance().getUidState(uid);
        if (uidState == null) {
            LogUtils.e(CalcControl.Calc.TAG, "noteAudioStart no match uid = " + uid, System.currentTimeMillis(), "event");
            return;
        }
        if (uidState.multiPkg) {
            return;
        }
        if (uidState.curPkg.dev == null) {
            uidState.curPkg.dev = new PowerUtils.DevData();
        }
        if (uidState.curPkg.dev.audioWatch == null) {
            uidState.curPkg.dev.audioWatch = new PowerUtils.StopWatchPower();
        }
        uidState.curPkg.dev.audioWatch.start(SystemClock.elapsedRealtime());
        LogUtils.i(CalcControl.Calc.TAG, "noteAudioStart uid = " + uidState.curPkg.uid + ", pkgName = " + uidState.curPkg.pkgName);
    }

    public void noteAudioStop(int uid, int pid) {
        if (uid < 10000) {
            return;
        }
        VivoPkgHelper.UidState uidState = VivoPkgHelper.getInstance().getUidStateOrNull(uid);
        if (uidState == null) {
            LogUtils.e(CalcControl.Calc.TAG, "noteAudioStop no match uid = " + uid, System.currentTimeMillis(), "event");
        } else if (uidState.curPkg.dev != null && uidState.curPkg.dev.audioWatch != null) {
            uidState.curPkg.dev.audioWatch.stop(SystemClock.elapsedRealtime());
            LogUtils.i(CalcControl.Calc.TAG, "noteAudioStop uid = " + uidState.curPkg.uid + ", pkgName = " + uidState.curPkg.pkgName);
        }
    }

    public static AudioCalc getInstance() {
        return sInstance;
    }
}
