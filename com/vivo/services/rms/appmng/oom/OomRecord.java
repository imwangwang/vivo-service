package com.vivo.services.rms.appmng.oom;

import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.ProcessList;

/* loaded from: classes.dex */
public class OomRecord {
    public final int adj;
    public final int[] adjRange = {ProcessList.INVALID_ADJ, ProcessList.INVALID_ADJ};
    public final int duration;
    public final OomKey key;
    public final int procState;
    public final int schedGroup;
    public boolean upgrade;

    public OomRecord(String inPolicy, int inUserId, String inPkgName, String inProcName, int inRecentIndex, int inMinAdj, int inMaxAdj, int inAdj, int inProcState, int inSchedGroup, int inDuration, boolean inUpgrade) {
        this.key = new OomKey(inPolicy, inUserId, inPkgName, inProcName, inRecentIndex);
        this.adj = inAdj;
        this.procState = inProcState;
        this.schedGroup = inSchedGroup;
        this.duration = inDuration;
        this.upgrade = inUpgrade;
        this.adjRange[0] = inMinAdj;
        this.adjRange[1] = inMaxAdj;
    }

    public boolean hasAdjRange() {
        return (this.adjRange[0] == -10000 && this.adjRange[1] == -10000) ? false : true;
    }

    public boolean adjInRange(int curAdj) {
        if (this.adjRange[0] == -10000 || curAdj > this.adjRange[0]) {
            return this.adjRange[1] == -10000 || curAdj < this.adjRange[1];
        }
        return false;
    }

    public boolean match(ProcessInfo pi, int curAdj) {
        if (adjInRange(curAdj)) {
            return (this.duration <= 0 || pi.getInvisibleTime() <= ((long) this.duration)) && this.key.match(pi);
        }
        return false;
    }

    public String toString() {
        StringBuilder builder = new StringBuilder(128);
        builder.append("{");
        builder.append("adj=" + this.adj);
        if (this.procState != -1) {
            builder.append(",procState=" + this.procState);
        }
        if (this.schedGroup != -1) {
            builder.append(",schedGroup=" + this.schedGroup);
        }
        if (hasAdjRange()) {
            builder.append(String.format(",adjRange=(%d,%d)", Integer.valueOf(this.adjRange[0]), Integer.valueOf(this.adjRange[1])));
        }
        if (this.duration > 0) {
            builder.append(",duration=" + this.duration + "ms");
        }
        builder.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        builder.append(this.key.toString());
        builder.append("}");
        return builder.toString();
    }
}
