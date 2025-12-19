package com.vivo.services.autorecover;

import android.content.pm.PackageInfo;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Debug;
import android.os.FileUtils;
import android.os.IBinder;
import android.os.RemoteException;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.Trace;
import android.os.UserHandle;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.FtFeature;
import android.view.Display;
import android.view.DisplayAddress;
import android.view.ViewDebug;
import android.view.WindowManager;
import android.window.ScreenCapture;
import com.android.server.display.DisplayControl;
import com.android.server.policy.VivoPolicyUtil;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.android.server.wm.WindowState;
import com.vivo.common.utils.VLog;
import java.io.File;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import vivo.app.configuration.ContentValuesList;

/* loaded from: classes.dex */
public abstract class InvalidWindowRecord {
    public static final int CHECKING_SOURCE_FOCUS_CHANGED = 3;
    public static final int CHECKING_SOURCE_INPUT = 1;
    public static final int CHECKING_SOURCE_NO_FOCUS_TIME_OUT = 4;

    @Deprecated
    public static final int CHECKING_SOURCE_SHOW_ABOVE_INCALL = 2;
    public static final int IMPORTANT_UI_PRESS_BACK = 2;
    public static final int IMPORTANT_UI_PRESS_HOME = 3;
    public static final int IMPORTANT_UI_PRESS_POWER = 4;
    public static final int IMPORTANT_UI_SWIPE_UP = 1;
    public static final int IMPORTANT_UI_USER_KILL = 5;
    private static final int JAVA_DUMP_MINIMUM_SIZE = 100;
    public static final int REASON_BLACK_WINDOW = 6;
    public static final int REASON_INVALID_WINDOW_SIZE = 1;
    public static final int REASON_NO_ERROR = -1;
    public static final int REASON_NO_FOCUSED_WINDOW_TIME_OUT = 4;
    public static final int REASON_STARTING_WINDOW_BACK_KEY = 5;
    public static final int REASON_TRANSPARENT_ACTIVITY = 3;
    public static final int REASON_TRANSPARENT_WINDOW = 2;
    public static final int REASON_WINDOW_FROZEN = 8;
    public static final int REASON_WINDOW_MAYBE_FROZEN = 7;
    public static final int RECOVER_BY_APP_HANDLED_EXCEPTION = 64;
    public static final int RECOVER_BY_ARS_BACKGROUND = 4;
    public static final int RECOVER_BY_ARS_FOREGROUND = 8;
    public static final int RECOVER_BY_FOCUS_CHANGED = 1;
    public static final int RECOVER_BY_KILLED_OR_DIED = 2;
    public static final int RECOVER_BY_SCREEN_OFF = 16;
    public static final int RECOVER_BY_SIMULATE_BACK = 32;
    private static final String TAG_ARS_DROPBOX_ENABLED = "ars_dropbox_enabled";
    private static final String TAG_TRY_RECOVER_BY_SIMULATE_BACK_KEY_ENABLE = "try_simulate_back_key_enabled";
    protected int mCheckingSource;
    protected int mDisplayId;
    protected int mExceptionCheckCount;
    protected ExceptionInfo mExceptionInfo;
    protected ProcessInfoLite mExceptionProcessInfo;
    protected boolean mIsOpaque;
    private PackageInfo mPackageInfo;
    protected int mSequence;
    protected final SystemAutoRecoverService mService;
    public WindowState mWin;
    private static final String PROP_DROPBOX_ENABLE = "persist.vivo.sars.dropbox";
    private static final boolean DEFAULT_ARS_DROPBOX_ENABLED = "true".equals(SystemProperties.get(PROP_DROPBOX_ENABLE, "false"));
    private static final boolean FEATURE_TRY_RECOVER_BY_SIMULATE_BACK_KEY_ENABLE = "true".equals(FtFeature.getFeatureAttribute("vivo.opt.atypicalhang", "try_simulate_back_key", "false"));
    private static final String TAG_KILL_TRANSPARENT_WINDOW = "kill_transparent_window";
    private static final boolean FEATURE_TRANSPARENT_KILL_ENABLED = "true".equals(FtFeature.getFeatureAttribute("vivo.opt.atypicalhang", TAG_KILL_TRANSPARENT_WINDOW, "false"));
    private static final String PROP_SARS_SCREENSHOT_SCALE = "persist.vivo.sars.screenshotscale";
    public static float sScreenShotScale = SystemProperties.getInt(PROP_SARS_SCREENSHOT_SCALE, 25) / 100.0f;
    private static boolean sReportDropBoxEnabled = DEFAULT_ARS_DROPBOX_ENABLED;
    protected static boolean sTryRecoverBySimulateBackKey = FEATURE_TRY_RECOVER_BY_SIMULATE_BACK_KEY_ENABLE;
    protected static boolean sTryRecoverByKillProcess = true;
    private static int sSequenceCounter = 0;
    protected String mScene = HomeKeyTracker.INTERCEPT_REASON_UNKNOWN;
    protected int mReason = -1;

