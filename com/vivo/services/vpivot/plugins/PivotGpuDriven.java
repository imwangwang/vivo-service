package com.vivo.services.vpivot.plugins;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import com.vivo.common.utils.VLog;
import com.vivo.services.vpivot.utils.PivotConfigManager;
import com.vivo.services.vpivot.utils.PivotFile;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/* loaded from: classes.dex */
public class PivotGpuDriven extends PivotBase {
    private static final int MSG_FOREGROUND_ACTIVITY_CHANGE = 4;
    private static final int MSG_GPU_DRIVEN_QOS_SCENE = 1;
    private static final int MSG_QOS_SCENE_TIMEOUT = 2;
    private static final int MSG_SCREEN_ON_OFF = 3;
    private static final int TYPE_BLACK_LIST_APP = 512;
    private static final int TYPE_SCENE_ACTIVITY = 1;
    private static final int TYPE_SCENE_ANIMAT = 4;
    private static final int TYPE_SCENE_SCROLL = 2;
    private static final int TYPE_SCENE_TIMEOUT = 256;
    private static final int TYPE_SCREEN_STATE = 1024;
    private static final int TYPE_SPLIT_SCREEN = 2048;
    private static PivotGpuDriven mInstance;
    private Handler mHandler;
    private Looper mLooper;
    private final String TAG = "VP_GDriven";
    private final int GPU_DRIVEN_SCENE_TIME_OUT = 2000;
    private final String BBK_LAUNCHER_NAME = "com.bbk.launcher2";
    private int mCurrentState = 0;
    private boolean mGpuDrivenEnable = true;
    private List<String> mBenchAppList = new ArrayList();
    private List<String> mPopupList = new ArrayList();
    private String mForePkg = "unknown";
    private boolean mExitSplitMode = false;

    public static final PivotGpuDriven getInstance() {
        if (mInstance == null) {
            synchronized (PivotGpuDriven.class) {
                if (mInstance == null) {
                    mInstance = new PivotGpuDriven();
                }
            }
        }
        return mInstance;
    }

    private PivotGpuDriven() {
        if (this.mBenchAppList.size() == 0) {
            this.mBenchAppList.add("com.antutu.ABenchMark");
            this.mBenchAppList.add("com.antutu.benchmark.full");
            this.mBenchAppList.add("com.primatelabs.geekbench");
            this.mBenchAppList.add("com.futuremark.dmandroid.application");
        }
        if (this.mPopupList.size() == 0) {
            this.mPopupList.add("com.android.permissioncontroller");
            this.mPopupList.add("com.vivo.sdkplugin");
        }
    }

    public void initialize(Context context, Looper looper) {
        File kernel_node = new File("/sys/block/zram0/gswapd/pause");
        if (!kernel_node.exists()) {
            VLog.d("VP_GDriven", "gpu_driven not supported");
        } else {
            this.mLooper = looper;
            this.mHandler = new Handler(this.mLooper) { // from class: com.vivo.services.vpivot.plugins.PivotGpuDriven.1
                @Override // android.os.Handler
                public void handleMessage(Message msg) {
                    switch (msg.what) {
                        case 1:
                            Bundle bundle = msg.getData();
                            PivotGpuDriven.this.processQosScene(bundle);
                            break;
                        case 2:
                            PivotGpuDriven.this.start_compress(256);
                            break;
                        case 3:
                            PivotGpuDriven.this.processScreenState(msg.arg1);
                            break;
                        case 4:
                            PivotGpuDriven.this.processForegroundActivityChange(msg.arg1, (String) msg.obj);
                            break;
                    }
                }
            };
        }
    }

    private boolean isSplitMode() {
        return false;
    }

    private int scene2Type(int sceneId) {
        if (sceneId == 1) {
            return 1;
        }
        if (sceneId == 2) {
            return 2;
        }
        if (sceneId == 3) {
            return 4;
        }
        return 0;
    }

    private String type2String(int type) {
        if (type == 1) {
            return "Scene_activity";
        }
        if (type == 2) {
            return "Scene_scroll";
        }
        if (type == 4) {
            return "Scene_animat";
        }
        if (type == 256) {
            return "Scene_timeout";
        }
        if (type == 512) {
            return "Scene_black_list_app";
        }
        if (type == 1024) {
            return "Scene_screen_on_off";
        }
        if (type == 2048) {
            return "Scene_split_screen";
        }
        return "unknown";
    }

    private void clearStateBit(int bit) {
        this.mCurrentState &= ~bit;
    }

