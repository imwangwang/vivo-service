package com.vivo.services.qos.policy.list;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import com.android.server.ThreadPriorityBooster;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.util.QoSUtils;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class CarNetPolicy extends BasePolicy {
    int mCarNetState;
    int mCarlauncherPid;
    int mCarlauncherRenderTid;
    int mCarlauncherUXThreadTid;
    int mCarlifePid;
    String mCarlifePkg;
    int mNetworkingCartouchTid;
    int mNetworkingPid;
    int mNetworkingRenderTid;
    int mNetworkingUXThreadTid;
    int mNetworkingUibcTid;

    public CarNetPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
        this.mCarNetState = 0;
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    public void onStateChanged(final boolean begin, int protocolPid, String protocolPkgName, Bundle params) {
        final ProcessInfo processInfo;
        ProcessInfo tempProc;
        ProcessInfo tempProc2;
        if (TextUtils.isEmpty(protocolPkgName) || (processInfo = AppManager.getInstance().getProcessInfo(protocolPid)) == null || !protocolPkgName.equals(processInfo.mPkgName)) {
            return;
        }
        if (begin) {
            if (!"com.vivo.car.networking".equals(protocolPkgName)) {
                if ("com.vivo.carlauncher".equals(protocolPkgName)) {
                    if (this.mCarNetState == 1) {
                        this.mCarlauncherUXThreadTid = params.getInt("UXBoostThread", -1);
                        this.mCarlauncherPid = protocolPid;
                        this.mCarlauncherRenderTid = processInfo.mParent.getRenderThreadTid();
                        VSlog.d(this.TAG, "com.vivo.carlauncher set svp  UXBoostThreadTid = " + this.mCarlauncherUXThreadTid + " uiThread =" + this.mCarlauncherPid + " renderTid= " + this.mCarlauncherRenderTid);
                        ThreadPriorityBooster.setSvpThread(this.mCarlauncherUXThreadTid, 3, begin);
                        ThreadPriorityBooster.setSvpThread(this.mCarlauncherPid, 3, begin);
                        if (this.mCarlauncherRenderTid == 0) {
                            this.mScheduler.postDelayed(new Runnable() { // from class: com.vivo.services.qos.policy.list.CarNetPolicy$$ExternalSyntheticLambda1
                                @Override // java.lang.Runnable
                                public final void run() {
                                    this.f$0.lambda$onStateChanged$1(processInfo, begin);
                                }
                            }, 500L);
                            return;
                        } else {
                            ThreadPriorityBooster.setSvpThread(this.mCarlauncherRenderTid, 3, begin);
                            return;
                        }
                    }
                    VSlog.d(this.TAG, "com.vivo.carlauncher set svp error for not connected");
                    return;
                }
                if ("com.baidu.carlife.vivo".equals(protocolPkgName) || "net.easyconn.carman.neutral.vp".equals(protocolPkgName)) {
                    QoSUtils.setQoSNative(protocolPid, 160, 1, 1);
                    return;
                }
                return;
            }
            this.mCarNetState = 1;
            this.mNetworkingPid = protocolPid;
            this.mNetworkingCartouchTid = params.getInt("cartouch", -1);
            this.mNetworkingUibcTid = params.getInt("uibc", 0);
            this.mNetworkingUXThreadTid = params.getInt("UXBoostThread", -1);
            this.mNetworkingRenderTid = processInfo.mParent.getRenderThreadTid();
            this.mCarlifePkg = params.getString("carlifePkg");
            this.mCarlifePid = params.getInt("carlifePid", 0);
            VSlog.d(this.TAG, "com.vivo.car.networking connected success  cartouchTid = " + this.mNetworkingCartouchTid + " uibcTid = " + this.mNetworkingUibcTid + " UXBoostThreadTid = " + this.mNetworkingUXThreadTid + " uiThread =" + this.mNetworkingPid + " renderTid= " + this.mNetworkingRenderTid + " carlifePkg " + this.mCarlifePkg + " mCarlifePid " + this.mCarlifePid);
            ThreadPriorityBooster.setSvpThread(this.mNetworkingCartouchTid, 3, begin);
            if (this.mNetworkingUibcTid != 0) {
                ThreadPriorityBooster.setSvpThread(this.mNetworkingUibcTid, 3, begin);
            }
            ThreadPriorityBooster.setSvpThread(this.mNetworkingUXThreadTid, 3, begin);
            ThreadPriorityBooster.setSvpThread(this.mNetworkingPid, 3, begin);
            if (this.mNetworkingRenderTid == 0) {
                this.mScheduler.postDelayed(new Runnable() { // from class: com.vivo.services.qos.policy.list.CarNetPolicy$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$onStateChanged$0(processInfo, begin);
                    }
                }, 500L);
            } else {
                ThreadPriorityBooster.setSvpThread(this.mNetworkingRenderTid, 3, begin);
            }
            if (this.mCarlifePid > 0 && this.mCarlifePkg != null && (tempProc2 = AppManager.getInstance().getProcessInfo(this.mCarlifePid)) != null && this.mCarlifePkg.equals(tempProc2.mPkgName)) {
                QoSUtils.setQoSNative(this.mCarlifePid, 160, 1, 1);
            }
            Bundle bundle = new Bundle();
            bundle.putBoolean("begin", true);
            bundle.putBoolean("begin", true);
            bundle.putInt("mNetworkingPid", this.mNetworkingPid);
            bundle.putInt("mNetworkingCartouchTid", this.mNetworkingPid);
            bundle.putInt("mNetworkingUXThreadTid", this.mNetworkingPid);
            bundle.putInt("mNetworkingPid", this.mNetworkingRenderTid);
            return;
        }
        if ("com.vivo.car.networking".equals(protocolPkgName)) {
            if (this.mCarNetState == 1) {
                this.mCarNetState = 0;
                ThreadPriorityBooster.setSvpThread(this.mNetworkingCartouchTid, 3, begin);
                ThreadPriorityBooster.setSvpThread(this.mNetworkingUibcTid, 3, begin);
                ThreadPriorityBooster.setSvpThread(this.mNetworkingUXThreadTid, 3, begin);
                ThreadPriorityBooster.setSvpThread(this.mNetworkingPid, 3, begin);
                ThreadPriorityBooster.setSvpThread(this.mNetworkingRenderTid, 3, begin);
                ThreadPriorityBooster.setSvpThread(this.mCarlauncherUXThreadTid, 3, begin);
                ThreadPriorityBooster.setSvpThread(this.mCarlauncherPid, 3, begin);
                ThreadPriorityBooster.setSvpThread(this.mCarlauncherRenderTid, 3, begin);
                if (this.mCarlifePid > 0 && this.mCarlifePkg != null && (tempProc = AppManager.getInstance().getProcessInfo(this.mCarlifePid)) != null && this.mCarlifePkg.equals(tempProc.mPkgName)) {
                    QoSUtils.setQoSNative(this.mCarlifePid, 160, 0, 1);
                    return;
                }
                return;
            }
            return;
        }
        if (("com.baidu.carlife.vivo".equals(protocolPkgName) || "net.easyconn.carman.neutral.vp".equals(protocolPkgName)) && this.mCarNetState == 1) {
            this.mCarNetState = 0;
            QoSUtils.setQoSNative(protocolPid, 160, 0, 1);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onStateChanged$0(ProcessInfo processInfo, boolean begin) {
        try {
            this.mNetworkingRenderTid = processInfo.mParent.getRenderThreadTid();
            VSlog.d(this.TAG, "com.vivo.car.networking  renderTid= " + this.mNetworkingRenderTid);
            ThreadPriorityBooster.setSvpThread(this.mNetworkingRenderTid, 3, begin);
        } catch (Exception e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onStateChanged$1(ProcessInfo processInfo, boolean begin) {
        try {
            this.mCarlauncherRenderTid = processInfo.mParent.getRenderThreadTid();
            VSlog.d(this.TAG, "com.vivo.car.networking  renderTid= " + this.mCarlauncherRenderTid);
            ThreadPriorityBooster.setSvpThread(this.mCarlauncherRenderTid, 3, begin);
        } catch (Exception e) {
        }
    }
}