    protected abstract void appendDropBoxContent(StringBuilder sb);

    public abstract boolean checkingEnabled();

    public abstract void createException();

    public abstract String getExceptionPackage();

    public abstract int getExceptionPid();

    public abstract String getExceptionSource();

    public abstract int getExceptionUid();

    public abstract boolean isExceptionOccurred();

    public abstract void recover(boolean z);

    public abstract int recoverWay();

    public abstract boolean shouldRecoverImmediately();

    public abstract void tryToRecover();

    public InvalidWindowRecord(SystemAutoRecoverService systemAutoRecoverService, int checkingSource, boolean isOpaque, WindowState win, int displayId) {
        int i = sSequenceCounter;
        sSequenceCounter = i + 1;
        this.mSequence = i;
        this.mService = systemAutoRecoverService;
        this.mCheckingSource = checkingSource;
        this.mWin = win;
        this.mIsOpaque = isOpaque;
        this.mDisplayId = displayId;
    }

    public static void setDebugConfig(ContentValuesList list) {
        try {
            String tagValue = list.getValue(TAG_ARS_DROPBOX_ENABLED);
            sReportDropBoxEnabled = DEFAULT_ARS_DROPBOX_ENABLED || Boolean.parseBoolean(tagValue);
        } catch (Exception e) {
            VLog.e(SystemAutoRecoverService.TAG, "InvalidWindowRecord setDebugConfig cause exception:" + e.getMessage());
        }
    }

    public static void setRecoverConfig(ContentValuesList list) {
        try {
            String tagValue = list.getValue(TAG_TRY_RECOVER_BY_SIMULATE_BACK_KEY_ENABLE);
            boolean z = true;
            sTryRecoverBySimulateBackKey = FEATURE_TRY_RECOVER_BY_SIMULATE_BACK_KEY_ENABLE && !SystemAutoRecoverService.VALUE_SWITCH_OFF.equals(tagValue);
            String killProcessEnabled = list.getValue(TAG_KILL_TRANSPARENT_WINDOW);
            if (!FEATURE_TRANSPARENT_KILL_ENABLED || SystemAutoRecoverService.VALUE_SWITCH_OFF.equals(killProcessEnabled)) {
                z = false;
            }
            sTryRecoverByKillProcess = z;
        } catch (Exception e) {
            VLog.e(SystemAutoRecoverService.TAG, "InvalidWindowRecord setDebugConfig cause exception:" + e.getMessage());
        }
    }

    public static void reloadConfig() {
        sScreenShotScale = SystemProperties.getInt(PROP_SARS_SCREENSHOT_SCALE, 25) / 100.0f;
        String reportToDropBoxProp = SystemProperties.get(PROP_DROPBOX_ENABLE);
        if (!TextUtils.isEmpty(reportToDropBoxProp)) {
            sReportDropBoxEnabled = "true".equals(reportToDropBoxProp);
        }
    }

    public static void forceEnabled(String tag, boolean enabled) {
        if ("try_simulate_back_key".equals(tag)) {
            sTryRecoverBySimulateBackKey = enabled;
        }
    }

