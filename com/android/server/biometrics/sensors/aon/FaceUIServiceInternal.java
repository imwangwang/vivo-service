package com.android.server.biometrics.sensors.aon;

/* loaded from: classes.dex */
public abstract class FaceUIServiceInternal {
    public abstract void onAonError(int i);

    public abstract void onAonFinished();

    public abstract void onAonMessage(String str, int i);

    public abstract void onAonResult(int i, int i2, int i3, String str);

    public abstract void onAonStarted();
}
