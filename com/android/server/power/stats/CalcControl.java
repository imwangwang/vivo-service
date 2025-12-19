package com.android.server.power.stats;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.os.Handler;
import android.os.SystemClock;
import com.android.internal.os.PowerProfile;
import com.android.server.location.vcode.TaskRGC;
import com.android.server.power.stats.VivoPkgHelper;
import com.android.server.power.stats.dev.AudioCalc;
import com.android.server.power.stats.dev.BatteryLevelInfo;
import com.android.server.power.stats.dev.CameraCalc;
import com.android.server.power.stats.dev.CpuCalc;
import com.android.server.power.stats.dev.GpsCalc;
import com.android.server.power.stats.dev.GpuCalc;
import com.android.server.power.stats.dev.ModemCalc;
import com.android.server.power.stats.dev.ScreenCalc;
import com.android.server.power.stats.dev.SpecialCalc;
import com.android.server.power.stats.dev.WifiCalc;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

/* loaded from: classes.dex */
public final class CalcControl {
    private static final CalcControl sInstance = new CalcControl();
    private PendingIntent SENDER;
    private AlarmManager mAlarmManager;
    private Handler mHandler;
    private boolean mInit = false;
    private long mNextHourTime = 0;
    private long mLastCalcTime = 0;
    private long mLastCalcDateTime = 0;
    private long mLastCalcForeListTime = 0;
    private final List<Calc> mCalc = new ArrayList();
    private final Runnable mCalcRunnable = new Runnable() { // from class: com.android.server.power.stats.CalcControl$$ExternalSyntheticLambda0
        @Override // java.lang.Runnable
        public final void run() {
            this.f$0.lambda$new$0();
        }
    };

    public interface Calc {
        public static final String TAG = "VivoBatteryStats";

        void calc(VivoPkgHelper.PkgState pkgState, long j, long j2, boolean z);

        void init(long j, long j2, PowerProfile powerProfile);

        default void dump(PrintWriter pw) {
        }

        default void calc(long curTime, long upTime, long period) {
        }

        default void calc(VivoPkgHelper.PkgState pkgState, long curTime, long upTime, long period) {
        }
    }

    public void dump(PrintWriter pw) {
        pw.println("CalcControl:");
        pw.println("CalcTime = " + this.mLastCalcTime + ", CalcForeListTime = " + this.mLastCalcForeListTime + ", size = " + this.mCalc.size());
        BatteryLevelInfo.getInstance().dump(pw);
        SpecialCalc.getInstance().dump(pw);
        for (Calc calc : this.mCalc) {
            calc.dump(pw);
        }
    }

    public void noteBeforePkgSwitch(VivoPkgHelper.PkgState forePkg, long upTime) {
        if (this.mInit) {
            boolean change = false;
            long curTime = SystemClock.elapsedRealtime();
            if (curTime - this.mLastCalcForeListTime > 1500) {
                change = true;
                this.mLastCalcForeListTime = curTime;
            }
            for (Calc calc : this.mCalc) {
                calc.calc(forePkg, curTime, upTime, change);
            }
            LogUtils.i(Calc.TAG, "noteBeforePkgSwitch change = " + change + ", curTime = " + curTime + ", " + forePkg.pkgName + ", fg = " + forePkg.mState.isFg);
        }
    }

    public void noteShutdown() {
        this.mInit = false;
        LogUtils.w(Calc.TAG, "noteShutdown");
        this.mHandler.removeCallbacks(this.mCalcRunnable);
        long now = System.currentTimeMillis();
        StoreUtils.getInstance().shutdown(now);
        long upTime = SystemClock.uptimeMillis();
        long curTime = SystemClock.elapsedRealtime();
        calcAllPkg("shutdown", curTime, upTime);
        StoreControl.getInstance().noteCalcFinish(upTime, now);
        LogUtils.writeErrors(now);
    }

