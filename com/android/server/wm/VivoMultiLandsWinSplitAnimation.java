package com.android.server.wm;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorSpace;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.Rect;
import android.hardware.HardwareBuffer;
import android.os.IBinder;
import android.util.Slog;
import android.util.VivoMwCommonUtils;
import android.util.proto.ProtoOutputStream;
import android.view.DisplayAddress;
import android.view.DisplayInfo;
import android.view.Surface;
import android.view.SurfaceControl;
import android.view.animation.Animation;
import android.view.animation.Transformation;
import android.window.ScreenCapture;
import com.android.server.display.DisplayControl;
import com.android.server.multilandswin.VivoMultiLandsWinAnimation;
import com.android.server.wm.LocalAnimationAdapter;
import com.android.server.wm.SurfaceAnimator;
import java.io.PrintWriter;
import java.lang.ref.WeakReference;
import java.util.function.Supplier;
import vivo.util.VSlog;

/* loaded from: classes.dex */
class VivoMultiLandsWinSplitAnimation implements SurfaceAnimator.Animatable {
    private static final int ANIMATION_LAYER = 2009999;
    private static final int ANIMATION_LAYER_BACKGROUND = 2009997;
    private static final int ANIMATION_LAYER_BASE = 2010000;
    private static final int ANIMATION_LAYER_EXIT = 2009998;
    private static final int BG_COLOR = -987148;
    private static final int BLUR_DOWNSCALE = 1;
    private static final int BLUR_RADIUS = 10;
    private static final float BLUR_SCALE = 0.05f;
    private static final int COVER_COLOR = Integer.MAX_VALUE;
    private static final String TAG = "VivoMultiLandsWinSplitAnim";
    protected HardwareBuffer mBackgroundBuffer;
    protected SurfaceControl mBackgroundSurface;
    private Runnable mFinishCallback;
    protected HardwareBuffer mGraphicBuffer;
    protected final int mHeight;
    private Runnable mStartCallback;
    private final SurfaceAnimator mSurfaceAnimator;
    protected SurfaceControl mSurfaceControl;
    protected WindowContainer mTaskStackContainers;
    protected final int mWidth;
    protected int shotColor;

    public SurfaceControl.Transaction getSyncTransaction() {
        return getPendingTransaction();
    }

    VivoMultiLandsWinSplitAnimation(WindowContainer container, HardwareBuffer buffer, String name) {
        this(container, buffer, buffer.getWidth(), buffer.getHeight(), name);
    }

    VivoMultiLandsWinSplitAnimation(WindowContainer container, HardwareBuffer buffer, int width, int height, String name) {
        this.shotColor = -328966;
        this.mWidth = width;
        new Rect();
        this.mHeight = height - getNavHeight(container);
        this.mTaskStackContainers = container;
        this.mSurfaceAnimator = new SurfaceAnimator(this, new SurfaceAnimator.OnAnimationFinishedCallback() { // from class: com.android.server.wm.VivoMultiLandsWinSplitAnimation.1
            public final void onAnimationFinished(int i, AnimationAdapter animationAdapter) {
                VivoMultiLandsWinSplitAnimation.this.onAnimationFinishedInner();
            }
        }, container.mWmService);
        this.mSurfaceControl = makeSurfaceController(name, this.mWidth, this.mHeight);
        this.mGraphicBuffer = buffer;
    }

    public void setFinishCallback(Runnable finishCallback) {
        this.mFinishCallback = finishCallback;
    }

