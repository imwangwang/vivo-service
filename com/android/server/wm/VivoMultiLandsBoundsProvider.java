package com.android.server.wm;

import android.graphics.Rect;
import android.os.Debug;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.VivoMwUtils;
import java.util.ArrayList;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoMultiLandsBoundsProvider implements IVivoMultiLandsBoundsProvider {
    private static final String DEF_TAG = "VivoMultilandsBoundsProvider";
    private VivoMultiLandsWindowService mService;
    private final Task mTask;
    private String TAG = DEF_TAG;
    private int mUserId = -1;
    private String mPkgName = null;
    private int mDisplayId = -1;
    private boolean mIsRtl = false;
    private boolean mLastRtl = false;
    private float mRatio = 0.5f;
    private float mLastOtherDeviceRatio = -1.0f;
    private float mMiddleRatio = 0.5f;
    private boolean mIsScale = false;
    private float mScaleRatio = 1.0f;
    private final Rect mLastContainerBounds = new Rect();
    private final Rect mContainerBounds = new Rect();
    private final Rect mDefaultFullScreen = new Rect();
    private final Object mLock = new Object();

    public VivoMultiLandsBoundsProvider(Task task) {
        this.mTask = task;
    }

    private void initMiddleRatio() {
        if (this.mService == null) {
            return;
        }
        if (this.mService.isPadDevice()) {
            this.mMiddleRatio = 0.5f;
            return;
        }
        if (this.mService.isFoldableDevice()) {
            this.mMiddleRatio = 1.0f;
            return;
        }
        if (this.mService.isVirtualDevice()) {
            if (this.mService.isCarVirtual() && "com.tencent.qqmusic".equals(this.mPkgName)) {
                this.mMiddleRatio = 0.6666667f;
            } else {
                this.mMiddleRatio = 0.5f;
            }
        }
    }

    public void onTaskParentChanged(WindowContainer oldParent, WindowContainer newParent) {
        if (!this.mTask.isLeafTask() || newParent == null || newParent.getDisplayContent() == null || newParent.getDisplayContent().getDisplayId() == -1) {
            return;
        }
        this.mDisplayId = this.mTask.getDisplayId();
        this.mService = VivoMultiLandsWindowService.getInstance(this.mDisplayId);
        if (this.mService == null || this.mService.getConfig() == null) {
            return;
        }
        this.mIsRtl = this.mService.getConfig().isRtl();
        this.mUserId = this.mTask.mUserId;
        boolean displayChanged = (oldParent == null || newParent == null || oldParent.getDisplayContent() == newParent.getDisplayContent()) ? false : true;
        if (oldParent != null && !TextUtils.isEmpty(this.mPkgName)) {
            float oldRatio = this.mRatio;
            this.mRatio = getRatio();
            VSlog.d(this.TAG, "onTaskParentChanged: oldRatio=" + oldRatio + ", mRatio=" + this.mRatio + ", displayChanged=" + displayChanged);
            if (displayChanged && oldRatio != this.mRatio) {
                this.mLastOtherDeviceRatio = oldRatio;
                VSlog.d(this.TAG, "onTaskParentChanged: mLastOtherDeviceRatio=" + this.mLastOtherDeviceRatio);
            }
            initMiddleRatio();
            calculateScaleRatio();
        }
        VSlog.d(this.TAG, "onTaskParentChanged: " + this.mTask + ", mUserId=" + this.mUserId + ", mIsRtl=" + this.mIsRtl + ", mRatio=" + this.mRatio + ", oldParent=" + oldParent + ", newParent=" + newParent);
    }

    public void onTaskFirstActivityAdded(ActivityRecord r) {
        if (!checkPrecondition()) {
            return;
        }
        if (this.mTask.realActivity != null) {
            this.mPkgName = this.mTask.realActivity.getPackageName();
        } else {
            this.mPkgName = this.mService.getPackageName(r);
            VSlog.e(this.TAG, "onTaskFirstActivityAdded, add r=" + r + ", but task realActivity is null!");
        }
        VSlog.e(this.TAG, "onTaskFirstActivityAdded, mPkgName=" + this.mPkgName);
        this.mRatio = getRatio();
        initMiddleRatio();
        calculateScaleRatio();
    }

    public void onTaskConfigurationChanged(Rect oldBounds, int oldWindowingMode) {
        if (!checkPrecondition()) {
            return;
        }
        this.mContainerBounds.set(this.mTask.getBounds());
        if (oldBounds != null && !oldBounds.equals(this.mTask.getBounds())) {
            this.mLastContainerBounds.set(oldBounds);
        }
        calculateScaleRatio();
        if (!this.mService.isVirtualDevice()) {
            boolean nowRtl = this.mTask.getConfiguration().getLayoutDirection() == 1;
            if (nowRtl != this.mIsRtl) {
                this.mLastRtl = this.mIsRtl;
            }
            this.mIsRtl = nowRtl;
        }
        VSlog.d(this.TAG, "onTaskConfigurationChanged: " + this.mTask + ", oldBounds = " + oldBounds + ", oldWindowingMode=" + oldWindowingMode + ", mIsRtl=" + this.mIsRtl + ", mLastRtl=" + this.mLastRtl + ", newBounds=" + this.mTask.getBounds());
    }

    public float getScaleRatio() {
        if (checkPrecondition() && this.mService != null && this.mService.isPackageEnableMultiLands(this.mPkgName)) {
            return this.mScaleRatio;
        }
        return 1.0f;
    }

    public boolean isScaleEnable() {
        if (checkPrecondition() && this.mService != null && this.mService.isPackageEnableMultiLands(this.mPkgName)) {
            return this.mIsScale;
        }
        return false;
    }

    private void calculateScaleRatio() {
        synchronized (this.mLock) {
            if (TextUtils.isEmpty(this.mPkgName)) {
                return;
            }
            this.mScaleRatio = 1.0f;
            if (this.mService.isPadDevice() && this.mService.getConfig().isScaled(this.mPkgName)) {
                Rect middleBounds = getMiddleBounds(this.mContainerBounds);
                this.mScaleRatio = calculateScaleRatio(this.mTask, middleBounds);
            }
            this.mIsScale = this.mScaleRatio < 1.0f;
        }
    }

    private static float calculateScaleRatio(Task task, Rect middleBounds) {
        DisplayContent displayContent = task.getDisplayContent();
        if (middleBounds == null || middleBounds.isEmpty() || displayContent == null) {
            return 1.0f;
        }
        DisplayMetrics dm = displayContent.getDisplayMetrics();
        int height = Math.min(dm.widthPixels, dm.heightPixels);
        float scaleRatio = middleBounds.width() / height;
        VSlog.e(DEF_TAG, "calculateScaleRatio, height=" + height + ", middle width=" + middleBounds.width() + ", ratio=" + scaleRatio + ", caller=" + Debug.getCallers(2));
        return scaleRatio;
    }

    private boolean checkPrecondition() {
        if (!this.mTask.isLeafTask()) {
            return false;
        }
        return checkServiceReady();
    }

    private boolean checkServiceReady() {
        return this.mService != null && this.mService.isInited();
    }

    public Rect getBounds(int pos) {
        return getBoundsFromContainerBounds(pos, this.mContainerBounds);
    }

    public Rect getBoundsLasted(int pos) {
        Rect rect;
        synchronized (this.mLock) {
            boolean originRtl = this.mIsRtl;
            float originRatio = this.mRatio;
            Rect lastBounds = this.mLastContainerBounds;
            if (this.mLastRtl != this.mIsRtl) {
                this.mIsRtl = this.mLastRtl;
                lastBounds = this.mLastContainerBounds.isEmpty() ? this.mContainerBounds : this.mLastContainerBounds;
            }
            if (this.mLastOtherDeviceRatio >= 0.0f && this.mLastOtherDeviceRatio != this.mRatio) {
                this.mRatio = this.mLastOtherDeviceRatio;
            }
            rect = getBoundsFromContainerBounds(pos, lastBounds);
            this.mIsRtl = originRtl;
            this.mRatio = originRatio;
            VSlog.d(this.TAG, "getBoundsLasted, pos=" + pos + ", containerBounds=" + lastBounds + ", rect=" + rect);
        }
        return rect;
    }

    public Rect getBoundsSpecScaled(int pos, int specScaleAction) {
        Rect rect;
        synchronized (this.mLock) {
            float tmpScaleValue = this.mScaleRatio;
            this.mScaleRatio = specScaleAction == 1 ? getScaleRatioDefault(this.mTask, this.mService) : 1.0f;
            rect = getBoundsFromContainerBounds(pos, this.mContainerBounds);
            this.mScaleRatio = tmpScaleValue;
        }
        return rect;
    }

    public static Rect getBoundsDefault(Task task, VivoMultiLandsWindowService service, int pos, float scaleRatio) {
        Rect rect = new Rect();
        DisplayContent displayContent = task != null ? task.getDisplayContent() : null;
        if (displayContent == null || service == null) {
            return rect;
        }
        Rect displayBounds = new Rect();
        if (service.isFoldableDevice()) {
            boolean isLand = service.isLandScapeOrientation(task);
            int width = isLand ? VivoMwUtils.FOLDABLE_INTERNAL_SCREEN_HEIGHT : VivoMwUtils.FOLDABLE_INTERNAL_SCREEN_WIDTH;
            int height = isLand ? VivoMwUtils.FOLDABLE_INTERNAL_SCREEN_WIDTH : VivoMwUtils.FOLDABLE_INTERNAL_SCREEN_HEIGHT;
            displayBounds.set(0, 0, width, height);
        } else {
            DisplayMetrics dm = displayContent.getDisplayMetrics();
            int width2 = Math.max(dm.widthPixels, dm.heightPixels);
            int height2 = Math.min(dm.widthPixels, dm.heightPixels);
            displayBounds.set(0, 0, width2, height2);
        }
        Rect rect2 = calculateBoundsLocked(service, pos, 0.5f, displayBounds, scaleRatio);
        VSlog.d(DEF_TAG, "getBoundsDefault, pos=" + pos + ", display=" + displayBounds + ", rect=" + rect2);
        return rect2;
    }

    public static float getScaleRatioDefault(Task task, VivoMultiLandsWindowService service) {
        DisplayContent displayContent = task != null ? task.getDisplayContent() : null;
        if (displayContent == null || service == null || service.isFoldableDevice()) {
            return 1.0f;
        }
        DisplayMetrics dm = displayContent.getDisplayMetrics();
        int width = Math.max(dm.widthPixels, dm.heightPixels);
        int height = Math.min(dm.widthPixels, dm.heightPixels);
        Rect middleBounds = calculateBoundsLocked(service, 3, 0.5f, new Rect(0, 0, width, height), 1.0f);
        return calculateScaleRatio(task, middleBounds);
    }

    private Rect getBoundsFromContainerBounds(int pos, Rect containerBounds) {
        synchronized (this.mLock) {
            try {
                if (pos == 1) {
                    return getMasterBounds(containerBounds);
                }
                if (pos == 2) {
                    return getSlaveBounds(containerBounds);
                }
                if (pos == 3) {
                    return getMiddleBounds(containerBounds);
                }
                return getFullBounds(containerBounds);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public int getPosition(Rect bounds) {
        int pos = getPositionFromContainerBounds(bounds, this.mContainerBounds);
        return pos;
    }

    public int getPositionLasted(Rect prevBounds) {
        int pos;
        synchronized (this.mLock) {
            boolean originRtl = this.mIsRtl;
            float originRatio = this.mRatio;
            Rect lastBounds = this.mLastContainerBounds;
            if (this.mLastRtl != this.mIsRtl) {
                this.mIsRtl = this.mLastRtl;
                lastBounds = this.mLastContainerBounds.isEmpty() ? this.mContainerBounds : this.mLastContainerBounds;
                VSlog.d(this.TAG, "getPositionLasted, rtl=" + this.mIsRtl + ", lastBounds=" + lastBounds);
            }
            if (this.mLastOtherDeviceRatio >= 0.0f && this.mLastOtherDeviceRatio != this.mRatio) {
                this.mRatio = this.mLastOtherDeviceRatio;
                VSlog.d(this.TAG, "getPositionLasted, mLastOtherDeviceRatio=" + this.mLastOtherDeviceRatio);
            }
            pos = getPositionFromContainerBounds(prevBounds, lastBounds);
            this.mIsRtl = originRtl;
            this.mRatio = originRatio;
            VSlog.d(this.TAG, "getPositionLasted, prevBounds=" + prevBounds + ", containerBounds=" + lastBounds + ", position=" + pos);
        }
        return pos;
    }

    public void resetLastFlags() {
        VSlog.d(this.TAG, "resetLastFlags, mIsRtl=" + this.mIsRtl + ", mLastOtherDeviceRatio=" + this.mLastOtherDeviceRatio);
        this.mLastRtl = this.mIsRtl;
        this.mLastOtherDeviceRatio = -1.0f;
    }

    private int getPositionFromContainerBounds(Rect targetBounds, Rect containerBounds) {
        synchronized (this.mLock) {
            if (targetBounds == null) {
                return 5;
            }
            if (!targetBounds.equals(getFullBounds(containerBounds)) && !targetBounds.equals(this.mDefaultFullScreen)) {
                if (targetBounds.equals(getMiddleBounds(containerBounds))) {
                    return 3;
                }
                if (targetBounds.equals(getMasterBounds(containerBounds))) {
                    return 1;
                }
                return targetBounds.equals(getSlaveBounds(containerBounds)) ? 2 : 0;
            }
            return 5;
        }
    }

    private Rect getFullBounds(Rect containerBounds) {
        Rect rectCalculateBoundsLocked;
        synchronized (this.mLock) {
            rectCalculateBoundsLocked = calculateBoundsLocked(5, 0.0f, containerBounds);
        }
        return rectCalculateBoundsLocked;
    }

    private Rect getMasterBounds(Rect containerBounds) {
        Rect rectCalculateBoundsLocked;
        synchronized (this.mLock) {
            int pos = !this.mIsRtl ? 1 : 2;
            float ratio = !this.mIsRtl ? this.mRatio : 1.0f - this.mRatio;
            rectCalculateBoundsLocked = calculateBoundsLocked(pos, ratio, containerBounds);
        }
        return rectCalculateBoundsLocked;
    }

    private Rect getSlaveBounds(Rect containerBounds) {
        Rect rectCalculateBoundsLocked;
        synchronized (this.mLock) {
            int pos = !this.mIsRtl ? 2 : 1;
            float ratio = !this.mIsRtl ? this.mRatio : 1.0f - this.mRatio;
            rectCalculateBoundsLocked = calculateBoundsLocked(pos, ratio, containerBounds);
        }
        return rectCalculateBoundsLocked;
    }

    private Rect getMiddleBounds(Rect containerBounds) {
        Rect rectCalculateBoundsLocked;
        synchronized (this.mLock) {
            rectCalculateBoundsLocked = calculateBoundsLocked(3, this.mMiddleRatio, containerBounds);
        }
        return rectCalculateBoundsLocked;
    }

    public List<Rect> getFreeDragBoundsByPos(int dividerMiddleX) {
        List<Rect> boundsRect;
        synchronized (this.mLock) {
            boundsRect = new ArrayList<>();
            float draggedRatio = getRatioByPos(dividerMiddleX);
            Rect masterRect = calculateBoundsLocked(1, draggedRatio, this.mContainerBounds);
            Rect slaveRect = calculateBoundsLocked(2, draggedRatio, this.mContainerBounds);
            boundsRect.add(masterRect);
            boundsRect.add(slaveRect);
        }
        return boundsRect;
    }

    private float getRatioByPos(int dividerMiddleX) {
        if (this.mService == null || !this.mService.isInited()) {
            return 0.5f;
        }
        int lP = this.mContainerBounds.left == 0 ? this.mService.getConfig().getSystemConfig().mLeftPadding : 0;
        if (this.mContainerBounds.top == 0) {
            int i = this.mService.getConfig().getSystemConfig().mTopPadding;
        }
        int rP = this.mService.getConfig().getSystemConfig().mRightPadding;
        int i2 = this.mService.getConfig().getSystemConfig().mBottomPadding;
        int mP = this.mService.getConfig().getDragMiddlePadding();
        int w = this.mContainerBounds.width();
        this.mContainerBounds.height();
        int contentWForSplit = ((w - lP) - rP) - mP;
        int leftZoneW = (dividerMiddleX - (mP / 2)) - lP;
        if (this.mContainerBounds.left == 0 && this.mService.mLastNavBarPosition == 1) {
            contentWForSplit -= this.mService.mNavHeightOnLeft;
            leftZoneW -= this.mService.mNavHeightOnLeft;
        }
        return leftZoneW / contentWForSplit;
    }

    private static int getFormattedHalfValue(int value) {
        return (int) ((value / 2.0f) + 0.5f);
    }

    public void updateRatioByPos(int dividerMiddleX) {
        synchronized (this.mLock) {
            this.mRatio = getRatioByPos(dividerMiddleX);
            if (this.mIsRtl) {
                this.mRatio = 1.0f - this.mRatio;
            }
            if (this.mRatio <= 0.0f || this.mRatio >= 1.0d) {
                VSlog.w(this.TAG, "updateRatioByPos, error ratio: " + this.mRatio + ", middlex=" + dividerMiddleX + ", bounds=" + this.mContainerBounds);
                this.mRatio = getRatio();
            }
        }
        String ratioKey = genAppRatioKey();
        VSlog.d(this.TAG, "updateRatioByPos, ratioKey=" + ratioKey + ", mRatio=" + this.mRatio + ", dividerMiddleX=" + dividerMiddleX);
        if (!TextUtils.isEmpty(ratioKey) && checkServiceReady()) {
            VSlog.d(this.TAG, "updateRatioByPos, ratioKey=" + ratioKey + ", mRatio=" + this.mRatio + ", dividerMiddleX=" + dividerMiddleX);
            this.mService.getConfig().getDragRatioSpUtil().saveOrUpdateRatioRecord(ratioKey, this.mRatio);
        }
    }

    private Rect calculateBoundsLocked(int pos, float ratio, Rect containerBounds) {
        return calculateBoundsLocked(this.mService, pos, ratio, containerBounds, this.mScaleRatio);
    }

    private static Rect calculateBoundsLocked(VivoMultiLandsWindowService service, int pos, float ratio, Rect containerBounds, float scaleRatio) {
        int leftBoundsRight;
        if (service == null || !service.isInited()) {
            return new Rect();
        }
        int lP = containerBounds.left == 0 ? service.getConfig().getSystemConfig().mLeftPadding : 0;
        int tP = containerBounds.top == 0 ? service.getConfig().getSystemConfig().mTopPadding : 0;
        int rP = service.getConfig().getSystemConfig().mRightPadding;
        int bP = service.getConfig().getSystemConfig().mBottomPadding;
        int mP = service.getConfig().getDragMiddlePadding();
        Rect result = new Rect();
        int w = containerBounds.width();
        containerBounds.height();
        int contentW = ((w - lP) - rP) - mP;
        int leftRatioW = (int) ((contentW * ratio) + 0.5f);
        int leftBase = containerBounds.left + lP;
        int topBase = containerBounds.top + tP;
        int rightBase = containerBounds.right - rP;
        int tP2 = containerBounds.bottom;
        int bottomBase = tP2 - bP;
        int leftBoundsRight2 = leftBase + leftRatioW;
        if (containerBounds.left == 0 && service.mLastNavBarPosition == 1) {
            leftRatioW = (int) (((contentW - service.mNavHeightOnLeft) * ratio) + 0.5f);
            int leftBoundsRight3 = service.mNavHeightOnLeft + leftBase + leftRatioW;
            leftBoundsRight = leftBoundsRight3;
        } else {
            leftBoundsRight = leftBoundsRight2;
        }
        if (pos == 1) {
            result.set(leftBase, topBase, leftBoundsRight, bottomBase);
        } else if (pos == 2) {
            result.set(leftBoundsRight + mP, topBase, rightBase, bottomBase);
        } else if (pos == 3 && ratio < 1.0f) {
            int padding = (w - leftRatioW) / 2;
            int i = containerBounds.left + padding;
            int leftBoundsRight4 = containerBounds.left;
            result.set(i, topBase, leftBoundsRight4 + padding + leftRatioW, bottomBase);
        } else {
            result.set(leftBase, topBase, rightBase, bottomBase);
        }
        if (scaleRatio < 1.0f && (pos == 1 || pos == 2 || pos == 3)) {
            result.set(result.left, result.top, result.left + scaleLength(scaleRatio, result.right - result.left), result.top + scaleLength(scaleRatio, result.bottom - result.top));
        }
        return result;
    }

    private static int scaleLength(float scaleRatio, int originLength) {
        if (scaleRatio < 1.0f) {
            return (int) ((originLength / scaleRatio) + 0.5f);
        }
        return originLength;
    }

    private float getRatio() {
        String ratioKey = genAppRatioKey();
        float ratio = this.mService.getConfig().getDragRatioSpUtil().getRecordRatio(ratioKey);
        VSlog.d(this.TAG, "getRatio, ratio=" + ratio + ", ratioKey=" + ratioKey + ", mPkgName=" + this.mPkgName);
        if (ratio <= 0.0f || ratio >= 1.0d || !this.mService.getConfig().isDraggable(this.mPkgName)) {
            ratio = this.mService.getConfig().getDefaultGravityRatio(this.mPkgName);
        }
        VSlog.d(this.TAG, "getRatio2, ratio=" + ratio + ", ratioKey=" + ratioKey + ", mPkgName=" + this.mPkgName);
        return ratio;
    }

    private String genAppRatioKey() {
        String displayName;
        DisplayContent dc = this.mTask.getDisplayContent();
        if (dc == null) {
            return null;
        }
        if (isVirtualDevice()) {
            displayName = VivoWmsFoldUiUtil.COLON_SEPARATOR + (this.mService.isPadVirtual() ? "vivomirrorscreen" : this.mTask.getDisplayContent().getDisplay().getName());
        } else {
            displayName = "";
        }
        return this.mPkgName + VivoWmsFoldUiUtil.COLON_SEPARATOR + this.mUserId + displayName;
    }

    public boolean isVirtualDevice() {
        return (this.mTask == null || this.mTask.getDisplayContent() == null || this.mTask.getDisplayContent().getDisplayId() < 90000) ? false : true;
    }
}
