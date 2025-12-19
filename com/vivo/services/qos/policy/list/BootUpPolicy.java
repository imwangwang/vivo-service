package com.vivo.services.qos.policy.list;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Process;
import android.os.SystemClock;
import android.util.ArrayMap;
import com.android.internal.os.PerfHintThread;
import com.android.internal.os.UIBoostThread;
import com.android.internal.policy.AttributeCache;
import com.android.server.ThreadPriorityBooster;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.vivo.services.freezer.FreezerManager;
import com.vivo.services.qos.QoSCoreThread;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.util.ProcessUtils;
import com.vivo.services.qos.util.QoSUtils;
import com.vivo.services.qos.util.RTUtils;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class BootUpPolicy extends BasePolicy {
    private static final int FLAGS = 786432;
    private static final long THIRTY_MIM = 1800000;
    private long mLastCheckTime;
    private static final AtomicBoolean sIsBootCompleted = new AtomicBoolean();
    private static final Intent LAUNCHER_INTENT = new Intent("android.intent.action.MAIN", (Uri) null).addCategory("android.intent.category.LAUNCHER");
    private static final ArrayList<String> sSystemThread = new ArrayList<String>() { // from class: com.vivo.services.qos.policy.list.BootUpPolicy.1
        {
            add("HeapTaskDaemon");
            add("quick_frozen");
            add("SceneFreezer");
            add(FreezerManager.TAG);
            add("vivo.PerfThread");
        }
    };

    public BootUpPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
        this.mLastCheckTime = 0L;
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
    }

    public void systemReady() {
        UIBoostThread.get().systemReady(this.mContext);
    }

    public void bootCompleted() {
        if (!sIsBootCompleted.get()) {
            sIsBootCompleted.set(true);
            this.mScheduler.postDelayed(new Runnable() { // from class: com.vivo.services.qos.policy.list.BootUpPolicy$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$bootCompleted$1();
                }
            }, VivoNetEvolve.RETRY_INTERVAL_UNIT);
            this.mScheduler.postDelayed(new Runnable() { // from class: com.vivo.services.qos.policy.list.BootUpPolicy$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.notePreloadAppRes();
                }
            }, 60000L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$bootCompleted$1() {
        RTUtils.setThreadRT(true, 7, 2, 0, Process.myPid(), QoSCoreThread.getInstance().getQoSThreadTid());
        QoSUtils.setEnableQoS(true);
        QoSUtils.setQoSNative(1, 160, 1, 1);
        ArrayMap<String, Integer> tidMap = ProcessUtils.getTidListForThread(Process.myPid(), sSystemThread);
        if (!tidMap.isEmpty()) {
            Integer threadTid = tidMap.get("HeapTaskDaemon");
            if (threadTid != null) {
                VSlog.i(this.TAG, "setBootUpQos: HeapTaskDaemon = " + threadTid);
                QoSUtils.setThreadQoS(threadTid.intValue(), 160, true);
            }
            Integer threadTid2 = tidMap.get("quick_frozen");
            if (threadTid2 != null) {
                VSlog.i(this.TAG, "setBootUpQos: quick_frozen = " + threadTid2);
                QoSUtils.setThreadQoS(threadTid2.intValue(), 32, true);
                ThreadPriorityBooster.setQuickFrozenThreadId(threadTid2.intValue());
            }
            Integer threadTid3 = tidMap.get("SceneFreezer");
            if (threadTid3 != null) {
                VSlog.i(this.TAG, "setBootUpQos: SceneFreezer = " + threadTid3);
                QoSUtils.setThreadQoS(threadTid3.intValue(), 32, true);
                ThreadPriorityBooster.setSceneFreezerThreadId(threadTid3.intValue());
            }
            Integer threadTid4 = tidMap.get(FreezerManager.TAG);
            if (threadTid4 != null) {
                VSlog.i(this.TAG, "setBootUpQos: FreezerManager = " + threadTid4);
                QoSUtils.setThreadQoS(threadTid4.intValue(), 32, true);
                ThreadPriorityBooster.setFreezerManagerThreadId(threadTid4.intValue());
            }
            Integer threadTid5 = tidMap.get("vivo.PerfThread");
            if (threadTid5 != null) {
                VSlog.i(this.TAG, "setBootUpQos: vivo.PerfThread = " + threadTid5);
                QoSUtils.setThreadQoS(threadTid5.intValue(), 32, true);
                ThreadPriorityBooster.setVivoPerfThreadId(threadTid5.intValue());
            }
        }
        PerfHintThread.getHandler().post(new Runnable() { // from class: com.vivo.services.qos.policy.list.BootUpPolicy$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$bootCompleted$0();
            }
        });
        ArrayList<QoSConfigManager.SceneQoSTag> tags = QoSConfigManager.getSceneQoSTagList(15);
        Iterator<QoSConfigManager.SceneQoSTag> it = tags.iterator();
        while (it.hasNext()) {
            QoSConfigManager.SceneQoSTag tag = it.next();
            if (tag.mPid > 0 && tag.mQoSLevel > 0) {
                VSlog.i(this.TAG, "setBootUpQos: tagName=" + tag.mTagName);
                QoSUtils.setProcessQoS(tag.mPid, tag.mQoSLevel, true);
            }
        }
        setSurfaceFlingerQoS();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$bootCompleted$0() {
        VSlog.i(this.TAG, "setSVP PerfHintThread=" + Process.myTid());
        ThreadPriorityBooster.setSvpThread(Process.myTid(), 3, true);
    }

    public void noteScreenState(int newState) {
        if (!QoSUtils.SUPPORT_QOS || newState == 2) {
            return;
        }
        long nowTime = SystemClock.elapsedRealtime();
        if (nowTime - this.mLastCheckTime < THIRTY_MIM) {
            return;
        }
        this.mLastCheckTime = nowTime;
        QoSConfigManager.getInstance().checkBootUpProcessStatus();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notePreloadAppRes() {
        try {
            PackageManager pm = this.mContext.getPackageManager();
            final List<ResolveInfo> resolveInfo = pm.queryIntentActivities(LAUNCHER_INTENT, FLAGS);
            if (resolveInfo.isEmpty()) {
                VSlog.w(this.TAG, "queryIntentActivities is invalid");
                return;
            }
            if (resolveInfo.size() > 20) {
                List<ResolveInfo> subList = resolveInfo.subList(0, 20);
                AttributeCache.instance().preloadAppRes(subList);
                resolveInfo.removeAll(subList);
                this.mScheduler.postDelayed(new Runnable() { // from class: com.vivo.services.qos.policy.list.BootUpPolicy$$ExternalSyntheticLambda4
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$notePreloadAppRes$2(resolveInfo);
                    }
                }, 20000L);
                return;
            }
            AttributeCache.instance().preloadAppRes(resolveInfo);
        } catch (Exception e) {
            VSlog.e(this.TAG, "notePreloadAppRes failed!!!", e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: notePreloadAppRes, reason: merged with bridge method [inline-methods] and merged with bridge method [inline-methods] */
    public void lambda$notePreloadAppRes$3(final List<ResolveInfo> leftList) {
        if (leftList == null) {
            return;
        }
        try {
            if (leftList.isEmpty()) {
                return;
            }
            if (leftList.size() > 20) {
                List<ResolveInfo> subList = leftList.subList(0, 20);
                AttributeCache.instance().preloadAppRes(subList);
                leftList.removeAll(subList);
                this.mScheduler.postDelayed(new Runnable() { // from class: com.vivo.services.qos.policy.list.BootUpPolicy$$ExternalSyntheticLambda2
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$notePreloadAppRes$3(leftList);
                    }
                }, 20000L);
            } else {
                AttributeCache.instance().preloadAppRes(leftList);
            }
        } catch (Exception e) {
            VSlog.e(this.TAG, "notePreloadAppRes failed!!!", e);
        }
    }

    private void setSurfaceFlingerQoS() {
        int surfaceFlingerPid = -1;
        QoSConfigManager.QoSProcess qoSProcess = QoSConfigManager.getInstance().getQoSProcess("surfaceflinger");
        if (qoSProcess != null) {
            surfaceFlingerPid = QoSConfigManager.getInstance().getPidForQoSProcess(qoSProcess);
        }
        if (surfaceFlingerPid > 0) {
            ThreadPriorityBooster.setSvpThread(surfaceFlingerPid, 3, true);
            int bckgrndExecHpTid = ProcessUtils.getTidForComm(surfaceFlingerPid, "BckgrndExec HP");
            if (bckgrndExecHpTid > 0) {
                ThreadPriorityBooster.setSvpThread(bckgrndExecHpTid, 3, true);
            }
            VSlog.d(this.TAG, "setSurfaceFlingerQoS surfaceFlingerPid = " + surfaceFlingerPid + " bckgrndExecHpTid = " + bckgrndExecHpTid);
        }
    }

    private void setkcompactdRt() {
        int compactd0Pid = -1;
        QoSConfigManager.QoSProcess qoSProcess = QoSConfigManager.getInstance().getQoSKernelProcess("kcompactd0");
        if (qoSProcess != null) {
            compactd0Pid = qoSProcess.mPid;
            VSlog.d(this.TAG, "compactd0Pid: " + compactd0Pid);
        }
        if (compactd0Pid > 0) {
            VSlog.d(this.TAG, "compactd0Pid: setRT" + compactd0Pid);
            RTUtils.setThreadRT(true, 7, 2, 0, compactd0Pid, compactd0Pid);
        }
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }
}