    protected boolean isActivity() {
        return this.mWin != null && this.mWin.getAttrs().type == 1;
    }

    protected boolean isOpaque() {
        if (this.mWin != null) {
            WindowManager.LayoutParams attrs = this.mWin.getAttrs();
            boolean isActivity = attrs.type == 1;
            if (!isActivity) {
                return attrs.format == -1;
            }
            ActivityRecord activityRecord = this.mWin.getActivityRecord();
            return activityRecord == null || activityRecord.isWindowOpaque() || attrs.format == -1;
        }
        return true;
    }

    public static String reasonToString(int reason) {
        switch (reason) {
            case 1:
                return "INVALID_WINDOW_SIZE";
            case 2:
                return "TRANSPARENT_WINDOW";
            case 3:
                return "TRANSPARENT_ACTIVITY";
            case 4:
                return "NO_FOCUSED_WINDOW_TIME_OUT";
            case 5:
                return "STARTING_WINDOW_BACK_KEY";
            case 6:
                return "BLACK_WINDOW";
            case 7:
                return "WINDOW_MAYBE_FROZEN";
            case 8:
                return "WINDOW_FROZEN";
            default:
                return HomeKeyTracker.INTERCEPT_REASON_UNKNOWN;
        }
    }

    public static String checkSourceToString(int checkingSource) {
        switch (checkingSource) {
            case 1:
                return "CHECK_FROM_INPUT";
            case 2:
            default:
                return "CHECK_FROM_UNKNOWN";
            case 3:
                return "CHECK_FROM_FOCUS_CHANGE";
            case 4:
                return "CHECK_FROM_NO_FOCUS_TIME_OUT";
        }
    }

    public static String recoverWayToString(int recoverMethod, String subReason) {
        String recoverMethodString;
        switch (recoverMethod) {
            case 1:
                recoverMethodString = "FOCUS_CHANGED";
                break;
            case 2:
                recoverMethodString = "KILLED_OR_DIED";
                break;
            case 4:
                recoverMethodString = "ARS_BACKGROUND";
                break;
            case 8:
                recoverMethodString = "ARS_FOREGROUND";
                break;
            case 16:
                recoverMethodString = "SCREEN_OFF";
                break;
            case 32:
                recoverMethodString = "SIMULATE_BACK";
                break;
            case 64:
                recoverMethodString = "APP_HANDLED_EXCEPTION";
                break;
            default:
                recoverMethodString = HomeKeyTracker.INTERCEPT_REASON_UNKNOWN;
                break;
        }
        if (subReason != null) {
            return recoverMethodString + "_" + subReason;
        }
        return recoverMethodString;
    }

    public String getReason() {
        return reasonToString(this.mReason) + "_" + checkSourceToString(this.mCheckingSource);
    }

    protected int getExceptionReportDelayMills() {
        return 30000;
    }

    protected SystemAutoRecoverService getService() {
        return this.mService;
    }

    public boolean checkException() {
        VLog.d(SystemAutoRecoverService.TAG, "start checking " + getClass().getSimpleName());
        if (!checkingEnabled() || !isExceptionOccurred()) {
            return false;
        }
        this.mExceptionCheckCount++;
        createException();
        boolean recovered = false;
        if (shouldRecoverImmediately()) {
            recover(false);
            recovered = true;
        }
        reportPendingException(recovered);
        if (!recovered) {
            tryToRecover();
        }
        return true;
    }

    protected boolean debuggingOrTesting() {
        if (this.mService.isAutoTesting(getExceptionPackage())) {
            VLog.d(SystemAutoRecoverService.TAG, "Ignored when auto testing!");
            return true;
        }
        if (this.mExceptionInfo != null && this.mService.isDebugEnabled(this.mExceptionInfo.getDebugState())) {
            VLog.d(SystemAutoRecoverService.TAG, "Ignored when debugging!");
            return true;
        }
        return false;
    }

