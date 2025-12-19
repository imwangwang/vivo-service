package com.vivo.services.touchscreen.touchvcd.accurate;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.common.utils.VLog;
import com.vivo.services.touchscreen.touchvcd.VtsVcdManager;

/* loaded from: classes.dex */
public class VtsVcdTouchAccur {
    private Context mContext;
    private Handler mHandler;
    private VtsVcdManager mVtsVcdManager;
    private static String TAG = "VtsVcdTouchAccur";
    private static final boolean DEBUG = SystemProperties.get("persist.sys.touch.debug", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");

    public VtsVcdTouchAccur(Looper looper, VtsVcdManager manager) {
        this.mVtsVcdManager = null;
        this.mHandler = new WorkerHandler(looper);
        this.mVtsVcdManager = manager;
    }

    private class WorkerHandler extends Handler {
        public WorkerHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message message) {
            int i = message.what;
        }
    }

    protected void VLogi(String s) {
        VLog.i(TAG, s);
    }

    protected void VLoge(String s) {
        VLog.e(TAG, s);
    }

    protected void VLogd(String s) {
        if (DEBUG) {
            VLog.d(TAG, s);
        }
    }
}
