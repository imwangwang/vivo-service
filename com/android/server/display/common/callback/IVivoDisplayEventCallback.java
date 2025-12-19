package com.android.server.display.common.callback;

import android.os.IBinder;
import com.android.server.display.common.utils.VivoDisplayEvent;

/* loaded from: classes.dex */
public interface IVivoDisplayEventCallback {
    void handleHdrSdrNitsChanged(IBinder iBinder, float f, float f2);

    void onHotplug(long j, IBinder iBinder, boolean z);

    void onLcmConfigLoaded(IBinder iBinder, VivoDisplayEvent.LcmConfig lcmConfig);

    void onModeChanged(long j, IBinder iBinder, int i, int i2, int i3);
}
