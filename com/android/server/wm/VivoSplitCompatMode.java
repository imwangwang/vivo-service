package com.android.server.wm;

import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.os.Message;
import android.text.TextUtils;
import android.util.Pair;
import android.util.VivoMwUtils;
import android.view.InsetsSource;
import android.view.InsetsState;
import android.view.WindowInsets;
import android.view.WindowManager;
import com.android.internal.util.function.pooled.PooledLambda;
import com.android.server.display.common.config.LcmContext;
import com.android.server.multilandswin.config.VivoMultiLandsAppConfig;
import com.android.server.wm.DisplayPolicy;
import com.vivo.services.proxcali.GameSdkInfoListener;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.function.Consumer;
import java.util.function.Predicate;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoSplitCompatMode {
    private static final boolean DEBUG = true;
    private static final String TAG = "VivoSplitCompatMode";
    public static final String TAG_SPLIT_COMPAT_APPS = "SplitCompatApps";
    VivoSplitScreenManagerService mSplitService;
    private Configuration mTmpConfig;
    private VivoMultiWindowConfig mVivoMultiWindowConfig;
    private final HashMap<String, Pair<SplitCompatInfo, SplitCompatInfo>> mCompatConfigs = new HashMap<>();
    private Rect mTmpRect = new Rect();
    private VivoSplitCompatModeUI mCompatUI = new VivoSplitCompatModeUI(this);
    private VivoSplitCompatDebugger mDebugger = new VivoSplitCompatDebugger(this);

    static class SplitCompatInfo {
        static final int SCALE_BOUNDS_LEVEL_BIG = 2;
        static final int SCALE_BOUNDS_LEVEL_BIGGEST = 3;
        static final int SCALE_BOUNDS_LEVEL_NORMAL = 0;
        static final int SCALE_BOUNDS_LEVEL_SMALL = 1;
        static final int SCALE_BOUNDS_TYPE_ACTIVITY_BOUNDS = 2;
        static final int SCALE_BOUNDS_TYPE_ORIGIN_BOUNDS = 1;
        static final int SCALE_BOUNDS_TYPE_RATIO_RANGE = 0;
        static final int SCALE_BOUNDS_TYPE_RATIO_RANGE_ALWAYS = 5;
        static final int SPLIT_SCREEN_COMPAT_BOUNDS_SCALE = 1;
        int mBoundsLevel;
        int mCompatMode;
        final float mMaxRatio;
        final float mMinRatio;
        int mScaleBoundsType;
        boolean mSkipNaviBar;
        boolean mSkipStatusBar;
        boolean mSupportLongScreen;

        public SplitCompatInfo(int compatMode, int scaleBoundsType, float maxRatio, float minRatio, int boundsLevel, boolean supportLs, boolean skipStatusBar, boolean skipNaviBar) {
            this.mSkipStatusBar = false;
            this.mSkipNaviBar = false;
            this.mCompatMode = compatMode;
            this.mScaleBoundsType = scaleBoundsType;
            this.mMaxRatio = Math.max(maxRatio, minRatio);
            this.mMinRatio = Math.min(maxRatio, minRatio);
            this.mBoundsLevel = boundsLevel;
            this.mSupportLongScreen = supportLs;
            this.mSkipStatusBar = skipStatusBar;
            this.mSkipNaviBar = skipNaviBar;
        }

        public String toString() {
            return "SplitCompatConfig[Mode=" + this.mCompatMode + ", ScaleType=" + this.mScaleBoundsType + ", RatioRange[" + this.mMinRatio + "-" + this.mMaxRatio + "], BoundsLevel=" + this.mBoundsLevel + ", SupportLs=" + this.mSupportLongScreen + ", mSkipStatusBar=" + this.mSkipStatusBar + ", mSkipNaviBar=" + this.mSkipNaviBar + ']';
        }
    }

    VivoSplitCompatMode(VivoSplitScreenManagerService splitService, VivoMultiWindowConfig config) {
        this.mSplitService = splitService;
        this.mVivoMultiWindowConfig = config;
    }

    Context getContext() {
        return this.mSplitService.mAtmService.getUiContext();
    }

    void onSystemReady() {
        this.mCompatUI.onSystemReady();
        this.mDebugger.onSystemReady();
    }

    void updateCompatConfig(ArrayList<String> list) {
        SplitCompatInfo specInfo;
        SplitCompatInfo specInfo2;
        Pair<String, Pair<SplitCompatInfo, SplitCompatInfo>> infoPair;
        if (list == null) {
            return;
        }
        Iterator<String> it = list.iterator();
        while (it.hasNext()) {
            String config = it.next();
            if (!TextUtils.isEmpty(config) && (infoPair = parserStr2AppConfig(config)) != null) {
                synchronized (this.mCompatConfigs) {
                    this.mCompatConfigs.put((String) infoPair.first, (Pair) infoPair.second);
                }
                VSlog.d(TAG, "updateCompatConfig add config " + ((String) infoPair.first) + ", " + infoPair.second);
            }
        }
        String[] specApps = {"com.miHoYo.Yuanshen", GameSdkInfoListener.GAME_PUBG_PKG};
        for (String specApp : specApps) {
            Pair<SplitCompatInfo, SplitCompatInfo> ip = this.mCompatConfigs.get(specApp);
            if (ip != null && (specInfo2 = (SplitCompatInfo) ip.first) != null) {
                specInfo2.mScaleBoundsType = 5;
                specInfo2.mBoundsLevel = 1;
            }
        }
        Pair<SplitCompatInfo, SplitCompatInfo> ip2 = this.mCompatConfigs.get("com.bf.sgs.hdexp.*");
        if (ip2 != null && (specInfo = (SplitCompatInfo) ip2.first) != null) {
            specInfo.mScaleBoundsType = 1;
        }
    }

    private Pair<String, Pair<SplitCompatInfo, SplitCompatInfo>> parserStr2AppConfig(String config) {
        String[] splits;
        SplitCompatInfo[] ciPair = new SplitCompatInfo[2];
        try {
            String[] screenConfigs = config.split("#");
            if (screenConfigs != null && screenConfigs.length >= 1 && (splits = screenConfigs[0].split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)) != null && splits.length >= 2) {
                String packageName = splits[0];
                buildSplitCompatInfo(screenConfigs[0], ciPair);
                if (screenConfigs.length == 2) {
                    buildSplitCompatInfo(packageName + VivoWmsFoldUiUtil.COMMA_SEPARATOR + screenConfigs[1], ciPair);
                }
                return new Pair<>(packageName, new Pair(ciPair[0], ciPair[1]));
            }
            return null;
        } catch (Exception e) {
            VSlog.w(TAG, "parserStr2AppConfig error");
            return null;
        }
    }

    private void buildSplitCompatInfo(String screenConfigs, SplitCompatInfo[] ciPair) throws NumberFormatException {
        int type;
        float minRatio;
        float maxRatio;
        int boundsLevel;
        boolean supportLs;
        boolean skipStatusBar;
        boolean skipNavisBar;
        String[] splits = screenConfigs.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        if (splits == null || splits.length < 2) {
            return;
        }
        if (Integer.parseInt(splits[1]) == 9) {
            if (splits.length < 4) {
                return;
            }
            int type2 = Integer.parseInt(splits[2]);
            float minRatio2 = Float.parseFloat(splits[3]);
            float maxRatio2 = Float.parseFloat(splits[4]);
            int boundsLevel2 = 0;
            if (splits.length > 5) {
                boundsLevel2 = Integer.valueOf(splits[5]).intValue();
            }
            boolean supportLs2 = splits.length > 6 && "1".equals(splits[6]);
            boolean skipStatusBar2 = splits.length > 7 && "1".equals(splits[7]);
            boolean skipNavisBar2 = splits.length > 8 && "1".equals(splits[8]);
            ciPair[1] = new SplitCompatInfo(1, type2, maxRatio2, minRatio2, boundsLevel2, supportLs2, skipStatusBar2, skipNavisBar2);
            return;
        }
        if (Integer.parseInt(splits[1]) == 8) {
            if (splits.length < 4) {
                return;
            }
            type = Integer.parseInt(splits[2]);
            minRatio = Float.parseFloat(splits[3]);
            maxRatio = Float.parseFloat(splits[4]);
            boundsLevel = 0;
            if (splits.length > 5) {
                boundsLevel = Integer.valueOf(splits[5]).intValue();
            }
            supportLs = splits.length > 6 && "1".equals(splits[6]);
            skipStatusBar = splits.length > 7 && "1".equals(splits[7]);
            skipNavisBar = splits.length > 8 && "1".equals(splits[8]);
        } else {
            if (splits.length < 3) {
                return;
            }
            type = Integer.parseInt(splits[1]);
            minRatio = Float.parseFloat(splits[2]);
            maxRatio = Float.parseFloat(splits[3]);
            boundsLevel = 0;
            if (splits.length > 4) {
                boundsLevel = Integer.valueOf(splits[4]).intValue();
            }
            supportLs = splits.length > 5 && "1".equals(splits[5]);
            skipStatusBar = splits.length > 6 && "1".equals(splits[6]);
            skipNavisBar = splits.length > 7 && "1".equals(splits[7]);
        }
        ciPair[0] = new SplitCompatInfo(1, type, maxRatio, minRatio, boundsLevel, supportLs, skipStatusBar, skipNavisBar);
    }

    boolean isSplitCompatApp(ActivityRecord ar) {
        SplitCompatInfo info = getSplitCompatInfo(ar);
        return info != null;
    }

    boolean isSplitCompatApp(String packageName) {
        SplitCompatInfo info = getSplitCompatInfo(packageName);
        return info != null;
    }

    SplitCompatInfo getSplitCompatInfo(String packageName) {
        synchronized (this.mCompatConfigs) {
            String packageName2 = this.mVivoMultiWindowConfig.getInListNameConsiderChannel(this.mCompatConfigs.keySet(), packageName);
            if (packageName2 == null) {
                return null;
            }
            Pair<SplitCompatInfo, SplitCompatInfo> infoPair = this.mCompatConfigs.get(packageName2);
            if (infoPair == null) {
                return null;
            }
            return (SplitCompatInfo) infoPair.first;
        }
    }

    SplitCompatInfo getSplitCompatInfo(ActivityRecord ar) {
        SplitCompatInfo info = null;
        if (ar == null) {
            VSlog.w(TAG, "getSplitCompatInfo ar is null");
            return null;
        }
        synchronized (this.mCompatConfigs) {
            String packageName = this.mVivoMultiWindowConfig.getInListNameConsiderChannel(this.mCompatConfigs.keySet(), ar.packageName);
            if (packageName != null) {
                info = getSplitCompatInfo(ar, this.mCompatConfigs.get(packageName));
            }
            if (info == null) {
                info = getSplitCompatInfo(ar, this.mCompatConfigs.get(ar.intent.getComponent().flattenToShortString()));
            }
        }
        return info;
    }

    private SplitCompatInfo getSplitCompatInfo(ActivityRecord ar, Pair<SplitCompatInfo, SplitCompatInfo> infoPair) {
        if (infoPair == null) {
            return null;
        }
        if (!VivoMwUtils.IS_FOLD_SCREEN_DEVICE || ar.getDisplayContent().isDefaultDisplaySecondScreen()) {
            if (infoPair == null) {
                return null;
            }
            if (infoPair.second != null) {
                return (SplitCompatInfo) infoPair.second;
            }
            if (infoPair.first == null || !((SplitCompatInfo) infoPair.first).mSupportLongScreen) {
                return null;
            }
            return (SplitCompatInfo) infoPair.first;
        }
        if (infoPair != null) {
            return (SplitCompatInfo) infoPair.first;
        }
        return null;
    }

    public float getActivitySplitCompatScale(ActivityRecord ar, Rect scaleBounds) {
        if (ar != null && ar.inSplitScreenWindowingMode()) {
            scaleBounds.setEmpty();
            float scale = calcSplitScreenCompatScaleBounds(ar, scaleBounds);
            if (!scaleBounds.isEmpty()) {
                return scale;
            }
            return 1.0f;
        }
        return 1.0f;
    }

    private float calcSplitScreenCompatScaleBounds(ActivityRecord ar, Rect outBounds) {
        SplitCompatInfo info = getSplitCompatInfo(ar);
        if (info == null) {
            return 1.0f;
        }
        this.mTmpRect.setEmpty();
        float splitCompatScale = 1.0f;
        if (info.mScaleBoundsType == 1) {
            calcScaleBoundsForTypeOrigin(info, ar, this.mTmpRect);
        } else if (info.mScaleBoundsType == 0) {
            calcScaleBoundsForTypeRange(info, ar, this.mTmpRect);
        } else if (info.mScaleBoundsType == 5) {
            calcScaleBoundsForTypeRange(info, ar, this.mTmpRect);
            if (this.mTmpRect.isEmpty()) {
                this.mTmpRect.set(getSplitParentBoundsForActivityRecord(ar));
                this.mTmpRect.scale(0.95f);
            }
        } else if (info.mScaleBoundsType == 2 && info.mMinRatio == info.mMaxRatio) {
            ar.getTask().getBounds(outBounds);
            outBounds.scale(info.mMinRatio);
            splitCompatScale = transformSurfaceInPosition(info, ar, outBounds, info.mMinRatio);
        }
        if (!this.mTmpRect.isEmpty()) {
            splitCompatScale = transformSurfaceInPosition(ar, this.mTmpRect);
            outBounds.set(this.mTmpRect);
        }
        this.mTmpRect.setEmpty();
        VSlog.d(TAG, "calcSplitScreenCompatScaleBounds ar is " + ar + ", screenOrientation=" + ar.info.screenOrientation + ", overriderOrientation=" + ar.getOverrideOrientation() + ", getOrientation=" + ar.getOrientation() + ", info.mScaleBoundsMode=" + info.mScaleBoundsType + ", splitCompatScale=" + splitCompatScale + ", compatBounds:" + outBounds + ", taskBounds=" + ar.getTask().getBounds() + ", rootBounds=" + ar.getRootTask().getBounds() + ", unfold=" + isUnfoldScreen(ar) + ", beforeEnterSplitConfig=" + ar.getBeforeEnterSplitConfiguration());
        return splitCompatScale;
    }

    private float transformSurfaceInPosition(SplitCompatInfo info, ActivityRecord ar, Rect scaleBounds, float scaleRatio) {
        if (scaleBounds.width() != 0 && scaleBounds.height() != 0) {
            Rect stableRect = new Rect();
            ar.getDisplayContent().getStableRect(stableRect);
            Rect taskBounds = getSplitParentBoundsForActivityRecord(ar);
            ar.getRootTask().getBounds();
            int statusBarOffset = 0;
            if ((!VivoMwUtils.IS_FOLD_SCREEN_DEVICE || ar.getDisplayContent().isDefaultDisplaySecondScreen()) && ar.getDisplayContent().getRotation() == 0 && taskBounds.top == 0 && info.mSkipStatusBar) {
                statusBarOffset = stableRect.top;
            }
            int navigationBarOffsetX = 0;
            int navigationBarOffsetY = 0;
            WindowState nvBar = null;
            if (ar.getDisplayContent().getDisplayPolicy().getBottomGestureBar() == null) {
                nvBar = ar.getDisplayContent().getDisplayPolicy().mNavigationBar;
            }
            if (nvBar != null && info.mSkipNaviBar) {
                WindowManager.LayoutParams lp = nvBar.mAttrs.forRotation(ar.getDisplayContent().getRotation());
                if (ar.getDisplayContent().getRotation() == 0) {
                    if (taskBounds.top != 0 && 0 == 0) {
                        navigationBarOffsetY = lp.height;
                    }
                } else if (taskBounds.left != 0 && 0 == 0) {
                    navigationBarOffsetX = lp.width;
                }
            }
            int width = taskBounds.width() - navigationBarOffsetX;
            int height = (taskBounds.height() - statusBarOffset) - navigationBarOffsetY;
            int scaleWidth = (int) (width * scaleRatio);
            int scaleHeight = (int) (height * scaleRatio);
            scaleBounds.set(scaleBounds.left, scaleBounds.top, scaleBounds.left + scaleWidth, scaleBounds.top + scaleHeight);
            float splitScaleCompatRatio = Math.min(width / scaleBounds.width(), height / scaleBounds.height());
            if (splitScaleCompatRatio <= 0.0f) {
                splitScaleCompatRatio = 1.0f;
            }
            int x = ((int) (((width - (scaleBounds.width() * splitScaleCompatRatio)) / 2.0f) + 0.5f)) + taskBounds.left;
            int y = ((int) (((height - (scaleBounds.height() * splitScaleCompatRatio)) / 2.0f) + 0.5f)) + statusBarOffset + taskBounds.top;
            scaleBounds.offsetTo(x, y);
            return splitScaleCompatRatio;
        }
        return 1.0f;
    }

    private void calcScaleBoundsForTypeOrigin(SplitCompatInfo info, ActivityRecord ar, Rect bounds) {
        Rect parentBounds = getSplitParentBoundsForActivityRecord(ar);
        if (parentBounds == null) {
            return;
        }
        if (isActivityBeforeEnterSplitBoundsEmpty(ar)) {
            if (isUnfoldScreen(ar)) {
                calcScaleBoundsForTypeRangeWithoutTransform(info, ar, bounds);
                return;
            }
            float minRatio = info.mMinRatio;
            float maxRatio = info.mMaxRatio;
            int overriderOrientation = ar.getOverrideOrientation();
            if (minRatio < 1.0f && maxRatio < 1.0f && isLandscapeOrientation(overriderOrientation)) {
                maxRatio = 5.0f;
            } else if (minRatio > 1.0f && maxRatio > 1.0f && isPortraitOrientation(overriderOrientation)) {
                maxRatio = 0.9f;
            }
            ar.getDisplayArea().getBounds(bounds);
            if (maxRatio > 1.0f) {
                bounds.set(0, 0, Math.max(bounds.width(), bounds.height()), Math.min(bounds.width(), bounds.height()));
                return;
            } else {
                bounds.set(0, 0, Math.min(bounds.width(), bounds.height()), Math.max(bounds.width(), bounds.height()));
                return;
            }
        }
        bounds.set(ar.getBeforeEnterSplitConfiguration().windowConfiguration.getBounds());
    }

    private boolean isActivityBeforeEnterSplitBoundsEmpty(ActivityRecord ar) {
        this.mTmpConfig = ar.getBeforeEnterSplitConfiguration();
        if (this.mTmpConfig == null) {
            Task task = ar.getTask();
            if (task != null) {
                task.forAllActivities(new Predicate() { // from class: com.android.server.wm.VivoSplitCompatMode$$ExternalSyntheticLambda2
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return this.f$0.lambda$isActivityBeforeEnterSplitBoundsEmpty$0((ActivityRecord) obj);
                    }
                });
            }
            if (this.mTmpConfig != null) {
                ar.setBeforeEnterSplitConfiguration(this.mTmpConfig);
            }
        }
        Rect beforeEnterSplitBounds = this.mTmpConfig == null ? null : this.mTmpConfig.windowConfiguration.getBounds();
        return beforeEnterSplitBounds == null || beforeEnterSplitBounds.isEmpty() || ar.getBeforeEnterSplitConfiguration() == null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$isActivityBeforeEnterSplitBoundsEmpty$0(ActivityRecord activity) {
        this.mTmpConfig = activity.getBeforeEnterSplitConfiguration();
        return this.mTmpConfig != null;
    }

    private void calcScaleBoundsForTypeRange(SplitCompatInfo info, ActivityRecord ar, Rect bounds) {
        if (info.mSupportLongScreen || isUnfoldScreen(ar)) {
            calcScaleBoundsForTypeRangeWithoutTransform(info, ar, bounds);
        }
    }

    boolean isLandscapeOrientation(int orientation) {
        return orientation == 0 || orientation == 6 || orientation == 11 || orientation == 8;
    }

    boolean isPortraitOrientation(int orientation) {
        return orientation == 1 || orientation == 7 || orientation == 12 || orientation == 9;
    }

    private void calcScaleBoundsForTypeRangeWithoutTransform(SplitCompatInfo info, ActivityRecord ar, Rect bounds) {
        float tempRatio;
        int baseSize;
        Rect parentBounds = getSplitParentBoundsForActivityRecord(ar);
        if (parentBounds == null) {
            return;
        }
        float minRatio = info.mMinRatio;
        float maxRatio = info.mMaxRatio;
        int overriderOrientation = ar.getOverrideOrientation();
        if (minRatio >= 1.0f || maxRatio >= 1.0f || !isLandscapeOrientation(overriderOrientation)) {
            if (minRatio > 1.0f && maxRatio > 1.0f && isPortraitOrientation(overriderOrientation)) {
                maxRatio = 0.9f;
                minRatio = 0.1f;
            } else if (minRatio <= 1.0f && maxRatio >= 1.0f) {
                return;
            }
        } else {
            maxRatio = 5.0f;
            minRatio = 1.2f;
        }
        float parentBoundsRatio = parentBounds.width() / parentBounds.height();
        if (parentBoundsRatio < minRatio || parentBoundsRatio > maxRatio) {
            Rect rootBounds = ar.getRootTask().getBounds();
            Rect halfBounds = new Rect(rootBounds);
            if (parentBounds.width() == rootBounds.width() && parentBounds.height() != rootBounds.height()) {
                halfBounds.bottom = rootBounds.top + (rootBounds.height() / 2);
            } else if (parentBounds.width() != rootBounds.width() && parentBounds.height() == rootBounds.height()) {
                halfBounds.right = rootBounds.left + (rootBounds.width() / 2);
            }
            float baseRatio = getClosedRatio(halfBounds.width() / halfBounds.height(), maxRatio, minRatio);
            if (baseRatio == 0.0f) {
                baseRatio = 1.0f;
            }
            float widthStepRatio = (parentBounds.width() - halfBounds.width()) / halfBounds.width();
            float heightStepRatio = (parentBounds.height() - halfBounds.height()) / halfBounds.height();
            if (minRatio > 1.0f && heightStepRatio == 0.0f) {
                tempRatio = (widthStepRatio + 1.0f) * baseRatio;
            } else if (minRatio < 1.0f && widthStepRatio == 0.0f) {
                tempRatio = baseRatio / (heightStepRatio + 1.0f);
            } else {
                float tempRatio2 = widthStepRatio + 1.0f;
                tempRatio = (tempRatio2 * baseRatio) / (heightStepRatio + 1.0f);
            }
            float ratio = getClosedRatio(tempRatio, maxRatio, minRatio);
            if (isUnfoldScreen(ar)) {
                baseSize = Math.min(halfBounds.width(), halfBounds.height());
            } else {
                int baseSize2 = rootBounds.width();
                baseSize = Math.min(baseSize2, rootBounds.height());
            }
            if (ratio < 1.0f) {
                bounds.set(0, 0, baseSize, (int) (baseSize / ratio));
            } else {
                bounds.set(0, 0, (int) (baseSize * ratio), baseSize);
            }
            int boundsLevel = info.mBoundsLevel;
            float scale = 1.0f;
            if (boundsLevel == 1) {
                scale = 0.85f;
            } else if (boundsLevel == 2) {
                scale = 1.5f;
            } else if (boundsLevel == 3) {
                scale = 2.0f;
            }
            bounds.scale(scale);
        }
    }

    private boolean isUnfoldScreen(WindowContainer wc) {
        return VivoMwUtils.IS_FOLD_SCREEN_DEVICE && !wc.getDisplayContent().isDefaultDisplaySecondScreen();
    }

    private float transformSurfaceInPosition(ActivityRecord ar, Rect scaleBounds) {
        if (scaleBounds.width() == 0 || scaleBounds.height() == 0) {
            return 1.0f;
        }
        Rect taskBounds = getSplitParentBoundsForActivityRecord(ar);
        DisplayContent dc = ar.getDisplayContent();
        boolean isUnfoldScreen = isUnfoldScreen(ar);
        int rotation = ar.getTask().getConfiguration().windowConfiguration.getRotation();
        if (rotation == -1) {
            rotation = dc.getRotation();
        }
        boolean rotated = true;
        if (rotation != 1 && rotation != 3) {
            rotated = false;
        }
        int dw = rotated ? dc.mBaseDisplayHeight : dc.mBaseDisplayWidth;
        int dh = rotated ? dc.mBaseDisplayWidth : dc.mBaseDisplayHeight;
        DisplayPolicy.DecorInsets.Info decorInsets = dc.getDisplayPolicy().getDecorInsetsInfo(rotation, dw, dh);
        Rect stableBounds = new Rect(decorInsets.mOverrideConfigFrame);
        if (isUnfoldScreen || rotated) {
            stableBounds.left = Math.min(0, taskBounds.left);
            stableBounds.top = Math.min(0, taskBounds.top);
            if (!VivoMultiWindowFeature.IS_TABLET && !isUnfoldScreen) {
                stableBounds.bottom = taskBounds.bottom;
            }
        } else {
            stableBounds.left = Math.min(stableBounds.left, taskBounds.left);
            stableBounds.top = Math.min(stableBounds.top, taskBounds.top);
        }
        stableBounds.intersect(taskBounds);
        float splitScaleCompatRatio = Math.min(stableBounds.width() / scaleBounds.width(), stableBounds.height() / scaleBounds.height());
        if (splitScaleCompatRatio <= 0.0f) {
            splitScaleCompatRatio = 1.0f;
        }
        Rect appearedFrame = new Rect(scaleBounds);
        appearedFrame.scale(splitScaleCompatRatio);
        if (!isUnfoldScreen && rotated && (stableBounds.width() - appearedFrame.width()) / 2.0f >= taskBounds.width() - stableBounds.width()) {
            stableBounds.left = taskBounds.left;
            stableBounds.right = taskBounds.right;
        }
        int x = ((int) (((stableBounds.width() - appearedFrame.width()) / 2.0f) + 0.5f)) + stableBounds.left;
        int y = ((int) (((stableBounds.height() - appearedFrame.height()) / 2.0f) + 0.5f)) + stableBounds.top;
        scaleBounds.offsetTo(x, y);
        return splitScaleCompatRatio;
    }

    private Rect getSplitParentBoundsForActivityRecord(ActivityRecord ar) {
        if (ar.isDescendantOf(this.mSplitService.getMainStageTask())) {
            return this.mSplitService.getMainStageTask().getBounds();
        }
        if (ar.isDescendantOf(this.mSplitService.getSideStageTask())) {
            return this.mSplitService.getSideStageTask().getBounds();
        }
        return ar.getTask().getBounds();
    }

    private float getClosedRatio(float ratio, float max, float min) {
        if (ratio > max) {
            return max;
        }
        if (ratio < min) {
            return min;
        }
        return ratio;
    }

    public int getEnterSplitOrientation(String packageName, Rect activityBounds) {
        SplitCompatInfo info = getSplitCompatInfo(packageName);
        if (info == null || info.mCompatMode != 1 || (info.mMinRatio < 1.0f && info.mMaxRatio < 1.0f)) {
            return 2;
        }
        if (info.mMinRatio <= 1.0f || info.mMaxRatio <= 1.0f) {
            return (info.mMinRatio >= 1.0f || info.mMaxRatio <= 1.0f || activityBounds.width() <= activityBounds.height()) ? 2 : 1;
        }
        return 1;
    }

    public int overrideSplitCompatScaleConfig(Rect scaleBounds, Configuration outConfig, Configuration newParentConfig, ActivityRecord ar) {
        SplitCompatInfo info;
        if (scaleBounds.isEmpty() || (info = getSplitCompatInfo(ar)) == null) {
            return -1;
        }
        if (info.mScaleBoundsType == 1 && ar.getBeforeEnterSplitConfiguration() != null) {
            Configuration beforeEnterSplitConfig = ar.getBeforeEnterSplitConfiguration();
            Rect bounds = new Rect(beforeEnterSplitConfig.windowConfiguration.getBounds());
            int offsetLeft = scaleBounds.left - bounds.left;
            int offsetTop = scaleBounds.top - bounds.top;
            bounds.offset(offsetLeft, offsetTop);
            outConfig.windowConfiguration.setBounds(bounds);
            Rect appBounds = new Rect(beforeEnterSplitConfig.windowConfiguration.getAppBounds());
            appBounds.offset(offsetLeft, offsetTop);
            outConfig.windowConfiguration.setAppBounds(appBounds);
            Rect maxBounds = new Rect(beforeEnterSplitConfig.windowConfiguration.getMaxBounds());
            appBounds.offset(offsetLeft, offsetTop);
            outConfig.windowConfiguration.setMaxBounds(maxBounds);
            outConfig.screenWidthDp = beforeEnterSplitConfig.screenWidthDp;
            outConfig.screenHeightDp = beforeEnterSplitConfig.screenHeightDp;
            outConfig.smallestScreenWidthDp = beforeEnterSplitConfig.smallestScreenWidthDp;
            outConfig.orientation = beforeEnterSplitConfig.orientation;
            outConfig.screenLayout = beforeEnterSplitConfig.screenLayout;
            outConfig.densityDpi = beforeEnterSplitConfig.densityDpi;
        } else {
            outConfig.windowConfiguration.setBounds(scaleBounds);
            outConfig.windowConfiguration.setAppBounds(scaleBounds);
            outConfig.windowConfiguration.setMaxBounds(scaleBounds);
            ar.getRootTask().computeConfigResourceOverrides(outConfig, newParentConfig);
            outConfig.smallestScreenWidthDp = Math.min(outConfig.screenWidthDp, outConfig.screenHeightDp);
        }
        VSlog.d(TAG, "overrideSplitCompatScaleConfig for " + ar);
        return 1;
    }

    void updateSplitCompatInsets(WindowState win, InsetsState state) {
        int dockSide;
        if (win.mActivityRecord == null) {
            return;
        }
        SplitCompatInfo info = getSplitCompatInfo(win.mActivityRecord);
        if ((info != null && info.mSkipNaviBar) || (dockSide = this.mSplitService.getDockSide(win.mActivityRecord.getTask())) == -1 || dockSide == 2) {
            return;
        }
        int rotation = win.getDisplayContent().getRotation();
        if (dockSide == 4 || VivoMwUtils.IS_TABLET || win.mActivityRecord.getDisplayContent().getDisplayPolicy().getBottomGestureBar() != null || (VivoMwUtils.IS_FOLD_SCREEN_DEVICE && !win.getDisplayContent().isDefaultDisplaySecondScreen())) {
            for (int i = state.getSources().size() - 1; i >= 0; i--) {
                InsetsSource source = (InsetsSource) state.getSources().valueAt(i);
                if ((source.getType() & WindowInsets.Type.navigationBars()) != 0 && !source.getFrame().isEmpty()) {
                    Rect frame = source.getFrame();
                    Rect winBounds = win.getBounds();
                    frame.set(winBounds.left, winBounds.bottom - frame.height(), winBounds.right, winBounds.bottom);
                    source.setFrame(frame);
                }
            }
            return;
        }
        if (dockSide == 3 && rotation == 1) {
            for (int i2 = state.getSources().size() - 1; i2 >= 0; i2--) {
                InsetsSource source2 = (InsetsSource) state.getSources().valueAt(i2);
                if ((source2.getType() & WindowInsets.Type.navigationBars()) != 0 && !source2.getFrame().isEmpty()) {
                    Rect frame2 = source2.getFrame();
                    Rect winBounds2 = win.getBounds();
                    frame2.set(winBounds2.right - frame2.width(), winBounds2.top, winBounds2.right, winBounds2.bottom);
                    source2.setFrame(frame2);
                }
            }
            return;
        }
        if (dockSide == 1 && rotation == 3) {
            for (int i3 = state.getSources().size() - 1; i3 >= 0; i3--) {
                InsetsSource source3 = (InsetsSource) state.getSources().valueAt(i3);
                if ((source3.getType() & WindowInsets.Type.navigationBars()) != 0 && !source3.getFrame().isEmpty()) {
                    Rect frame3 = source3.getFrame();
                    Rect winBounds3 = win.getBounds();
                    frame3.set(winBounds3.left, winBounds3.top, winBounds3.left + frame3.width(), winBounds3.bottom);
                    source3.setFrame(frame3);
                }
            }
        }
    }

    public void onActivitySplitCompatModeChanged(ActivityRecord ar) {
        boolean showBackground;
        Task task = ar.getTask();
        if (task == null) {
            return;
        }
        if (ar.inSplitScreenWindowingMode()) {
            Task stageTask = ar.isDescendantOf(this.mSplitService.getMainStageTask()) ? this.mSplitService.getMainStageTask() : this.mSplitService.getSideStageTask();
            final ActivityRecord topRunning = stageTask.topRunningActivity();
            showBackground = task.forAllActivities(new Predicate() { // from class: com.android.server.wm.VivoSplitCompatMode$$ExternalSyntheticLambda0
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoSplitCompatMode.lambda$onActivitySplitCompatModeChanged$1(topRunning, (ActivityRecord) obj);
                }
            });
        } else {
            showBackground = false;
        }
        int navbarColor = 0;
        SplitCompatInfo info = getSplitCompatInfo(ar);
        int dockSide = this.mSplitService.getDockSide(task);
        if (info != null && info.mScaleBoundsType == 2 && info.mSkipNaviBar && (dockSide == 4 || dockSide == 3)) {
            navbarColor = ar.getConfiguration().isNightModeActive() ? VivoMultiLandsAppConfig.DEFAULT_SPLIT_BAR_COLOR : -1;
        }
        this.mCompatUI.updateTaskSplitCompatBackground(task, showBackground, ar.getSyncTransaction(), navbarColor);
        if (this.mDebugger != null && this.mDebugger.isEnableDebug()) {
            this.mDebugger.updateDebugInfo(true);
        }
    }

    static /* synthetic */ boolean lambda$onActivitySplitCompatModeChanged$1(ActivityRecord topRunning, ActivityRecord activityRecord) {
        return activityRecord.inSplitScreenCompatMode() && (activityRecord.isVisible() || topRunning == activityRecord);
    }

    public void removeAllSplitCompatBackground() {
        if (this.mSplitService.getMainStageTask() != null) {
            this.mCompatUI.updateTaskSplitCompatBackground(this.mSplitService.getMainStageTask(), false, this.mSplitService.getMainStageTask().getSyncTransaction(), 0);
        }
        if (this.mSplitService.getSideStageTask() != null) {
            this.mCompatUI.updateTaskSplitCompatBackground(this.mSplitService.getSideStageTask(), false, this.mSplitService.getSideStageTask().getSyncTransaction(), 0);
        }
    }

    public int getCurrentUserId() {
        return this.mSplitService.mAtmService.mAmInternal.getCurrentUserId();
    }

    public void onTaskRemoved(Task task) {
        this.mCompatUI.resetTaskBackgroundIfNeed(task, task.getPendingTransaction());
    }

    void onTaskConfigurationChanged(Task task, int prevWinMode, int windowingMode, Rect prevBounds, Rect bounds) {
        ActivityRecord topActivity;
        if ((prevWinMode == 2 || prevWinMode == 6 || windowingMode == 2 || windowingMode == 106 || windowingMode == 6 || this.mSplitService.isInMultiWindowDefaultDisplay() || this.mSplitService.isVivoMultiWindowExitedJustWithDisplay()) && !prevBounds.equals(bounds) && (topActivity = task.getTopMostActivity()) != null) {
            String packageName = topActivity.packageName;
            Message msg = PooledLambda.obtainMessage(new Consumer() { // from class: com.android.server.wm.VivoSplitCompatMode$$ExternalSyntheticLambda1
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    this.f$0.lambda$onTaskConfigurationChanged$2((String) obj);
                }
            }, packageName);
            this.mSplitService.mAtmService.mH.sendMessage(msg);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: broadcastGlobalConfigurationChangedToApp, reason: merged with bridge method [inline-methods] */
    public void lambda$onTaskConfigurationChanged$2(String packageName) {
        VSlog.d(TAG, "broadcastGlobalConfigurationChangedToApp " + packageName);
        Intent intent = new Intent("android.intent.action.CONFIGURATION_CHANGED");
        intent.setPackage(packageName);
        intent.addFlags(1881145344);
        this.mSplitService.mAtmService.mContext.sendBroadcast(intent);
    }

    private String getPackageWithSuffix(String packageName) {
        return packageName.substring(0, packageName.lastIndexOf(LcmContext.LCM_JSON_DELIMITER_OBJ)) + VivoMultiWindowConfig.CHANNEL_SUFFIX;
    }

    void getRootTaskBounds(Rect bounds) {
        WindowManagerGlobalLock globalLock = this.mSplitService.mAtmService.getGlobalLock();
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (globalLock) {
            try {
                Task rootTask = this.mSplitService.getRootStageTask();
                if (rootTask != null) {
                    rootTask.getBounds(bounds);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    boolean adjustInsetsStateForSplitCompat(InsetsState state, WindowState win) {
        boolean needSkip = false;
        if (win.getActivityRecord() == null || !win.getActivityRecord().inSplitScreenWindowingMode() || !win.getActivityRecord().inSplitScreenCompatMode()) {
            return false;
        }
        SplitCompatInfo info = getSplitCompatInfo(win.mActivityRecord);
        if (info != null && info.mScaleBoundsType == 2) {
            if (!info.mSkipStatusBar && !info.mSkipNaviBar) {
                return false;
            }
            needSkip = true;
        }
        int removeTypes = WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars() | WindowInsets.Type.displayCutout();
        ArrayList<InsetsSource> removed = new ArrayList<>();
        for (int i = state.getSources().size() - 1; i >= 0; i--) {
            InsetsSource source = (InsetsSource) state.getSources().valueAt(i);
            if (needSkip) {
                if ((source.getType() & WindowInsets.Type.statusBars()) != 0 && info.mSkipStatusBar) {
                    removed.add(source);
                } else if ((source.getType() & WindowInsets.Type.navigationBars()) != 0 && info.mSkipNaviBar) {
                    removed.add(source);
                }
            } else if ((source.getType() & removeTypes) != 0) {
                removed.add(source);
            }
        }
        int i2 = removed.size();
        for (int i3 = i2 - 1; i3 >= 0; i3--) {
            InsetsSource source2 = removed.get(i3);
            state.removeSource(source2.getId());
            VSlog.d(TAG, "adjustInsetsStateForSplitCompat remove source " + source2.toString());
        }
        return true;
    }

    String debugAddSplitCompatApp(String packageName, String config) {
        if (TextUtils.isEmpty(config)) {
            return "SplitCompat: args cannot Null";
        }
        String[] args = config.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        if (args == null || args.length < 3) {
            return "SplitCompat: Invalid args for add.";
        }
        Pair<String, Pair<SplitCompatInfo, SplitCompatInfo>> infoPair = parserStr2AppConfig(packageName + VivoWmsFoldUiUtil.COMMA_SEPARATOR + config);
        if (infoPair == null) {
            return "SplitCompat: cannot add to SplitCompat config.";
        }
        synchronized (this.mCompatConfigs) {
            this.mCompatConfigs.put((String) infoPair.first, (Pair) infoPair.second);
        }
        return "SplitCompat: update " + ((String) infoPair.first) + " " + infoPair.second;
    }

    String debugRemoveSplitCompatApp(String packageName) {
        synchronized (this.mCompatConfigs) {
            this.mCompatConfigs.remove(packageName);
            this.mCompatConfigs.remove(getPackageWithSuffix(packageName));
        }
        return "SplitCompat: remove ---" + packageName;
    }

    String debugDumpSplitCompatApp(String packageName) {
        synchronized (this.mCompatConfigs) {
            String packageName2 = this.mVivoMultiWindowConfig.getInListNameConsiderChannel(this.mCompatConfigs.keySet(), packageName);
            if (packageName2 == null) {
                return "SplitCompat: " + packageName2 + " not in SplitCompat List";
            }
            Pair<SplitCompatInfo, SplitCompatInfo> infoPair = this.mCompatConfigs.get(packageName2);
            if (infoPair.first == null && infoPair.second == null) {
                return "SplitCompat: " + packageName2 + " not in SplitCompat List";
            }
            String dumpString = infoPair.first != null ? "Unfold SplitCompat: " + packageName2 + infoPair.first : "";
            if (infoPair.second != null) {
                dumpString = dumpString + "\nLong Screen SplitCompat: " + packageName2 + infoPair.second;
            }
            return dumpString;
        }
    }
}
