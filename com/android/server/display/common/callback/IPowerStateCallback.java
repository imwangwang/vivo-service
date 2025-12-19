package com.android.server.display.common.callback;

import android.content.Context;
import android.content.Intent;

/* loaded from: classes.dex */
public interface IPowerStateCallback {
    void onPowerOff();

    void onPowerOn();

    void onScreenStatusChanged(Context context, Intent intent);
}
