package com.vivo.services.rms.memcg;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import com.android.server.ServiceThread;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.services.rms.Platform;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.display.SceneManager;
import com.vivo.services.rms.memcg.AppMemcgConfigManager;
import com.vivo.services.rms.util.JniTool;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import org.xmlpull.v1.XmlPullParserException;

/* loaded from: classes.dex */
public final class AppMemcgController {
    private static final int ADD_PROCESS_GROUP = 2;
    private static final int APP_CGROUP_VERSION = 4;
    private static final int INIT_MEMCG_FILTER = 1;
    static final int MY_UID = 1000;
    private static final String NAME_INACTIVE_PROCESS_GROUP = "in_active_bg";
    private static final int PRE_REMOVE_PROCESS_GROUP = 3;
    private static final int REMOVE_PROCESS_GROUP = 4;
    private static final int REMOVE_PROCESS_GROUP_RETRY = 5;
    private static final int REMOVE_PROCESS_GROUP_RETRY_END = 6;
    static final String TAG = "AppMemcgController";
    private Context mContext;
    private ProcessGroupCreateRemoveHandler mProcessGroupCreateRemoveHandler;
    static final int MY_PID = Process.myPid();
    static String MY_GROUP_NAME = "system_server";
    private boolean mUseAppCgrp = false;
    private final ArrayList<GroupFilter> mGroupFilterList = new ArrayList<>();

    private static class Instance {
        private static final AppMemcgController INSTANCE = new AppMemcgController();

        private Instance() {
        }
    }

    public static AppMemcgController getInstance() {
        return Instance.INSTANCE;
    }

    public void initialize(Context context) throws NumberFormatException {
        try {
            String strVersion = JniTool.readFile("/sys/block/zram0/wb");
            if (strVersion != null && !strVersion.isEmpty()) {
                this.mContext = context;
                int nZramVersion = Integer.parseInt(strVersion.replaceAll("[\t\n\r]", ""));
                if (nZramVersion < 4) {
                    VLog.d(TAG, "zram_wb not support, version=" + nZramVersion);
                    return;
                }
                this.mUseAppCgrp = true;
                ServiceThread processGroupCreateRemoveHandler = new ServiceThread("processGroupCreateRemove", Platform.isTwoBigcoreDevice() ? -4 : -10, false);
                processGroupCreateRemoveHandler.start();
                this.mProcessGroupCreateRemoveHandler = new ProcessGroupCreateRemoveHandler(processGroupCreateRemoveHandler.getLooper());
                this.mProcessGroupCreateRemoveHandler.sendMessage(this.mProcessGroupCreateRemoveHandler.obtainMessage(1));
                return;
            }
            VLog.d(TAG, "read zram_wb error");
        } catch (Exception e) {
            VLog.d(TAG, "initialize error=" + e.toString());
        }
    }

    private static class GroupFilter {
        private String group;
        private String pkg;
        private String process;
        private String uid;

        public GroupFilter(String strUid, String strPkg, String strProcess, String strGroup) {
            this.uid = strUid;
            this.pkg = strPkg;
            this.process = strProcess;
            this.group = strGroup;
        }

        public String toString() {
            return String.format("GroupFilter: uid=%s, pkg=%s, process=%s, group=%s", this.uid == null ? "NOT DEFINED" : this.uid, this.pkg == null ? "NOT DEFINED" : this.pkg, this.process == null ? "NOT DEFINED" : this.process, this.group != null ? this.group : "NOT DEFINED");
        }
    }

    public String GetNewGroupNameByFilter(ProcessInfo pi) {
        String newGroupName = null;
        for (int i = 0; i < this.mGroupFilterList.size(); i++) {
            GroupFilter filter = this.mGroupFilterList.get(i);
            if ((filter.uid.isEmpty() || filter.uid.equals(String.valueOf(pi.mUid))) && (filter.pkg.isEmpty() || filter.pkg.equals(pi.mPkgName))) {
                newGroupName = filter.group;
                break;
            }
        }
        int i2 = MY_PID;
        if (i2 == pi.mPid) {
            return MY_GROUP_NAME;
        }
        if (pi.isSystemApp()) {
            if (newGroupName == null) {
                return NAME_INACTIVE_PROCESS_GROUP;
            }
            return newGroupName;
        }
        if (newGroupName == null) {
            newGroupName = pi.mPkgName;
        }
        int user_id = pi.mUid / SceneManager.ANIMATION_PRIORITY;
        if (user_id == 999) {
            newGroupName = newGroupName + "_double";
        } else if (user_id != 0) {
            newGroupName = newGroupName + "_u" + String.valueOf(user_id);
        }
        if ("root".equals(newGroupName)) {
            VLog.d(TAG, "create process " + pi.mProcName + ", uid=" + pi.mUid + ", pid=" + pi.mPid + ", newGroup is root");
            return null;
        }
        return newGroupName;
    }

