package com.vivo.services.rms.appmng.oom;

import android.os.Bundle;
import com.android.server.am.ProcessRecord;
import com.android.server.am.RMProcHelper;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.ProcessList;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Objects;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class OomManager {
    private static final String KEY_ADJ = "adj";
    private static final String KEY_DURATION = "duration";
    private static final String KEY_MAXADJ = "maxAdj";
    private static final String KEY_MINADJ = "minAdj";
    private static final String KEY_PKGNAME = "pkgName";
    private static final String KEY_POLICY = "policy";
    private static final String KEY_PROCNAME = "procName";
    private static final String KEY_PROCSTATE = "procState";
    private static final String KEY_RECENT = "recent";
    private static final String KEY_SCHEDGROUP = "schedGroup";
    private static final String KEY_UPGRADE = "upgrade";
    private static final String KEY_USERID = "userId";
    public static final String OOM_TYPE_PRELOAD = "preload";
    public static final String OOM_TYPE_PROTECT = "protect";
    public static final String OOM_TYPE_RECENT = "recent";
    public static final String OOM_TYPE_STATIC = "static";
    public static final String OOM_TYPE_UI_PRELOAD = "ui-preload";
    public final ArrayList<OomRecord> mDowngradeList;
    public final ArrayList<OomRecord> mUpgradeList;

    private static class Instance {
        private static final OomManager INSTANCE = new OomManager();

        private Instance() {
        }
    }

    private OomManager() {
        this.mUpgradeList = new ArrayList<>();
        this.mDowngradeList = new ArrayList<>();
    }

    public static OomManager getInstance() {
        return Instance.INSTANCE;
    }

    private boolean needToOverrideDowngradeRecord(OomRecord upgradeRecord, OomRecord downgradeRecord) {
        if (upgradeRecord == null) {
            return true;
        }
        if (downgradeRecord == null) {
            return false;
        }
        return upgradeRecord.key.policy.equals(downgradeRecord.key.policy);
    }

    public void modifyOomAdj(ProcessRecord app) {
        ProcessInfo pi;
        int curAdj = RMProcHelper.getInt(app, 0);
        if (curAdj < 0 || (pi = (ProcessInfo) RMProcHelper.getInfo(app)) == null) {
            return;
        }
        int curProcState = RMProcHelper.getInt(app, 2);
        int curSchedGroup = RMProcHelper.getInt(app, 1);
        int setAdj = curAdj;
        int setProcState = curProcState;
        int setSchedGroup = curSchedGroup;
        boolean changed = false;
        String setAdjType = null;
        OomRecord upgradeOom = getOomRecord(pi, setAdj, true);
        if (upgradeOom != null) {
            setAdj = upgradeOom.adj;
            if (curProcState > upgradeOom.procState && upgradeOom.procState > -1) {
                setProcState = upgradeOom.procState;
            }
            setSchedGroup = upgradeOom.schedGroup;
            setAdjType = "upgrade-" + upgradeOom.key.policy;
            changed = true;
        }
        OomRecord downgradeOom = getOomRecord(pi, setAdj, false);
        if (downgradeOom != null && needToOverrideDowngradeRecord(upgradeOom, downgradeOom)) {
            setAdj = downgradeOom.adj;
            if (curProcState < downgradeOom.procState && downgradeOom.procState > -1) {
                setProcState = downgradeOom.procState;
            }
            setSchedGroup = downgradeOom.schedGroup;
            setAdjType = "downgrade-" + downgradeOom.key.policy;
            changed = true;
        }
        if (changed) {
            if (setAdj != curAdj) {
                RMProcHelper.setInt(app, 13, setAdj);
                RMProcHelper.setInt(app, 0, setAdj);
            }
            if (setProcState != -1 && curProcState != setProcState) {
                RMProcHelper.setInt(app, 2, setProcState);
            }
            if (setSchedGroup != -1 && setSchedGroup != curSchedGroup) {
                RMProcHelper.setInt(app, 1, setSchedGroup);
            }
            if (setAdjType != null) {
                RMProcHelper.setString(app, 10, setAdjType);
            }
            RMProcHelper.setBoolean(app, 7, false);
        }
    }

    private OomRecord getOomRecord(ProcessInfo pi, int curAdj, boolean upgrade) {
        OomRecord record = null;
        ArrayList<OomRecord> list = upgrade ? this.mUpgradeList : this.mDowngradeList;
        synchronized (this) {
            Iterator<OomRecord> it = list.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                OomRecord oom = it.next();
                if ((upgrade && oom.adj >= curAdj) || (!upgrade && oom.adj <= curAdj)) {
                    break;
                }
                if (oom.match(pi, curAdj)) {
                    record = oom;
                    break;
                }
            }
        }
        return record;
    }

    public void addPolicy(String policy, int userId, String pkgName, String procName, int recentIndex, int minAdj, int maxAdj, int setAdj, int setProcState, int setSchedGroup, int duration, boolean upgrade) {
        if (policy == null || setAdj == -10000) {
            return;
        }
        OomRecord record = new OomRecord(policy, userId, pkgName, procName, recentIndex, minAdj, maxAdj, setAdj, setProcState, setSchedGroup, duration, upgrade);
        int pos = -1;
        ArrayList<OomRecord> list = record.upgrade ? this.mUpgradeList : this.mDowngradeList;
        synchronized (this) {
            int i = 0;
            while (true) {
                if (i >= list.size()) {
                    break;
                }
                if (list.get(i).adj < record.adj) {
                    i++;
                } else {
                    pos = i;
                    break;
                }
            }
            if (pos == -1) {
                list.add(record);
            } else {
                list.add(pos, record);
            }
        }
        int N = this.mUpgradeList.size() + this.mDowngradeList.size();
        if (N > 500) {
            VSlog.w("RMS", "Too many oom rules, total size is " + N + " last added rule is " + record);
        }
    }

    public void removePolicy(String policy, int userId, String pkgName, String procName, int recentIndex, boolean upgrade) {
        if (policy == null) {
            return;
        }
        OomKey key = new OomKey(policy, userId, pkgName, procName, recentIndex);
        ArrayList<OomRecord> list = upgrade ? this.mUpgradeList : this.mDowngradeList;
        synchronized (this) {
            Iterator<OomRecord> it = list.iterator();
            while (it.hasNext()) {
                OomRecord oom = it.next();
                if (oom.key.match(key)) {
                    it.remove();
                }
            }
        }
    }

    public void clearAll(boolean upgrade) {
        synchronized (this) {
            if (upgrade) {
                this.mUpgradeList.clear();
            } else {
                this.mDowngradeList.clear();
            }
        }
    }

    public void clear(String policy, boolean upgrade) {
        if (policy == null) {
            return;
        }
        ArrayList<OomRecord> list = upgrade ? this.mUpgradeList : this.mDowngradeList;
        synchronized (this) {
            Iterator<OomRecord> it = list.iterator();
            while (it.hasNext()) {
                OomRecord oom = it.next();
                if (oom.key.policy.equals(policy)) {
                    it.remove();
                }
            }
        }
    }

    public void setPolicies(Bundle data) {
        removePolicies(data.getParcelableArrayList("remove"));
        addPolicies(data.getParcelableArrayList("add"));
    }

    public void addPolicy(String policy, int userId, String pkgName, String procName, int recentIndex, int setAdj, int setProcState, int setSchedGroup, int duration, boolean upgrade) {
        addPolicy(policy, userId, pkgName, procName, recentIndex, ProcessList.INVALID_ADJ, ProcessList.INVALID_ADJ, setAdj, setProcState, setSchedGroup, duration, upgrade);
    }

    public ArrayList<String> getPkgNameList(String policy, boolean upgrade) {
        ArrayList<OomRecord> list = upgrade ? this.mUpgradeList : this.mDowngradeList;
        ArrayList<String> result = new ArrayList<>();
        synchronized (this) {
            Iterator<OomRecord> it = list.iterator();
            while (it.hasNext()) {
                OomRecord oom = it.next();
                if (oom.key.pkgName != null && Objects.equals(oom.key.policy, policy)) {
                    result.add(oom.key.pkgName);
                }
            }
        }
        return result;
    }

    public void reset() {
        synchronized (this) {
            this.mUpgradeList.clear();
            this.mDowngradeList.clear();
        }
    }

    private void addPolicies(ArrayList<Bundle> configs) {
        if (configs == null) {
            return;
        }
        Iterator<Bundle> it = configs.iterator();
        while (it.hasNext()) {
            Bundle config = it.next();
            addPolicy(config.getString(KEY_POLICY), config.getInt(KEY_USERID, -1), config.getString("pkgName"), config.getString(KEY_PROCNAME), config.getInt("recent", -1), config.getInt(KEY_MINADJ, ProcessList.INVALID_ADJ), config.getInt(KEY_MAXADJ, ProcessList.INVALID_ADJ), config.getInt(KEY_ADJ, 1001), config.getInt(KEY_PROCSTATE, -1), config.getInt(KEY_SCHEDGROUP, -1), config.getInt("duration", -1), config.getBoolean(KEY_UPGRADE, true));
        }
    }

    private void removePolicies(ArrayList<Bundle> configs) {
        if (configs == null) {
            return;
        }
        Iterator<Bundle> it = configs.iterator();
        while (it.hasNext()) {
            Bundle config = it.next();
            removePolicy(config.getString(KEY_POLICY), config.getInt(KEY_USERID, -1), config.getString("pkgName"), config.getString(KEY_PROCNAME), config.getInt("recent", -1), config.getBoolean(KEY_UPGRADE, true));
        }
    }

    public void dump(PrintWriter pw) {
        synchronized (this) {
            pw.println("OomManager");
            if (!this.mUpgradeList.isEmpty()) {
                pw.println("  UpgradeList:");
                Iterator<OomRecord> it = this.mUpgradeList.iterator();
                while (it.hasNext()) {
                    OomRecord oom = it.next();
                    pw.print("    ");
                    pw.println(oom.toString());
                }
            }
            if (!this.mDowngradeList.isEmpty()) {
                pw.println("  DowngradeList:");
                Iterator<OomRecord> it2 = this.mDowngradeList.iterator();
                while (it2.hasNext()) {
                    OomRecord oom2 = it2.next();
                    pw.print("    ");
                    pw.println(oom2.toString());
                }
            }
        }
    }
}
