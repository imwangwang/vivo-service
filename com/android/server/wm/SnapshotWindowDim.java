package com.android.server.wm;

import android.content.Context;
import android.os.Handler;
import android.view.SurfaceControl;
import com.vivo.fastunlock.SnapshotConfig;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class SnapshotWindowDim {
    private static final String DIMLAYER_HOST_NAME = "WindowedMagnification:";
    private static long SHOW_DIM_TIMEOUT = VivoBackupCommonUtil.RETRY_BIND_INTERVAL;
    private static final String TAG = "SnapshotWindowDim";
    private Context mContext;
    private float mDimLayerAlpha;
    private boolean mForceShowingDimLayer;
    private Handler mHandler;
    private WindowManagerService mWMS;
    private WindowState mWinDimLayer;

    public SnapshotWindowDim(Context context, Handler handler) {
        this.mContext = context;
        this.mHandler = handler;
    }

    public void setWindowManagerService(WindowManagerService wms) {
        this.mWMS = wms;
    }

    public void onStartedGoingToSleep() {
        this.mForceShowingDimLayer = false;
    }

    public void checkDimlayerBeforeShowSnapshotWin(WindowState snapshotUsedWindow) {
        boolean v;
        try {
            this.mForceShowingDimLayer = false;
            DisplayContent displayContent = defaultDisplayContentLw();
            if (displayContent != null) {
                DisplayPolicy policy = displayContent.getDisplayPolicy();
                this.mWinDimLayer = policy.getDimmingWindowLw();
                if (snapshotUsedWindow == this.mWinDimLayer) {
                    warning("ignore dimmer, zOrderRelativeOf topFullOpaqueWin", new Object[0]);
                    return;
                }
                if (this.mWinDimLayer != null) {
                    Task task = null;
                    if (this.mWinDimLayer.mActivityRecord != null) {
                        task = this.mWinDimLayer.getTask();
                        v = task != null ? task.shouldBeVisible((ActivityRecord) null) : false;
                    } else {
                        v = this.mWinDimLayer.wouldBeVisibleIfPolicyIgnored();
                        debug("NonAppWindows v=" + v, new Object[0]);
                        String packageName = this.mWinDimLayer.getOwningPackage();
                        if (packageName != null && this.mWinDimLayer.isFrozenPackage(packageName)) {
                            debug("ignore dimmer isFrozenPackage : " + this.mWinDimLayer, new Object[0]);
                            return;
                        }
                    }
                    String packageName2 = "; task null";
                    if (v) {
                        this.mForceShowingDimLayer = true;
                        this.mHandler.removeMessages(22);
                        this.mDimLayerAlpha = this.mWinDimLayer.mAttrs.dimAmount;
                        StringBuilder sbAppend = new StringBuilder().append("begin force show dimmer ").append(this.mDimLayerAlpha).append(" ").append(this.mWinDimLayer);
                        if (task != null) {
                            packageName2 = "";
                        }
                        debug(sbAppend.append(packageName2).toString(), new Object[0]);
                        return;
                    }
                    StringBuilder sbAppend2 = new StringBuilder().append("dimmer not visible : ").append(this.mWinDimLayer);
                    if (task != null) {
                        packageName2 = "";
                    }
                    debug(sbAppend2.append(packageName2).toString(), new Object[0]);
                }
            }
        } catch (Exception ex) {
            warning("get getDimmingWindow Exception: " + ex, new Object[0]);
        }
    }

    public void createDimLayerShow(WindowState snapshotUsedWindow) {
        DisplayContent displayContent;
        if (this.mForceShowingDimLayer && snapshotUsedWindow != null && (displayContent = defaultDisplayContentLw()) != null && this.mWMS != null) {
            try {
                WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
                WindowManagerService.boostPriorityForLockedSection();
                synchronized (windowManagerGlobalLock) {
                    try {
                        this.mWMS.requestTraversal();
                        SurfaceControl.Transaction t = snapshotUsedWindow.getRootTask().getPendingTransaction();
                        Dimmer mDimmer = displayContent.getDimmer();
                        mDimmer.forceShow(t, snapshotUsedWindow.getRootTask().getSurfaceControl(), this.mDimLayerAlpha);
                        SurfaceControl.Transaction wmTransaction = (SurfaceControl.Transaction) this.mWMS.mTransactionFactory.get();
                        wmTransaction.merge(t);
                        this.mHandler.sendEmptyMessageDelayed(22, SHOW_DIM_TIMEOUT);
                    } catch (Throwable th) {
                        WindowManagerService.resetPriorityAfterLockedSection();
                        throw th;
                    }
                }
                WindowManagerService.resetPriorityAfterLockedSection();
            } catch (Exception e) {
                warning("requestTraversal ", e);
            }
        }
    }

    public float showDimLayerGetForceAlpha(WindowState w, WindowContainer host, float alpha) {
        if (!this.mForceShowingDimLayer || host == null || !host.getName().contains(DIMLAYER_HOST_NAME)) {
            return alpha;
        }
        if (this.mWinDimLayer == w) {
            this.mForceShowingDimLayer = false;
            debug("end force show dimmer " + this.mDimLayerAlpha + " " + w, new Object[0]);
            return alpha;
        }
        return this.mDimLayerAlpha;
    }

    public void showDimTimeOut() {
        if (this.mForceShowingDimLayer) {
            this.mForceShowingDimLayer = false;
            debug("TimeOut end force show dimmer", new Object[0]);
            needTraversal();
        }
    }

    private void showDimLayerAlpha(WindowState snapshotUsedWindow) {
        DisplayContent displayContent;
        if (!this.mForceShowingDimLayer || snapshotUsedWindow == null || (displayContent = defaultDisplayContentLw()) == null) {
            return;
        }
        try {
            SurfaceControl.Transaction t = snapshotUsedWindow.getRootTask().getPendingTransaction();
            Dimmer mDimmer = displayContent.getDimmer();
            mDimmer.forceShow(t, snapshotUsedWindow.getRootTask().getSurfaceControl(), this.mDimLayerAlpha);
        } catch (NullPointerException e) {
            warning("showDimLayerAlpha. Exception: " + e, new Object[0]);
        }
    }

    public boolean fastUnlockForceShowDimLayer(WindowState w, boolean snapshotWinExist, WindowState snapshotUsedWindow) {
        if (!this.mForceShowingDimLayer || w == null || w.mAttrs == null) {
            return false;
        }
        if (snapshotWinExist) {
            if (SnapshotConfig.SNAPSHOT_WINDOW_TITLE.equals(w.mAttrs.getTitle())) {
                showDimLayerAlpha(snapshotUsedWindow);
                return true;
            }
        } else if (snapshotUsedWindow == w) {
            Task task = w.getTask();
            if (task == null || !task.shouldBeVisible((ActivityRecord) null)) {
                this.mForceShowingDimLayer = false;
                debug("topWin invisible end force show dimmer " + w, new Object[0]);
                return false;
            }
            showDimLayerAlpha(snapshotUsedWindow);
            return true;
        }
        return false;
    }

    public void removeDimLayerWin(WindowState win) {
        if (this.mWinDimLayer == win) {
            this.mWinDimLayer = null;
            this.mDimLayerAlpha = 0.0f;
            VSlog.d(TAG, "removeDimLayerWin " + this.mForceShowingDimLayer + " " + win);
            this.mForceShowingDimLayer = false;
        }
    }

    private void needTraversal() {
        if (this.mWMS == null) {
            return;
        }
        try {
            WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    this.mWMS.requestTraversal();
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        } catch (Exception e) {
            warning("requestTraversal ", e);
        }
    }

    private DisplayContent defaultDisplayContentLw() {
        DisplayContent displayContent = null;
        try {
            WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    displayContent = this.mWMS.getDefaultDisplayContentLocked();
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        } catch (Exception ex) {
            warning("getDefaultDisplayContentLocked Exception : " + ex, new Object[0]);
        }
        return displayContent;
    }

    private static void debug(String format, Object... args) {
        VSlog.d(TAG, String.format(format, args));
    }

    private static void info(String format, Object... args) {
        VSlog.i(TAG, String.format(format, args));
    }

    private static void warning(String format, Object... args) {
        VSlog.w(TAG, String.format(format, args));
    }
}
