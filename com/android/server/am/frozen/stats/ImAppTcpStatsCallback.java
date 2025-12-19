package com.android.server.am.frozen.stats;

import android.os.Bundle;

/* loaded from: classes.dex */
public interface ImAppTcpStatsCallback {
    void appendStatsInfo(String str, int i, Bundle bundle);

    void notifySockErrorCode(String str, int i, int i2);

    void onFrozenStateChanged(String str, int i, boolean z);

    void onHeartbeatAlarmSend(String str, int i, String str2, String str3);

    void onPushNATChanged(long j);

    void onTcpDisConnect(String str, int i);

    void onTcpHeartbeatEstablished(String str, int i);
}
