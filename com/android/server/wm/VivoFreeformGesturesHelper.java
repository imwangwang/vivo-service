package com.android.server.wm;

import android.R;
import android.app.WallpaperManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PaintFlagsDrawFilter;
import android.graphics.Point;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Region;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.IBinder;
import android.os.SystemProperties;
import android.os.SystemVibrator;
import android.os.Vibrator;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.MathUtils;
import android.util.VivoFreeformUtil;
import android.view.InsetsState;
import android.view.MotionEvent;
import android.view.SurfaceControl;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.window.ScreenCapture;
import com.android.server.LocalServices;
import com.android.server.input.InputManagerInternal;
import com.android.server.wm.VivoFreeformGesturesPointerEventListener;
import com.vivo.services.vivo4dgamevibrator.Vivo4DGameVibratorService;
import java.util.HashSet;
import java.util.function.Predicate;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFreeformGesturesHelper extends VivoBaseFreeformGestureHelper implements ConfigurationContainerListener {
    private static final int CANCEL_EVENTS_DELTA_MIN = 3;
    private static final boolean DEBUG = false;
    public int mCornerTouchDetectHeightOrWidth;
    public int mDecorCaptionHeight;
    public int mDecorResizeBorderWidth;
    private float mDragDistanceX;
    private float mDragDistanceY;
    public int mFastDeleteDis;
    public int mFreeformLandScrnDragDampDistance;
    public int mFreeformLandScrnLandWinCriticalHeight;
    public int mFreeformLandScrnLandWinCriticalWidth;
    public int mFreeformLandScrnLandWinDefHeight;
    public int mFreeformLandScrnLandWinDefWidth;
    public int mFreeformLandScrnLandWinMaxHeight;
    public int mFreeformLandScrnLandWinMaxWidth;
    public int mFreeformLandScrnLandWinMinHeight;
    public int mFreeformLandScrnLandWinMinWidth;
    public int mFreeformLandScrnPortWinCriticalHeight;
    public int mFreeformLandScrnPortWinCriticalWidth;
    public int mFreeformLandScrnPortWinDefHeight;
    public int mFreeformLandScrnPortWinDefWidth;
    public int mFreeformLandScrnPortWinMaxHeight;
    public int mFreeformLandScrnPortWinMaxWidth;
    public int mFreeformLandScrnPortWinMinHeight;
    public int mFreeformLandScrnPortWinMinWidth;
    private VivoMiniFreeformGestureHelper mFreeformMiniGestureHelper;
    public int mFreeformPortScrnDragDampDistance;
    public int mFreeformPortScrnLandWinDefHeight;
    public int mFreeformPortScrnLandWinDefWidth;
    public int mFreeformPortScrnLandWinMaxHeight;
    public int mFreeformPortScrnLandWinMaxWidth;
    public int mFreeformPortScrnLandWinMinHeight;
    public int mFreeformPortScrnLandWinMinWidth;
    public int mFreeformPortScrnPortWinCriticalHeight;
    public int mFreeformPortScrnPortWinCriticalWidth;
    public int mFreeformPortScrnPortWinDefHeight;
    public int mFreeformPortScrnPortWinDefWidth;
    public int mFreeformPortScrnPortWinMaxHeight;
    public int mFreeformPortScrnPortWinMaxWidth;
    public int mFreeformPortScrnPortWinMinHeight;
    public int mFreeformPortScrnPortWinMinWidth;
    private int mFreeformWindowWidthWhenDown;
    private int mFreeformWindowWidthWhenUp;
    public int mFullscreenCornerTouchDetectHeightOrWidth;
    public int mFullscreenIndicatorCorner;
    public int mFullscreenIndicatorLineWidth;
    public int mFullscreenRegionWidth;
    public int mGestureDetectWidthInner;
    public int mGestureDetectWidthOutter;
    public int mGestureIndicatorHeight;
    public int mMinSpeed;
    public int mMiniFreeformDefaultGapHeight;
    public int mMiniFreeformDefaultGapHeightBetween;
    public int mMiniFreeformDefaultGapWidth;
    public int mMiniFreeformDeleteCenterPointDistanceY;
    public int mMiniFreeformDeleteDetectDistanceLandscape;
    public int mMiniFreeformDeleteDetectDistancePortrait;
    public int mMiniFreeformDeleteGapEnter;
    public int mMiniFreeformDeleteGapExit;
    int mMinimizedAppIconSize;
    public int mPhoneGPTFreeformPortScrnPortWinMinHeight;
    public int mPhoneGPTFreeformPortScrnPortWinMinWidth;
    private IBinder mPointerDispatcherToken;
    public int mRadius;
    private InputManagerInternal service;
    private static final String TAG = VivoFreeformGesturesHelper.class.getSimpleName();
    private static final float MATH_TAN_DEGREES_LIMIT = (float) Math.tan(Math.toRadians(15.0d));
    public Point mDisplaySize = new Point();
    public boolean mUnFoldableState = false;
    private int mLastDisplayId = -1;
    private final double ONE_PAD_HEIGHT = 2560.0d;
    private final double ONE_PAD_WIDTH = 1600.0d;
    private float mFreeformWindowScaleRatio = 0.0f;
    private int mInitialDisplayDensityDpi = 0;
    private int mDefaultDisplayDensityDpi = 0;
    private int mStatusBarHeight = 0;
    public final int mFullScreenMaxLineFadeColor = 1013759;
    public final int mFullScreenMaxLineFadeNightColor = 2590207;
    private HashSet<String> overlayWindowExcept = new HashSet<String>() { // from class: com.android.server.wm.VivoFreeformGesturesHelper.1
        {
            add("freeform_drag_resize_guide_view");
            add("VivoHoverModeGuidePanel");
            add("freeform_corner_or_side_guide_view");
            add("freeform_indicator_move_guide_view");
            add("MultiLandscapeDivider");
            add("UniversalFilterView");
            add("GameControlSettingsView");
            add("PhoneGptMaskLayer");
        }
    };
    private HashSet<String> needIgnoreBottomInnerActivities = new HashSet<String>() { // from class: com.android.server.wm.VivoFreeformGesturesHelper.2
        {
            add("com.tencent.mm.ui.LauncherUI");
            add("com.tencent.mm.ui.chatting.ChattingUI");
            add("com.tencent.mobileqq.activity.SplashActivity");
        }
    };
    private final Runnable vibrator = new Runnable() { // from class: com.android.server.wm.VivoFreeformGesturesHelper$$ExternalSyntheticLambda2
        @Override // java.lang.Runnable
        public final void run() {
            this.f$0.lambda$new$1();
        }
    };
    public boolean mShouldCheckCancelEvents = false;

    public VivoFreeformGesturesHelper(WindowManagerService service, VivoFreeformGesturesPointerEventListener listener, VivoMiniFreeformGestureHelper miniFreeformGestureHelper) {
        this.mWmService = service;
        this.mFreeformMiniGestureHelper = miniFreeformGestureHelper;
        this.mListener = listener;
        this.mPortraitFreeFromCloseGuideCount = Settings.Secure.getInt(this.mWmService.mContext.getContentResolver(), "portrait_freeform_close_guide_count", 0);
        this.mLandscapeFreeFromCloseGuideCount = Settings.Secure.getInt(this.mWmService.mContext.getContentResolver(), "landscape_freeform_close_guide_count", 0);
        this.windowType = 1;
    }

    public void onMergedOverrideConfigurationChanged(Configuration mergedOverrideConfiguration) {
        boolean isUnFoldable;
        if (mergedOverrideConfiguration != null && (this.mInitialDisplayDensityDpi != mergedOverrideConfiguration.densityDpi || this.mDefaultDisplayDensityDpi != this.mWmService.getInitialDisplayDensity(0))) {
            initializeDimensionValuesIfNeeded();
            VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().resetAllFreeFormRecordBounds();
            this.mInitialDisplayDensityDpi = mergedOverrideConfiguration.densityDpi;
            this.mDefaultDisplayDensityDpi = this.mWmService.getInitialDisplayDensity(0);
        }
        if (VivoFreeformUtils.isFoldDev() && mergedOverrideConfiguration != null) {
            int screenLayoutLongMask = mergedOverrideConfiguration.screenLayout & 48;
            int screenLayoutSizeMask = mergedOverrideConfiguration.screenLayout & 15;
            VSlog.d(TAG, "onMergedOverrideConfigurationChanged, screenLayoutLongMask: " + screenLayoutLongMask + ", screenLayoutSizeMask: " + screenLayoutSizeMask + ", densityDpi: " + mergedOverrideConfiguration.densityDpi + ", UniqueId: " + this.mWmService.mContext.getDisplay().getUniqueId());
            if (screenLayoutLongMask == 32 && (screenLayoutSizeMask == 2 || mergedOverrideConfiguration.densityDpi > 480)) {
                isUnFoldable = false;
            } else {
                if (screenLayoutLongMask != 16) {
                    return;
                }
                if (screenLayoutSizeMask == 3 || mergedOverrideConfiguration.densityDpi > 480) {
                    isUnFoldable = true;
                } else {
                    return;
                }
            }
            if (this.mUnFoldableState == isUnFoldable) {
                return;
            }
            this.mUnFoldableState = isUnFoldable;
            initializeDimensionValuesIfNeeded();
            VSlog.d(TAG, "The fold device is in unfoldable state: " + isUnFoldable);
        }
    }

    public void initializeDimensionValuesIfNeeded() {
        int dimensionPixelSize;
        int dimensionPixelSize2;
        int dimensionPixelSize3;
        int dimensionPixelSize4;
        int dimensionPixelSize5;
        int dimensionPixelSize6;
        int dimensionPixelSize7;
        int dimensionPixelSize8;
        int dimensionPixelSize9;
        int dimensionPixelSize10;
        int dimensionPixelSize11;
        int dimensionPixelSize12;
        int dimensionPixelSize13;
        int dimensionPixelSize14;
        int dimensionPixelSize15;
        int dimensionPixelSize16;
        int dimensionPixelSize17;
        int dimensionPixelSize18;
        int dimensionPixelSize19;
        int dimensionPixelSize20;
        int dimensionPixelSize21;
        int dimensionPixelSize22;
        int dimensionPixelSize23;
        int dimensionPixelSize24;
        int dimensionPixelSize25;
        int dimensionPixelSize26;
        int dimensionPixelSize27;
        int dimensionPixelSize28;
        int dimensionPixelSize29;
        int dimensionPixelSize30;
        int dimensionPixelSize31;
        int dimensionPixelSize32;
        Resources resources = this.mWmService.mContext.getResources();
        float dpiScale = (resources.getConfiguration().densityDpi * 1.0f) / this.mWmService.getInitialDisplayDensity(0);
        if (VivoFreeformUtils.isFos14()) {
            Point displaySize = new Point();
            this.mWmService.mContext.getDisplayNoVerify().getRealSize(displaySize);
            int sw = Math.min(displaySize.x, displaySize.y);
            int defaultDensity = VivoFreeFormMinimizeHelper.getDefaultDensityAccordingSmallestWidth(sw);
            dpiScale = resources.getConfiguration().densityDpi / defaultDensity;
        }
        if ((FtBuild.getRomVersion() >= 13.0f || VivoFreeformUtils.isFos14()) && !VivoFreeformUtils.sIsPadDevice) {
            if (VivoFreeformUtils.isFoldDev()) {
                if (this.mUnFoldableState) {
                    dimensionPixelSize = (int) (resources.getDimensionPixelSize(51118871) / dpiScale);
                } else {
                    dimensionPixelSize = (int) (resources.getDimensionPixelSize(51118872) / dpiScale);
                }
                this.mFreeformPortScrnPortWinMaxWidth = dimensionPixelSize;
                if (this.mUnFoldableState) {
                    dimensionPixelSize2 = (int) (resources.getDimensionPixelSize(51118866) / dpiScale);
                } else {
                    dimensionPixelSize2 = (int) (resources.getDimensionPixelSize(51118867) / dpiScale);
                }
                this.mFreeformPortScrnPortWinMaxHeight = dimensionPixelSize2;
                if (this.mUnFoldableState) {
                    dimensionPixelSize3 = (int) (resources.getDimensionPixelSize(51118861) / dpiScale);
                } else {
                    dimensionPixelSize3 = (int) (resources.getDimensionPixelSize(51118862) / dpiScale);
                }
                this.mFreeformPortScrnPortWinDefWidth = dimensionPixelSize3;
                if (this.mUnFoldableState) {
                    dimensionPixelSize4 = (int) (resources.getDimensionPixelSize(51118856) / dpiScale);
                } else {
                    dimensionPixelSize4 = (int) (resources.getDimensionPixelSize(51118857) / dpiScale);
                }
                this.mFreeformPortScrnPortWinDefHeight = dimensionPixelSize4;
                if (this.mUnFoldableState) {
                    dimensionPixelSize5 = (int) (resources.getDimensionPixelSize(51118851) / dpiScale);
                } else {
                    dimensionPixelSize5 = (int) (resources.getDimensionPixelSize(51118852) / dpiScale);
                }
                this.mFreeformPortScrnPortWinCriticalWidth = dimensionPixelSize5;
                if (this.mUnFoldableState) {
                    dimensionPixelSize6 = (int) (resources.getDimensionPixelSize(51118847) / dpiScale);
                } else {
                    dimensionPixelSize6 = (int) (resources.getDimensionPixelSize(51118848) / dpiScale);
                }
                this.mFreeformPortScrnPortWinCriticalHeight = dimensionPixelSize6;
                if (this.mUnFoldableState) {
                    dimensionPixelSize7 = (int) (resources.getDimensionPixelSize(51118881) / dpiScale);
                } else {
                    dimensionPixelSize7 = (int) (resources.getDimensionPixelSize(51118882) / dpiScale);
                }
                this.mFreeformPortScrnPortWinMinWidth = dimensionPixelSize7;
                if (this.mUnFoldableState) {
                    dimensionPixelSize8 = (int) (resources.getDimensionPixelSize(51118876) / dpiScale);
                } else {
                    dimensionPixelSize8 = (int) (resources.getDimensionPixelSize(51118877) / dpiScale);
                }
                this.mFreeformPortScrnPortWinMinHeight = dimensionPixelSize8;
                if (this.mUnFoldableState) {
                    dimensionPixelSize9 = (int) (resources.getDimensionPixelSize(51118818) / dpiScale);
                } else {
                    dimensionPixelSize9 = (int) (resources.getDimensionPixelSize(51118819) / dpiScale);
                }
                this.mPhoneGPTFreeformPortScrnPortWinMinWidth = dimensionPixelSize9;
                if (this.mUnFoldableState) {
                    dimensionPixelSize10 = (int) (resources.getDimensionPixelSize(51118815) / dpiScale);
                } else {
                    dimensionPixelSize10 = (int) (resources.getDimensionPixelSize(51118816) / dpiScale);
                }
                this.mPhoneGPTFreeformPortScrnPortWinMinHeight = dimensionPixelSize10;
                if (this.mUnFoldableState) {
                    dimensionPixelSize11 = (int) (resources.getDimensionPixelSize(51118768) / dpiScale);
                } else {
                    dimensionPixelSize11 = (int) (resources.getDimensionPixelSize(51118769) / dpiScale);
                }
                this.mFreeformLandScrnPortWinMaxWidth = dimensionPixelSize11;
                if (this.mUnFoldableState) {
                    dimensionPixelSize12 = (int) (resources.getDimensionPixelSize(51118763) / dpiScale);
                } else {
                    dimensionPixelSize12 = (int) (resources.getDimensionPixelSize(51118764) / dpiScale);
                }
                this.mFreeformLandScrnPortWinMaxHeight = dimensionPixelSize12;
                if (this.mUnFoldableState) {
                    dimensionPixelSize13 = (int) (resources.getDimensionPixelSize(51118758) / dpiScale);
                } else {
                    dimensionPixelSize13 = (int) (resources.getDimensionPixelSize(51118759) / dpiScale);
                }
                this.mFreeformLandScrnPortWinDefWidth = dimensionPixelSize13;
                if (this.mUnFoldableState) {
                    dimensionPixelSize14 = (int) (resources.getDimensionPixelSize(51118753) / dpiScale);
                } else {
                    dimensionPixelSize14 = (int) (resources.getDimensionPixelSize(51118754) / dpiScale);
                }
                this.mFreeformLandScrnPortWinDefHeight = dimensionPixelSize14;
                if (this.mUnFoldableState) {
                    dimensionPixelSize15 = (int) (resources.getDimensionPixelSize(51118748) / dpiScale);
                } else {
                    dimensionPixelSize15 = (int) (resources.getDimensionPixelSize(51118749) / dpiScale);
                }
                this.mFreeformLandScrnPortWinCriticalWidth = dimensionPixelSize15;
                if (this.mUnFoldableState) {
                    dimensionPixelSize16 = (int) (resources.getDimensionPixelSize(51118744) / dpiScale);
                } else {
                    dimensionPixelSize16 = (int) (resources.getDimensionPixelSize(51118745) / dpiScale);
                }
                this.mFreeformLandScrnPortWinCriticalHeight = dimensionPixelSize16;
                if (this.mUnFoldableState) {
                    dimensionPixelSize17 = (int) (resources.getDimensionPixelSize(51118778) / dpiScale);
                } else {
                    dimensionPixelSize17 = (int) (resources.getDimensionPixelSize(51118779) / dpiScale);
                }
                this.mFreeformLandScrnPortWinMinWidth = dimensionPixelSize17;
                if (this.mUnFoldableState) {
                    dimensionPixelSize18 = (int) (resources.getDimensionPixelSize(51118773) / dpiScale);
                } else {
                    dimensionPixelSize18 = (int) (resources.getDimensionPixelSize(51118774) / dpiScale);
                }
                this.mFreeformLandScrnPortWinMinHeight = dimensionPixelSize18;
                if (this.mUnFoldableState) {
                    dimensionPixelSize19 = (int) (resources.getDimensionPixelSize(51118730) / dpiScale);
                } else {
                    dimensionPixelSize19 = (int) (resources.getDimensionPixelSize(51118731) / dpiScale);
                }
                this.mFreeformLandScrnLandWinMaxWidth = dimensionPixelSize19;
                if (this.mUnFoldableState) {
                    dimensionPixelSize20 = (int) (resources.getDimensionPixelSize(51118725) / dpiScale);
                } else {
                    dimensionPixelSize20 = (int) (resources.getDimensionPixelSize(51118726) / dpiScale);
                }
                this.mFreeformLandScrnLandWinMaxHeight = dimensionPixelSize20;
                if (this.mUnFoldableState) {
                    dimensionPixelSize21 = (int) (resources.getDimensionPixelSize(51118720) / dpiScale);
                } else {
                    dimensionPixelSize21 = (int) (resources.getDimensionPixelSize(51118721) / dpiScale);
                }
                this.mFreeformLandScrnLandWinDefWidth = dimensionPixelSize21;
                if (this.mUnFoldableState) {
                    dimensionPixelSize22 = (int) (resources.getDimensionPixelSize(51118715) / dpiScale);
                } else {
                    dimensionPixelSize22 = (int) (resources.getDimensionPixelSize(51118716) / dpiScale);
                }
                this.mFreeformLandScrnLandWinDefHeight = dimensionPixelSize22;
                if (this.mUnFoldableState) {
                    dimensionPixelSize23 = (int) (resources.getDimensionPixelSize(51118710) / dpiScale);
                } else {
                    dimensionPixelSize23 = (int) (resources.getDimensionPixelSize(51118711) / dpiScale);
                }
                this.mFreeformLandScrnLandWinCriticalWidth = dimensionPixelSize23;
                if (this.mUnFoldableState) {
                    dimensionPixelSize24 = (int) (resources.getDimensionPixelSize(51118706) / dpiScale);
                } else {
                    dimensionPixelSize24 = (int) (resources.getDimensionPixelSize(51118707) / dpiScale);
                }
                this.mFreeformLandScrnLandWinCriticalHeight = dimensionPixelSize24;
                if (this.mUnFoldableState) {
                    dimensionPixelSize25 = (int) (resources.getDimensionPixelSize(51118740) / dpiScale);
                } else {
                    dimensionPixelSize25 = (int) (resources.getDimensionPixelSize(51118741) / dpiScale);
                }
                this.mFreeformLandScrnLandWinMinWidth = dimensionPixelSize25;
                if (this.mUnFoldableState) {
                    dimensionPixelSize26 = (int) (resources.getDimensionPixelSize(51118735) / dpiScale);
                } else {
                    dimensionPixelSize26 = (int) (resources.getDimensionPixelSize(51118736) / dpiScale);
                }
                this.mFreeformLandScrnLandWinMinHeight = dimensionPixelSize26;
                this.mFreeformPortScrnLandWinDefWidth = this.mFreeformLandScrnLandWinDefWidth;
                this.mFreeformPortScrnLandWinDefHeight = this.mFreeformLandScrnLandWinDefHeight;
                if (this.mUnFoldableState) {
                    dimensionPixelSize27 = (int) (resources.getDimensionPixelSize(51118837) / dpiScale);
                } else {
                    dimensionPixelSize27 = (int) (resources.getDimensionPixelSize(51118838) / dpiScale);
                }
                this.mFreeformPortScrnLandWinMaxWidth = dimensionPixelSize27;
                if (this.mUnFoldableState) {
                    dimensionPixelSize28 = (int) (resources.getDimensionPixelSize(51118833) / dpiScale);
                } else {
                    dimensionPixelSize28 = (int) (resources.getDimensionPixelSize(51118834) / dpiScale);
                }
                this.mFreeformPortScrnLandWinMaxHeight = dimensionPixelSize28;
                if (this.mUnFoldableState) {
                    dimensionPixelSize29 = (int) (resources.getDimensionPixelSize(51118844) / dpiScale);
                } else {
                    dimensionPixelSize29 = (int) (resources.getDimensionPixelSize(51118845) / dpiScale);
                }
                this.mFreeformPortScrnLandWinMinWidth = dimensionPixelSize29;
                if (this.mUnFoldableState) {
                    dimensionPixelSize30 = (int) (resources.getDimensionPixelSize(51118841) / dpiScale);
                } else {
                    dimensionPixelSize30 = (int) (resources.getDimensionPixelSize(51118842) / dpiScale);
                }
                this.mFreeformPortScrnLandWinMinHeight = dimensionPixelSize30;
                this.mMiniFreeformDefaultGapWidth = (int) (resources.getDimensionPixelSize(51118260) / dpiScale);
                this.mMiniFreeformDefaultGapHeight = (int) (resources.getDimensionPixelSize(51118258) / dpiScale);
                this.mMiniFreeformDefaultGapHeightBetween = (int) (resources.getDimensionPixelSize(51118257) / dpiScale);
            } else {
                this.mFreeformPortScrnPortWinMaxWidth = (int) (resources.getDimensionPixelSize(51118874) / dpiScale);
                this.mFreeformPortScrnPortWinMaxHeight = (int) (resources.getDimensionPixelSize(51118869) / dpiScale);
                this.mFreeformPortScrnPortWinDefWidth = (int) (resources.getDimensionPixelSize(51118864) / dpiScale);
                this.mFreeformPortScrnPortWinDefHeight = (int) (resources.getDimensionPixelSize(51118859) / dpiScale);
                this.mFreeformPortScrnPortWinCriticalWidth = (int) (resources.getDimensionPixelSize(51118854) / dpiScale);
                this.mFreeformPortScrnPortWinCriticalHeight = (int) (resources.getDimensionPixelSize(51118850) / dpiScale);
                this.mFreeformPortScrnPortWinMinWidth = (int) (resources.getDimensionPixelSize(51118884) / dpiScale);
                this.mFreeformPortScrnPortWinMinHeight = (int) (resources.getDimensionPixelSize(51118879) / dpiScale);
                this.mPhoneGPTFreeformPortScrnPortWinMinWidth = (int) (resources.getDimensionPixelSize(51118820) / dpiScale);
                this.mPhoneGPTFreeformPortScrnPortWinMinHeight = (int) (resources.getDimensionPixelSize(51118817) / dpiScale);
                this.mFreeformLandScrnPortWinMaxWidth = (int) (resources.getDimensionPixelSize(51118771) / dpiScale);
                this.mFreeformLandScrnPortWinMaxHeight = (int) (resources.getDimensionPixelSize(51118766) / dpiScale);
                this.mFreeformLandScrnPortWinDefWidth = (int) (resources.getDimensionPixelSize(51118761) / dpiScale);
                this.mFreeformLandScrnPortWinDefHeight = (int) (resources.getDimensionPixelSize(51118756) / dpiScale);
                this.mFreeformLandScrnPortWinCriticalWidth = (int) (resources.getDimensionPixelSize(51118751) / dpiScale);
                this.mFreeformLandScrnPortWinCriticalHeight = (int) (resources.getDimensionPixelSize(51118747) / dpiScale);
                this.mFreeformLandScrnPortWinMinWidth = (int) (resources.getDimensionPixelSize(51118781) / dpiScale);
                this.mFreeformLandScrnPortWinMinHeight = (int) (resources.getDimensionPixelSize(51118776) / dpiScale);
                this.mFreeformLandScrnLandWinMaxWidth = (int) (resources.getDimensionPixelSize(51118733) / dpiScale);
                this.mFreeformLandScrnLandWinMaxHeight = (int) (resources.getDimensionPixelSize(51118728) / dpiScale);
                this.mFreeformLandScrnLandWinDefWidth = (int) (resources.getDimensionPixelSize(51118723) / dpiScale);
                this.mFreeformLandScrnLandWinDefHeight = (int) (resources.getDimensionPixelSize(51118718) / dpiScale);
                this.mFreeformLandScrnLandWinCriticalWidth = (int) (resources.getDimensionPixelSize(51118713) / dpiScale);
                this.mFreeformLandScrnLandWinCriticalHeight = (int) (resources.getDimensionPixelSize(51118709) / dpiScale);
                this.mFreeformLandScrnLandWinMinWidth = (int) (resources.getDimensionPixelSize(51118743) / dpiScale);
                this.mFreeformLandScrnLandWinMinHeight = (int) (resources.getDimensionPixelSize(51118738) / dpiScale);
                this.mFreeformPortScrnLandWinDefWidth = this.mFreeformLandScrnLandWinDefWidth;
                this.mFreeformPortScrnLandWinDefHeight = this.mFreeformLandScrnLandWinDefHeight;
                this.mFreeformPortScrnLandWinMaxWidth = (int) (resources.getDimensionPixelSize(51118840) / dpiScale);
                this.mFreeformPortScrnLandWinMaxHeight = (int) (resources.getDimensionPixelSize(51118836) / dpiScale);
                this.mFreeformPortScrnLandWinMinWidth = (int) (resources.getDimensionPixelSize(51118743) / dpiScale);
                this.mFreeformPortScrnLandWinMinHeight = (int) (resources.getDimensionPixelSize(51118738) / dpiScale);
                this.mMiniFreeformDefaultGapWidth = (int) (resources.getDimensionPixelSize(51118259) / dpiScale);
                this.mMiniFreeformDefaultGapHeight = (int) (resources.getDimensionPixelSize(51118256) / dpiScale);
                this.mMiniFreeformDefaultGapHeightBetween = (int) (resources.getDimensionPixelSize(51118257) / dpiScale);
            }
            this.mRadius = (int) (resources.getDimensionPixelSize(51118918) / dpiScale);
            this.mDecorCaptionHeight = (int) ((VivoFreeformUtils.isFos14() ? resources.getDimensionPixelSize(51118686) : resources.getDimensionPixelSize(51118688)) / dpiScale);
        } else if (VivoFreeformUtils.sIsPadDevice) {
            this.mFreeformPortScrnPortWinMaxWidth = (int) (resources.getDimensionPixelSize(51118873) / dpiScale);
            this.mFreeformPortScrnPortWinMaxHeight = (int) (resources.getDimensionPixelSize(51118868) / dpiScale);
            this.mFreeformPortScrnPortWinDefWidth = (int) (resources.getDimensionPixelSize(51118863) / dpiScale);
            this.mFreeformPortScrnPortWinDefHeight = (int) (resources.getDimensionPixelSize(51118858) / dpiScale);
            this.mFreeformPortScrnPortWinCriticalWidth = (int) (resources.getDimensionPixelSize(51118853) / dpiScale);
            this.mFreeformPortScrnPortWinCriticalHeight = (int) (resources.getDimensionPixelSize(51118849) / dpiScale);
            this.mFreeformPortScrnPortWinMinWidth = (int) (resources.getDimensionPixelSize(51118883) / dpiScale);
            this.mFreeformPortScrnPortWinMinHeight = (int) (resources.getDimensionPixelSize(51118878) / dpiScale);
            this.mFreeformLandScrnPortWinMaxWidth = (int) (resources.getDimensionPixelSize(51118770) / dpiScale);
            this.mFreeformLandScrnPortWinMaxHeight = (int) (resources.getDimensionPixelSize(51118765) / dpiScale);
            this.mFreeformLandScrnPortWinDefWidth = (int) (resources.getDimensionPixelSize(51118760) / dpiScale);
            this.mFreeformLandScrnPortWinDefHeight = (int) (resources.getDimensionPixelSize(51118755) / dpiScale);
            this.mFreeformLandScrnPortWinCriticalWidth = (int) (resources.getDimensionPixelSize(51118750) / dpiScale);
            this.mFreeformLandScrnPortWinCriticalHeight = (int) (resources.getDimensionPixelSize(51118746) / dpiScale);
            this.mFreeformLandScrnPortWinMinWidth = (int) (resources.getDimensionPixelSize(51118780) / dpiScale);
            this.mFreeformLandScrnPortWinMinHeight = (int) (resources.getDimensionPixelSize(51118775) / dpiScale);
            this.mFreeformLandScrnLandWinMaxWidth = (int) (resources.getDimensionPixelSize(51118732) / dpiScale);
            this.mFreeformLandScrnLandWinMaxHeight = (int) (resources.getDimensionPixelSize(51118727) / dpiScale);
            this.mFreeformLandScrnLandWinDefWidth = (int) (resources.getDimensionPixelSize(51118722) / dpiScale);
            this.mFreeformLandScrnLandWinDefHeight = (int) (resources.getDimensionPixelSize(51118717) / dpiScale);
            this.mFreeformLandScrnLandWinCriticalWidth = (int) (resources.getDimensionPixelSize(51118712) / dpiScale);
            this.mFreeformLandScrnLandWinCriticalHeight = (int) (resources.getDimensionPixelSize(51118708) / dpiScale);
            this.mFreeformLandScrnLandWinMinWidth = (int) (resources.getDimensionPixelSize(51118742) / dpiScale);
            this.mFreeformLandScrnLandWinMinHeight = (int) (resources.getDimensionPixelSize(51118737) / dpiScale);
            this.mRadius = (int) (resources.getDimensionPixelSize(51118917) / dpiScale);
            this.mDecorCaptionHeight = (int) (resources.getDimensionPixelSize(51118687) / dpiScale);
            this.mFreeformPortScrnLandWinDefWidth = (int) (resources.getDimensionPixelSize(51118832) / dpiScale);
            this.mFreeformPortScrnLandWinDefHeight = (int) (resources.getDimensionPixelSize(51118829) / dpiScale);
            setPadLandScrnPortWinMaxSize();
            this.mFreeformPortScrnLandWinMaxWidth = (int) (resources.getDimensionPixelSize(51118732) / dpiScale);
            this.mFreeformPortScrnLandWinMaxHeight = (int) (resources.getDimensionPixelSize(51118727) / dpiScale);
            this.mFreeformPortScrnLandWinMinWidth = (int) (resources.getDimensionPixelSize(51118742) / dpiScale);
            this.mFreeformPortScrnLandWinMinHeight = (int) (resources.getDimensionPixelSize(51118737) / dpiScale);
            this.mFreeformPortScrnLandWinMaxWidth = (int) (resources.getDimensionPixelSize(51118839) / dpiScale);
            this.mFreeformPortScrnLandWinMaxHeight = (int) (resources.getDimensionPixelSize(51118835) / dpiScale);
            this.mFreeformPortScrnLandWinMinWidth = (int) (resources.getDimensionPixelSize(51118846) / dpiScale);
            this.mFreeformPortScrnLandWinMinHeight = (int) (resources.getDimensionPixelSize(51118843) / dpiScale);
            this.mMiniFreeformDefaultGapWidth = (int) (resources.getDimensionPixelSize(51118259) / dpiScale);
            this.mMiniFreeformDefaultGapHeight = (int) (resources.getDimensionPixelSize(51118256) / dpiScale);
            this.mMiniFreeformDefaultGapHeightBetween = (int) (resources.getDimensionPixelSize(51118257) / dpiScale);
        } else {
            this.mFreeformPortScrnPortWinMaxWidth = (int) (resources.getDimensionPixelSize(51118870) / dpiScale);
            this.mFreeformPortScrnPortWinMaxHeight = (int) (resources.getDimensionPixelSize(51118865) / dpiScale);
            this.mFreeformPortScrnPortWinDefWidth = (int) (resources.getDimensionPixelSize(51118860) / dpiScale);
            this.mFreeformPortScrnPortWinDefHeight = (int) (resources.getDimensionPixelSize(51118855) / dpiScale);
            this.mFreeformPortScrnPortWinMinWidth = (int) (resources.getDimensionPixelSize(51118880) / dpiScale);
            this.mFreeformPortScrnPortWinMinHeight = (int) (resources.getDimensionPixelSize(51118875) / dpiScale);
            this.mFreeformPortScrnPortWinCriticalWidth = this.mFreeformPortScrnPortWinMinWidth;
            this.mFreeformPortScrnPortWinCriticalHeight = this.mFreeformPortScrnPortWinMinHeight;
            this.mFreeformLandScrnPortWinMaxWidth = (int) (resources.getDimensionPixelSize(51118767) / dpiScale);
            this.mFreeformLandScrnPortWinMaxHeight = (int) (resources.getDimensionPixelSize(51118762) / dpiScale);
            this.mFreeformLandScrnPortWinDefWidth = (int) (resources.getDimensionPixelSize(51118757) / dpiScale);
            this.mFreeformLandScrnPortWinDefHeight = (int) (resources.getDimensionPixelSize(51118752) / dpiScale);
            this.mFreeformLandScrnPortWinMinWidth = (int) (resources.getDimensionPixelSize(51118777) / dpiScale);
            this.mFreeformLandScrnPortWinMinHeight = (int) (resources.getDimensionPixelSize(51118772) / dpiScale);
            this.mFreeformLandScrnPortWinCriticalWidth = this.mFreeformLandScrnPortWinMinWidth;
            this.mFreeformLandScrnPortWinCriticalHeight = this.mFreeformLandScrnPortWinMinHeight;
            this.mFreeformLandScrnLandWinMaxWidth = (int) (resources.getDimensionPixelSize(51118729) / dpiScale);
            this.mFreeformLandScrnLandWinMaxHeight = (int) (resources.getDimensionPixelSize(51118724) / dpiScale);
            this.mFreeformLandScrnLandWinDefWidth = (int) (resources.getDimensionPixelSize(51118719) / dpiScale);
            this.mFreeformLandScrnLandWinDefHeight = (int) (resources.getDimensionPixelSize(51118714) / dpiScale);
            this.mFreeformLandScrnLandWinMinWidth = (int) (resources.getDimensionPixelSize(51118739) / dpiScale);
            this.mFreeformLandScrnLandWinMinHeight = (int) (resources.getDimensionPixelSize(51118734) / dpiScale);
            this.mFreeformLandScrnLandWinCriticalWidth = this.mFreeformLandScrnLandWinMinWidth;
            this.mFreeformLandScrnLandWinCriticalHeight = this.mFreeformLandScrnLandWinMinHeight;
            this.mRadius = (int) (resources.getDimensionPixelSize(51118916) / dpiScale);
            this.mDecorCaptionHeight = (int) (resources.getDimensionPixelSize(51118685) / dpiScale);
            this.mFreeformPortScrnLandWinDefWidth = this.mFreeformLandScrnLandWinDefWidth;
            this.mFreeformPortScrnLandWinDefHeight = this.mFreeformLandScrnLandWinDefHeight;
            this.mFreeformPortScrnLandWinMaxWidth = (int) (resources.getDimensionPixelSize(51118729) / dpiScale);
            this.mFreeformPortScrnLandWinMaxHeight = (int) (resources.getDimensionPixelSize(51118724) / dpiScale);
            this.mFreeformPortScrnLandWinMinWidth = (int) (resources.getDimensionPixelSize(51118739) / dpiScale);
            this.mFreeformPortScrnLandWinMinHeight = (int) (resources.getDimensionPixelSize(51118734) / dpiScale);
            this.mMiniFreeformDefaultGapWidth = (int) (resources.getDimensionPixelSize(51118259) / dpiScale);
            this.mMiniFreeformDefaultGapHeight = (int) (resources.getDimensionPixelSize(51118256) / dpiScale);
            this.mMiniFreeformDefaultGapHeightBetween = (int) (resources.getDimensionPixelSize(51118257) / dpiScale);
        }
        this.mGestureDetectWidthInner = (int) (resources.getDimensionPixelSize(51118245) / dpiScale);
        this.mGestureDetectWidthOutter = (int) (resources.getDimensionPixelSize(51118246) / dpiScale);
        this.mGestureIndicatorHeight = (int) (resources.getDimensionPixelSize(51118615) / dpiScale);
        this.mFastDeleteDis = (int) (resources.getDimensionPixelSize(51118693) / dpiScale);
        this.mMinSpeed = (int) (resources.getDimensionPixelSize(51118694) / dpiScale);
        if (VivoFreeformUtils.isFos14()) {
            dimensionPixelSize31 = (int) (resources.getDimensionPixelSize(51118293) / dpiScale);
        } else {
            dimensionPixelSize31 = (int) (resources.getDimensionPixelSize(51118292) / dpiScale);
        }
        this.mFreeformPortScrnDragDampDistance = dimensionPixelSize31;
        if (VivoFreeformUtils.isFos14()) {
            dimensionPixelSize32 = (int) (resources.getDimensionPixelSize(51118250) / dpiScale);
        } else {
            dimensionPixelSize32 = (int) (resources.getDimensionPixelSize(51118249) / dpiScale);
        }
        this.mFreeformLandScrnDragDampDistance = dimensionPixelSize32;
        this.mFullscreenRegionWidth = (int) (resources.getDimensionPixelSize(51118244) / dpiScale);
        this.mFullscreenIndicatorCorner = (int) (resources.getDimensionPixelSize(51118242) / dpiScale);
        this.mFullscreenIndicatorLineWidth = (int) (resources.getDimensionPixelSize(51118243) / dpiScale);
        this.mMinimizedAppIconSize = (int) (resources.getDimensionPixelSize(51118247) / dpiScale);
        this.mDecorResizeBorderWidth = (int) (resources.getDimensionPixelSize(51118248) / dpiScale);
        this.mCornerTouchDetectHeightOrWidth = (int) (resources.getDimensionPixelSize(51118691) / dpiScale);
        if (VivoFreeformUtils.sIsPadDevice) {
            this.mFullscreenCornerTouchDetectHeightOrWidth = (int) (resources.getDimensionPixelSize(51118696) / dpiScale);
        } else {
            this.mFullscreenCornerTouchDetectHeightOrWidth = (int) (resources.getDimensionPixelSize(51118695) / dpiScale);
        }
        this.mMiniFreeformDeleteDetectDistancePortrait = (int) (resources.getDimensionPixelSize(51118253) / dpiScale);
        this.mMiniFreeformDeleteDetectDistanceLandscape = (int) (resources.getDimensionPixelSize(51118252) / dpiScale);
        this.mMiniFreeformDeleteGapEnter = (int) (resources.getDimensionPixelSize(51118254) / dpiScale);
        this.mMiniFreeformDeleteGapExit = (int) (resources.getDimensionPixelSize(51118255) / dpiScale);
        this.mMiniFreeformDeleteCenterPointDistanceY = (int) (resources.getDimensionPixelSize(51118251) / dpiScale);
        Point displaySize2 = new Point();
        this.mWmService.mContext.getDisplayNoVerify().getRealSize(displaySize2);
        this.mDisplaySize.set(Math.min(displaySize2.x, displaySize2.y), Math.max(displaySize2.x, displaySize2.y));
        this.mStatusBarHeight = resources.getDimensionPixelSize(R.dimen.text_size_body_2_material);
    }

    private void setPadLandScrnPortWinMaxSize() {
        WindowManager windowManager = (WindowManager) this.mWmService.mContext.getSystemService("window");
        DisplayMetrics metrics = new DisplayMetrics();
        windowManager.getDefaultDisplay().getRealMetrics(metrics);
        int screenHight = metrics.heightPixels;
        int screenWidth = metrics.widthPixels;
        if (metrics.heightPixels < metrics.widthPixels) {
            screenHight = metrics.widthPixels;
            screenWidth = metrics.heightPixels;
        }
        double height_ratio = screenHight / 2560.0d;
        double width_ratio = screenWidth / 1600.0d;
        this.mFreeformPortScrnLandWinDefWidth = (int) (this.mFreeformPortScrnLandWinDefWidth * width_ratio);
        this.mFreeformPortScrnLandWinDefHeight = (int) (this.mFreeformPortScrnLandWinDefHeight * width_ratio);
        this.mFreeformLandScrnPortWinMaxWidth = (int) (this.mFreeformLandScrnPortWinMaxWidth * height_ratio);
        this.mFreeformLandScrnPortWinMaxHeight = (int) (this.mFreeformLandScrnPortWinMaxHeight * height_ratio);
    }

    public boolean hasOtherWinOverlay(final int x, final int y, final String title) {
        WindowState topTouchableWin;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                topTouchableWin = this.mWmService.mRoot.getDefaultDisplay().getWindow(new Predicate() { // from class: com.android.server.wm.VivoFreeformGesturesHelper$$ExternalSyntheticLambda1
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return VivoFreeformGesturesHelper.lambda$hasOtherWinOverlay$0(title, x, y, (WindowState) obj);
                    }
                });
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        if (VivoFreeformUtil.DEBUG) {
            VSlog.d(TAG, "hasOtherWinOverlay topTouchableWin:" + topTouchableWin);
        }
        if (topTouchableWin == null || !topTouchableWin.isVisibleNow() || topTouchableWin.inFreeformWindowingMode() || topTouchableWin.inVivoFreeformWindowingMode()) {
            return false;
        }
        String windowTag = topTouchableWin.getWindowTag() != null ? topTouchableWin.getWindowTag().toString() : "";
        VSlog.d(TAG, "hasOtherWinOverlay windowTag:" + windowTag);
        if (this.overlayWindowExcept.contains(windowTag)) {
            VSlog.d(TAG, "hasOtherWinOverlay  except : " + topTouchableWin);
            return false;
        }
        return true;
    }

    static /* synthetic */ boolean lambda$hasOtherWinOverlay$0(String title, int x, int y, WindowState w) {
        if (!TextUtils.isEmpty(title) && !TextUtils.equals(title, w.getWindowTag())) {
            return false;
        }
        int flags = w.mAttrs.flags;
        Rect tmpRect = new Rect();
        Region tmpRegion = new Region();
        if (!w.isVisible() || (flags & 16) != 0) {
            return false;
        }
        w.getVisibleBounds(tmpRect);
        if (!tmpRect.contains(x, y) && !w.inVivoFreeformWindowingMode()) {
            return false;
        }
        if (w.inVivoFreeformWindowingMode()) {
            w.mInputWindowHandle.setTouchableRegion(tmpRegion);
        } else {
            w.getTouchableRegion(tmpRegion);
        }
        if (w.inVivoFreeformWindowingMode() && !w.isChildWindow() && "com.vivo.sdkplugin/com.vivo.sdkplugin.core.compunctions.activity.UnionActivity".contentEquals(w.getWindowTag())) {
            return true;
        }
        int touchFlags = flags & 40;
        return tmpRegion.contains(x, y) || touchFlags == 0;
    }

    public boolean isLessThanFreeformMiniWindowCritical(Task freeformTask, boolean isLandscapeFreeformMode) {
        if (freeformTask == null || freeformTask.getDisplayContent() == null) {
            return false;
        }
        int rotation = freeformTask.getDisplayContent().getRotation();
        boolean isLessThanCritical = false;
        TaskDisplayArea displayArea = freeformTask.getDisplayArea();
        Rect freeformTaskBounds = displayArea.getVivoFreeformTaskDisplayBounds(freeformTask);
        if (freeformTaskBounds == null || freeformTaskBounds.isEmpty()) {
            VSlog.e(TAG, "isLessThanFreeformMiniWindowCritical: invalid bound " + freeformTaskBounds);
            return false;
        }
        int freeformTaskWidth = Math.abs(freeformTaskBounds.right - freeformTaskBounds.left);
        int freeformTaskHeight = Math.abs(freeformTaskBounds.top - freeformTaskBounds.bottom);
        if (isLandscapeFreeformMode) {
            if (freeformTaskWidth < this.mFreeformLandScrnLandWinCriticalWidth || freeformTaskHeight < this.mFreeformLandScrnLandWinCriticalHeight) {
                isLessThanCritical = true;
            }
        } else if (rotation == 0 || rotation == 2) {
            if (freeformTaskWidth < this.mFreeformPortScrnPortWinCriticalWidth || freeformTaskHeight < this.mFreeformPortScrnPortWinCriticalHeight) {
                isLessThanCritical = true;
            }
        } else if ((rotation == 1 || rotation == 3) && (freeformTaskWidth < this.mFreeformLandScrnPortWinCriticalWidth || freeformTaskHeight < this.mFreeformLandScrnPortWinCriticalHeight)) {
            isLessThanCritical = true;
        }
        VSlog.d(TAG, "isLessThanFreeformMiniWindowCritical:freeform task is: " + freeformTask + ", task bounds is: " + freeformTaskBounds + ", isLandscapeFreeformMode: " + isLandscapeFreeformMode + ", rotation is: " + rotation + ", less than critical: " + isLessThanCritical);
        return isLessThanCritical;
    }

    public boolean isLessThanFreeformMiniWindowCritical(Rect scaleBounds, int rotation, boolean isLandscapeFreeformMode) {
        boolean isLessThanCritical = false;
        int freeformTaskWidth = Math.abs(scaleBounds.right - scaleBounds.left);
        int freeformTaskHeight = Math.abs(scaleBounds.top - scaleBounds.bottom);
        if (isLandscapeFreeformMode) {
            if (freeformTaskWidth < this.mFreeformLandScrnLandWinCriticalWidth || freeformTaskHeight < this.mFreeformLandScrnLandWinCriticalHeight) {
                isLessThanCritical = true;
            }
        } else if (rotation == 0 || rotation == 2) {
            if (freeformTaskWidth < this.mFreeformPortScrnPortWinCriticalWidth || freeformTaskHeight < this.mFreeformPortScrnPortWinCriticalHeight) {
                isLessThanCritical = true;
            }
        } else if ((rotation == 1 || rotation == 3) && (freeformTaskWidth < this.mFreeformLandScrnPortWinCriticalWidth || freeformTaskHeight < this.mFreeformLandScrnPortWinCriticalHeight)) {
            isLessThanCritical = true;
        }
        VSlog.d(TAG, "isLessThanFreeformMiniWindowCritical:freeform task bounds is: " + scaleBounds + ", rotation is: " + rotation + ", less than critical: " + isLessThanCritical);
        return isLessThanCritical;
    }

    public boolean isInDefaultMiniFreeform(Rect scaleBounds, boolean isLandscapeFreeform) throws Resources.NotFoundException {
        boolean isDefaultMiniFreeformBounds;
        int rotation = this.mWmService.getDefaultDisplayRotation();
        Resources resources = this.mWmService.mContext.getResources();
        int mStatusBarHeight = resources.getDimensionPixelSize(R.dimen.text_size_body_2_material);
        float startx = (this.mListener.helper.getDisplaySizeWidth() - scaleBounds.width()) - this.mMiniFreeformDefaultGapWidth;
        int freeformTaskWidth = Math.abs(scaleBounds.right - scaleBounds.left);
        int freeformTaskHeight = Math.abs(scaleBounds.top - scaleBounds.bottom);
        if (rotation == 0 || rotation == 2) {
            if (isLandscapeFreeform) {
                isDefaultMiniFreeformBounds = freeformTaskWidth == this.mFreeformPortScrnLandWinMinWidth && freeformTaskHeight == this.mFreeformPortScrnLandWinMinHeight;
            } else {
                isDefaultMiniFreeformBounds = freeformTaskWidth == this.mFreeformPortScrnPortWinMinWidth && freeformTaskHeight == this.mFreeformPortScrnPortWinMinHeight;
            }
        } else if (isLandscapeFreeform) {
            isDefaultMiniFreeformBounds = freeformTaskWidth == this.mFreeformLandScrnLandWinMinWidth && freeformTaskHeight == this.mFreeformLandScrnLandWinMinHeight;
        } else {
            isDefaultMiniFreeformBounds = freeformTaskWidth == this.mFreeformLandScrnPortWinMinWidth && freeformTaskHeight == this.mFreeformLandScrnPortWinMinHeight;
        }
        boolean isDefaultMiniFreeformPosition = scaleBounds.top == mStatusBarHeight && ((float) scaleBounds.left) == startx;
        return isDefaultMiniFreeformBounds && isDefaultMiniFreeformPosition;
    }

    public boolean isLargerThanFreeformMaxWindowCritical(Rect bounds, int rotation, boolean isLandscapeFreeformMode) {
        int[] limitSize = new int[4];
        getFreeFormLimitSize(limitSize, rotation, isLandscapeFreeformMode, 0);
        return bounds.width() > limitSize[2] || bounds.height() > limitSize[3];
    }

    public boolean checkIfIsVivoFreeformImeAnimPositioning(WindowState freeformWindow) {
        if (freeformWindow != null && freeformWindow.getTask() != null && freeformWindow.getTask().getVivoInjectInstance() != null) {
            return freeformWindow.getTask().getVivoInjectInstance().isVivoFreeformImeAnimPositioning();
        }
        return false;
    }

    public boolean checkIfIsImeTarget(WindowState freeformWindow) {
        return VivoFreeformUtils.checkIfIsImeTarget(freeformWindow, this.mWmService);
    }

    public boolean needIgnoreBottomInner(WindowState window) {
        boolean needIgnore = false;
        try {
            String className = window.getActivityRecord().mActivityComponent.getClassName();
            if (!this.needIgnoreBottomInnerActivities.contains(className)) {
                return false;
            }
            needIgnore = true;
            VSlog.d(TAG, "IgnoreBottomInne for : " + className);
            return true;
        } catch (Exception e) {
            VSlog.e(TAG, "needIgnoreBottomInner: " + e);
            return needIgnore;
        }
    }

    public void vibrator() {
        this.mWmService.getHandler().removeCallbacks(this.vibrator);
        this.mWmService.getHandler().post(this.vibrator);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$1() {
        if (Settings.System.getInt(this.mWmService.mContext.getContentResolver(), "haptic_feedback_enabled", 0) == 0) {
            VSlog.d(TAG, "vibrator HAPTIC_FEEDBACK_ENABLED is false");
            return;
        }
        SystemVibrator systemVibrator = (Vibrator) this.mWmService.mContext.getSystemService("vibrator");
        boolean isSupportVivoLra = SystemProperties.getBoolean(Vivo4DGameVibratorService.PROP_DEVICE_SUPPORT_GAME_EFFECT, false);
        if (isSupportVivoLra && (systemVibrator instanceof SystemVibrator)) {
            try {
                systemVibrator.vibratorPro(124);
                return;
            } catch (Exception e) {
                VSlog.e(TAG, "vibrator: vibratorPro", e);
                return;
            }
        }
        systemVibrator.vibrate(60L);
    }

    public Bitmap cropWallPaperIfNeeded(Bitmap out) throws IllegalArgumentException {
        Bitmap bitmap;
        WallpaperManager manager = WallpaperManager.getInstance(this.mWmService.mContext);
        if (manager == null) {
            return out;
        }
        if (this.mUnFoldableState && (bitmap = manager.getBitmap()) != null) {
            return bitmap;
        }
        Drawable drawable = manager.getFastDrawable();
        if (drawable == null) {
            return out;
        }
        int originW = out.getWidth();
        int originH = out.getHeight();
        int w = drawable.getIntrinsicWidth();
        int h = drawable.getIntrinsicHeight();
        if (w > 0 && h > 0 && (w != originW || h != originH)) {
            VSlog.d(TAG, "We need to adjust wallpaper size to w: " + Math.min(originW, w) + ", h: " + Math.min(originH, h));
            return Bitmap.createBitmap(out, 0, 0, Math.min(originW, w), Math.min(originH, h), (Matrix) null, false);
        }
        return out;
    }

    /* JADX WARN: Removed duplicated region for block: B:9:0x0018  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean isUserAMonkey() {
        /*
            r5 = this;
            r0 = 0
            com.android.server.wm.WindowManagerService r1 = r5.mWmService     // Catch: java.lang.Exception -> L1b
            android.app.ActivityManagerInternal r1 = r1.mAmInternal     // Catch: java.lang.Exception -> L1b
            boolean r1 = r1.isUserAMonkeyForFreeform()     // Catch: java.lang.Exception -> L1b
            if (r1 != 0) goto L18
            com.android.server.wm.WindowManagerService r1 = r5.mWmService     // Catch: java.lang.Exception -> L1b
            com.android.server.wm.ActivityTaskManagerService r1 = r1.mAtmService     // Catch: java.lang.Exception -> L1b
            boolean r1 = r1.isControllerAMonkey()     // Catch: java.lang.Exception -> L1b
            if (r1 == 0) goto L16
            goto L18
        L16:
            r1 = 0
            goto L19
        L18:
            r1 = 1
        L19:
            r0 = r1
            goto L39
        L1b:
            r1 = move-exception
            java.lang.String r2 = com.android.server.wm.VivoFreeformGesturesHelper.TAG
            java.lang.StringBuilder r3 = new java.lang.StringBuilder
            r3.<init>()
            java.lang.String r4 = "isUserAMonkey e : "
            java.lang.StringBuilder r3 = r3.append(r4)
            java.lang.String r4 = r1.getMessage()
            java.lang.StringBuilder r3 = r3.append(r4)
            java.lang.String r3 = r3.toString()
            vivo.util.VSlog.e(r2, r3)
        L39:
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoFreeformGesturesHelper.isUserAMonkey():boolean");
    }

    public Bitmap createBackgroundBitmap(SurfaceControl surfaceControl, int width, int height, float freeFormScale, Rect scaledBound) {
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        new Canvas(bitmap);
        int captionHeight = this.mDecorCaptionHeight;
        int cropTop = (int) (captionHeight * freeFormScale);
        int radius = (int) (this.mRadius * freeFormScale);
        int border = Math.round(this.mDecorResizeBorderWidth * freeFormScale);
        ScreenCapture.ScreenshotHardwareBuffer buffer = ScreenCapture.captureLayers(surfaceControl, new Rect(border, cropTop, scaledBound.width() - border, scaledBound.height() - radius), 0.5f);
        if (buffer != null) {
            Bitmap.wrapHardwareBuffer(buffer.getHardwareBuffer(), buffer.getColorSpace()).copy(Bitmap.Config.ARGB_8888, false);
        }
        return bitmap;
    }

    public Bitmap getRoundedCornerBitmap(Bitmap bitmap, float roundPx) {
        Bitmap output = Bitmap.createBitmap(bitmap.getWidth(), bitmap.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);
        Paint paint = new Paint();
        Rect rect = new Rect(0, 0, bitmap.getWidth(), bitmap.getHeight());
        RectF rectF = new RectF(rect);
        paint.setAntiAlias(true);
        canvas.setDrawFilter(new PaintFlagsDrawFilter(0, 3));
        canvas.drawARGB(0, 0, 0, 0);
        canvas.drawRoundRect(rectF, roundPx, roundPx, paint);
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        canvas.drawBitmap(bitmap, rect, rect, paint);
        return output;
    }

    public void cancelEventsForOthers(int displayId) {
        if (this.mPointerDispatcherToken == null || this.mLastDisplayId != displayId) {
            this.mLastDisplayId = displayId;
            this.mPointerDispatcherToken = ((WindowManagerInternal) LocalServices.getService(WindowManagerInternal.class)).getPointerEventDispatcherToken(displayId);
        }
        if (this.service == null) {
            this.service = (InputManagerInternal) LocalServices.getService(InputManagerInternal.class);
        }
        if (this.mPointerDispatcherToken != null && this.service != null) {
            VSlog.d(TAG, "cancel others events");
            this.service.pilferPointersFromMonitor(this.mPointerDispatcherToken);
        } else {
            VSlog.e(TAG, "default dispatcher token is null");
        }
    }

    public void checkIfNeedCancelEvents(Rect newRect, Rect currentRect, int displayId) {
        int newWidth = newRect.width();
        int newHeight = newRect.height();
        int currentWidth = currentRect.width();
        int currentHeight = currentRect.height();
        int deltaWidth = Math.abs(newWidth - currentWidth);
        int deltaHeight = Math.abs(newHeight - currentHeight);
        if (VivoFreeformUtil.DEBUG) {
            VSlog.d(TAG, "checkIfNeedCancelEvents ->  deltaWidth = " + deltaWidth + ", deltaHeight = " + deltaHeight + "  " + newRect + "   " + currentRect);
        }
        if ((deltaWidth >= 3 || deltaHeight >= 3) && this.mShouldCheckCancelEvents) {
            this.mShouldCheckCancelEvents = false;
            cancelEventsForOthers(displayId);
        }
    }

    void getFreeFormLimitSize(int[] out, int rotation, boolean landscapeFreeformMode, int specialMode) {
        boolean isPort = rotation == 0 || rotation == 2;
        boolean isLand = rotation == 1 || rotation == 3;
        if (landscapeFreeformMode) {
            if (isPort) {
                out[0] = this.mFreeformPortScrnLandWinMinWidth;
                out[1] = this.mFreeformPortScrnLandWinMinHeight;
                out[2] = this.mFreeformPortScrnLandWinMaxWidth;
                out[3] = this.mFreeformPortScrnLandWinMaxHeight;
                return;
            }
            if (isLand) {
                out[0] = this.mFreeformLandScrnLandWinMinWidth;
                out[1] = this.mFreeformLandScrnLandWinMinHeight;
                out[2] = this.mFreeformLandScrnLandWinMaxWidth;
                out[3] = this.mFreeformLandScrnLandWinMaxHeight;
                return;
            }
            return;
        }
        if (isPort) {
            out[0] = this.mFreeformPortScrnPortWinMinWidth;
            out[1] = this.mFreeformPortScrnPortWinMinHeight;
            out[2] = this.mFreeformPortScrnPortWinMaxWidth;
            out[3] = this.mFreeformPortScrnPortWinMaxHeight;
        } else if (isLand) {
            out[0] = this.mFreeformLandScrnPortWinMinWidth;
            out[1] = this.mFreeformLandScrnPortWinMinHeight;
            out[2] = this.mFreeformLandScrnPortWinMaxWidth;
            out[3] = this.mFreeformLandScrnPortWinMaxHeight;
        }
        if (specialMode == 1) {
            out[0] = this.mPhoneGPTFreeformPortScrnPortWinMinWidth;
            out[1] = this.mPhoneGPTFreeformPortScrnPortWinMinHeight;
        }
    }

    void updateFreeFormTaskBoundInfoWhenDown(Rect bound) {
        int iWidth = bound.width();
        this.mFreeformWindowWidthWhenDown = iWidth;
        this.mFreeformWindowWidthWhenUp = iWidth;
    }

    private void updateFreeFormTaskBoundInfoWhenUp(Rect bound) {
        this.mFreeformWindowWidthWhenUp = bound.width();
    }

    public void onFreeformMovingAction(Task task, MotionEvent motionEvent) {
        int x = (int) motionEvent.getX();
        int y = (int) motionEvent.getY();
        switch (motionEvent.getAction()) {
            case 0:
            case 5:
                resetCheckDetectValueWhenDown(task.getBounds(), x, y);
                break;
            case 1:
            case 3:
            case 6:
                notifyRemoveDeleteAreaWhenUp();
                if (needRemoveFreeformWhenActionUp(x, y)) {
                    VSlog.d(TAG, "notifyRemoveDeleteAreaWhenUp remove freeform");
                    updateCloseGuideCount(false);
                    break;
                }
                break;
            case 2:
                checkIfEnterDeleteDetectAreaWhenMove(x, y);
                break;
        }
    }

    @Override // com.android.server.wm.VivoBaseFreeformGestureHelper
    protected int getCurrentOrientationShowDeleteCount() {
        return isPortrait() ? this.mPortraitFreeFromCloseGuideCount : this.mLandscapeFreeFromCloseGuideCount;
    }

    @Override // com.android.server.wm.VivoBaseFreeformGestureHelper
    protected boolean needShowDeleteIconWhenInOuterArea() {
        return (this.mCurrentAreaStatus == 0 || this.hasNotifyShowGuideWhenMove || getCurrentOrientationShowDeleteCount() >= 1) ? false : true;
    }

    void onActionUpOrCancel(Rect resizeBound, MotionEvent motionEvent, boolean isLandscapeFreeformMode, int rotation, ActivityRecord freeformTopActivity, boolean limit, boolean miniLauncher) {
        updateFreeFormTaskBoundInfoWhenUp(resizeBound);
        notifyVivoFreeformMiniWindowEventChanged(motionEvent, isLandscapeFreeformMode, rotation, freeformTopActivity, limit, miniLauncher, resizeBound);
    }

    private void notifyVivoFreeformMiniWindowEventChanged(MotionEvent motionEvent, boolean isLandscapeFreeformMode, int rotation, ActivityRecord freeformTopActivity, boolean limit, boolean miniLauncher, Rect resizeBound) {
        int miniWindowCriticalWidth = getMiniWinCriticalWidth(isLandscapeFreeformMode, rotation);
        VSlog.d(TAG, "setFreeformWindowScaleRatio: down width is: " + this.mFreeformWindowWidthWhenDown + ", critical width is: " + miniWindowCriticalWidth + ", up width is: " + this.mFreeformWindowWidthWhenUp);
        if ((this.mFreeformWindowWidthWhenDown > miniWindowCriticalWidth && this.mFreeformWindowWidthWhenUp < miniWindowCriticalWidth) || (this.mFreeformWindowWidthWhenDown < miniWindowCriticalWidth && this.mFreeformWindowWidthWhenUp > miniWindowCriticalWidth)) {
            this.mFreeformWindowScaleRatio = this.mFreeformWindowWidthWhenDown / miniWindowCriticalWidth;
        }
        if (freeformTopActivity == null || miniLauncher) {
            return;
        }
        if (this.mFreeformWindowWidthWhenDown == this.mFreeformWindowWidthWhenUp || limit) {
            setFreeformResizeTimesAndGuideState(!this.mWmService.isVivoFreeformMiniWindowMode(freeformTopActivity.appToken));
            return;
        }
        VSlog.d(TAG, "notifyVivoFreeformMiniWindowEventChanged:freeform activity is: " + freeformTopActivity + ", down width is: " + this.mFreeformWindowWidthWhenDown + ", critical width is: " + miniWindowCriticalWidth + ", up width is: " + this.mFreeformWindowWidthWhenUp + ", down scale ratio is: " + this.mFreeformWindowScaleRatio);
        if (FtBuild.isOverSeas() && freeformTopActivity.isPasswordActivity() && freeformTopActivity.findMainWindow() == null) {
            Task task = this.mListener.getFreeformTask();
            ActivityRecord activityRecord = task != null ? task.getTopNonFinishingActivity() : null;
            if (activityRecord != null) {
                freeformTopActivity = activityRecord;
                VSlog.d(TAG, "notifyVivoFreeformMiniWindowEventChanged:update top activity: " + activityRecord);
            }
        }
        if (freeformTopActivity.findMainWindow() != null) {
            if (isRegularWindowToMiniWindowWhenResize(isLandscapeFreeformMode, rotation, this.mFreeformWindowWidthWhenUp, this.mFreeformWindowWidthWhenDown)) {
                setFreeformResizeTimesAndGuideState(true);
                return;
            }
            if (isMiniWindowToRegularWindowWhenResize(isLandscapeFreeformMode, rotation, this.mFreeformWindowWidthWhenUp, this.mFreeformWindowWidthWhenDown)) {
                this.mFreeformMiniGestureHelper.notifyEnterFreeformFromMiniFreeform(freeformTopActivity.getRootTask(), false);
                setFreeformResizeTimesAndGuideState(true);
                showFreeformResizeGuide(freeformTopActivity.getRootTask());
                VSlog.d(TAG, "notifyVivoFreeformMiniWindowEventChanged:enter freeform from mini freeform, show resize guide");
                this.mWmService.showFreeformResizeGuideWhenVisible(freeformTopActivity.getRootTask());
                return;
            }
            setFreeformResizeTimesAndGuideState(!this.mWmService.isVivoFreeformMiniWindowMode(freeformTopActivity.appToken));
        }
    }

    private void setFreeformResizeTimesAndGuideState(boolean updateTimes) {
        if (!updateTimes) {
            return;
        }
        try {
            boolean isDisabledDragResizeGuide = Settings.System.getInt(this.mWmService.mContext.getContentResolver(), VivoFreeformUtils.VIVO_SETTINGS_FREEFORM_DRAG_RESIZE_GUIDE_IS_DISABLED, 0) == 1;
            if (!isDisabledDragResizeGuide) {
                int dragResizeTimes = Settings.System.getInt(this.mWmService.mContext.getContentResolver(), VivoFreeformUtils.VIVO_SETTINGS_FREEFORM_DRAG_RESIZE_TIMES, 0);
                if (dragResizeTimes < 3) {
                    Settings.System.putIntForUser(this.mWmService.mContext.getContentResolver(), VivoFreeformUtils.VIVO_SETTINGS_FREEFORM_DRAG_RESIZE_TIMES, dragResizeTimes + 1, this.mWmService.mCurrentUserId);
                    if (dragResizeTimes + 1 == 3) {
                        Settings.System.putIntForUser(this.mWmService.mContext.getContentResolver(), VivoFreeformUtils.VIVO_SETTINGS_FREEFORM_DRAG_RESIZE_GUIDE_IS_DISABLED, 1, this.mWmService.mCurrentUserId);
                    }
                }
                VSlog.d(TAG, "set drag resize times and guide state.");
            }
        } catch (Exception e) {
            VSlog.e(TAG, "setFreeformResizeTimes e:" + e.getMessage());
        }
    }

    private void showFreeformResizeGuide(final Task task) {
        if (task == null) {
            VSlog.d(TAG, "[showFreeformResizeGuide] task is null, return!");
        } else {
            this.mWmService.getHandler().postDelayed(new Runnable() { // from class: com.android.server.wm.VivoFreeformGesturesHelper$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$showFreeformResizeGuide$2(task);
                }
            }, 200L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showFreeformResizeGuide$2(Task task) {
        this.mWmService.showFreeformResizeGuideWhenVisible(task);
    }

    public void limitedBounds(Rect bounds, Task task) {
        DisplayContent dc = this.mWmService.getDefaultDisplayContentLocked();
        Rect content = new Rect(this.mWmService.getDefaultDisplayContentLocked().mDisplayFrames.mUnrestricted);
        InsetsState state = dc.getInsetsStateController().getRawInsetsState();
        content.inset(state.calculateInsets(content, WindowInsets.Type.systemBars() | WindowInsets.Type.ime(), false));
        Rect freeformBounds = new Rect(bounds);
        DisplayMetrics displayMetrics = dc.getDisplayMetrics();
        int mMinVisibleWidth = WindowManagerService.dipToPixel(80, displayMetrics);
        int minFreeformVisibleWidth = this.mWmService.getMinimumVisibleWidthForVivoFreeform(task, freeformBounds, mMinVisibleWidth);
        int minLeft = minFreeformVisibleWidth - freeformBounds.width();
        int maxRight = (content.right - minFreeformVisibleWidth) + freeformBounds.width();
        if (freeformBounds.left < minLeft) {
            VSlog.d(TAG, "limitedBounds left ->  maxRight = " + maxRight + ", minLeft = " + minLeft + "  " + freeformBounds + "  " + bounds);
            bounds.offsetTo(minLeft, bounds.top);
        } else if (freeformBounds.right > maxRight) {
            VSlog.d(TAG, "limitedBounds right ->  maxRight = " + maxRight + ", minLeft = " + minLeft + "  " + freeformBounds + "  " + bounds);
            bounds.offsetTo(maxRight - freeformBounds.width(), bounds.top);
        }
    }

    static boolean isTwoFloatNumberEqual(float a, float b) {
        return Math.abs(a - b) < 1.0E-5f;
    }

    boolean isInDampingReboundSize(boolean isMiniLauncher, int width, int height, float currentX, float currentY, Rect dampSizeRect, int[] freeFormLimitSize, VivoFreeformGesturesPointerEventListener.Direction direction, int dampPxDistance) {
        if (isMiniLauncher) {
            return false;
        }
        return width > freeFormLimitSize[2] + 3 || height > freeFormLimitSize[3] + 3;
    }

    boolean isInMaximizeSize(boolean isMiniLauncher, int width, int height, float currentX, float currentY, Rect dampSizeRect, int[] freeFormLimitSize, VivoFreeformGesturesPointerEventListener.Direction direction, int dampPxDistance) {
        if (isMiniLauncher) {
            return width > freeFormLimitSize[2] || height > freeFormLimitSize[3];
        }
        if (direction == null) {
            VSlog.e(TAG, "isInMaximizeSize(): direction is null");
            return width > freeFormLimitSize[2] || height > freeFormLimitSize[3];
        }
        try {
        } catch (Exception e) {
            VSlog.e(TAG, "isInMaximizeSize(): error", e);
        }
        switch (direction) {
            case LEFT:
                return width > freeFormLimitSize[2] && currentX < ((float) (dampSizeRect.left - dampPxDistance));
            case RIGHT:
                return width > freeFormLimitSize[2] && currentX > ((float) (dampSizeRect.right + dampPxDistance));
            case BOTTOM:
                return height > freeFormLimitSize[3] && currentY > ((float) (dampSizeRect.bottom + dampPxDistance));
            case LEFTBOTTOM:
                if (currentX >= dampSizeRect.left) {
                    return height > freeFormLimitSize[3] && currentY > ((float) (dampSizeRect.bottom + dampPxDistance));
                }
                this.mDragDistanceX = dampSizeRect.left - currentX;
                this.mDragDistanceY = currentY - dampSizeRect.bottom;
                return width > freeFormLimitSize[2] && height > freeFormLimitSize[3] && currentY > ((float) dampSizeRect.bottom) && MathUtils.sqrt(MathUtils.pow(this.mDragDistanceX, 2.0f) + MathUtils.pow(this.mDragDistanceY, 2.0f)) > ((float) dampPxDistance);
            case RIGHTBOTTOM:
                if (currentX <= dampSizeRect.right) {
                    return height > freeFormLimitSize[3] && currentY > ((float) (dampSizeRect.bottom + dampPxDistance));
                }
                this.mDragDistanceX = currentX - dampSizeRect.right;
                this.mDragDistanceY = currentY - dampSizeRect.bottom;
                return width > freeFormLimitSize[2] && height > freeFormLimitSize[3] && currentY > ((float) dampSizeRect.bottom) && MathUtils.sqrt(MathUtils.pow(this.mDragDistanceX, 2.0f) + MathUtils.pow(this.mDragDistanceY, 2.0f)) > ((float) dampPxDistance);
            default:
                return false;
        }
    }

    public int getFreeformDragDampDistance(int rotation) {
        if (rotation == 0 || rotation == 2) {
            int dragDampDistance = this.mFreeformPortScrnDragDampDistance;
            return dragDampDistance;
        }
        if (rotation != 1 && rotation != 3) {
            return 0;
        }
        int dragDampDistance2 = this.mFreeformLandScrnDragDampDistance;
        return dragDampDistance2;
    }

    public int getMiniWinCriticalWidth(boolean landscapeFreeformMode, int rotation) {
        if (landscapeFreeformMode) {
            int miniWinCriticalWidth = this.mFreeformLandScrnLandWinCriticalWidth;
            return miniWinCriticalWidth;
        }
        if (rotation == 0 || rotation == 2) {
            int miniWinCriticalWidth2 = this.mFreeformPortScrnPortWinCriticalWidth;
            return miniWinCriticalWidth2;
        }
        if (rotation != 1 && rotation != 3) {
            return 0;
        }
        int miniWinCriticalWidth3 = this.mFreeformLandScrnPortWinCriticalWidth;
        return miniWinCriticalWidth3;
    }

    public boolean isRegularWindowToMiniWindowWhenResize(boolean landscapeFreeformMode, int rotation, int currentWidth, int lastWidth) {
        int miniWindowCriticalWidth = getMiniWinCriticalWidth(landscapeFreeformMode, rotation);
        return currentWidth < miniWindowCriticalWidth && lastWidth >= miniWindowCriticalWidth;
    }

    public boolean isRegularWindowToMiniWindowWhenResize(boolean landscapeFreeformMode, int rotation, Rect currentBound, Rect lastBound) {
        return isRegularWindowToMiniWindowWhenResize(landscapeFreeformMode, rotation, currentBound.width(), lastBound.width());
    }

    public boolean isMiniWindowToRegularWindowWhenResize(boolean landscapeFreeformMode, int rotation, int currentWidth, int lastWidth) {
        int miniWindowCriticalWidth = getMiniWinCriticalWidth(landscapeFreeformMode, rotation);
        return currentWidth >= miniWindowCriticalWidth && lastWidth < miniWindowCriticalWidth;
    }

    public boolean isMiniWindowToRegularWindowWhenResize(boolean landscapeFreeformMode, int rotation, Rect currentBound, Rect lastBound) {
        return isMiniWindowToRegularWindowWhenResize(landscapeFreeformMode, rotation, currentBound.width(), lastBound.width());
    }

    public boolean isMaxWindowToRegularWindowWhenResize(boolean landscapeFreeformMode, int rotation, Rect currentBound, Rect lastBound) {
        int[] limitSize = new int[4];
        getFreeFormLimitSize(limitSize, rotation, landscapeFreeformMode, 0);
        return currentBound.width() < limitSize[2] && lastBound.width() >= limitSize[2];
    }

    public int getFreeformMinTop() {
        Rect temp = new Rect();
        try {
            DisplayContent dc = this.mWmService.getDefaultDisplayContentLocked();
            Rect content = new Rect(dc.mDisplayFrames.mUnrestricted);
            InsetsState state = dc.getInsetsStateController().getRawInsetsState();
            content.inset(state.calculateInsets(content, WindowInsets.Type.systemBars(), false));
            temp.set(content);
        } catch (Exception e) {
        }
        return temp.top + 10;
    }

    public Rect calculateMiddleBoundsOfHalfScreen(boolean isInRightHalfScreen, int width, int height, Rect screenSize) {
        int centerX = screenSize.width() / 2;
        int left = (isInRightHalfScreen ? screenSize.centerX() : screenSize.left) + ((centerX - width) / 2);
        int top = screenSize.top + ((screenSize.height() - height) / 2);
        return new Rect(left, top, left + width, top + height);
    }

    public Rect calculateMiddleBoundsOfFullScreen(int width, int height, Rect screenSize) {
        int left = screenSize.left + ((int) ((((screenSize.width() * 1.0f) - width) / 2.0f) + 0.5f));
        int top = screenSize.top + ((int) ((((screenSize.height() * 1.0f) - height) / 2.0f) + 0.5f));
        return new Rect(left, top, left + width, top + height);
    }

    public Rect calculateRightTopBoundsOfFullScreen(int width, int height, Rect screenSize, Point gap) {
        int right = screenSize.right - gap.x;
        int top = screenSize.top + gap.y;
        return new Rect(right - width, top, right, top + height);
    }

    public Rect offsetStatusBarIfNeeded(Rect bound, boolean isLandscape) {
        if (isStatusBarVisible() && bound.top < this.mStatusBarHeight) {
            bound.offsetTo(bound.left, this.mStatusBarHeight);
            VSlog.d(TAG, "offsetStatusBarIfNeeded: currentTop = " + bound.top + ", startBarHeight = " + this.mStatusBarHeight);
        }
        return bound;
    }

    public boolean isNeedOffsetDefaultBounds(Task otherVisibleFreeformTask, Rect otherDefaultBounds) {
        if (VivoFreeformUtils.isFos14()) {
            return false;
        }
        if (otherVisibleFreeformTask.isVivoFreeformMiniWindowMode()) {
            Rect otherCurrentBounds = new Rect();
            otherCurrentBounds.set(VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVivoFreeformTaskDisplayBounds(otherVisibleFreeformTask));
            return isOverlapMiniFreeformDefaultBounds(otherCurrentBounds, otherDefaultBounds);
        }
        return otherVisibleFreeformTask.isMovingToDefaultMiniFreeformRect();
    }

    public boolean isOverlapMiniFreeformDefaultBounds(Rect taskBound, Rect defaultBounds) {
        Rect intersectRect = new Rect();
        return intersectRect.setIntersect(taskBound, defaultBounds) && intersectRect.height() > defaultBounds.height() / 2 && intersectRect.width() > defaultBounds.width() / 3;
    }

    public void showLimitedResizeBorder(Task task) {
        showOrDismissResizeBorder(true, false, task, true);
    }

    public void showResizeBorder(boolean showAnim, Task task) {
        showOrDismissResizeBorder(true, showAnim, task, false);
    }

    public void dismissResizeBorder(boolean showAnim, Task task) {
        showOrDismissResizeBorder(false, showAnim, task, false);
    }

    private void showOrDismissResizeBorder(boolean show, boolean showAnim, Task task, boolean limited) {
        IVivoTask instance;
        int action;
        if (task != null && (instance = task.getVivoInjectInstance()) != null) {
            Bundle freeformShellState = instance.getFreeformShellState();
            int lastAction = freeformShellState.getInt("resize_border_action", -1);
            if (show) {
                if (limited) {
                    action = 105;
                } else {
                    action = showAnim ? 101 : 102;
                }
            } else {
                action = showAnim ? 103 : 104;
            }
            if (VivoFreeformUtil.DEBUG) {
                VSlog.d(TAG, "showOrDismissResizeBorder " + show + "   " + lastAction + "  " + action + "   " + task);
            }
            if (lastAction != action) {
                Bundle bundle = new Bundle();
                bundle.putInt("resize_border_action", action);
                instance.setFreeformShellState(bundle, true);
                if (VivoFreeformUtil.DEBUG) {
                    VSlog.d(TAG, "dispatchTaskInfoChangedIfNeeded " + action + "   " + task);
                }
                task.dispatchTaskInfoChangedIfNeeded(true);
                if (action == 103 || action == 104) {
                    freeformShellState.remove("resize_border_action");
                }
            }
        }
    }

    public void dispatchWindowGuideMode(int mode, Task task) {
        IVivoTask instance;
        if (task != null && (instance = task.getVivoInjectInstance()) != null) {
            Bundle freeformShellState = instance.getFreeformShellState();
            int lastMode = freeformShellState.getInt("window_guide_action", -1);
            int tempMode = transformMode(mode);
            if (lastMode != tempMode) {
                Bundle bundle = new Bundle();
                bundle.putInt("window_guide_action", tempMode);
                instance.setFreeformShellState(bundle, true);
                if (VivoFreeformUtil.DEBUG) {
                    VSlog.d(TAG, "dispatchWindowGuideMode " + tempMode + "   " + task);
                }
                task.dispatchTaskInfoChangedIfNeeded(true);
                if (tempMode == 124 || tempMode == 125) {
                    freeformShellState.remove("window_guide_action");
                }
            }
        }
    }

    private int transformMode(int mode) {
        if (mode == 3) {
            return 121;
        }
        if (mode == 7) {
            return 123;
        }
        if (mode == 6) {
            return 122;
        }
        if (mode == 4) {
            return 124;
        }
        if (mode == 5) {
            return 125;
        }
        return -1;
    }

    private boolean isStatusBarVisible() {
        return Settings.System.getInt(this.mWmService.mContext.getContentResolver(), "vivo_fullscreen_flag", 0) == 0;
    }
}