    private void calcAllPkg(String reason, long curTime, long upTime) {
        long periodTime = curTime - this.mLastCalcTime;
        this.mLastCalcTime = curTime;
        for (Calc calc : this.mCalc) {
            calc.calc(curTime, upTime, periodTime);
        }
        for (VivoPkgHelper.UidState uidState : VivoPkgHelper.getInstance().getAllUidState().values()) {
            if (uidState != null) {
                if (uidState.multiPkg && uidState.pkgList != null) {
                    for (VivoPkgHelper.PkgState pkgState : uidState.pkgList.values()) {
                        if (pkgState != null) {
                            for (Calc calc2 : this.mCalc) {
                                calc2.calc(pkgState, curTime, upTime, periodTime);
                            }
                        }
                    }
                } else {
                    for (Calc calc3 : this.mCalc) {
                        calc3.calc(uidState.curPkg, curTime, upTime, periodTime);
                    }
                }
            }
        }
        LogUtils.i(Calc.TAG, "calc for " + reason + ", curTime = " + curTime + ", periodTime = " + periodTime);
    }

    public void noteTimezoneChange() {
        this.mHandler.removeCallbacks(this.mCalcRunnable);
        this.mLastCalcDateTime = 0L;
        calcAllPkg("timezone", SystemClock.elapsedRealtime(), SystemClock.uptimeMillis());
        StoreControl.getInstance().noteTimeZoneChange();
        this.mHandler.postDelayed(this.mCalcRunnable, 60000L);
        LogUtils.i(Calc.TAG, "noteTimezoneChange");
    }

    public void init(Handler handler) throws NumberFormatException {
        if (handler == null) {
            return;
        }
        this.mHandler = handler;
        this.mCalc.add(CpuCalc.getInstance());
        this.mCalc.add(GpuCalc.getInstance());
        this.mCalc.add(GpsCalc.getInstance());
        this.mCalc.add(WifiCalc.getInstance());
        this.mCalc.add(ModemCalc.getInstance());
        this.mCalc.add(AudioCalc.getInstance());
        this.mCalc.add(CameraCalc.getInstance());
        this.mCalc.add(ScreenCalc.getInstance());
        long upTime = SystemClock.uptimeMillis();
        this.mLastCalcTime = SystemClock.elapsedRealtime();
        PowerProfile profile = VivoBatteryStats.getInstance().getProfile();
        for (Calc calc : this.mCalc) {
            calc.init(this.mLastCalcTime, upTime, profile);
        }
        SpecialCalc.getInstance().init(profile);
        CpuCalc.getInstance().startMonitor(this.mHandler);
        this.mHandler.postDelayed(this.mCalcRunnable, 60000L);
        this.SENDER = VivoStatsListener.getInstance().getAlarmPendingIntent();
        if (this.SENDER != null) {
            this.mAlarmManager = (AlarmManager) VivoBatteryStats.getInstance().getContext().getSystemService("alarm");
        }
        this.mLastCalcDateTime = System.currentTimeMillis();
        setNextAlarmTime(this.mLastCalcDateTime);
        this.mInit = true;
        LogUtils.w(Calc.TAG, "CalcControl init OK!");
    }

    public void noteTimeChange() {
        if (this.mInit && this.mAlarmManager != null) {
            this.mAlarmManager.cancel(this.SENDER);
            setNextAlarmTime(System.currentTimeMillis());
        }
    }

    public void noteAlarmTrigger() {
        if (this.mInit) {
            long now = System.currentTimeMillis();
            long curTime = SystemClock.elapsedRealtime();
            if (curTime - this.mLastCalcTime >= 10000 && this.mNextHourTime - this.mLastCalcDateTime > 60000) {
                long writeNow = getWriteHourNow(now, curTime);
                doPeriodCalc(writeNow, curTime);
                if (writeNow != now) {
                    LogUtils.w(Calc.TAG, "noteAlarmTrigger writeNow = " + writeNow);
                }
            }
            LogUtils.w(Calc.TAG, "noteAlarmTrigger now = " + now);
            setNextAlarmTime(now);
        }
    }

    private long getWriteHourNow(long now, long curTime) {
        if (this.mNextHourTime > now) {
            return now;
        }
        long diff = now - this.mNextHourTime;
        if (diff < 600000) {
            long per = diff < 60000 ? 35L : 25L;
            if ((100 * diff) / (curTime - this.mLastCalcTime) > per) {
                return now;
            }
            long diff2 = this.mNextHourTime - 1000;
            if (diff2 > this.mLastCalcDateTime) {
                return diff2;
            }
        }
        return now;
    }