    protected void appendCommonExceptionInfo(ExceptionInfo exceptionInfo) {
        this.mExceptionProcessInfo = this.mService.getProcessInfo(getExceptionPid());
        this.mPackageInfo = this.mService.getPackageInfo(getExceptionPackage());
        exceptionInfo.setExceptionTimes(this.mExceptionCheckCount);
        exceptionInfo.setExceptionSource(getExceptionSource());
        exceptionInfo.setExceptionPackageName(getExceptionPackage());
        exceptionInfo.setReason(getReason());
        exceptionInfo.setPid(getExceptionPid());
        exceptionInfo.setMonkeyState(getMonkeyStatus());
        exceptionInfo.setPanicFlag(this.mService.getPanicFlag(getExceptionPackage()));
        exceptionInfo.setAppVersion(this.mPackageInfo != null ? this.mPackageInfo.versionName : "unknown");
        exceptionInfo.setDebugState(this.mService.getDebugState(getExceptionPackage(), UserHandle.getUserId(getExceptionUid()), this.mExceptionProcessInfo != null && this.mExceptionProcessInfo.mDebugging));
        if (this.mExceptionProcessInfo != null) {
            exceptionInfo.setProcessStartTime(this.mExceptionProcessInfo.mStartTime);
            exceptionInfo.setFrozenStatus(this.mExceptionProcessInfo.mIsFrozen);
        }
    }

    protected boolean isSystemOrSignature() {
        if (this.mPackageInfo == null) {
            return false;
        }
        return this.mPackageInfo.applicationInfo.isSystemApp() || this.mPackageInfo.applicationInfo.isUpdatedSystemApp() || this.mPackageInfo.applicationInfo.isSignedWithPlatformKey();
    }

    public void dispatchTransparentWindowException() {
        if (this.mWin != null && this.mCheckingSource == 1) {
            if ((this.mReason == 2 || this.mReason == 3 || this.mReason == 1) && isSystemOrSignature()) {
                Bundle bundle = new Bundle();
                bundle.putInt("seq_num", this.mSequence);
                bundle.putObject("window_frame", this.mWin.getFrameForPublic());
                bundle.putFloat("window_alpha", this.mWin.getAttrs().alpha);
                this.mWin.dispatchTransparentWindowException(bundle);
            }
        }
    }

    public int getSequence() {
        return this.mSequence;
    }

    public void reportPendingException(boolean recovered) {
        if (this.mExceptionInfo != null) {
            this.mService.reportException(this, recovered ? 0 : getExceptionReportDelayMills());
            reportToDropBox();
        }
    }

    public boolean canRecover(boolean force, boolean background, int recoverWay, long now) {
        return ((this.mExceptionInfo != null && this.mExceptionInfo.isRecovered()) || (recoverWay() & recoverWay) == 0 || force) ? false : true;
    }

    public ExceptionInfo getExceptionInfo() {
        return this.mExceptionInfo;
    }

    public void report() {
        if (this.mExceptionInfo != null) {
            this.mExceptionInfo.reportException();
        }
    }

    private void reportToDropBox() {
        if (sReportDropBoxEnabled) {
            long startTime = SystemClock.uptimeMillis();
            this.mService.addToDropBox(getReason(), getDropBoxData());
            VLog.d(SystemAutoRecoverService.TAG, "reportToDropBox took " + (SystemClock.uptimeMillis() - startTime) + " ms");
        }
    }

    public boolean needReconfirm() {
        return false;
    }

    public int getCheckingSource() {
        return this.mCheckingSource;
    }

