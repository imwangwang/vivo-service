package com.android.server.wm;

import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Point;
import android.graphics.Rect;
import android.os.FtBuild;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.util.FtDeviceInfo;
import android.util.VivoFreeformUtil;
import android.view.InputDevice;
import android.view.InsetsSource;
import android.view.InsetsState;
import android.view.SurfaceControl;
import android.window.ScreenCapture;
import com.vivo.services.proxcali.GameSdkInfoListener;
import com.vivo.services.vivo4dgamevibrator.Vivo4DGameVibratorService;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFreeformUtils {
    public static final String AUTHORIZED_LOGIN_FREEFORM = "freeform_jump_enable";
    public static final String DISABLE_SMALL_WINDOW = "disable_small_window";
    public static final int FREEFORM_ADDED = 110;
    public static final float FREEFORM_EXTRA_RATIO_FOLD = 1.6f;
    public static final float FREEFORM_EXTRA_RATIO_PAD = 1.4f;
    public static final int FREEFORM_REMOVED = 111;
    public static final int FREEFORM_REMOVE_TIMEOUT = 5000;
    public static final int FREEFORM_REMOVE_TIMEOUT_MESSAGE = 103;
    public static final int FREEFORM_TASK_MINIMIZED = 107;
    public static final int FREEFORM_TASK_UNMINIMIZED = 108;
    public static final int FREEFORM_TRANSACTION_ENTERING = 106;
    public static final int FREEFORM_TRANSACTION_EXITING = 104;
    public static final int FREEFORM_UPDATE_MINIMIZE_ICON_VISIBILITY = 112;
    static final int FREEZING_SCREEN_FOR_MULTIWINDOW_TIMEOUT = 1000;
    static final int FREEZING_SCREEN_FOR_MULTIWINDOW_TIMEOUT_MSG = 108;
    public static final int GET_MAX_FREEFORM_NUM = 109;
    private static final String KEY_TASK_BAR_HEIGHT = "pref_task_bar_height";
    private static final String KEY_TASK_BAR_VISIBLE_FOR_OTHERS = "pref_task_bar_visible_for_others";
    public static final int RESIZE_TASK_FOR_FREEFORM = 105;
    public static final String SCREEN_ORIENTATION = "screen_orientation";
    public static final String SPECIAL_LANDSCAPE_ACTIVITY_FREEFORM = "com.qiyi.video.pad/org.iqiyi.video.activity.PlayerActivity";
    public static final String SYSTEM_SHARE_FREEFORM = "freeform_share_enable";
    public static final String VIVO_FREEFORM_IME_SETTINGS_STATE = "ime_freeform";
    static final String VIVO_FREEFORM_INPUT_POS = "game_show_ime_pos";
    static final String VIVO_FREEFORM_SETTINGS_STATE = "smartmultiwindow_freeform";
    public static final String VIVO_SETTINGS_FREEFORM_DRAG_RESIZE_GUIDE_IS_DISABLED = "freeform_drag_resize_guide_is_disabled";
    public static final String VIVO_SETTINGS_FREEFORM_DRAG_RESIZE_TIMES = "drag_resize_times";
    public static final String VIVO_SETTINGS_FREEFORM_RESIZED_IN_CURRENT_ROTATION = "freeform_resized_in_current_rotation";
    public static final String VIVO_SETTINGS_IME_FREEFORM_REMIND_TIME = "ime_noti_time";
    public static final String VIVO_SETTINGS_IN_FREEFORM_TRANSIT = "in_freeform_transit";
    public static final String VIVO_SETTINGS_NOT_SUPPORT_ACTIVITY = "not_support_freeform_activity";
    public static final int XFLIP_SECONDARY_DISPLAY_ID = 1;
    public static final float ratioFreeformLandscape = 0.6926f;
    public static final float ratioFreeformPortrait = 1.924f;
    public static boolean sIsVosProduct = "vos".equals(FtBuild.getOsName());
    public static final boolean sIsPadDevice = FtDeviceInfo.getDeviceType().equals("tablet");
    public static final boolean isXFlipDev = "flip".equals(FtDeviceInfo.getDeviceType());
    public static boolean isFreeformDragResizeGuideDisabled = false;
    public static final List<String> AUTHORIZED_LOGIN_SDK_UI = new ArrayList(Arrays.asList("com.tencent.mm/.plugin.webview.ui.tools.SDKOAuthAppDataUI", "com.tencent.mm/.plugin.webview.ui.tools.SDKOAuthUI", "com.tencent.mm/.plugin.webview.ui.tools.SDKOAuthOtherUI", "com.tencent.mm/.plugin.account.ui.SimpleLoginUI"));
    public static final Set<String> FreeFormCallbackWithSystemUidSet = new HashSet(Arrays.asList("com.vivo.smartmultiwindow", "com.vivo.upslide", "com.vivo.daemonService", "com.bbk.launcher2", "com.android.systemui"));
    public static final List<String> SPECIAL_NOT_LANDSCAPE_ACTIVITY_FREEFORM = new ArrayList(Arrays.asList("com.qiyi.video.pad/org.qiyi.android.video.MainActivity", "com.tencent.qqlive/.ona.offline.client.group.DownloadGroupActivity", "com.mxtech.videoplayer.ad/.OnlineActivityMediaList", "com.mxtech.videoplayer.ad/.ActivityMediaList", "com.mxtech.videoplayer.ad/com.mxtech.videoplayer.pro.ActivityMediaList", "com.google.android.youtube/com.google.android.apps.youtube.app.watchwhile.WatchWhileActivity"));
    public static final List<String> NEED_SKIP_RESIZE_TASK_LIST = new ArrayList(Arrays.asList("com.youku.phone/com.youku.android.smallvideo.entry.SmallVideoLandingActivity", "com.youku.phone/com.youku.hotspot.activity.HotSpotActivity", "com.youku.phone/com.youku.ui.activity.DetailActivity", "com.netease.edu.ucmooc/.search.activity.SearchActivity", "com.taobao.idlefish/com.idlefish.flutterbridge.flutterboost.boost.FishFlutterBoostActivity", "com.taobao.idlefish/com.idlefish.flutterbridge.flutterboost.boost.FishFlutterBoostTransparencyActivity", "com.sankuai.meituan/com.sankuai.xm.imui.session.SessionActivity"));
    public static final List<String> SPECIAL_ACTIVITY_FOR_KEEP_MINI_FREEFORM = new ArrayList(Arrays.asList("com.vivo.sdkplugin/.core.compunctions.activity.UnionActivity", "com.android.permissioncontroller/.permission.ui.GrantPermissionsActivity"));
    public static final List<String> SPECIAL_ACTIVITY_MOVE_TO_FRONT_FROM_ICON_FREEFORM = new ArrayList(Arrays.asList("com.ss.android.article.news/.activity.MainActivity", "com.ss.android.article.news/com.ss.android.ugc.detail.refactor.ui.TikTokActivity", "com.netflix.mediaclient/.ui.player.PlayerActivity", "com.tencent.qqlive/.ona.activity.VideoDetailActivity"));
    public static final List<String> SPECIAL_ACTIVITY_FOR_SHOW_GUIDE_FREEFORM = new ArrayList(Arrays.asList("com.android.permissioncontroller/.permission.ui.GrantPermissionsActivity", "com.tencent.qqlive/.modules.vb.loginbusiness.VBLoginVDlgPortraitActivity"));
    public static final List<String> NEED_TRANSIT_WHEN_TOGGLE_FREEFORM_FOR_SPECIAL = new ArrayList(Arrays.asList("com.android.settings/com.vivo.settings.secret.ConfirmSecretPinNoTitle", "com.vivo.videoeditor/.videotrim.activity.VideoTrimActivity"));
    private static final float sRomVersion = FtBuild.getRomVersion();
    public static String sProductName = FtBuild.getProductName();
    public static final List<String> LIST_NEED_NOT_CROP_CORNER_ACTIVITY_FREEFORM = new ArrayList(Arrays.asList("com.netflix.mediaclient/.ui.player.PlayerActivity", "com.graymatrix.did/com.zee5.MainActivity"));
    public static final List<String> SPECIAL_AUTHORIZED_ACTIVITY_NEED_REMOVE_TASK = new ArrayList(Arrays.asList("com.tencent.mobileqq/com.tencent.open.agent.PublicFragmentActivityForOpenSDK", "com.tencent.mm/.plugin.webview.ui.tools.SDKOAuthUI", "com.tencent.mobileqq/.activity.LoginActivity"));
    public static final List<String> SPECIAL_AUTHORIZED_CALLING_PACKAGENAME_NEED_REMOVE_TASK = new ArrayList(Arrays.asList("com.tencent.jkchess", PivotConstant.PKG_KING_HONOR, "com.tencent.tmgp.cod", GameSdkInfoListener.GAME_PUBG_PKG, "com.tencent.tmgp.cf", "com.tencent.lolm", Vivo4DGameVibratorService.EXCLUDE_AWI_SUPPORT_QQ_SPEED_PKG, "com.tencent.tmgp.qqx5"));
    private static boolean isFoldDev = "foldable".equals(FtDeviceInfo.getDeviceType());
    private static final float mRomVersion = FtBuild.getRomVersion();
    private static final String TAG = VivoFreeformUtils.class.getSimpleName();
    private static final List<String> SPECIAL_NOT_DO_ORIENTATION_CHANGE_ANIMATION_WHEN_ENTERING_FREEFORM = new ArrayList(Arrays.asList("com.youku.phone/com.youku.hotspot.activity.HotSpotActivity", "com.youku.phone/com.youku.android.smallvideo.entry.SmallVideoNoTranslucentActivity"));

    public static boolean isRom13() {
        return FtBuild.getRomVersion() >= 13.0f;
    }

    public static boolean isSpecailProductName() {
        return sIsVosProduct && sRomVersion >= 5.0f && (sProductName.startsWith("PD2327") || sProductName.startsWith("PD2281") || sProductName.startsWith("PD2226") || sProductName.startsWith("PD2317") || sProductName.startsWith("PD2365"));
    }

    public static boolean isFoldDev() {
        return isFoldDev;
    }

    public static boolean isFos14() {
        return sIsVosProduct && mRomVersion >= 5.0f;
    }

    public static boolean isFos15() {
        return sIsVosProduct && mRomVersion >= 6.0f;
    }

    public static boolean notSupportMultiVisibleFreeform(TaskDisplayArea taskDisplayArea) {
        boolean isFoldSecondary = isFoldDev() && "local:secondary".equals(taskDisplayArea.mDisplayContent.getDisplayInfo().uniqueId);
        boolean isPhone = (isFoldDev() || sIsPadDevice) ? false : true;
        return isFoldSecondary || isPhone;
    }

    public static Rect getMinimizeFreeFormIconRect(WindowManagerService wms) throws Resources.NotFoundException {
        Point iconPosition = null;
        if (wms.getVivoInjectInstance() != null) {
            iconPosition = wms.getVivoInjectInstance().getMinimizeFreeFormIconPos();
        }
        int minIconSize = wms.mContext.getResources().getDimensionPixelSize(51118288);
        Rect adjustIconRect = new Rect(iconPosition.x - dp2px(10.0f), iconPosition.y - dp2px(10.0f), iconPosition.x + minIconSize + dp2px(10.0f), iconPosition.y + minIconSize + dp2px(10.0f));
        VSlog.d(TAG, "getMinimizeFreeFormIconRect " + adjustIconRect);
        return adjustIconRect;
    }

    public static int dp2px(float dp) {
        float density = Resources.getSystem().getDisplayMetrics().density;
        return (int) ((dp * density) + 0.5f);
    }

    public static int px2dp(float px) {
        float density = Resources.getSystem().getDisplayMetrics().density;
        return (int) ((px / density) + 0.5f);
    }

    public static boolean isSpecialActivityNotDoAnim(String activity) {
        return SPECIAL_NOT_DO_ORIENTATION_CHANGE_ANIMATION_WHEN_ENTERING_FREEFORM.contains(activity);
    }

    public static void postWmsRunLocked(Runnable r, WindowManagerService wms) {
        wms.getHandler().post(new WmsRunnable(r, wms));
    }

    static class WmsRunnable implements Runnable {
        final Runnable runnable;
        final WindowManagerService wms;

        WmsRunnable(Runnable r, WindowManagerService service) {
            this.runnable = r;
            this.wms = service;
        }

        @Override // java.lang.Runnable
        public void run() {
            WindowManagerGlobalLock windowManagerGlobalLock = this.wms.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    if (this.runnable != null) {
                        this.runnable.run();
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        }
    }

    public static boolean inLand(int orientation) {
        if (orientation == 0 || orientation == 6 || orientation == 8 || orientation == 11) {
            return true;
        }
        return false;
    }

    public static float updateFreeformScale(WindowManagerService wms, VivoFreeformGesturesPointerEventListener pointerEventListener, Rect outBounds, Rect bound, boolean unFoldableState, ActivityRecord activity, boolean record, boolean outCall) {
        int displayWidth;
        boolean unFoldable = unFoldableState;
        if (isFoldDev()) {
            Point displaySize = new Point();
            wms.mContext.getDisplayNoVerify().getRealSize(displaySize);
            displayWidth = Math.min(displaySize.x, displaySize.y);
            if (outCall) {
                unFoldable = !"local:secondary".equals(wms.mContext.getDisplay().getUniqueId());
            }
        } else {
            DisplayMetrics displayMetrics = wms.mContext.getResources().getDisplayMetrics();
            displayWidth = Math.min(displayMetrics.widthPixels, displayMetrics.heightPixels);
        }
        int width = outBounds.width();
        int height = outBounds.height();
        float finalScale = 1.0f;
        boolean isLandscapeMode = isLandscapeFreeformMode(activity);
        if (displayWidth != 0) {
            finalScale = (!isLandscapeMode || outCall) ? (width * 1.0f) / displayWidth : (height * 1.0f) / displayWidth;
        }
        if (finalScale > 0.001f && finalScale < 1.0f) {
            if (isFoldDev() && unFoldable) {
                finalScale *= 1.6f;
            } else if (sIsPadDevice) {
                finalScale *= 1.4f;
            }
        }
        VSlog.d(TAG, "[updateFreeformScale] finalScale: " + finalScale + ", outBounds: " + outBounds + ", displayWidth: " + displayWidth + ", unFoldable: " + unFoldable + ", bound: " + bound + ", isLandscapeMode: " + isLandscapeMode + ", activity: " + activity);
        if ((!sIsPadDevice && !unFoldable && finalScale > 1.0f) || finalScale < 0.001f) {
            finalScale = 1.0f;
        }
        if (bound.isEmpty() || outCall) {
            int scaledWidth = (int) ((width / finalScale) + 0.5f);
            int scaledHeight = (int) ((height / finalScale) + 0.5f);
            outBounds.set(outBounds.left, outBounds.top, outBounds.left + scaledWidth, outBounds.top + scaledHeight);
        } else {
            outBounds.set(outBounds.left, outBounds.top, outBounds.left + bound.width(), outBounds.top + bound.height());
        }
        wms.setPendingFreeformScale(finalScale);
        updateScaleToApp(finalScale, wms);
        VSlog.d(TAG, "Scaled bounds:" + outBounds);
        return finalScale;
    }

    public static void updateScaleToApp(float newScale, WindowManagerService wms) {
        try {
            Settings.System.putFloatForUser(wms.mContext.getContentResolver(), "drag_resize_scale", newScale, wms.mCurrentUserId);
            VSlog.d(TAG, "updateScaleToApp newScale:" + newScale);
        } catch (Exception e) {
            VSlog.e(TAG, "updateScaleToApp e:" + e.getMessage());
        }
    }

    public static boolean isLandscapeFreeformMode(ActivityRecord activity) {
        return (activity == null || activity.getDisplayArea() == null || !activity.getDisplayArea().isVivoLandscapeFreeformMode(activity.getTask())) ? false : true;
    }

    public static void scaleToDisplayBounds(Rect frame, float scale) {
        int heightScaledBack = (int) ((frame.height() * scale) + 0.5f);
        int widthScaledBack = (int) ((frame.width() * scale) + 0.5f);
        frame.set(frame.left, frame.top, frame.left + widthScaledBack, frame.top + heightScaledBack);
    }

    public static void scaleToTaskBounds(Rect frame, float scale) {
        int scaledHeightToReal = (int) ((frame.height() / scale) + 0.5f);
        int scaledWidthToReal = (int) ((frame.width() / scale) + 0.5f);
        frame.set(frame.left, frame.top, frame.left + scaledWidthToReal, frame.top + scaledHeightToReal);
    }

    public static ScreenCapture.ScreenshotHardwareBuffer createFreeFormSnapshotBuffer(SurfaceControl target, Rect bounds, float frameScale) {
        Rect cropBounds = null;
        if (bounds != null) {
            cropBounds = new Rect(bounds);
            cropBounds.offsetTo(0, 0);
        }
        ScreenCapture.LayerCaptureArgs captureArgs = new ScreenCapture.LayerCaptureArgs.Builder(target).setSourceCrop(cropBounds).setCaptureSecureLayers(true).setAllowProtected(true).setFrameScale(frameScale).build();
        return ScreenCapture.captureLayers(captureArgs);
    }

    public static Task getTopFullScreenTask(ActivityTaskManagerService atms) {
        TaskDisplayArea taskDisplayArea = atms.mRootWindowContainer.getDefaultTaskDisplayArea();
        for (int index = taskDisplayArea.getChildCount() - 1; index >= 0; index--) {
            Task task = taskDisplayArea.getChildAt(index).asTask();
            if (task != null && !task.inVivoFreeformWindowingMode() && !task.inFreeformWindowingMode() && !task.inSplitScreenWindowingMode() && !task.inPinnedWindowingMode()) {
                return task;
            }
        }
        return null;
    }

    public static Task getTopVisibleTaskExFreeform(ActivityTaskManagerService atms) {
        TaskDisplayArea taskDisplayArea = atms.mRootWindowContainer.getDefaultTaskDisplayArea();
        for (int index = taskDisplayArea.getChildCount() - 1; index >= 0; index--) {
            Task task = taskDisplayArea.getChildAt(index).asTask();
            if (task != null && task.isVisible() && !task.inVivoFreeformWindowingMode() && !task.inFreeformWindowingMode() && !task.inPinnedWindowingMode()) {
                return task;
            }
        }
        return null;
    }

    public static void changeFocusToVisibleTaskExFreeform(ActivityTaskManagerService atms) {
        Task task = getTopVisibleTaskExFreeform(atms);
        if (task != null) {
            VSlog.d(TAG, "change focus to visible task : " + task);
            atms.setFocusedTask(task.mTaskId, task.getTopVisibleActivity());
            atms.mWindowManager.updateFocusedWindowLocked(0, true);
        }
    }

    public static boolean isFreeformMiniLauncherActivity(ActivityRecord activity) {
        Task task = activity != null ? activity.getRootTask() : null;
        String packageName = task != null ? task.getBasePackageName() : "";
        return "com.vivo.smartmultiwindow".equals(packageName) && activity.mActivityComponent != null && VivoFreeformUtil.isFreeformMiniLauncherActivity(activity.mActivityComponent.getClassName());
    }

    public static boolean checkIfIsImeTarget(WindowState freeformWindow, WindowManagerService service) {
        WindowState imeTarget;
        InputTarget imeInputTarget = service.getDefaultDisplayContentLocked().getImeInputTarget();
        if (imeInputTarget == null || imeInputTarget.getWindowState() == null) {
            imeTarget = null;
        } else {
            imeTarget = imeInputTarget.getWindowState();
        }
        Task imeTargetTask = imeTarget != null ? imeTarget.getRootTask() : null;
        boolean isImeTarget = freeformWindow != null && freeformWindow.getRootTask() == imeTargetTask;
        WindowState imeWin = service.mRoot.getCurrentInputMethodWindow();
        if (!isImeTarget || imeWin == null || !imeWin.isVisibleNow() || hasFullPhysicalKeyboard()) {
            return false;
        }
        VSlog.w(TAG, "IME showing, forbid freeform scale : " + freeformWindow);
        return true;
    }

    private static boolean hasFullPhysicalKeyboard() {
        int[] devices = InputDevice.getDeviceIds();
        for (int j : devices) {
            InputDevice device = InputDevice.getDevice(j);
            if (isFullPhysicalKeyboard(device)) {
                VSlog.d(TAG, "hasFullPhysicalKeyboard: " + device);
                return true;
            }
        }
        return false;
    }

    private static boolean isFullPhysicalKeyboard(InputDevice device) {
        return device != null && !device.isVirtual() && (device.getSources() & 257) == 257 && device.getKeyboardType() == 2;
    }

    public static boolean isNightMode(Configuration configuration) {
        if (configuration == null) {
            return false;
        }
        boolean mode = (configuration.uiMode & 48) == 32;
        VSlog.d(TAG, "isNightMode: " + mode);
        return mode;
    }

    public static boolean isBoundsMatchingLandscapeMode(boolean isLandscapeMode, Rect bounds) {
        boolean isMatching = (isLandscapeMode && bounds.width() > bounds.height()) || (!isLandscapeMode && bounds.width() < bounds.height());
        VSlog.d(TAG, "isBoundsMatchingLandscapeMode:" + isMatching + ", isLandscapeMode=" + isLandscapeMode + ", bounds=" + bounds);
        return isMatching;
    }

    static boolean hasImeInsets(InsetsState state) {
        if (state == null) {
            return false;
        }
        InsetsSource imeSource = state.peekSource(InsetsSource.ID_IME);
        InsetsSource secImeSource = state.peekSource(InsetsSource.ID_SEC_IME);
        if (imeSource == null && secImeSource == null) {
            return false;
        }
        if ((imeSource == null || !imeSource.isVisible()) && (secImeSource == null || !secImeSource.isVisible())) {
            return false;
        }
        if (imeSource != null && imeSource.getFrame().isEmpty() && secImeSource != null && secImeSource.getFrame().isEmpty()) {
            return false;
        }
        return true;
    }
}
