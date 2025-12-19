package com.android.server.wm;

import android.app.IApplicationThread;
import android.app.servertransaction.ConfigurationChangeItem;
import android.content.pm.ApplicationInfo;
import android.content.res.Configuration;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.os.Debug;
import android.os.SystemProperties;
import android.util.DisplayMetrics;
import android.util.MergedConfiguration;
import android.util.SparseArray;
import android.view.DisplayInfo;
import android.view.InputEvent;
import android.view.MotionEvent;
import android.view.SurfaceControl;
import android.view.WindowManager;
import com.android.server.display.layout.Layout;
import com.android.server.policy.DeviceStateProviderImpl;
import com.vivo.common.utils.VLog;
import com.vivo.services.gfxdisp.VivoGfxDisplayService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import vivo.app.gfxdisp.VivoGfxDisplayManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoGfxDisplayWmsImpl implements IVivoGfxDisplayWms {
    private static final int DDC_REASON_GAME_APP = 0;
    private static final int DDC_REASON_NORMAL_APP = 1;
    private static final boolean SMART_PPI_VERSION_0 = false;
    public static final String TAG = "VivoGfxDisplayWmsImpl";
    private boolean isNoScaled = false;
    private WindowManagerService mWms;
    private static final boolean DEBUG = VivoGfxDisplayManager.DEBUG;
    private static final HashMap<Integer, PidMsg> mScaledPids = new HashMap<>();
    private static final HashMap<String, PidMsg> mScaledProcessNames = new HashMap<>();
    public static final boolean mSupportPemDDC = VivoGfxDisplayManager.mSupportPemDDC;
    public static final boolean mNoSupportPemDDC = !mSupportPemDDC;
    private static VivoGfxDisplayWmsImpl sInstance = null;
    private static final ArrayList mFreeformNotScaledPids = new ArrayList();
    private static final ArrayList mGameAppForceScaleInFreeformMode = new ArrayList<String>() { // from class: com.android.server.wm.VivoGfxDisplayWmsImpl.1
        {
            add("com.miHoYo.hkrpg");
            add("com.tencent.pao");
            add("com.miHoYo.wd.vivo");
            add("com.netease.pm03.vivo");
        }
    };
    public static final boolean SUPPORT_SUPERAPP_MULTIDISPLAY = SystemProperties.getBoolean("persist.sys.support.superapp", true);
    public static final boolean SUPPORT_SUPERAPP_DEBUG = SystemProperties.getBoolean("persist.sys.support.superappdebug", false);

    public static VivoGfxDisplayWmsImpl getInstance() {
        if (sInstance == null) {
            sInstance = new VivoGfxDisplayWmsImpl();
        }
        return sInstance;
    }

    private VivoGfxDisplayWmsImpl() {
    }

    private final class PidMsg {
        public int currentDisplayId = -1;
        public SparseArray<Float> displayScaleArray = null;
        public float scale = 1.0f;
        public VivoGfxDisplayService.UidCot uidcot = null;
        public String packageName = "";
        public boolean usingOldVersionDDC = false;

        public PidMsg() {
        }

        public String toString() {
            return "PidMsg{scale=" + this.scale + ", currentDisplayId=" + this.currentDisplayId + ", displayScaleArray=" + this.displayScaleArray.toString() + ", uidcot=" + this.uidcot + ", packageName='" + this.packageName + "'}";
        }
    }

    public void removeScaledProcess(String processName, int pid) {
        if (processName != null && mScaledProcessNames.containsKey(processName)) {
            try {
                mScaledPids.remove(Integer.valueOf(pid));
                mFreeformNotScaledPids.remove(Integer.valueOf(pid));
                boolean existsMultiProcess = false;
                Iterator<PidMsg> it = mScaledPids.values().iterator();
                while (true) {
                    if (!it.hasNext()) {
                        break;
                    }
                    PidMsg msg = it.next();
                    if (msg != null && msg.packageName.equals(processName)) {
                        existsMultiProcess = true;
                        break;
                    }
                }
                if (!existsMultiProcess) {
                    mScaledProcessNames.remove(processName);
                    VLog.d(TAG, "removeScaledProcess,existsMultiProcess false");
                }
                VLog.d(TAG, "removeScaledProcess pid = " + pid + ", name = " + processName);
            } catch (Exception e) {
                VLog.e(TAG, "removeScaledProcess error on " + processName + ", pid = " + pid, e);
            }
        }
    }

    /* JADX WARN: Not initialized variable reg: 25, insn: 0x0434: MOVE (r6 I:??[OBJECT, ARRAY]) = (r25 I:??[OBJECT, ARRAY]), block:B:127:0x0434 */
    /* JADX WARN: Removed duplicated region for block: B:117:0x0387  */
    /* JADX WARN: Removed duplicated region for block: B:52:0x0103  */
    /* JADX WARN: Removed duplicated region for block: B:98:0x030d  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public float getScale(com.android.server.am.ProcessRecord r32, android.content.res.CompatibilityInfo r33, android.content.pm.ApplicationInfo r34, int r35, android.content.res.Configuration r36) {
        /*
            Method dump skipped, instructions count: 1467
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoGfxDisplayWmsImpl.getScale(com.android.server.am.ProcessRecord, android.content.res.CompatibilityInfo, android.content.pm.ApplicationInfo, int, android.content.res.Configuration):float");
    }

    public void addWindowChangeAttrs(int pid, WindowManager.LayoutParams attrs) {
        if (DEBUG) {
            VLog.d(TAG, "addWindowChangeAttrs, pid = " + pid + ", res1 = " + (attrs.type != 3) + ", res2 = " + mScaledPids.containsKey(Integer.valueOf(pid)));
        }
        if (attrs.type != 3 && mScaledPids.containsKey(Integer.valueOf(pid))) {
            if (DEBUG) {
                VLog.d(TAG, "addWindowChangeAttrs enter, pid = " + pid);
            }
            if (attrs.type != 2005 || !mFreeformNotScaledPids.contains(Integer.valueOf(pid))) {
                attrs.privateFlags = 16777216 | attrs.privateFlags;
            }
        }
    }

    public void changeWindowInsets(WindowState w) {
        if (mSupportPemDDC && w.getScaleEnabled()) {
            float scale = w.getScale();
            w.mGivenContentInsets.scale(1.0f / scale);
            w.mGivenVisibleInsets.scale(1.0f / scale);
            w.mGivenTouchableRegion.scale(1.0f / scale);
        }
    }

    public void updateScaleEnableStatus(WindowManager.LayoutParams attrs, int pid, WindowState iWin) {
        boolean isFlipOutSplash = false;
        if (iWin != null && attrs.type == 3) {
            boolean z = false;
            boolean isFlipOuter = VivoGfxDisplayService.SUPPORT_SUPERAPP_MULTIDISPLAY && iWin.getDisplayIdForPublic() == Layout.sDisplayLayoutNonDefaultDisplayId;
            if (isFlipOuter) {
                if (attrs.getTitle() != null && attrs.getTitle().toString().contains("Splash")) {
                    z = true;
                }
                isFlipOutSplash = z;
            }
        }
        if (!isFlipOutSplash && iWin != null && ((16777216 & attrs.privateFlags) != 0 || (attrs.type != 3 && mScaledPids.containsKey(Integer.valueOf(pid))))) {
            if (attrs.type == 2005 && mFreeformNotScaledPids.contains(Integer.valueOf(pid))) {
                VLog.d(TAG, "updateScaleEnableStatus, iWin = " + iWin + ", pid = " + pid + ",attrs.type is TYPE_TOAST,return");
                return;
            }
            PidMsg pmsg = mScaledPids.get(Integer.valueOf(pid));
            if (pmsg != null && pmsg.scale != 0.0f && iWin.getDisplayIdForPublic() == pmsg.currentDisplayId) {
                iWin.setScale(pmsg.scale);
                iWin.setScaleEnabled(true);
                iWin.mUsingOldVersionDDC = pmsg.usingOldVersionDDC;
                if (DEBUG) {
                    VLog.d(TAG, "updateScaleEnableStatus, iWin = " + iWin + ", scale = " + pmsg.scale + ",pmsg=" + pmsg.toString());
                    return;
                }
                return;
            }
            return;
        }
        if (isFlipOutSplash && VivoGfxDisplayService.mScaledAppPkg.containsKey(attrs.packageName)) {
            float startingScale = VivoGfxDisplayService.mScaledAppPkg.get(attrs.packageName).floatValue();
            if (startingScale != 0.0f) {
                iWin.setScale(startingScale);
                iWin.setScaleEnabled(true);
                VSlog.d(TAG, "updateScaleEnableStatus win=" + ((Object) attrs.getTitle()) + " ,isFlipOutSplash,  ,callers=" + Debug.getCallers(5));
            }
        }
    }

    public void updateWindowFrames(WindowFrames windowFrames, WindowState iWin) {
        if (iWin != null && iWin.getScaleEnabled()) {
            if (DEBUG) {
                VLog.d(TAG, "updateWindowFrames, iWin = " + iWin + ", scale = " + iWin.getScale() + ",iWin.getWindowingMode=" + iWin.getWindowingMode() + ",WindowConfiguration.WINDOWING_MODE_MULTI_WINDOW=6");
            }
            if (iWin.getWindowingMode() == 6) {
                scaleBoundInSplitMode(windowFrames.mCompatFrame, iWin.getScale());
            } else {
                windowFrames.mCompatFrame.scale(iWin.getScale());
            }
        }
    }

    public boolean interceptGetMC(Configuration gConfig, Configuration oConfig, MergedConfiguration out, WindowState iWin, int pid) {
        return interceptGetMC(gConfig, oConfig, out, iWin, pid, false, "");
    }

    public boolean interceptGetMC(Configuration gConfig, Configuration oConfig, MergedConfiguration out, WindowState iWin, int pid, boolean isFlipOutSplash, String pkg) {
        PidMsg pmsg = mScaledPids.get(Integer.valueOf(pid));
        if (!isFlipOutSplash && iWin != null && iWin.getScaleEnabled() && pmsg != null) {
            float scale = iWin.getScale();
            Configuration tempGlobalConfig = updateConfig4Scaled(gConfig, scale, pmsg);
            Configuration tempOverrideConfig = updateConfig4Scaled(oConfig, scale, pmsg);
            out.setConfiguration(tempGlobalConfig, tempOverrideConfig);
            if (DEBUG) {
                VLog.d(TAG, "interceptGetMC, pkg = " + pkg + ", scale = " + scale + ",pid=" + pid + ",pmsg=" + pmsg.toString());
            }
            return true;
        }
        if (isFlipOutSplash && iWin != null && iWin.getScaleEnabled()) {
            int density = VivoGfxDisplayService.mScaledAppDensity.get(pkg).intValue();
            float scale2 = iWin.getScale();
            Configuration tempGlobalConfig2 = updateConfig4ScaledSpec(gConfig, scale2, density);
            Configuration tempOverrideConfig2 = updateConfig4ScaledSpec(oConfig, scale2, density);
            out.setConfiguration(tempGlobalConfig2, tempOverrideConfig2);
            VLog.d(TAG, "interceptGetMC isFlipOutSplash scale=" + scale2);
            return true;
        }
        return false;
    }

    public int getScaledAppDensity(String pkg) {
        if (isInScaledApp(pkg)) {
            return VivoGfxDisplayService.mScaledAppDensity.get(pkg).intValue();
        }
        return 0;
    }

    public float getScaledAppVal(String pkg) {
        if (isInScaledApp(pkg)) {
            return VivoGfxDisplayService.mScaledAppPkg.get(pkg).floatValue();
        }
        return 1.0f;
    }

    public boolean isInScaledApp(String pkg) {
        return VivoGfxDisplayService.mScaledAppDensity.containsKey(pkg) && VivoGfxDisplayService.mScaledAppPkg.containsKey(pkg);
    }

    public void updateMatrix(Object windowStateAnimator, SurfaceControl.Transaction t) {
        WindowStateAnimator animator = (WindowStateAnimator) windowStateAnimator;
        WindowState win = animator.mWin;
        if (win != null && !win.mSeamlesslyRotated && win.getScaleEnabled()) {
            float scale = 1.0f / win.getScale();
            if (scale == 1.0f) {
                if (win.inVivoFreeform() && win.getScaleEnabled() && win.mUsingOldVersionDDC) {
                    if (animator.mSurfaceController.mSurfaceControl != null && win.mRestoredSetUseMatrix) {
                        VLog.d(TAG, "updateMatrix : game freeform  scale = " + scale + ", win = " + win + ", win.mGlobalScale = " + win.mGlobalScale + ", mRestoredSetUseMatrix = " + win.mRestoredSetUseMatrix);
                        t.setUseMatrix(animator.mSurfaceController.mSurfaceControl, 1.0f, 0.0f, 0.0f, 1.0f);
                        win.mRestoredSetUseMatrix = true;
                        mFreeformNotScaledPids.add(Integer.valueOf(win.getPid()));
                        return;
                    }
                    return;
                }
                if (!win.inVivoFreeform() && win.getScaleEnabled() && animator.mSurfaceController.mSurfaceControl != null && win.mRestoredSetUseMatrix) {
                    VLog.d(TAG, "updateMatrix : xflip inner display scale = " + scale + ", win = " + win + ", win.mGlobalScale = " + win.mGlobalScale + ", mRestoredSetUseMatrix = " + win.mRestoredSetUseMatrix);
                    t.setUseMatrix(animator.mSurfaceController.mSurfaceControl, 1.0f, 0.0f, 0.0f, 1.0f);
                    win.mRestoredSetUseMatrix = true;
                    return;
                }
                return;
            }
            Matrix matrix = win.mTmpMatrix;
            matrix.postScale(scale, scale);
            matrix.getValues(win.mTmpMatrixArray);
            matrix.reset();
            if (animator.mSurfaceController != null) {
                float dsdx = win.mTmpMatrixArray[0];
                float dtdx = win.mTmpMatrixArray[3];
                float dtdy = win.mTmpMatrixArray[1];
                float dsdy = win.mTmpMatrixArray[4];
                boolean matrixChanged = (win.mLastDsdx == dsdx && win.mLastDtdx == dtdx && win.mLastDtdy == dtdy && win.mLastDsdy == dsdy) ? false : true;
                if (!matrixChanged && !win.mRestoredSetUseMatrix) {
                    return;
                }
                if (animator.mSurfaceController.mSurfaceControl != null) {
                    VLog.d(TAG, "updateMatrix: scale = " + scale + ", win = " + win + ",getDisplayFrame = " + win.getDisplayFrame() + ",getFrame=" + win.getFrame() + ",getRelativeFrame=" + win.getRelativeFrame() + ",getParentFrame=" + win.getParentFrame() + ",getContainingFrame=" + win.getContainingFrame() + ",getBounds()=" + win.getBounds() + ", mRestoredSetUseMatrix = " + win.mRestoredSetUseMatrix + ",matrixChanged=" + matrixChanged + ",dsdx=" + dsdx + ",dtdx=" + dtdx + ",dtdy=" + dtdy + ",dsdy=" + dsdy + ",inVivoFreeform=" + win.inVivoFreeform() + ",getScaleEnabled=" + win.getScaleEnabled());
                    t.setUseMatrix(animator.mSurfaceController.mSurfaceControl, dsdx, dtdx, dtdy, dsdy);
                    win.mRestoredSetUseMatrix = true;
                    win.mLastDsdx = dsdx;
                    win.mLastDtdx = dtdx;
                    win.mLastDtdy = dtdy;
                    win.mLastDsdy = dsdy;
                }
                mFreeformNotScaledPids.remove(Integer.valueOf(win.getPid()));
            }
        }
    }

    public void changeEventScale(InputEvent event, int pid) {
        PidMsg pmsg;
        if (!(event instanceof MotionEvent) || (pmsg = mScaledPids.get(Integer.valueOf(pid))) == null || pmsg.scale == 1.0f) {
            return;
        }
        ((MotionEvent) event).scale(1.0f / pmsg.scale);
    }

    public Configuration getGlobalOverrideConfiguration(Configuration config, String processName) {
        PidMsg pmsg;
        if (mSupportPemDDC && processName != null && (pmsg = mScaledProcessNames.get(processName)) != null) {
            return updateConfig4Scaled(config, pmsg.scale, false, pmsg);
        }
        return config;
    }

    public boolean intercept(Configuration config, String name, ActivityTaskManagerService atm, IApplicationThread thread, WindowProcessController mControl) {
        PidMsg pmsg;
        if (mSupportPemDDC && name != null && (pmsg = mScaledProcessNames.get(name)) != null) {
            Configuration newConfig = updateConfig4Scaled(config, pmsg.scale, pmsg);
            newConfig.seq = atm.increaseConfigurationSeqLocked();
            try {
                if (DEBUG) {
                    VLog.d(TAG, "intercept,name=" + name + ",orientation= " + newConfig.orientation + ",scale=" + pmsg.scale + ",newConfig=" + newConfig);
                }
                mControl.setLastReportedConfiguration(newConfig);
                atm.getLifecycleManager().scheduleTransactionItem(thread, ConfigurationChangeItem.obtain(newConfig, mControl.mLastTopActivityDeviceId));
                return true;
            } catch (Exception e) {
                VLog.e(TAG, "Failed to schedule configuration change: " + newConfig, e);
                return true;
            }
        }
        return false;
    }

    public float getScaleFactor(WindowState win, float scale) {
        if (mSupportPemDDC && win.getScaleEnabled()) {
            return win.getScale();
        }
        return scale;
    }

    public MergedConfiguration getMergedConfiguration(Configuration global, Configuration override, String name) {
        if (mNoSupportPemDDC || name == null) {
            return new MergedConfiguration(global, override);
        }
        PidMsg pmsg = mScaledProcessNames.get(name);
        if (pmsg != null && pmsg.scale != 1.0f) {
            Configuration tempGlobalConfig = updateConfig4Scaled(global, pmsg.scale, pmsg);
            Configuration tempMergedConfig = updateConfig4Scaled(override, pmsg.scale, pmsg);
            return new MergedConfiguration(tempGlobalConfig, tempMergedConfig);
        }
        return new MergedConfiguration(global, override);
    }

    public Configuration obtainNewConfigIfScaled(Configuration config, String name) {
        PidMsg pmsg;
        if (!mNoSupportPemDDC && name != null && config != null && (pmsg = mScaledProcessNames.get(name)) != null && pmsg.scale != 1.0f) {
            Configuration newConfig = updateConfig4Scaled(config, pmsg.scale, pmsg);
            return newConfig;
        }
        return config;
    }

    private Configuration updateConfig4Scaled(Configuration config, float scale, PidMsg pmsg) {
        return updateConfig4Scaled(config, scale, true, pmsg);
    }

    private Configuration updateConfig4Scaled(Configuration config, float scale, boolean isCloned, PidMsg pmsg) {
        String str;
        if (DEBUG) {
            StringBuilder sbAppend = new StringBuilder().append("updateConfig4Scaled : scale = ").append(scale).append(", config = ");
            if (config == null) {
                str = "null";
            } else {
                str = config + ",pmsg=" + (pmsg == null ? "null" : pmsg.toString());
            }
            VLog.d(TAG, sbAppend.append(str).toString());
        }
        Configuration newConfig = config;
        if (isCloned) {
            newConfig = new Configuration(config);
        }
        if (newConfig.windowConfiguration.getWindowingMode() == 106 && scale != 1.0f && pmsg.usingOldVersionDDC) {
            if (DEBUG) {
                VLog.d(TAG, "updateConfig4Scaled : scale = " + scale + ", newConfig = " + (newConfig != null ? newConfig + ",game WINDOWING_MODE_VIVO_FREEFORM,return newConfig" : "null"));
            }
            return newConfig;
        }
        if (scale > 1.0f) {
            int lastDensity = newConfig.densityDpi;
            if (pmsg.uidcot != null && pmsg.uidcot.appDensity != 0) {
                newConfig.densityDpi = pmsg.uidcot.appDensity;
            } else if (pmsg.uidcot != null) {
                newConfig.densityDpi = DisplayMetrics.DENSITY_DEVICE;
            }
            newConfig.screenWidthDp = (int) ((newConfig.screenWidthDp * scale * (lastDensity / newConfig.densityDpi)) + 0.5f);
            newConfig.screenHeightDp = (int) ((newConfig.screenHeightDp * scale * (lastDensity / newConfig.densityDpi)) + 0.5f);
            int longSizeDp = newConfig.screenWidthDp;
            int shotSizeDp = newConfig.screenHeightDp;
            if (longSizeDp < shotSizeDp) {
                shotSizeDp = longSizeDp;
                longSizeDp = shotSizeDp;
            }
            int longDp = newConfig.screenLayout;
            Configuration.resetScreenLayout(longDp);
            int sl = Configuration.reduceScreenLayout(newConfig.screenLayout, longSizeDp, shotSizeDp);
            newConfig.screenLayout = sl;
            newConfig.smallestScreenWidthDp = (int) ((newConfig.smallestScreenWidthDp * scale * (lastDensity / newConfig.densityDpi)) + 0.5f);
        } else if (scale < 1.0f) {
            newConfig.densityDpi = (int) ((newConfig.densityDpi * scale) + 0.5f);
        }
        if (newConfig.windowConfiguration != null && newConfig.windowConfiguration.getBounds() != null) {
            scaleBounds(newConfig.windowConfiguration.getBounds(), scale, newConfig);
        }
        if (newConfig.windowConfiguration != null && newConfig.windowConfiguration.getAppBounds() != null) {
            scaleBounds(newConfig.windowConfiguration.getAppBounds(), scale, newConfig);
        }
        if (newConfig.windowConfiguration != null && newConfig.windowConfiguration.getMaxBounds() != null) {
            scaleBounds(newConfig.windowConfiguration.getMaxBounds(), scale, newConfig);
        }
        if (DEBUG) {
            VLog.d(TAG, "updateConfig4Scaled : scale = " + scale + ", newConfig = " + newConfig + ",pmsg=" + (pmsg != null ? pmsg.toString() : "null"));
        }
        return newConfig;
    }

    public Configuration updateConfig4ScaledSpec(Configuration config, float scale, int density) {
        Configuration newConfig = new Configuration(config);
        if (newConfig.windowConfiguration.getWindowingMode() == 106 && scale != 1.0f) {
            return newConfig;
        }
        if (scale > 1.0f) {
            int lastDensity = newConfig.densityDpi;
            if (density != 0) {
                newConfig.densityDpi = density;
            }
            newConfig.screenWidthDp = (int) ((newConfig.screenWidthDp * scale * (lastDensity / newConfig.densityDpi)) + 0.5f);
            newConfig.screenHeightDp = (int) ((newConfig.screenHeightDp * scale * (lastDensity / newConfig.densityDpi)) + 0.5f);
            int longSizeDp = newConfig.screenWidthDp;
            int shotSizeDp = newConfig.screenHeightDp;
            if (longSizeDp < shotSizeDp) {
                shotSizeDp = longSizeDp;
                longSizeDp = shotSizeDp;
            }
            int longDp = newConfig.screenLayout;
            Configuration.resetScreenLayout(longDp);
            int sl = Configuration.reduceScreenLayout(newConfig.screenLayout, longSizeDp, shotSizeDp);
            newConfig.screenLayout = sl;
            newConfig.smallestScreenWidthDp = (int) ((newConfig.smallestScreenWidthDp * scale * (lastDensity / newConfig.densityDpi)) + 0.5f);
            if (newConfig.windowConfiguration != null && newConfig.windowConfiguration.getBounds() != null) {
                newConfig.windowConfiguration.getBounds().scale(scale);
            }
        } else if (scale < 1.0f) {
            newConfig.densityDpi = (int) ((newConfig.densityDpi * scale) + 0.5f);
        }
        if (newConfig.windowConfiguration != null && newConfig.windowConfiguration.getAppBounds() != null) {
            newConfig.windowConfiguration.getAppBounds().scale(scale);
        }
        if (newConfig.windowConfiguration != null && newConfig.windowConfiguration.getMaxBounds() != null) {
            newConfig.windowConfiguration.getMaxBounds().scale(scale);
        }
        return newConfig;
    }

    public DisplayInfo obtainNewDisplayInfoIfScaled(DisplayInfo info, int pid, int displayId) {
        boolean needChangeInfo;
        if (mNoSupportPemDDC || info == null) {
            return info;
        }
        DisplayInfo newInfo = new DisplayInfo(info);
        try {
            if (this.mWms != null) {
                WindowProcessController wpc = this.mWms.mAtmService.mProcessMap.getProcess(pid);
                ApplicationInfo appInfo = wpc != null ? wpc.mInfo : null;
                if (appInfo != null) {
                    if (this.mWms.mFlags.mInsetsDecoupledConfiguration) {
                        needChangeInfo = (appInfo.isChangeEnabled(151861875L) || appInfo.isChangeEnabled(327313645L)) ? false : true;
                    } else {
                        needChangeInfo = appInfo.isChangeEnabled(327313645L);
                    }
                    DisplayContent dc = this.mWms.mRoot != null ? this.mWms.mRoot.getDisplayContent(displayId) : null;
                    if (needChangeInfo && dc != null) {
                        Rect appFrame = dc.getDisplayPolicy().getDecorInsetsInfo(newInfo.rotation).mOverrideNonDecorFrame;
                        if (DEBUG) {
                            VLog.d(TAG, "obtainNewDisplayInfoIfScaled needChangeInfo, appFrame:" + appFrame + ", newInfo.logicalWidth = " + newInfo.logicalWidth + ", newInfo.logicalHeight = " + newInfo.logicalHeight + ", newInfo.appWidth = " + newInfo.appWidth + ", newInfo.appHeight = " + newInfo.appHeight + " pid:" + pid + " displayId:" + displayId);
                        }
                        newInfo.appWidth = appFrame.width();
                        newInfo.appHeight = appFrame.height();
                    }
                }
            }
        } catch (Exception e) {
            VLog.e(TAG, "obtainNewDisplayInfoIfScaled error displayId = " + displayId + ", pid = " + pid, e);
        }
        PidMsg pmsg = mScaledPids.get(Integer.valueOf(pid));
        float scale = 1.0f;
        if (pmsg != null && pmsg.displayScaleArray != null) {
            scale = pmsg.displayScaleArray.get(displayId, Float.valueOf(1.0f)).floatValue();
        }
        if (scale != 1.0f) {
            if (scale < 1.0f) {
                newInfo.logicalDensityDpi = (int) ((pmsg.scale * newInfo.logicalDensityDpi) + 0.5f);
            } else if (pmsg.uidcot.appDensity != 0) {
                newInfo.logicalDensityDpi = pmsg.uidcot.appDensity;
            } else if (pmsg.uidcot.appDensity == 0) {
                newInfo.logicalDensityDpi = DisplayMetrics.DENSITY_DEVICE;
            }
            newInfo.physicalXDpi = (int) ((pmsg.scale * newInfo.physicalXDpi) + 0.5f);
            newInfo.physicalYDpi = (int) ((pmsg.scale * newInfo.physicalYDpi) + 0.5f);
            newInfo.logicalHeight = (int) ((pmsg.scale * newInfo.logicalHeight) + 0.5f);
            newInfo.logicalWidth = (int) ((pmsg.scale * newInfo.logicalWidth) + 0.5f);
            newInfo.appHeight = (int) ((pmsg.scale * newInfo.appHeight) + 0.5f);
            newInfo.appWidth = (int) ((pmsg.scale * newInfo.appWidth) + 0.5f);
            newInfo.largestNominalAppHeight = (int) ((pmsg.scale * newInfo.largestNominalAppHeight) + 0.5f);
            newInfo.largestNominalAppWidth = (int) ((pmsg.scale * newInfo.largestNominalAppWidth) + 0.5f);
            newInfo.smallestNominalAppWidth = (int) ((pmsg.scale * newInfo.smallestNominalAppWidth) + 0.5f);
            newInfo.smallestNominalAppHeight = (int) ((pmsg.scale * newInfo.smallestNominalAppHeight) + 0.5f);
            return newInfo;
        }
        return newInfo;
    }

    public void updateAppFocusDisplayIdScaleInfo(ActivityRecord ac) {
        if (ac == null) {
            return;
        }
        int acDisplayId = ac.getDisplayId();
        DisplayContent focusDc = this.mWms.mRoot.getTopFocusedDisplayContent();
        WindowProcessController wpc = ac.app;
        if (wpc != null && focusDc != null && ac.attachedToProcess() && mScaledPids.containsKey(Integer.valueOf(wpc.mPid))) {
            int focusDisplayId = focusDc.mDisplayId;
            boolean isDisplayIdMatch = true;
            PidMsg scalePidMsg = mScaledPids.get(Integer.valueOf(wpc.mPid));
            PidMsg pidMsg = mScaledProcessNames.get(wpc.mName);
            if (pidMsg != null) {
                isDisplayIdMatch = pidMsg.currentDisplayId == acDisplayId && scalePidMsg.currentDisplayId == acDisplayId;
            }
            if (wpc.getAppCurFocusDisplayId() != acDisplayId || wpc.getAppCurFocusDisplayId() != focusDisplayId || !isDisplayIdMatch) {
                updateAppFocusDisplayScaleInner(wpc, acDisplayId, isDisplayIdMatch ? false : true);
            }
        }
    }

    public void updateAppOnDisplayChanged(WindowContainer wc, DisplayContent preDisplay, DisplayContent currentDisplay) {
        VivoGfxDisplayWmsImpl vivoGfxDisplayWmsImpl;
        ActivityRecord ac = null;
        WindowState ws = null;
        if (wc.asActivityRecord() != null) {
            ac = wc.asActivityRecord();
        } else if (wc.asWindowState() != null) {
            ws = wc.asWindowState();
            if (ws.getActivityRecord() != null) {
                ac = ws.getActivityRecord();
            }
        } else {
            if (SUPPORT_SUPERAPP_DEBUG) {
                VLog.d(TAG, "gcq updateAppOnDisplayChanged not ac or ws currentDisplay=" + currentDisplay + " ,callers=" + Debug.getCallers(10));
                return;
            }
            return;
        }
        if (ac == null) {
            if (SUPPORT_SUPERAPP_DEBUG) {
                VLog.d(TAG, "gcq updateAppOnDisplayChanged ac is null currentDisplay=" + currentDisplay + " ,callers=" + Debug.getCallers(10));
                return;
            }
            return;
        }
        int acDisplayId = ws != null ? ws.getDisplayId() : ac.getDisplayId();
        DisplayContent focusDc = this.mWms.mRoot.getTopFocusedDisplayContent();
        WindowProcessController wpc = ac.app;
        if (SUPPORT_SUPERAPP_DEBUG) {
            VLog.d(TAG, "gcq updateAppOnDisplayChanged acDisplayId=" + acDisplayId + " ,ac=" + ac + " ,wc=" + wc + " ,focusDc=" + focusDc + " ,wpc=" + wpc + " ,callers=" + Debug.getCallers(10));
        }
        if (wpc != null && focusDc != null && ac.attachedToProcess() && mScaledPids.containsKey(Integer.valueOf(wpc.mPid))) {
            int focusDisplayId = focusDc.mDisplayId;
            int currentDcDisplayId = currentDisplay != null ? currentDisplay.mDisplayId : -1;
            boolean flipPhycialDisplay = currentDcDisplayId != -1 && (currentDcDisplayId == 0 || currentDcDisplayId == 1) && DeviceStateProviderImpl.mIsFlipPhone;
            if (ws != null && flipPhycialDisplay) {
                VLog.d(TAG, "gcq updateAppOnDisplayChanged ws outOrInside ac=" + ac + " ,wc=" + wc + " ,wcDisplayId=" + acDisplayId + " ,focusDisplayId=" + focusDisplayId + " ,wpc.getAppCurFocusDisplayId()=" + wpc.getAppCurFocusDisplayId() + " ,currentDcDisplayId=" + currentDcDisplayId + " ,wpc.mPid=" + wpc.mPid);
                focusDisplayId = ws.getDisplayId();
                vivoGfxDisplayWmsImpl = this;
            } else if (!flipPhycialDisplay) {
                vivoGfxDisplayWmsImpl = this;
            } else {
                vivoGfxDisplayWmsImpl = this;
                int deviceState = vivoGfxDisplayWmsImpl.mWms.mAtmService.getDeviceState();
                int deviceStateDisplayId = (deviceState == 1 || deviceState == 100) ? 0 : 1;
                VLog.d(TAG, "gcq updateAppOnDisplayChanged AC outOrInside ac=" + ac + " ,wc=" + wc + " ,acDisplayId=" + acDisplayId + " ,focusDisplayId=" + focusDisplayId + " ,wpc.getAppCurFocusDisplayId()=" + wpc.getAppCurFocusDisplayId() + " ,currentDcDisplayId=" + currentDcDisplayId + " ,deviceStateDisplayId=" + deviceStateDisplayId + " ,wpc.mPid=" + wpc.mPid);
                focusDisplayId = deviceStateDisplayId;
            }
            boolean isDisplayIdMatch = true;
            PidMsg scalePidMsg = mScaledPids.get(Integer.valueOf(wpc.mPid));
            PidMsg pidMsg = mScaledProcessNames.get(wpc.mName);
            if (pidMsg != null) {
                isDisplayIdMatch = pidMsg.currentDisplayId == focusDisplayId && scalePidMsg.currentDisplayId == focusDisplayId;
            }
            if (wpc.getAppCurFocusDisplayId() != acDisplayId || wpc.getAppCurFocusDisplayId() != focusDisplayId || !isDisplayIdMatch) {
                vivoGfxDisplayWmsImpl.updateAppFocusDisplayScaleInner(wpc, focusDisplayId, !isDisplayIdMatch);
            }
        }
    }

    private void updateAppFocusDisplayScaleInner(WindowProcessController wpc, int displayId, boolean forceUpdate) {
        boolean scalePidsContains = mScaledPids.containsKey(Integer.valueOf(wpc.mPid));
        if (!scalePidsContains || (wpc.getAppCurFocusDisplayId() == displayId && !forceUpdate)) {
            if (SUPPORT_SUPERAPP_DEBUG) {
                VLog.d(TAG, "gcq updateAppFocusDisplayScaleInner return wpc.mPid=" + wpc.mPid + " ,wpc.mUid=" + wpc.mUid + ", wpc.processName=" + wpc.mName + " ,wpc.getAppCurFocusDisplayId=" + wpc.getAppCurFocusDisplayId() + ", displayId=" + displayId + " ,wpc.getAppCurScale()=" + wpc.getAppCurScale() + " ,mScaledPids.containsKey(wpc.mPid)=" + scalePidsContains + " ,forceUpdate=" + forceUpdate);
                return;
            }
            return;
        }
        wpc.setAppCurFocusDisplayId(displayId);
        VLog.d(TAG, "gcq updateAppFocusDisplayScaleInner wpc.mPid=" + wpc.mPid + " ,wpc.mUid=" + wpc.mUid + ", wpc.processName=" + wpc.mName + " ,wpc.getAppCurFocusDisplayId=" + wpc.getAppCurFocusDisplayId() + ", displayId=" + displayId + " ,wpc.getAppCurScale()=" + wpc.getAppCurScale() + " ,forceUpdate=" + forceUpdate);
        float scale = 1.0f;
        if (scalePidsContains) {
            PidMsg pidMsg = mScaledPids.get(Integer.valueOf(wpc.mPid));
            if (pidMsg.displayScaleArray.contains(displayId)) {
                pidMsg.scale = pidMsg.displayScaleArray.get(displayId).floatValue();
                scale = pidMsg.scale;
                pidMsg.currentDisplayId = displayId;
            } else {
                pidMsg.scale = 1.0f;
                pidMsg.currentDisplayId = displayId;
            }
        }
        if (scalePidsContains && mScaledProcessNames.containsKey(wpc.mName)) {
            PidMsg pidMsg2 = mScaledProcessNames.get(wpc.mName);
            if (pidMsg2.displayScaleArray.contains(displayId)) {
                pidMsg2.scale = pidMsg2.displayScaleArray.get(displayId).floatValue();
                pidMsg2.currentDisplayId = displayId;
            } else {
                pidMsg2.scale = 1.0f;
                pidMsg2.currentDisplayId = displayId;
            }
        }
        if (wpc.getAppCurScale() != scale && scalePidsContains) {
            wpc.setmAppCurScale(scale);
            VLog.d(TAG, "gcq updateAppFocusDisplayScaleInner after wpc.getThread().setScaleApp wpc.mPid=" + wpc.mPid + ", wpc.processName" + wpc.mName + " ,displayId=" + displayId + " ,wpc.getAppCurScale()=" + wpc.getAppCurScale());
            try {
                wpc.getThread().setScaleApp(scale);
            } catch (Exception e) {
                VLog.e(TAG, "gcq Exception thrown updateAppFocusDisplayScaleInner ", e);
            }
        }
    }

    public boolean isSupperAppPkg(int pid) {
        PidMsg pmsg = mScaledPids.get(Integer.valueOf(pid));
        if (pmsg != null) {
            return pmsg.uidcot.isSupportSuperApp;
        }
        return false;
    }

    public boolean isGameAppPkg(int pid) {
        PidMsg pmsg = mScaledPids.get(Integer.valueOf(pid));
        if (pmsg != null) {
            return pmsg.uidcot.isSupportGameApp;
        }
        return false;
    }

    public boolean isCurrentInSupperAppDisplay(int pid) {
        PidMsg pmsg = mScaledPids.get(Integer.valueOf(pid));
        return pmsg != null && pmsg.uidcot.isSupportSuperApp && pmsg.scale > 1.0f;
    }

    public void initForWms(WindowManagerService wms) {
        this.mWms = wms;
    }

    private void scaleBounds(Rect bounds, float scale, Configuration newConfig) {
        boolean isFreeformMode = newConfig.windowConfiguration.getWindowingMode() == 106;
        boolean isSplitMode = newConfig.windowConfiguration.getWindowingMode() == 6;
        if (!isFreeformMode && !isSplitMode) {
            bounds.scale(scale);
            if (DEBUG) {
                VLog.d(TAG, "scaleBounds,no isFreeformMode and no isSplitMode: scale = " + scale + ",bounds=" + bounds);
                return;
            }
            return;
        }
        if (isFreeformMode) {
            int scaledLeft = (int) (bounds.left * scale);
            int scaledTop = (int) (bounds.top * scale);
            int scaledRight = ((int) (bounds.width() * scale)) + scaledLeft;
            int scaledBottom = ((int) (bounds.height() * scale)) + scaledTop;
            bounds.set(scaledLeft, scaledTop, scaledRight, scaledBottom);
            if (DEBUG) {
                VLog.d(TAG, "scaleBounds-isFreeformMode2: scale = " + scale + ",bounds=" + bounds);
                return;
            }
            return;
        }
        if (isSplitMode) {
            scaleBoundInSplitMode(bounds, scale);
        }
    }

    private void scaleBoundInSplitMode(Rect bounds, float scale) {
        int scaledLeft = (int) ((bounds.left * scale) + 0.5f);
        int scaledTop = (int) ((bounds.top * scale) + 0.5f);
        int scaledRight = (int) ((bounds.right * scale) + 0.5f);
        int scaledBottom = (int) Math.ceil(bounds.bottom * scale * 1.0d);
        bounds.set(scaledLeft, scaledTop, scaledRight, scaledBottom);
        if (DEBUG) {
            VLog.d(TAG, "scaleBoundInSplitMode,scale = " + scale + ",bounds=" + bounds);
        }
    }
}
