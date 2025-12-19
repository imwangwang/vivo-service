package com.android.server.display;

import com.android.server.display.color.displayenhance.DisplayEnhanceNovaUsecaseController;

/* loaded from: classes.dex */
public class VivoDisplayICInjectorImpl implements IVivoDisplayICInjector {
    private static volatile VivoDisplayICInjectorImpl mVivoDisplayICInjector = new VivoDisplayICInjectorImpl();
    private static DisplayEnhanceNovaUsecaseController sDENUC = null;

    private VivoDisplayICInjectorImpl() {
    }

    public static VivoDisplayICInjectorImpl getInstance() {
        if (mVivoDisplayICInjector == null) {
            synchronized (VivoDisplayICInjectorImpl.class) {
                if (mVivoDisplayICInjector == null) {
                    mVivoDisplayICInjector = new VivoDisplayICInjectorImpl();
                }
            }
        }
        return mVivoDisplayICInjector;
    }

    public void onTransitionStart(int syncId, int type, String reason) {
        sDENUC = DisplayEnhanceNovaUsecaseController.getInstance();
        if (sDENUC != null) {
            sDENUC.onTransitionStart(syncId, type, reason);
        }
    }

    public void onTransitionAbort(int syncId) {
    }

    public void onTransitionFinished(int syncId) {
        sDENUC = DisplayEnhanceNovaUsecaseController.getInstance();
        if (sDENUC != null) {
            sDENUC.onTransitionFinished(syncId);
        }
    }
}
