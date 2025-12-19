package com.android.server.power.stats.dev;

import android.os.SystemClock;
import android.os.SystemProperties;
import com.android.internal.os.PowerProfile;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.power.stats.CalcControl;
import com.android.server.power.stats.LogUtils;
import com.android.server.power.stats.PowerUtils;
import com.android.server.power.stats.StoreUtils;
import com.android.server.power.stats.VivoPkgHelper;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/* loaded from: classes.dex */
public final class ScreenCalc implements CalcControl.Calc {
    private static final double MAX_POWER = 583200.0d;
    private static final ScreenCalc sInstance = new ScreenCalc();
    private double mScale = 1.0d;
    private final int STATE_ON = 0;
    private final int STATE_OFF = 1;
    private double DISPLAY0_ARG = 1.0d;
    private double DISPLAY1_ARG = 2.0d;
    private final int NUM_BRIGHTNESS_BINS = 5;
    private final List<ActiveTime> mActiveTimeList = new ArrayList();
    private final double[] WEIGHT = {107.0d, 127.0d, 143.0d, 159.0d, 179.0d};
    private final PowerUtils.MultiStopWatchTimer mScreenWatch = new PowerUtils.MultiStopWatchTimer(2);
    private final PowerUtils.MultiStopWatchPower mBrightnessWatch = new PowerUtils.MultiStopWatchPower(5);

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void calc(long curTime, long upTime, long period) {
        updateScreenPower(upTime);
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void calc(VivoPkgHelper.PkgState forePkg, long curTime, long upTime, boolean change) {
        updateScreenPower(upTime);
    }

    private void updateScreenPower(long upTime) {
        double power = this.mBrightnessWatch.readDeltaPower(upTime, this.WEIGHT) * this.mScale;
        Map<String, VivoPkgHelper.PkgState> foreList = VivoPkgHelper.getInstance().getForePkgList();
        if (power > 0.0d && foreList.size() > 0 && VivoPkgHelper.StateTime.mForegroundCnt > 0) {
            if (power > MAX_POWER) {
                LogUtils.e(CalcControl.Calc.TAG, "add screen power too big, so power = " + power + " will to " + MAX_POWER, System.currentTimeMillis(), "data");
                power = MAX_POWER;
            }
            double power2 = power / VivoPkgHelper.StateTime.mForegroundCnt;
            for (VivoPkgHelper.PkgState pkg : foreList.values()) {
                if (pkg != null && pkg.mState.isFg) {
                    if (pkg.power == null) {
                        pkg.power = new PowerUtils.DevPower();
                    }
                    pkg.power.screenPower += power2;
                    pkg.power.forePower += power2;
                    LogUtils.d(CalcControl.Calc.TAG, "add screen power pkgName = " + pkg.pkgName + ", uid = " + pkg.uid + ", power = " + power2 + ", is Fg = " + pkg.mState.isFg + ", fore size = " + foreList.size() + ", mScale = " + this.mScale);
                }
            }
        }
    }

    private double getScale(int state) {
        double scale = state == 0 ? this.DISPLAY0_ARG : this.DISPLAY1_ARG;
        if (state >= 100) {
            if (state == 100 || state == 101 || state == 103) {
                return this.DISPLAY0_ARG + this.DISPLAY1_ARG;
            }
            if (state == 102 || state == 104 || state == 105 || state == 106) {
                return this.DISPLAY0_ARG;
            }
            return scale;
        }
        return scale;
    }

    public void updateFoldState(int state) {
        double scale = getScale(state);
        if (this.mScale != scale) {
            updateScreenPower(SystemClock.uptimeMillis());
            this.mScale = scale;
        }
        LogUtils.w(CalcControl.Calc.TAG, "updateFoldState state = " + state + ", mScale = " + this.mScale);
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void init(long j, long j2, PowerProfile powerProfile) {
        if ("flip".equals(SystemProperties.get(LcmProperty.VIVO_DEVICE_TYPE, "phone"))) {
            this.DISPLAY0_ARG = 0.3d;
            this.DISPLAY1_ARG = 1.0d;
        }
        this.mScreenWatch.init(j2, !VivoPkgHelper.StateTime.mScreenOn ? 1 : 0);
        for (int i = 0; i < this.WEIGHT.length; i++) {
            double averagePowerOrDefault = powerProfile.getAveragePowerOrDefault("brightness.bin" + i, -1.0d);
            if (averagePowerOrDefault > 0.0d) {
                this.WEIGHT[i] = averagePowerOrDefault;
            }
        }
        this.DISPLAY0_ARG = powerProfile.getAveragePowerOrDefault("display0.scale", this.DISPLAY0_ARG);
        this.DISPLAY1_ARG = powerProfile.getAveragePowerOrDefault("display1.scale", this.DISPLAY1_ARG);
        LogUtils.w(CalcControl.Calc.TAG, "ScreenCalc init upTime = " + j2 + ", WEIGHT = " + Arrays.toString(this.WEIGHT) + ", DISPLAY0_ARG = " + this.DISPLAY0_ARG + ", DISPLAY1_ARG = " + this.DISPLAY1_ARG);
    }

    @Override // com.android.server.power.stats.CalcControl.Calc
    public void dump(PrintWriter pw) {
        pw.println("SCREEN: ScreenOn = " + VivoPkgHelper.StateTime.mScreenOn + ", SCREEN_WEIGHT = " + Arrays.toString(this.WEIGHT) + ", DISPLAY0_ARG = " + this.DISPLAY0_ARG + ", DISPLAY1_ARG = " + this.DISPLAY1_ARG);
    }

    public void noteBrightness(int display, int brightness, long upTime) {
        if (brightness > 0) {
            int bin = brightness / 51;
            if (bin >= 5) {
                bin = 4;
            }
            this.mBrightnessWatch.noteState(bin, upTime);
        } else {
            this.mBrightnessWatch.noteState(-1, upTime);
        }
        LogUtils.i(CalcControl.Calc.TAG, "noteBrightness display = " + display + ", brightness = " + brightness + ", upTime = " + upTime);
    }

    public void noteScreenState(boolean z, int i) {
        long jUptimeMillis = SystemClock.uptimeMillis();
        this.mScreenWatch.noteState(!z ? 1 : 0, jUptimeMillis);
        this.mActiveTimeList.add(new ActiveTime(System.currentTimeMillis(), this.mScreenWatch.readDeltaTime(0, jUptimeMillis), this.mScreenWatch.readDeltaTime(1, jUptimeMillis)));
        VivoPkgHelper.getInstance().noteScreenState(z);
        LogUtils.i(CalcControl.Calc.TAG, "noteScreenState state = " + z + ", display = " + i + ", upTime= " + jUptimeMillis);
    }

    public void initActiveTime(long start, long now) {
        StoreUtils.getInstance().readActiveTimeFromBinFile(this.mActiveTimeList, start, now);
        this.mActiveTimeList.add(new ActiveTime(now, 0L, 0L));
        StoreUtils.getInstance().writeActiveTimeToBin(this.mActiveTimeList);
    }

    public List<ActiveTime> calcActiveTime(long upTime, long curDateTime) {
        this.mActiveTimeList.add(new ActiveTime(curDateTime, this.mScreenWatch.readDeltaTime(0, upTime), this.mScreenWatch.readDeltaTime(1, upTime)));
        return this.mActiveTimeList;
    }

    public List<ActiveTime> getActiveTimeList() {
        return this.mActiveTimeList;
    }

    public void removeOutData(long oneDayAlgo) {
        for (int i = this.mActiveTimeList.size() - 1; i >= 0; i--) {
            if (this.mActiveTimeList.get(i).writeTime < oneDayAlgo) {
                this.mActiveTimeList.remove(i);
            }
        }
    }

    public void clearActiveTime() {
        this.mActiveTimeList.clear();
    }

    public static ScreenCalc getInstance() {
        return sInstance;
    }

    public static final class ActiveTime {
        public long screenOffActiveTime;
        public long screenOnActiveTime;
        public long writeTime;

        public ActiveTime(long time, long onTime, long offTime) {
            this.writeTime = time;
            this.screenOnActiveTime = onTime;
            this.screenOffActiveTime = offTime;
        }

        public String toString() {
            return StoreUtils.getFormattedDateSecond(this.writeTime) + ",on=" + this.screenOnActiveTime + ",off=" + this.screenOffActiveTime;
        }
    }
}