    public void setStartCallback(Runnable startCallback) {
        this.mStartCallback = startCallback;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int getNavHeight(WindowContainer wc) {
        if (wc.asTaskFragment() != null && wc.asTaskFragment().getRootTask() != null && wc.asTaskFragment().getRootTask().inVivoMultiTaskWindowingMode()) {
            return 0;
        }
        if ((wc.asActivityRecord() == null || wc.asActivityRecord().getRootTask() == null || !wc.asActivityRecord().getRootTask().inVivoMultiTaskWindowingMode()) && wc.getDisplayContent() != null) {
            return VivoMultiLandsWindowService.getInstance(wc.getDisplayContent().getDisplayId()).getNavHeight();
        }
        return 0;
    }

    public void showAnimationSurface(float cornerRadius) {
        applyBufferToSurface(this.mSurfaceControl, this.mGraphicBuffer);
        SurfaceControl.Transaction transaction = getPendingTransaction();
        transaction.setWindowCrop(this.mSurfaceControl, new Rect(0, 0, this.mWidth, this.mHeight));
        transaction.setLayer(this.mSurfaceControl, ANIMATION_LAYER);
        transaction.setCornerRadius(this.mSurfaceControl, cornerRadius);
        transaction.show(this.mSurfaceControl);
        transaction.apply();
    }

    public void setupAnimationSurface(float cornerRadius, boolean enter, Point position) {
        applyBufferToSurface(this.mSurfaceControl, this.mGraphicBuffer);
        SurfaceControl.Transaction transaction = getPendingTransaction();
        transaction.setWindowCrop(this.mSurfaceControl, new Rect(0, 0, this.mWidth, this.mHeight));
        if (enter) {
            transaction.setLayer(this.mSurfaceControl, ANIMATION_LAYER);
        } else {
            transaction.setPosition(this.mSurfaceControl, position.x, position.y);
            transaction.setLayer(this.mSurfaceControl, ANIMATION_LAYER_EXIT);
        }
        transaction.setCornerRadius(this.mSurfaceControl, cornerRadius);
        transaction.apply();
    }

    public void applyBufferToSurface(SurfaceControl surfaceControl, HardwareBuffer hardwareBuffer) {
        attachBufferToSurface(surfaceControl, hardwareBuffer);
    }

    public void showBgBufferSurface(ScreenCapture.ScreenshotHardwareBuffer screenshotBuffer, Point position) {
        this.mBackgroundBuffer = screenshotBuffer.getHardwareBuffer();
        this.mBackgroundSurface = makeSurfaceController(TAG, this.mBackgroundBuffer.getWidth(), this.mBackgroundBuffer.getHeight());
        attachBufferToSurface(this.mBackgroundSurface, this.mBackgroundBuffer);
        showBackgroundSurface(position);
    }

    public void showBgColoredSurface(int color, Rect bounds) throws Surface.OutOfResourcesException, IllegalArgumentException {
        this.mBackgroundSurface = makeSurfaceController(TAG, bounds.width(), bounds.height());
        Surface surface = new Surface();
        surface.copyFrom(this.mBackgroundSurface);
        Canvas canvas = null;
        try {
            canvas = surface.lockCanvas(bounds);
        } catch (Surface.OutOfResourcesException | IllegalArgumentException e) {
            VSlog.i(TAG, "lockCanvas exception");
        }
        if (canvas != null) {
            canvas.setNightMode(0);
            canvas.drawColor(color);
            surface.unlockCanvasAndPost(canvas);
            surface.release();
            showBackgroundSurface(new Point(bounds.left, bounds.top));
        }
    }

    private void showBackgroundSurface(Point position) {
        SurfaceControl.Transaction transaction = getPendingTransaction();
        transaction.setPosition(this.mBackgroundSurface, position.x, position.y);
        transaction.setLayer(this.mBackgroundSurface, ANIMATION_LAYER_BACKGROUND);
        transaction.show(this.mBackgroundSurface);
        transaction.apply();
    }

    private SurfaceControl makeSurfaceController(String surfaceName, int width, int height) {
        return this.mTaskStackContainers.makeChildSurface((WindowContainer) null).setParent(this.mTaskStackContainers.getSurfaceControl()).setName(surfaceName).setFormat(-3).setBufferSize(width, height).build();
    }

    private void attachBufferToSurface(SurfaceControl sc, HardwareBuffer buffer) {
        Surface surface = new Surface();
        surface.copyFrom(sc);
        surface.attachAndQueueBufferWithColorSpace(buffer, ColorSpace.get(ColorSpace.Named.SRGB));
        surface.release();
    }

    private void destroyGraphicBuffer(HardwareBuffer buffer) {
        if (buffer != null && !buffer.isClosed()) {
            buffer.close();
        }
    }

    private void destroySurfaceControl(SurfaceControl.Transaction transaction, SurfaceControl surfaceControl) {
        if (surfaceControl != null) {
            transaction.remove(surfaceControl);
        }
    }

    private void destroyAnimation(SurfaceControl.Transaction transaction) {
        if (this.mGraphicBuffer != null) {
            destroyGraphicBuffer(this.mGraphicBuffer);
            this.mGraphicBuffer = null;
        }
        destroySurfaceControl(transaction, this.mSurfaceControl);
        this.mSurfaceControl = null;
        destroyGraphicBuffer(this.mBackgroundBuffer);
        this.mBackgroundBuffer = null;
        destroySurfaceControl(transaction, this.mBackgroundSurface);
        this.mBackgroundSurface = null;
        if (this.mFinishCallback != null) {
            this.mFinishCallback.run();
        }
    }

    public SurfaceControl.Transaction getPendingTransaction() {
        return this.mTaskStackContainers.getPendingTransaction();
    }

    public void commitPendingTransaction() {
        this.mTaskStackContainers.commitPendingTransaction();
    }

    public void onAnimationLeashCreated(SurfaceControl.Transaction t, SurfaceControl leash) {
        if (this.mSurfaceControl != null) {
            t.show(this.mSurfaceControl);
        }
        t.setLayer(leash, ANIMATION_LAYER);
    }

    public void onAnimationLeashLost(SurfaceControl.Transaction t) {
        if (this.mSurfaceControl != null) {
            t.hide(this.mSurfaceControl);
        }
        if (this.mBackgroundSurface != null) {
            t.hide(this.mBackgroundSurface);
        }
    }

    public SurfaceControl.Builder makeAnimationLeash() {
        return this.mTaskStackContainers.makeAnimationLeash();
    }

    public SurfaceControl getAnimationLeashParent() {
        return this.mTaskStackContainers.getSurfaceControl();
    }

    public SurfaceControl getSurfaceControl() {
        return this.mSurfaceControl;
    }

    public SurfaceControl getParentSurfaceControl() {
        return this.mTaskStackContainers.getSurfaceControl();
    }

    public int getSurfaceWidth() {
        return this.mWidth;
    }

    public int getSurfaceHeight() {
        return this.mHeight;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onAnimationFinishedInner() {
        destroyAnimation(getPendingTransaction());
    }

    public void stopAnimation() {
        this.mSurfaceAnimator.cancelAnimation();
        destroyAnimation(getPendingTransaction());
    }

    public void startAnimation(AnimationAdapter anim, boolean isHidden) {
        this.mSurfaceAnimator.startAnimation(getPendingTransaction(), anim, isHidden, 8);
        if (this.mStartCallback != null) {
            this.mStartCallback.run();
        }
    }

    static class SplitScreenAnimation {
        private final Rect mTmpRect = new Rect();

        SplitScreenAnimation() {
        }

        private HardwareBuffer captureLayers(Task captrueTask, float scale) {
            HardwareBuffer buffer = null;
            captrueTask.getBounds(this.mTmpRect);
            this.mTmpRect.offsetTo(0, 0);
            this.mTmpRect.bottom -= VivoMultiLandsWinSplitAnimation.getNavHeight(captrueTask);
            int format = scale < 1.0f ? 4 : 1;
            try {
                ScreenCapture.LayerCaptureArgs captureArgs = new ScreenCapture.LayerCaptureArgs.Builder(captrueTask.getSurfaceControl()).setSourceCrop(this.mTmpRect).setFrameScale(scale).setCaptureSecureLayers(true).setPixelFormat(format).build();
                ScreenCapture.ScreenshotHardwareBuffer screenshotBuffer = ScreenCapture.captureLayers(captureArgs);
                buffer = screenshotBuffer != null ? screenshotBuffer.getHardwareBuffer() : null;
                VSlog.d(VivoMultiLandsWinSplitAnimation.TAG, "captureLayers mTmpRect:" + this.mTmpRect + " getWidth:" + (buffer != null ? Integer.valueOf(buffer.getWidth()) : "null") + " getHeight:" + (buffer != null ? Integer.valueOf(buffer.getHeight()) : "null") + " captrueTask:" + captrueTask);
            } catch (Exception e) {
                VSlog.e(VivoMultiLandsWinSplitAnimation.TAG, "captureLayers error", e);
            }
            if (buffer != null && buffer.getWidth() > 1) {
                if (buffer.getHeight() > 1) {
                    return buffer;
                }
            }
            return null;
        }

        private HardwareBuffer captureLayers(ActivityRecord ar, float scale) {
            HardwareBuffer buffer = null;
            ar.getBounds(this.mTmpRect);
            this.mTmpRect.offsetTo(0, 0);
            this.mTmpRect.bottom -= VivoMultiLandsWinSplitAnimation.getNavHeight(ar);
            try {
                ScreenCapture.ScreenshotHardwareBuffer screenshotBuffer = ScreenCapture.captureLayers(ar.getSurfaceControl(), this.mTmpRect, scale);
                buffer = screenshotBuffer != null ? screenshotBuffer.getHardwareBuffer() : null;
                VSlog.d(VivoMultiLandsWinSplitAnimation.TAG, "captureLayers mTmpRect:" + this.mTmpRect + " getWidth:" + (buffer != null ? Integer.valueOf(buffer.getWidth()) : "null") + " getHeight:" + (buffer != null ? Integer.valueOf(buffer.getHeight()) : "null") + " ar:" + ar);
            } catch (Exception e) {
                VSlog.e(VivoMultiLandsWinSplitAnimation.TAG, "captureLayers error", e);
            }
            if (buffer != null && buffer.getWidth() > 1) {
                if (buffer.getHeight() > 1) {
                    return buffer;
                }
            }
            return null;
        }

        private VivoMultiLandsWinSplitAnimation createFullScreenAnimation(Task enterTask, boolean isDrawGaussBlur) {
            DisplayContent displayContent = enterTask.getDisplayContent();
            HardwareBuffer buffer = captureLayers(enterTask, isDrawGaussBlur ? VivoMultiLandsWinSplitAnimation.BLUR_SCALE : 1.0f);
            if (buffer == null) {
                return null;
            }
            VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance();
            return new BlurWindowAnimation(displayContent.getDefaultTaskDisplayArea(), buffer, service != null ? service.getDisplayContent().getBounds() : enterTask.getBounds(), "VivoMultiLandsWinSplitAnim BlurFull  " + enterTask.getName());
        }

        private VivoMultiLandsWinSplitAnimation createEnterAnimation(Task enterTask, boolean isDrawGaussBlur) {
            DisplayContent displayContent = enterTask.getDisplayContent();
            HardwareBuffer buffer = captureLayers(enterTask, isDrawGaussBlur ? VivoMultiLandsWinSplitAnimation.BLUR_SCALE : 1.0f);
            if (buffer == null) {
                return null;
            }
            String blurAnimName = "VivoMultiLandsWinSplitAnim BlurEnter  " + enterTask.getName();
            String multiLandsAnimName = "VivoMultiLandsWinSplitAnim Enter  " + enterTask.getName();
            TaskDisplayArea defaultTaskDisplayArea = displayContent.getDefaultTaskDisplayArea();
            if (isDrawGaussBlur) {
                return new BlurWindowAnimation(defaultTaskDisplayArea, buffer, enterTask.getBounds(), blurAnimName);
            }
            return new VivoMultiLandsWinSplitAnimation(defaultTaskDisplayArea, buffer, multiLandsAnimName);
        }

        private VivoMultiLandsWinSplitAnimation createEnterAnimation(ActivityRecord enterActivityRecord, boolean isDrawGaussBlur) {
            HardwareBuffer buffer;
            enterActivityRecord.getDisplayContent();
            if (isDrawGaussBlur) {
                buffer = captureLayers(enterActivityRecord, VivoMultiLandsWinSplitAnimation.BLUR_SCALE);
            } else {
                buffer = captureLayers(enterActivityRecord, 1.0f);
            }
            if (buffer == null) {
                return null;
            }
            String blurAnimName = "VivoMultiLandsWinSplitAnim BlurEnter  " + enterActivityRecord.getName();
            String multiLandsAnimName = "VivoMultiLandsWinSplitAnim Enter " + enterActivityRecord.getName();
            Task task = enterActivityRecord.getTask();
            if (isDrawGaussBlur) {
                return new BlurWindowAnimation(task, buffer, enterActivityRecord.getBounds(), blurAnimName);
            }
            return new VivoMultiLandsWinSplitAnimation(task, buffer, multiLandsAnimName);
        }

        private VivoMultiLandsWinSplitAnimation createExitAnimation(Task exitTask) {
            HardwareBuffer buffer = captureLayers(exitTask, 1.0f);
            if (buffer == null) {
                return null;
            }
            String exitTaskAnimName = "VivoMultiLandsWinSplitAnim Exit  " + exitTask.getName();
            return new ExitTaskAnimation(exitTask.getDisplayContent().getDefaultTaskDisplayArea(), buffer, exitTaskAnimName);
        }

        private VivoMultiLandsWinSplitAnimation createExitAnimation(ActivityRecord exitActivityRecord) {
            HardwareBuffer buffer = captureLayers(exitActivityRecord, 1.0f);
            if (buffer == null) {
                return null;
            }
            String exitTaskAnimName = "VivoMultiLandsWinSplitAnim Exit  " + exitActivityRecord.getName();
            return new ExitTaskAnimation(exitActivityRecord.getTask(), buffer, exitTaskAnimName);
        }

        private void showBackgroundSurface(VivoMultiLandsWinSplitAnimation splitAnimation, DisplayContent displayContent, boolean isScreenshot) throws Surface.OutOfResourcesException, IllegalArgumentException {
            DisplayInfo displayInfo = displayContent.getDisplayInfo();
            Rect screenBounds = new Rect(0, 0, displayInfo.logicalWidth, displayInfo.logicalHeight);
            if (isScreenshot) {
                DisplayAddress.Physical physical = displayInfo.address;
                if (!(physical instanceof DisplayAddress.Physical)) {
                    Slog.e(VivoMultiLandsWinSplitAnimation.TAG, "Display does not have a physical address: " + displayContent.getDisplayId());
                    return;
                }
                DisplayAddress.Physical physicalAddress = physical;
                IBinder displayToken = DisplayControl.getPhysicalDisplayToken(physicalAddress.getPhysicalDisplayId());
                if (displayToken == null) {
                    Slog.e(VivoMultiLandsWinSplitAnimation.TAG, "Display token is null.");
                    return;
                }
                ScreenCapture.DisplayCaptureArgs captureArgs = new ScreenCapture.DisplayCaptureArgs.Builder(displayToken).setSize(displayInfo.logicalWidth, displayInfo.logicalWidth).setCaptureSecureLayers(true).setAllowProtected(true).build();
                ScreenCapture.ScreenshotHardwareBuffer screenshotBuffer = ScreenCapture.captureDisplay(captureArgs);
                splitAnimation.showBgBufferSurface(screenshotBuffer, new Point(screenBounds.left, screenBounds.top));
                return;
            }
            splitAnimation.showBgColoredSurface(VivoMultiLandsWinSplitAnimation.BG_COLOR, screenBounds);
        }

        public void startMoveAnimationFromFullScreen(ActivityRecord r, VivoMultiLandsWinAnimation.AnimationParams animParams, boolean isScreenshot, float cornerRadius, Runnable finishCallBack, Runnable startCallBack) {
            if (r != null) {
                VivoMultiLandsWinSplitAnimation splitScreenAnimation = createEnterAnimation(r, true);
                if (splitScreenAnimation == null) {
                    VSlog.e(VivoMultiLandsWinSplitAnimation.TAG, "captureLayers failed, enter activityRecord: " + r);
                    return;
                }
                if (!isScreenshot) {
                    splitScreenAnimation.showAnimationSurface(cornerRadius);
                }
                showBackgroundSurface(splitScreenAnimation, r.mDisplayContent, isScreenshot);
                if (isScreenshot) {
                    splitScreenAnimation.showAnimationSurface(cornerRadius);
                }
                Animation animation = animParams.getAnimation();
                SurfaceControl backgourndSurface = splitScreenAnimation.mBackgroundSurface;
                float hideThreshold = animParams.getHideThreshold();
                SplitScreenAnimationSpec splitScreenAnimationSpec = new SplitScreenAnimationSpec(animation, null, backgourndSurface, hideThreshold);
                splitScreenAnimation.setStartCallback(startCallBack);
                splitScreenAnimation.setFinishCallback(finishCallBack);
                splitScreenAnimation.startAnimation(new LocalAnimationAdapter(splitScreenAnimationSpec, r.mWmService.mSurfaceAnimationRunner), false);
            }
        }

        public void startFullScreenAnim(ActivityRecord ar, VivoMultiLandsWinAnimation.AnimationParams animParams, float cornerRadius) {
            VivoMultiLandsWinSplitAnimation fullScreenAnim;
            if (ar == null || (fullScreenAnim = createFullScreenAnimation(ar.getTask(), true)) == null) {
                return;
            }
            SurfaceControl enterBackgourndSurface = fullScreenAnim.mBackgroundSurface;
            SplitScreenAnimationSpec enterSplitScreenAnimationSpec = new SplitScreenAnimationSpec(animParams.getAnimation(), null, enterBackgourndSurface, 1.0f);
            fullScreenAnim.setupAnimationSurface(cornerRadius, true, null);
            fullScreenAnim.startAnimation(new LocalAnimationAdapter(enterSplitScreenAnimationSpec, ar.mWmService.mSurfaceAnimationRunner), false);
        }

        public void startMoveAnimationToFullScreen(ActivityRecord enterActivityRecord, ActivityRecord exitActivityRecord, VivoMultiLandsWinAnimation.AnimationParams animParams, VivoMultiLandsWinAnimation.AnimationParams exitAnimParams, float cornerRadius) {
            if (enterActivityRecord != null && exitActivityRecord != null) {
                VivoMultiLandsWinSplitAnimation enterActivityRecordAnim = createEnterAnimation(enterActivityRecord, true);
                VivoMultiLandsWinSplitAnimation exitActivityRecordAnimation = createExitAnimation(exitActivityRecord);
                if (enterActivityRecordAnim != null && exitActivityRecordAnimation != null) {
                    enterActivityRecordAnim.setupAnimationSurface(cornerRadius, true, null);
                    exitActivityRecordAnimation.setupAnimationSurface(cornerRadius, false, new Point(exitActivityRecord.getBounds().left, exitActivityRecord.getBounds().top));
                    showBackgroundSurface(enterActivityRecordAnim, enterActivityRecord.mDisplayContent, false);
                    Animation enterAnimation = animParams.getAnimation();
                    SurfaceControl enterBackgourndSurface = enterActivityRecordAnim.mBackgroundSurface;
                    float hideThreshold = animParams.getHideThreshold();
                    SplitScreenAnimationSpec enterSplitScreenAnimationSpec = new SplitScreenAnimationSpec(enterAnimation, null, enterBackgourndSurface, hideThreshold);
                    enterActivityRecordAnim.startAnimation(new LocalAnimationAdapter(enterSplitScreenAnimationSpec, enterActivityRecord.mWmService.mSurfaceAnimationRunner), false);
                    Animation exitAnimation = exitAnimParams.getAnimation();
                    Point exitPoint = new Point(exitActivityRecord.getBounds().left, exitActivityRecord.getBounds().top);
                    SplitScreenAnimationSpec exitSplitScreenAnimationSpec = new SplitScreenAnimationSpec(exitAnimation, exitPoint);
                    exitActivityRecordAnimation.startAnimation(new LocalAnimationAdapter(exitSplitScreenAnimationSpec, enterActivityRecord.mWmService.mSurfaceAnimationRunner), false);
                    return;
                }
                VSlog.e(VivoMultiLandsWinSplitAnimation.TAG, "captureLayers failed, enter activityRecord: " + enterActivityRecord + " exit activityRecord: " + exitActivityRecord);
            }
        }

        public void startMultiTaskAnimation(Task enterTask, Task exitTask, VivoMultiLandsWinAnimation.AnimationParams enterAnimParams, VivoMultiLandsWinAnimation.AnimationParams exitAnimParams, boolean isDrawGaussBlur) throws Surface.OutOfResourcesException, IllegalArgumentException {
            if (enterTask == null || exitTask == null) {
                return;
            }
            VivoMultiLandsWinSplitAnimation enterTaskAnim = createEnterAnimation(enterTask, isDrawGaussBlur);
            VivoMultiLandsWinSplitAnimation exitTaskAnimation = createExitAnimation(exitTask);
            if (enterTaskAnim == null || exitTaskAnimation == null) {
                VSlog.e(VivoMultiLandsWinSplitAnimation.TAG, "captureLayers failed, enterTask: " + enterTask + " exitTask: " + exitTask);
                return;
            }
            enterTaskAnim.showAnimationSurface(0.0f);
            exitTaskAnimation.showAnimationSurface(0.0f);
            showBackgroundSurface(enterTaskAnim, enterTask.getDisplayContent(), false);
            SplitScreenAnimationSpec enterAnim = new SplitScreenAnimationSpec(enterAnimParams.getAnimation(), null, enterTaskAnim.mBackgroundSurface, enterAnimParams.getHideThreshold());
            SplitScreenAnimationSpec exitAnim = new SplitScreenAnimationSpec(exitAnimParams.getAnimation(), new Point(exitTask.getBounds().left, exitTask.getBounds().top));
            enterTaskAnim.startAnimation(new LocalAnimationAdapter(enterAnim, enterTask.mWmService.mSurfaceAnimationRunner), false);
            exitTaskAnimation.startAnimation(new LocalAnimationAdapter(exitAnim, exitTask.mWmService.mSurfaceAnimationRunner), false);
        }
    }

    public static class BlurWindowAnimation extends VivoMultiLandsWinSplitAnimation {
        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ void commitPendingTransaction() {
            super.commitPendingTransaction();
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ SurfaceControl getAnimationLeashParent() {
            return super.getAnimationLeashParent();
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ SurfaceControl getParentSurfaceControl() {
            return super.getParentSurfaceControl();
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ SurfaceControl.Transaction getPendingTransaction() {
            return super.getPendingTransaction();
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ SurfaceControl getSurfaceControl() {
            return super.getSurfaceControl();
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ int getSurfaceHeight() {
            return super.getSurfaceHeight();
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ int getSurfaceWidth() {
            return super.getSurfaceWidth();
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ SurfaceControl.Transaction getSyncTransaction() {
            return super.getSyncTransaction();
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ SurfaceControl.Builder makeAnimationLeash() {
            return super.makeAnimationLeash();
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ void onAnimationLeashCreated(SurfaceControl.Transaction transaction, SurfaceControl surfaceControl) {
            super.onAnimationLeashCreated(transaction, surfaceControl);
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ void onAnimationLeashLost(SurfaceControl.Transaction transaction) {
            super.onAnimationLeashLost(transaction);
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ void setFinishCallback(Runnable runnable) {
            super.setFinishCallback(runnable);
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ void setStartCallback(Runnable runnable) {
            super.setStartCallback(runnable);
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ void setupAnimationSurface(float f, boolean z, Point point) {
            super.setupAnimationSurface(f, z, point);
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ void showAnimationSurface(float f) {
            super.showAnimationSurface(f);
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ void showBgBufferSurface(ScreenCapture.ScreenshotHardwareBuffer screenshotHardwareBuffer, Point point) {
            super.showBgBufferSurface(screenshotHardwareBuffer, point);
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ void showBgColoredSurface(int i, Rect rect) throws Surface.OutOfResourcesException, IllegalArgumentException {
            super.showBgColoredSurface(i, rect);
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ void startAnimation(AnimationAdapter animationAdapter, boolean z) {
            super.startAnimation(animationAdapter, z);
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ void stopAnimation() {
            super.stopAnimation();
        }

        BlurWindowAnimation(WindowContainer container, HardwareBuffer buffer, Rect surfaceBounds, String name) {
            super(container, buffer, surfaceBounds.width(), surfaceBounds.height(), name);
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public void applyBufferToSurface(SurfaceControl sc, HardwareBuffer buffer) throws Surface.OutOfResourcesException, IllegalArgumentException {
            Bitmap bitmap = null;
            Bitmap blurBitmap = null;
            Canvas canvas = null;
            Surface surface = new Surface();
            surface.copyFrom(sc);
            Rect bounds = new Rect(0, 0, this.mWidth, this.mHeight);
            try {
                canvas = surface.lockCanvas(bounds);
            } catch (Surface.OutOfResourcesException | IllegalArgumentException e) {
                VSlog.i(VivoMultiLandsWinSplitAnimation.TAG, "lockCanvas exception");
            }
            if (canvas == null) {
                return;
            }
            try {
                canvas.setNightMode(0);
                canvas.drawColor(-1);
                bitmap = Bitmap.wrapHardwareBuffer(buffer, null).copy(Bitmap.Config.ARGB_8888, true);
                VivoMwCommonUtils.blurBitmap(this.mTaskStackContainers.mWmService.mContext, bitmap, 10.0f);
                canvas.drawBitmap(bitmap, (Rect) null, bounds, new Paint(5));
                canvas.drawColor(VivoMultiLandsWinSplitAnimation.COVER_COLOR);
                surface.unlockCanvasAndPost(canvas);
                surface.release();
            } finally {
                if (0 != 0 && !blurBitmap.isRecycled()) {
                    blurBitmap.recycle();
                }
                if (bitmap != null && !bitmap.isRecycled()) {
                    bitmap.recycle();
                }
                if (!buffer.isClosed()) {
                    buffer.close();
                }
            }
        }
    }

    public static class ExitTaskAnimation extends VivoMultiLandsWinSplitAnimation {
        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ void applyBufferToSurface(SurfaceControl surfaceControl, HardwareBuffer hardwareBuffer) {
            super.applyBufferToSurface(surfaceControl, hardwareBuffer);
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ void commitPendingTransaction() {
            super.commitPendingTransaction();
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ SurfaceControl getAnimationLeashParent() {
            return super.getAnimationLeashParent();
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ SurfaceControl getParentSurfaceControl() {
            return super.getParentSurfaceControl();
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ SurfaceControl.Transaction getPendingTransaction() {
            return super.getPendingTransaction();
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ SurfaceControl getSurfaceControl() {
            return super.getSurfaceControl();
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ int getSurfaceHeight() {
            return super.getSurfaceHeight();
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ int getSurfaceWidth() {
            return super.getSurfaceWidth();
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ SurfaceControl.Transaction getSyncTransaction() {
            return super.getSyncTransaction();
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ SurfaceControl.Builder makeAnimationLeash() {
            return super.makeAnimationLeash();
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ void onAnimationLeashLost(SurfaceControl.Transaction transaction) {
            super.onAnimationLeashLost(transaction);
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ void setFinishCallback(Runnable runnable) {
            super.setFinishCallback(runnable);
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ void setStartCallback(Runnable runnable) {
            super.setStartCallback(runnable);
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ void setupAnimationSurface(float f, boolean z, Point point) {
            super.setupAnimationSurface(f, z, point);
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ void showAnimationSurface(float f) {
            super.showAnimationSurface(f);
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ void showBgBufferSurface(ScreenCapture.ScreenshotHardwareBuffer screenshotHardwareBuffer, Point point) {
            super.showBgBufferSurface(screenshotHardwareBuffer, point);
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ void showBgColoredSurface(int i, Rect rect) throws Surface.OutOfResourcesException, IllegalArgumentException {
            super.showBgColoredSurface(i, rect);
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ void startAnimation(AnimationAdapter animationAdapter, boolean z) {
            super.startAnimation(animationAdapter, z);
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public /* bridge */ /* synthetic */ void stopAnimation() {
            super.stopAnimation();
        }

        ExitTaskAnimation(WindowContainer container, HardwareBuffer buffer, String name) {
            super(container, buffer, name);
        }

        @Override // com.android.server.wm.VivoMultiLandsWinSplitAnimation
        public void onAnimationLeashCreated(SurfaceControl.Transaction t, SurfaceControl leash) {
            t.setPosition(this.mSurfaceControl, 0.0f, 0.0f);
            t.setLayer(leash, VivoMultiLandsWinSplitAnimation.ANIMATION_LAYER_EXIT);
        }
    }

    private static class TmpValues {
        private static final int MATRIX_LENGTH = 9;
        final float[] floats;
        final Transformation transformation;

        private TmpValues() {
            this.transformation = new Transformation();
            this.floats = new float[9];
        }
    }

    private static class SplitScreenAnimationSpec implements LocalAnimationAdapter.AnimationSpec {
        private long mAnimDuration;
        private final Point mAnimPosition;
        private long mAnimStartOffset;
        private long mAnimStartTime;
        private final Animation mAnimation;
        private final WeakReference<SurfaceControl> mHideSurface;
        private float mHideThreshold;
        private boolean mIsHasHidedSurface;
        private final ThreadLocal<TmpValues> mThreadLocalTmps;

        /* JADX WARN: 'this' call moved to the top of the method (can break code semantics) */
        SplitScreenAnimationSpec(Animation animation) {
            this(animation, null, null, 0.0f);
        }

        /* JADX WARN: 'this' call moved to the top of the method (can break code semantics) */
        SplitScreenAnimationSpec(Animation animation, Point animPos) {
            this(animation, animPos, null, 0.0f);
        }

        SplitScreenAnimationSpec(Animation animation, Point animPos, SurfaceControl hideSurface, float hideThreshold) {
            this.mAnimStartTime = 0L;
            this.mAnimStartOffset = 0L;
            this.mAnimDuration = 0L;
            this.mAnimPosition = new Point();
            this.mIsHasHidedSurface = false;
            this.mThreadLocalTmps = ThreadLocal.withInitial(new Supplier<TmpValues>() { // from class: com.android.server.wm.VivoMultiLandsWinSplitAnimation.SplitScreenAnimationSpec.1
                /* JADX WARN: Can't rename method to resolve collision */
                @Override // java.util.function.Supplier
                public TmpValues get() {
                    return new TmpValues();
                }
            });
            this.mHideThreshold = 0.0f;
            this.mAnimation = animation;
            if (animPos != null) {
                this.mAnimPosition.set(animPos.x, animPos.y);
            }
            this.mHideSurface = new WeakReference<>(hideSurface);
            if (hideSurface == null) {
                return;
            }
            this.mAnimStartTime = animation.getStartTime();
            this.mAnimStartOffset = animation.getStartOffset();
            this.mAnimDuration = animation.computeDurationHint();
            this.mHideThreshold = hideThreshold;
        }

        public void dump(PrintWriter pw, String prefix) {
        }

        public void dumpDebugInner(ProtoOutputStream proto) {
        }

        public void writeToProtoInner(ProtoOutputStream proto) {
        }

        public long getDuration() {
            return this.mAnimation.computeDurationHint();
        }

        public void apply(SurfaceControl.Transaction t, SurfaceControl leash, long currentPlayTime) {
            TmpValues tmp = this.mThreadLocalTmps.get();
            tmp.transformation.clear();
            this.mAnimation.getTransformation(currentPlayTime, tmp.transformation);
            tmp.transformation.getMatrix().postTranslate(this.mAnimPosition.x, this.mAnimPosition.y);
            t.setMatrix(leash, tmp.transformation.getMatrix(), tmp.floats);
            t.setAlpha(leash, tmp.transformation.getAlpha());
            if (tmp.transformation.hasClipRect()) {
                t.setWindowCrop(leash, tmp.transformation.getClipRect());
            }
            setHideSurfaceAlpha(t, tmp.transformation.getAlpha());
            hideSurface(t, currentPlayTime);
        }

        private void setHideSurfaceAlpha(SurfaceControl.Transaction t, float alpha) {
            if (this.mHideSurface.get() != null && !this.mIsHasHidedSurface) {
                t.setAlpha(this.mHideSurface.get(), alpha);
            }
        }

        private void hideSurface(SurfaceControl.Transaction transaction, long currentPlayTime) {
            if (this.mHideSurface.get() != null && !this.mIsHasHidedSurface && this.mAnimDuration > 0 && this.mHideThreshold > 0.0f && ((currentPlayTime - (this.mAnimStartTime + this.mAnimStartOffset)) * 1.0f) / this.mAnimDuration >= this.mHideThreshold) {
                transaction.hide(this.mHideSurface.get());
                this.mIsHasHidedSurface = true;
            }
        }
    }
}
