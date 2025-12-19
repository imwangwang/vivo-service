package com.vivo.services.qos.policy;

import android.content.Context;
import android.os.Bundle;
import android.os.Trace;
import android.util.ArrayMap;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.util.DeviceUtils;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.Objects;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class GPUFreqPolicy extends BasePolicy implements ISceneListener {
    private static final int GPU_MIN_LEVEL_KEY = 1115701248;
    private static final ArrayMap<String, Integer> sMinLevelByPlatForm = new ArrayMap<>();
    private int[] GPU_PARAMS;
    private AbsVivoPerfManager mPerf;

    static {
        sMinLevelByPlatForm.put("SM8750", 9);
    }

    public GPUFreqPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        Integer level = sMinLevelByPlatForm.getOrDefault(DeviceUtils.getPlatform(), -1);
        if (level != null && level.intValue() > 0) {
            this.mPerf = ((VivoFrameworkFactory) Objects.requireNonNull(VivoFrameworkFactory.getFrameworkFactoryImpl())).getVivoPerfManager((Context) null);
            this.GPU_PARAMS = new int[]{1115701248, level.intValue()};
            QoSManager.getInstance().registerScene(3, this);
        }
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
        if (sMinLevelByPlatForm.containsKey(DeviceUtils.getPlatform())) {
            QoSManager.getInstance().unRegisterScene(3, this);
            this.mPerf = null;
            this.GPU_PARAMS = null;
        }
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
        if (sceneId == 3 && this.mPerf != null && this.GPU_PARAMS != null && this.GPU_PARAMS.length == 2 && begin) {
            try {
                String msg = "set gpu freq by animation params:" + Arrays.toString(this.GPU_PARAMS);
                VSlog.w(this.TAG, msg);
                Trace.traceBegin(64L, msg);
                this.mPerf.perfLockAcquire(30, this.GPU_PARAMS);
            } catch (Exception e) {
            } catch (Throwable th) {
                Trace.traceEnd(64L);
                throw th;
            }
            Trace.traceEnd(64L);
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }
}
