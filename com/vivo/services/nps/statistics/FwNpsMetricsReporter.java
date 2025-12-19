package com.vivo.services.nps.statistics;

import com.android.server.LocalServices;
import com.vivo.common.utils.VLog;
import com.vivo.services.autorecover.SystemAutoRecoverManagerInternal;
import java.util.ArrayList;

/* loaded from: classes.dex */
public class FwNpsMetricsReporter {
    private final ArrayList<FwNpsMetricsInfo> mMetrics = new ArrayList<>();

    public void addFwNpsMetrics(FwNpsMetricsInfo info) {
        synchronized (this.mMetrics) {
            this.mMetrics.add(info);
        }
    }

    public void clearAll() {
        synchronized (this.mMetrics) {
            this.mMetrics.clear();
        }
    }

    public void report() {
        synchronized (this.mMetrics) {
            try {
                ((SystemAutoRecoverManagerInternal) LocalServices.getService(SystemAutoRecoverManagerInternal.class)).scheduleFwNpsMetrics(this.mMetrics);
            } catch (Exception e) {
                VLog.d(FwNpsStatsInfo.TAG, "scheduleFwNpsInfo cause exception: " + e);
            }
        }
    }
}