    protected ColorSpaceStatus checkWindowColorSpace() {
        if (this.mWin != null) {
            if (!this.mWin.isVisibleForPublic()) {
                VLog.d(SystemAutoRecoverService.TAG, this.mWin + " is not visible");
                return null;
            }
            if (hasSecureFlag()) {
                VLog.d(SystemAutoRecoverService.TAG, this.mWin + " has secure flag, ignore checking!");
                return null;
            }
            if (this.mService.isPasswordMode()) {
                VLog.d(SystemAutoRecoverService.TAG, "Password mode! Ignore checking!");
                return null;
            }
        }
        long startTime = SystemClock.uptimeMillis();
        Bitmap bitmap = null;
        if (this.mIsOpaque) {
            bitmap = takeScreenShot(this.mDisplayId);
        } else if (this.mWin != null) {
            bitmap = takeLayerScreenShot(this.mWin);
        }
        if (bitmap == null) {
            VLog.d(SystemAutoRecoverService.TAG, "Failed to wrap bitmap from screen shot");
            return null;
        }
        if (VivoPolicyUtil.IS_LOG_OPEN) {
            VLog.d(SystemAutoRecoverService.TAG, "Take screenshot cost " + (SystemClock.uptimeMillis() - startTime) + " mills");
        }
        long startTime2 = SystemClock.uptimeMillis();
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        if (VivoPolicyUtil.IS_LOG_OPEN) {
            VLog.d(SystemAutoRecoverService.TAG, "Screenshot bitmap width = " + width + " height = " + height);
        }
        if (width <= 1 || height <= 1) {
            VLog.d(SystemAutoRecoverService.TAG, "Ignore invalid bitmap size!");
            return null;
        }
        Trace.traceBegin(32L, "checkColorSpace");
        try {
            ColorSpaceStatus colorSpaceStatus = ColorSpaceChecker.checkBitmap(bitmap, this.mIsOpaque);
            boolean isInvalidColorSpace = colorSpaceStatus.mColorSpaceResult != 0;
            Trace.traceEnd(32L);
            if (VivoPolicyUtil.IS_LOG_OPEN) {
                VLog.d(SystemAutoRecoverService.TAG, "Check color space cost " + (SystemClock.uptimeMillis() - startTime2) + " mills");
                VLog.d(SystemAutoRecoverService.TAG, (this.mWin != null ? this.mWin : "Screen") + " is" + (isInvalidColorSpace ? "" : " not") + (this.mIsOpaque ? " black" : " transparent"));
            }
            if (ColorSpaceChecker.sDebugScreenshot) {
                debugScreenShot(bitmap, isInvalidColorSpace, this.mIsOpaque);
            }
            bitmap.recycle();
            return colorSpaceStatus;
        } catch (Exception e) {
            VLog.d(SystemAutoRecoverService.TAG, "checkBitmap cause exception: " + e);
            return null;
        }
    }

    private boolean hasSecureFlag() {
        return (this.mWin == null || (this.mWin.getAttrs().flags & 8192) == 0) ? false : true;
    }

    private Bitmap takeScreenShot(int displayId) {
        try {
            Display display = this.mService.getDisplay(displayId);
            if (display != null) {
                DisplayMetrics displayMetrics = new DisplayMetrics();
                display.getRealMetrics(displayMetrics);
                int rotation = display.getRotation();
                Rect outRect = new Rect(0, 0, displayMetrics.widthPixels, displayMetrics.heightPixels);
                Rect stableInset = new Rect();
                this.mService.getStableInsets(displayId, stableInset);
                outRect.set(outRect.left + stableInset.left, outRect.top + stableInset.top, outRect.right - stableInset.right, outRect.bottom - stableInset.bottom);
                VLog.d(SystemAutoRecoverService.TAG, "takeScreenShot outRect = " + outRect + " rotation = " + rotation);
                convertCropForSurfaceFlinger(outRect, rotation, outRect.width(), outRect.height());
                DisplayAddress.Physical physicalAddress = display.getAddress();
                IBinder displayToken = DisplayControl.getPhysicalDisplayToken(physicalAddress.getPhysicalDisplayId());
                if (displayToken == null) {
                    VLog.e(SystemAutoRecoverService.TAG, "Display token is null.");
                    return null;
                }
                ScreenCapture.DisplayCaptureArgs captureArgs = new ScreenCapture.DisplayCaptureArgs.Builder(displayToken).setSourceCrop(outRect).setSize(outRect.width(), outRect.height()).build();
                ScreenCapture.ScreenshotHardwareBuffer screenshotBuffer = ScreenCapture.captureDisplay(captureArgs);
                Bitmap screenshot = screenshotBuffer == null ? null : screenshotBuffer.asBitmap();
                if (screenshot != null) {
                    if (screenshot.getConfig() != Bitmap.Config.ARGB_8888) {
                        return screenshot.copy(Bitmap.Config.ARGB_8888, true);
                    }
                    return screenshot;
                }
                return null;
            }
            return null;
        } catch (Exception e) {
            VLog.d(SystemAutoRecoverService.TAG, "takeScreenShot cause exception: " + e);
            return null;
        }
    }

