package com.android.server.am.frozen.state;

/* compiled from: D8$$SyntheticClass */
/* loaded from: classes.dex */
public final /* synthetic */ class DownloadStateMonitorStrategy$$ExternalSyntheticLambda0 implements Runnable {
    public final /* synthetic */ DownloadStateMonitorStrategy f$0;

    public /* synthetic */ DownloadStateMonitorStrategy$$ExternalSyntheticLambda0(DownloadStateMonitorStrategy downloadStateMonitorStrategy) {
        this.f$0 = downloadStateMonitorStrategy;
    }

    @Override // java.lang.Runnable
    public final void run() {
        this.f$0.checkVNEState();
    }
}
