package com.vivo.services.qos.policy.list;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.UserHandle;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.ArraySet;
import android.util.SparseArray;
import com.android.server.am.ProcessRecord;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.qos.QoSCoreThread;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.scene.SceneStateManager;
import com.vivo.services.qos.util.ProcessUtils;
import com.vivo.services.qos.util.QoSUtils;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.Locale;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class ANRPolicy extends BasePolicy implements ISceneListener {
    private static final String TYPE_BROADCAST = "broadcast";
    private static final String TYPE_INPUT_MONITOR = "input_monitor";
    private static final String TYPE_SERVICE = "service";
    private final AppManager mAppManager;
    private int mSystemUiPid;
    private static final ArrayMap<String, Integer> PERSISTENT_QOS_PROCESSES = new ArrayMap<>();
    private static final ArraySet<String> SKIP_OPT_PROCESSES = new ArraySet<>();
    private static final SparseArray<String> sMonitorInputProcesses = new SparseArray<>();
    private static final Object sLock = new Object();
    private static final ArrayMap<Integer, ProcessOptRecord> sProcessOptRecords = new ArrayMap<>();

    static {
        PERSISTENT_QOS_PROCESSES.put("com.android.systemui", 16);
        SKIP_OPT_PROCESSES.add("com.vivo.sps:rms");
    }

    public ANRPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
        this.mSystemUiPid = -1;
        setScheduler(new H(QoSCoreThread.getInstance().getLooper()));
        this.mAppManager = AppManager.getInstance();
    }

    private static int getPersistentQoSForProcess(String processName) {
        Integer qos;
        if (TextUtils.isEmpty(processName)) {
            return -1;
        }
        synchronized (PERSISTENT_QOS_PROCESSES) {
            qos = PERSISTENT_QOS_PROCESSES.get(processName);
        }
        if (qos != null) {
            return qos.intValue();
        }
        return -1;
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        if (!QoSUtils.SUPPORT_QOS) {
            return;
        }
        QoSManager.getInstance().registerScene(4, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
        QoSManager.getInstance().unRegisterScene(4, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (pw != null) {
            pw.println("ANR Opt Scene Information:");
            pw.println();
            synchronized (sLock) {
                if (!sProcessOptRecords.isEmpty()) {
                    pw.println("[Process Opt Records: size=" + sProcessOptRecords.size() + "]");
                    pw.println();
                    int index = 0;
                    for (ProcessOptRecord r : sProcessOptRecords.values()) {
                        pw.println("index=" + index + ", record=" + r);
                        index++;
                    }
                } else {
                    pw.println("[No Process Opt Records]");
                }
            }
            pw.println();
            synchronized (sMonitorInputProcesses) {
                if (sMonitorInputProcesses.size() > 0) {
                    pw.println("[Monitor Input Processes: size=" + sMonitorInputProcesses.size() + "]");
                    pw.println();
                    for (int index2 = 0; index2 < sMonitorInputProcesses.size(); index2++) {
                        pw.println("index=" + index2 + ", pid=" + sMonitorInputProcesses.keyAt(index2) + ", ProcessName=" + sMonitorInputProcesses.valueAt(index2));
                    }
                } else {
                    pw.println("[No Monitor Input Processes]");
                }
            }
            pw.println();
            pw.println("sCreateCount=" + ProcessOptRecord.sCreateCount);
            pw.println("sPoolSize=" + ProcessOptRecord.sPoolSize);
            pw.println();
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
        int qos;
        if (sceneId == 4 && (qos = getPersistentQoSForProcess("com.android.systemui")) > 0 && this.mSystemUiPid > 0) {
            QoSUtils.setProcessQoS(this.mSystemUiPid, begin ? qos : 64, false);
            QoSUtils.setProcessQoS(this.mSystemUiPid, begin ? 64 : qos, true);
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }

    public void onExecService(int pid, boolean execFg, ProcessRecord processRecord, boolean begin) {
        if (!check(pid, processRecord)) {
            return;
        }
        if (begin && inHighPerformanceScene()) {
            return;
        }
        synchronized (sLock) {
            ProcessOptRecord r = sProcessOptRecords.get(Integer.valueOf(pid));
            if (begin) {
                if (r == null || !r.isExecutingService || (!r.execServiceFg && execFg)) {
                    if (r == null) {
                        r = ProcessOptRecord.obtain(pid, processRecord.uid, processRecord.processName);
                        sProcessOptRecords.put(Integer.valueOf(pid), r);
                    }
                    r.isExecutingService = true;
                    r.execServiceFg = execFg;
                    this.mScheduler.removeMessages(pid, "service");
                    Message msg = Message.obtain(this.mScheduler, pid, "service");
                    this.mScheduler.sendMessageDelayed(msg, r.execServiceFg ? VivoNetEvolve.RETRY_INTERVAL_UNIT : VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                }
            } else if (r != null) {
                r.isExecutingService = false;
                this.mScheduler.removeMessages(pid, "service");
                Message msg2 = Message.obtain(this.mScheduler, pid, "service");
                this.mScheduler.sendMessage(msg2);
            }
        }
    }

    public void onReceiveBroadcast(int pid, boolean fg, ProcessRecord processRecord, boolean begin) {
        if (!check(pid, processRecord)) {
            return;
        }
        if (begin && inHighPerformanceScene()) {
            return;
        }
        synchronized (sLock) {
            ProcessOptRecord r = sProcessOptRecords.get(Integer.valueOf(pid));
            if (begin) {
                if (r == null || !r.isReceivingBroadcast || (!r.receiveBroadcastFg && fg)) {
                    if (r == null) {
                        r = ProcessOptRecord.obtain(pid, processRecord.uid, processRecord.processName);
                        sProcessOptRecords.put(Integer.valueOf(pid), r);
                    }
                    r.isReceivingBroadcast = true;
                    r.receiveBroadcastFg = fg;
                    this.mScheduler.removeMessages(pid, TYPE_BROADCAST);
                    Message msg = Message.obtain(this.mScheduler, pid, TYPE_BROADCAST);
                    this.mScheduler.sendMessageDelayed(msg, r.receiveBroadcastFg ? 1000L : VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                }
            } else if (r != null) {
                r.isReceivingBroadcast = false;
                this.mScheduler.removeMessages(pid, TYPE_BROADCAST);
                Message msg2 = Message.obtain(this.mScheduler, pid, TYPE_BROADCAST);
                this.mScheduler.sendMessage(msg2);
            }
        }
    }

    public void onMonitorInput(int pid, String name, boolean begin) {
        String processName;
        if (!QoSUtils.SUPPORT_QOS || pid == ProcessUtils.SYSTEM_SERVER_PID || pid <= 0) {
            return;
        }
        int uid = -1;
        if (begin) {
            ProcessInfo processInfo = this.mAppManager.getProcessInfo(pid);
            processName = processInfo != null ? processInfo.mProcName : "";
            int uid2 = processInfo != null ? processInfo.mUid : -1;
            if (TextUtils.isEmpty(processName)) {
                return;
            }
            synchronized (sMonitorInputProcesses) {
                sMonitorInputProcesses.put(pid, processName);
            }
            uid = uid2;
        } else {
            synchronized (sMonitorInputProcesses) {
                processName = (String) sMonitorInputProcesses.removeReturnOld(pid);
            }
        }
        VSlog.i(this.TAG, String.format(Locale.US, "onMonitorInput: [%s, %s, %d, %s]", begin ? "monitor" : "dispose", processName, Integer.valueOf(pid), name));
        if (TextUtils.isEmpty(processName) || isSkipOptProcess(processName)) {
            return;
        }
        synchronized (sLock) {
            ProcessOptRecord r = sProcessOptRecords.get(Integer.valueOf(pid));
            if (begin) {
                if (r == null || !r.monitorInput) {
                    if (r == null) {
                        r = ProcessOptRecord.obtain(pid, uid, processName);
                        sProcessOptRecords.put(Integer.valueOf(pid), r);
                    }
                    r.monitorInput = true;
                    this.mScheduler.removeMessages(pid, TYPE_INPUT_MONITOR);
                    Message msg = Message.obtain(this.mScheduler, pid, TYPE_INPUT_MONITOR);
                    this.mScheduler.sendMessage(msg);
                }
            } else if (r != null && r.monitorInput) {
                r.monitorInput = false;
                this.mScheduler.removeMessages(pid, TYPE_INPUT_MONITOR);
                Message msg2 = Message.obtain(this.mScheduler, pid, TYPE_INPUT_MONITOR);
                this.mScheduler.sendMessage(msg2);
            }
        }
    }

    public void onProcessStart(int pid, int uid, String processName) {
        int qos;
        if (QoSUtils.SUPPORT_QOS && pid != ProcessUtils.SYSTEM_SERVER_PID && pid > 0 && (qos = getPersistentQoSForProcess(processName)) > 0) {
            QoSUtils.setProcessQoS(pid, qos, true);
            if (UserHandle.getUserId(uid) == 0 && "com.android.systemui".equals(processName)) {
                this.mSystemUiPid = pid;
            }
        }
    }

    public void onProcessDied(int pid) {
        if (!QoSUtils.SUPPORT_QOS || pid == ProcessUtils.SYSTEM_SERVER_PID || pid <= 0) {
            return;
        }
        synchronized (sLock) {
            ProcessOptRecord r = sProcessOptRecords.remove(Integer.valueOf(pid));
            if (r != null) {
                r.recycle();
                this.mScheduler.removeMessages(pid);
            }
        }
    }

    private boolean check(int pid, ProcessRecord processRecord) {
        return (!QoSUtils.SUPPORT_QOS || pid == ProcessUtils.SYSTEM_SERVER_PID || pid <= 0 || processRecord == null || isSkipOptProcess(processRecord.processName)) ? false : true;
    }

    private boolean isSkipOptProcess(String processName) {
        boolean zContains;
        if (TextUtils.isEmpty(processName)) {
            return false;
        }
        synchronized (SKIP_OPT_PROCESSES) {
            zContains = SKIP_OPT_PROCESSES.contains(processName);
        }
        return zContains;
    }

    private boolean inHighPerformanceScene() {
        return SceneStateManager.getInstance().hasState(4) || SceneStateManager.getInstance().hasState(8);
    }

    private static final class ProcessOptRecord {
        private static final int MAX_POOL_SIZE = 10;
        private static ProcessOptRecord sPool;
        private int curQoS;
        private boolean execServiceFg;
        private boolean isExecutingService;
        private boolean isReceivingBroadcast;
        private boolean monitorInput;
        private ProcessOptRecord next;
        private int pid;
        private String processName;
        private boolean receiveBroadcastFg;
        private int uid;
        private static final Object sPoolSync = new Object();
        private static int sCreateCount = 0;
        private static int sPoolSize = 0;

        private ProcessOptRecord() {
            sCreateCount++;
        }

        private static ProcessOptRecord obtain() {
            synchronized (sPoolSync) {
                if (sPool != null) {
                    ProcessOptRecord r = sPool;
                    sPool = r.next;
                    r.next = null;
                    sPoolSize--;
                    return r;
                }
                return new ProcessOptRecord();
            }
        }

        public static ProcessOptRecord obtain(int pid, int uid, String processName) {
            ProcessOptRecord r = obtain();
            r.pid = pid;
            r.uid = uid;
            r.processName = processName;
            return r;
        }

        public void recycle() {
            this.pid = 0;
            this.uid = 0;
            this.processName = null;
            this.isExecutingService = false;
            this.execServiceFg = false;
            this.isReceivingBroadcast = false;
            this.receiveBroadcastFg = false;
            this.monitorInput = false;
            this.curQoS = 0;
            synchronized (sPoolSync) {
                if (sPoolSize < 10) {
                    this.next = sPool;
                    sPool = this;
                    sPoolSize++;
                }
            }
        }

        public int computeQoS() {
            int qos = 0;
            if (this.isExecutingService) {
                if (this.execServiceFg) {
                    return 16;
                }
                qos = 64;
            }
            if (this.isReceivingBroadcast) {
                return this.receiveBroadcastFg ? 16 : 64;
            }
            if (this.monitorInput) {
                return 64;
            }
            return qos;
        }

        public String getType() {
            StringBuilder sb = new StringBuilder(30);
            if (this.isExecutingService) {
                sb.append("service(").append(this.execServiceFg ? "fg)" : "bg)");
            }
            if (this.isReceivingBroadcast) {
                if (!sb.isEmpty()) {
                    sb.append(", ");
                }
                sb.append("broadcast(").append(this.receiveBroadcastFg ? "fg)" : "bg)");
            }
            if (this.monitorInput) {
                if (!sb.isEmpty()) {
                    sb.append(", ");
                }
                sb.append("monitorInput");
            }
            if (sb.isEmpty()) {
                sb.append("none");
            }
            return sb.toString();
        }

        public int getQoSTask() {
            switch (this.curQoS) {
                case 16:
                    return 2;
                case 32:
                    return 3;
                case 64:
                    return 1;
                default:
                    return 0;
            }
        }
    }

    private final class H extends Handler {
        public H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            int pid = msg.what;
            synchronized (ANRPolicy.sLock) {
                ProcessOptRecord r = (ProcessOptRecord) ANRPolicy.sProcessOptRecords.get(Integer.valueOf(pid));
                if (r == null) {
                    return;
                }
                if (r.isExecutingService || r.isReceivingBroadcast || r.monitorInput) {
                    int qos = r.computeQoS();
                    if (r.curQoS != qos && qos > 0) {
                        int lastQoS = r.curQoS;
                        r.curQoS = qos;
                        if (QoSConfigManager.DEBUG) {
                            VSlog.d(ANRPolicy.this.TAG, String.format(Locale.US, "setQoS: enable processName[%s], pid[%d], qos[%d], type[%s]", r.processName, Integer.valueOf(pid), Integer.valueOf(r.getQoSTask()), r.getType()));
                        }
                        QoSUtils.setProcessQoS(pid, qos, true);
                        if (lastQoS > 0) {
                            QoSUtils.setProcessQoS(pid, lastQoS, false);
                        }
                    }
                } else {
                    ANRPolicy.sProcessOptRecords.remove(Integer.valueOf(pid));
                    if (r.curQoS > 0) {
                        if (QoSConfigManager.DEBUG) {
                            VSlog.d(ANRPolicy.this.TAG, String.format(Locale.US, "setQoS: disable processName[%s], pid[%d], qos[%d], type[%s]", r.processName, Integer.valueOf(pid), Integer.valueOf(r.getQoSTask()), r.getType()));
                        }
                        QoSUtils.setProcessQoS(pid, r.curQoS, false);
                    }
                    r.recycle();
                }
            }
        }
    }
}