    private void getStableRect(Rect outRect, int displayId, int rotation) {
        try {
            Rect stableInset = new Rect();
            this.mService.getStableInsets(displayId, stableInset);
            outRect.set(outRect.left + stableInset.left, outRect.top + stableInset.top, outRect.right - stableInset.right, outRect.bottom - stableInset.bottom);
            VLog.d(SystemAutoRecoverService.TAG, "getStableRect outRect = " + outRect + " stableInset = " + stableInset + " rotation = " + rotation + " displayId = " + displayId);
        } catch (RemoteException e) {
            VLog.d(SystemAutoRecoverService.TAG, "getStableInsets cause exception:" + e);
        }
    }

    private static void convertCropForSurfaceFlinger(Rect crop, int rot, int dw, int dh) {
        if (rot == 1) {
            crop.offsetTo(crop.left, 0);
            return;
        }
        if (rot == 2) {
            int tmp = crop.top;
            crop.top = dh - crop.bottom;
            crop.bottom = dh - tmp;
            int tmp2 = crop.right;
            crop.right = dw - crop.left;
            crop.left = dw - tmp2;
        }
    }

    private Bitmap takeLayerScreenShot(WindowState windowState) {
        int displayId;
        Display display;
        Rect bounds = windowState.getBounds();
        bounds.offsetTo(0, 0);
        int width = windowState.getFrameForPublic().right - windowState.getFrameForPublic().left;
        int height = windowState.getFrameForPublic().bottom - windowState.getFrameForPublic().top;
        bounds.set(0, 0, width, height);
        if (isActivity() && (display = this.mService.getDisplay((displayId = windowState.getDisplayIdForPublic()))) != null) {
            getStableRect(bounds, displayId, display.getRotation());
        }
        if (VivoPolicyUtil.IS_LOG_OPEN) {
            VLog.d(SystemAutoRecoverService.TAG, windowState + " bounds = " + bounds);
        }
        if (bounds.width() <= 0 || bounds.height() <= 0) {
            VLog.d(SystemAutoRecoverService.TAG, "Invalid bounds size bounds = " + bounds);
            return null;
        }
        if (windowState.getSurfaceControl() != null) {
            ScreenCapture.ScreenshotHardwareBuffer windowBuffer = this.mService.captureLayers(windowState.getSurfaceControl(), bounds, sScreenShotScale);
            if (windowBuffer != null) {
                Bitmap bitmap = Bitmap.wrapHardwareBuffer(windowBuffer.getHardwareBuffer(), windowBuffer.getColorSpace());
                if (bitmap != null) {
                    int bitmapWidth = bitmap.getWidth();
                    int bitmapHeight = bitmap.getHeight();
                    if (bitmapWidth > bounds.width() || bitmapHeight > bounds.height()) {
                        VLog.d(SystemAutoRecoverService.TAG, "layer bitmap is large than window bounds, maybe something wrong!");
                        return null;
                    }
                    if (bitmap.getConfig() != Bitmap.Config.ARGB_8888) {
                        return bitmap.copy(Bitmap.Config.ARGB_8888, true);
                    }
                    return bitmap;
                }
            } else {
                VLog.d(SystemAutoRecoverService.TAG, "Failed to screenshot window: captureLayers got null");
            }
        } else {
            VLog.d(SystemAutoRecoverService.TAG, "Failed to screenshot window: getSurfaceControl() got null");
        }
        return null;
    }

