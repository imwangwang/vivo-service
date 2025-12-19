package com.android.server.wm;

import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.FtBuild;
import android.os.UserManager;
import android.util.Pair;
import android.view.Surface;
import android.view.SurfaceControl;
import android.window.ScreenCapture;
import com.vivo.common.widget.BlurRenderView;
import com.vivo.content.IconRedrawManger;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFreeFormDragIndicatorHelper {
    private static final String TAG = "VivoFreeFormDragIndicatorHelper";
    public Bitmap mFullscreenBlurBitmap;
    private final VivoFreeformGesturesPointerEventListener mPointerEventListener;
    private final WindowManagerService mWmService;

    public VivoFreeFormDragIndicatorHelper(VivoFreeformGesturesPointerEventListener listener, WindowManagerService service) {
        this.mPointerEventListener = listener;
        this.mWmService = service;
    }

    public Pair<SurfaceControl, Surface> createFreeFormGestureIndicator(DisplayContent displayContent, SurfaceControl parent, boolean opaque, String name, String callSite, Point size) {
        SurfaceControl sc = displayContent.makeOverlay().setParent(parent).setFormat(-3).setOpaque(opaque).setName(name).setCallsite(callSite).setBufferSize(size.x, size.y).build();
        Surface surface = new Surface(sc);
        return new Pair<>(sc, surface);
    }

    public ScreenCapture.ScreenshotHardwareBuffer createFreeFormSnapshotBuffer(SurfaceControl target, Rect bounds, float frameScale) {
        Rect cropBounds = null;
        if (bounds != null) {
            cropBounds = new Rect(bounds);
            cropBounds.offsetTo(0, 0);
        }
        ScreenCapture.LayerCaptureArgs captureArgs = new ScreenCapture.LayerCaptureArgs.Builder(target).setSourceCrop(cropBounds).setCaptureSecureLayers(true).setAllowProtected(true).setFrameScale(frameScale).build();
        return ScreenCapture.captureLayers(captureArgs);
    }

    public void drawMinimizeIndicatorSurface(ActivityRecord freeformTopActivity, PackageManager packageManager, UserManager userManager, Surface scaleIndicatorSurface, int width, int height, Task freeFormTask, float freeFormScale, Rect scaledBound) {
        Bitmap appIcon;
        Canvas canvas = null;
        try {
            try {
                try {
                    canvas = scaleIndicatorSurface.lockCanvas(null);
                    if (canvas != null) {
                        Bitmap bitmap = this.mPointerEventListener.helper.getRoundedCornerBitmap(this.mPointerEventListener.helper.createBackgroundBitmap(freeFormTask.getSurfaceControl(), width, height, freeFormScale, scaledBound), this.mPointerEventListener.helper.mRadius);
                        Drawable icon = null;
                        try {
                            if (freeformTopActivity.mActivityComponent.getClassName().contains("com.android.dialer") && freeformTopActivity.info != null) {
                                icon = freeformTopActivity.info.loadIcon(packageManager);
                            } else {
                                icon = packageManager.getApplicationIcon(freeformTopActivity.packageName);
                            }
                        } catch (PackageManager.NameNotFoundException e) {
                            e.printStackTrace();
                        }
                        if (freeformTopActivity.mUserId == userManager.getDoubleAppUserId()) {
                            appIcon = IconRedrawManger.getInstance(this.mWmService.mContext).createDoubleAppBitmap(this.mWmService.mContext, icon, freeformTopActivity.packageName, (String) null, true);
                        } else {
                            appIcon = IconRedrawManger.getInstance(this.mWmService.mContext).createIconBitmap(this.mWmService.mContext, icon, freeformTopActivity.packageName, (String) null, true);
                        }
                        if (bitmap != null) {
                            canvas.drawBitmap(bitmap, 0.0f, 0.0f, (Paint) null);
                        }
                        if (appIcon != null) {
                            int iconWidth = this.mPointerEventListener.helper.mMinimizedAppIconSize;
                            Rect dst = new Rect(0, 0, iconWidth, iconWidth);
                            canvas.translate((canvas.getWidth() - iconWidth) / 2.0f, (canvas.getHeight() - iconWidth) / 2.0f);
                            canvas.drawBitmap(appIcon, (Rect) null, dst, (Paint) null);
                        }
                    }
                } finally {
                }
            } catch (Exception e2) {
                e2.printStackTrace();
                if (canvas != null) {
                    scaleIndicatorSurface.unlockCanvasAndPost(canvas);
                } else {
                    return;
                }
            }
            if (canvas != null) {
                scaleIndicatorSurface.unlockCanvasAndPost(canvas);
            }
        } catch (Exception e3) {
            e3.printStackTrace();
        }
    }

    public void drawFullscreenIndicatorSurface(Task belowFreeFormTask, Rect displayFrame, Surface fullscreenIndicatorSurface) {
        Bitmap tempWallpaper;
        if (VivoFreeformUtils.sIsPadDevice || FtBuild.getRomVersion() >= 13.0f) {
            if (belowFreeFormTask == null || fullscreenIndicatorSurface == null) {
                VSlog.e(TAG, "drawFullscreenIndicatorSurface(): null data return. belowFreeFormTask=" + belowFreeFormTask + ", fullscreenIndicatorSurface=" + fullscreenIndicatorSurface);
                return;
            }
            if (belowFreeFormTask != null && fullscreenIndicatorSurface != null) {
                ScreenCapture.ScreenshotHardwareBuffer buffer = ScreenCapture.captureLayers(belowFreeFormTask.getSurfaceControl(), new Rect(displayFrame), 0.5f);
                if (buffer != null) {
                    this.mFullscreenBlurBitmap = Bitmap.wrapHardwareBuffer(buffer.getHardwareBuffer(), buffer.getColorSpace());
                    if (this.mFullscreenBlurBitmap != null) {
                        Bitmap swBitmap = this.mFullscreenBlurBitmap.copy(Bitmap.Config.ARGB_8888, false);
                        Bitmap swWallpaperBitmap = null;
                        if (belowFreeFormTask.isActivityTypeHome() && belowFreeFormTask.getDisplayContent() != null && (tempWallpaper = belowFreeFormTask.getDisplayContent().mWallpaperController.screenshotWallpaperLocked()) != null) {
                            try {
                                tempWallpaper = this.mPointerEventListener.helper.cropWallPaperIfNeeded(tempWallpaper);
                            } catch (IllegalArgumentException e) {
                                e.printStackTrace();
                            }
                            int scaledWidth = Math.round(tempWallpaper.getWidth() * 0.5f);
                            int scaledHeight = Math.round(tempWallpaper.getHeight() * 0.5f);
                            Bitmap scaledBitmap = Bitmap.createScaledBitmap(tempWallpaper, scaledWidth, scaledHeight, false);
                            swWallpaperBitmap = scaledBitmap.copy(Bitmap.Config.ARGB_8888, false);
                        }
                        if (swWallpaperBitmap == null) {
                            BlurRenderView.doStackBlur(swBitmap, swBitmap.getWidth(), swBitmap.getHeight(), 100, 0.95f);
                            this.mFullscreenBlurBitmap = Bitmap.createScaledBitmap(swBitmap, displayFrame.width(), displayFrame.height(), false);
                            if (!swBitmap.isRecycled()) {
                                swBitmap.recycle();
                            }
                        } else {
                            Bitmap newbmp = Bitmap.createBitmap(swWallpaperBitmap.getWidth(), swWallpaperBitmap.getHeight(), Bitmap.Config.ARGB_8888);
                            Canvas cv = new Canvas(newbmp);
                            cv.drawBitmap(swWallpaperBitmap, 0.0f, 0.0f, (Paint) null);
                            cv.drawBitmap(swBitmap, 0.0f, 0.0f, (Paint) null);
                            cv.save(31);
                            cv.restore();
                            if (!swBitmap.isRecycled()) {
                                swBitmap.recycle();
                            }
                            if (!swWallpaperBitmap.isRecycled()) {
                                swWallpaperBitmap.recycle();
                            }
                            BlurRenderView.doStackBlur(newbmp, newbmp.getWidth(), newbmp.getHeight(), 100, 0.95f);
                            this.mFullscreenBlurBitmap = Bitmap.createScaledBitmap(newbmp, displayFrame.width(), displayFrame.height(), false);
                            if (!newbmp.isRecycled()) {
                                newbmp.recycle();
                            }
                        }
                    }
                }
                Canvas canvas = null;
                try {
                    try {
                        try {
                            canvas = fullscreenIndicatorSurface.lockCanvas(null);
                            if (canvas != null) {
                                VSlog.d(TAG, "drawFullscreenIndicatorSurface mFullscreenBlurBitmap: " + this.mFullscreenBlurBitmap);
                                if (this.mFullscreenBlurBitmap != null) {
                                    canvas.drawBitmap(this.mFullscreenBlurBitmap, 0.0f, 0.0f, (Paint) null);
                                }
                            }
                            if (canvas != null) {
                                fullscreenIndicatorSurface.unlockCanvasAndPost(canvas);
                            }
                        } catch (Exception e2) {
                            e2.printStackTrace();
                            if (canvas != null) {
                                fullscreenIndicatorSurface.unlockCanvasAndPost(canvas);
                            }
                        }
                    } catch (Exception e3) {
                        e3.printStackTrace();
                    }
                } finally {
                }
            }
        }
    }

    public void release() {
        if (this.mFullscreenBlurBitmap != null && !this.mFullscreenBlurBitmap.isRecycled()) {
            this.mFullscreenBlurBitmap.recycle();
        }
        this.mFullscreenBlurBitmap = null;
    }
}
