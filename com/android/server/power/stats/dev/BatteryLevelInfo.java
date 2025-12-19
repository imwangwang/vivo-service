package com.android.server.power.stats.dev;

import com.android.server.power.stats.CalcControl;
import com.android.server.power.stats.LogUtils;
import com.android.server.power.stats.StoreUtils;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

/* loaded from: classes.dex */
public final class BatteryLevelInfo {
    private static final BatteryLevelInfo sInstance = new BatteryLevelInfo();
    private int mPlugType = -1;
    private int mBatteryLevel = -1;
    private final String TAG = CalcControl.Calc.TAG;
    private final List<LevelInfo> mLevelInfo = new ArrayList();

    public static final class LevelInfo {
        public int charge;
        public int levelUi;
        public long time;

        public LevelInfo(long _time, int _levelUi, int _charge) {
            this.time = _time;
            this.charge = _charge;
            this.levelUi = _levelUi;
        }

        public String toString() {
            return StoreUtils.getFormattedDateSecond(this.time) + ",plug=" + this.charge + ",level=" + this.levelUi;
        }
    }

    public void noteBatteryState(int plugType, int level) {
        if (this.mPlugType != plugType || this.mBatteryLevel != level) {
            this.mPlugType = plugType;
            this.mBatteryLevel = level;
            this.mLevelInfo.add(new LevelInfo(System.currentTimeMillis(), this.mBatteryLevel, this.mPlugType));
            LogUtils.i(CalcControl.Calc.TAG, "noteBatteryState plugType = " + this.mPlugType + ", level = " + this.mBatteryLevel + ", size = " + this.mLevelInfo.size());
        }
    }

    public List<LevelInfo> calcLevelInfo(long curDateTime) {
        this.mLevelInfo.add(new LevelInfo(curDateTime, this.mBatteryLevel, this.mPlugType));
        LogUtils.i(CalcControl.Calc.TAG, "getAndCalcLevelInfoList plugType = " + this.mPlugType + ", level = " + this.mBatteryLevel + ", mLevelInfo size = " + this.mLevelInfo.size());
        return this.mLevelInfo;
    }

    public void initLevelInfo(int level, long plug) {
        this.mBatteryLevel = level;
        this.mPlugType = (int) plug;
    }

    public List<LevelInfo> getLevelInfo() {
        return this.mLevelInfo;
    }

    public void removeOutData(long oneDayAlgo) {
        for (int i = this.mLevelInfo.size() - 1; i >= 0; i--) {
            if (this.mLevelInfo.get(i).time < oneDayAlgo) {
                this.mLevelInfo.remove(i);
            }
        }
    }

    public void dump(PrintWriter pw) {
        pw.println("BATTERY: PlugType = " + this.mPlugType + ", LEVEL = " + this.mBatteryLevel + ", size = " + this.mLevelInfo.size());
    }

    public void clearLevelInfo() {
        this.mLevelInfo.clear();
    }

    public void initLevelInfoFromBin(long start, long end) {
        StoreUtils.getInstance().readBatteryLevelInfoFromBinFile(this.mLevelInfo, start, end);
    }

    public static BatteryLevelInfo getInstance() {
        return sInstance;
    }
}
