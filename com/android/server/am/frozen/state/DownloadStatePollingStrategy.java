package com.android.server.am.frozen.state;

import android.net.TrafficStats;
import android.os.Looper;
import android.os.SystemClock;
import android.util.SparseArray;
import com.android.server.am.frozen.policy.FrozenQuicker;
import com.android.server.am.frozen.state.DownloadState;
import com.vivo.services.rms.sdk.RmsSceneType;
import java.util.Iterator;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class DownloadStatePollingStrategy extends DownloadState {
    private static final long MIN_POLLING_INTERVAL = 3000;
    private long mLastPollingTime;
    private final Runnable mPollingRunnable;

    public DownloadStatePollingStrategy(Looper looper) {
        this(looper, null);
    }

    public DownloadStatePollingStrategy(Looper looper, SparseArray<DownloadState.DownloadData> activeApps) {
        super(looper);
        this.mPollingRunnable = new Runnable() { // from class: com.android.server.am.frozen.state.DownloadStatePollingStrategy$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.pollingAppsStateOnce();
            }
        };
        this.mLastPollingTime = 0L;
        if (activeApps != null && activeApps.size() > 0) {
            synchronized (this.mDetectingApps) {
                int size = activeApps.size();
                for (int i = 0; i < size; i++) {
                    int uid = activeApps.keyAt(i);
                    this.mDetectingApps.put(uid, activeApps.get(uid));
                }
            }
            startQuerying();
        }
        this.mDoneInit = true;
    }

    @Override // com.android.server.am.frozen.state.DownloadState
    public void startQuerying() {
        if (!this.mQuerying) {
            this.mHandler.post(this.mPollingRunnable);
            this.mQuerying = true;
        }
    }

    @Override // com.android.server.am.frozen.state.DownloadState
    public void stopQuerying() {
        if (this.mQuerying) {
            this.mHandler.removeCallbacks(this.mPollingRunnable);
            this.mQuerying = false;
            this.mLastPollingTime = 0L;
            this.mPoolingInterval = MIN_POLLING_INTERVAL;
        }
    }

    @Override // com.android.server.am.frozen.state.DownloadState
    public boolean isInitFailed() {
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void pollingAppsStateOnce() {
        int size;
        long timeGap;
        if (this.mQuerying) {
            synchronized (this.mDetectingApps) {
                long nextPoolingInterval = Long.MAX_VALUE;
                int size2 = this.mDetectingApps.size();
                long timeGap2 = 0;
                long j = 0;
                if (this.mLastPollingTime != 0) {
                    timeGap2 = SystemClock.elapsedRealtime() - this.mLastPollingTime;
                }
                if (SystemState.DEBUG) {
                    VSlog.d(FrozenQuicker.TAG, "PollingOnce, duration: " + timeGap2);
                }
                this.mLastPollingTime = SystemClock.elapsedRealtime();
                int i = 0;
                while (i < size2) {
                    int uid = this.mDetectingApps.keyAt(i);
                    DownloadState.DownloadData uidData = this.mDetectingApps.get(uid);
                    long currentBytesForUid = TrafficStats.getUidRxBytes(uid) + TrafficStats.getUidTxBytes(uid);
                    if (timeGap2 == j || uidData.mLastNetData == j) {
                        size = size2;
                        timeGap = timeGap2;
                    } else {
                        long netSpeed = (currentBytesForUid - uidData.mLastNetData) / ((timeGap2 / 1000) * RmsSceneType.TYPE_RMS_FLING);
                        int newState = netSpeed > uidData.mThreshold ? 1 : 0;
                        if (newState == 0) {
                            int i2 = uidData.mStateStopCount + 1;
                            uidData.mStateStopCount = i2;
                            size = size2;
                            int size3 = uidData.mMaxCheckCount;
                            if (i2 != size3) {
                                timeGap = timeGap2;
                            } else {
                                timeGap = timeGap2;
                                long timeGap3 = uidData.mCheckInterval;
                                uidData.mCheckInterval = timeGap3 * 5;
                            }
                        } else {
                            size = size2;
                            timeGap = timeGap2;
                        }
                        int size4 = uidData.mCurrentState;
                        if (size4 == 1 && newState == 0 && uidData.mStateStopCount < 3) {
                            i++;
                            size2 = size;
                            timeGap2 = timeGap;
                            j = 0;
                        } else {
                            if (newState == 1 && uidData.mStateStopCount > 0) {
                                uidData.mStateStopCount = 0;
                                if (uidData.mCheckIntervalFromConfig != -1) {
                                    uidData.mCheckInterval = uidData.mCheckIntervalFromConfig;
                                } else {
                                    uidData.mCheckInterval = MIN_POLLING_INTERVAL;
                                }
                            }
                            if (SystemState.DEBUG) {
                                VSlog.d(FrozenQuicker.TAG, "New net speed for uid: " + uid + " newState: " + newState + " speed: " + netSpeed);
                            }
                            if (newState != uidData.mCurrentState) {
                                for (Iterator<String> it = uidData.mPackages.iterator(); it.hasNext(); it = it) {
                                    String appPackage = it.next();
                                    WorkingStateManager.getInstance().setState(8, newState, uidData.mUid, appPackage);
                                }
                            }
                            uidData.mCurrentState = newState;
                            if (nextPoolingInterval > uidData.mCheckInterval) {
                                nextPoolingInterval = uidData.mCheckInterval;
                            }
                        }
                    }
                    uidData.mLastNetData = currentBytesForUid;
                    i++;
                    size2 = size;
                    timeGap2 = timeGap;
                    j = 0;
                }
                if (nextPoolingInterval != Long.MAX_VALUE) {
                    this.mPoolingInterval = nextPoolingInterval;
                }
            }
            this.mHandler.postDelayed(this.mPollingRunnable, this.mPoolingInterval);
        }
    }
}
