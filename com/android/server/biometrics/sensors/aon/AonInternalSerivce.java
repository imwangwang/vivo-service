package com.android.server.biometrics.sensors.aon;

/* loaded from: classes.dex */
public abstract class AonInternalSerivce {
    public abstract void onAuthenticateStart();

    public abstract void onAuthenticateStop();

    public abstract void onDisplayChange(boolean z);

    public abstract void onFaceCleanupFinished(int i);

    public abstract void onHoverModeChanged(boolean z);

    public abstract void sendMessageToAon(String str, int i);
}
