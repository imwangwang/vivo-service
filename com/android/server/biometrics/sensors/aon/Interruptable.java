package com.android.server.biometrics.sensors.aon;

/* loaded from: classes.dex */
public interface Interruptable {
    void cancel();

    void cancelWithoutStart();
}
