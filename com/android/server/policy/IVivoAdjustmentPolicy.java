package com.android.server.policy;

import android.view.Display;
import android.view.KeyEvent;
import com.android.server.wm.WindowState;

/* loaded from: classes.dex */
public interface IVivoAdjustmentPolicy {
    Display getDisplay();

    WindowState getFocusedWindow();

    int getLastKeyCode();

    void handleMetaKeyEvent();

    boolean isAIKeyHandled();

    boolean isAIKeyTriggered();

    boolean isKeyguardShowing();

    boolean isProximitySwitchOn();

    boolean isRightSideKeyTriggered();

    boolean performHapticFeedback(int i, boolean z, boolean z2);

    void sendMediaKeyEvent(KeyEvent keyEvent);

    void takeScreenShotForFold(int[] iArr, int[] iArr2);

    void takeScreenShotForThreeFinger();
}
