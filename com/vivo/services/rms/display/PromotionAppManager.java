package com.vivo.services.rms.display;

import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import java.util.List;

/* loaded from: classes.dex */
public class PromotionAppManager {
    public static final int APP_TYPE_GAME = 1;
    public static final int APP_TYPE_NORMAL = 0;
    public static final int PROC_STATE_FOCUS = 2;
    public static final int PROC_STATE_FRAME_PACING = 8;
    public static final int PROC_STATE_FREEFORM = 4;
    public static final int PROC_STATE_NORMAL = 0;
    public static final int PROC_STATE_SPLIT_SCREEN = 16;
    public static final int PROC_STATE_VISIBLE = 1;
    public static final String TAG = "PromotionAppManager";
    public int mFocusPid;
    public String mFocusProcName;

    private static class Instance {
        private static final PromotionAppManager INSTANCE = new PromotionAppManager();

        private Instance() {
        }
    }

    public static PromotionAppManager getInstance() {
        return Instance.INSTANCE;
    }

    private PromotionAppManager() {
        this.mFocusProcName = null;
        this.mFocusPid = -1;
    }

    public void setProcStates(ProcessInfo pi, int state, int mask) {
        if (!GlobalConfigs.isPromotionSupported()) {
            return;
        }
        SfUtils.setPromotionProcStates(pi.mPid, state, mask);
        if ((state & 2) != 0) {
            this.mFocusProcName = pi.mProcName;
            this.mFocusPid = pi.mPid;
        }
    }

    public void enterGameMode(String procName) {
        if (GlobalConfigs.isPromotionSupported()) {
            if (procName != null && procName.equals(this.mFocusProcName)) {
                SfUtils.setPromotionAppTypes(this.mFocusPid, 1);
                return;
            }
            List<ProcessInfo> list = AppManager.getInstance().getProcessInfoListForProcName(procName);
            for (ProcessInfo pi : list) {
                SfUtils.setPromotionAppTypes(pi.mPid, 1);
            }
        }
    }
}
