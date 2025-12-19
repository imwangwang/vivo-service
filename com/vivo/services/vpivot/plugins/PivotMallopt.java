package com.vivo.services.vpivot.plugins;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import com.android.server.am.ActivityManagerService;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.common.utils.VLog;
import com.vivo.services.vpivot.plugins.PivotMediaManager;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

/* loaded from: classes.dex */
public class PivotMallopt {
    private static final int MSG_DO_VSCUDO_BACKGROUND = 11;
    private static final int MSG_DO_VSCUDO_FORGROUND = 12;
    private static final String TAG = PivotMallopt.class.getSimpleName();
    private static final long VSCUDO_INVISIBLE_DELAYED = 5000;
    private static volatile PivotMallopt mInstance;
    private ActivityManagerService mAms;
    private Context mContext;
    private Handler mHandler;
    private HashMap<Integer, PivotProcessState> mProcessMap;

    private PivotMallopt() {
    }

    public static PivotMallopt getInstance() {
        if (mInstance == null) {
            synchronized (PivotMallopt.class) {
                if (mInstance == null) {
                    mInstance = new PivotMallopt();
                }
            }
        }
        return mInstance;
    }

    public void initialize(Context context, ActivityManagerService ams, Looper looper) {
        this.mContext = context;
        this.mAms = ams;
        malloptReady();
        this.mHandler = new Handler(looper) { // from class: com.vivo.services.vpivot.plugins.PivotMallopt.1
            @Override // android.os.Handler
            public void handleMessage(Message msg) {
                switch (msg.what) {
                    case 11:
                        int pid = msg.arg1;
                        PivotMallopt.this.doVscudo(pid, false);
                        break;
                    case 12:
                        PivotMallopt.this.doVscudo(msg.arg1, true);
                        break;
                }
            }
        };
    }

    private void malloptReady() {
        this.mProcessMap = new HashMap<>();
        String pdName = SystemProperties.get(LcmProperty.VIVO_PRODUCT_MODEL_BBK, "unknown");
        List<String> listPdName = Arrays.asList(PivotConstant.MEDIA_MALLOPT_PD_NAME);
        if (pdName != null && listPdName != null && listPdName.contains(pdName)) {
            PivotMediaManager.getInstance().initialize(this.mContext);
            PivotMediaManager.getInstance().setMusicPlayingListener(new PivotMediaManager.MusicPlayingListener() { // from class: com.vivo.services.vpivot.plugins.PivotMallopt.2
                @Override // com.vivo.services.vpivot.plugins.PivotMediaManager.MusicPlayingListener
                public void onChanged(int pid, boolean isPlaying) {
                    PivotProcessState pivotProcessState;
                    if (!PivotMallopt.this.mProcessMap.containsKey(Integer.valueOf(pid)) || (pivotProcessState = (PivotProcessState) PivotMallopt.this.mProcessMap.get(Integer.valueOf(pid))) == null) {
                        return;
                    }
                    pivotProcessState.setIsMusicPlaying(isPlaying);
                    if (pivotProcessState.getIsForeground()) {
                        return;
                    }
                    if (isPlaying) {
                        PivotMallopt.this.mHandler.removeEqualMessages(11, pivotProcessState.getProcessName());
                        Message msg = PivotMallopt.this.mHandler.obtainMessage(12);
                        msg.arg1 = pid;
                        PivotMallopt.this.mHandler.sendMessage(msg);
                        return;
                    }
                    Message msg2 = PivotMallopt.this.mHandler.obtainMessage(11, pivotProcessState.getProcessName());
                    msg2.arg1 = pid;
                    PivotMallopt.this.mHandler.sendMessageDelayed(msg2, 5000L);
                }
            });
        }
    }

    public void doVscudo(int pid, boolean foreground) {
        PivotProcessState pivotProcessState = this.mProcessMap.get(Integer.valueOf(pid));
        if (pivotProcessState == null) {
            return;
        }
        boolean isMalloptFore = pivotProcessState.getIsMalloptFore();
        if (foreground && !isMalloptFore) {
            doVivoMalloptByPid(pid, -198, 0);
            pivotProcessState.setIsMalloptFore(foreground);
        } else if (!foreground && isMalloptFore) {
            doVivoMalloptByPid(pid, -198, 1);
            pivotProcessState.setIsMalloptFore(foreground);
        }
    }

    public void doVivoMalloptByPid(int pid, int opt, int value) {
        try {
            this.mAms.setVivoMalloptByPid(pid, opt, value);
        } catch (Exception e) {
            VLog.e(TAG, "doVivoMalloptByPid error" + e.getMessage());
        }
    }

    public void onActivitiesChanged(int pid, boolean foreground, String processName) {
        PivotProcessState pivotProcessState;
        if (processName == null || pid < 1) {
            return;
        }
        if (!this.mProcessMap.containsKey(Integer.valueOf(pid))) {
            pivotProcessState = new PivotProcessState(processName);
            this.mProcessMap.put(Integer.valueOf(pid), pivotProcessState);
        } else {
            pivotProcessState = this.mProcessMap.get(Integer.valueOf(pid));
        }
        if (pivotProcessState == null) {
            return;
        }
        pivotProcessState.setIsForeground(foreground);
        if (pivotProcessState.getIsMusicPlaying()) {
            return;
        }
        if (foreground) {
            this.mHandler.removeEqualMessages(11, processName);
            Message msg = this.mHandler.obtainMessage(12);
            msg.arg1 = pid;
            this.mHandler.sendMessage(msg);
            return;
        }
        Message msg2 = this.mHandler.obtainMessage(11, processName);
        msg2.arg1 = pid;
        this.mHandler.sendMessageDelayed(msg2, 5000L);
    }

    public void doRemoveMap(int pid, String processName) {
        if (processName == null || pid < 1) {
            return;
        }
        this.mHandler.removeEqualMessages(11, processName);
        this.mProcessMap.remove(Integer.valueOf(pid));
    }

    class PivotProcessState {
        private String mProcessName;
        private boolean mIsMalloptFore = false;
        private boolean mIsForeground = false;
        private boolean mIsMusicPlaying = false;

        public PivotProcessState(String processName) {
            this.mProcessName = processName;
        }

        public String getProcessName() {
            return this.mProcessName;
        }

        public boolean getIsForeground() {
            return this.mIsForeground;
        }

        public boolean getIsMusicPlaying() {
            return this.mIsMusicPlaying;
        }

        public boolean getIsMalloptFore() {
            return this.mIsMalloptFore;
        }

        public void setIsForeground(boolean foreground) {
            this.mIsForeground = foreground;
        }

        public void setIsMalloptFore(boolean malloptFore) {
            this.mIsMalloptFore = malloptFore;
        }

        public void setIsMusicPlaying(boolean playing) {
            this.mIsMusicPlaying = playing;
        }
    }
}