    private void setStateBit(int bit) {
        this.mCurrentState |= bit;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public synchronized void start_compress(int type) {
        VLog.d("VP_GDriven", "start_compress(), type=" + Integer.toHexString(type) + " " + type2String(type) + ", state=" + Integer.toHexString(this.mCurrentState));
        if (type <= 0) {
            return;
        }
        clearStateBit(type);
        if (type == 256) {
            if ((this.mCurrentState & 255) > 0 && (this.mCurrentState & 65280) == 0) {
                VLog.d("VP_GDriven", "write_start: /sys/block/zram0/gswapd/pause 0");
                PivotFile.writeFile("/sys/block/zram0/gswapd/pause", String.valueOf(0));
            }
            clearStateBit(255);
        } else if (this.mCurrentState == 0) {
            VLog.d("VP_GDriven", "write_start: /sys/block/zram0/gswapd/pause 0");
            PivotFile.writeFile("/sys/block/zram0/gswapd/pause", String.valueOf(0));
        }
    }

    private synchronized void stop_compress(int type) {
        VLog.d("VP_GDriven", "stop_compress(), type=" + Integer.toHexString(type) + " " + type2String(type) + ", state=" + Integer.toHexString(this.mCurrentState));
        if (type <= 0) {
            return;
        }
        if (type > 255 || this.mCurrentState == 0) {
            VLog.d("VP_GDriven", "write_stop: /sys/block/zram0/gswapd/pause 1");
            PivotFile.writeFile("/sys/block/zram0/gswapd/pause", String.valueOf(1));
        }
        setStateBit(type);
    }

    private synchronized void trigger_process(int type) {
        if (type != 0 && type != 1) {
            VLog.d("VP_GDriven", "ERROR: trigger_process bad type=" + type);
        } else {
            VLog.d("VP_GDriven", "trigger_process_type=" + type);
            PivotFile.writeFile("/sys/block/zram0/gswapd/trigger", String.valueOf(type));
        }
    }

    void processScreenState(int state) {
        VLog.d("VP_GDriven", "screen_state=" + state);
        if (state == 1) {
            start_compress(1024);
        } else {
            stop_compress(1024);
        }
    }

    void processQosScene(Bundle bundle) {
        int sceneId = bundle.getInt("sceneId");
        if (sceneId != 1 && sceneId != 5) {
            return;
        }
        boolean begin = bundle.getBoolean("begin");
        String pkg = bundle.getString("pkg");
        if (pkg == null) {
            VLog.d("VP_GDriven", "processQosScene() return, pkg=NULL");
            return;
        }
        if (pkg.equals("com.vivo.smartmultiwindow")) {
            boolean split_mode = isSplitMode();
            VLog.d("VP_GDriven", "processQosScene() sceneId=" + sceneId + ", begin=" + begin + ", pkg=" + pkg + ", split=" + split_mode);
            if (split_mode) {
                stop_compress(2048);
                return;
            } else {
                start_compress(2048);
                this.mExitSplitMode = true;
                return;
            }
        }
        if (this.mExitSplitMode) {
            List<String> strGameList = PivotConfigManager.getInstance().getGameSceneList();
            if (strGameList.contains(pkg) || this.mBenchAppList.contains(pkg)) {
                VLog.d("VP_GDriven", "pkg=" + pkg + " in game list");
                stop_compress(512);
            }
            this.mExitSplitMode = false;
            return;
        }
        if (sceneId == 1 && !this.mPopupList.contains(pkg)) {
            if (begin) {
                if (!this.mForePkg.equals(pkg)) {
                    trigger_process(1);
                }
            } else {
                trigger_process(0);
            }
        }
        VLog.d("VP_GDriven", "processQosScene() sceneId=" + sceneId + ", begin=" + begin + ", pkg=" + pkg + ", fore=" + this.mForePkg);
        if (sceneId == 1 && begin && !this.mForePkg.equals(pkg) && !this.mPopupList.contains(pkg)) {
            List<String> strGameList2 = PivotConfigManager.getInstance().getGameSceneList();
            if (strGameList2.contains(pkg) || this.mBenchAppList.contains(pkg)) {
                VLog.d("VP_GDriven", "pkg=" + pkg + " in game list");
                stop_compress(512);
            } else {
                start_compress(512);
            }
            this.mForePkg = pkg;
        }
    }

    public void processForegroundActivityChange(int isFore, String pkg) {
        if (isFore != 0 && pkg != null && pkg.equals("com.bbk.launcher2")) {
            this.mForePkg = "com.bbk.launcher2";
            VLog.d("VP_GDriven", "foreGroundActivityChange to launcher");
        }
    }

    public void setGpuDrivenSwitch(String str) {
        if (str == null) {
            return;
        }
        if (str.equals("0")) {
            this.mGpuDrivenEnable = false;
        } else {
            this.mGpuDrivenEnable = true;
        }
        if (this.DEBUG) {
            VLog.d("VP_GDriven", "setGpuDriven= " + str + ", mGpuDrivenEnable=" + this.mGpuDrivenEnable);
        }
    }

    public void sendMessageQosScene(Bundle bundle) {
        Message msg;
        if (bundle != null && this.mHandler != null && this.mGpuDrivenEnable && (msg = this.mHandler.obtainMessage(1)) != null) {
            msg.setData(bundle);
            this.mHandler.sendMessage(msg);
        }
    }

    public void sendMessageScreenState(int state) {
        Message msg;
        if (this.mHandler != null && this.mGpuDrivenEnable && (msg = this.mHandler.obtainMessage(3)) != null) {
            msg.arg1 = state;
            this.mHandler.sendMessage(msg);
        }
    }

    public void sendMessageActivityChange(boolean z, String str) {
        if (str == null || this.mHandler == null || !this.mGpuDrivenEnable) {
            return;
        }
        Message messageObtainMessage = this.mHandler.obtainMessage(4);
        messageObtainMessage.arg1 = z ? 1 : 0;
        messageObtainMessage.obj = str;
        this.mHandler.sendMessage(messageObtainMessage);
    }
}