    private void debugScreenShot(Bitmap bitmap, boolean invalid, boolean opaque) {
        if (bitmap == null) {
            return;
        }
        try {
            StringBuilder tmpStringBuilder = new StringBuilder(128);
            if (invalid) {
                if (opaque) {
                    tmpStringBuilder.append("BlackScreen");
                } else {
                    tmpStringBuilder.append("TransparentWindow");
                }
                tmpStringBuilder.append("_");
            }
            tmpStringBuilder.append(getExceptionSource());
            tmpStringBuilder.append("_");
            Date stamp = new Date(System.currentTimeMillis());
            tmpStringBuilder.append(new SimpleDateFormat("yyyyMMdd-HHmmss").format(stamp));
            String tmpString = tmpStringBuilder.toString().replace("/", "_").replace(VivoWmsFoldUiUtil.COLON_SEPARATOR, "_").replace(" ", "").replace("{", "").replace("}", "");
            String[] splits = tmpString.split("_");
            ArrayList<String> splitArray = new ArrayList<>();
            for (String subString : splits) {
                if (!splitArray.contains(subString)) {
                    splitArray.add(subString);
                }
            }
            StringBuilder fileName = new StringBuilder(128);
            for (int i = 0; i < splitArray.size(); i++) {
                fileName.append(splitArray.get(i));
                if (i != splitArray.size() - 1) {
                    fileName.append("_");
                } else {
                    fileName.append(".png");
                }
            }
            ColorSpaceChecker.debugScreenShot(fileName.toString(), bitmap);
        } catch (Exception e) {
            VLog.d(SystemAutoRecoverService.TAG, "debugScreenShot cause exception : " + e);
        }
    }

    protected String windowRectToString() {
        if (this.mWin != null) {
            return this.mWin.getFrameForPublic().toShortString();
        }
        return "";
    }

    protected String windowTypeToString() {
        if (this.mWin != null) {
            return ViewDebug.intToString(WindowManager.LayoutParams.class, "type", this.mWin.getAttrs().type);
        }
        return "";
    }

    protected String getMonkeyStatus() {
        return String.valueOf(this.mService.isUserAMonkey());
    }

    protected String getIncallStatus() {
        return String.valueOf(this.mService.isIncall());
    }

    protected String getDropBoxData() {
        StringBuilder sb = new StringBuilder(1024);
        appendDropBoxHeader(sb);
        appendDropBoxContent(sb);
        return sb.toString();
    }

