package com.vivo.services.qos.scene;

import android.os.Bundle;

/* loaded from: classes.dex */
public interface ISceneListener {
    void onSceneStateChange(int i, int i2, int i3, boolean z, int i4, int i5, int i6, String str, String str2, String str3, int i7, String str4, long j);

    void onSceneStateChange(int i, Bundle bundle);
}
