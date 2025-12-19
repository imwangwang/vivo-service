package com.vivo.services.qos.policy.list;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.Trace;
import android.text.TextUtils;
import android.util.ArraySet;
import com.android.server.ThreadPriorityBooster;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.config.QoSConfigConstants;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.util.DeviceUtils;
import com.vivo.services.qos.util.FileUtils;
import com.vivo.services.qos.util.ProcessUtils;
import com.vivo.services.qos.util.QoSUtils;
import com.vivo.services.qos.util.RTUtils;
import com.vivo.services.rms.Platform;
import com.vivo.services.rms.util.JniTool;
import java.io.File;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class CPUAffinityPolicy extends BasePolicy implements ISceneListener {
    private static final boolean SUPPORT_PLATFORM_INPUT;
    private boolean isSettingRT;
    private String mKswapdLimitValue;
    private final Runnable mUpdateCpuAffinityTimeoutRunnable;
    private static final String CLONE_BOOST_PATH = "sys/rsc/clone_boost";
    private static final boolean CLONE_BOOST_SUPPORTED = new File(CLONE_BOOST_PATH).exists();
    private static final AtomicBoolean sIsBootCompleted = new AtomicBoolean();
    private static final boolean AFFINITY_PATH_SUPPORTED = new File(QoSConstants.RT_AFFINITY_PATH).exists();

    static {
        ArraySet<String> platforms = new ArraySet<>();
        platforms.add("SM8650");
        platforms.add("MTK6989");
        SUPPORT_PLATFORM_INPUT = platforms.contains(DeviceUtils.getPlatform());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() {
        updateAppStartCpuAffinityState(false);
    }

    public CPUAffinityPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
        this.mKswapdLimitValue = "3f";
        this.mUpdateCpuAffinityTimeoutRunnable = new Runnable() { // from class: com.vivo.services.qos.policy.list.CPUAffinityPolicy$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$new$0();
            }
        };
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        QoSManager.getInstance().registerScene(1, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
        QoSManager.getInstance().unRegisterScene(1, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (args.length >= 2 && "--setKswapdLimit".equals(args[0])) {
            this.mKswapdLimitValue = args[1];
            VSlog.d(this.TAG, "dump to set mKswapdLimitValue =" + this.mKswapdLimitValue);
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int i, int i2, int i3, boolean z, int i4, int i5, int i6, String str, String str2, String str3, int i7, String str4, long j) {
        if (i == 1) {
            if (i7 == 1 || i7 == 3) {
                if (!z) {
                    this.mScheduler.removeCallbacks(this.mUpdateCpuAffinityTimeoutRunnable);
                    updateAppStartCpuAffinityState(false);
                    return;
                } else {
                    updateAppStartCpuAffinityState(true);
                    this.mScheduler.postDelayed(this.mUpdateCpuAffinityTimeoutRunnable, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                    return;
                }
            }
            if (i7 == 4 && DeviceUtils.isQCOM()) {
                setCpuAffinity(String.format(Locale.US, "%d %s 1 %d", Integer.valueOf(z ? 1 : 0), FileUtils.CPU_SUPPER_STATUS, Integer.valueOf(z ? i5 : -1)), z, 500L);
            }
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }

    public void bootCompleted() {
        if (!sIsBootCompleted.get()) {
            sIsBootCompleted.set(true);
            if (QoSConfigManager.sUIBoostToPrimeEnable) {
                this.mScheduler.postDelayed(new Runnable() { // from class: com.vivo.services.qos.policy.list.CPUAffinityPolicy$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.setAffinityAndRTInBootPhase();
                    }
                }, VivoNetEvolve.RETRY_INTERVAL_UNIT);
            }
        }
    }

    public void setAffinityAndRTInStartInner(int tid, boolean start) {
        VSlog.d(this.TAG, "setAffinityAndRTInStartInner start =" + start + " tid = " + tid);
        RTUtils.setThreadRT(start, 6, 2, 1500, ProcessUtils.SYSTEM_SERVER_PID, tid);
        ThreadPriorityBooster.setSvpThread(tid, 3, start);
    }

    public void setThreadRT(boolean set, int type, int timeout, int pid, int tid) {
        try {
            try {
            } catch (Exception e) {
                e = e;
            } catch (Throwable th) {
                th = th;
            }
            if (!QoSConfigManager.sSetThreadRTSupport) {
                VSlog.d(this.TAG, "not support setThreadRT");
                Trace.traceEnd(64L);
                return;
            }
            if (!CLONE_BOOST_SUPPORTED) {
                try {
                    VSlog.d(this.TAG, "CLONE_BOOST_SUPPORTED not support");
                } catch (Exception e2) {
                    e = e2;
                    VSlog.d(this.TAG, "setThreadRT error !!" + e);
                    Trace.traceEnd(64L);
                } catch (Throwable th2) {
                    th = th2;
                    Trace.traceEnd(64L);
                    throw th;
                }
                Trace.traceEnd(64L);
            }
            if (set && this.isSettingRT) {
                VSlog.d(this.TAG, "is settingRT,not allow set another");
                Trace.traceEnd(64L);
                return;
            }
            if (!set && !this.isSettingRT) {
                VSlog.d(this.TAG, "is cancel,not allow cancel again");
                Trace.traceEnd(64L);
                return;
            }
            this.isSettingRT = set;
            if (tid > 0) {
                Trace.traceBegin(64L, "getSharePreference wait: setRT realTid = " + tid);
                RTUtils.setThreadRT(set, 6, 2, timeout, pid, tid);
            } else {
                String cloneBoost = JniTool.readFile(CLONE_BOOST_PATH);
                if (!TextUtils.isEmpty(cloneBoost)) {
                    String[] data = cloneBoost.split(" ");
                    int clonePid = Integer.parseInt(data[0].trim());
                    String cloneTid = data[1].replace("\n", "");
                    int tid2 = Integer.parseInt(cloneTid.trim());
                    try {
                        Trace.traceBegin(64L, "getHandler wait: setRT realTid = " + tid2);
                        if (clonePid == pid) {
                            try {
                                RTUtils.setThreadRT(set, 6, 2, timeout, pid, tid2);
                            } catch (Exception e3) {
                                e = e3;
                                VSlog.d(this.TAG, "setThreadRT error !!" + e);
                                Trace.traceEnd(64L);
                            }
                        }
                    } catch (Exception e4) {
                        e = e4;
                    } catch (Throwable th3) {
                        th = th3;
                        Trace.traceEnd(64L);
                        throw th;
                    }
                }
            }
            Trace.traceEnd(64L);
            Trace.traceEnd(64L);
        } catch (Throwable th4) {
            th = th4;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setAffinityAndRTInBootPhase() {
        if (SUPPORT_PLATFORM_INPUT) {
            int[] bigCoreData = Platform.getBigCore();
            int pid = -1;
            if (bigCoreData != null) {
                int inputDispatcherPid = ProcessUtils.getTidForComm(ProcessUtils.SYSTEM_SERVER_PID, "InputDispatcher");
                int InputReaderPid = ProcessUtils.getTidForComm(ProcessUtils.SYSTEM_SERVER_PID, "InputReader");
                if (inputDispatcherPid > 0) {
                    JniTool.setAffinity(inputDispatcherPid, bigCoreData[0], bigCoreData[1]);
                }
                if (InputReaderPid > 0) {
                    JniTool.setAffinity(InputReaderPid, bigCoreData[0], bigCoreData[1]);
                }
                if (QoSUtils.SUPPORT_QOS) {
                    QoSConfigManager.QoSProcess qoSProcess = QoSConfigManager.getInstance().getQoSProcess(QoSConfigConstants.TAG_DISPLAY_ALLOCATOR);
                    if (qoSProcess != null) {
                        pid = QoSConfigManager.getInstance().getPidForQoSProcess(qoSProcess);
                    }
                    if (pid > 0) {
                        QoSUtils.setProcessQoS(pid, 1, true);
                        JniTool.setAffinity(pid, bigCoreData[0], bigCoreData[1]);
                    }
                }
                List<Integer> threads = null;
                if (!QoSUtils.SUPPORT_QOS) {
                    pid = ProcessUtils.getPidForQoSProcess(QoSConfigConstants.CMDLINE_PREFIX_VIVONRT_SERVER, null, false);
                } else {
                    QoSConfigManager.QoSProcess qoSProcess2 = QoSConfigManager.getInstance().getQoSProcess(QoSConstants.PROCESS_NAME_VIVONRT_SERVICE);
                    if (qoSProcess2 != null) {
                        pid = QoSConfigManager.getInstance().getPidForQoSProcess(qoSProcess2);
                    }
                }
                if (pid > 0) {
                    threads = ProcessUtils.getAllTidInProcess(pid);
                }
                if (threads != null) {
                    for (int i = 0; i < threads.size(); i++) {
                        int pid2 = threads.get(i).intValue();
                        if (pid2 > 0) {
                            JniTool.setAffinity(pid2, bigCoreData[0], bigCoreData[1]);
                        }
                    }
                }
            }
        }
    }

    private void updateAppStartCpuAffinityState(boolean start) {
        try {
            if (QoSConfigManager.DEBUG) {
                VSlog.d(this.TAG, "setKswapdLimit, mKswapdLimitValue = " + this.mKswapdLimitValue + " start = " + start);
            }
            QoSUtils.setKswapdLimit(start, this.mKswapdLimitValue);
        } catch (Exception e) {
        }
    }

    private void setCpuAffinity(String value, boolean enable, long timeout) {
        VSlog.d(this.TAG, "setCpuAffinity: support=" + AFFINITY_PATH_SUPPORTED + " value=" + value + " enable=" + enable);
        if (AFFINITY_PATH_SUPPORTED) {
            if (!enable) {
                if (this.mScheduler.hasMessages(1)) {
                    this.mScheduler.removeMessages(1);
                }
                resetCpuAffinity(value);
            } else {
                Trace.traceBegin(64L, "setCpuAffinity:" + enable);
                JniTool.writeFile(QoSConstants.RT_AFFINITY_PATH, value);
                Trace.traceEnd(64L);
                this.mScheduler.sendMessageDelayed(this.mScheduler.obtainMessage(1, value), timeout);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void resetCpuAffinity(String value) {
        VSlog.d(this.TAG, "resetCpuAffinity: support=" + AFFINITY_PATH_SUPPORTED + " value=" + value);
        if (AFFINITY_PATH_SUPPORTED) {
            Trace.traceBegin(64L, "resetCpuAffinity:false");
            JniTool.writeFile(QoSConstants.RT_AFFINITY_PATH, value);
            Trace.traceEnd(64L);
        }
    }

    private final class H extends Handler {
        private static final int MSG_RESET_AFFINITY = 1;

        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            int what = msg.what;
            if (what == 1) {
                CPUAffinityPolicy.this.resetCpuAffinity((String) msg.obj);
            }
        }
    }
}
