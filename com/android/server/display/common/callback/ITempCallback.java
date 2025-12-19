package com.android.server.display.common.callback;

/* loaded from: classes.dex */
public interface ITempCallback {
    boolean needCheckTemperature();

    void onBoardTemperatureChanged(int i);

    void onShellTemperatureChanged(int i);
}
