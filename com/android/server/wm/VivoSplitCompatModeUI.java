package com.android.server.wm;

import android.R;
import android.app.IWallpaperManagerCallback;
import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.os.Message;
import android.os.ParcelFileDescriptor;
import android.os.RemoteException;
import android.view.Surface;
import android.view.SurfaceControl;
import com.android.internal.os.BackgroundThread;
import com.android.server.multilandswin.config.VivoMultiLandsAppConfig;
import com.vivo.common.widget.BlurRenderView;
import java.io.IOException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoSplitCompatModeUI {
    public static final int MSG_UPDATE_WALLPAPER = 1;
    private static final String TAG = "VivoSplitCompatModeUI";
    private Drawable mColorDrawable;
    private VivoSplitCompatMode mCompatMode;
    private TaskBackground mMainBackground;
    private TaskBackground mSideBackground;
    private Drawable mWallpaperDrawable;
    private static float BACKGROUND_WALLPAPER_BLUR_SCALE = 0.3f;
    private static int BACKGROUND_WALLPAPER_BLUR_RADIUS = 80;
    private static float BACKGROUND_WALLPAPER_SCALE_RATIO = 0.25f;
    private Object mLock = new Object();
    private int mBgColor = 0;
    private Handler.Callback mHandlerCallback = new Handler.Callback() { // from class: com.android.server.wm.VivoSplitCompatModeUI.1
        @Override // android.os.Handler.Callback
        public boolean handleMessage(Message msg) throws IOException {
            switch (msg.what) {
                case 1:
                    VivoSplitCompatModeUI.this.loadNewWallpaper();
                    return true;
                default:
                    return false;
            }
        }
    };
    private IWallpaperManagerCallback mWallpaperCallback = new IWallpaperManagerCallback.Stub() { // from class: com.android.server.wm.VivoSplitCompatModeUI.2
        public void onWallpaperChanged() throws RemoteException {
            VSlog.d(VivoSplitCompatModeUI.TAG, "onWallpaperChanged.");
            VivoSplitCompatModeUI.this.mHandler.sendEmptyMessageDelayed(1, 1000L);
        }

        public void onWallpaperColorsChanged(WallpaperColors colors, int which, int userId) throws RemoteException {
        }
    };
    private Handler mHandler = new Handler(BackgroundThread.get().getLooper(), this.mHandlerCallback);

    private class TaskBackground {
        int mBufferHeight;
        int mBufferWidth;
        Rect mCrop;
        int mHashCode;
        SurfaceControl mSurfaceControl;
        Task mTarget;

        private TaskBackground() {
            this.mCrop = new Rect();
        }

        void setTarget(Task target) {
            this.mTarget = target;
        }

        void setBufferSize(Rect buffer) {
            if (buffer == null) {
                this.mBufferWidth = 0;
                this.mBufferHeight = 0;
            } else {
                this.mBufferWidth = buffer.width();
                this.mBufferHeight = buffer.height();
            }
        }

        boolean isBufferSizeMatch(Rect buffer) {
            return this.mBufferWidth == buffer.width() && this.mBufferHeight == buffer.height();
        }

        void setCrop(Rect crop) {
            if (crop == null) {
                this.mCrop.setEmpty();
            } else {
                this.mCrop.set(crop);
            }
        }

        boolean isCropMatch(Rect crop) {
            return this.mCrop.equals(crop);
        }
    }

    VivoSplitCompatModeUI(VivoSplitCompatMode compatMode) {
        this.mCompatMode = compatMode;
    }

    void onSystemReady() {
        this.mHandler.sendEmptyMessageDelayed(1, 1000L);
    }

    private Context getContext() {
        return this.mCompatMode.getContext();
    }

    private int getCurrentUserId() {
        return this.mCompatMode.getCurrentUserId();
    }

    public void loadNewWallpaper() throws IOException {
        Rect rootBounds = new Rect();
        this.mCompatMode.getRootTaskBounds(rootBounds);
        loadWallpaper(rootBounds);
    }

    void writeContent(TaskBackground tb, Rect rootBounds, int navbarColor) throws IOException {
        Drawable realDrawable;
        if (tb.mSurfaceControl == null) {
            VSlog.d(TAG, "draw background but task background surface is null, return");
            return;
        }
        if (navbarColor != 0) {
            if (this.mColorDrawable == null || this.mBgColor != navbarColor) {
                this.mBgColor = navbarColor;
                this.mColorDrawable = new ColorDrawable(navbarColor);
            }
            realDrawable = this.mColorDrawable;
        } else {
            if (this.mWallpaperDrawable == null) {
                loadWallpaper(rootBounds);
                if (this.mWallpaperDrawable == null) {
                    VSlog.w(TAG, "writeContent for " + tb + " null wallpaper.");
                    return;
                }
            }
            realDrawable = this.mWallpaperDrawable;
        }
        Surface surface = new Surface(tb.mSurfaceControl);
        try {
            try {
                Canvas canvas = surface.lockHardwareCanvas();
                realDrawable.setBounds(rootBounds);
                realDrawable.draw(canvas);
                tb.mHashCode = realDrawable.hashCode();
                surface.unlockCanvasAndPost(canvas);
                VSlog.d(TAG, "writeContent bounds:" + rootBounds + " realDrawable=" + realDrawable + " bitmap().hashCode()=" + tb.hashCode());
            } catch (Exception e) {
                VSlog.w(TAG, "draw background for task error." + e);
            }
        } finally {
            surface.release();
        }
    }

    public void loadWallpaper(Rect rootBounds) throws IOException {
        ParcelFileDescriptor pd;
        Bitmap bitmap;
        boolean decodeFile;
        Bitmap bitmap2;
        if (FtBuild.isUnisocPlatform()) {
            this.mWallpaperDrawable = new ColorDrawable(VivoMultiLandsAppConfig.DEFAULT_SPLIT_BAR_COLOR);
            return;
        }
        WallpaperManager wallpaperManager = WallpaperManager.getInstance(getContext());
        if (wallpaperManager == null || wallpaperManager.getIWallpaperManager() == null) {
            VSlog.e(TAG, "WallpaperManager or IWallpaperManager is NULL.");
            return;
        }
        ParcelFileDescriptor pd2 = null;
        try {
            try {
                try {
                    pd = wallpaperManager.getIWallpaperManager().getWallpaper(getContext().getPackageName(), this.mWallpaperCallback, 1, (Bundle) null, getCurrentUserId());
                    if (pd == null) {
                        VSlog.d(TAG, "loadWallpaper getWallpaper from descriptor is NULL.");
                        bitmap = wallpaperManager.getBitmap();
                        decodeFile = true;
                    } else {
                        bitmap = BitmapFactory.decodeFileDescriptor(pd.getFileDescriptor(), null, new BitmapFactory.Options());
                        decodeFile = true;
                    }
                    if (bitmap == null || bitmap.isRecycled()) {
                        VSlog.w(TAG, "loadWallpaper is " + (bitmap == null ? "NULL" : "recycle") + ", try load default");
                        Bitmap bitmap3 = BitmapFactory.decodeResource(getContext().getResources(), R.drawable.decor_close_button_dark);
                        bitmap2 = bitmap3;
                    } else {
                        bitmap2 = bitmap;
                    }
                } finally {
                }
            } catch (Exception e) {
                VSlog.e(TAG, "loadWallpaper getWallpaper error.", e);
                if (0 != 0) {
                    pd2.close();
                }
            }
        } catch (Exception e2) {
        }
        if (bitmap2 == null) {
            VSlog.e(TAG, "loadWallpaper is NULL.");
            if (pd != null) {
                try {
                    pd.close();
                    return;
                } catch (Exception e3) {
                    return;
                }
            }
            return;
        }
        int width = Math.min(rootBounds.width(), rootBounds.height());
        int height = Math.max(rootBounds.width(), rootBounds.height());
        Matrix matrix = new Matrix();
        matrix.setScale(BACKGROUND_WALLPAPER_SCALE_RATIO, BACKGROUND_WALLPAPER_SCALE_RATIO);
        Bitmap blurWallpaper = Bitmap.createBitmap(bitmap2, 0, 0, bitmap2.getWidth(), bitmap2.getHeight(), matrix, true);
        BlurRenderView.doStackBlur(blurWallpaper, blurWallpaper.getWidth(), blurWallpaper.getHeight(), BACKGROUND_WALLPAPER_BLUR_RADIUS, BACKGROUND_WALLPAPER_BLUR_SCALE);
        this.mWallpaperDrawable = new BitmapDrawable((Resources) null, blurWallpaper);
        this.mWallpaperDrawable.setBounds(new Rect(0, 0, width, height));
        if (decodeFile) {
            bitmap2.recycle();
        }
        if (pd != null) {
            pd.close();
        }
        VSlog.i(TAG, "loadWallpaper mWallpaper: " + this.mWallpaperDrawable + " mWallpaperDrawable.getBitmap().hashCode()=" + (this.mWallpaperDrawable != null ? Integer.valueOf(this.mWallpaperDrawable.hashCode()) : null));
    }

    public void updateTaskSplitCompatBackground(Task task, boolean show, SurfaceControl.Transaction transaction, int navbarColor) throws Throwable {
        if (task == null) {
            return;
        }
        boolean showInTask = (!show || task == this.mCompatMode.mSplitService.getMainStageTask() || task == this.mCompatMode.mSplitService.getSideStageTask()) ? false : true;
        if (showInTask) {
            showTaskBackground(task, transaction, navbarColor);
        } else {
            resetTaskBackgroundIfNeed(task, transaction);
        }
    }

    void showTaskBackground(Task task, SurfaceControl.Transaction transaction, int navbarColor) throws Throwable {
        Rect rootBounds = new Rect();
        task.getRootTask().getBounds(rootBounds);
        boolean isMainChild = task.isDescendantOf(this.mCompatMode.mSplitService.getMainStageTask());
        VivoSplitScreenManagerService vivoSplitScreenManagerService = this.mCompatMode.mSplitService;
        Task stageTask = isMainChild ? vivoSplitScreenManagerService.getMainStageTask() : vivoSplitScreenManagerService.getSideStageTask();
        Rect bounds = new Rect();
        stageTask.getBounds(bounds);
        synchronized (this.mLock) {
            try {
                try {
                    TaskBackground tb = isMainChild ? this.mMainBackground : this.mSideBackground;
                    if (tb == null) {
                        tb = new TaskBackground();
                        if (isMainChild) {
                            this.mMainBackground = tb;
                        } else {
                            this.mSideBackground = tb;
                        }
                    }
                    boolean isWallpaperChanged = (this.mWallpaperDrawable == null || tb.mHashCode == this.mWallpaperDrawable.hashCode()) ? false : true;
                    boolean isBufferChanged = !tb.isBufferSizeMatch(rootBounds);
                    if (isWallpaperChanged || isBufferChanged) {
                        VSlog.i(TAG, "updateTaskSplitCompatBackground mWallpaperDrawable != null && mHashCode != mWallpaperDrawable.getBitmap().hashCode()");
                        if (tb.mSurfaceControl != null) {
                            transaction.remove(tb.mSurfaceControl);
                            tb.mSurfaceControl = null;
                            tb.setBufferSize(null);
                            tb.setCrop(null);
                            VSlog.d(TAG, "updateTaskSplitCompatBackground wallpaperChanged, updateWallpaper: mHashCode=" + tb.mHashCode + "->" + this.mWallpaperDrawable.hashCode() + ", isBufferChanged=" + isBufferChanged);
                        }
                    }
                    if (tb.mSurfaceControl == null) {
                        tb.mSurfaceControl = new SurfaceControl.Builder().setParent(stageTask.getSurfaceControl()).setBufferSize(rootBounds.width(), rootBounds.height()).setName("SplitCompat_Background for Task " + stageTask.mTaskId).setHidden(true).build();
                        transaction.setTrustedOverlay(tb.mSurfaceControl, true);
                        transaction.setLayer(tb.mSurfaceControl, -1);
                        tb.setBufferSize(rootBounds);
                        tb.setTarget(stageTask);
                        tb.setCrop(null);
                        writeContent(tb, rootBounds, navbarColor);
                    }
                    if (tb.mTarget != task) {
                        transaction.reparent(tb.mSurfaceControl, task.getSurfaceControl());
                        transaction.setLayer(tb.mSurfaceControl, -1);
                        tb.setTarget(task);
                        transaction.show(tb.mSurfaceControl);
                        VSlog.d(TAG, "updateTaskSplitCompatBackground setTarget to task: " + task.mTaskId);
                    }
                    if (!tb.isCropMatch(bounds)) {
                        transaction.setWindowCrop(tb.mSurfaceControl, bounds);
                        transaction.setPosition(tb.mSurfaceControl, rootBounds.left - bounds.left, rootBounds.top - bounds.top);
                        tb.setCrop(bounds);
                    }
                } catch (Throwable th) {
                    th = th;
                    throw th;
                }
            } catch (Throwable th2) {
                th = th2;
                throw th;
            }
        }
    }

    void resetTaskBackgroundIfNeed(Task task, SurfaceControl.Transaction transaction) {
        synchronized (this.mLock) {
            if (this.mMainBackground != null && (this.mMainBackground.mTarget == task || task == this.mCompatMode.mSplitService.getMainStageTask())) {
                Task mainRoot = this.mCompatMode.mSplitService.getMainStageTask();
                if (task == this.mCompatMode.mSplitService.getMainStageTask()) {
                    if (this.mMainBackground.mSurfaceControl != null) {
                        transaction.remove(this.mMainBackground.mSurfaceControl);
                    }
                    this.mMainBackground = null;
                    VSlog.d(TAG, "resetTaskBackgroundIfNeed main task is removed, clear mainBg");
                } else {
                    this.mMainBackground.setTarget(mainRoot);
                    if (this.mMainBackground.mSurfaceControl != null) {
                        transaction.reparent(this.mMainBackground.mSurfaceControl, mainRoot.getSurfaceControl());
                        transaction.setLayer(this.mMainBackground.mSurfaceControl, Integer.MIN_VALUE);
                        transaction.hide(this.mMainBackground.mSurfaceControl);
                    }
                    VSlog.d(TAG, "resetTaskBackgroundIfNeed main bg put into main task. sc=" + this.mMainBackground.mSurfaceControl);
                }
            }
            if (this.mSideBackground != null && (this.mSideBackground.mTarget == task || task == this.mCompatMode.mSplitService.getSideStageTask())) {
                Task sideRoot = this.mCompatMode.mSplitService.getSideStageTask();
                if (task == this.mCompatMode.mSplitService.getSideStageTask()) {
                    if (this.mSideBackground.mSurfaceControl != null) {
                        transaction.remove(this.mSideBackground.mSurfaceControl);
                    }
                    this.mSideBackground = null;
                    VSlog.d(TAG, "resetTaskBackgroundIfNeed side task is removed, clear sideBg");
                } else {
                    this.mSideBackground.setTarget(sideRoot);
                    if (this.mSideBackground.mSurfaceControl != null) {
                        transaction.reparent(this.mSideBackground.mSurfaceControl, sideRoot.getSurfaceControl());
                        transaction.setLayer(this.mSideBackground.mSurfaceControl, Integer.MIN_VALUE);
                        transaction.hide(this.mSideBackground.mSurfaceControl);
                    }
                    VSlog.d(TAG, "resetTaskBackgroundIfNeed side bg put into side task. sc=" + this.mSideBackground.mSurfaceControl);
                }
            }
        }
    }
}
