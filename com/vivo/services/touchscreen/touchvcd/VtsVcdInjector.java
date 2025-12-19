package com.vivo.services.touchscreen.touchvcd;

import android.content.Context;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemProperties;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.common.utils.VLog;

/* loaded from: classes.dex */
public class VtsVcdInjector {
    private VtsVcdManager mVtsVcdManager;
    private VtsVcdMonitor mVtsVcdMonitor;
    private VtsVcdNetLink mVtsVcdNetLink;
    private static String TAG = "VtsVcdInjector";
    private static final boolean DEBUG = SystemProperties.get("persist.sys.touch.debug", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private static final Object mLock = new Object();
    private static volatile VtsVcdInjector sInstance = null;
    private Looper mVtsVcdLooper = null;
    private Context mContext = null;
    private boolean once = false;

    private VtsVcdInjector() {
    }

    public static VtsVcdInjector getInstance() {
        if (sInstance == null) {
            synchronized (mLock) {
                if (sInstance == null) {
                    sInstance = new VtsVcdInjector();
                }
            }
        }
        return sInstance;
    }

    public void initVtsVcdFeatures(int count, Context context) {
        synchronized (mLock) {
            if (!this.once) {
                HandlerThread VtsVcdHanderThread = new HandlerThread("VtsVcdInjector");
                VtsVcdHanderThread.start();
                this.mVtsVcdLooper = VtsVcdHanderThread.getLooper();
                this.mVtsVcdMonitor = new VtsVcdMonitor(this.mVtsVcdLooper, count);
                this.mVtsVcdNetLink = new VtsVcdNetLink(this.mVtsVcdLooper);
                this.mVtsVcdManager = new VtsVcdManager(this.mVtsVcdLooper, count);
                this.mContext = context;
                this.once = true;
            }
        }
    }

    public Context getContext() {
        return this.mContext;
    }

    public VtsVcdManager getVtsVcdManager() {
        return this.mVtsVcdManager;
    }

    public VtsVcdNetLink getVtsVcdNetLink() {
        return this.mVtsVcdNetLink;
    }

    public VtsVcdMonitor getVtsVcdMonitor() {
        return this.mVtsVcdMonitor;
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
