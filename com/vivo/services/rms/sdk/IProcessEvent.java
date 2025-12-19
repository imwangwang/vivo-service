package com.vivo.services.rms.sdk;

import android.os.Bundle;

/* loaded from: classes.dex */
public interface IProcessEvent {
    void add(int i, String str, int i2, int i3, String str2, String str3);

    void addDepPkg(int i, String str);

    void addPkg(int i, String str);

    void onActivityStart(int i, int i2, int i3, int i4, int i5, String str, String str2, String str3, boolean z, boolean z2, long j);

    void onProcessExceptionOccurred(int i, int i2, int i3, Bundle bundle);

    void onRmsSceneChanged(long j, boolean z, Bundle bundle);

    void remove(int i, String str);

    void setAdj(int[] iArr, int[] iArr2);

    void setConfig(Bundle bundle);

    void setOom(int i, int i2);

    void setSchedGroup(int[] iArr, int[] iArr2);

    void setStates(int[] iArr, int[] iArr2, int[] iArr3);
}
