package com.android.server.wm;

import android.app.ActivityTaskManager;
import android.graphics.Point;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Debug;
import android.util.VivoFreeformUtil;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFreeformTask implements Comparable<VivoFreeformTask> {
    public static final int STATE_IDLE = 0;
    public static final int STATE_LANDSCAPE_MINI = 3;
    public static final int STATE_LANDSCAPE_REGULAR = 1;
    public static final int STATE_PORTRAIT_MINI = 4;
    public static final int STATE_PORTRAIT_REGULAR = 2;
    private static final String TAG = "VivoFreeformTask";
    private String mScreenId;
    private final Task mTask;
    private Type mType;
    private VivoFreeformWindowManager mVivoFreeformWindowManager;
    private float mScale = 1.0f;
    private boolean mIsLandscapeFreeformMode = false;
    private boolean mIsMiniWindowMode = false;
    private int mAnimationType = 0;
    private boolean mIsUnMinimizedVivoFreeformFromLauncher = false;
    private Rect mBeforeLandscapeModeRect = new Rect();
    private Rect mLandScapeModeRect = new Rect();
    private int mOriginalStateOfMiniFreeform = 0;
    private int mOriginalStateOfMinimized = 0;
    private int mOriginalDisplayIdOfMinimized = 0;
    private Rect mRecordRegularFreeformBoundsInLandscape = new Rect();
    private Rect mRecordRegularFreeformBoundsInPortrait = new Rect();
    private Rect mRecordMiniFreeformBoundsInLandscape = new Rect();
    private Rect mRecordMiniFreeformBoundsInPortrait = new Rect();
    private Rect mDisplayBounds = new Rect();
    private int mSpecialFreeformMode = 0;

    enum Type {
        NORMAL,
        GAMEPIP,
        SPECIAL
    }

    public VivoFreeformTask(VivoFreeformWindowManager vivoFreeformWindowManager, Task task, Type type) {
        this.mVivoFreeformWindowManager = vivoFreeformWindowManager;
        this.mTask = task;
        this.mType = type;
    }

    public Task getTask() {
        return this.mTask;
    }

    public Type getType() {
        return this.mType;
    }

    public void setType(Type type) {
        this.mType = type;
    }

    public void setScale(float scale) {
        if (VivoFreeformUtil.DEBUG && scale != this.mScale) {
            VSlog.d(TAG, this.mTask + " setScale < from " + this.mScale + "  to " + scale + "  > ", new Throwable("setScale"));
        }
        if ((!VivoFreeformUtils.sIsPadDevice && !this.mVivoFreeformWindowManager.isUnFoldableState() && scale > 1.0f) || scale < 0.05f) {
            scale = 1.0f;
        }
        this.mScale = scale;
        if (this.mTask != null && this.mTask.getTopLeafTask().getMlDivider() != null) {
            this.mTask.getTopLeafTask().getMlDivider().updateScaledRatioInFrame(scale);
        }
    }

    public float getScale() {
        return this.mScale;
    }

    public Rect getDisplayBounds() {
        return this.mDisplayBounds;
    }

    public void setDisplayBounds(Rect displayBounds) {
        setDisplayBounds(displayBounds, true);
    }

    public void setDisplayBounds(Rect displayBounds, boolean isNeedRecordFreeformBounds) {
        if (VivoFreeformUtil.DEBUG) {
            VSlog.d(TAG, this.mTask + " setDisplayBounds < from " + this.mDisplayBounds + "  to " + displayBounds + "  > ", new Throwable("setDisplayBounds"));
        }
        this.mDisplayBounds.set(displayBounds);
        if (isNeedRecordFreeformBounds) {
            recordFreeformBounds(displayBounds);
        }
        if (this.mTask != null && this.mTask.getTopLeafTask().getMlDivider() != null) {
            this.mTask.getTopLeafTask().getMlDivider().updateOffsetPosInFrame(new Point(displayBounds.left, displayBounds.top));
        }
    }

    public void setIsLandscapeFreeformMode(boolean isLandscapeFreeformMode) {
        if (VivoFreeformUtil.DEBUG && this.mIsLandscapeFreeformMode != isLandscapeFreeformMode) {
            VSlog.d(TAG, this.mTask + " setIsLandscapeFreeformMode < from " + this.mIsLandscapeFreeformMode + "  to " + isLandscapeFreeformMode + "  > ", new Throwable("isLandscapeFreeformMode"));
        }
        this.mIsLandscapeFreeformMode = isLandscapeFreeformMode;
    }

    public boolean getIsLandscapeFreeformMode() {
        return this.mIsLandscapeFreeformMode;
    }

    public void setIsMiniWindowMode(boolean isMiniWindowMode) {
        if (VivoFreeformUtil.DEBUG && this.mIsMiniWindowMode != isMiniWindowMode) {
            VSlog.d(TAG, this.mTask + " setIsMiniWindowMode < from " + this.mIsMiniWindowMode + "  to " + isMiniWindowMode + "  > ", new Throwable("setIsMiniWindowMode"));
        }
        this.mIsMiniWindowMode = isMiniWindowMode;
    }

    public boolean getIsMiniWindowMode() {
        return this.mIsMiniWindowMode;
    }

    public void setAnimationType(int type) {
        this.mAnimationType = type;
    }

    public int getAnimationType() {
        return this.mAnimationType;
    }

    public void resetAllRecordBounds() {
        VSlog.d(TAG, "VivoFreeformTask-resetAllRecordBounds, callers = " + Debug.getCallers(5));
        this.mOriginalStateOfMiniFreeform = 0;
        this.mRecordRegularFreeformBoundsInLandscape.setEmpty();
        this.mRecordRegularFreeformBoundsInPortrait.setEmpty();
        this.mRecordMiniFreeformBoundsInLandscape.setEmpty();
        this.mRecordMiniFreeformBoundsInPortrait.setEmpty();
    }

    public void setRegularFreeformBounds(Rect bounds, boolean isLandscape) {
        if (isLandscape) {
            if (VivoFreeformUtil.DEBUG) {
                VSlog.d(TAG, this.mTask + " setRegularFreeformBounds of landscape < from " + this.mRecordRegularFreeformBoundsInLandscape + " to " + bounds + " > ", new Throwable("setRegularFreeformBounds"));
            }
            this.mRecordRegularFreeformBoundsInLandscape.set(bounds);
        } else {
            if (VivoFreeformUtil.DEBUG) {
                VSlog.d(TAG, this.mTask + " setRegularFreeformBounds of portrait < from " + this.mRecordRegularFreeformBoundsInPortrait + " to " + bounds + " > ", new Throwable("setRegularFreeformBounds"));
            }
            this.mRecordRegularFreeformBoundsInPortrait.set(bounds);
        }
    }

    public Rect getRegularFreeformBounds(boolean isLandscape) {
        return isLandscape ? this.mRecordRegularFreeformBoundsInLandscape : this.mRecordRegularFreeformBoundsInPortrait;
    }

    public void setMiniFreeformBounds(Rect bounds, boolean isLandscape) {
        VSlog.d(TAG, "VivoFreeformTask-setMiniFreeformBounds: bounds = " + bounds + ", isLandscape = " + isLandscape);
        if (isLandscape) {
            this.mRecordMiniFreeformBoundsInLandscape.set(bounds);
        } else {
            this.mRecordMiniFreeformBoundsInPortrait.set(bounds);
        }
    }

    public Rect getMiniFreeformBounds(boolean isLandscape) {
        return isLandscape ? this.mRecordMiniFreeformBoundsInLandscape : this.mRecordMiniFreeformBoundsInPortrait;
    }

    public void setOriginalStateOfMiniFreeform(int state) {
        VSlog.d(TAG, "VivoFreeformTask-setOriginalStateOfMiniFreeform: state = " + state);
        this.mOriginalStateOfMiniFreeform = state;
    }

    public int getOriginalStateOfMiniFreeform() {
        return this.mOriginalStateOfMiniFreeform;
    }

    public void setOriginalStateOfMinimized(int state) {
        VSlog.d(TAG, "VivoFreeformTask-setOriginalStateOfMinimized: state = " + state);
        this.mOriginalStateOfMinimized = state;
    }

    public int getOriginalStateOfMinimized() {
        return this.mOriginalStateOfMinimized;
    }

    public void setOriginalDisplayIdOfMinimized(int displayId) {
        VSlog.d(TAG, "VivoFreeformTask-setOriginalDisplayIdOfMinimized: state = " + displayId);
        this.mOriginalDisplayIdOfMinimized = displayId;
    }

    public int getOriginalDisplayIdOfMinimized() {
        return this.mOriginalDisplayIdOfMinimized;
    }

    public Bundle getPersistenceBoundsBundle() {
        if (this.mTask != null && !this.mRecordRegularFreeformBoundsInLandscape.isEmpty()) {
            Bundle bundle = new Bundle();
            bundle.putString(VivoFreeformPackageBoundsPersistence.FREEFORM_PACKAGE_NAME, VivoFreeformTaskBoundsUtils.getPackageNameFromTask(this.mTask));
            bundle.putInt(VivoFreeformPackageBoundsPersistence.FREEFORM_USER_ID, this.mTask.mUserId);
            bundle.putInt(VivoFreeformPackageBoundsPersistence.FREEFORM_DISPLAY_ID, this.mOriginalDisplayIdOfMinimized);
            bundle.putInt(VivoFreeformPackageBoundsPersistence.FREEFORM_BOUNDS_LEFT, this.mRecordRegularFreeformBoundsInLandscape.left);
            bundle.putInt(VivoFreeformPackageBoundsPersistence.FREEFORM_BOUNDS_RIGHT, this.mRecordRegularFreeformBoundsInLandscape.right);
            bundle.putInt(VivoFreeformPackageBoundsPersistence.FREEFORM_BOUNDS_TOP, this.mRecordRegularFreeformBoundsInLandscape.top);
            bundle.putInt(VivoFreeformPackageBoundsPersistence.FREEFORM_BOUNDS_BOTTOM, this.mRecordRegularFreeformBoundsInLandscape.bottom);
            bundle.putBoolean(VivoFreeformPackageBoundsPersistence.FREEFORM_LANDSCAPE_MODE, this.mIsLandscapeFreeformMode);
            bundle.putBoolean(VivoFreeformPackageBoundsPersistence.FREEFORM_MINIMIZED_STATE, this.mTask.isFreeformAndMinimized());
            return bundle;
        }
        VSlog.d(TAG, "VivoFreeformTask-getPersistenceBoundsBundle skip save: bounds = " + this.mRecordRegularFreeformBoundsInLandscape + ", task = " + this.mTask);
        return null;
    }

    public void saveLandscapeBoundsToPersistenceIfNeeded() {
        Bundle bundle = getPersistenceBoundsBundle();
        if (bundle != null) {
            this.mVivoFreeformWindowManager.updatePersistencePackageBounds(bundle);
        }
    }

    public int getSpecialVivoFreeformMode() {
        return this.mSpecialFreeformMode;
    }

    public void setSpecialVivoFreeformMode(int mSpecialFreeformMode) {
        this.mSpecialFreeformMode = mSpecialFreeformMode;
    }

    public Bundle toBundle() {
        int orientation;
        Bundle b = new Bundle();
        if (this.mTask != null) {
            ActivityTaskManager.RootTaskInfo taskInfo = this.mTask.mWmService.mRoot.getRootTaskInfo(this.mTask.mTaskId);
            b.putInt("vivo_freeform_type", this.mType.ordinal());
            b.putFloat("vivo_freeform_scale", this.mScale);
            b.putBoolean("is_minimized", this.mTask.isFreeformAndMinimized());
            b.putBoolean("is_freeform_landscape_mode", this.mIsLandscapeFreeformMode);
            b.putBoolean("is_freeform_mini_window_mode", this.mIsMiniWindowMode);
            if (this.mTask.getDisplayArea() != null) {
                int logicalHeight = this.mTask.getDisplayArea().mDisplayContent.getDisplayInfo().logicalHeight;
                int logicalWidth = this.mTask.getDisplayArea().mDisplayContent.getDisplayInfo().logicalWidth;
                if (logicalHeight > logicalWidth) {
                    orientation = 1;
                } else {
                    orientation = 2;
                }
                b.putInt("vivo_freeform_orientation", orientation);
            }
            b.putParcelable("vivo_freeform_task_info", taskInfo);
            b.putParcelable("before_landscape_mode_rect", this.mBeforeLandscapeModeRect);
            b.putParcelable("landscape_mode_rect", this.mLandScapeModeRect);
            Rect taskDisplayBounds = new Rect(this.mDisplayBounds);
            b.putParcelable("current_task_bound", taskDisplayBounds);
            b.putInt("special_freeform_mode", this.mSpecialFreeformMode);
        }
        return b;
    }

    @Override // java.lang.Comparable
    public int compareTo(VivoFreeformTask candidate) {
        WindowContainer parent;
        if (getTask() == null || candidate == null || candidate.getTask() == null || (parent = getTask().getParent()) == null) {
            return 0;
        }
        if (parent.mChildren.indexOf(getTask()) < parent.mChildren.indexOf(candidate.getTask())) {
            return -1;
        }
        return parent.mChildren.indexOf(getTask()) == parent.mChildren.indexOf(candidate.getTask()) ? 0 : 1;
    }

    public String toString() {
        StringBuilder sb = new StringBuilder(128);
        sb.append("VivoFreeformTask{");
        if (this.mTask != null) {
            sb.append(" name=");
            sb.append(this.mTask.toString());
            sb.append(" Type=");
            sb.append(this.mType.toString());
            sb.append(" Scale=");
            sb.append(this.mScale);
            sb.append(" DisplayBounds=");
            sb.append(this.mDisplayBounds);
            sb.append(" isLandscapeFreeformMode=");
            sb.append(this.mIsLandscapeFreeformMode);
            sb.append(" isMiniWindwoState=");
            sb.append(this.mIsMiniWindowMode);
            sb.append(" mScreenId=");
            sb.append(this.mScreenId);
            sb.append(" mBeforeLandscapeModeRect=");
            sb.append(this.mBeforeLandscapeModeRect);
            sb.append(" mLandScapeModeRect=");
            sb.append(this.mLandScapeModeRect);
            sb.append(" mSpecialFreeformMode=");
            sb.append(this.mSpecialFreeformMode);
        }
        sb.append('}');
        return sb.toString();
    }

    public void setBeforeLandscapeModeRect(Rect mBeforeLandscapeModeRect) {
        this.mBeforeLandscapeModeRect = mBeforeLandscapeModeRect;
    }

    public void setLandScapeModeRect(Rect mLandScapeModeRect) {
        this.mLandScapeModeRect = mLandScapeModeRect;
    }

    public boolean isUnMinimizedVivoFreeformFromLauncher() {
        return this.mIsUnMinimizedVivoFreeformFromLauncher;
    }

    public void setUnMinimizedVivoFreeformFromLauncher(boolean isFromLauncher) {
        this.mIsUnMinimizedVivoFreeformFromLauncher = isFromLauncher;
    }

    private void recordFreeformBounds(Rect displayBounds) {
        if (this.mTask == null || this.mTask.getDisplayContent() == null) {
            return;
        }
        boolean landscapeScreen = VivoFreeformTaskBoundsUtils.isLandscapeScreen(this.mTask);
        if (this.mVivoFreeformWindowManager.isLessThanFreeformMiniWindowCritical(displayBounds, this.mTask.getDisplayContent().getRotation(), VivoFreeformUtils.isLandscapeFreeformMode(this.mTask.getTopRealVisibleActivity()))) {
            setMiniFreeformBounds(displayBounds, landscapeScreen);
        } else {
            setRegularFreeformBounds(displayBounds, landscapeScreen);
        }
    }
}
