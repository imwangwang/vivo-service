package com.android.server.multilandswin.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.util.VivoMwUtils;
import android.view.Surface;
import android.view.SurfaceControl;
import com.android.server.FgThread;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.IVivoMlTaskBgController;
import com.android.server.wm.Task;
import com.android.server.wm.VivoMultiLandsWindowService;
import java.util.function.Consumer;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class BackgroundController implements IVivoMlTaskBgController {
    private static final float BACKGROUND_DIM_COVER_ALPHA = 1.0f;
    private static final float BACKGROUND_DIM_MIDDLE_ALPHA = 0.3f;
    private static final long BACKGROUND_HIDING_ANIMATION_DURATION = 250;
    private static final long BACKGROUND_MIDDLE_TO_SECONDARY_ANIMATION_START_DELAY = 200;
    private static final long BACKGROUND_SHOWING_ANIMATION_DURATION = 200;
    private static final int NIGHT_MODE_DEFAULT = -1;
    private static final int NIGHT_MODE_FALSE = 0;
    private static final int NIGHT_MODE_TRUE = 1;
    private static final String TAG = "VivoMultiLandsBgController";
    private SurfaceControl mAppAnimationLayer;
    private ValueAnimator mBackgroundAlphaAnimator;
    private Runnable mStartAlphaAnimationTask;
    private Task mTask;
    private SurfaceControl mTaskBackground;
    private SurfaceControl mTaskBackgroundDim;
    private SurfaceControl mTaskBackgroundNavDim;
    private final SurfaceControl.Transaction mTransaction = new SurfaceControl.Transaction();
    private int mTaskNavDimHeight = 0;
    private float mBgDimalpha = 0.0f;
    private boolean mMiddle = true;
    private int mNightModeState = -1;
    private boolean mInVivoMultiTaskMode = false;
    private Object mLock = new Object();
    private int mBgWidth = 0;
    private int mBgHeight = 0;
    private Runnable mPostDrawBackground = new Runnable() { // from class: com.android.server.multilandswin.ui.BackgroundController$$ExternalSyntheticLambda2
        @Override // java.lang.Runnable
        public final void run() {
            this.f$0.lambda$new$0();
        }
    };

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() {
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayIdForMultiLands());
        if (service == null || service.getWallPaper() == null) {
            return;
        }
        VSlog.d(TAG, "postDrawBackground in fg thread");
        drawBackground(service.getWallPaper().getBounds().width(), service.getWallPaper().getBounds().height(), false);
    }

    public BackgroundController(Task task) {
        this.mTask = task;
        initAnimator();
    }

    public void fillTaskBackground() {
        final VivoMultiLandsWindowService vivoMultiLandsWindowService = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayIdForMultiLands());
        final ActivityRecord activityRecord = this.mTask.topRunningActivity(false);
        if (vivoMultiLandsWindowService == null || activityRecord == null) {
            return;
        }
        if (vivoMultiLandsWindowService.getFoldMode() != 1) {
            VSlog.d(TAG, "fillTaskBackground task = " + this.mTask + ", not expand, return.");
            return;
        }
        if (vivoMultiLandsWindowService.isKeyguardLocked() || vivoMultiLandsWindowService.isKeyguardLockedAndOccluded()) {
            VSlog.d(TAG, "fillTaskBackground isKeyguardLocked = " + vivoMultiLandsWindowService.isKeyguardLocked() + ", isKeyguardLockedAndOccluded = " + vivoMultiLandsWindowService.isKeyguardLockedAndOccluded());
            return;
        }
        final int iWidth = this.mTask.getBounds().width();
        final int iHeight = this.mTask.getBounds().height();
        final boolean zIsNightMode = vivoMultiLandsWindowService.isNightMode(activityRecord);
        boolean zInVivoMultiTaskWindowingMode = vivoMultiLandsWindowService.inVivoMultiTaskWindowingMode();
        boolean z = (this.mBgWidth == iWidth && this.mBgHeight == iHeight) ? false : true;
        boolean z2 = this.mNightModeState != zIsNightMode;
        boolean z3 = this.mInVivoMultiTaskMode != zInVivoMultiTaskWindowingMode;
        if (this.mTaskBackground != null && !z && !z2 && !z3) {
            VSlog.d(TAG, "fillTaskBackground task = " + this.mTask + ", mTaskBackground: " + this.mTaskBackground + ", isBgSizeChanged: " + z + ", isNightModeChanged：" + z2 + ", isVivoMultiTaskModeChanged: " + z3 + ", return.");
            return;
        }
        this.mNightModeState = zIsNightMode ? 1 : 0;
        this.mBgWidth = iWidth;
        this.mBgHeight = iHeight;
        this.mInVivoMultiTaskMode = zInVivoMultiTaskWindowingMode;
        new Consumer() { // from class: com.android.server.multilandswin.ui.BackgroundController$$ExternalSyntheticLambda5
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                this.f$0.lambda$fillTaskBackground$1(iWidth, iHeight, vivoMultiLandsWindowService, zIsNightMode, activityRecord, (SurfaceControl.Transaction) obj);
            }
        }.accept(this.mTransaction);
        this.mTransaction.apply();
        drawBackground(iWidth, iHeight, true);
        VSlog.d(TAG, "fillTaskBackground task = " + this.mTask + ", width: " + iWidth + ", height: " + iHeight + ", nightMode: " + this.mNightModeState);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$fillTaskBackground$1(int width, int height, VivoMultiLandsWindowService service, boolean isNight, ActivityRecord topActivity, SurfaceControl.Transaction transaction) {
        if (this.mTaskBackground == null) {
            synchronized (this.mTransaction) {
                if (this.mTaskBackground == null) {
                    this.mTaskBackground = new SurfaceControl.Builder().setBufferSize(width, height).setName("MultiLands_Background").build();
                    this.mTaskBackgroundDim = new SurfaceControl.Builder().setParent(this.mTaskBackground).setColorLayer().setName("MultiLands_Background_Dim").build();
                    this.mAppAnimationLayer = new SurfaceControl.Builder().setParent(this.mTaskBackground).setBufferSize(width, height).setName("MultiLands_App_Animation").build();
                    transaction.setLayer(this.mTaskBackgroundDim, 1).setAlpha(this.mTaskBackgroundDim, BACKGROUND_DIM_MIDDLE_ALPHA).show(this.mTaskBackgroundDim);
                    transaction.setLayer(this.mAppAnimationLayer, 3).show(this.mAppAnimationLayer);
                }
            }
        }
        if (service.inVivoMultiTaskWindowingMode()) {
            removeNavDim();
        } else {
            createOrResetNavDim(transaction, isNight, service.getNavHeight(), width, height);
        }
        String packageName = topActivity.packageName;
        int dimColor = service.getMultiLandsBgDimColor(packageName, isNight);
        transaction.setColor(this.mTaskBackgroundDim, new float[]{Color.red(dimColor) / 255.0f, Color.green(dimColor) / 255.0f, Color.blue(dimColor) / 255.0f});
        transaction.setBufferSize(this.mTaskBackground, width, height);
        transaction.setWindowCrop(this.mTaskBackground, new Rect(0, 0, width, height));
        transaction.reparent(this.mTaskBackground, this.mTask.getSurfaceControl());
        transaction.setLayer(this.mTaskBackground, -86);
        transaction.show(this.mTaskBackground);
    }

    public void drawBackground(int width, int height, boolean postDraw) {
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayIdForMultiLands());
        if (service != null) {
            if (service.isFoldableDevice() && !service.isVirtualDevice()) {
                return;
            }
            if (this.mTaskBackground == null) {
                VSlog.d(TAG, "draw background but task background surface is null, return");
                return;
            }
            VSlog.d(TAG, "draw background, wallpaper = " + service.getWallPaper() + ", width: " + width + ", height: " + height);
            if (service.getWallPaper() == null || service.getWallPaper().getBitmap() == null) {
                service.loadWallpaper();
                return;
            }
            service.getWallPaper().setBounds(new Rect(0, 0, width, height));
            if (postDraw) {
                VSlog.d(TAG, "draw background in fgthread");
                FgThread.getHandler().removeCallbacks(this.mPostDrawBackground);
                FgThread.getHandler().post(this.mPostDrawBackground);
                return;
            }
            try {
                Surface surface = new Surface(this.mTaskBackground);
                Canvas canvas = surface.lockHardwareCanvas();
                service.getWallPaper().draw(canvas);
                surface.unlockCanvasAndPost(canvas);
                surface.release();
            } catch (Exception e) {
                VSlog.w(TAG, "draw background for task error." + e.getMessage());
            }
            VSlog.d(TAG, "draw background finished.");
        }
    }

    public boolean removeNavDim() {
        if (this.mTaskBackgroundNavDim != null) {
            synchronized (this.mTransaction) {
                this.mTransaction.remove(this.mTaskBackgroundNavDim);
                this.mTaskBackgroundNavDim = null;
                this.mTransaction.apply();
                VSlog.i(TAG, "updateNavDim, remove it");
            }
            return true;
        }
        return false;
    }

    private boolean createOrResetNavDim(SurfaceControl.Transaction t, boolean isNightMode, int navHeight, int width, int height) {
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayIdForMultiLands());
        if (service == null || navHeight == 0 || !service.isFoldableDevice()) {
            return false;
        }
        synchronized (this.mTransaction) {
            if (this.mTaskBackgroundNavDim == null) {
                this.mTaskBackgroundNavDim = new SurfaceControl.Builder().setParent(this.mTaskBackground).setColorLayer().setName("MultiLands_Background_NAV_Dim").build();
                t.setLayer(this.mTaskBackgroundNavDim, 2).setAlpha(this.mTaskBackgroundNavDim, this.mBgDimalpha).show(this.mTaskBackgroundNavDim);
            }
        }
        t.setColor(this.mTaskBackgroundNavDim, isNightMode ? VivoMultiLandsConstants.RGB_BLACK : VivoMultiLandsConstants.RGB_WHITE);
        t.setWindowCrop(this.mTaskBackgroundNavDim, new Rect(0, (height - navHeight) - 1, width, height));
        return true;
    }

    public void clearTaskBackground() {
        Consumer<SurfaceControl.Transaction> action = new Consumer() { // from class: com.android.server.multilandswin.ui.BackgroundController$$ExternalSyntheticLambda0
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                this.f$0.lambda$clearTaskBackground$2((SurfaceControl.Transaction) obj);
            }
        };
        action.accept(this.mTask.getPendingTransaction());
        VSlog.d(TAG, "clearTaskBackground task = " + this.mTask);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$clearTaskBackground$2(SurfaceControl.Transaction transaction) {
        if (this.mTaskBackground != null) {
            transaction.hide(this.mTaskBackground);
            transaction.reparent(this.mTaskBackground, null);
            this.mBgDimalpha = 0.0f;
            this.mMiddle = true;
            this.mTaskBackground = null;
            this.mTaskBackgroundDim = null;
            this.mTaskBackgroundNavDim = null;
            this.mAppAnimationLayer = null;
            this.mBgWidth = 0;
            this.mBgHeight = 0;
        }
    }

    public void initAnimator() {
        this.mBackgroundAlphaAnimator = ValueAnimator.ofFloat(1.0f, BACKGROUND_DIM_MIDDLE_ALPHA);
        this.mBackgroundAlphaAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { // from class: com.android.server.multilandswin.ui.BackgroundController.1
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public void onAnimationUpdate(ValueAnimator animation) {
                BackgroundController.this.setAlpha(null, ((Float) animation.getAnimatedValue()).floatValue());
            }
        });
        this.mBackgroundAlphaAnimator.addListener(new AnimatorListenerAdapter() { // from class: com.android.server.multilandswin.ui.BackgroundController.2
            @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
            public void onAnimationEnd(Animator animation) {
                BackgroundController.this.setAlpha(null, BackgroundController.this.mMiddle ? BackgroundController.BACKGROUND_DIM_MIDDLE_ALPHA : 1.0f);
            }
        });
    }

    private void setAlpha(float alpha) {
        setAlpha(this.mTask.getPendingTransaction(), alpha);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setAlpha(SurfaceControl.Transaction t, final float alpha) {
        Consumer<SurfaceControl.Transaction> action = new Consumer() { // from class: com.android.server.multilandswin.ui.BackgroundController$$ExternalSyntheticLambda3
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                this.f$0.lambda$setAlpha$3(alpha, (SurfaceControl.Transaction) obj);
            }
        };
        if (t == null) {
            synchronized (this.mTransaction) {
                action.accept(this.mTransaction);
                this.mTransaction.apply();
            }
            return;
        }
        action.accept(t);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setAlpha$3(float alpha, SurfaceControl.Transaction transaction) {
        if (this.mTaskBackgroundDim != null) {
            if (this.mTaskBackgroundNavDim != null) {
                transaction.setAlpha(this.mTaskBackgroundNavDim, alpha);
            }
            transaction.setAlpha(this.mTaskBackgroundDim, alpha);
            this.mBgDimalpha = alpha;
        }
    }

    public void changeTaskBackgroundAlpha(final boolean isMiddle, boolean withAnim) {
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayIdForMultiLands());
        if (service == null) {
            return;
        }
        if (service.isFoldableDevice()) {
            synchronized (this.mLock) {
                if (this.mBgDimalpha != 1.0f) {
                    setAlpha(1.0f);
                }
            }
            return;
        }
        VSlog.d(TAG, "changeTaskBackgroundAlpha isMiddle: " + isMiddle + ", mMiddle: " + this.mMiddle + ", withAnim: " + withAnim);
        if (this.mStartAlphaAnimationTask != null) {
            service.mHandler.removeCallbacks(this.mStartAlphaAnimationTask);
        }
        if (withAnim) {
            this.mStartAlphaAnimationTask = new Runnable() { // from class: com.android.server.multilandswin.ui.BackgroundController$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$changeTaskBackgroundAlpha$4(isMiddle);
                }
            };
            service.mHandler.postDelayed(this.mStartAlphaAnimationTask, isMiddle ? 0L : 200L);
        } else {
            changeTaskBackgroundAlphaNoAnim(isMiddle);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: changeTaskBackgroundAlphaWithAnim, reason: merged with bridge method [inline-methods] */
    public void lambda$changeTaskBackgroundAlpha$4(boolean isMiddle) {
        synchronized (this.mLock) {
            if (this.mMiddle != isMiddle) {
                this.mMiddle = isMiddle;
                if (isMiddle) {
                    this.mBackgroundAlphaAnimator.setDuration(200L);
                    this.mBackgroundAlphaAnimator.start();
                } else {
                    this.mBackgroundAlphaAnimator.setDuration(BACKGROUND_HIDING_ANIMATION_DURATION);
                    this.mBackgroundAlphaAnimator.reverse();
                }
            }
        }
    }

    public void changeTaskBackgroundAlphaForEmbedding(float alpha) {
        synchronized (this.mLock) {
            if (this.mBgDimalpha != alpha) {
                setAlpha(alpha);
            }
        }
    }

    private void changeTaskBackgroundAlphaNoAnim(boolean isMiddle) {
        synchronized (this.mLock) {
            if (this.mMiddle != isMiddle) {
                this.mMiddle = isMiddle;
                setAlpha(isMiddle ? BACKGROUND_DIM_MIDDLE_ALPHA : 1.0f);
            }
        }
    }

    public void changeTaskBackgroundAlphaNoAnimForWx() {
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayIdForMultiLands());
        if (service == null) {
            return;
        }
        if (this.mStartAlphaAnimationTask != null) {
            service.mHandler.removeCallbacks(this.mStartAlphaAnimationTask);
        }
        synchronized (this.mLock) {
            this.mMiddle = false;
            setAlpha(1.0f);
        }
    }

    public void updateNavBarDim(boolean isNightMode, boolean isMiddle) {
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayIdForMultiLands());
        if (service == null) {
            return;
        }
        boolean navChanged = updateNavDim(service.getNavHeight(), isNightMode);
        if (navChanged) {
            changeTaskBackgroundAlpha(isMiddle, true);
        }
    }

    private boolean updateNavDim(final int navHeight, final boolean isNightMode) {
        VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayIdForMultiLands());
        if (service == null || this.mTaskBackground == null || !service.isFoldableDevice()) {
            return false;
        }
        if (navHeight == 0 || service.inVivoMultiTaskWindowingMode()) {
            return removeNavDim();
        }
        if (navHeight == this.mTaskNavDimHeight && this.mNightModeState == isNightMode && this.mTaskBackgroundNavDim != null) {
            return false;
        }
        VSlog.i(TAG, "updateNavDim, mTask: " + this.mTask + " navHeihgt = " + navHeight + " isNightMode = " + isNightMode);
        this.mTaskNavDimHeight = navHeight;
        final boolean[] createOrReset = new boolean[1];
        Consumer<SurfaceControl.Transaction> action = new Consumer() { // from class: com.android.server.multilandswin.ui.BackgroundController$$ExternalSyntheticLambda6
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                this.f$0.lambda$updateNavDim$5(createOrReset, isNightMode, navHeight, (SurfaceControl.Transaction) obj);
            }
        };
        action.accept(this.mTask.getPendingTransaction());
        return createOrReset[0];
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateNavDim$5(boolean[] createOrReset, boolean isNightMode, int navHeight, SurfaceControl.Transaction transaction) {
        int width = this.mTask.getBounds().width();
        int height = this.mTask.getBounds().height();
        createOrReset[0] = createOrResetNavDim(transaction, isNightMode, navHeight, width, height);
    }

    public int getNavDimColor() {
        VSlog.i(TAG, "getNavDimColor = " + (this.mNightModeState == 1 ? "0x000000" : "0xffffff"));
        return this.mNightModeState == 1 ? 0 : 16777215;
    }

    public void setWallpaperBackgroundVisibility(boolean visible) {
        if (VivoMwUtils.LOG_SWITCH) {
            VSlog.d(TAG, "setWallpaperBackgroundVisibility visible: " + visible + ", task: " + this.mTask);
        }
        if (visible) {
            fillTaskBackground();
        } else {
            clearTaskBackground();
        }
    }

    public SurfaceControl getAppAnimationLayer() {
        return this.mAppAnimationLayer;
    }

    public void responseToKeyguardForMultiLandsBg(final boolean keyguardShowing) {
        final VivoMultiLandsWindowService service = VivoMultiLandsWindowService.getInstance(this.mTask.getDisplayIdForMultiLands());
        if (service != null && this.mTaskBackground != null && this.mTaskBackgroundDim != null) {
            Consumer<SurfaceControl.Transaction> action = new Consumer() { // from class: com.android.server.multilandswin.ui.BackgroundController$$ExternalSyntheticLambda1
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    this.f$0.lambda$responseToKeyguardForMultiLandsBg$6(keyguardShowing, service, (SurfaceControl.Transaction) obj);
                }
            };
            synchronized (this.mTransaction) {
                action.accept(this.mTransaction);
                this.mTransaction.apply();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$responseToKeyguardForMultiLandsBg$6(boolean keyguardShowing, VivoMultiLandsWindowService service, SurfaceControl.Transaction transaction) {
        if (this.mTaskBackground != null) {
            if (keyguardShowing) {
                transaction.hide(this.mTaskBackground);
            } else if ((service.isFoldableDevice() && !service.isVirtualDevice()) || (service.isInPadMode() && service.isLandScapeOrientation(this.mTask))) {
                transaction.show(this.mTaskBackground);
            }
        }
    }

    public boolean hasNavDim() {
        return hasBackground() && this.mTaskBackgroundNavDim != null;
    }

    public boolean hasBackground() {
        return this.mTaskBackgroundDim != null;
    }

    public void removeDrawBackgroundRunnable() {
        VSlog.i(TAG, "removeDrawBackgroundRunnable, mTask: " + this.mTask);
        FgThread.getHandler().removeCallbacks(this.mPostDrawBackground);
    }
}
