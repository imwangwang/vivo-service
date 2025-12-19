package com.vivo.services.rms.appmng.oom;

import android.os.UserHandle;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import java.util.Objects;

/* loaded from: classes.dex */
public class OomKey {
    public final String pkgName;
    public final String policy;
    public final String procName;
    public final int recentIndex;
    public final int userId;

    public OomKey(String inName, int inUserId, String inPkgName, String inProcName, int inRecentIndex) {
        this.policy = inName;
        this.userId = inUserId;
        this.pkgName = inPkgName;
        this.procName = inProcName;
        this.recentIndex = inRecentIndex;
    }

    public boolean match(OomKey key) {
        if ((this.userId != -1 && key.userId != -1 && key.userId != this.userId) || !Objects.equals(this.policy, key.policy)) {
            return false;
        }
        if (this.procName != null && !this.procName.equals(key.procName)) {
            return false;
        }
        if (this.pkgName == null || this.pkgName.equals(key.pkgName)) {
            return this.recentIndex == -1 || key.recentIndex == this.recentIndex;
        }
        return false;
    }

    public boolean match(ProcessInfo pi) {
        if (this.userId != -1 && UserHandle.getUserId(pi.mUid) != this.userId) {
            return false;
        }
        if (this.procName != null && !this.procName.equals(pi.mProcName)) {
            return false;
        }
        if (this.pkgName == null || this.pkgName.equals(pi.mPkgName)) {
            return this.recentIndex == -1 || AppManager.getInstance().getRecentTask().taskId(pi.mPkgName, pi.mUid) == this.recentIndex;
        }
        return false;
    }

    public String toString() {
        StringBuilder builder = new StringBuilder(128);
        builder.append("Key{");
        builder.append("policy=" + this.policy);
        builder.append(",userId:" + (this.userId == -1 ? "all_users" : "" + this.userId));
        if (this.procName != null) {
            builder.append(",procName=" + this.procName);
        }
        if (this.pkgName != null) {
            builder.append(",pkgName=" + this.pkgName);
        }
        if (this.recentIndex != -1) {
            builder.append(String.format(",taskId=(%d -> %s)", Integer.valueOf(this.recentIndex), AppManager.getInstance().getRecentTask().taskName(this.recentIndex)));
        }
        builder.append("}");
        return builder.toString();
    }
}
