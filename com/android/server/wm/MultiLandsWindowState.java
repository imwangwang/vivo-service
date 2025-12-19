package com.android.server.wm;

import android.graphics.Rect;
import android.util.VivoMwUtils;

/* loaded from: classes.dex */
public class MultiLandsWindowState {
    private static final String PERMISSION_MULTILANDS_PACKAGE = "com.lbe.security.multilands";
    private static final float SCALE_MODULUS = 0.5f;
    private static final String TAG = "MultiLandsWindowState";
    private final Rect mDimBoundsRect = new Rect();
    private Dimmer mMWDimmer = null;
    final WindowManagerService mService;
    private final WindowState mWinState;
    private VivoMultiLandsWindowService mlService;

    public MultiLandsWindowState(WindowManagerService service, Object w) {
        this.mService = service;
        this.mWinState = (WindowState) w;
        this.mlService = VivoMultiLandsWindowService.getInstance(this.mWinState.getDisplayId());
    }

    public void createMagicWindowDimmer() {
        if (VivoMwUtils.isEnabled(this.mWinState.getDisplayId()) && this.mWinState.mActivityRecord != null && this.mWinState.getParent() != null && this.mlService != null) {
            if ((this.mlService.isPackageEnableMultiLands(this.mWinState.getAttrs().packageName) || this.mService.inDragFullscreenMode(this.mWinState)) && !PERMISSION_MULTILANDS_PACKAGE.equals(this.mWinState.getAttrs().packageName)) {
                this.mMWDimmer = new Dimmer(this.mWinState.getParent());
            }
        }
    }

    public void destoryMagicWindowDimmer() {
        if (hasMWDimmer()) {
            this.mMWDimmer.resetDimStates();
            this.mMWDimmer.dontAnimateExit();
            this.mMWDimmer.updateDims(this.mWinState.getPendingTransaction());
        }
    }

    public boolean isInHideCaptionList() {
        int i = this.mWinState.getDisplayContent().getConfiguration().orientation;
        return false;
    }

    public void stopMagicWindowDimmer() {
        if (hasMWDimmer()) {
            this.mMWDimmer.resetDimStates();
            this.mMWDimmer.updateDims(this.mWinState.getPendingTransaction());
        }
    }

    public boolean updateMagicWindowDimmer() {
        if (!hasMWDimmer()) {
            return false;
        }
        Dimmer dimmer = this.mMWDimmer;
        dimmer.resetDimStates();
        boolean isDimming = false;
        if ((this.mWinState.mAttrs.flags & 2) != 0 && this.mWinState.isVisibleNow() && !this.mWinState.mHidden) {
            isDimming = true;
            dimmer.adjustAppearance(this.mWinState, this.mWinState.mAttrs.dimAmount, 0);
            dimmer.adjustPosition(this.mWinState.getParent(), this.mWinState);
        }
        if (this.mWinState.mActivityRecord != null && this.mWinState.mActivityRecord.findMainWindow(false) != null) {
            WindowState main = this.mWinState.mActivityRecord.findMainWindow(false);
            this.mDimBoundsRect.set(main.getWindowFrames().mDisplayFrame);
        } else {
            this.mDimBoundsRect.set(this.mWinState.getWindowFrames().mDisplayFrame);
        }
        if (this.mWinState.inVivoMagicWindowingMode()) {
            Rect rect = this.mDimBoundsRect;
            rect.right = rect.left + ((int) ((this.mDimBoundsRect.width() * this.mWinState.mMwUsedScaleFactor * this.mWinState.mGlobalScale) + 0.5f));
            Rect rect2 = this.mDimBoundsRect;
            rect2.bottom = rect2.top + ((int) ((this.mDimBoundsRect.height() * this.mWinState.mMwUsedScaleFactor * this.mWinState.mGlobalScale) + 0.5f));
            this.mDimBoundsRect.right -= this.mDimBoundsRect.left;
            this.mDimBoundsRect.top = 0;
            this.mDimBoundsRect.left = 0;
        }
        if (dimmer.getDimBounds() != null) {
            dimmer.getDimBounds().set(this.mDimBoundsRect);
            if (dimmer.updateDims(this.mWinState.getPendingTransaction())) {
                this.mWinState.scheduleAnimation();
            }
        }
        return isDimming;
    }

    public boolean hasMWDimmer() {
        return this.mMWDimmer != null;
    }

    public boolean isNeedMoveAnimation(WindowState windowState) {
        if (windowState == null || windowState.mActivityRecord == null || !windowState.inVivoMagicWindowingMode()) {
            return true;
        }
        return false;
    }
}
