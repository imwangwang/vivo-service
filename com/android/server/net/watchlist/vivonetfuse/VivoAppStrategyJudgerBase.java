package com.android.server.net.watchlist.vivonetfuse;

import android.content.Context;
import android.os.Handler;
import com.android.server.net.VivoNetworkStatsWrapper;

/* loaded from: classes.dex */
public abstract class VivoAppStrategyJudgerBase {
    static final boolean DBG = true;
    public static final int DEFAULT_STRATEGY = 0;
    static final String TAG = "VivoAppStrategyJudgerBase";
    protected Context mContext;
    protected Handler mHandler;

    protected abstract void applyFuse();

    public abstract boolean startJudge(VivoNetworkStatsWrapper vivoNetworkStatsWrapper);

    public abstract boolean stop();

    public static abstract class ApplicationStrategy {
        public boolean enabled;
        public int fuseDuration;
        public String packagename;
        public int strategyIndex;
        public String strategydetail;

        protected ApplicationStrategy(String packagename, boolean enabled, int strategyIndex, String strategydetail, int fuseDuration) {
            this.packagename = packagename;
            this.enabled = enabled;
            this.strategyIndex = strategyIndex;
            this.strategydetail = strategydetail;
            this.fuseDuration = fuseDuration;
        }

        public String toString() {
            return "ApplicationStrategy{packagename='" + this.packagename + "', enabled=" + this.enabled + ", strategyIndex=" + this.strategyIndex + ", strategydetail='" + this.strategydetail + "', fuseDuration=" + this.fuseDuration + '}';
        }
    }

    protected VivoAppStrategyJudgerBase(Context context, Handler handler) {
        this.mContext = context;
        this.mHandler = handler;
    }
}
