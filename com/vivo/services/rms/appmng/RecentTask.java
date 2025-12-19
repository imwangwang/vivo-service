package com.vivo.services.rms.appmng;

import android.os.SystemClock;
import java.io.PrintWriter;
import java.util.ArrayList;

/* loaded from: classes.dex */
public class RecentTask {
    private static final int MAX_SIZE = 64;
    private int mSize = 64;
    private ArrayList<RecentItem> mRecent = new ArrayList<>(this.mSize);

    public void put(String pkgName, int uid) {
        synchronized (this) {
            if (this.mSize == 0) {
                return;
            }
            int index = indexOf(pkgName, uid);
            RecentItem item = null;
            if (index != -1) {
                item = this.mRecent.remove(index);
            }
            if (this.mRecent.size() >= this.mSize) {
                item = this.mRecent.remove(0);
            }
            if (item != null) {
                item.fill(pkgName, uid);
            } else {
                item = new RecentItem(pkgName, uid);
            }
            this.mRecent.add(item);
        }
    }

    public void remove(String pkgName, int uid) {
        synchronized (this) {
            int index = indexOf(pkgName, uid);
            if (index != -1) {
                this.mRecent.remove(index);
            }
        }
    }

    public boolean contains(String pkgName, int uid) {
        boolean z;
        synchronized (this) {
            z = indexOf(pkgName, uid) != -1;
        }
        return z;
    }

    public long getRecentTime(String pkgName, int uid) {
        synchronized (this) {
            int index = indexOf(pkgName, uid);
            if (index == -1 || index >= 3) {
                return -1L;
            }
            return this.mRecent.get(index).time;
        }
    }

    private int indexOf(String pkgName, int uid) {
        for (int i = 0; i < this.mRecent.size(); i++) {
            RecentItem item = this.mRecent.get(i);
            if (uid == item.uid && pkgName.equals(item.pkgName)) {
                int index = i;
                return index;
            }
        }
        return -1;
    }

    public int taskId(String pkgName, int uid) {
        synchronized (this) {
            int index = indexOf(pkgName, uid);
            if (index == -1) {
                return -1;
            }
            return (this.mRecent.size() - 1) - index;
        }
    }

    public void setSize(int size) {
        synchronized (this) {
            this.mSize = Math.min(Math.max(size, 1), 64);
        }
    }

    public void dump(PrintWriter pw) {
        synchronized (this) {
            if (this.mRecent.size() > 0) {
                pw.print("*recent:");
            }
            for (int i = this.mRecent.size() - 1; i >= 0; i--) {
                pw.print(" ");
                pw.print(this.mRecent.get(i));
            }
            if (this.mRecent.size() > 0) {
                pw.println();
            }
        }
    }

    public String taskName(int recentIndex) {
        synchronized (this) {
            int pos = (this.mRecent.size() - 1) - recentIndex;
            if (pos >= 0 && pos < this.mRecent.size()) {
                return this.mRecent.get(pos).pkgName;
            }
            return null;
        }
    }

    class RecentItem {
        String pkgName;
        long time;
        int uid;

        RecentItem(String pkg, int uid) {
            fill(pkg, uid);
        }

        void fill(String pkg, int uid) {
            this.pkgName = pkg;
            this.uid = uid;
            this.time = SystemClock.uptimeMillis();
        }

        public String toString() {
            return String.format("%s(%d)", this.pkgName, Integer.valueOf(this.uid));
        }
    }
}
