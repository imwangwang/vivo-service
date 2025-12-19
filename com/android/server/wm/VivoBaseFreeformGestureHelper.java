package com.android.server.wm;

import android.content.ContentResolver;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Insets;
import android.graphics.Point;
import android.graphics.Rect;
import android.provider.Settings;
import android.util.VivoFreeformUtil;
import android.view.InsetsState;
import android.view.WindowInsets;
import com.vivo.services.security.server.VivoPermissionUtils;
import com.vivo.smartmultiwindow.IVivoSmartMultiWindowHelper;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoBaseFreeformGestureHelper {
    protected static final int DELETE_AREA_LEFT = 2;
    protected static final int DELETE_AREA_RIGHT = 3;
    protected static final int DETECT_AREA = 1;
    protected static final int FREEFORM_DELETE_GUIDE_MAX_TIMES = 1;
    protected static final String LANDSCAPE_FREEFORM_CLOSE_GUIDE_COUNT = "landscape_freeform_close_guide_count";
    protected static final String LANDSCAPE_MINI_FREEFORM_CLOSE_GUIDE_COUNT = "landscape_mini_freeform_close_guide_count";
    protected static final int OUT_AREA = 0;
    protected static final String PORTRAIT_FREEFORM_CLOSE_GUIDE_COUNT = "portrait_freeform_close_guide_count";
    protected static final String PORTRAIT_MINI_FREEFORM_CLOSE_GUIDE_COUNT = "portrait_mini_freeform_close_guide_count";
    private static String TAG = "VivoBaseFreeformGestureHelper";
    protected int mLandscapeFreeFromCloseGuideCount;
    protected int mLandscapeMiniFreeFromCloseGuideCount;
    protected VivoFreeformGesturesPointerEventListener mListener;
    protected int mPortraitFreeFromCloseGuideCount;
    protected int mPortraitMiniFreeFromCloseGuideCount;
    protected WindowManagerService mWmService;
    protected int navigationHeight;
    protected int windowType = 1;
    protected int mCurrentAreaStatus = 0;
    protected boolean hasNotifyShowGuideWhenMove = false;
    protected boolean hasEnterSplitState = false;
    protected boolean isUserDragToDeleteArea = false;
    protected Rect dragStartPositionRect = new Rect();
    private boolean mIsGestureToMaximize = false;

    public static class FreeFormWindowType {
        public static final int FREEFORM_WINDOW_TYPE_ICON = 3;
        public static final int FREEFORM_WINDOW_TYPE_MINI = 2;
        public static final int FREEFORM_WINDOW_TYPE_NORMAL = 1;
    }

    public VivoBaseFreeformGestureHelper() {
        if (this instanceof VivoMiniFreeformGestureHelper) {
            TAG = "VivoMiniFreeformGestureHelper";
        } else if (this instanceof VivoFreeformGesturesHelper) {
            TAG = "VivoFreeformGesturesHelper";
        }
    }

    protected boolean isOnDeleteDetectAreaLeftSide(int x) {
        return x <= getDisplaySizeWidth() / 2;
    }

    protected int getDisplaySizeWidth() {
        int rotation = this.mWmService.getDefaultDisplayRotation();
        Point displayFrame = getCurrentDisplayFrame();
        if (rotation == 1 || rotation == 3) {
            return displayFrame.y;
        }
        return displayFrame.x;
    }

    protected int getDisplaySizeHeight() {
        int rotation = this.mWmService.getDefaultDisplayRotation();
        Point displayFrame = getCurrentDisplayFrame();
        if (rotation == 1 || rotation == 3) {
            return displayFrame.x;
        }
        return displayFrame.y;
    }

    private Point getCurrentDisplayFrame() {
        Point displayFrame = new Point();
        this.mWmService.mContext.getDisplay().getRealSize(displayFrame);
        displayFrame.set(Math.min(displayFrame.x, displayFrame.y), Math.max(displayFrame.x, displayFrame.y));
        return displayFrame;
    }

    protected void resetCheckDetectValueWhenDown(Rect downRect, int x, int y) {
        this.navigationHeight = getNavigationHeight(this.mWmService.mContext);
        this.hasNotifyShowGuideWhenMove = false;
        this.hasEnterSplitState = false;
        this.mCurrentAreaStatus = 0;
        this.dragStartPositionRect.set(downRect);
    }

    protected void notifyRemoveDeleteAreaWhenUp() {
        VSlog.d(TAG, "notifyRemoveDeleteAreaWhenUp:" + this.mCurrentAreaStatus);
        IVivoSmartMultiWindowHelper.getInstance(this.mWmService.mContext).notifyMiniFreeformEnterDeleteArea(0, getCurrentOrientationShowDeleteCount(), 1, this.windowType);
    }

    protected boolean needRemoveFreeformWhenActionUp(int x, int y) {
        return (this.mCurrentAreaStatus == 2 || this.mCurrentAreaStatus == 3) && isEnterDeleteDetectArea(x, y, true, true);
    }

    protected boolean isFreeFromRemoveForDraggingToDeleteArea() {
        return this.isUserDragToDeleteArea;
    }

    protected void setFreeFromRemoveForDraggingToDeleteArea(boolean isUserDrag) {
        this.isUserDragToDeleteArea = isUserDrag;
    }

    protected Rect getFreeFormDragStartPositionRect() {
        if (this instanceof VivoFreeformGesturesHelper) {
            return this.dragStartPositionRect;
        }
        return null;
    }

    protected void startScaleMinFreeformWhenEnterDeleteArea() {
    }

    protected void cancelScaleMinFreeformWhenExitDeleteArea() {
    }

    protected int getCurrentOrientationShowDeleteCount() {
        return 0;
    }

    protected void notifyHasEnterSplitState() {
        VSlog.d(TAG, "notifyHasEnterSplitState");
        this.hasEnterSplitState = true;
        IVivoSmartMultiWindowHelper.getInstance(this.mWmService.mContext).notifyMiniFreeformEnterDeleteArea(0, getCurrentOrientationShowDeleteCount(), 1, this.windowType);
    }

    protected void checkIfEnterDeleteDetectAreaWhenMove(int x, int y) {
        if (this.hasEnterSplitState) {
            return;
        }
        int showDeleteCount = getCurrentOrientationShowDeleteCount();
        if (this.mListener.mIsDragDeleteUpSlide) {
            return;
        }
        if (checkNeedUpdatePointAreaWhenMove(x, y) || needShowDeleteIconWhenInOuterArea()) {
            if (VivoFreeformUtil.DEBUG) {
                VSlog.d(TAG, "checkIfEnterDeleteDetectAreaWhenMove:" + this.mCurrentAreaStatus + "; showDeleteCount = " + showDeleteCount);
            }
            IVivoSmartMultiWindowHelper.getInstance(this.mWmService.mContext).notifyMiniFreeformEnterDeleteArea(this.mCurrentAreaStatus, showDeleteCount, 2, this.windowType);
            this.hasNotifyShowGuideWhenMove = true;
        }
    }

    protected boolean needShowDeleteIconWhenInOuterArea() {
        return !this.hasNotifyShowGuideWhenMove && getCurrentOrientationShowDeleteCount() < 1;
    }

    protected boolean checkNeedUpdatePointAreaWhenMove(int x, int y) {
        int updateArea = this.mCurrentAreaStatus;
        if (this.mCurrentAreaStatus == 0 && isEnterDeleteDetectArea(x, y, false, false)) {
            updateArea = 1;
        } else {
            if ((this.mCurrentAreaStatus == 2 || this.mCurrentAreaStatus == 3) && !isEnterDeleteDetectArea(x, y, true, true)) {
                updateArea = 1;
                cancelScaleMinFreeformWhenExitDeleteArea();
            } else if (this.mCurrentAreaStatus == 1 && !isEnterDeleteDetectArea(x, y, false, false)) {
                updateArea = 0;
            } else if (this.mCurrentAreaStatus == 1 && isEnterDeleteDetectArea(x, y, true, false)) {
                updateArea = isOnDeleteDetectAreaLeftSide(x) ? 2 : 3;
                startScaleMinFreeformWhenEnterDeleteArea();
            } else if (this.mCurrentAreaStatus == 2 && isEnterDeleteDetectArea(x, y, true, true) && !isOnDeleteDetectAreaLeftSide(x)) {
                updateArea = 3;
            } else if (this.mCurrentAreaStatus == 3 && isEnterDeleteDetectArea(x, y, true, true) && isOnDeleteDetectAreaLeftSide(x)) {
                updateArea = 2;
            }
        }
        if (updateArea == this.mCurrentAreaStatus) {
            return false;
        }
        this.mCurrentAreaStatus = updateArea;
        if (VivoFreeformUtil.DEBUG) {
            VSlog.d(TAG, "checkNeedUpdatePointAreaWhenMove update:" + this.mCurrentAreaStatus);
        }
        return true;
    }

    public static boolean isNavBarToRightEdge(int bottomInset, int rightInset) {
        return bottomInset == 0 && rightInset > 0;
    }

    public static boolean isNavBarToLeftEdge(int bottomInset, int leftInset) {
        return bottomInset == 0 && leftInset > 0;
    }

    public static int getNavBarSize(int bottomInset, int rightInset, int leftInset) {
        return isNavBarToRightEdge(bottomInset, rightInset) ? rightInset : isNavBarToLeftEdge(bottomInset, leftInset) ? leftInset : bottomInset;
    }

    protected boolean isEnterDeleteDetectArea(int x, int y, boolean isCheckDelete, boolean isExitDeleteArea) {
        int deleteCenterPointX;
        int deleteCenterPointY;
        double checkAreaDistance;
        int displaySizeHeight;
        InsetsState state = (this.mWmService.getDefaultDisplayContentLocked() == null || this.mWmService.getDefaultDisplayContentLocked().getInsetsStateController() == null) ? null : this.mWmService.getDefaultDisplayContentLocked().getInsetsStateController().getRawInsetsState();
        if (state != null) {
            Insets systemInsets = state.calculateInsets(state.getDisplayFrame(), WindowInsets.Type.systemBars(), false);
            int navBarSize = getNavBarSize(systemInsets.bottom, systemInsets.right, systemInsets.left);
            boolean navBarToRightEdge = isNavBarToRightEdge(systemInsets.bottom, systemInsets.right);
            boolean navBarToLeftEdge = isNavBarToLeftEdge(systemInsets.bottom, systemInsets.left);
            if (navBarToRightEdge) {
                deleteCenterPointX = (getDisplaySizeWidth() - navBarSize) / 2;
            } else {
                deleteCenterPointX = navBarToLeftEdge ? ((getDisplaySizeWidth() - navBarSize) / 2) + navBarSize : getDisplaySizeWidth() / 2;
            }
            if (navBarToRightEdge || navBarToLeftEdge) {
                displaySizeHeight = getDisplaySizeHeight();
            } else {
                displaySizeHeight = getDisplaySizeHeight() - navBarSize;
            }
            deleteCenterPointY = displaySizeHeight - this.mListener.helper.mMiniFreeformDeleteCenterPointDistanceY;
        } else {
            deleteCenterPointX = getDisplaySizeWidth() / 2;
            deleteCenterPointY = (getDisplaySizeHeight() - this.navigationHeight) - this.mListener.helper.mMiniFreeformDeleteCenterPointDistanceY;
        }
        double deleteDistance = Math.pow(x - deleteCenterPointX, 2.0d) + Math.pow(y - deleteCenterPointY, 2.0d);
        if (isCheckDelete) {
            checkAreaDistance = isExitDeleteArea ? Math.pow(this.mListener.helper.mMiniFreeformDeleteGapExit, 2.0d) : Math.pow(this.mListener.helper.mMiniFreeformDeleteGapEnter, 2.0d);
        } else if (isPortrait()) {
            checkAreaDistance = Math.pow(this.mListener.helper.mMiniFreeformDeleteDetectDistancePortrait, 2.0d);
        } else {
            checkAreaDistance = Math.pow(this.mListener.helper.mMiniFreeformDeleteDetectDistanceLandscape, 2.0d);
        }
        return deleteDistance <= checkAreaDistance;
    }

    protected void updateCloseGuideCount(boolean isMini) {
        if (isMini) {
            if (isPortrait()) {
                if (this.mPortraitMiniFreeFromCloseGuideCount < 1) {
                    ContentResolver contentResolver = this.mWmService.mContext.getContentResolver();
                    int i = this.mPortraitMiniFreeFromCloseGuideCount + 1;
                    this.mPortraitMiniFreeFromCloseGuideCount = i;
                    Settings.Secure.putInt(contentResolver, PORTRAIT_MINI_FREEFORM_CLOSE_GUIDE_COUNT, i);
                    return;
                }
                return;
            }
            if (this.mLandscapeMiniFreeFromCloseGuideCount < 1) {
                ContentResolver contentResolver2 = this.mWmService.mContext.getContentResolver();
                int i2 = this.mLandscapeMiniFreeFromCloseGuideCount + 1;
                this.mLandscapeMiniFreeFromCloseGuideCount = i2;
                Settings.Secure.putInt(contentResolver2, LANDSCAPE_MINI_FREEFORM_CLOSE_GUIDE_COUNT, i2);
                return;
            }
            return;
        }
        if (isPortrait()) {
            if (this.mPortraitFreeFromCloseGuideCount < 1) {
                ContentResolver contentResolver3 = this.mWmService.mContext.getContentResolver();
                int i3 = this.mPortraitFreeFromCloseGuideCount + 1;
                this.mPortraitFreeFromCloseGuideCount = i3;
                Settings.Secure.putInt(contentResolver3, PORTRAIT_FREEFORM_CLOSE_GUIDE_COUNT, i3);
                return;
            }
            return;
        }
        if (this.mLandscapeFreeFromCloseGuideCount < 1) {
            ContentResolver contentResolver4 = this.mWmService.mContext.getContentResolver();
            int i4 = this.mLandscapeFreeFromCloseGuideCount + 1;
            this.mLandscapeFreeFromCloseGuideCount = i4;
            Settings.Secure.putInt(contentResolver4, LANDSCAPE_FREEFORM_CLOSE_GUIDE_COUNT, i4);
        }
    }

    public static int getNavigationHeight(Context context) throws Resources.NotFoundException {
        Resources resources;
        int resourceId;
        if (context == null) {
            return 0;
        }
        boolean isNavigationShow = Settings.Secure.getInt(context.getContentResolver(), "navigation_gesture_on", 0) == 0;
        if (!isNavigationShow || (resourceId = (resources = context.getResources()).getIdentifier("navigation_bar_height", "dimen", VivoPermissionUtils.OS_PKG)) <= 0) {
            return 0;
        }
        int height = resources.getDimensionPixelSize(resourceId);
        return height;
    }

    protected boolean isPortrait() {
        return this.mWmService.getDefaultDisplayRotation() == 0 || this.mWmService.getDefaultDisplayRotation() == 2;
    }

    public void setIsGestureToMaximize(boolean isGestureToMaximize) {
        this.mIsGestureToMaximize = isGestureToMaximize;
    }

    public boolean isGestureToMaximize() {
        return this.mIsGestureToMaximize;
    }
}
