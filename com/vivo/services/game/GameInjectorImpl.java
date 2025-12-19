package com.vivo.services.game;

import android.view.KeyEvent;
import com.android.server.IVivoGameInjector;
import com.android.server.wm.ActivityRecord;

/* loaded from: classes.dex */
public class GameInjectorImpl implements IVivoGameInjector {
    private static final String TAG = "GameInjectorImpl";
    private GameManagerService mService;

    private static class Instance {
        private static final GameInjectorImpl INSTANCE = new GameInjectorImpl();

        private Instance() {
        }
    }

    private GameInjectorImpl() {
    }

    public static GameInjectorImpl getInstance() {
        return Instance.INSTANCE;
    }

    public void initService(GameManagerService service) {
        this.mService = service;
    }

    public void systemReady() {
        this.mService.systemReady();
    }

    public boolean handleByGameVSR(int type, int[] values, int count) {
        if (this.mService != null) {
            return this.mService.getSRController().updateGameVSRState(type, values, count, true);
        }
        return false;
    }

    public int setDisplayEnhanceConfigureVGpu(int type, int[] values, int count) {
        if (this.mService != null) {
            return this.mService.getMEMCController().setDisplayEnhanceConfigureVGpu(type, values, count);
        }
        return 0;
    }

    public void notifyFreeformStatus(int displayId, ActivityRecord r, boolean begin) {
        if (this.mService != null) {
            this.mService.notifyFreeformStatus(displayId, r, begin);
        }
    }

    public void notifyActivityResumed(int displayId, String pkgName, String name, int windowingMode, ActivityRecord r) {
        if (this.mService != null) {
            this.mService.notifyActivityResumed(displayId, pkgName, name, windowingMode, r);
        }
    }

    public void notifyHasOverlayUi(int pid, String processName, boolean hasOverlayUi) {
        if (this.mService != null) {
            this.mService.notifyHasOverlayUi(pid, processName, hasOverlayUi);
        }
    }

    public void notifyScreenRecordStatus(boolean begin) {
        if (this.mService != null) {
            this.mService.notifyScreenRecordStatus(begin, false);
        }
    }

    public void notifyStartHomeActivity() {
        if (this.mService != null) {
            this.mService.notifyStartHomeActivity();
        }
    }

    public void notifyKeyEvent(KeyEvent event) {
        if (this.mService != null) {
            this.mService.notifyKeyEvent(event);
        }
    }
}
