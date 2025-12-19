package com.android.server.wm;

import android.app.IWallpaperManagerCallback;
import android.app.WallpaperColors;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.hardware.HardwareBuffer;
import android.os.Debug;
import android.os.RemoteException;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.SurfaceControl;
import android.window.ScreenCapture;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import java.util.HashSet;
import java.util.Set;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoMultiLandsUIManager {
    private static final float BACKGROUND_WALLPAPER_BLUR_RADIUS = 25.0f;
    private static final float BACKGROUND_WALLPAPER_BLUR_SCALE = 0.2f;
    private static final String DEF_TAG = "VivoMultiLandsUIManager";
    private String TAG;
    private String mBubbleTipAttachedTaskInfo;
    private Context mContext;
    private VivoMultiLandsWindowService mService;
    private BitmapDrawable mWallpaper;
    private boolean mInSingleToDoubleAnimating = false;
    private final Set<Integer> mTasksHasSplashOrMiddleSnapshot = new HashSet();
    private IWallpaperManagerCallback mWallpaperCallback = new IWallpaperManagerCallback.Stub() { // from class: com.android.server.wm.VivoMultiLandsUIManager.1
        public void onWallpaperChanged() throws RemoteException {
            VSlog.d(VivoMultiLandsUIManager.this.TAG, "onWallpaperChanged.");
            VivoMultiLandsUIManager.this.mService.loadWallpaper();
        }

        public void onWallpaperColorsChanged(WallpaperColors colors, int which, int userId) throws RemoteException {
        }
    };

    public VivoMultiLandsUIManager(Context context, VivoMultiLandsWindowService service) {
        this.TAG = DEF_TAG;
        this.mContext = context;
        this.mService = service;
        this.TAG = "VivoMultiLandsUIManager:" + service.mDisplayID;
    }

    /* JADX WARN: Removed duplicated region for block: B:45:0x00df A[Catch: all -> 0x01a6, Exception -> 0x01a8, TryCatch #7 {Exception -> 0x01a8, blocks: (B:11:0x001e, B:13:0x0058, B:15:0x0060, B:17:0x0068, B:21:0x007a, B:24:0x007f, B:25:0x0092, B:38:0x00c0, B:43:0x00dc, B:41:0x00c5, B:32:0x00a5, B:35:0x00aa, B:45:0x00df, B:62:0x016c, B:69:0x017c, B:71:0x019b, B:47:0x00e5, B:49:0x00fa, B:51:0x0115, B:54:0x0133, B:56:0x0139, B:60:0x014e, B:52:0x0122), top: B:96:0x001e, outer: #1 }] */
    /* JADX WARN: Removed duplicated region for block: B:47:0x00e5 A[Catch: all -> 0x01a6, Exception -> 0x01a8, TryCatch #7 {Exception -> 0x01a8, blocks: (B:11:0x001e, B:13:0x0058, B:15:0x0060, B:17:0x0068, B:21:0x007a, B:24:0x007f, B:25:0x0092, B:38:0x00c0, B:43:0x00dc, B:41:0x00c5, B:32:0x00a5, B:35:0x00aa, B:45:0x00df, B:62:0x016c, B:69:0x017c, B:71:0x019b, B:47:0x00e5, B:49:0x00fa, B:51:0x0115, B:54:0x0133, B:56:0x0139, B:60:0x014e, B:52:0x0122), top: B:96:0x001e, outer: #1 }] */
    /* JADX WARN: Removed duplicated region for block: B:62:0x016c A[Catch: all -> 0x01a6, Exception -> 0x01a8, TRY_LEAVE, TryCatch #7 {Exception -> 0x01a8, blocks: (B:11:0x001e, B:13:0x0058, B:15:0x0060, B:17:0x0068, B:21:0x007a, B:24:0x007f, B:25:0x0092, B:38:0x00c0, B:43:0x00dc, B:41:0x00c5, B:32:0x00a5, B:35:0x00aa, B:45:0x00df, B:62:0x016c, B:69:0x017c, B:71:0x019b, B:47:0x00e5, B:49:0x00fa, B:51:0x0115, B:54:0x0133, B:56:0x0139, B:60:0x014e, B:52:0x0122), top: B:96:0x001e, outer: #1 }] */
    /* JADX WARN: Removed duplicated region for block: B:69:0x017c A[Catch: all -> 0x01a6, Exception -> 0x01a8, TRY_ENTER, TryCatch #7 {Exception -> 0x01a8, blocks: (B:11:0x001e, B:13:0x0058, B:15:0x0060, B:17:0x0068, B:21:0x007a, B:24:0x007f, B:25:0x0092, B:38:0x00c0, B:43:0x00dc, B:41:0x00c5, B:32:0x00a5, B:35:0x00aa, B:45:0x00df, B:62:0x016c, B:69:0x017c, B:71:0x019b, B:47:0x00e5, B:49:0x00fa, B:51:0x0115, B:54:0x0133, B:56:0x0139, B:60:0x014e, B:52:0x0122), top: B:96:0x001e, outer: #1 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void loadWallpaper() {
        /*
            Method dump skipped, instructions count: 484
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoMultiLandsUIManager.loadWallpaper():void");
    }

    public void updateWallpaperIfNeed() {
        if (this.mWallpaper != null) {
            loadWallpaper();
        }
    }

    public BitmapDrawable getWallPaper() {
        return this.mWallpaper;
    }

    public Bitmap getMultiLandsScreenshot(ActivityRecord activityRecord, int navBarWidth, float scale) {
        Rect crop = activityRecord.getBounds();
        crop.offsetTo(0, 0);
        adjustBoundsForNavigation(activityRecord.getDisplayId(), crop, navBarWidth);
        Bitmap bitmap = createSnapshot(activityRecord.getSurfaceControl(), crop, scale);
        return bitmap;
    }

    public Bitmap[] getMultiLandsScreenshots(Task task, int displayId, int navBarWidth, float scale) {
        if (task == null) {
            return new Bitmap[2];
        }
        Bitmap bitmap0 = null;
        Bitmap bitmap1 = null;
        ActivityRecord primary = this.mService.getActvityByPosition(task.topRunningActivity(), 1, 0);
        if (primary != null) {
            Rect crop = primary.getRequestedOverrideBounds();
            crop.offsetTo(0, 0);
            adjustBoundsForNavigation(displayId, crop, navBarWidth);
            bitmap0 = createSnapshot(primary.getSurfaceControl(), crop, scale);
        }
        ActivityRecord secondary = this.mService.getActvityByPosition(task.topRunningActivity(), 2, 0);
        if (secondary != null) {
            Rect crop2 = secondary.getRequestedOverrideBounds();
            crop2.offsetTo(0, 0);
            adjustBoundsForNavigation(displayId, crop2, navBarWidth);
            bitmap1 = createSnapshot(secondary.getSurfaceControl(), crop2, scale);
        }
        return new Bitmap[]{bitmap0, bitmap1};
    }

    public Bitmap getDragFullScreenshots(Task task, int displayId, int navBarWidth, float scale) {
        ActivityRecord fullAr;
        if (task == null || (fullAr = this.mService.getActvityByPosition(task.topRunningActivity(), 5, 0)) == null) {
            return null;
        }
        Rect crop = fullAr.getBounds();
        crop.offsetTo(0, 0);
        adjustBoundsForNavigation(displayId, crop, navBarWidth);
        Bitmap bitmap = createSnapshot(fullAr.getSurfaceControl(), crop, scale);
        return bitmap;
    }

    private void adjustBoundsForNavigation(int displayId, Rect bounds, int navBarWidth) {
        boolean isNavigationVisible = this.mService.isNavigationBarVisible(displayId);
        if (!isNavigationVisible) {
            int backUpNavHeight = this.mService.getNavHeight();
            if (backUpNavHeight > 0) {
                bounds.inset(0, 0, 0, backUpNavHeight);
                return;
            }
            return;
        }
        int navPos = this.mService.getNavigationBarPos(displayId);
        if (navPos == 1) {
            bounds.inset(navBarWidth, 0, 0, 0);
        } else if (navPos == 4) {
            bounds.inset(0, 0, 0, navBarWidth);
        }
    }

    private Bitmap createSnapshot(SurfaceControl sc, Rect crop, float scale) {
        if (crop == null || crop.isEmpty()) {
            return null;
        }
        try {
            ScreenCapture.LayerCaptureArgs.Builder builder = new ScreenCapture.LayerCaptureArgs.Builder(sc).setSourceCrop(crop).setFrameScale(scale).setPixelFormat(4);
            builder.setAllowProtected(true);
            builder.setCaptureSecureLayers(true);
            ScreenCapture.LayerCaptureArgs captureArgs = builder.build();
            ScreenCapture.ScreenshotHardwareBuffer screenshotBuffer = ScreenCapture.captureLayers(captureArgs);
            HardwareBuffer buffer = screenshotBuffer != null ? screenshotBuffer.getHardwareBuffer() : null;
            if (buffer != null && buffer.getWidth() > 1 && buffer.getHeight() > 1) {
                Bitmap bitmap = Bitmap.wrapHardwareBuffer(buffer, screenshotBuffer.getColorSpace()).copy(Bitmap.Config.ARGB_8888, true);
                return bitmap;
            }
            return null;
        } catch (Exception e) {
            VSlog.w(this.TAG, "createTaskSnapshot error", e);
            return null;
        }
    }

    public void setBubbleTipAttachedTask(String bubbleTipAttachedTaskInfo) {
        this.mBubbleTipAttachedTaskInfo = bubbleTipAttachedTaskInfo;
    }

    public boolean isBubbleTipAttached() {
        return this.mBubbleTipAttachedTaskInfo != null;
    }

    public boolean isTaskShowingBubbleTip(String bubbleTipAttachedTaskInfo) {
        if (TextUtils.isEmpty(bubbleTipAttachedTaskInfo)) {
            return false;
        }
        return bubbleTipAttachedTaskInfo.equals(this.mBubbleTipAttachedTaskInfo);
    }

    public void setInSingleToDoubleAnimating(boolean inSingleToDoubleAnimating) {
        this.mInSingleToDoubleAnimating = inSingleToDoubleAnimating;
    }

    public boolean inSingleToDoubleAnimating() {
        return this.mInSingleToDoubleAnimating;
    }

    public void setTasksHasSplashOrMiddleSnapshot(Task task) {
        if (task != null && this.mTasksHasSplashOrMiddleSnapshot.add(Integer.valueOf(task.mTaskId))) {
            VSlog.i(this.TAG, "setTasksHasSplashOrMiddleSnapshot task: " + task + ", caller: " + Debug.getCallers(10));
        }
    }

    public void removeTasksHasSplashOrMiddleSnapshot(Task task) {
        if (task != null && this.mTasksHasSplashOrMiddleSnapshot.remove(Integer.valueOf(task.mTaskId))) {
            VSlog.i(this.TAG, "removeTasksHasSplashOrMiddleSnapshot task: " + task + ", caller: " + Debug.getCallers(10));
        }
    }

    public boolean isTaskHasSplashOrMiddleSnapshot(Task task) {
        if (task == null) {
            return false;
        }
        return this.mTasksHasSplashOrMiddleSnapshot.contains(Integer.valueOf(task.mTaskId));
    }

    public void showAssoTip(int state) {
        int showRemoveAssoTipCount = Settings.Global.getInt(this.mContext.getContentResolver(), "first_guide_remove_association_key", 0);
        int showRestoreAssoTipCount = Settings.Global.getInt(this.mContext.getContentResolver(), "first_guide_restore_association_key", 0);
        if (state == 0 && showRemoveAssoTipCount < 3) {
            Settings.Global.putInt(this.mContext.getContentResolver(), "first_guide_remove_association_key", showRemoveAssoTipCount + 1);
        } else if (state == 1 && showRestoreAssoTipCount < 3) {
            Settings.Global.putInt(this.mContext.getContentResolver(), "first_guide_restore_association_key", showRestoreAssoTipCount + 1);
        }
    }

    public int getMultiLandsBgDimColor(String packageName, boolean isNight) {
        int dimColor = this.mService.getConfig().getBackgroundDimColor(packageName);
        if (isNight && this.mService.getConfig().isSupportAppTaskSplitScreen(packageName)) {
            dimColor = 0;
        }
        if (!"com.tencent.mm".equals(packageName)) {
            if (isNight) {
                return VivoMultiLandsConstants.TASK_BG_COLOR_NIGHT;
            }
            return VivoMultiLandsConstants.TASK_BG_COLOR;
        }
        return dimColor;
    }

    public int getMlDividerNavOccupyColor(String packageName, boolean isNight) {
        if (this.mService.getNavHeight() == 0 || !this.mService.isFoldableDevice()) {
            return getMultiLandsBgDimColor(packageName, isNight);
        }
        return isNight ? 0 : 16777215;
    }
}
