package com.android.server.display.brightness.dc;

import java.io.PrintWriter;

/* loaded from: classes.dex */
public interface IDcCallback {
    void dump(PrintWriter printWriter);

    int getBrightness();

    int getLightBound();

    int getUserHandle();

    boolean isFeatureEnable();

    void onBrightnessChanged(int i, int i2);

    int onCommand(String str, DcShellCommand dcShellCommand);

    void onHelp(PrintWriter printWriter);

    void onScreenOff();

    void onScreenOn();

    void onSetUser(int i);

    void onStartUser(int i);

    void setBrightness(int i);

    void setFeatureEnable(boolean z);

    void setUp(int i);

    void setUserHandle(int i);

    void tearDown();
}