    public void noteDateChange() {
        LogUtils.w(Calc.TAG, "noteDateChange");
        long now = System.currentTimeMillis();
        long curTime = SystemClock.elapsedRealtime();
        long periodTime = curTime - this.mLastCalcTime;
        if (periodTime > VivoBackupCommonUtil.RETRY_BIND_INTERVAL) {
            this.mHandler.removeCallbacks(this.mCalcRunnable);
            long upTime = SystemClock.uptimeMillis();
            calcAllPkg("date", curTime, upTime);
            this.mHandler.postDelayed(this.mCalcRunnable, 900000L);
            this.mLastCalcDateTime = getWriteNow(now, periodTime);
            StoreControl.getInstance().noteCalcFinish(upTime, this.mLastCalcDateTime);
        }
        StoreControl.getInstance().noteDateChange(now);
    }

    private long getWriteNow(long now, long periodTime) {
        long diff = now - StoreUtils.getTimeFromFormattedSecond(StoreUtils.getFormattedDate(now) + " 00:00:00");
        if (diff < 600000) {
            long per = diff < 60000 ? 35L : 25L;
            if ((100 * diff) / periodTime > per) {
                return now;
            }
            long diff2 = now - ((1 + diff) * 1000);
            if (diff2 > this.mLastCalcDateTime) {
                return diff2;
            }
        }
        LogUtils.e(Calc.TAG, "CalcControl getWriteNow exceed 60s now = " + now + ", format = " + StoreUtils.getFormattedDateSecond(now), now, "info");
        return now;
    }

    public void noteCalcForDump() {
        this.mHandler.removeCallbacks(this.mCalcRunnable);
        this.mHandler.post(this.mCalcRunnable);
    }

    public void noteForceCalc() {
        if (SystemClock.elapsedRealtime() - this.mLastCalcTime > 1000) {
            this.mHandler.removeCallbacks(this.mCalcRunnable);
            this.mHandler.post(this.mCalcRunnable);
        }
    }

    public void noteScreenState(boolean on) {
        long curTime = SystemClock.elapsedRealtime();
        long diffTime = curTime - this.mLastCalcTime;
        if (on) {
            if (diffTime >= 900000) {
                doPeriodCalc(System.currentTimeMillis(), curTime);
            }
        } else if (diffTime >= TaskRGC.FLESH_TIME_THREDSHOLD) {
            doPeriodCalc(System.currentTimeMillis(), curTime);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() {
        doPeriodCalc(System.currentTimeMillis(), SystemClock.elapsedRealtime());
    }

    private void doPeriodCalc(long now, long curTime) {
        this.mHandler.removeCallbacks(this.mCalcRunnable);
        this.mHandler.postDelayed(this.mCalcRunnable, 900000L);
        this.mLastCalcDateTime = now;
        long upTime = SystemClock.uptimeMillis();
        calcAllPkg("period", curTime, upTime);
        StoreControl.getInstance().noteCalcFinish(upTime, now);
    }

    private void setNextAlarmTime(long now) {
        if (this.mAlarmManager != null) {
            String str = StoreUtils.getFormattedDateSecond(now);
            long time = StoreUtils.getTimeFromFormattedSecond(str.substring(0, str.length() - 5) + "59:50");
            if (now >= time) {
                time += StoreUtils.MILLIS_PER_HOUR;
            }
            this.mNextHourTime = 10000 + time;
            long delay = (this.mNextHourTime - 2720000) - now;
            if (delay > 600000 && delay < 1200000) {
                this.mHandler.removeCallbacks(this.mCalcRunnable);
                this.mHandler.postDelayed(this.mCalcRunnable, delay);
            }
            LogUtils.w(Calc.TAG, "setNextAlarmTime time = " + time + ", delay = " + delay);
            this.mAlarmManager.setExactAndAllowWhileIdle(1, time, this.SENDER);
        }
    }

    public void noteBatteryFullTime() {
        long curTime = SystemClock.elapsedRealtime();
        StoreControl.getInstance().noteBatteryFullTimeToBin(curTime);
        StoreControl.getInstance().noteTotalUsedTimeBeforeBatteryFullToBin(-1L);
    }

    public void noteShutdownTime(boolean isBatteryFull, int level) {
        long curTime = SystemClock.elapsedRealtime();
        StoreControl.getInstance().noteShutdownTimeToBin(curTime, level);
        long time = isBatteryFull ? -1L : curTime;
        StoreControl.getInstance().noteTotalUsedTimeBeforeBatteryFullToBin(time);
    }

    public static CalcControl getInstance() {
        return sInstance;
    }
}