    protected void appendDropBoxHeader(StringBuilder sb) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
        Date timestamp = new Date();
        String vivoVersion = SystemProperties.get("ro.build.version.bbk", "Unavailable");
        sb.append("\n");
        sb.append("Time: ").append(sdf.format(timestamp)).append("\n");
        sb.append("Softversion: ").append(vivoVersion).append("\n");
        sb.append("Process: ").append(getExceptionPackage()).append("\n");
        sb.append("Exception Source: ").append(getExceptionSource()).append("\n");
        sb.append("Reason: ").append(getReason()).append("\n");
        sb.append("\n");
    }

    public void appendStackTrace(StringBuilder sb) {
        StringBuilder sb2;
        File tracesDir = new File("/data/anr");
        File tracesFile = null;
        try {
            try {
                tracesFile = File.createTempFile(getReason(), null, tracesDir);
                dumpJavaTracesTombstoned(getExceptionPid(), tracesFile.getAbsolutePath());
                int maxDataFileSize = 196608 - sb.length();
                sb.append(FileUtils.readTextFile(tracesFile, maxDataFileSize, "\n\n[[TRUNCATED]]"));
                if (tracesFile != null) {
                    try {
                        tracesFile.delete();
                    } catch (Exception e) {
                        e = e;
                        sb2 = new StringBuilder();
                        VLog.d(SystemAutoRecoverService.TAG, sb2.append("delete traces cause exception:").append(e).toString());
                    }
                }
            } catch (Exception e2) {
                VLog.d(SystemAutoRecoverService.TAG, "appendStackTrace cause exception:" + e2);
                if (tracesFile != null) {
                    try {
                        tracesFile.delete();
                    } catch (Exception e3) {
                        e = e3;
                        sb2 = new StringBuilder();
                        VLog.d(SystemAutoRecoverService.TAG, sb2.append("delete traces cause exception:").append(e).toString());
                    }
                }
            }
        } catch (Throwable th) {
            if (tracesFile != null) {
                try {
                    tracesFile.delete();
                } catch (Exception e4) {
                    VLog.d(SystemAutoRecoverService.TAG, "delete traces cause exception:" + e4);
                }
            }
            throw th;
        }
    }

    public static void dumpJavaTracesTombstoned(int pid, String fileName) {
        boolean javaSuccess = Debug.dumpJavaBacktraceToFileTimeout(pid, fileName, 10);
        if (javaSuccess) {
            try {
                long size = new File(fileName).length();
                if (size < 100) {
                    VLog.w(SystemAutoRecoverService.TAG, "Successfully created Java ANR file is empty!");
                }
            } catch (Exception e) {
                VLog.w(SystemAutoRecoverService.TAG, "Unable to get ANR file size", e);
            }
        }
    }

    public void appendDumpsysActivity(String activity, StringBuilder sb) {
        StringBuilder sb2;
        File dumpDir = new File("/data/anr");
        File dumpFile = null;
        try {
            try {
                dumpFile = File.createTempFile(getReason(), null, dumpDir);
                FileUtils.setPermissions(dumpFile.getPath(), 438, -1, -1);
                String dumpsysActivity = "Gspc1F1qZ/qUbGf8BrWYrtzTbpAEv0H6n1AWTyO/QT5jR42+YqhK6oSVbV60I79ckQxXLwTMp74T+bsaC/KVSNsWqcZmi110se/Y5m5GbX4ZVhKT6dkFO+VQbaRSGW+lhtEJOr0O1rifR74u0FsjnOdnpHQ5ECje9cSyEKah3/QN7L++CXbmkfTAsE35Z6yrd3rlxevvCS9Jm7h3lOJlSsuC6zb2mcriiuQ+Ze8WUgs8QkxrAx4ISsMNbqJt/E26zWzWGIDM2PAY3yT0U/B48Jd6fHOltupDgzm5Y6jmgE3IjLHRphkaOWJWxWTEk2IJg3NPifeLv+qf4ASQSbUQlw==?" + activity + "?" + dumpFile.getAbsolutePath();
                this.mService.runShellCommand(dumpsysActivity);
                int maxDataFileSize = 196608 - sb.length();
                sb.append(FileUtils.readTextFile(dumpFile, maxDataFileSize, "\n\n[[TRUNCATED]]"));
                if (dumpFile != null) {
                    try {
                        dumpFile.delete();
                    } catch (Exception e) {
                        e = e;
                        sb2 = new StringBuilder();
                        VLog.d(SystemAutoRecoverService.TAG, sb2.append("delete dump file cause exception: ").append(e).toString());
                    }
                }
            } catch (Throwable th) {
                if (dumpFile != null) {
                    try {
                        dumpFile.delete();
                    } catch (Exception e2) {
                        VLog.d(SystemAutoRecoverService.TAG, "delete dump file cause exception: " + e2);
                    }
                }
                throw th;
            }
        } catch (Exception e3) {
            VLog.d(SystemAutoRecoverService.TAG, "appendDumpsysActivity cause exception: " + e3);
            if (dumpFile != null) {
                try {
                    dumpFile.delete();
                } catch (Exception e4) {
                    e = e4;
                    sb2 = new StringBuilder();
                    VLog.d(SystemAutoRecoverService.TAG, sb2.append("delete dump file cause exception: ").append(e).toString());
                }
            }
        }
    }

    public static void dump(String prefix, PrintWriter pw) {
        pw.println(prefix + "InvalidWindowConfig");
        String prefix2 = prefix + "    ";
        pw.println(prefix2 + "sScreenShotScale = " + sScreenShotScale);
        pw.println(prefix2 + "sReportDropBoxEnabled = " + sReportDropBoxEnabled);
        pw.println(prefix2 + "sTryRecoverBySimulateBackKey = " + sTryRecoverBySimulateBackKey);
    }

    public String toString() {
        return "InvalidWindowRecord{ mSequence=" + this.mSequence + ", mExceptionInfo=" + this.mExceptionInfo + '}';
    }
}
