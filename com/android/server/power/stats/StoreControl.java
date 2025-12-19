package com.android.server.power.stats;

import android.os.SystemClock;
import com.android.server.power.stats.dev.BatteryLevelInfo;
import com.android.server.power.stats.dev.ScreenCalc;
import java.io.PrintWriter;

/* loaded from: classes.dex */
public final class StoreControl {
    private static final String TAG = "VivoBatteryStats";
    public static final int VERSION_POWER_RANK = 4;
    private static final StoreControl sInstance = new StoreControl();

    public void noteCalcFinish(long upTime, long now) {
        LogUtils.i("VivoBatteryStats", "noteCalcFinish");
        LogUtils.tryWriteErrors(now);
        StoreUtils.getInstance().writeAppPowerToBin(now, upTime);
        StoreUtils.getInstance().writeBatteryLevelToBin(BatteryLevelInfo.getInstance().calcLevelInfo(now));
        StoreUtils.getInstance().writeActiveTimeToBin(ScreenCalc.getInstance().calcActiveTime(upTime, now));
    }

    public void noteBatteryFullTimeToBin(long time) {
        LogUtils.e("VivoBatteryStats", "noteBatteryFullTimeToBin, time = ", time, "info");
        StoreUtils.getInstance().writeBatteryFullTimeToBin(time);
    }

    public void noteShutdownTimeToBin(long time, int level) {
        LogUtils.e("VivoBatteryStats", "noteShutdownTimeToBin, time = ", time, "info");
        StoreUtils.getInstance().writeShutdownTimeToBin(time, level);
    }

    public void noteTotalUsedTimeBeforeBatteryFullToBin(long time) {
        LogUtils.e("VivoBatteryStats", "noteTotalUsedTimeBeforeBatteryFullToBin, time = ", time, "info");
        StoreUtils.getInstance().writeTotalUsedTimeBeforeBatteryFull(time);
    }

    public void noteDateChange(long now) {
        long oneDayAlgo = now - 86400000;
        if (writeDateData(oneDayAlgo)) {
            removeOutData(now, oneDayAlgo);
        }
    }

    public boolean writeDateData(long oneDayAlgo) {
        String yesterdayStr = StoreUtils.getFormattedDate(oneDayAlgo);
        String appPath = yesterdayStr + "_apppower" + StoreUtils.BIN_FILE_SUFFIX;
        String activePath = yesterdayStr + "_activetime" + StoreUtils.BIN_FILE_SUFFIX;
        String levelPath = yesterdayStr + "_batteryconsume" + StoreUtils.BIN_FILE_SUFFIX;
        if (StoreUtils.checkYesterdayFileExist(appPath, levelPath, activePath)) {
            return false;
        }
        long yesterdayStartTime = StoreUtils.getTimeFromFormattedSecond(yesterdayStr + " 00:00:00");
        long yesterdayEndTime = yesterdayStartTime + 86400000;
        StoreUtils.getInstance().writeDateAppPowerToBin(yesterdayStartTime, yesterdayEndTime, appPath);
        StoreUtils.getInstance().writeDateActiveTimeToBin(yesterdayStr, yesterdayStartTime, yesterdayEndTime, activePath);
        StoreUtils.getInstance().writeDateBatteryLevelToBin(yesterdayStr, yesterdayStartTime, yesterdayEndTime, levelPath);
        return true;
    }

    private void removeOutData(long now, long oneDayAlgo) {
        ScreenCalc.getInstance().removeOutData(oneDayAlgo);
        StoreUtils.getInstance().writeActiveTimeToBin(ScreenCalc.getInstance().getActiveTimeList());
        BatteryLevelInfo.getInstance().removeOutData(oneDayAlgo);
        StoreUtils.getInstance().writeBatteryLevelToBin(BatteryLevelInfo.getInstance().getLevelInfo());
        StoreUtils.getInstance().removeOldErrorsFiles(now);
        StoreUtils.getInstance().removeOldDateStatsFiles(now);
        StoreUtils.getInstance().removeOldJournalAppPowerFiles(now);
    }

    public void noteTimeZoneChange() {
        LogUtils.e("VivoBatteryStats", "noteTimeZoneChange to clearData", System.currentTimeMillis(), "info");
        StoreUtils.getInstance().clearPkgPower();
        ScreenCalc.getInstance().clearActiveTime();
        BatteryLevelInfo.getInstance().clearLevelInfo();
        StoreUtils.getInstance().deleteErrorsSubFiles();
        StoreUtils.getInstance().deleteDateStatsSubFiles();
        StoreUtils.getInstance().deleteJournalAppPowerSubFiles();
        StoreUtils.getInstance().init();
    }

    public void init() {
        StoreUtils.getInstance().init();
        long nowMillis = System.currentTimeMillis();
        long nowElapsedRealtime = SystemClock.elapsedRealtime();
        StoreUtils.getInstance().initShutdownInfo(nowMillis);
        ScreenCalc.getInstance().initActiveTime(0L, nowMillis);
        BatteryLevelInfo.getInstance().initLevelInfoFromBin(0L, nowMillis);
        StoreUtils.getInstance().checkDateDataBeforeShutdown(nowMillis);
        StoreUtils.getInstance().writeBootUpTimeToBin(nowElapsedRealtime);
        StoreUtils.getInstance().writeBatteryFullTimeToBin(nowElapsedRealtime);
    }

    public void dump(PrintWriter pw) {
        pw.println("StoreControl:");
        StoreUtils.getInstance().dumpDateUiLevel(pw);
        StoreUtils.getInstance().dumpDateActiveTime(pw);
        pw.println("Date App Power:");
        StoreUtils.getInstance().dumpAppPower(pw, false);
        pw.println("UI Level Info In Memory: " + BatteryLevelInfo.getInstance().getLevelInfo().toString());
        pw.println("Active Time Info In Memory: " + ScreenCalc.getInstance().getActiveTimeList().toString());
        pw.println("All App Power Info :");
        StoreUtils.getInstance().dumpAppPower(pw, true);
    }

    public static StoreControl getInstance() {
        return sInstance;
    }
}
