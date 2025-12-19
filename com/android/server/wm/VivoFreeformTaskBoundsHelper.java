package com.android.server.wm;

import android.app.ActivityManager;
import android.content.res.Resources;
import android.graphics.Point;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Debug;
import android.util.ArrayMap;
import android.util.DisplayMetrics;
import android.util.FtDeviceInfo;
import android.util.TypedValue;
import android.util.VivoFreeformUtil;
import android.view.InsetsState;
import com.android.server.wm.VivoFreeformPackageBoundsPersistence;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFreeformTaskBoundsHelper {
    private static final String FREEFORM_BOUNDS_BOTTOM = "freeform_bounds_bottom";
    private static final String FREEFORM_BOUNDS_LEFT = "freeform_bounds_left";
    private static final String FREEFORM_BOUNDS_RIGHT = "freeform_bounds_right";
    private static final String FREEFORM_BOUNDS_TOP = "freeform_bounds_top";
    private static final String FREEFORM_ROOT_TASK_INFO = "freeform_root_taskinfo";
    private static final String FREEFORM_ROOT_TASK_REAL_BOUND = "freeform_real_bound";
    private static final String FREEFORM_TASK_ID = "freeform_task_id";
    private static final String TAG = "VivoFreeformTaskBoundsHelper";
    private final VivoFreeformGesturesHelper mHelper;
    private final VivoFreeformPackageBoundsPersistence mPkgBoundsPersistence;
    private final WindowManagerService mWMService;
    private Map<Integer, Rect> tempBoundsMap = new ArrayMap();
    private int tempFromRotation = -1;
    private int tempToRotation = -1;

    public VivoFreeformTaskBoundsHelper(WindowManagerService wMService, VivoFreeformGesturesHelper helper) {
        this.mWMService = wMService;
        this.mHelper = helper;
        this.mPkgBoundsPersistence = VivoFreeformPackageBoundsPersistence.getInstance(this.mWMService);
    }

    public Rect getRegularFreeformDefaultBoundsOfLargeScreen(boolean isLandscape, boolean isLandscapeFreeformMode, boolean isInRightHalfScreen, Rect screenSize) {
        Rect resultBounds = new Rect();
        if (isLandscape) {
            if (isLandscapeFreeformMode) {
                resultBounds.set(this.mHelper.calculateMiddleBoundsOfHalfScreen(isInRightHalfScreen, this.mHelper.mFreeformLandScrnLandWinDefWidth, this.mHelper.mFreeformLandScrnLandWinDefHeight, screenSize));
            } else {
                resultBounds.set(this.mHelper.calculateMiddleBoundsOfHalfScreen(isInRightHalfScreen, this.mHelper.mFreeformLandScrnPortWinDefWidth, this.mHelper.mFreeformLandScrnPortWinDefHeight, screenSize));
            }
        } else if (isLandscapeFreeformMode) {
            resultBounds.set(this.mHelper.calculateMiddleBoundsOfHalfScreen(isInRightHalfScreen, this.mHelper.mFreeformPortScrnLandWinDefWidth, this.mHelper.mFreeformPortScrnLandWinDefHeight, screenSize));
        } else {
            resultBounds.set(this.mHelper.calculateMiddleBoundsOfHalfScreen(isInRightHalfScreen, this.mHelper.mFreeformPortScrnPortWinDefWidth, this.mHelper.mFreeformPortScrnPortWinDefHeight, screenSize));
        }
        VSlog.d(TAG, "getRegularFreeformDefaultBoundsOfLargeScreen: isLandscape = " + isLandscape + ", isLandscapeFreeformMode = " + isLandscapeFreeformMode + ",isInRightHalfScreen = " + isInRightHalfScreen + ", screenSize = " + screenSize + ", bounds = " + resultBounds);
        return resultBounds;
    }

    public Rect getRegularFreeformDefaultBoundsOfRegularScreen(boolean isLandscape, boolean isLandscapeFreeformMode, Rect screenSize) {
        Rect resultBounds = new Rect();
        if (isLandscape) {
            if (isLandscapeFreeformMode) {
                resultBounds.set(this.mHelper.calculateMiddleBoundsOfHalfScreen(true, this.mHelper.mFreeformLandScrnLandWinDefWidth, this.mHelper.mFreeformLandScrnLandWinDefHeight, screenSize));
            } else {
                resultBounds.set(this.mHelper.calculateMiddleBoundsOfHalfScreen(true, this.mHelper.mFreeformLandScrnPortWinDefWidth, this.mHelper.mFreeformLandScrnPortWinDefHeight, screenSize));
            }
        } else if (isLandscapeFreeformMode) {
            resultBounds.set(this.mHelper.calculateMiddleBoundsOfFullScreen(this.mHelper.mFreeformPortScrnLandWinDefWidth, this.mHelper.mFreeformPortScrnLandWinDefHeight, screenSize));
        } else {
            resultBounds.set(this.mHelper.calculateMiddleBoundsOfFullScreen(this.mHelper.mFreeformPortScrnPortWinDefWidth, this.mHelper.mFreeformPortScrnPortWinDefHeight, screenSize));
        }
        VSlog.d(TAG, "getRegularFreeformDefaultBoundsOfRegularScreen: isLandscape = " + isLandscape + ", isLandscapeFreeformMode = " + isLandscapeFreeformMode + ", screenSize = " + screenSize + ", bounds = " + resultBounds);
        return resultBounds;
    }

    public Rect getMiniFreeformDefaultBounds(boolean isLandscape, boolean isLandscapeFreeformMode, Rect screenSize, int specialModeType) throws Resources.NotFoundException {
        if (screenSize == null || screenSize.isEmpty()) {
            int rotation = this.mWMService.getDefaultDisplayRotation();
            screenSize = getScreenSize(rotation, rotation);
        }
        Rect resultBounds = new Rect();
        Point miniFreeformGap = new Point(this.mHelper.mMiniFreeformDefaultGapWidth, this.mHelper.mMiniFreeformDefaultGapHeight);
        if (specialModeType == 1) {
            resultBounds.set(this.mHelper.calculateRightTopBoundsOfFullScreen(this.mHelper.mPhoneGPTFreeformPortScrnPortWinMinWidth, this.mHelper.mPhoneGPTFreeformPortScrnPortWinMinHeight, screenSize, miniFreeformGap));
        } else if (isLandscape) {
            if (isLandscapeFreeformMode) {
                resultBounds.set(this.mHelper.calculateRightTopBoundsOfFullScreen(this.mHelper.mFreeformLandScrnLandWinMinWidth, this.mHelper.mFreeformLandScrnLandWinMinHeight, screenSize, miniFreeformGap));
            } else {
                resultBounds.set(this.mHelper.calculateRightTopBoundsOfFullScreen(this.mHelper.mFreeformLandScrnPortWinMinWidth, this.mHelper.mFreeformLandScrnPortWinMinHeight, screenSize, miniFreeformGap));
            }
        } else if (isLandscapeFreeformMode) {
            resultBounds.set(this.mHelper.calculateRightTopBoundsOfFullScreen(this.mHelper.mFreeformPortScrnLandWinMinWidth, this.mHelper.mFreeformPortScrnLandWinMinHeight, screenSize, miniFreeformGap));
        } else {
            resultBounds.set(this.mHelper.calculateRightTopBoundsOfFullScreen(this.mHelper.mFreeformPortScrnPortWinMinWidth, this.mHelper.mFreeformPortScrnPortWinMinHeight, screenSize, miniFreeformGap));
        }
        Rect resultBounds2 = this.mHelper.offsetStatusBarIfNeeded(resultBounds, isLandscape);
        VSlog.d(TAG, "getMiniFreeformDefaultBounds: isLandscape = " + isLandscape + ", isLandscapeFreeformMode = " + isLandscapeFreeformMode + ", screenSize = " + screenSize + ", bounds = " + resultBounds2 + ", specialModeType = " + specialModeType);
        return resultBounds2;
    }

    public Rect getFreeformDefaultBounds(boolean z, boolean z2, boolean z3, int i, int i2) throws Resources.NotFoundException {
        Rect vivoFreeformTaskDisplayBounds;
        Rect miniFreeformDefaultBounds;
        DisplayContent defaultDisplayContentLocked = this.mWMService.getDefaultDisplayContentLocked();
        boolean z4 = VivoFreeformUtils.sIsPadDevice || (VivoFreeformUtils.isFoldDev() && !"local:secondary".equals(defaultDisplayContentLocked.getDisplayInfo().uniqueId));
        int rotation = defaultDisplayContentLocked.getRotation();
        boolean z5 = rotation == 1 || rotation == 3;
        Rect screenSize = getScreenSize(rotation, rotation);
        VSlog.d(TAG, "getFreeformDefaultBounds isLandscapeFreeformMode: " + z + ", isMiniFreeform: " + z2 + ", skipTaskId: " + i + ", isLargeScreen: " + z4 + ", isLandscape: " + z5 + ", screenSize: " + screenSize + ", isGameApp: " + z3 + ", specialModeType = " + i2);
        new Rect();
        if (!z4) {
            miniFreeformDefaultBounds = z2 ? getMiniFreeformDefaultBounds(z5, z, screenSize, i2) : this.mHelper.offsetStatusBarIfNeeded(getRegularFreeformDefaultBoundsOfRegularScreen(z5, z, screenSize), z5);
        } else {
            Task onScreenAvoidFreeformTask = null;
            TaskDisplayArea defaultTaskDisplayArea = defaultDisplayContentLocked.getDefaultTaskDisplayArea();
            if (defaultTaskDisplayArea != null) {
                onScreenAvoidFreeformTask = VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getOnScreenAvoidFreeformTask(z3, i);
            }
            if (onScreenAvoidFreeformTask == null) {
                vivoFreeformTaskDisplayBounds = null;
            } else {
                vivoFreeformTaskDisplayBounds = defaultTaskDisplayArea.getVivoFreeformTaskDisplayBounds(onScreenAvoidFreeformTask);
            }
            if (vivoFreeformTaskDisplayBounds != null && !vivoFreeformTaskDisplayBounds.isEmpty()) {
                VSlog.d(TAG, "getFreeformDefaultBounds: skipTaskId=" + i + ", avoidBounds =" + vivoFreeformTaskDisplayBounds + ", avoidTask =" + onScreenAvoidFreeformTask);
                if (z2) {
                    Rect miniFreeformDefaultBounds2 = getMiniFreeformDefaultBounds(z5, z, screenSize, i2);
                    Rect miniFreeformDefaultBounds3 = getMiniFreeformDefaultBounds(z5, defaultTaskDisplayArea.isVivoLandscapeFreeformMode(onScreenAvoidFreeformTask), screenSize, onScreenAvoidFreeformTask.mBindedWithGptMaskLayer ? 1 : 0);
                    if (onScreenAvoidFreeformTask.isMovingToDefaultMiniFreeformRect() || (onScreenAvoidFreeformTask.isVivoFreeformMiniWindowMode() && this.mHelper.isOverlapMiniFreeformDefaultBounds(vivoFreeformTaskDisplayBounds, miniFreeformDefaultBounds3))) {
                        miniFreeformDefaultBounds2.offset(0, miniFreeformDefaultBounds3.height() + this.mHelper.mMiniFreeformDefaultGapHeightBetween);
                        VSlog.d(TAG, "getFreeformDefaultBounds: need offset default bounds to " + miniFreeformDefaultBounds2);
                    }
                    miniFreeformDefaultBounds = miniFreeformDefaultBounds2;
                } else {
                    miniFreeformDefaultBounds = vivoFreeformTaskDisplayBounds.centerX() <= screenSize.centerX() ? getRegularFreeformDefaultBoundsOfLargeScreen(z5, z, true, screenSize) : getRegularFreeformDefaultBoundsOfLargeScreen(z5, z, false, screenSize);
                }
            } else {
                miniFreeformDefaultBounds = z2 ? getMiniFreeformDefaultBounds(z5, z, screenSize, i2) : getRegularFreeformDefaultBoundsOfLargeScreen(z5, z, true, screenSize);
            }
        }
        miniFreeformDefaultBounds.set(adjustBoundInScreenIfNeeded(miniFreeformDefaultBounds, screenSize));
        VSlog.d(TAG, "getFreeformDefaultBounds outBounds = " + miniFreeformDefaultBounds);
        return miniFreeformDefaultBounds;
    }

    public Rect getFreeformLandscapeModeChangeBounds(boolean isPortraitToLandscape, boolean isMiniFreeform, Rect originBounds) throws Resources.NotFoundException {
        String str;
        int desiredW;
        int desiredH;
        int centerX = originBounds.centerX();
        int rotation = this.mWMService.getDefaultDisplayRotation();
        boolean inPortraitScreen = rotation == 0 || rotation == 2;
        int criticalOffset = dpToPx(1.0f, this.mWMService.mContext.getResources().getDisplayMetrics());
        Rect defaultBounds = getFreeformDefaultBounds(isPortraitToLandscape, isMiniFreeform, false, -1, 0);
        if (!VivoFreeformUtil.isOS5_0() && !VivoFreeformUtil.isFos15()) {
            int resultX = centerX - (defaultBounds.width() / 2);
            defaultBounds.offsetTo(resultX, originBounds.top);
            VSlog.d(TAG, "getFreeformLandscapeModeChangeBounds: bounds = " + defaultBounds + ", originBounds = " + originBounds + ", isPortraitToLandscape = " + isPortraitToLandscape + ", isMiniFreeform = " + isMiniFreeform);
            return defaultBounds;
        }
        Rect result = new Rect(defaultBounds);
        if (isPortraitToLandscape) {
            float ratio = defaultBounds.height() / defaultBounds.width();
            int criticalW = this.mHelper.mFreeformLandScrnLandWinCriticalWidth;
            str = TAG;
            desiredW = originBounds.width() <= criticalW ? criticalW + criticalOffset : originBounds.width();
            desiredH = Math.round(desiredW * ratio);
        } else {
            str = TAG;
            float ratio2 = defaultBounds.width() / defaultBounds.height();
            VivoFreeformGesturesHelper vivoFreeformGesturesHelper = this.mHelper;
            int maxW = inPortraitScreen ? vivoFreeformGesturesHelper.mFreeformPortScrnPortWinMaxWidth : vivoFreeformGesturesHelper.mFreeformLandScrnPortWinMaxWidth;
            desiredW = Math.min(maxW, originBounds.width());
            desiredH = Math.round(desiredW / ratio2);
        }
        result.set(0, 0, desiredW, desiredH);
        result.offsetTo(Math.round(centerX - (result.width() / 2.0f)), originBounds.top);
        Rect result2 = adjustBoundInScreenIfNeeded(result, null);
        VSlog.d(str, "getFreeformLandscapeModeChangeBounds: bounds = " + defaultBounds + ", originBounds = " + originBounds + ", result: " + result2 + ", isPortraitToLandscape = " + isPortraitToLandscape + ", isMiniFreeform = " + isMiniFreeform + ", inPortraitScreen = " + inPortraitScreen);
        return result2;
    }

    private static int dpToPx(float dpValue, DisplayMetrics dm) {
        return (int) TypedValue.applyDimension(1, dpValue, dm);
    }

    public Rect getFreeformDefaultBoundsWhenSlipInside(boolean isLandscapeFreeformMode) throws Resources.NotFoundException {
        Rect resultBounds = new Rect();
        DisplayContent displayContent = this.mWMService.getDefaultDisplayContentLocked();
        int rotation = displayContent.getRotation();
        boolean isLandscape = true;
        if (rotation != 1 && rotation != 3) {
            isLandscape = false;
        }
        Rect screenSize = getScreenSize(rotation, rotation);
        if (isLandscape) {
            if (isLandscapeFreeformMode) {
                resultBounds.set(this.mHelper.calculateMiddleBoundsOfFullScreen(this.mHelper.mFreeformLandScrnLandWinDefWidth, this.mHelper.mFreeformLandScrnLandWinDefHeight, screenSize));
            } else {
                resultBounds.set(this.mHelper.calculateMiddleBoundsOfFullScreen(this.mHelper.mFreeformLandScrnPortWinDefWidth, this.mHelper.mFreeformLandScrnPortWinDefHeight, screenSize));
            }
        } else if (isLandscapeFreeformMode) {
            resultBounds.set(this.mHelper.calculateMiddleBoundsOfFullScreen(this.mHelper.mFreeformPortScrnLandWinDefWidth, this.mHelper.mFreeformPortScrnLandWinDefHeight, screenSize));
        } else {
            resultBounds.set(this.mHelper.calculateMiddleBoundsOfFullScreen(this.mHelper.mFreeformPortScrnPortWinDefWidth, this.mHelper.mFreeformPortScrnPortWinDefHeight, screenSize));
        }
        VSlog.d(TAG, "getFreeformDefaultBoundsWhenSlipInside: isLandscape = " + isLandscape + ", isLandscapeFreeformMode = " + isLandscapeFreeformMode + ", screenSize = " + screenSize + ", bounds = " + resultBounds);
        return resultBounds;
    }

    public Rect adjustBoundInScreenIfNeeded(Rect bound, Rect screenSize) throws Resources.NotFoundException {
        Rect finalBound = new Rect(bound);
        if (finalBound.isEmpty()) {
            return new Rect();
        }
        int rotation = this.mWMService.getDefaultDisplayRotation();
        boolean isLandscape = true;
        if (rotation != 1 && rotation != 3) {
            isLandscape = false;
        }
        if (screenSize == null || screenSize.isEmpty()) {
            screenSize = getScreenSize(rotation, rotation);
        }
        if (finalBound.left < screenSize.left) {
            finalBound.set(screenSize.left, finalBound.top, screenSize.left + finalBound.width(), finalBound.bottom);
        }
        if (finalBound.right > screenSize.right) {
            finalBound.set(screenSize.right - finalBound.width(), finalBound.top, screenSize.right, finalBound.bottom);
        }
        if (finalBound.top < screenSize.top) {
            finalBound.set(finalBound.left, screenSize.top, finalBound.right, screenSize.top + finalBound.height());
        }
        if (finalBound.bottom > screenSize.bottom) {
            finalBound.set(finalBound.left, screenSize.bottom - finalBound.height(), finalBound.right, screenSize.bottom);
        }
        this.mHelper.offsetStatusBarIfNeeded(finalBound, isLandscape);
        VSlog.d(TAG, "adjustBoundInScreenIfNeeded before = " + bound + ", after = " + finalBound);
        return finalBound;
    }

    public Rect getFreeformBoundsForNotificationPull(boolean isLandscapeFreeformMode) throws Resources.NotFoundException {
        Rect resultBounds = new Rect();
        DisplayContent displayContent = this.mWMService.getDefaultDisplayContentLocked();
        int rotation = displayContent.getRotation();
        boolean isLandscape = true;
        if (rotation != 1 && rotation != 3) {
            isLandscape = false;
        }
        Rect screenSize = getScreenSize(rotation, rotation);
        if (isLandscape) {
            if (isLandscapeFreeformMode) {
                resultBounds.set(this.mHelper.calculateMiddleBoundsOfFullScreen(this.mHelper.mFreeformLandScrnLandWinDefWidth, this.mHelper.mFreeformLandScrnLandWinDefHeight, screenSize));
            } else {
                resultBounds.set(this.mHelper.calculateMiddleBoundsOfFullScreen(this.mHelper.mFreeformLandScrnPortWinDefWidth, this.mHelper.mFreeformLandScrnPortWinDefHeight, screenSize));
            }
        } else if (isLandscapeFreeformMode) {
            resultBounds.set(this.mHelper.calculateMiddleBoundsOfFullScreen(this.mHelper.mFreeformPortScrnLandWinDefWidth, this.mHelper.mFreeformPortScrnLandWinDefHeight, screenSize));
        } else {
            resultBounds.set(this.mHelper.calculateMiddleBoundsOfFullScreen(this.mHelper.mFreeformPortScrnPortWinDefWidth, this.mHelper.mFreeformPortScrnPortWinDefHeight, screenSize));
        }
        VSlog.d(TAG, "getFreeformBoundsForNotificationPull: isLandscape = " + isLandscape + ", isLandscapeFreeformMode = " + isLandscapeFreeformMode + ", screenSize = " + screenSize + ", bounds = " + resultBounds);
        return resultBounds;
    }

    public List<Bundle> getFreeformDefaultBoundsWhenOrientationChange() {
        int rotation = this.mWMService.getDefaultDisplayRotation();
        return getFreeformDefaultBoundsWhenOrientationChange(false, rotation, rotation);
    }

    public List<Bundle> getFreeformDefaultBoundsWhenOrientationChange(boolean containTaskInfo, int fromRotation, int toRotation) throws Resources.NotFoundException {
        List<Bundle> freeformBoundsList = new ArrayList<>();
        DisplayContent displayContent = this.mWMService.getDefaultDisplayContentLocked();
        TaskDisplayArea taskDisplayArea = displayContent.getDefaultTaskDisplayArea();
        int rotation = displayContent.getRotation();
        boolean isLandscape = rotation == 1 || rotation == 3;
        boolean isLargeScreen = VivoFreeformUtils.sIsPadDevice || (VivoFreeformUtils.isFoldDev() && !"local:secondary".equals(displayContent.getDisplayInfo().uniqueId));
        Rect screenSize = getScreenSize(fromRotation, toRotation);
        VSlog.d(TAG, "getFreeformDefaultBoundsWhenOrientationChange rotation: " + rotation + ", isLandscape: " + isLandscape + ", isLargeScreen: " + isLargeScreen + ", screenSize: " + screenSize + ", callers = " + Debug.getCallers(6));
        if (taskDisplayArea != null) {
            List<Task> freeformTaskList = taskDisplayArea.getTaskVisibleFreeformTasks();
            if (freeformTaskList.size() > 1) {
                Task task1 = freeformTaskList.get(freeformTaskList.size() - 2);
                Task task2 = freeformTaskList.get(freeformTaskList.size() - 1);
                Rect bounds1 = new Rect();
                Rect bounds2 = new Rect();
                calculateMultiDefaultBounds(screenSize, freeformTaskList, taskDisplayArea, bounds1, bounds2, isLandscape);
                Bundle bundle1 = new Bundle();
                bundle1.putInt(FREEFORM_TASK_ID, task1.mTaskId);
                bundle1.putInt(FREEFORM_BOUNDS_LEFT, bounds1.left);
                bundle1.putInt("freeform_bounds_top", bounds1.top);
                bundle1.putInt("freeform_bounds_right", bounds1.right);
                bundle1.putInt("freeform_bounds_bottom", bounds1.bottom);
                if (containTaskInfo) {
                    ActivityManager.RunningTaskInfo taskInfo = task1.getTaskInfo();
                    bundle1.putParcelable(FREEFORM_ROOT_TASK_INFO, taskInfo);
                    Rect realBound1 = new Rect(bounds1);
                    VivoFreeformWindowManager.getInstance().convertToRealBound(taskInfo.token, bounds1, realBound1, bundle1);
                }
                freeformBoundsList.add(bundle1);
                Bundle bundle2 = new Bundle();
                bundle2.putInt(FREEFORM_TASK_ID, task2.mTaskId);
                bundle2.putInt(FREEFORM_BOUNDS_LEFT, bounds2.left);
                bundle2.putInt("freeform_bounds_top", bounds2.top);
                bundle2.putInt("freeform_bounds_right", bounds2.right);
                bundle2.putInt("freeform_bounds_bottom", bounds2.bottom);
                if (containTaskInfo) {
                    ActivityManager.RunningTaskInfo taskInfo2 = task2.getTaskInfo();
                    bundle2.putParcelable(FREEFORM_ROOT_TASK_INFO, taskInfo2);
                    Rect realBound2 = new Rect(bounds2);
                    VivoFreeformWindowManager.getInstance().convertToRealBound(taskInfo2.token, bounds2, realBound2, bundle2);
                }
                freeformBoundsList.add(bundle2);
            } else if (freeformTaskList.size() == 1) {
                Task task = freeformTaskList.get(0);
                Rect bounds = new Rect();
                calculateSingleDefaultBounds(screenSize, freeformTaskList, taskDisplayArea, bounds, isLandscape, isLargeScreen);
                Bundle bundle = new Bundle();
                bundle.putInt(FREEFORM_TASK_ID, task.mTaskId);
                bundle.putInt(FREEFORM_BOUNDS_LEFT, bounds.left);
                bundle.putInt("freeform_bounds_top", bounds.top);
                bundle.putInt("freeform_bounds_right", bounds.right);
                bundle.putInt("freeform_bounds_bottom", bounds.bottom);
                if (containTaskInfo) {
                    ActivityManager.RunningTaskInfo taskInfo3 = task.getTaskInfo();
                    bundle.putParcelable(FREEFORM_ROOT_TASK_INFO, taskInfo3);
                    Rect realBound = new Rect(bounds);
                    VivoFreeformWindowManager.getInstance().convertToRealBound(taskInfo3.token, bounds, realBound, bundle);
                }
                freeformBoundsList.add(bundle);
            }
        }
        return freeformBoundsList;
    }

    public Rect getFreeformDefaultBoundsWhenOrientationChange(Task task, int fromRotation, int toRotation) throws Resources.NotFoundException {
        Rect rect;
        DisplayContent displayContent = this.mWMService.getDefaultDisplayContentLocked();
        TaskDisplayArea taskDisplayArea = displayContent.getDefaultTaskDisplayArea();
        int rotation = displayContent.getRotation();
        boolean isLandscape = rotation == 1 || rotation == 3;
        boolean isLargeScreen = VivoFreeformUtils.sIsPadDevice || (VivoFreeformUtils.isFoldDev() && !"local:secondary".equals(displayContent.getDisplayInfo().uniqueId));
        if (fromRotation != this.tempFromRotation || toRotation != this.tempToRotation) {
            this.tempFromRotation = fromRotation;
            this.tempToRotation = toRotation;
            this.tempBoundsMap.clear();
        }
        if (!this.tempBoundsMap.isEmpty() && (rect = this.tempBoundsMap.get(Integer.valueOf(task.mTaskId))) != null && !rect.isEmpty()) {
            VSlog.d(TAG, "return rect task:" + task + " rect:" + rect);
            return rect;
        }
        Rect screenSize = getScreenSize(fromRotation, toRotation);
        VSlog.d(TAG, "getFreeformDefaultBoundsWhenOrientationChange 2 rotation: " + rotation + ", isLandscape: " + isLandscape + ", isLargeScreen: " + isLargeScreen + ", screenSize: " + screenSize + ", callers = " + Debug.getCallers(6));
        if (taskDisplayArea != null) {
            List<Task> freeformTaskList = taskDisplayArea.getTaskVisibleFreeformTasks();
            if (!freeformTaskList.contains(task)) {
                return new Rect();
            }
            if (freeformTaskList.size() > 1) {
                Task task1 = freeformTaskList.get(freeformTaskList.size() - 2);
                Task task2 = freeformTaskList.get(freeformTaskList.size() - 1);
                Rect bounds1 = new Rect();
                Rect bounds2 = new Rect();
                calculateMultiDefaultBounds(screenSize, freeformTaskList, taskDisplayArea, bounds1, bounds2, isLandscape);
                this.tempBoundsMap.put(Integer.valueOf(task1.mTaskId), bounds1);
                this.tempBoundsMap.put(Integer.valueOf(task2.mTaskId), bounds2);
                if (task == task1) {
                    return bounds1;
                }
                if (task == task2) {
                    return bounds2;
                }
            } else if (freeformTaskList.size() == 1) {
                Task task12 = freeformTaskList.get(0);
                Rect bounds = new Rect();
                calculateSingleDefaultBounds(screenSize, freeformTaskList, taskDisplayArea, bounds, isLandscape, isLargeScreen);
                this.tempBoundsMap.put(Integer.valueOf(task12.mTaskId), bounds);
                if (task == task12) {
                    return bounds;
                }
            }
        }
        return new Rect();
    }

    public void removeRotateTempBounds(Task task) {
        this.tempBoundsMap.remove(Integer.valueOf(task.mTaskId));
    }

    private void calculateMultiDefaultBounds(Rect rect, List<Task> list, TaskDisplayArea taskDisplayArea, Rect rect2, Rect rect3, boolean z) throws Resources.NotFoundException {
        Rect regularFreeformDefaultBoundsOfLargeScreen;
        Rect regularFreeformDefaultBoundsOfLargeScreen2;
        int iHeight = rect.height() / 2;
        Task task = list.get(list.size() - 2);
        Task task2 = list.get(list.size() - 1);
        boolean zIsVivoLandscapeFreeformMode = taskDisplayArea.isVivoLandscapeFreeformMode(task);
        boolean zIsVivoLandscapeFreeformMode2 = taskDisplayArea.isVivoLandscapeFreeformMode(task2);
        boolean z2 = task.mBindedWithGptMaskLayer;
        boolean z3 = task2.mBindedWithGptMaskLayer;
        if (task.isVivoFreeformMiniWindowMode()) {
            regularFreeformDefaultBoundsOfLargeScreen2 = getMiniFreeformDefaultBounds(z, zIsVivoLandscapeFreeformMode, rect, z2 ? 1 : 0);
            if (!task2.isVivoFreeformMiniWindowMode()) {
                regularFreeformDefaultBoundsOfLargeScreen = getRegularFreeformDefaultBoundsOfLargeScreen(z, zIsVivoLandscapeFreeformMode2, new Rect(taskDisplayArea.getVivoFreeformTaskDisplayBounds(task2)).centerX() > iHeight, rect);
            } else {
                regularFreeformDefaultBoundsOfLargeScreen = getMiniFreeformDefaultBounds(z, zIsVivoLandscapeFreeformMode2, rect, z3 ? 1 : 0);
                regularFreeformDefaultBoundsOfLargeScreen.offsetTo(regularFreeformDefaultBoundsOfLargeScreen.left, regularFreeformDefaultBoundsOfLargeScreen2.bottom + this.mHelper.mMiniFreeformDefaultGapHeightBetween);
            }
        } else if (task2.isVivoFreeformMiniWindowMode()) {
            Rect miniFreeformDefaultBounds = getMiniFreeformDefaultBounds(z, zIsVivoLandscapeFreeformMode2, rect, z3 ? 1 : 0);
            regularFreeformDefaultBoundsOfLargeScreen2 = getRegularFreeformDefaultBoundsOfLargeScreen(z, zIsVivoLandscapeFreeformMode, new Rect(taskDisplayArea.getVivoFreeformTaskDisplayBounds(task)).centerX() > iHeight, rect);
            regularFreeformDefaultBoundsOfLargeScreen = miniFreeformDefaultBounds;
        } else {
            if (new Rect(task2.getBounds()).left > new Rect(task.getBounds()).left) {
                Rect regularFreeformDefaultBoundsOfLargeScreen3 = getRegularFreeformDefaultBoundsOfLargeScreen(z, zIsVivoLandscapeFreeformMode, false, rect);
                regularFreeformDefaultBoundsOfLargeScreen = getRegularFreeformDefaultBoundsOfLargeScreen(z, zIsVivoLandscapeFreeformMode2, true, rect);
                regularFreeformDefaultBoundsOfLargeScreen2 = regularFreeformDefaultBoundsOfLargeScreen3;
            } else {
                regularFreeformDefaultBoundsOfLargeScreen2 = getRegularFreeformDefaultBoundsOfLargeScreen(z, zIsVivoLandscapeFreeformMode, true, rect);
                regularFreeformDefaultBoundsOfLargeScreen = getRegularFreeformDefaultBoundsOfLargeScreen(z, zIsVivoLandscapeFreeformMode2, false, rect);
            }
        }
        rect2.set(regularFreeformDefaultBoundsOfLargeScreen2);
        rect3.set(regularFreeformDefaultBoundsOfLargeScreen);
        VSlog.d(TAG, "calculateMultiDefaultBounds: bounds1=" + regularFreeformDefaultBoundsOfLargeScreen2 + " ,task1=" + task + " ,bounds2=" + regularFreeformDefaultBoundsOfLargeScreen + " ,task2=" + task2 + " ,specialVivoFreeformMode1=" + (z2 ? 1 : 0) + " ,specialVivoFreeformMode2=" + (z3 ? 1 : 0));
    }

    private void calculateSingleDefaultBounds(Rect rect, List<Task> list, TaskDisplayArea taskDisplayArea, Rect rect2, boolean z, boolean z2) throws Resources.NotFoundException {
        Rect rectOffsetStatusBarIfNeeded;
        Task task = list.get(0);
        boolean zIsVivoLandscapeFreeformMode = taskDisplayArea.isVivoLandscapeFreeformMode(task);
        boolean z3 = task.mBindedWithGptMaskLayer;
        if (task.isVivoFreeformMiniWindowMode()) {
            rectOffsetStatusBarIfNeeded = getMiniFreeformDefaultBounds(z, zIsVivoLandscapeFreeformMode, rect, z3 ? 1 : 0);
        } else if (z2) {
            rectOffsetStatusBarIfNeeded = getRegularFreeformDefaultBoundsOfLargeScreen(z, zIsVivoLandscapeFreeformMode, new Rect(taskDisplayArea.getVivoFreeformTaskDisplayBounds(task)).centerX() > rect.height() / 2, rect);
        } else {
            rectOffsetStatusBarIfNeeded = this.mHelper.offsetStatusBarIfNeeded(getRegularFreeformDefaultBoundsOfRegularScreen(z, zIsVivoLandscapeFreeformMode, rect), z);
        }
        rect2.set(rectOffsetStatusBarIfNeeded);
        VSlog.d(TAG, "calculateSingleDefaultBounds: bounds=" + rectOffsetStatusBarIfNeeded + " ,task1=" + task + " isLandscapeFreeformMode:" + zIsVivoLandscapeFreeformMode + " isVivoFreeformMiniWindowMode:" + task.isVivoFreeformMiniWindowMode() + " ,isSpecialVivoFreeformMode = " + (z3 ? 1 : 0));
    }

    public Rect getPersistencePackageBounds(String str, int i, int i2, boolean z, int i3) throws Resources.NotFoundException {
        int i4;
        int i5;
        VivoFreeformPackageBoundsPersistence.PkgBoundsKey pkgBoundsKey = new VivoFreeformPackageBoundsPersistence.PkgBoundsKey(str, i, i2);
        VivoFreeformPackageBoundsPersistence.PkgBoundsInfo persistencePackageBoundsInfo = this.mPkgBoundsPersistence.getPersistencePackageBoundsInfo(pkgBoundsKey);
        VSlog.d(TAG, "getPersistencePackageBounds: pkgBoundsKey = " + pkgBoundsKey + ", pkgBoundsInfo = " + persistencePackageBoundsInfo);
        if (persistencePackageBoundsInfo != null && persistencePackageBoundsInfo.mDensity == i3 && !this.mHelper.isLessThanFreeformMiniWindowCritical(persistencePackageBoundsInfo.mBounds, 1, z) && !this.mHelper.isLargerThanFreeformMaxWindowCritical(persistencePackageBoundsInfo.mBounds, 1, z)) {
            Rect rectAdjustBoundInScreenIfNeeded = adjustBoundInScreenIfNeeded(persistencePackageBoundsInfo.mBounds, null);
            if (persistencePackageBoundsInfo.mIsLandscapeFreeformMode != z) {
                rectAdjustBoundInScreenIfNeeded = adjustBoundInScreenIfNeeded(getFreeformLandscapeModeChangeBounds(z, false, rectAdjustBoundInScreenIfNeeded), null);
            }
            return VivoFreeformTaskBoundsUtils.adjustFreeformBoundsWhenStart(this.mWMService, rectAdjustBoundInScreenIfNeeded);
        }
        TaskDisplayArea defaultTaskDisplayArea = this.mWMService.getDefaultDisplayContentLocked().getDefaultTaskDisplayArea();
        if (defaultTaskDisplayArea != null) {
            for (Task task : defaultTaskDisplayArea.getVisibleFreeformTasks()) {
                if (str != null && str.equals(task.getBasePackageName()) && task.mUserId == i) {
                    i4 = task.mTaskId;
                    i5 = task.mBindedWithGptMaskLayer ? 1 : 0;
                    break;
                }
            }
            i4 = -1;
            i5 = 0;
        } else {
            i4 = -1;
            i5 = 0;
        }
        return getFreeformDefaultBounds(z, false, false, i4, i5);
    }

    public Rect getPersistencePackageBounds(String pkgName, int userId, boolean isLandscapeMode) {
        int displayId = VivoFreeformTaskBoundsUtils.getCurrentDisplayId(this.mWMService.getDefaultDisplayContentLocked());
        int density = this.mWMService.mContext.getResources().getDisplayMetrics().densityDpi;
        return getPersistencePackageBounds(pkgName, userId, displayId, isLandscapeMode, density);
    }

    public void updatePersistencePackageBounds(Bundle persistenceBounds) {
        int displayId = VivoFreeformTaskBoundsUtils.getCurrentDisplayId(this.mWMService.getDefaultDisplayContentLocked());
        updatePersistencePackageBounds(persistenceBounds, displayId);
    }

    public void updatePersistencePackageBounds(Bundle persistenceBounds, int displayId) {
        if (persistenceBounds == null) {
            return;
        }
        List<Bundle> persistenceBoundsList = new ArrayList<>();
        persistenceBoundsList.add(persistenceBounds);
        updatePersistencePackageBounds(persistenceBoundsList, displayId);
    }

    public void updatePersistencePackageBounds(List<Bundle> persistenceBoundsList) {
        int displayId = VivoFreeformTaskBoundsUtils.getCurrentDisplayId(this.mWMService.getDefaultDisplayContentLocked());
        updatePersistencePackageBounds(persistenceBoundsList, displayId);
    }

    public void updatePersistencePackageBounds(List<Bundle> persistenceBoundsList, int displayId) {
        List<Bundle> needUpdateList;
        Iterator<Bundle> it;
        Iterator<Bundle> it2;
        List<Bundle> needUpdateList2 = null;
        if (persistenceBoundsList != null) {
            needUpdateList2 = persistenceBoundsList;
        } else {
            DisplayContent displayContent = this.mWMService.getDefaultDisplayContentLocked();
            TaskDisplayArea taskDisplayArea = displayContent.getDefaultTaskDisplayArea();
            if (taskDisplayArea != null) {
                needUpdateList2 = VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getFreeformTaskLandscapeBoundsList();
            }
        }
        if (needUpdateList2 == null) {
            VSlog.d(TAG, "updatePersistencePackageBounds return because needUpdateList is null");
            return;
        }
        Map<VivoFreeformPackageBoundsPersistence.PkgBoundsKey, VivoFreeformPackageBoundsPersistence.PkgBoundsInfo> updateMap = new ArrayMap<>();
        Iterator<Bundle> it3 = needUpdateList2.iterator();
        int displayId2 = displayId;
        while (it3.hasNext()) {
            Bundle persistenceBounds = it3.next();
            String pkgName = persistenceBounds.getString(VivoFreeformPackageBoundsPersistence.FREEFORM_PACKAGE_NAME, "defaultPkg");
            int userId = persistenceBounds.getInt(VivoFreeformPackageBoundsPersistence.FREEFORM_USER_ID, -1);
            if (pkgName == null || "defaultPkg".equals(pkgName)) {
                needUpdateList = needUpdateList2;
                it = it3;
                VSlog.d(TAG, "updatePersistencePackageBounds skip: pkgName = " + pkgName + ", userId = " + userId);
                needUpdateList2 = needUpdateList;
                it3 = it;
            } else if (userId == -1) {
                needUpdateList = needUpdateList2;
                it = it3;
                VSlog.d(TAG, "updatePersistencePackageBounds skip: pkgName = " + pkgName + ", userId = " + userId);
                needUpdateList2 = needUpdateList;
                it3 = it;
            } else {
                int left = persistenceBounds.getInt(VivoFreeformPackageBoundsPersistence.FREEFORM_BOUNDS_LEFT, 0);
                int right = persistenceBounds.getInt("freeform_bounds_right", 0);
                int top = persistenceBounds.getInt("freeform_bounds_top", 0);
                int bottom = persistenceBounds.getInt("freeform_bounds_bottom", 0);
                Rect bounds = new Rect(left, top, right, bottom);
                if (bounds.isEmpty()) {
                    VSlog.d(TAG, "updatePersistencePackageBounds skip : bounds empty.");
                    needUpdateList = needUpdateList2;
                    it = it3;
                    needUpdateList2 = needUpdateList;
                    it3 = it;
                } else {
                    boolean isLandscapeMode = persistenceBounds.getBoolean(VivoFreeformPackageBoundsPersistence.FREEFORM_LANDSCAPE_MODE, false);
                    List<Bundle> needUpdateList3 = needUpdateList2;
                    boolean isFreeformMinimized = persistenceBounds.getBoolean(VivoFreeformPackageBoundsPersistence.FREEFORM_MINIMIZED_STATE, false);
                    int density = this.mWMService.mContext.getResources().getDisplayMetrics().densityDpi;
                    if (isFreeformMinimized) {
                        it2 = it3;
                        displayId2 = persistenceBounds.getInt(VivoFreeformPackageBoundsPersistence.FREEFORM_DISPLAY_ID, 0);
                    } else {
                        it2 = it3;
                    }
                    VivoFreeformPackageBoundsPersistence.PkgBoundsKey pkgBoundsKey = new VivoFreeformPackageBoundsPersistence.PkgBoundsKey(pkgName, userId, displayId2);
                    VivoFreeformPackageBoundsPersistence.PkgBoundsInfo pkgBoundsInfo = new VivoFreeformPackageBoundsPersistence.PkgBoundsInfo(bounds, isLandscapeMode, density);
                    updateMap.put(pkgBoundsKey, pkgBoundsInfo);
                    needUpdateList2 = needUpdateList3;
                    it3 = it2;
                }
            }
        }
        if (!updateMap.isEmpty()) {
            this.mPkgBoundsPersistence.updatePersistencePackageBoundsInfo(updateMap);
        }
    }

    public void setVivoFreeformBoundsMap(List<Bundle> bundleList) {
        this.mPkgBoundsPersistence.buildPackageBoundsPersistenceMap(bundleList);
    }

    public Rect getScreenSize(int fromRotation, int toRotation) throws Resources.NotFoundException {
        DisplayContent displayContent = this.mWMService.getDefaultDisplayContentLocked();
        int rotation = displayContent.getRotation();
        InsetsState state = displayContent.getInsetsStateController().getRawInsetsState();
        int navigationHeight = VivoBaseFreeformGestureHelper.getNavigationHeight(this.mWMService.mContext);
        Rect screenSize = new Rect();
        screenSize.set(state.getDisplayFrame());
        boolean isUnFoldState = false;
        if (fromRotation != toRotation && toRotation == rotation) {
            boolean rotated = toRotation == 1 || toRotation == 3;
            int dw = rotated ? displayContent.mBaseDisplayHeight : displayContent.mBaseDisplayWidth;
            int dh = rotated ? displayContent.mBaseDisplayWidth : displayContent.mBaseDisplayHeight;
            screenSize.set(0, 0, dw, dh);
        }
        if (VivoFreeformUtils.isFoldDev() && !"local:secondary".equals(this.mWMService.mContext.getDisplay().getUniqueId())) {
            isUnFoldState = true;
        }
        if (("phone".equals(FtDeviceInfo.getDeviceType()) || !isUnFoldState) && !VivoFreeformUtils.sIsPadDevice) {
            if (rotation == 0) {
                screenSize.bottom -= navigationHeight;
            } else if (rotation == 1) {
                screenSize.right -= navigationHeight;
            } else if (rotation == 2) {
                screenSize.top -= navigationHeight;
            } else if (rotation == 3) {
                screenSize.left -= navigationHeight;
            }
        }
        return screenSize;
    }
}
