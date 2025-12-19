package com.android.server.am.frozen.state;

import android.os.Looper;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;

/* loaded from: classes.dex */
public class DownloadStateMonitorStrategy extends DownloadState {
    private static final int MAX_RETRY_COUNT = 9;
    private final DownloadStateNetTrafficListener mListener;
    private int mRetryCount;

    public DownloadStateMonitorStrategy(Looper looper) {
        super(looper);
        this.mRetryCount = 0;
        this.mListener = new DownloadStateNetTrafficListener();
        this.mHandler.post(new DownloadStateMonitorStrategy$$ExternalSyntheticLambda0(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkVNEState() {
        if (VivoNetEvolve.isVneInitCompeleted() && VivoNetEvolve.isVneSupportNetTrafficMonitor()) {
            this.mDoneInit = true;
            if (this.mDetectingApps.size() > 0) {
                startQuerying();
                return;
            }
            return;
        }
        int i = this.mRetryCount;
        this.mRetryCount = i + 1;
        if (i < 9) {
            this.mHandler.postDelayed(new DownloadStateMonitorStrategy$$ExternalSyntheticLambda0(this), 10000L);
        }
    }

    @Override // com.android.server.am.frozen.state.DownloadState
    public void startQuerying() {
        if (this.mDoneInit) {
            VivoNetEvolve.getInstance().registerNetTrafficListener(this.mListener, this.mHandler);
            this.mQuerying = true;
        }
    }

    @Override // com.android.server.am.frozen.state.DownloadState
    public void stopQuerying() {
        if (this.mDoneInit) {
            VivoNetEvolve.getInstance().unregisterNetTrafficListener(this.mListener);
            this.mQuerying = false;
        }
    }

    @Override // com.android.server.am.frozen.state.DownloadState
    public boolean isInitFailed() {
        return this.mRetryCount >= 9;
    }

    public final class DownloadStateNetTrafficListener extends VivoNetEvolveConstants.NetTrafficListener {
        public DownloadStateNetTrafficListener() {
        }

        /* JADX WARN: Removed duplicated region for block: B:48:0x0103 A[Catch: all -> 0x0160, TryCatch #0 {all -> 0x0160, blocks: (B:10:0x002b, B:12:0x0035, B:14:0x003d, B:16:0x0041, B:21:0x004e, B:24:0x0054, B:60:0x0153, B:28:0x0060, B:30:0x0064, B:31:0x0066, B:33:0x006a, B:34:0x00a5, B:36:0x00a9, B:37:0x00b1, B:39:0x00b7, B:41:0x00cb, B:43:0x00cf, B:45:0x00d7, B:47:0x00db, B:48:0x0103, B:50:0x0108, B:52:0x010c, B:54:0x0110, B:55:0x0131, B:56:0x0139, B:58:0x013f, B:66:0x015e, B:62:0x0159), top: B:70:0x0006 }] */
        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetTrafficListener
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public void onAllUidNetspeedUpdated(java.util.Map<java.lang.Integer, java.util.LinkedList<com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.VneNetspeedRecord>> r16) throws java.lang.Throwable {
            /*
                Method dump skipped, instructions count: 354
                To view this dump change 'Code comments level' option to 'DEBUG'
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.frozen.state.DownloadStateMonitorStrategy.DownloadStateNetTrafficListener.onAllUidNetspeedUpdated(java.util.Map):void");
        }
    }
}
