package com.vivo.services.vpivot.plugins;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.text.TextUtils;
import com.vivo.common.utils.VLog;
import com.vivo.services.vpivot.utils.PivotFile;

/* loaded from: classes.dex */
public class PivotGBF extends PivotBase {
    private static final int MSG_ACTIVITY_STARTER = 2;
    private static final int MSG_FOREGROUND_ACTIVITY_CHANGE = 1;
    private static PivotGBF mInstance;
    private final String TAG = "VP_GPU";
    private Handler mHandler;
    private Looper mLooper;

    public static final PivotGBF getInstance() {
        if (mInstance == null) {
            synchronized (PivotGBF.class) {
                if (mInstance == null) {
                    mInstance = new PivotGBF();
                }
            }
        }
        return mInstance;
    }

    private PivotGBF() {
    }

    public void initialize(Context context, Looper looper) {
        String result = PivotFile.readFile("/proc/mtk_mali/shrink_pool_mode");
        if (this.DEBUG) {
            VLog.d("VP_GPU", "initialize result = " + result);
        }
        if (TextUtils.equals(result, "0") || TextUtils.equals(result, "")) {
            return;
        }
        this.mLooper = looper;
        this.mHandler = new Handler(this.mLooper) { // from class: com.vivo.services.vpivot.plugins.PivotGBF.1
            @Override // android.os.Handler
            public void handleMessage(Message msg) {
                switch (msg.what) {
                    case 2:
                        PivotGBF.this.processActivityStarter(msg.arg1, (String) msg.obj);
                        break;
                }
            }
        };
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void processActivityStarter(int uid, String strPkg) {
        if (strPkg == null) {
            return;
        }
        if (this.DEBUG) {
            VLog.d("VP_GPU", "ActivityStart uid=" + uid + " pkg=" + strPkg);
        }
        if (strPkg.equals("com.android.camera")) {
            if (this.DEBUG) {
                VLog.d("VP_GPU", "start camera drain_pool 1");
            }
            boolean x = PivotFile.writeFile("/proc/mtk_mali/drain_pool", String.valueOf(1));
            if (this.DEBUG) {
                VLog.d("VP_GPU", "start camera drain_pool 1, ret=" + x);
            }
        }
    }

    public void sendMessageActivityStart(int uid, String processName) {
        if (processName == null || this.mHandler == null) {
            return;
        }
        Message msg = this.mHandler.obtainMessage(2);
        msg.arg1 = uid;
        msg.obj = processName;
        this.mHandler.sendMessage(msg);
    }
}
