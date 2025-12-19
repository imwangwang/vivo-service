package com.android.server.policy.motion;

import android.content.Context;
import android.content.Intent;
import android.database.ContentObserver;
import android.graphics.Point;
import android.graphics.Rect;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.ServiceManager;
import android.os.UserHandle;
import android.provider.Settings;
import android.util.FtDeviceInfo;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.WindowManagerPolicyConstants;
import com.android.server.LocalServices;
import com.android.server.UiThread;
import com.android.server.input.InputManagerInternal;
import com.android.server.policy.IVivoAdjustmentPolicy;
import com.android.server.policy.VivoPolicyUtil;
import com.android.server.wm.WindowManagerInternal;
import com.android.server.wm.WindowManagerService;
import com.vivo.common.utils.VLog;
import com.vivo.services.autorecover.SystemAutoRecoverManagerInternal;

/* loaded from: classes.dex */
public class PadGlobalMark implements WindowManagerPolicyConstants.PointerEventListener {
    public static final String STYLUS_SWIPE_INWARD_FROM_RIGHT_TOP_SELECT = "vivo_stylus_swipe_inward_from_right_top_select";
    private static final int STYLUS_SWIPE_INWARD_FROM_RIGHT_TOP_SELECT_CLOSE = 0;
    public static final int STYLUS_SWIPE_INWARD_FROM_RIGHT_TOP_SELECT_GLOBAL_ANNOTATION = 2;
    private static final String TAG = "PadGlobalMark";
    private static final int mTriggerDistance = 240;
    private static final int mTriggerVelocity = 900;
    private Context mContext;
    private int mCurrentHeight;
    private int mCurrentWidth;
    private IBinder mDefaultPointerDispatcherToken;
    private boolean mDownCondition;
    private int mDownX;
    private int mDownY;
    private Point mPointA;
    private Point mPointB;
    private Point mPointC;
    private Point mPointD;
    private int mTouchableRegionX;
    private int mTouchableRegionY;
    private boolean mTriggerGlobalMark;
    private int mUpX;
    private int mUpY;
    private VelocityTracker mVelocityTracker;
    public IVivoAdjustmentPolicy mVivoPolicy;
    private Rect triggerRect;
    private Handler mHandler = UiThread.getHandler();
    private boolean mIsFilterEnable = false;
    private DisplayManager mDisplayManager = null;
    private GlobalMarkRunnable mGlobalMarkRunnable = new GlobalMarkRunnable();
    boolean isMultiPoint = false;
    private int mGlobalMarkRegion = 50;
    private boolean isLandscape = false;
    private int choiceItemKey = 2;
    boolean isPad = false;
    private boolean hasInputFilter = false;
    private final DisplayManager.DisplayListener mDisplayListener = new DisplayManager.DisplayListener() { // from class: com.android.server.policy.motion.PadGlobalMark.2
        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayChanged(int displayId) {
            if (displayId == 0) {
                PadGlobalMark.this.mCurrentWidth = PadGlobalMark.this.mContext.getResources().getDisplayMetrics().widthPixels;
                PadGlobalMark.this.mCurrentHeight = PadGlobalMark.this.mContext.getResources().getDisplayMetrics().heightPixels;
                boolean mChangeOrientation = PadGlobalMark.this.mContext.getResources().getConfiguration().orientation == 2;
                if (PadGlobalMark.this.isLandscape != mChangeOrientation) {
                    PadGlobalMark.this.mTouchableRegionX = PadGlobalMark.this.mCurrentWidth - PadGlobalMark.this.mGlobalMarkRegion;
                    PadGlobalMark.this.mPointA.set(PadGlobalMark.this.mTouchableRegionX, 0);
                    PadGlobalMark.this.mPointB.set(PadGlobalMark.this.mCurrentWidth, 0);
                    PadGlobalMark.this.mPointC.set(PadGlobalMark.this.mCurrentWidth, PadGlobalMark.this.mGlobalMarkRegion);
                    PadGlobalMark.this.triggerRect.set(PadGlobalMark.this.mTouchableRegionX, 0, PadGlobalMark.this.mCurrentWidth, PadGlobalMark.this.mGlobalMarkRegion);
                    PadGlobalMark.this.isLandscape = mChangeOrientation;
                    PadGlobalMark.this.log("new point A = " + PadGlobalMark.this.mPointA + ", mPointB = " + PadGlobalMark.this.mPointB + ", mPointC = " + PadGlobalMark.this.mPointC + ", isLandscape = " + PadGlobalMark.this.isLandscape + ", triggerRect = " + PadGlobalMark.this.triggerRect);
                }
            }
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayRemoved(int displayId) {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayAdded(int displayId) {
        }
    };

    public PadGlobalMark(Context context, IVivoAdjustmentPolicy vivoPolicy) {
        this.mContext = context;
        this.mVivoPolicy = vivoPolicy;
    }

    private void onInputEventNotify(MotionEvent event) {
        if (event.getToolType(event.getActionIndex()) == 2) {
            event.getPointerCount();
            if (this.mVelocityTracker == null) {
                this.mVelocityTracker = VelocityTracker.obtain();
            }
            this.mVelocityTracker.addMovement(event);
            switch (event.getAction() & 255) {
                case 0:
                    this.mTriggerGlobalMark = true;
                    this.mDownX = (int) event.getX(event.getActionIndex());
                    this.mDownY = (int) event.getY(event.getActionIndex());
                    this.mPointD.set(this.mDownX, this.mDownY);
                    this.mDownCondition = this.triggerRect.contains(this.mDownX, this.mDownY);
                    this.hasInputFilter = false;
                    break;
                case 1:
                    this.isMultiPoint = false;
                    this.mTriggerGlobalMark = false;
                    updateInputFilter(false);
                    this.mUpX = (int) event.getX(event.getActionIndex());
                    this.mUpY = (int) event.getY(event.getActionIndex());
                    releaseVelocityTracker();
                    break;
                case 2:
                    this.mUpX = (int) event.getX(event.getActionIndex());
                    this.mUpY = (int) event.getY(event.getActionIndex());
                    if (this.mDownCondition && !this.hasInputFilter && (this.mDownX != this.mUpX || this.mDownY != this.mUpY)) {
                        updateInputFilter(true, event.getDisplayId());
                        this.hasInputFilter = true;
                    }
                    int pointerId = event.getPointerId(0);
                    this.mVelocityTracker.computeCurrentVelocity(1000);
                    this.mVelocityTracker.getXVelocity(pointerId);
                    this.mVelocityTracker.getYVelocity(pointerId);
                    if (this.mDownCondition && !this.isMultiPoint && this.mTriggerGlobalMark) {
                        boolean mDistanceCondition = judgeDistance(this.mDownX, this.mDownY, this.mUpX, this.mUpY);
                        if (mDistanceCondition && this.mUpY - this.mDownY > 0 && this.mUpX - this.mDownX < 0) {
                            this.mHandler.removeCallbacks(this.mGlobalMarkRunnable);
                            this.mHandler.postDelayed(this.mGlobalMarkRunnable, 0L);
                            this.mTriggerGlobalMark = false;
                            break;
                        }
                    }
                    break;
                case 3:
                    releaseVelocityTracker();
                    break;
                case 5:
                    this.isMultiPoint = true;
                    break;
            }
        }
    }

    private boolean judgeDistance(int downX, int downY, int upX, int upY) {
        return upY - downY > 10 || downX - upX > 10;
    }

    private void releaseVelocityTracker() {
        if (this.mVelocityTracker != null) {
            this.mVelocityTracker.clear();
            this.mVelocityTracker.recycle();
            this.mVelocityTracker = null;
        }
    }

    public void onPointerEvent(MotionEvent motionEvent) {
        if (this.isPad && this.choiceItemKey != 0) {
            onInputEventNotify(motionEvent);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSettingsSwitch() {
        this.choiceItemKey = Settings.System.getInt(this.mContext.getContentResolver(), STYLUS_SWIPE_INWARD_FROM_RIGHT_TOP_SELECT, 2);
        log("Settings Change  choiceItemKey = " + this.choiceItemKey);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void takeGlobalMarkService() {
        log("will take GlobalMark Service ");
        try {
            Intent intent = new Intent();
            intent.setPackage("com.vivo.penwrite");
            intent.setAction("com.vivo.globalmark.intent.ACTION_START_GLOBALMARK_SERVICE");
            intent.putExtra("lb_from", "2");
            this.mContext.startServiceAsUser(intent, UserHandle.CURRENT);
        } catch (Exception e) {
            log("start GlobalMarkService wrong : " + e);
        }
    }

    public void systemReady() {
        this.mCurrentWidth = this.mContext.getResources().getDisplayMetrics().widthPixels;
        this.mCurrentHeight = this.mContext.getResources().getDisplayMetrics().heightPixels;
        this.isLandscape = this.mContext.getResources().getConfiguration().orientation == 2;
        this.isPad = "tablet".equals(FtDeviceInfo.getDeviceType());
        this.mTouchableRegionX = this.mCurrentWidth - this.mGlobalMarkRegion;
        this.mPointA = new Point(this.mTouchableRegionX, 0);
        this.mPointB = new Point(this.mCurrentWidth, 0);
        this.mPointC = new Point(this.mCurrentWidth, this.mGlobalMarkRegion);
        this.mPointD = new Point(0, 0);
        this.triggerRect = new Rect(this.mTouchableRegionX, 0, this.mCurrentWidth, this.mGlobalMarkRegion);
        registerDisplayListener();
        registerSettingsSwitchObserver();
        updateSettingsSwitch();
    }

    private void registerSettingsSwitchObserver() {
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(STYLUS_SWIPE_INWARD_FROM_RIGHT_TOP_SELECT), true, new ContentObserver(this.mHandler) { // from class: com.android.server.policy.motion.PadGlobalMark.1
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange) {
                PadGlobalMark.this.log("will update switch from settings");
                PadGlobalMark.this.updateSettingsSwitch();
            }
        }, -1);
    }

    private void updateInputFilter(boolean enable) {
        updateInputFilter(enable, 0);
    }

    private void updateInputFilter(boolean enable, int displayId) {
        if (enable == this.mIsFilterEnable) {
            return;
        }
        this.mIsFilterEnable = enable;
        if (enable) {
            boolean shouldDisablePilferPointers = false;
            try {
                shouldDisablePilferPointers = ((SystemAutoRecoverManagerInternal) LocalServices.getService(SystemAutoRecoverManagerInternal.class)).shouldDisablePilferPointers(null);
            } catch (Exception e) {
                log("shouldDisablePilferPointers cause exception: " + e);
            }
            log("shouldDisablePilferPointers = " + shouldDisablePilferPointers + ", enable = " + enable);
            if (!shouldDisablePilferPointers && displayId == 0) {
                if (this.mDefaultPointerDispatcherToken != null) {
                    ((InputManagerInternal) LocalServices.getService(InputManagerInternal.class)).pilferPointersFromMonitor(this.mDefaultPointerDispatcherToken);
                } else {
                    log("default dispatcher token is null");
                }
            }
        }
    }

    public void register() {
        try {
            WindowManagerService wms = ServiceManager.getService("window");
            wms.registerPointerEventListener(this, 0);
            this.mDefaultPointerDispatcherToken = ((WindowManagerInternal) LocalServices.getService(WindowManagerInternal.class)).getPointerEventDispatcherToken(0);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void log(String message) {
        if (VivoPolicyUtil.IS_LOG_OPEN) {
            VLog.d(TAG, message);
        }
    }

    class GlobalMarkRunnable implements Runnable {
        GlobalMarkRunnable() {
        }

        @Override // java.lang.Runnable
        public void run() {
            PadGlobalMark.this.takeGlobalMarkService();
        }
    }

    private void registerDisplayListener() {
        try {
            if (this.mDisplayManager == null) {
                this.mDisplayManager = (DisplayManager) this.mContext.getSystemService(DisplayManager.class);
            }
            this.mDisplayManager.registerDisplayListener(this.mDisplayListener, this.mHandler);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private boolean isInTriangle(Point A, Point B, Point C, Point P) {
        Point MA = new Point(P.x - A.x, P.y - A.y);
        Point MB = new Point(P.x - B.x, P.y - B.y);
        Point MC = new Point(P.x - C.x, P.y - C.y);
        int a = (MA.x * MB.y) - (MA.y * MB.x);
        int b = (MB.x * MC.y) - (MB.y * MC.x);
        int c = (MC.x * MA.y) - (MC.y * MA.x);
        if (a <= 0 && b <= 0 && c <= 0) {
            return true;
        }
        if (a >= 0 && b >= 0 && c >= 0) {
            return true;
        }
        return false;
    }
}
