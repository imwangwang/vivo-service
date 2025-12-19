package com.vivo.services.qos.policy.list;

import android.app.IApplicationThread;
import android.content.Context;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;
import android.os.Trace;
import android.text.TextUtils;
import android.util.ArraySet;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.util.QoSUtils;
import com.vivo.services.rms.Platform;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.util.JniTool;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Iterator;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class MultiWindowPolicy extends BasePolicy implements ISceneListener, ProcessInfo.StateChangeListener {
    private static final String BUNDLE_KEY_MULTI_WINDOW_VIDEO_POLICY_ENABLED = "multiWindowVideoPolicyEnabled";
    private static final int SCENE_ID_MULTI_WINDOW_VIDEO = 1;
    private static final int VISIBLE_MASKS = 8;
    private static final ArraySet<Integer> mMultiWindowVideoPid = new ArraySet<>();
    private static final ArraySet<Integer> mMultiWindowVisPid = new ArraySet<>();
    private static final Object sLock = new Object();
    private final ArrayList<String> mGameList;

    public MultiWindowPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
        this.mGameList = new ArrayList<String>() { // from class: com.vivo.services.qos.policy.list.MultiWindowPolicy.1
            {
                add("com.jingdong.app.mall");
                add(PivotConstant.PKG_TAOBAO);
                add("com.taobao.live");
                add("com.xunmeng.pinduoduo");
                add(PivotConstant.PKG_DOUYIN);
            }
        };
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        QoSManager.getInstance().registerScene(5, this);
        QoSManager.getInstance().registerScene(7, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
        QoSManager.getInstance().unRegisterScene(5, this);
        QoSManager.getInstance().unRegisterScene(7, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        pw.println("MultiWindowPolicy  Information:");
        synchronized (sLock) {
            pw.println("mMultiWindowVideoPid=" + mMultiWindowVideoPid);
            pw.println("mMultiWindowVisPid=" + mMultiWindowVisPid);
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) throws Throwable {
        if (!TextUtils.isEmpty(pkgName) && this.mGameList.contains(pkgName)) {
            if (sceneId == 7) {
                ProcessInfo pi = AppManager.getInstance().getProcessInfo(uid, pkgName);
                if (pi != null) {
                    if (begin) {
                        if (!pi.isVisible()) {
                            return;
                        }
                        synchronized (sLock) {
                            mMultiWindowVideoPid.add(Integer.valueOf(pi.mPid));
                            if (mMultiWindowVisPid.size() >= 3) {
                                sendVideoStateToProcess(true, pi);
                            }
                        }
                    } else {
                        synchronized (sLock) {
                            mMultiWindowVideoPid.remove(Integer.valueOf(pi.mPid));
                            if (mMultiWindowVisPid.size() >= 3) {
                                sendVideoStateToProcess(false, pi);
                            }
                        }
                    }
                }
                return;
            }
            if (sceneId == 5) {
                synchronized (sLock) {
                    try {
                        try {
                            int oldCount = mMultiWindowVisPid.size();
                            ProcessInfo pi2 = AppManager.getInstance().getProcessInfo(pid);
                            if (pi2 == null) {
                                return;
                            }
                            if (begin) {
                                if (!mMultiWindowVisPid.contains(Integer.valueOf(pid))) {
                                    pi2.addStateChangedListener(this);
                                }
                                mMultiWindowVisPid.add(Integer.valueOf(pid));
                                if (oldCount == 2 && mMultiWindowVisPid.size() == 3) {
                                    Iterator<Integer> it = mMultiWindowVideoPid.iterator();
                                    while (it.hasNext()) {
                                        int videoPid = it.next().intValue();
                                        ProcessInfo videoPi = AppManager.getInstance().getProcessInfo(videoPid);
                                        if (videoPi != null) {
                                            sendVideoStateToProcess(true, videoPi);
                                        }
                                    }
                                    setMultiWindowsCpuPolicy(true);
                                }
                            } else {
                                pi2.removeStateChangedListener(this);
                                mMultiWindowVisPid.remove(Integer.valueOf(pid));
                                if (oldCount == 3 && mMultiWindowVisPid.size() == 2) {
                                    Iterator<Integer> it2 = mMultiWindowVideoPid.iterator();
                                    while (it2.hasNext()) {
                                        int videoPid2 = it2.next().intValue();
                                        ProcessInfo videoPi2 = AppManager.getInstance().getProcessInfo(videoPid2);
                                        if (videoPi2 != null) {
                                            sendVideoStateToProcess(false, videoPi2);
                                        }
                                    }
                                    setMultiWindowsCpuPolicy(false);
                                }
                            }
                        } catch (Throwable th) {
                            th = th;
                            throw th;
                        }
                    } catch (Throwable th2) {
                        th = th2;
                        throw th;
                    }
                }
            }
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }

    @Override // com.vivo.services.rms.ProcessInfo.StateChangeListener
    public void onStateChanged(final int state, boolean hasState, final ProcessInfo processInfo) {
        this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.policy.list.MultiWindowPolicy$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$onStateChanged$0(state, processInfo);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onStateChanged$0(int state, ProcessInfo processInfo) {
        if ((state & 8) == 0) {
            return;
        }
        if (!processInfo.isVisible()) {
            synchronized (sLock) {
                int oldCount = mMultiWindowVisPid.size();
                mMultiWindowVisPid.remove(Integer.valueOf(processInfo.mPid));
                if (oldCount == 3) {
                    Iterator<Integer> it = mMultiWindowVideoPid.iterator();
                    while (it.hasNext()) {
                        int videoPid = it.next().intValue();
                        ProcessInfo videoPi = AppManager.getInstance().getProcessInfo(videoPid);
                        if (videoPi != null) {
                            sendVideoStateToProcess(false, videoPi);
                        }
                    }
                    setMultiWindowsCpuPolicy(false);
                }
            }
        }
        processInfo.removeStateChangedListener(this);
    }

    public void onProcessDied(ProcessInfo pi) {
        synchronized (sLock) {
            if (mMultiWindowVideoPid.contains(Integer.valueOf(pi.mPid))) {
                mMultiWindowVideoPid.remove(Integer.valueOf(pi.mPid));
                notifyMultiWindowToKernel(false, pi);
            }
            int oldCount = mMultiWindowVisPid.size();
            if (mMultiWindowVisPid.contains(Integer.valueOf(pi.mPid))) {
                mMultiWindowVisPid.remove(Integer.valueOf(pi.mPid));
                pi.removeStateChangedListener(this);
            }
            if (oldCount == 3 && mMultiWindowVisPid.size() == 2) {
                setMultiWindowsCpuPolicy(false);
            }
        }
    }

    private void setMultiWindowsCpuPolicy(boolean start) {
        VSlog.d(this.TAG, "setMultiWindowsCpuPolicy " + start);
        int[] bigCoreData = Platform.getBigCore();
        if (bigCoreData != null) {
            if (start) {
                JniTool.writeFile("/dev/cpuset/foreground/cpus", "0-" + bigCoreData[1]);
                QoSUtils.setKswapdLimit(true, bigCoreData[1] == 6 ? "7f" : "3f");
            } else {
                JniTool.writeFile("/dev/cpuset/foreground/cpus", "0-7");
                QoSUtils.setKswapdLimit(false, "0");
            }
        }
    }

    private void sendVideoStateToProcess(boolean start, ProcessInfo pi) {
        IBinder remote;
        if (SlidePolicy.SUPPORT_SCENE_NOTIFY) {
            VSlog.d(this.TAG, "sendVideoStateToProcess " + pi.mProcName + " start=" + start);
            notifyMultiWindowToKernel(start, pi);
            Bundle settings = new Bundle();
            settings.putBoolean(BUNDLE_KEY_MULTI_WINDOW_VIDEO_POLICY_ENABLED, start);
            IApplicationThread thread = pi.mParent.mThread;
            if (thread != null && (remote = thread.asBinder()) != null) {
                Parcel data = Parcel.obtain();
                try {
                    data.writeBundle(settings);
                    remote.transact(20240605, data, null, 1);
                } catch (Exception e) {
                } catch (Throwable th) {
                    data.recycle();
                    throw th;
                }
                data.recycle();
            }
        }
    }

    private void notifyMultiWindowToKernel(boolean start, ProcessInfo pi) {
        if (SlidePolicy.SUPPORT_SCENE_NOTIFY) {
            int renderThreadTid = pi.mParent != null ? pi.mParent.getRenderThreadTid() : -1;
            Trace.traceBegin(64L, "MultiWindowPolicy pid=" + pi.mPid + " start=" + start);
            JniTool.notifyScene(1, pi.mPid, renderThreadTid, start ? 1 : 2, -1, -1, -1, -1, -1, -1L, -1);
            Trace.traceEnd(64L);
        }
    }
}
