package com.android.server.am.frozen.policy;

/* loaded from: classes.dex */
public interface FreezeNetCtrlInterface {
    void destroySocket(int i, int i2);

    void registerUnsolicitedEventListener();

    void setNatInfo(int i);

    void setUidFreezeState(int i, boolean z);

    void startTrackerUid(int i);

    void stopTrackerUid(int i);

    void unregisterUnsolicitedEventListener();
}