    public void initFilterList(HashSet<String> filterList) {
        this.mGroupFilterList.clear();
        Iterator<String> it = filterList.iterator();
        while (it.hasNext()) {
            String str = it.next();
            String[] elm = str.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            if (elm.length == 4 && !elm[3].isEmpty()) {
                GroupFilter gfilter = new GroupFilter(elm[0], elm[1], elm[2], elm[3]);
                if (gfilter.pkg.equals("system_server")) {
                    MY_GROUP_NAME = gfilter.group;
                    VLog.d(TAG, "add system_server gfilter= " + gfilter.toString());
                } else {
                    this.mGroupFilterList.add(gfilter);
                    VLog.d(TAG, "add gfilter= " + gfilter.toString());
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setConfigManagerListener() {
        AppMemcgConfigManager.getInstance().setConfigChangedCallback(new AppMemcgConfigManager.AppMemcgConfigChangedCallback() { // from class: com.vivo.services.rms.memcg.AppMemcgController.1
            @Override // com.vivo.services.rms.memcg.AppMemcgConfigManager.AppMemcgConfigChangedCallback
            public void callback(int reason) {
                if (reason == 2) {
                    HashSet<String> allPkgs = AppMemcgConfigManager.getInstance().copyAppGroupList();
                    AppMemcgController.this.initFilterList(allPkgs);
                }
            }
        });
    }

    public void startProcess(ProcessInfo pi) {
        if (!this.mUseAppCgrp) {
            return;
        }
        this.mProcessGroupCreateRemoveHandler.sendMessage(this.mProcessGroupCreateRemoveHandler.obtainMessage(2, 0, 0, pi));
    }

    public void removeProcess(ProcessInfo pi) {
        if (!this.mUseAppCgrp || pi == null || pi.mPkgName == null || pi.mPkgName.isEmpty()) {
            return;
        }
        pi.mProcName.contains(VivoWmsFoldUiUtil.COLON_SEPARATOR);
    }

    private class ProcessGroupCreateRemoveHandler extends Handler {
        private ProcessGroupCreateRemoveHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws XmlPullParserException {
            String newGroupName;
            String newGroupName2;
            switch (msg.what) {
                case 1:
                    AppMemcgConfigManager.getInstance().initialize(AppMemcgController.this.mContext);
                    HashSet<String> allPkgs = AppMemcgConfigManager.getInstance().copyAppGroupList();
                    AppMemcgController.this.initFilterList(allPkgs);
                    AppMemcgController.this.setConfigManagerListener();
                    break;
                case 2:
                    ProcessInfo pi = (ProcessInfo) msg.obj;
                    if (pi != null && pi.mPkgName != null && !pi.mPkgName.isEmpty() && pi.mPid != 0 && (newGroupName = AppMemcgController.this.GetNewGroupNameByFilter(pi)) != null) {
                        VLog.d(AppMemcgController.TAG, "create process " + pi.mProcName + ", uid=" + pi.mUid + ", pid=" + pi.mPid + ", newGroup=" + newGroupName);
                        JniTool.createProcessGroupWithPkg(newGroupName, pi.mUid, pi.mPid);
                        break;
                    }
                    break;
                case 3:
                    ProcessInfo pi2 = (ProcessInfo) msg.obj;
                    if (pi2 != null && pi2.mPkgName != null && !pi2.mPkgName.isEmpty() && (newGroupName2 = AppMemcgController.this.GetNewGroupNameByFilter(pi2)) != null) {
                        VLog.d(AppMemcgController.TAG, "pre remove process " + pi2.mProcName + " " + pi2.mUid + " " + pi2.mPid + ", newGroup=" + newGroupName2);
                        sendMessageDelayed(obtainMessage(4, pi2.mUid, pi2.mPid, newGroupName2), 1000L);
                        break;
                    }
                    break;
                case 4:
                    String pkgName = (String) msg.obj;
                    int uid = msg.arg1;
                    int pid = msg.arg2;
                    int ret = JniTool.killProcessGroupWithPkg(pkgName, uid, pid);
                    if (ret >= 0) {
                        VLog.d(AppMemcgController.TAG, "real remove process " + pkgName + " " + uid + " " + pid + " ret=" + ret + ", success");
                        break;
                    } else {
                        sendMessageDelayed(obtainMessage(5, uid, pid, pkgName), VivoNetEvolve.RETRY_INTERVAL_UNIT);
                        VLog.d(AppMemcgController.TAG, "real remove process " + pkgName + " " + uid + " " + pid + " ret=" + ret + ", retry");
                        break;
                    }
                case 5:
                    String pkgName2 = (String) msg.obj;
                    int uid2 = msg.arg1;
                    int pid2 = msg.arg2;
                    int ret2 = JniTool.killProcessGroupWithPkg(pkgName2, uid2, pid2);
                    if (ret2 < 0) {
                        sendMessageDelayed(obtainMessage(6, uid2, pid2, pkgName2), 3000L);
                        VLog.d(AppMemcgController.TAG, "retry remove process " + pkgName2 + " " + uid2 + " " + pid2 + " ret=" + ret2 + ", retry_end");
                        break;
                    }
                    break;
                case 6:
                    String pkgName3 = (String) msg.obj;
                    int uid3 = msg.arg1;
                    int pid3 = msg.arg2;
                    int ret3 = JniTool.killProcessGroupWithPkg(pkgName3, uid3, pid3);
                    if (ret3 < 0) {
                        VLog.d(AppMemcgController.TAG, "retry remove process " + pkgName3 + " " + uid3 + " " + pid3 + " ret=" + ret3 + ", failed");
                        break;
                    }
                    break;
            }
        }
    }
}
