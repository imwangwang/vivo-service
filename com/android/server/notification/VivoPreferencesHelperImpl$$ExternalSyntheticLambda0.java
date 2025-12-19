package com.android.server.notification;

/* compiled from: D8$$SyntheticClass */
/* loaded from: classes.dex */
public final /* synthetic */ class VivoPreferencesHelperImpl$$ExternalSyntheticLambda0 implements Runnable {
    public final /* synthetic */ VivoPreferencesHelperImpl f$0;

    public /* synthetic */ VivoPreferencesHelperImpl$$ExternalSyntheticLambda0(VivoPreferencesHelperImpl vivoPreferencesHelperImpl) {
        this.f$0 = vivoPreferencesHelperImpl;
    }

    @Override // java.lang.Runnable
    public final void run() {
        this.f$0.loadVGCConfig();
    }
}
