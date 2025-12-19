package com.android.server.wm;

import android.R;
import android.app.IWallpaperManagerCallback;
import android.app.WallpaperColors;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.database.SQLException;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.net.Uri;
import android.os.Debug;
import android.os.FtBuild;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Message;
import android.os.RemoteException;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.view.LayoutInflater;
import android.view.Surface;
import android.view.SurfaceControl;
import android.view.ViewGroup;
import android.view.WindowManager;
import com.android.server.policy.IVivoRatioControllerUtils;
import com.android.server.policy.VivoRatioControllerUtilsImpl;
import com.vivo.services.vboost.VBoostConstants;
import java.util.function.Consumer;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoWmsFoldUiUtil implements IVivoWmsFoldUiUtil {
    public static final String COLON_SEPARATOR = ":";
    public static final String COMMA_SEPARATOR = ",";
    public static final String FIRST_USE_FOLDATIO = "first_use_foldratio";
    public static final int MSG_UPDATE_WALLPAPER = 1;
    private static final String NAV_BAR_STATE = "navigation_gesture_on";
    public static final String RATIO_POS_RECORD = "ratio_pos_record";
    private static final String VIVO_FOLD_RATIO_POLICY_BROADCAST = "com.vivo.tips.framework.SMART_NOTIFICATION_V2";
    private static Handler sHandler;
    private ActivityTaskManagerService mAtms;
    private Bitmap mBlurBitmap;
    private Context mContext;
    private int mHashCode;
    public SurfaceControl mLastRatioSurfaceControl;
    private VivoRatioOperateView mLeftPosView;
    private Surface mRatioSurface;
    private VivoRatioOperateView mRightPosView;
    private SurfaceControl mTaskTarget;
    private BitmapDrawable mWallpaperDrawable;
    private WindowManagerService mWms;
    WindowManager wm;
    private static float BACKGROUND_WALLPAPER_BLUR_SCALE = 0.3f;
    private static int BACKGROUND_WALLPAPER_BLUR_RADIUS = 80;
    public static boolean IS_VOS = FtBuild.getOsName().equals("vos");
    private static VivoWmsFoldUiUtil sInstance = null;
    private static final ArrayMap<String, Integer> sPosMap = new ArrayMap<>();
    private boolean isInRatioMode = false;
    private final String TAG = "VivoWmsFoldUiUtil";
    private final SurfaceControl.Transaction mTransaction = new SurfaceControl.Transaction();
    private Rect mTmpBounds = new Rect();
    private Rect mLastBounds = new Rect();
    private int mLastLOrien = -1;
    private int mLastROrien = -1;
    private final Object object = new Object();
    private boolean mFirstUseFoldRatio = false;
    private IWallpaperManagerCallback mWallpaperCallback = new IWallpaperManagerCallback.Stub() { // from class: com.android.server.wm.VivoWmsFoldUiUtil.1
        public void onWallpaperChanged() throws RemoteException {
            VSlog.d("VivoWmsFoldUiUtil", "onWallpaperChanged.");
            VivoWmsFoldUiUtil.this.mHandler.sendEmptyMessageDelayed(1, 1000L);
        }

        public void onWallpaperColorsChanged(WallpaperColors colors, int which, int userId) throws RemoteException {
        }
    };
    private final Object mSettingsLock = new Object();
    private final Object mLock = new Object();
    private Runnable mRunnableSendBroadcast = new Runnable() { // from class: com.android.server.wm.VivoWmsFoldUiUtil.8
        @Override // java.lang.Runnable
        public void run() throws Resources.NotFoundException {
            VivoWmsFoldUiUtil.this.sendBroadcastNotice();
        }
    };
    private boolean mGlobalGestureState = false;
    private IVivoRatioControllerUtils mVivoRatioControllerUtils = VivoRatioControllerUtilsImpl.getInstance();
    private Handler mHandler = getFoldPosHandlerInstance();

    public static synchronized VivoWmsFoldUiUtil getInstance() {
        if ((FOLDABLE_DEVICE_SUPPORT || PAD_DEVICE_SUPPORT) && sInstance == null) {
            sInstance = new VivoWmsFoldUiUtil();
        }
        return sInstance;
    }

    public void init(Context context, WindowManagerService wms) {
        this.mContext = context;
        this.mWms = wms;
        this.mAtms = wms.mAtmService;
        this.wm = (WindowManager) this.mContext.getSystemService("window");
        initSettings2Map();
        this.mFirstUseFoldRatio = Settings.Global.getInt(this.mContext.getContentResolver(), FIRST_USE_FOLDATIO, 0) == 0;
        if (IS_VOS) {
            registerNavBarSettingObserver();
        }
    }

    public void updateSurfaceForFoldRatio(Task focus, String pkg, boolean show, SurfaceControl.Transaction t) {
        try {
            writeMap2Settings();
            if (show) {
                float userRatioForFold = this.mVivoRatioControllerUtils.getRatioPolicyForFold(pkg);
                float daviceFullRatio = getPadFoldFullRatio(this.mContext);
                if (userRatioForFold != daviceFullRatio && show) {
                    updateBackgroundSurface(focus, show, t);
                }
            } else if (!show) {
                updateBackgroundSurface(focus, show, t);
            }
        } catch (Exception e) {
            VSlog.e("VivoWmsFoldUiUtil", "updateSurfaceForFoldRatio e:" + e);
        }
    }

    public void updateBackgroundSurface(final Task task, final boolean show, SurfaceControl.Transaction t) {
        if (this.mFirstUseFoldRatio && !IS_VOS) {
            Settings.Global.putInt(this.mContext.getContentResolver(), FIRST_USE_FOLDATIO, 1);
            this.mFirstUseFoldRatio = false;
            this.mHandler.post(this.mRunnableSendBroadcast);
        }
        if (this.mAtms.mVivoSplitScreenManager.getRootStageTask() == task) {
            VSlog.i("VivoWmsFoldUiUtil", "ratio task not support split root task");
            return;
        }
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                Consumer<SurfaceControl.Transaction> action = new Consumer() { // from class: com.android.server.wm.VivoWmsFoldUiUtil$$ExternalSyntheticLambda0
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) throws Throwable {
                        this.f$0.lambda$updateBackgroundSurface$0(task, show, (SurfaceControl.Transaction) obj);
                    }
                };
                if (t != null) {
                    synchronized (this.mTransaction) {
                        VSlog.d("VivoWmsFoldUiUtil", "will accept");
                        action.accept(t);
                    }
                } else {
                    synchronized (this.mTransaction) {
                        VSlog.d("VivoWmsFoldUiUtil", "t == null, accept ");
                        action.accept(this.mTransaction);
                        this.mTransaction.apply();
                    }
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateBackgroundSurface$0(Task task, boolean show, SurfaceControl.Transaction transaction) throws Throwable {
        SurfaceControl mRatioSurfaceControl = task != null ? task.getRatioSurface() : null;
        if (task == null || !show) {
            if (this.mLastRatioSurfaceControl != null && !show) {
                transaction.hide(this.mLastRatioSurfaceControl);
                this.mLastRatioSurfaceControl = null;
                this.mTaskTarget = null;
                VSlog.d("VivoWmsFoldUiUtil", "updateBackgroundSurface hide target=" + this.mTaskTarget + " callers=" + Debug.getCallers(10));
                return;
            }
            return;
        }
        new Rect();
        Rect bounds = task.getBounds();
        ifNeedFlip(bounds, task);
        boolean boundsChanged = false;
        boolean hashChanged = false;
        boolean newSurface = false;
        this.mTmpBounds = task.getLastRatioBounds();
        VSlog.i("VivoWmsFoldUiUtil", "updateBackgroundSurface come in  bounds=" + bounds + " mTmpBounds=" + this.mTmpBounds + " mLastBounds=" + this.mLastBounds + " mRatioSurfaceControl=" + mRatioSurfaceControl + " mLastRatioSurfaceControl=" + this.mLastRatioSurfaceControl + " task =" + task);
        if (!bounds.equals(this.mLastBounds)) {
            this.mLastBounds.set(bounds);
            VSlog.i("VivoWmsFoldUiUtil", "lastBoundsChanged, updateWallpaper");
            updateWallPaper(bounds.width(), bounds.height());
        }
        if (!bounds.equals(this.mTmpBounds)) {
            task.setLastRatioBounds(bounds);
            if (mRatioSurfaceControl != null) {
                VSlog.i("VivoWmsFoldUiUtil", "mRatioSurfaceControl!= null so remove ");
                transaction.remove(mRatioSurfaceControl);
                mRatioSurfaceControl = null;
                task.setRatioSurface((SurfaceControl) null);
                boundsChanged = true;
            }
            VSlog.i("VivoWmsFoldUiUtil", "updateBackgroundSurface boundsChanged=" + boundsChanged);
        }
        boolean drawableUpdated = false;
        if (this.mWallpaperDrawable != null) {
            Rect drawableBounds = this.mWallpaperDrawable.getBounds();
            VSlog.i("VivoWmsFoldUiUtil", "mWallpaperDrawable != null drawableBounds =  " + drawableBounds);
            if (!bounds.equals(drawableBounds) && bounds.equals(this.mLastBounds) && bounds.equals(this.mTmpBounds)) {
                VSlog.i("VivoWmsFoldUiUtil", "updateBackgroundSurface drawableBounds=" + drawableBounds + " bounds=" + bounds);
                updateWallPaper(bounds.width(), bounds.height());
                if (mRatioSurfaceControl != null) {
                    transaction.remove(mRatioSurfaceControl);
                    mRatioSurfaceControl = null;
                    task.setRatioSurface((SurfaceControl) null);
                    drawableUpdated = true;
                }
            }
        }
        if (this.mWallpaperDrawable != null && this.mHashCode != this.mWallpaperDrawable.getBitmap().hashCode()) {
            VSlog.i("VivoWmsFoldUiUtil", "mWallpaperDrawable != null && mHashCode != mWallpaperDrawable.getBitmap().hashCode()");
            if (mRatioSurfaceControl != null) {
                transaction.remove(mRatioSurfaceControl);
                mRatioSurfaceControl = null;
                task.setRatioSurface((SurfaceControl) null);
                hashChanged = true;
                VSlog.i("VivoWmsFoldUiUtil", "wallpaperChanged, updateWallpaper: mHashCode=" + this.mHashCode);
            }
        }
        if (mRatioSurfaceControl == null) {
            synchronized (this.mTransaction) {
                mRatioSurfaceControl = new SurfaceControl.Builder().setBufferSize(bounds.width(), bounds.height()).setName("FoldRatio_Background").build();
                task.setRatioSurface(mRatioSurfaceControl);
                newSurface = true;
            }
        }
        if (drawableUpdated || boundsChanged || hashChanged || newSurface || this.mLastRatioSurfaceControl == null) {
            VSlog.i("VivoWmsFoldUiUtil", "drawableUpdated || boundsChanged || hashChanged || newSurface || mLastRatioSurfaceControl == null");
            transaction.setBufferSize(mRatioSurfaceControl, bounds.width(), bounds.height());
            transaction.setWindowCrop(mRatioSurfaceControl, bounds);
            transaction.reparent(mRatioSurfaceControl, task.getSurfaceControl());
            transaction.setLayer(mRatioSurfaceControl, -1);
            transaction.setTrustedOverlay(mRatioSurfaceControl, true);
            transaction.show(mRatioSurfaceControl);
            writeContent(bounds.width(), bounds.height(), mRatioSurfaceControl);
            this.mTaskTarget = task.getSurfaceControl();
            this.mLastRatioSurfaceControl = mRatioSurfaceControl;
        }
        VSlog.d("VivoWmsFoldUiUtil", "updateBackgroundSurface show target=" + this.mTaskTarget + " bounds=" + bounds + " callers=" + Debug.getCallers(10));
    }

    boolean ifNeedFlip(Rect outBounds, Task task) {
        DisplayContent dc = task.mDisplayContent;
        ActivityRecord ac = dc.getVivoTopFixedLaunchingApp();
        if (task.isInTask(ac) != null) {
            Rect tmp = new Rect(outBounds);
            outBounds.set(tmp.top, tmp.left, tmp.top + tmp.height(), tmp.left + tmp.width());
            return true;
        }
        return false;
    }

    void writeContent(int width, int height, SurfaceControl mRatioSurfaceControl) throws Throwable {
        if (mRatioSurfaceControl == null) {
            VSlog.d("VivoWmsFoldUiUtil", "draw background but task background surface is null, return");
            return;
        }
        if (this.mWallpaperDrawable == null || this.mWallpaperDrawable.getBitmap() == null) {
            loadWallpaper(width, height, "writeContent", mRatioSurfaceControl);
            return;
        }
        Surface surface = new Surface(mRatioSurfaceControl);
        try {
            try {
                Rect bounds = new Rect(0, 0, width, height);
                VSlog.d("VivoWmsFoldUiUtil", "writeContent bounds:" + bounds + " mWallpaperDrawable=" + this.mWallpaperDrawable + " mWallpaperDrawable.getBitmap().hashCode()=" + (this.mWallpaperDrawable != null ? Integer.valueOf(this.mWallpaperDrawable.getBitmap().hashCode()) : null));
                Canvas canvas = surface.lockCanvas(bounds);
                this.mWallpaperDrawable.draw(canvas);
                this.mHashCode = this.mWallpaperDrawable.getBitmap().hashCode();
                surface.unlockCanvasAndPost(canvas);
            } catch (Exception e) {
                VSlog.w("VivoWmsFoldUiUtil", "draw background for task error." + e);
            }
        } finally {
            surface.release();
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:58:0x0127  */
    /* JADX WARN: Removed duplicated region for block: B:68:0x014b  */
    /* JADX WARN: Removed duplicated region for block: B:76:0x0145 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void loadWallpaper(int r17, int r18, java.lang.String r19, android.view.SurfaceControl r20) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 342
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoWmsFoldUiUtil.loadWallpaper(int, int, java.lang.String, android.view.SurfaceControl):void");
    }

    /* JADX WARN: Removed duplicated region for block: B:29:0x00a1  */
    /* JADX WARN: Removed duplicated region for block: B:30:0x00a4  */
    /* JADX WARN: Removed duplicated region for block: B:33:0x00c8 A[Catch: all -> 0x0088, Exception -> 0x008f, TRY_LEAVE, TryCatch #7 {Exception -> 0x008f, all -> 0x0088, blocks: (B:20:0x0081, B:33:0x00c8, B:27:0x0093, B:31:0x00a7), top: B:86:0x0081 }] */
    /* JADX WARN: Removed duplicated region for block: B:40:0x00d7  */
    /* JADX WARN: Removed duplicated region for block: B:61:0x0123  */
    /* JADX WARN: Removed duplicated region for block: B:64:0x0149  */
    /* JADX WARN: Removed duplicated region for block: B:67:0x0171  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void loadNewWallpaper(int r17, int r18, java.lang.String r19, android.view.SurfaceControl r20) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 412
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoWmsFoldUiUtil.loadNewWallpaper(int, int, java.lang.String, android.view.SurfaceControl):void");
    }

    void updateWallPaper(int width, int height) {
        try {
            if (this.mWallpaperDrawable != null) {
                this.mWallpaperDrawable.setBounds(new Rect(0, 0, width, height));
                VSlog.i("VivoWmsFoldUiUtil", "updateWallPaper width=" + width + " height=" + height + " mWallpaperDrawable=" + this.mWallpaperDrawable);
            }
        } catch (Exception e) {
            VSlog.e("VivoWmsFoldUiUtil", "updateWallPaper getWallpaper error.", e);
        }
    }

    public int getCurrentUserId() {
        return this.mAtms.mAmInternal.getCurrentUserId();
    }

    void clearTaskBackground(SurfaceControl.Transaction t) {
    }

    public void notifyRatioPosChanged(Task focus, String pkg, boolean show, int orien) {
        WindowState mainWindow;
        VSlog.i("VivoWmsFoldUiUtil", " notifyRatioPosChanged come in pkg:" + pkg + " show=" + show + " orien=" + orien + " callers=" + Debug.getCallers(5));
        if (show) {
            float userRatioForFold = this.mVivoRatioControllerUtils.getRatioPolicyForFold(pkg);
            float daviceFullRatio = getPadFoldFullRatio(this.mContext);
            if (userRatioForFold != daviceFullRatio && show && focus != null) {
                int pos = focus.mFoldPos;
                try {
                    if (pos == 1) {
                        addRatioPosView(orien, VivoRatioOperateView.RIGHT, true);
                        return;
                    }
                    if (pos == 3) {
                        addRatioPosView(orien, VivoRatioOperateView.LEFT);
                        return;
                    }
                    DisplayContent dc = this.mWms.mRoot.getDefaultDisplay();
                    WindowState extraNav = dc.getDisplayPolicy().getVivoInjectInstance().getTaskBar();
                    WindowState navBar = dc.getDisplayPolicy().getNavigationBar();
                    ActivityRecord topRealActivity = focus.getTopRealVisibleActivity();
                    boolean appHideNavBar = false;
                    if (topRealActivity != null && (mainWindow = topRealActivity.findMainWindow(false)) != null) {
                        int sysui = mainWindow.getAttrs().subtreeSystemUiVisibility | mainWindow.getAttrs().systemUiVisibility;
                        appHideNavBar = (sysui & 2) != 0;
                    }
                    boolean navBarState = ((extraNav == null || !extraNav.isVisible() || appHideNavBar) && (navBar == null || !navBar.isVisible() || this.mGlobalGestureState || appHideNavBar)) ? false : true;
                    if (orien != 2 || !navBarState) {
                        addRatioPosView(orien, VivoRatioOperateView.BOTH);
                        return;
                    } else if (userRatioForFold == 1.3333334f) {
                        addRatioPosView(orien, VivoRatioOperateView.LEFT);
                        return;
                    } else {
                        addRatioPosView(orien, VivoRatioOperateView.BOTH, true);
                        return;
                    }
                } catch (Exception e) {
                    VSlog.e("VivoWmsFoldUiUtil", "notifyRatioPosChanged show err.", e);
                    return;
                }
            }
            return;
        }
        if (!show) {
            try {
                removeRatioPosView(VivoRatioOperateView.BOTH);
            } catch (Exception e2) {
                VSlog.e("VivoWmsFoldUiUtil", "notifyRatioPosChanged remove err.", e2);
            }
        }
    }

    private void addRatioPosView(int orien, int type) {
        addRatioPosView(orien, type, false);
    }

    private void addRatioPosView(int orien, int type, boolean isPassTop) {
        VSlog.i("VivoWmsFoldUiUtil", " addRatioPosView come in orien:" + orien + " type=" + type + " isPassTop=" + isPassTop);
        if (type == 0) {
            addLeftPosView(orien);
            addRightPosView(orien, false, false, isPassTop);
        } else if (type == 1) {
            addLeftPosView(orien);
        } else if (type == 2) {
            addRightPosView(orien, false, false, isPassTop);
        }
    }

    void addLeftPosView(final int orien) {
        VSlog.i("VivoWmsFoldUiUtil", " addLeftPosView come in orien:" + orien + " mLastLOrien=" + this.mLastLOrien + " callers=" + Debug.getCallers(5));
        synchronized (this.object) {
            boolean orienChanged = orien != this.mLastLOrien;
            if (this.mLeftPosView != null && !orienChanged) {
                VSlog.i("VivoWmsFoldUiUtil", " already addLeftPosView");
                return;
            }
            if (this.mLeftPosView != null && orienChanged) {
                final WindowManager.LayoutParams lp = (WindowManager.LayoutParams) this.mLeftPosView.getLayoutParams();
                this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoWmsFoldUiUtil.2
                    @Override // java.lang.Runnable
                    public void run() {
                        try {
                            if (orien == 1) {
                                VivoWmsFoldUiUtil.this.mLeftPosView.setRotation(0.0f);
                                lp.gravity = 8388627;
                                lp.x = 66;
                                lp.y = 0;
                            } else {
                                VivoWmsFoldUiUtil.this.mLeftPosView.setRotation(90.0f);
                                lp.gravity = 49;
                                lp.x = 0;
                                lp.y = 76;
                                if (VivoWmsFoldUiUtil.IS_VOS) {
                                    lp.y = 97;
                                }
                            }
                            VivoWmsFoldUiUtil.this.wm.updateViewLayout(VivoWmsFoldUiUtil.this.mLeftPosView, lp);
                            VivoWmsFoldUiUtil.this.mLastLOrien = orien;
                            VSlog.i("VivoWmsFoldUiUtil", " removeRatioPosView before add New orien");
                        } catch (Exception e) {
                            VSlog.d("VivoWmsFoldUiUtil", "DEBUG_FOLDRATIO:addLeftPosView fail when orienChanged, e:" + e);
                        }
                    }
                });
            } else {
                this.mLastLOrien = orien;
                final WindowManager.LayoutParams lpL = new WindowManager.LayoutParams();
                this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoWmsFoldUiUtil.3
                    @Override // java.lang.Runnable
                    public void run() {
                        try {
                            if (VivoWmsFoldUiUtil.this.mLeftPosView != null) {
                                return;
                            }
                            VivoWmsFoldUiUtil.this.mLeftPosView = (VivoRatioOperateView) LayoutInflater.from(VivoWmsFoldUiUtil.this.mContext).inflate(50528266, (ViewGroup) null, false);
                            VivoWmsFoldUiUtil.this.mLeftPosView.setController(this);
                            VivoWmsFoldUiUtil.this.mLeftPosView.setImageDrawable(VivoWmsFoldUiUtil.this.mContext.getResources().getDrawable(50463917));
                            VivoWmsFoldUiUtil.this.mLeftPosView.setPosPolicy(VivoRatioOperateView.LEFT);
                            lpL.setTitle("RatioPosL");
                            lpL.width = -2;
                            lpL.height = -2;
                            lpL.type = VBoostConstants.EVENT_ID_MAX;
                            lpL.flags = R.id.KEYCODE_MOVE_END;
                            lpL.privateFlags |= 16;
                            lpL.setFitInsetsTypes(0);
                            lpL.format = -2;
                            if (orien == 1) {
                                VivoWmsFoldUiUtil.this.mLeftPosView.setRotation(0.0f);
                                lpL.gravity = 8388627;
                                lpL.x = 66;
                                lpL.y = 0;
                            } else {
                                VivoWmsFoldUiUtil.this.mLeftPosView.setRotation(90.0f);
                                lpL.gravity = 49;
                                lpL.x = 0;
                                lpL.y = 76;
                                if (VivoWmsFoldUiUtil.IS_VOS) {
                                    lpL.y = 97;
                                }
                            }
                            VivoWmsFoldUiUtil.this.wm.addView(VivoWmsFoldUiUtil.this.mLeftPosView, lpL);
                        } catch (Exception e) {
                            VSlog.d("VivoWmsFoldUiUtil", "DEBUG_RATIOSWITCH:addLeftPosView fail, e:" + e);
                            VivoWmsFoldUiUtil.this.mLeftPosView = null;
                        }
                    }
                });
            }
        }
    }

    void addRightPosView(int orien) {
        addRightPosView(orien, false, false, false);
    }

    void addRightPosView(final int orien, final boolean modify, boolean restore, final boolean isPassTop) {
        VSlog.i("VivoWmsFoldUiUtil", " addRightPosView come in orien:" + orien + " mLastROrien=" + this.mLastROrien + " modify=" + modify + " restore=" + restore + " isPassTop=" + isPassTop + " callers=" + Debug.getCallers(5));
        synchronized (this.object) {
            boolean orienChanged = orien != this.mLastROrien;
            if (this.mRightPosView != null && (orienChanged || modify || restore)) {
                final WindowManager.LayoutParams lp = (WindowManager.LayoutParams) this.mRightPosView.getLayoutParams();
                final boolean z = orienChanged;
                this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoWmsFoldUiUtil.4
                    @Override // java.lang.Runnable
                    public void run() {
                        try {
                            boolean rotateInExtraNav = true;
                            if (orien == 1) {
                                VivoWmsFoldUiUtil.this.mRightPosView.setRotation(0.0f);
                                lp.gravity = 8388629;
                                lp.x = 66;
                                lp.y = 0;
                            } else {
                                VivoWmsFoldUiUtil.this.mRightPosView.setRotation(90.0f);
                                lp.gravity = 81;
                                lp.x = 0;
                                DisplayContent dc = VivoWmsFoldUiUtil.this.mWms.mRoot.getDefaultDisplay();
                                WindowState extraNav = dc.getDisplayPolicy().getVivoInjectInstance().getTaskBar();
                                WindowState navBar = dc.getDisplayPolicy().getNavigationBar();
                                WindowState mainWindow = dc.mCurrentFocus;
                                boolean appHideNavBar = false;
                                if (mainWindow != null) {
                                    int sysui = mainWindow.getAttrs().systemUiVisibility | mainWindow.getAttrs().subtreeSystemUiVisibility;
                                    appHideNavBar = (sysui & 2) != 0;
                                }
                                boolean navBarState = ((extraNav == null || !extraNav.isVisible() || appHideNavBar) && (navBar == null || !navBar.isVisible() || VivoWmsFoldUiUtil.this.mGlobalGestureState || appHideNavBar)) ? false : true;
                                if (!z || !navBarState || !isPassTop) {
                                    rotateInExtraNav = false;
                                }
                                if (modify || rotateInExtraNav) {
                                    VSlog.i("VivoWmsFoldUiUtil", " addRightPosView before updateViewLayout rotateInExtraNav=" + rotateInExtraNav + " modify=" + modify);
                                    lp.y = 144;
                                    if (VivoWmsFoldUiUtil.IS_VOS) {
                                        lp.y = 155;
                                    }
                                } else {
                                    lp.y = 78;
                                }
                            }
                            VivoWmsFoldUiUtil.this.wm.updateViewLayout(VivoWmsFoldUiUtil.this.mRightPosView, lp);
                            VivoWmsFoldUiUtil.this.mLastROrien = orien;
                            VSlog.i("VivoWmsFoldUiUtil", " addRightPosView after updateViewLayout");
                        } catch (Exception e) {
                            VSlog.d("VivoWmsFoldUiUtil", "DEBUG_RATIOSWITCH:addRightPosView fail when orienChanged, e:" + e);
                        }
                    }
                });
            } else {
                this.mLastROrien = orien;
                final WindowManager.LayoutParams lpR = new WindowManager.LayoutParams();
                this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoWmsFoldUiUtil.5
                    @Override // java.lang.Runnable
                    public void run() {
                        try {
                            if (VivoWmsFoldUiUtil.this.mRightPosView != null) {
                                return;
                            }
                            boolean z2 = false;
                            VivoWmsFoldUiUtil.this.mRightPosView = (VivoRatioOperateView) LayoutInflater.from(VivoWmsFoldUiUtil.this.mContext).inflate(50528266, (ViewGroup) null, false);
                            VivoWmsFoldUiUtil.this.mRightPosView.setController(this);
                            VivoWmsFoldUiUtil.this.mRightPosView.setImageResource(50463755);
                            VivoWmsFoldUiUtil.this.mRightPosView.setPosPolicy(VivoRatioOperateView.RIGHT);
                            lpR.type = VBoostConstants.EVENT_ID_MAX;
                            lpR.setTitle("RatioPosR");
                            lpR.width = -2;
                            lpR.height = -2;
                            lpR.flags = R.id.KEYCODE_MOVE_END;
                            lpR.privateFlags |= 16;
                            lpR.setFitInsetsTypes(0);
                            lpR.format = -2;
                            if (orien == 1) {
                                lpR.gravity = 8388629;
                                lpR.x = 66;
                                lpR.y = 0;
                            } else {
                                VivoWmsFoldUiUtil.this.mRightPosView.setRotation(90.0f);
                                lpR.gravity = 81;
                                lpR.x = 0;
                                DisplayContent dc = VivoWmsFoldUiUtil.this.mWms.mRoot.getDefaultDisplay();
                                WindowState extraNav = dc.getDisplayPolicy().getVivoInjectInstance().getTaskBar();
                                WindowState navBar = dc.getDisplayPolicy().getNavigationBar();
                                WindowState mainWindow = dc.mCurrentFocus;
                                boolean appHideNavBar = false;
                                if (mainWindow != null) {
                                    int sysui = mainWindow.getAttrs().systemUiVisibility | mainWindow.getAttrs().subtreeSystemUiVisibility;
                                    appHideNavBar = (sysui & 2) != 0;
                                }
                                if ((extraNav != null && extraNav.isVisible() && !appHideNavBar) || (navBar != null && navBar.isVisible() && !VivoWmsFoldUiUtil.this.mGlobalGestureState && !appHideNavBar)) {
                                    z2 = true;
                                }
                                boolean navBarState = z2;
                                if ((navBarState && isPassTop) || modify) {
                                    VSlog.d("VivoWmsFoldUiUtil", "DEBUG_FOLDRATIO:addRightPosView extraNav is visible or modify:" + modify);
                                    lpR.y = 144;
                                    if (VivoWmsFoldUiUtil.IS_VOS) {
                                        lpR.y = 155;
                                    }
                                } else {
                                    lpR.y = 78;
                                }
                            }
                            VivoWmsFoldUiUtil.this.wm.addView(VivoWmsFoldUiUtil.this.mRightPosView, lpR);
                        } catch (Exception e) {
                            VSlog.d("VivoWmsFoldUiUtil", "DEBUG_FOLDRATIO:addRightPosView fail, e:" + e);
                            VivoWmsFoldUiUtil.this.mRightPosView = null;
                        }
                    }
                });
            }
        }
    }

    public void removeRatioViewForMultiWindow() {
        if (this.mLeftPosView != null || this.mRightPosView != null) {
            VSlog.d("VivoWmsFoldUiUtil", "will remove all ratio view because of multi window");
            removeRatioPosView(VivoRatioOperateView.BOTH);
        }
    }

    private void removeRatioPosView(final int type) {
        VSlog.i("VivoWmsFoldUiUtil", " removeRatioPosView come in type:" + type + " mLeftPosView=" + this.mLeftPosView + " mRightPosView=" + this.mRightPosView + " callers=" + Debug.getCallers(5));
        synchronized (this.object) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoWmsFoldUiUtil.6
                @Override // java.lang.Runnable
                public void run() {
                    try {
                        if (type == 1) {
                            if (VivoWmsFoldUiUtil.this.mLeftPosView != null) {
                                VivoWmsFoldUiUtil.this.wm.removeViewImmediate(VivoWmsFoldUiUtil.this.mLeftPosView);
                            }
                            VivoWmsFoldUiUtil.this.mLeftPosView = null;
                        } else {
                            if (type == 2) {
                                if (VivoWmsFoldUiUtil.this.mRightPosView != null) {
                                    VivoWmsFoldUiUtil.this.wm.removeViewImmediate(VivoWmsFoldUiUtil.this.mRightPosView);
                                }
                                VSlog.i("VivoWmsFoldUiUtil", " removeRatioPosView mRightPosView type=" + type);
                                VivoWmsFoldUiUtil.this.mRightPosView = null;
                                return;
                            }
                            if (VivoWmsFoldUiUtil.this.mLeftPosView != null) {
                                VSlog.i("VivoWmsFoldUiUtil", " removeRatioPosView mLeftPosView");
                                VivoWmsFoldUiUtil.this.wm.removeViewImmediate(VivoWmsFoldUiUtil.this.mLeftPosView);
                            }
                            if (VivoWmsFoldUiUtil.this.mRightPosView != null) {
                                VSlog.i("VivoWmsFoldUiUtil", " removeRatioPosView mRightPosView:" + VivoWmsFoldUiUtil.this.mRightPosView);
                                VivoWmsFoldUiUtil.this.wm.removeViewImmediate(VivoWmsFoldUiUtil.this.mRightPosView);
                            }
                            VivoWmsFoldUiUtil.this.mLeftPosView = null;
                            VivoWmsFoldUiUtil.this.mRightPosView = null;
                        }
                    } catch (Exception e) {
                        VSlog.d("VivoWmsFoldUiUtil", "DEBUG_FOLDRATIO:removeRatioPosView fail, e:" + e);
                        VivoWmsFoldUiUtil.this.mLeftPosView = null;
                        VivoWmsFoldUiUtil.this.mRightPosView = null;
                    }
                }
            });
        }
    }

    public void moveToLeft() {
        WindowProcessController app;
        Rect parentBounds;
        int pWidth;
        int pHeight;
        int i;
        boolean navBarState;
        Task target = this.mWms.mRoot.getDefaultTaskDisplayArea().getTopVisbleTaskExceptFreeform();
        VSlog.d("VivoWmsFoldUiUtil", "DEBUG_FOLDRATIO:moveToLeft target:" + target);
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            if (target != null) {
                try {
                    int pos = target.mFoldPos;
                    Rect parentBounds2 = target.getBounds();
                    int pWidth2 = parentBounds2.width();
                    int pHeight2 = parentBounds2.height();
                    boolean z = true;
                    int i2 = target.getChildCount() - 1;
                    while (i2 >= 0) {
                        ActivityRecord r = target.getChildAt(i2).asActivityRecord();
                        if (r == null || r.finishing || !r.inFoldRatioWindowingMode()) {
                            parentBounds = parentBounds2;
                            pWidth = pWidth2;
                            pHeight = pHeight2;
                            i = i2;
                            navBarState = z;
                        } else {
                            Rect currentBounds = r.getBounds();
                            int width = currentBounds.width();
                            int height = currentBounds.height();
                            Rect dstBounds = new Rect(currentBounds);
                            int orien = r.getConfiguration().orientation;
                            WindowState mainWin = r.findMainWindow(z);
                            i = i2;
                            pHeight = pHeight2;
                            VSlog.d("VivoWmsFoldUiUtil", "DEBUG_FOLDRATIO:moveToLeft pos:" + pos + " parentBounds" + parentBounds2 + " currentBounds=" + currentBounds + " orien=" + orien + " r:" + r);
                            if (orien != 1) {
                                parentBounds = parentBounds2;
                                if (orien == 2) {
                                    int deltaY = (pHeight - height) / 2;
                                    navBarState = true;
                                    if (pos == 1) {
                                        pWidth = pWidth2;
                                    } else if (pos == 2) {
                                        target.mFoldPos = 1;
                                        dstBounds.offset(0, deltaY);
                                        r.setBounds(dstBounds);
                                        r.updateSurfacePosition(r.getSyncTransaction());
                                        if (mainWin != null) {
                                            mainWin.ratioDraging = true;
                                        }
                                        VSlog.d("VivoWmsFoldUiUtil", "DEBUG_FOLDRATIO:moveToLeft land init mid dstBounds:" + dstBounds + " orien=" + orien);
                                        removeRatioPosView(1);
                                        DisplayContent dc = this.mWms.mRoot.getDefaultDisplay();
                                        WindowState extraNav = dc.getDisplayPolicy().getVivoInjectInstance().getTaskBar();
                                        WindowState navBar = dc.getDisplayPolicy().getNavigationBar();
                                        pWidth = pWidth2;
                                        WindowState mainWindow = dc.mCurrentFocus;
                                        boolean appHideNavBar = false;
                                        if (mainWindow != null) {
                                            int sysui = mainWindow.getAttrs().systemUiVisibility | mainWindow.getAttrs().subtreeSystemUiVisibility;
                                            appHideNavBar = (sysui & 2) != 0;
                                        }
                                        boolean navBarState2 = ((extraNav == null || !extraNav.isVisible() || appHideNavBar) && (navBar == null || !navBar.isVisible() || this.mGlobalGestureState || appHideNavBar)) ? false : true;
                                        if (navBarState2 && r.mIsRatio4_3) {
                                            addRightPosView(orien, true, false, true);
                                        }
                                        navBarState = true;
                                    } else {
                                        pWidth = pWidth2;
                                        if (pos == 3) {
                                            target.mFoldPos = 2;
                                            dstBounds.offset(0, -deltaY);
                                            r.setBounds(dstBounds);
                                            r.updateSurfacePosition(r.getSyncTransaction());
                                            if (mainWin != null) {
                                                mainWin.ratioDraging = true;
                                            }
                                            VSlog.d("VivoWmsFoldUiUtil", "DEBUG_FOLDRATIO:moveToLeft land init bottom dstBounds:" + dstBounds + " orien=" + orien);
                                            DisplayContent dc2 = this.mWms.mRoot.getDefaultDisplay();
                                            WindowState extraNav2 = dc2.getDisplayPolicy().getVivoInjectInstance().getTaskBar();
                                            WindowState navBar2 = dc2.getDisplayPolicy().getNavigationBar();
                                            WindowState mainWindow2 = dc2.mCurrentFocus;
                                            boolean appHideNavBar2 = false;
                                            if (mainWindow2 != null) {
                                                int sysui2 = mainWindow2.getAttrs().systemUiVisibility | mainWindow2.getAttrs().subtreeSystemUiVisibility;
                                                appHideNavBar2 = (sysui2 & 2) != 0;
                                            }
                                            boolean navBarState3 = ((extraNav2 == null || !extraNav2.isVisible() || appHideNavBar2) && (navBar2 == null || !navBar2.isVisible() || this.mGlobalGestureState || appHideNavBar2)) ? false : true;
                                            if (!navBarState3) {
                                                navBarState = true;
                                                addRightPosView(VivoRatioOperateView.RIGHT);
                                            } else if (r.mIsRatio4_3) {
                                                navBarState = true;
                                            } else {
                                                navBarState = true;
                                                addRightPosView(VivoRatioOperateView.RIGHT, false, false, true);
                                            }
                                        } else {
                                            navBarState = true;
                                        }
                                    }
                                } else {
                                    pWidth = pWidth2;
                                    navBarState = true;
                                }
                            } else {
                                int deltaX = (pWidth2 - width) / 2;
                                if (pos == 1) {
                                    parentBounds = parentBounds2;
                                } else if (pos == 2) {
                                    target.mFoldPos = 1;
                                    dstBounds.offset(deltaX, 0);
                                    r.setBounds(dstBounds);
                                    r.updateSurfacePosition(r.getSyncTransaction());
                                    if (mainWin != null) {
                                        mainWin.ratioDraging = true;
                                    }
                                    parentBounds = parentBounds2;
                                    VSlog.d("VivoWmsFoldUiUtil", "DEBUG_FOLDRATIO:moveToLeft port init mid dstBounds:" + dstBounds + " orien=" + orien);
                                    removeRatioPosView(1);
                                } else {
                                    parentBounds = parentBounds2;
                                    if (pos == 3) {
                                        target.mFoldPos = 2;
                                        dstBounds.offset(-deltaX, 0);
                                        r.setBounds(dstBounds);
                                        r.updateSurfacePosition(r.getSyncTransaction());
                                        if (mainWin != null) {
                                            mainWin.ratioDraging = true;
                                        }
                                        VSlog.d("VivoWmsFoldUiUtil", "DEBUG_FOLDRATIO:moveToLeft port init right dstBounds:" + dstBounds + " orien=" + orien);
                                        addRightPosView(1);
                                    }
                                }
                                pWidth = pWidth2;
                                navBarState = true;
                            }
                        }
                        i2 = i - 1;
                        z = navBarState;
                        pHeight2 = pHeight;
                        parentBounds2 = parentBounds;
                        pWidth2 = pWidth;
                    }
                    if (pos != target.mFoldPos && (app = target.mRootProcess) != null && app.mInfo != null) {
                        app.ratioPos = target.mFoldPos;
                        updateMap(app.mInfo.packageName, target.mFoldPos);
                        writeMap2Settings();
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void moveToRight() {
        WindowProcessController app;
        Rect parentBounds;
        int pWidth;
        int pHeight;
        int count;
        int i;
        boolean navBarState;
        Task target = this.mWms.mRoot.getDefaultTaskDisplayArea().getTopVisbleTaskExceptFreeform();
        VSlog.d("VivoWmsFoldUiUtil", "DEBUG_FOLDRATIO:moveToRight target:" + target);
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            if (target != null) {
                try {
                    int pos = target.mFoldPos;
                    Rect parentBounds2 = target.getBounds();
                    int pWidth2 = parentBounds2.width();
                    int pHeight2 = parentBounds2.height();
                    int count2 = 0;
                    boolean z = true;
                    int i2 = target.getChildCount() - 1;
                    while (i2 >= 0) {
                        ActivityRecord r = target.getChildAt(i2).asActivityRecord();
                        if (r == null || r.finishing || !r.inFoldRatioWindowingMode()) {
                            parentBounds = parentBounds2;
                            pWidth = pWidth2;
                            pHeight = pHeight2;
                            count = count2;
                            i = i2;
                            navBarState = z;
                        } else {
                            Rect currentBounds = r.getBounds();
                            int width = currentBounds.width();
                            int height = currentBounds.height();
                            Rect dstBounds = new Rect(currentBounds);
                            int orien = r.getConfiguration().orientation;
                            WindowState mainWin = r.findMainWindow(z);
                            count = count2;
                            i = i2;
                            VSlog.d("VivoWmsFoldUiUtil", "DEBUG_FOLDRATIO:moveToRight parentBounds:" + parentBounds2 + " currentBounds=" + currentBounds + " pos=" + pos + " orien=" + orien + " r:" + r);
                            if (orien == 1) {
                                int deltaX = (pWidth2 - width) / 2;
                                if (pos == 1) {
                                    dstBounds.offset(deltaX, 0);
                                    target.mFoldPos = 2;
                                    int boundsChanged = r.setBounds(dstBounds);
                                    r.updateSurfacePosition(r.getSyncTransaction());
                                    if (mainWin == null) {
                                        parentBounds = parentBounds2;
                                    } else {
                                        parentBounds = parentBounds2;
                                        mainWin.ratioDraging = true;
                                    }
                                    pWidth = pWidth2;
                                    VSlog.d("VivoWmsFoldUiUtil", "DEBUG_FOLDRATIO:moveToRight port init left dstBounds:" + dstBounds + " deltaX=" + deltaX + " orien=" + orien + " boundsChanged=" + boundsChanged);
                                    addLeftPosView(1);
                                } else {
                                    pWidth = pWidth2;
                                    parentBounds = parentBounds2;
                                    if (pos == 2) {
                                        dstBounds.offset(deltaX, 0);
                                        target.mFoldPos = 3;
                                        int boundsChanged2 = r.setBounds(dstBounds);
                                        r.updateSurfacePosition(r.getSyncTransaction());
                                        if (mainWin != null) {
                                            mainWin.ratioDraging = true;
                                        }
                                        VSlog.d("VivoWmsFoldUiUtil", "DEBUG_FOLDRATIO:moveToRight port init mid dstBounds:" + dstBounds + " deltaX=" + deltaX + " orien=" + orien + " boundsChanged=" + boundsChanged2 + " getBounds=" + target.getBounds());
                                        removeRatioPosView(2);
                                    }
                                }
                                pHeight = pHeight2;
                                navBarState = true;
                            } else {
                                pWidth = pWidth2;
                                parentBounds = parentBounds2;
                                if (orien != 2) {
                                    pHeight = pHeight2;
                                    navBarState = true;
                                } else {
                                    int deltaY = (pHeight2 - height) / 2;
                                    if (pos == 1) {
                                        dstBounds.offset(0, deltaY);
                                        target.mFoldPos = 2;
                                        r.setBounds(dstBounds);
                                        r.updateSurfacePosition(r.getSyncTransaction());
                                        if (mainWin != null) {
                                            mainWin.ratioDraging = true;
                                        }
                                        VSlog.d("VivoWmsFoldUiUtil", "DEBUG_FOLDRATIO:moveToRight land init top dstBounds:" + dstBounds + " deltaY=" + deltaY + " orien=" + orien);
                                        DisplayContent dc = this.mWms.mRoot.getDefaultDisplay();
                                        WindowState extraNav = dc.getDisplayPolicy().getVivoInjectInstance().getTaskBar();
                                        WindowState navBar = dc.getDisplayPolicy().getNavigationBar();
                                        WindowState mainWindow = dc.mCurrentFocus;
                                        boolean appHideNavBar = false;
                                        if (mainWindow != null) {
                                            pHeight = pHeight2;
                                            int sysui = mainWindow.getAttrs().systemUiVisibility | mainWindow.getAttrs().subtreeSystemUiVisibility;
                                            appHideNavBar = (sysui & 2) != 0;
                                        } else {
                                            pHeight = pHeight2;
                                        }
                                        boolean navBarState2 = ((extraNav == null || !extraNav.isVisible() || appHideNavBar) && (navBar == null || !navBar.isVisible() || this.mGlobalGestureState || appHideNavBar)) ? false : true;
                                        if (navBarState2 && r.mIsRatio4_3) {
                                            hideBottom(orien);
                                        }
                                        addLeftPosView(2);
                                        navBarState = true;
                                    } else {
                                        pHeight = pHeight2;
                                        if (pos == 2) {
                                            dstBounds.offset(0, deltaY);
                                            target.mFoldPos = 3;
                                            r.setBounds(dstBounds);
                                            r.updateSurfacePosition(r.getSyncTransaction());
                                            if (mainWin == null) {
                                                navBarState = true;
                                            } else {
                                                navBarState = true;
                                                mainWin.ratioDraging = true;
                                            }
                                            VSlog.d("VivoWmsFoldUiUtil", "DEBUG_FOLDRATIO:moveToRight land init mid dstBounds:" + dstBounds + " deltaY=" + deltaY + " orien=" + orien);
                                            removeRatioPosView(2);
                                        } else {
                                            navBarState = true;
                                        }
                                    }
                                }
                            }
                        }
                        i2 = i - 1;
                        z = navBarState;
                        parentBounds2 = parentBounds;
                        count2 = count;
                        pWidth2 = pWidth;
                        pHeight2 = pHeight;
                    }
                    if (pos != target.mFoldPos && (app = target.mRootProcess) != null && app.mInfo != null) {
                        app.ratioPos = target.mFoldPos;
                        updateMap(app.mInfo.packageName, target.mFoldPos);
                        writeMap2Settings();
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    private void makeListFromPosSettings(String str) {
        if (TextUtils.isEmpty(str)) {
            return;
        }
        String settingsString = str.replace(" ", "");
        String[] tempString = settingsString.split(COLON_SEPARATOR);
        if (tempString.length == 0) {
            return;
        }
        synchronized (sPosMap) {
            sPosMap.clear();
        }
        for (String tempMapStr : tempString) {
            if (tempMapStr.length() > 0) {
                String pkg = "";
                int status = 2;
                String[] tempPkg = tempMapStr.split(COMMA_SEPARATOR);
                if (tempPkg.length >= 2) {
                    try {
                        if (DEBUG) {
                            VSlog.d("VivoWmsFoldUiUtil", "DEBUG_FOLDRATIO:makeListFromPosSettings come in,packageName is:,status is:2 tempMapStr=" + tempMapStr);
                        }
                        pkg = tempMapStr.split(COMMA_SEPARATOR)[0];
                        String tmpS = tempMapStr.split(COMMA_SEPARATOR)[1];
                        status = "1".equals(tmpS) ? 1 : "3".equals(tmpS) ? 3 : 2;
                    } catch (Exception e) {
                        VSlog.w("VivoWmsFoldUiUtil", "DEBUG_FOLDRATIO:makeListFromPosSettings of ratioPos: " + e);
                    }
                }
                synchronized (sPosMap) {
                    if (!TextUtils.isEmpty(pkg)) {
                        sPosMap.put(pkg, Integer.valueOf(status));
                    }
                }
                VSlog.d("VivoWmsFoldUiUtil", "DEBUG_FOLDRATIO:makeListFromPosSettings end packageName is:" + pkg + ",status is:" + status);
            }
        }
    }

    void initSettings2Map() {
        String tmpStr;
        synchronized (this.mSettingsLock) {
            tmpStr = Settings.System.getStringForUser(this.mContext.getContentResolver(), RATIO_POS_RECORD, -2);
        }
        VSlog.d("VivoWmsFoldUiUtil", "DEBUG_FOLDRATIO:initSettings tmpStr:" + tmpStr);
        makeListFromPosSettings(tmpStr);
    }

    void writeMap2Settings() {
        StringBuilder builder = new StringBuilder();
        synchronized (sPosMap) {
            for (String key : sPosMap.keySet()) {
                builder.append(COLON_SEPARATOR).append(key).append(COMMA_SEPARATOR).append(sPosMap.get(key));
            }
        }
        if (builder.length() > 0) {
            builder.append(COLON_SEPARATOR);
        }
        VSlog.d("VivoWmsFoldUiUtil", "DEBUG_FOLDRATIO:writeMap2Settings builder:" + ((Object) builder));
        synchronized (this.mSettingsLock) {
            Settings.System.putStringForUser(this.mContext.getContentResolver(), RATIO_POS_RECORD, builder.toString(), -2);
        }
    }

    void updateMap(String pkg, int value) {
        VSlog.d("VivoWmsFoldUiUtil", "DEBUG_FOLDRATIO:updateMap pkg:" + pkg + " value=" + value);
        if (!TextUtils.isEmpty(pkg)) {
            synchronized (sPosMap) {
                sPosMap.put(pkg, Integer.valueOf(value));
            }
        }
    }

    public void deleteFromSettings(String pkg) {
        synchronized (sPosMap) {
            if (sPosMap.containsKey(pkg)) {
                sPosMap.remove(pkg);
                VSlog.d("VivoWmsFoldUiUtil", "DEBUG_FOLDRATIO:deleteFromSettings pkg:" + pkg);
                writeMap2Settings();
            }
        }
    }

    public int getMapPos(String pkg) {
        synchronized (sPosMap) {
            if (!sPosMap.containsKey(pkg)) {
                return 2;
            }
            VSlog.i("VivoWmsFoldUiUtil", "DEBUG_FOLDRATIO:getMapPos has pkg:" + pkg);
            return sPosMap.get(pkg).intValue();
        }
    }

    public boolean containPosPkg(String pkg) {
        boolean zContainsKey;
        synchronized (sPosMap) {
            zContainsKey = sPosMap.containsKey(pkg);
        }
        return zContainsKey;
    }

    public void updatePosAndVis(boolean show) {
        Task target;
        DisplayContent dc = this.mWms.mRoot.getDefaultDisplay();
        int rotation = dc.getRotation();
        if ((rotation == 1 || rotation == 3) && (target = this.mWms.mRoot.getDefaultTaskDisplayArea().getTopVisbleTaskExceptFreeform()) != null) {
            ActivityRecord activity = target.getTopFullscreenActivity();
            synchronized (this.object) {
                if (activity != null) {
                    if (activity.inFoldRatioWindowingMode()) {
                        if (show) {
                            if (target.mFoldPos != 1) {
                                if (target.mFoldPos == 2) {
                                    if (activity.mIsRatio4_3) {
                                        showBottom(2);
                                    } else {
                                        addRightPosView(2, false, true, false);
                                    }
                                }
                            } else {
                                addRightPosView(2, false, true, false);
                            }
                        } else if (target.mFoldPos != 1) {
                            if (target.mFoldPos != 2 || activity.mIsRatio4_3) {
                                hideBottom(2);
                            } else {
                                addRightPosView(2, true, false, true);
                            }
                        } else {
                            addRightPosView(2, true, false, false);
                        }
                    }
                }
            }
        }
    }

    public void hideBottom(int orien) {
        removeRatioPosView(VivoRatioOperateView.RIGHT);
    }

    public void showBottom(int orien) {
        addRightPosView(orien);
    }

    Handler getFoldPosHandlerInstance() {
        if (sHandler == null) {
            synchronized (this.mLock) {
                if (sHandler == null) {
                    HandlerThread thread = new HandlerThread("FoldPosHandler");
                    thread.start();
                    sHandler = new Handler(thread.getLooper()) { // from class: com.android.server.wm.VivoWmsFoldUiUtil.7
                        @Override // android.os.Handler
                        public void handleMessage(Message msg) throws Throwable {
                            switch (msg.what) {
                                case 1:
                                    if (IVivoWmsFoldUiUtil.FOLDABLE_DEVICE_SUPPORT) {
                                        VivoWmsFoldUiUtil.this.loadNewWallpaper(0, 0, "message", null);
                                        break;
                                    }
                                    break;
                            }
                        }
                    };
                }
            }
        }
        return sHandler;
    }

    public void onUserSwitched() {
        initSettings2Map();
    }

    public float getPadFoldFullRatio(Context mContext) {
        float mWidth = mContext.getResources().getDisplayMetrics().widthPixels;
        float mHeight = mContext.getResources().getDisplayMetrics().heightPixels;
        if (mWidth == 0.0f || mHeight == 0.0f) {
            return 0.0f;
        }
        float ratio = mWidth > mHeight ? mWidth / mHeight : mHeight / mWidth;
        return ratio;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendBroadcastNotice() throws Resources.NotFoundException {
        String title = this.mContext.getResources().getString(51249407);
        String content = this.mContext.getResources().getString(51249406);
        Intent intent = new Intent(VIVO_FOLD_RATIO_POLICY_BROADCAST);
        intent.putExtra("from", "android_fold_ratio");
        intent.putExtra("identify", "framework.display.scale.notification");
        intent.putExtra("title", title);
        intent.putExtra("content", content);
        intent.setPackage("com.vivo.Tips");
        intent.addFlags(268435456);
        this.mContext.sendBroadcastAsUser(intent, UserHandle.ALL);
        VSlog.d("VivoWmsFoldUiUtil", "VIVO_FOLD_RATIO_POLICY_BROADCAST sendBroadcastNotice");
    }

    private void registerNavBarSettingObserver() {
        ContentResolver resolver = this.mContext.getContentResolver();
        try {
            this.mGlobalGestureState = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "navigation_gesture_on", 0, -2) == 2;
            resolver.registerContentObserver(Settings.Secure.getUriFor("navigation_gesture_on"), false, new NavBarSettingsObserver(this.mHandler), -1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private final class NavBarSettingsObserver extends ContentObserver {
        public NavBarSettingsObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            try {
                VivoWmsFoldUiUtil.this.mGlobalGestureState = Settings.Secure.getIntForUser(VivoWmsFoldUiUtil.this.mContext.getContentResolver(), "navigation_gesture_on", 0, -2) == 2;
                VSlog.d("VivoWmsFoldUiUtil", "NavBarSettingsObserver mGlobalGestureState = " + VivoWmsFoldUiUtil.this.mGlobalGestureState);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
}
