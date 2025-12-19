package com.android.server.am.frozen.state;

import android.app.ActivityManagerInternal;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.util.ArraySet;
import android.util.SparseArray;
import com.android.server.LocalServices;
import com.android.server.am.frozen.FrozenConfig;
import com.android.server.am.frozen.policy.FrozenQuicker;
import com.android.server.am.frozen.state.WorkingStateManager;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public abstract class DownloadState implements FrozenConfig.FrozenConfigListener {
    private static final int DEFAULT_MAX_CHECK_COUNT = 10;
    private static final int DEFAULT_THRESHOLD = 200;
    protected static final long ONE_KB = 1024;
    private static long mFlowDataThreshold = 200;
    protected final MyHandler mHandler;
    protected long mPoolingInterval = 3000;
    protected final ArraySet<WorkingStateManager.StateChangeListener> mCallbacks = new ArraySet<>();
    protected final SparseArray<DownloadData> mDetectingApps = new SparseArray<>();
    protected boolean mQuerying = false;
    protected boolean mDoneInit = false;

    public abstract boolean isInitFailed();

    protected abstract void startQuerying();

    protected abstract void stopQuerying();

    public DownloadState(Looper looper) {
        this.mHandler = new MyHandler(looper);
        FrozenConfig.getInstance().registerConfigChangedListener(this);
        ActivityManagerInternal.ForegroundServiceStateListener fgsListener = new ActivityManagerInternal.ForegroundServiceStateListener() { // from class: com.android.server.am.frozen.state.DownloadState.1
            public void onForegroundServiceStateChanged(String packageName, int uid, int pid, boolean started) {
                synchronized (DownloadState.this.mDetectingApps) {
                    if (DownloadState.this.mDetectingApps.contains(uid)) {
                        DownloadState.this.mHandler.obtainMessage(2, uid, started ? 1 : 0).sendToTarget();
                    }
                }
            }

            public void onForegroundServiceNotificationUpdated(String packageName, int uid, int foregroundId, boolean canceling) {
            }
        };
        ((ActivityManagerInternal) LocalServices.getService(ActivityManagerInternal.class)).addForegroundServiceStateListener(fgsListener);
    }

    public void addDetectingApp(String packageName, int uid, boolean hasFgs) {
        synchronized (this.mDetectingApps) {
            if (SystemState.DEBUG) {
                VSlog.d(FrozenQuicker.TAG, "start detecting packageName " + packageName + " uid " + uid + " hasFgs " + hasFgs);
            }
            DownloadData uidData = this.mDetectingApps.get(uid);
            if (uidData == null) {
                this.mDetectingApps.put(uid, new DownloadData(uid, packageName, hasFgs));
            } else {
                uidData.addPackage(packageName);
            }
            if (!this.mQuerying) {
                if (SystemState.DEBUG) {
                    VSlog.d(FrozenQuicker.TAG, "Start querying");
                }
                startQuerying();
            }
        }
    }

    public void removeDetectingApp(String packageName, int uid) {
        synchronized (this.mDetectingApps) {
            if (SystemState.DEBUG) {
                VSlog.d(FrozenQuicker.TAG, "stop detecting for packageName " + packageName + " uid " + uid);
            }
            DownloadData uidData = this.mDetectingApps.get(uid);
            boolean removed = false;
            if (uidData != null) {
                removed = uidData.removePackage(packageName);
                if (uidData.isPackagesEmpty()) {
                    this.mDetectingApps.remove(uid);
                }
                WorkingStateManager.getInstance().setState(8, 0, uidData.mUid, packageName);
            }
            if (removed && this.mDetectingApps.size() == 0) {
                if (SystemState.DEBUG) {
                    VSlog.d(FrozenQuicker.TAG, "Stop querying");
                }
                stopQuerying();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void forceSkipCheckDownload() {
        synchronized (this.mDetectingApps) {
            int size = this.mDetectingApps.size();
            HashSet<String> ignoreDownloadStateApps = FrozenConfig.getInstance().getConfigListWithType("download");
            if (ignoreDownloadStateApps != null) {
                for (int i = size - 1; i >= 0; i--) {
                    int uid = this.mDetectingApps.keyAt(i);
                    DownloadData uidData = this.mDetectingApps.get(uid);
                    if (uidData != null) {
                        for (int pkgIndex = uidData.mPackages.size() - 1; pkgIndex >= 0; pkgIndex--) {
                            String packageName = uidData.mPackages.get(pkgIndex);
                            if (ignoreDownloadStateApps.contains(packageName)) {
                                uidData.mPackages.remove(pkgIndex);
                                WorkingStateManager.getInstance().setState(8, 0, uidData.mUid, packageName);
                            }
                        }
                        if (uidData.isPackagesEmpty()) {
                            this.mDetectingApps.remove(uid);
                        }
                    }
                }
            }
            if (this.mDetectingApps.size() == 0 && this.mQuerying) {
                stopQuerying();
            }
        }
    }

    public void setNetflowThreshold(long threshold) {
        mFlowDataThreshold = threshold / 8;
        if (SystemState.DEBUG) {
            VSlog.d(FrozenQuicker.TAG, String.format("setNetflowThreshold  %d", Long.valueOf(mFlowDataThreshold)));
        }
    }

    public SparseArray<DownloadData> getActiveApps() {
        SparseArray<DownloadData> sparseArray;
        synchronized (this.mDetectingApps) {
            sparseArray = this.mDetectingApps;
        }
        return sparseArray;
    }

    public static class DownloadData {
        int mFgsCount;
        int mUid;
        List<String> mPackages = new ArrayList(2);
        int mMaxCheckCount = 10;
        long mLastNetData = 0;
        long mThreshold = DownloadState.mFlowDataThreshold;
        long mCheckInterval = 3000;
        long mCheckIntervalFromConfig = -1;
        int mCurrentState = -1;
        int mStateStopCount = 0;
        private boolean mHasConfig = false;

        DownloadData(int uid, String packageName, boolean hasFgs) {
            this.mUid = uid;
            if (hasFgs) {
                this.mFgsCount = 1;
            }
            addPackage(packageName);
        }

        public void addPackage(String pkgName) {
            if (!this.mPackages.contains(pkgName)) {
                this.mPackages.add(pkgName);
                this.mHasConfig = updateThresholdFromConfig(pkgName);
            }
        }

        private boolean updateThresholdFromConfig(String packageName) {
            int downloadSpeed;
            int checkTime;
            int maxCheckout;
            int[] param = FrozenConfig.getInstance().getDownloadThresholdParam(packageName);
            if (param == null || param.length != 6) {
                return false;
            }
            if (this.mFgsCount > 0) {
                downloadSpeed = param[0];
                checkTime = param[1];
                maxCheckout = param[2];
            } else {
                downloadSpeed = param[3];
                checkTime = param[4];
                maxCheckout = param[5];
            }
            this.mThreshold = downloadSpeed;
            this.mCheckInterval = checkTime * 1000;
            this.mMaxCheckCount = maxCheckout;
            this.mCheckIntervalFromConfig = this.mCheckInterval;
            return true;
        }

        public boolean removePackage(String pkgName) {
            return this.mPackages.remove(pkgName);
        }

        public boolean isPackagesEmpty() {
            return this.mPackages.isEmpty();
        }

        public void updateFgsState(boolean started) {
            if (started) {
                int i = this.mFgsCount + 1;
                this.mFgsCount = i;
                if (i == 1 && !this.mHasConfig) {
                    this.mThreshold = DownloadState.mFlowDataThreshold / 4;
                }
            } else if (this.mFgsCount != 0) {
                int i2 = this.mFgsCount - 1;
                this.mFgsCount = i2;
                if (i2 == 0 && !this.mHasConfig) {
                    this.mThreshold = DownloadState.mFlowDataThreshold;
                }
            } else {
                return;
            }
            if (this.mHasConfig) {
                for (String packageName : this.mPackages) {
                    updateThresholdFromConfig(packageName);
                }
            }
        }
    }

    @Override // com.android.server.am.frozen.FrozenConfig.FrozenConfigListener
    public void onConfigChanged(String type) {
        if ("download".equals(type)) {
            this.mHandler.sendEmptyMessage(1);
        }
    }

    protected class MyHandler extends Handler {
        private static final int MSG_FORCE_SKIP_CHECK = 1;
        private static final int MSG_ON_FGS_STATE_CHANGED = 2;

        private MyHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    DownloadState.this.forceSkipCheckDownload();
                    return;
                case 2:
                    int uid = msg.arg1;
                    boolean started = msg.arg2 == 1;
                    synchronized (DownloadState.this.mDetectingApps) {
                        DownloadData uidData = DownloadState.this.mDetectingApps.get(uid);
                        if (uidData != null) {
                            uidData.updateFgsState(started);
                        }
                    }
                    return;
                default:
                    return;
            }
        }
    }
}
