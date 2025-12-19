package com.android.server.power.stats;

import android.app.usage.NetworkStatsManager;
import android.content.Context;
import android.os.Handler;
import android.util.Pair;
import com.android.internal.os.PowerProfile;
import com.android.server.IVivoBatteryStats;
import com.android.server.power.stats.CalcControl;
import java.util.List;

/* loaded from: classes.dex */
public class VivoBatteryStats implements IVivoBatteryStats {
    private static final int GET_UPDATE = 101;
    private static VivoBatteryStats sInstance;
    private Context mContext;
    private Handler mHandler;
    private NetworkStatsManager mNetworkStatsManager;
    private PowerProfile mProfile;
    private BatteryStatsImpl mStats;
    private boolean mInit = false;
    private final String TAG = CalcControl.Calc.TAG;

    public void note(int what, String ctx) {
        if (this.mInit) {
            this.mHandler.sendMessage(this.mHandler.obtainMessage(what, ctx));
        }
    }

    public void note(int what, int arg1, int arg2) {
        if (this.mInit) {
            this.mHandler.sendMessage(this.mHandler.obtainMessage(what, arg1, arg2));
        }
    }

    public void note(int what, int arg1, int arg2, long arg3) {
        if (this.mInit) {
            this.mHandler.sendMessage(this.mHandler.obtainMessage(what, arg1, arg2, Long.valueOf(arg3)));
        }
    }

    public void note(int what, int uid, int pid, String pkgName) {
        if (this.mInit) {
            this.mHandler.sendMessage(this.mHandler.obtainMessage(what, uid, pid, pkgName));
        }
    }

    public void init(Context context, BatteryStatsImpl stats, PowerProfile profile) {
        LogUtils.init();
        if (context != null && stats != null && profile != null) {
            this.mStats = stats;
            this.mProfile = profile;
            this.mContext = context;
            this.mHandler = VivoStatsListener.getInstance().init();
            this.mInit = true;
            LogUtils.w(CalcControl.Calc.TAG, "VivoBatteryStats init OK!");
            return;
        }
        this.mInit = false;
        LogUtils.e(CalcControl.Calc.TAG, "init FAIL!", System.currentTimeMillis(), "init");
    }

    public Context getContext() {
        return this.mContext;
    }

    public PowerProfile getProfile() {
        return this.mProfile;
    }

    public BatteryStatsImpl getStats() {
        return this.mStats;
    }

    public NetworkStatsManager getNetworkStatsManager() {
        if (this.mNetworkStatsManager == null) {
            this.mNetworkStatsManager = (NetworkStatsManager) this.mContext.getSystemService("netstats");
        }
        return this.mNetworkStatsManager;
    }

    public static VivoBatteryStats getInstance() {
        if (sInstance == null) {
            sInstance = new VivoBatteryStats();
        }
        return sInstance;
    }

    public byte[] getPowerData(int type) {
        if (type == 101) {
            CalcControl.getInstance().noteForceCalc();
            return null;
        }
        return null;
    }

    public List<Pair<String, Long>> getPkgFgTime() {
        return StoreUtils.getInstance().getOneWeekPkgInfo();
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:49:0x00cd  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void dump(java.io.PrintWriter r3, java.lang.String r4) {
        /*
            Method dump skipped, instructions count: 452
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.power.stats.VivoBatteryStats.dump(java.io.PrintWriter, java.lang.String):void");
    }
}
