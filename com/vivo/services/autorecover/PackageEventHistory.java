package com.vivo.services.autorecover;

import android.os.SystemClock;
import android.util.ArrayMap;
import java.io.PrintWriter;

/* loaded from: classes.dex */
public class PackageEventHistory {
    final ArrayMap<String, Long> mHistory = new ArrayMap<>();
    private final int mMaxHistoryCount;
    private final int mMinInterval;

    public PackageEventHistory(int maxCount, int minInterval) {
        this.mMaxHistoryCount = maxCount;
        this.mMinInterval = minInterval;
    }

    public void noteEvent(String packageName) {
        synchronized (this.mHistory) {
            Long eventTime = this.mHistory.get(packageName);
            if (eventTime == null && this.mHistory.size() >= this.mMaxHistoryCount) {
                this.mHistory.removeAt(findEarliestHistoryIndex());
            }
            this.mHistory.put(packageName, Long.valueOf(SystemClock.elapsedRealtime()));
        }
    }

    public int findEarliestHistoryIndex() {
        int earliestHistoryIndex = 0;
        for (int i = 1; i < this.mHistory.size(); i++) {
            Long eventTime = this.mHistory.valueAt(i);
            if (eventTime.longValue() < this.mHistory.valueAt(earliestHistoryIndex).longValue()) {
                earliestHistoryIndex = i;
            }
        }
        return earliestHistoryIndex;
    }

    public boolean isWithinMinInterval(String packageName) {
        boolean z;
        synchronized (this.mHistory) {
            Long eventTime = this.mHistory.get(packageName);
            z = eventTime != null && SystemClock.elapsedRealtime() - eventTime.longValue() < ((long) this.mMinInterval);
        }
        return z;
    }

    public void dump(String tag, String prefix, PrintWriter pw) {
        synchronized (this.mHistory) {
            if (this.mHistory.size() != 0) {
                pw.println(prefix + tag);
                String newPrefix = prefix + "  ";
                for (int i = 0; i < this.mHistory.size(); i++) {
                    pw.println(newPrefix + "Package name: " + this.mHistory.keyAt(i) + " Event time: " + this.mHistory.valueAt(i));
                }
            }
        }
    }
}
