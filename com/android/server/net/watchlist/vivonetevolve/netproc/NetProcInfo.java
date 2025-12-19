package com.android.server.net.watchlist.vivonetevolve.netproc;

import android.text.TextUtils;
import java.util.Objects;

/* loaded from: classes.dex */
public class NetProcInfo {
    private String mProcName;
    private int mUid = -1;
    private int mPid = -1;
    private int mTid = -1;

    public void setUid(int uid) {
        this.mUid = uid;
    }

    public int getUid() {
        return this.mUid;
    }

    public void setPid(int pid) {
        this.mPid = pid;
    }

    public int getPid() {
        return this.mPid;
    }

    public void setTid(int tid) {
        this.mTid = tid;
    }

    public int getTid() {
        return this.mTid;
    }

    public void setProcName(String procName) {
        this.mProcName = procName;
    }

    public String getProcName() {
        return this.mProcName;
    }

    public String toString() {
        return "[Name:" + this.mProcName + ", Uid:" + this.mUid + ", Pid:" + this.mPid + ", Tid:" + this.mTid + "]";
    }

    public int hashCode() {
        int result = (((((1 * 31) + Objects.hash(Integer.valueOf(this.mUid))) * 31) + Objects.hash(Integer.valueOf(this.mPid))) * 31) + Objects.hash(Integer.valueOf(this.mTid));
        if (this.mProcName != null) {
            return (result * 31) + Objects.hash(this.mProcName);
        }
        return result;
    }

    public boolean equals(Object o) {
        if (o == null || !(o instanceof NetProcInfo)) {
            return false;
        }
        NetProcInfo e = (NetProcInfo) o;
        if (this.mUid != e.mUid || this.mPid != e.mPid || this.mTid != e.mTid) {
            return false;
        }
        if ((TextUtils.isEmpty(this.mProcName) && !TextUtils.isEmpty(e.mProcName)) || (!TextUtils.isEmpty(this.mProcName) && TextUtils.isEmpty(e.mProcName))) {
            return false;
        }
        if (!TextUtils.isEmpty(this.mProcName) && !TextUtils.isEmpty(e.mProcName) && !this.mProcName.equals(e.mProcName)) {
            return false;
        }
        return true;
    }
}
