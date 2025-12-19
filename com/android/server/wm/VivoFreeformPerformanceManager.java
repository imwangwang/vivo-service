package com.android.server.wm;

import android.content.Context;
import com.vivo.framework.vperf.VivoPerfManager;
import com.vivo.services.rms.display.RefreshRateAdjuster;
import vivo.util.VSlog;

/* loaded from: classes.dex */
class VivoFreeformPerformanceManager {
    private static final int BIG_CPU_FREQ_KEY = -268172288;
    public static final String REASON_FREEFORM_DRAG_MINI = "freeform_drag_mini";
    public static final String REASON_FREEFORM_GAME = "freeform_game";
    public static final String REASON_FREEFORM_RESIZE = "freeform_resize";
    public static final int SETTING_MAX_FPS = 500;
    private static final String TAG = "VivoFreeformPerformanceManager";

    VivoFreeformPerformanceManager() {
    }

    public static int perfLockAcquire(int timeout) {
        VSlog.d(TAG, "perfLockAcquire");
        return VivoPerfManager.getInstance((Context) null).perfLockAcquire(timeout, new int[]{BIG_CPU_FREQ_KEY});
    }

    public static int perfLockRelease() {
        VSlog.d(TAG, "perfLockRelease");
        return VivoPerfManager.getInstance((Context) null).perfLockRelease();
    }

    public static long acquireRefreshRate(long handle, String sceneName, String reason, int reqFps, int reqStates, int priority, int timeout, int client, int flags) {
        VSlog.d(TAG, "freeform acquireRefreshRate with flags " + handle + "  " + client + " " + reason);
        if (handle > 0) {
            RefreshRateAdjuster.getInstance().releaseRefreshRate(handle);
        }
        if (client == 0 && REASON_FREEFORM_GAME.equals(reason)) {
            return -1L;
        }
        return RefreshRateAdjuster.getInstance().acquireRefreshRate(sceneName, reason, -1, 0, reqFps, 0, 0, reqStates, priority, timeout, 0, client, flags);
    }

    public static long acquireRefreshRate(long handle, String sceneName, String reason, int reqFps, int reqStates, int priority, int timeout, int client) {
        VSlog.d(TAG, "freeform acquireRefreshRate " + handle + "  " + client + " " + reason);
        if (handle > 0) {
            RefreshRateAdjuster.getInstance().releaseRefreshRate(handle);
        }
        if (client == 0 && REASON_FREEFORM_GAME.equals(reason)) {
            return -1L;
        }
        return RefreshRateAdjuster.getInstance().acquireRefreshRate(sceneName, reason, -1, 0, reqFps, 0, 0, reqStates, priority, timeout, 0, client, 0);
    }

    public static long releaseRefreshRate(long handle) {
        VSlog.d(TAG, "freeform releaseRefreshRate " + handle);
        if (handle > 0) {
            RefreshRateAdjuster.getInstance().releaseRefreshRate(handle);
            return -1L;
        }
        return -1L;
    }
}
