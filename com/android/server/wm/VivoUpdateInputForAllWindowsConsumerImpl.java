package com.android.server.wm;

import com.android.server.LocalServices;
import com.vivo.services.autorecover.SystemAutoRecoverManagerInternal;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoUpdateInputForAllWindowsConsumerImpl implements IVivoUpdateInputForAllWindowsConsumer {
    private boolean mNeedToFindTopLargeWindow;

    public void updateFindLargeTopWindow(int displayId) {
        try {
            this.mNeedToFindTopLargeWindow = ((SystemAutoRecoverManagerInternal) LocalServices.getService(SystemAutoRecoverManagerInternal.class)).needToCheckHomeActivity();
        } catch (Exception e) {
            VSlog.d("WindowManager", "call SystemAutoRecoverManagerInternal.needToCheckHomeActivity cause exception: " + e);
        }
    }

    public void acceptFindLargeTopWindow(WindowState w) {
        if (this.mNeedToFindTopLargeWindow && w.isLargeEnoughToEffectUserTouch()) {
            if (w.mActivityRecord != null && w.mActivityRecord.isActivityTypeHome()) {
                try {
                    ((SystemAutoRecoverManagerInternal) LocalServices.getService(SystemAutoRecoverManagerInternal.class)).reportHomeActivityVisibleAndOnTop(w.mActivityRecord);
                } catch (Exception e) {
                    VSlog.d("WindowManager", "reportHomeActivityVisibleAndOnTop cause exception: " + e);
                }
            }
            this.mNeedToFindTopLargeWindow = false;
        }
    }
}
