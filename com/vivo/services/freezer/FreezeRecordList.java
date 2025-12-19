package com.vivo.services.freezer;

import android.os.SystemClock;
import android.util.SparseArray;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class FreezeRecordList {
    private static final int MAX_FREEZE_RECORD_SIZE = 64;
    private final SparseArray<List<FreezeRecord>> mList = new SparseArray<>(64);

    protected synchronized FreezeRecord get(int uid, String pkgName) {
        List<FreezeRecord> records = this.mList.get(uid);
        if (records != null) {
            for (FreezeRecord record : records) {
                if (record.pkgName.equals(pkgName)) {
                    return record;
                }
            }
        }
        return null;
    }

    protected synchronized void put(int uid, FreezeRecord record) {
        removeOldFreezeRecordsIfNeededLock();
        List<FreezeRecord> records = this.mList.get(uid);
        if (records == null) {
            records = new ArrayList(1);
        }
        records.add(record);
        this.mList.put(uid, records);
    }

    private boolean canDelete(List<FreezeRecord> records) {
        if (records == null) {
            return true;
        }
        for (FreezeRecord r : records) {
            if (r.isFrozen) {
                return false;
            }
        }
        return true;
    }

    private void removeOldFreezeRecordsIfNeededLock() {
        int size = this.mList.size();
        if (size > 64) {
            ArrayList<Integer> deletedKeys = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                List<FreezeRecord> records = this.mList.valueAt(i);
                if (canDelete(records)) {
                    deletedKeys.add(Integer.valueOf(this.mList.keyAt(i)));
                }
            }
            Iterator<Integer> it = deletedKeys.iterator();
            while (it.hasNext()) {
                int key = it.next().intValue();
                if (FreezerManager.DEBUG) {
                    VSlog.d(FreezerManager.TAG, "Removed old record " + key);
                }
                this.mList.delete(key);
            }
        }
    }

    protected synchronized void dump(PrintWriter pw) {
        int size = this.mList.size();
        long now = SystemClock.uptimeMillis();
        pw.append("Total record:").append((CharSequence) String.valueOf(size)).append("\n");
        pw.append("Frozen:\n");
        for (int i = 0; i < size; i++) {
            List<FreezeRecord> records = this.mList.valueAt(i);
            for (FreezeRecord record : records) {
                if (record.isFrozen) {
                    pw.append(" - ").append((CharSequence) record.pkgName).append("(").append((CharSequence) String.valueOf(record.uid)).append(") frozen duration:").append((CharSequence) Utils.millisToWallTime(now - record.lastFreezeTime)).append(" pids:").append((CharSequence) Arrays.toString(record.getFrozenPids())).append("\n");
                }
            }
        }
        pw.append("Thawed:\n");
        for (int i2 = 0; i2 < size; i2++) {
            List<FreezeRecord> records2 = this.mList.valueAt(i2);
            for (FreezeRecord record2 : records2) {
                if (!record2.isFrozen) {
                    pw.append(" - ").append((CharSequence) record2.pkgName).append("(").append((CharSequence) String.valueOf(record2.uid)).append(") thawed:").append((CharSequence) Utils.millisToWallTime(now - record2.lastThawTime)).append(" ago.\n");
                }
            }
        }
    }

    public synchronized List<FreezeRecord> getAllFrozenPackages() {
        List<FreezeRecord> results;
        results = new ArrayList<>();
        for (int i = 0; i < this.mList.size(); i++) {
            List<FreezeRecord> records = this.mList.valueAt(i);
            for (FreezeRecord record : records) {
                if (record.isFrozen) {
                    results.add(record.export());
                }
            }
        }
        return results;
    }
}
