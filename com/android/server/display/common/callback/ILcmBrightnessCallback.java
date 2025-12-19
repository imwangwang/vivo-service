package com.android.server.display.common.callback;

import android.os.IBinder;

/* loaded from: classes.dex */
public interface ILcmBrightnessCallback {
    void onHbmLimitBrightnessChanged(IBinder iBinder, int i);

    void onLcmBrightnessChanged(IBinder iBinder, int i);

    void onLcmPeakChanged(IBinder iBinder, boolean z, boolean z2);
}
