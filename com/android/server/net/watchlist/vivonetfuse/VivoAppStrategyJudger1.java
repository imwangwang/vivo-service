package com.android.server.net.watchlist.vivonetfuse;

import android.content.Context;
import android.content.pm.PackageManager;
import android.net.NetworkTemplate;
import android.os.Handler;
import android.os.Message;
import android.util.Log;
import com.android.server.net.VivoNetworkStatsServiceWrapper;
import com.android.server.net.VivoNetworkStatsWrapper;
import com.android.server.net.watchlist.vivonetfuse.VivoAppStrategyJudgerBase;
import com.vivo.services.security.server.VivoPermissionUtils;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoAppStrategyJudger1 extends VivoAppStrategyJudgerBase {
    private static final boolean DBG = true;
    private static final long MBFactor = 1048576;
    private static final String TAG = "VivoAppStrategyJudger1";
    private static final boolean VDBG = Log.isLoggable(TAG, 2);
    private long mBeforeBackgroundUsageofMobile;
    private boolean mIsfused;
    private long mLastUpdateTime;
    private ApplicationStrategy1 mStrategy;
    private int mUid;

    public static class ApplicationStrategy1 extends VivoAppStrategyJudgerBase.ApplicationStrategy {
        public int backgroundMobileUsageLimit;

        public ApplicationStrategy1(String packagename, boolean enabled, int strategyIndex, String strategydetail, int fuseDuration, int backgroundMobileUsageLimit) {
            super(packagename, enabled, strategyIndex, strategydetail, fuseDuration);
            this.backgroundMobileUsageLimit = backgroundMobileUsageLimit;
        }

        @Override // com.android.server.net.watchlist.vivonetfuse.VivoAppStrategyJudgerBase.ApplicationStrategy
        public String toString() {
            return "ApplicationStrategy1{backgroundMobileUsageLimit=" + this.backgroundMobileUsageLimit + ", packagename='" + this.packagename + "', enabled=" + this.enabled + ", strategyIndex=" + this.strategyIndex + ", strategydetail='" + this.strategydetail + "', fuseDuration=" + this.fuseDuration + '}';
        }
    }

    public VivoAppStrategyJudger1(Context context, Handler handler, ApplicationStrategy1 applicationStrategy1) {
        super(context, handler);
        this.mStrategy = applicationStrategy1;
        try {
            this.mUid = this.mContext.getPackageManager().getPackageUid(this.mStrategy.packagename, 0);
            VSlog.d(TAG, "new Judger1,uid:" + this.mUid + ",mStrategy:" + this.mStrategy);
            if (this.mUid == 1000 && !this.mStrategy.packagename.equalsIgnoreCase(VivoPermissionUtils.OS_PKG)) {
                VSlog.d(TAG, "apps who share uid with 1000, should not be configured: " + this.mStrategy.packagename);
                this.mUid = -1;
            }
        } catch (PackageManager.NameNotFoundException e) {
            VSlog.d(TAG, "Could not find uid for package: " + this.mStrategy.packagename);
            this.mUid = -1;
        }
        this.mIsfused = false;
        this.mLastUpdateTime = -1L;
        this.mBeforeBackgroundUsageofMobile = -1L;
    }

    @Override // com.android.server.net.watchlist.vivonetfuse.VivoAppStrategyJudgerBase
    public boolean startJudge(VivoNetworkStatsWrapper todayNetworkStats) {
        if (this.mUid == -1 || this.mIsfused || todayNetworkStats == null) {
            return false;
        }
        long todayBackgroundUsageofMobile = 0;
        int size = todayNetworkStats.size();
        for (int i = 0; i < size; i++) {
            VivoNetworkStatsWrapper.VivoEntryWrapper entry = todayNetworkStats.getValues(i);
            if (entry.getUid() == this.mUid && entry.getSet() == 0) {
                todayBackgroundUsageofMobile = entry.getRxBytes() + todayBackgroundUsageofMobile + entry.getTxBytes();
            }
        }
        if (this.mLastUpdateTime > VivoNetworkFuseTracker.getTodayStart()) {
            if (VDBG) {
                VSlog.d(TAG, "package: " + this.mStrategy.packagename + ", uid: " + this.mUid + ". upgraded today. todayBackgroundUsageofMobile: " + todayBackgroundUsageofMobile + ", mBeforeBackgroundUsageofMobile: " + this.mBeforeBackgroundUsageofMobile);
            }
            todayBackgroundUsageofMobile -= this.mBeforeBackgroundUsageofMobile;
        }
        if (todayBackgroundUsageofMobile / 1048576 >= this.mStrategy.backgroundMobileUsageLimit) {
            VSlog.d(TAG, "package: " + this.mStrategy.packagename + ", uid: " + this.mUid + ", usage:" + todayBackgroundUsageofMobile + ", usageMB:" + (todayBackgroundUsageofMobile / 1048576) + ", limit is " + this.mStrategy.backgroundMobileUsageLimit);
            applyFuse();
            return true;
        }
        return true;
    }

    @Override // com.android.server.net.watchlist.vivonetfuse.VivoAppStrategyJudgerBase
    public boolean stop() {
        return false;
    }

    @Override // com.android.server.net.watchlist.vivonetfuse.VivoAppStrategyJudgerBase
    protected void applyFuse() {
        if (this.mIsfused) {
            return;
        }
        this.mIsfused = true;
        Message message = this.mHandler.obtainMessage(2000);
        message.obj = this.mStrategy;
        message.arg1 = this.mUid;
        message.sendToTarget();
    }

    public void onAppUpgrade() {
        this.mIsfused = false;
        this.mLastUpdateTime = System.currentTimeMillis();
        NetworkTemplate networkTemplate = new NetworkTemplate.Builder(1).build();
        VivoNetworkStatsWrapper beforeNetworkStats = VivoNetworkStatsServiceWrapper.getInstance().getSummaryForAllUid(networkTemplate, VivoNetworkFuseTracker.getTodayStart(), Long.MAX_VALUE, true);
        this.mBeforeBackgroundUsageofMobile = 0L;
        int beforeSize = beforeNetworkStats.size();
        for (int i = 0; i < beforeSize; i++) {
            VivoNetworkStatsWrapper.VivoEntryWrapper entry = beforeNetworkStats.getValues(i);
            if (entry.getUid() == this.mUid && entry.getSet() == 0) {
                this.mBeforeBackgroundUsageofMobile = this.mBeforeBackgroundUsageofMobile + entry.getRxBytes() + entry.getTxBytes();
            }
        }
        VSlog.d(TAG, "onAppUpgrade: package: " + this.mStrategy.packagename + ", uid: " + this.mUid + ", beforeUsage: " + this.mBeforeBackgroundUsageofMobile + ", beforeUsageMB: " + (this.mBeforeBackgroundUsageofMobile / 1048576));
    }

    public boolean isIsfused() {
        return this.mIsfused;
    }

    public void setIsfused(boolean isfused) {
        this.mIsfused = isfused;
    }

    public long getmLastUpdateTime() {
        return this.mLastUpdateTime;
    }

    public void setmLastUpdateTime(long mLastUpdateTime) {
        this.mLastUpdateTime = mLastUpdateTime;
    }

    public ApplicationStrategy1 getmStrategy() {
        return this.mStrategy;
    }

    public int getmUid() {
        return this.mUid;
    }
}
