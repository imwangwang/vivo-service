package com.android.server.policy;

import android.app.ActivityManager;
import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.graphics.Point;
import android.hardware.display.DisplayManagerInternal;
import android.os.Handler;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.DisplayInfo;
import android.view.MotionEvent;
import com.android.server.LocalServices;
import com.android.server.UiThread;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.input.InputManagerInternal;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import java.util.List;

/* loaded from: classes.dex */
public class ThreeFingerForTouchPad {
    private static final int GESTURE_CHECK_INTERVAL = 500;
    private static final int GESTURE_MODE_LEFT_OR_RIGHT = 1;
    private static final int GESTURE_MODE_NONE = 0;
    private static final int GESTURE_MODE_SLIDE_DOWN = 3;
    private static final int GESTURE_MODE_SLIDE_UP = 2;
    private static final String TAG = "ThreeFingerForTouchPad";
    private static final int THREE_FINGER_GESTURE_HORIZONTAL_ANGLE = 20;
    private static final int THREE_FINGER_GESTURE_SLIDE_DOWN_ANGLE = 20;
    private static final int THREE_FINGER_GESTURE_SLIDE_UP_ANGLE = 20;
    private static final int THREE_FINGER_GESTURE_THRESOLD = 10;
    private static final int THREE_POINTER_TREND = 200;
    private static final int THREE_TOUCHPOINTS = 3;
    private int logicalHeight;
    private int logicalWidth;
    private Context mContext;
    private long mGestureStartTime;
    private int mHorizontalLeftExclusionArea;
    private InputManagerInternal mIMI;
    private MotionEvent mLastInjectMotionEvent;
    private MotionEvent mLastMotionEvent;
    private float mSlideDownCosine;
    private float mSlideHorizonCosine;
    private float mSlideUpCosine;
    private int mThreePointerTrend;
    private WindowManagerPolicy mWindowManagerPolicy;
    private Handler mHandler = UiThread.getHandler();
    private volatile boolean mGestureReady = false;
    private boolean mStartRecord = false;
    private int mGestureMode = 0;
    private boolean mHasCancelPreviousEvent = false;
    private volatile boolean mCheckForSlideUpPause = false;
    private boolean mCheckForSlideUpPauseTrend = false;
    private boolean mNavigationGestureOn = false;
    private boolean mNavigationSlidingSwitchAppOn = false;
    private boolean mThreeFingerShotOn = true;
    private int mActivePointerId = -1;
    private long mLastMoveTime = 0;
    private int[] mFingerStartXs = new int[3];
    private int[] mFingerStartYs = new int[3];
    private Runnable mResetGestureRunnable = new Runnable() { // from class: com.android.server.policy.ThreeFingerForTouchPad.1
        @Override // java.lang.Runnable
        public void run() {
            VLog.d(ThreeFingerForTouchPad.TAG, "reset gesture");
            ThreeFingerForTouchPad.this.mGestureReady = false;
        }
    };
    private Runnable mUpSlidePauseRunnable = new Runnable() { // from class: com.android.server.policy.ThreeFingerForTouchPad.2
        @Override // java.lang.Runnable
        public void run() {
            VLog.d(ThreeFingerForTouchPad.TAG, "timeout, start to check for slide up pause");
            ThreeFingerForTouchPad.this.mCheckForSlideUpPause = true;
            if (ThreeFingerForTouchPad.this.mCheckForSlideUpPause && ThreeFingerForTouchPad.this.mCheckForSlideUpPauseTrend) {
                boolean isKeyguardLocked = ThreeFingerForTouchPad.this.mWindowManagerPolicy.isKeyguardLocked();
                VLog.d(ThreeFingerForTouchPad.TAG, "showRecent isKeyGuardLocked:" + isKeyguardLocked);
                if (!isKeyguardLocked) {
                    ThreeFingerForTouchPad.this.mWindowManagerPolicy.showRecentApps();
                }
            }
        }
    };

    public ThreeFingerForTouchPad(Context context) {
        this.mContext = context;
    }

    public void onSystemReady() {
        this.mSlideUpCosine = (float) Math.cos(Math.toRadians(70.0d));
        this.mSlideDownCosine = (float) Math.cos(Math.toRadians(110.0d));
        this.mSlideHorizonCosine = (float) Math.cos(Math.toRadians(20.0d));
        this.mThreePointerTrend = dip2px(this.mContext, 36.0f);
        this.mHorizontalLeftExclusionArea = dip2px(this.mContext, 48.0f);
        this.mWindowManagerPolicy = (WindowManagerPolicy) LocalServices.getService(WindowManagerPolicy.class);
        this.mIMI = (InputManagerInternal) LocalServices.getService(InputManagerInternal.class);
        ContentObserver contentObserver = new ContentObserver(this.mHandler) { // from class: com.android.server.policy.ThreeFingerForTouchPad.3
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange) {
                ThreeFingerForTouchPad.this.updateSettings();
            }
        };
        ContentResolver contentResolver = this.mContext.getContentResolver();
        contentResolver.registerContentObserver(Settings.Secure.getUriFor("navigation_gesture_on"), false, contentObserver, -1);
        contentResolver.registerContentObserver(Settings.Secure.getUriFor("navigation_sliding_switch_app"), false, contentObserver, -1);
        contentResolver.registerContentObserver(Settings.Secure.getUriFor("three_finger_touch"), false, contentObserver, -1);
        contentObserver.onChange(false);
    }

    public void updateSettings() {
        ContentResolver contentResolver = this.mContext.getContentResolver();
        this.mNavigationGestureOn = Settings.Secure.getIntForUser(contentResolver, "navigation_gesture_on", 1, -2) != 0;
        this.mNavigationSlidingSwitchAppOn = Settings.Secure.getIntForUser(contentResolver, "navigation_sliding_switch_app", 0, -2) == 1;
        this.mThreeFingerShotOn = Settings.Secure.getIntForUser(contentResolver, "three_finger_touch", 1, -2) == 1;
        VLog.d(TAG, "navigation change, gestureOn:" + this.mNavigationGestureOn + " slidingSwithAPP:" + this.mNavigationSlidingSwitchAppOn + " mThreeFingerShotOn:" + this.mThreeFingerShotOn);
    }

    public boolean onInputEvent(final MotionEvent event) {
        int pointerCount = event.getPointerCount();
        if (shouldPrintEventLog(event)) {
            VLog.d(TAG, "onInputEvent:" + event);
        }
        switch (event.getAction() & 255) {
            case 0:
                VLog.d(TAG, "gesture start");
                this.mGestureReady = true;
                this.mStartRecord = false;
                this.mGestureMode = 0;
                this.mHasCancelPreviousEvent = false;
                this.mActivePointerId = -1;
                this.mLastInjectMotionEvent = null;
                this.mGestureStartTime = Long.MIN_VALUE;
                this.mCheckForSlideUpPause = false;
                this.mCheckForSlideUpPauseTrend = false;
                this.mHandler.removeCallbacks(this.mResetGestureRunnable);
                this.mHandler.postDelayed(this.mResetGestureRunnable, 500L);
                break;
            case 1:
            case 3:
                if (this.mGestureReady) {
                    if ((event.getAction() & 255) == 3) {
                        if (this.mLastInjectMotionEvent != null) {
                            this.mLastInjectMotionEvent.cancel();
                            this.mLastInjectMotionEvent.setFlagIsFromTouchpadForThreeFinger();
                            injectMotionEvent(this.mLastInjectMotionEvent);
                        } else {
                            VLog.d(TAG, "mLastInjectMotionEvent is null");
                        }
                    }
                    this.mGestureReady = false;
                }
                this.mHasCancelPreviousEvent = false;
                break;
            case 2:
                if (this.mGestureReady && this.mStartRecord && pointerCount == 3) {
                    if (this.mGestureMode == 0) {
                        int disOverThreshold = 0;
                        float[] deltaXs = new float[3];
                        float[] deltaYs = new float[3];
                        float[] dists = new float[3];
                        for (int i = 0; i < 3; i++) {
                            deltaXs[i] = event.getX(i) - this.mFingerStartXs[i];
                            deltaYs[i] = event.getY(i) - this.mFingerStartYs[i];
                            float dist = (float) Math.sqrt((deltaXs[i] * deltaXs[i]) + (deltaYs[i] * deltaYs[i]));
                            dists[i] = dist;
                            if (dist > 10.0f) {
                                disOverThreshold++;
                            }
                        }
                        float[] flingerCosUp = new float[3];
                        if (disOverThreshold == 3) {
                            int tempSlideUpFingers = 0;
                            int tempSlideDownFingers = 0;
                            for (int i2 = 0; i2 < 3; i2++) {
                                flingerCosUp[i2] = (deltaYs[i2] * (-1.0f)) / dists[i2];
                                if (flingerCosUp[i2] > this.mSlideUpCosine) {
                                    tempSlideUpFingers++;
                                }
                                if (flingerCosUp[i2] < this.mSlideDownCosine) {
                                    tempSlideDownFingers++;
                                }
                            }
                            if (tempSlideUpFingers == 3) {
                                this.mGestureMode = 2;
                            } else if (this.mThreeFingerShotOn && tempSlideDownFingers == 3) {
                                this.mGestureMode = 3;
                            } else if (this.mNavigationGestureOn && this.mNavigationSlidingSwitchAppOn) {
                                int tempHorizontal = 0;
                                float[] fingerCosHorizontal = new float[3];
                                int i3 = 0;
                                for (int i4 = 3; i3 < i4; i4 = 3) {
                                    fingerCosHorizontal[i3] = deltaXs[i3] / dists[i3];
                                    if (Math.abs(fingerCosHorizontal[i3]) > this.mSlideHorizonCosine) {
                                        tempHorizontal += fingerCosHorizontal[i3] > 0.0f ? 1 : -1;
                                    }
                                    i3++;
                                }
                                int i5 = Math.abs(tempHorizontal);
                                if (i5 == 3) {
                                    this.mGestureMode = 1;
                                }
                            }
                        }
                        int tempHorizontal2 = this.mGestureMode;
                        if (tempHorizontal2 != 0) {
                            VLog.d(TAG, "detect gesture " + this.mGestureMode + " GestureOn:" + this.mNavigationGestureOn + " SlidingSwitchAppOn:" + this.mNavigationSlidingSwitchAppOn);
                            this.mHandler.post(new Runnable() { // from class: com.android.server.policy.ThreeFingerForTouchPad.4
                                @Override // java.lang.Runnable
                                public void run() throws SecurityException {
                                    String pkg = ThreeFingerForTouchPad.this.getTopApp();
                                    int fcn_name = 0;
                                    switch (ThreeFingerForTouchPad.this.mGestureMode) {
                                        case 1:
                                            fcn_name = 10;
                                            break;
                                        case 2:
                                            fcn_name = 5;
                                            break;
                                        case 3:
                                            fcn_name = 13;
                                            break;
                                    }
                                    VDC_FOR_PAD_J_1.getInstance().recordForTouchPadGesture(fcn_name, 1, pkg, event.getDeviceId());
                                }
                            });
                            break;
                        }
                    } else {
                        int disOverThreshold2 = this.mGestureMode;
                        if (disOverThreshold2 == 2 || this.mGestureMode == 1) {
                            if (this.mHandler.hasCallbacks(this.mResetGestureRunnable)) {
                                this.mHandler.removeCallbacks(this.mResetGestureRunnable);
                            }
                            if (this.mGestureStartTime < 0) {
                                this.mGestureStartTime = event.getEventTime();
                                this.mHandler.postDelayed(this.mUpSlidePauseRunnable, 300L);
                            }
                            if (this.mNavigationGestureOn) {
                                if (this.mActivePointerId != -1) {
                                    int lastPointIndex = this.mLastMotionEvent.findPointerIndex(this.mActivePointerId);
                                    int currPointIndex = event.findPointerIndex(this.mActivePointerId);
                                    float deltaX = event.getX(currPointIndex) - this.mLastMotionEvent.getX(lastPointIndex);
                                    float deltaY = event.getY(currPointIndex) - this.mLastMotionEvent.getY(lastPointIndex);
                                    float x = this.mLastInjectMotionEvent.getX();
                                    float y = this.mLastInjectMotionEvent.getY();
                                    float expectX = x + deltaX;
                                    float expectY = y + deltaY;
                                    if (this.mGestureMode == 2) {
                                        expectX = x;
                                        if (expectY < 0.0f) {
                                            expectY = 0.0f;
                                        } else if (expectY > this.logicalHeight) {
                                            expectY = this.logicalHeight;
                                        }
                                    } else if (this.mGestureMode == 1) {
                                        expectY = y;
                                    }
                                    this.mLastInjectMotionEvent = MotionEvent.obtain(this.mLastInjectMotionEvent.getDownTime(), SystemClock.uptimeMillis(), 2, expectX, expectY, 1.0f, 1.0f, this.mLastInjectMotionEvent.getMetaState(), 1.0f, 1.0f, this.mLastInjectMotionEvent.getDeviceId(), 0, this.mLastInjectMotionEvent.getSource(), 0);
                                    this.mLastInjectMotionEvent.setFlagIsFromTouchpadForThreeFinger();
                                    injectMotionEvent(this.mLastInjectMotionEvent);
                                } else {
                                    this.mActivePointerId = 0;
                                    float x2 = event.getX(event.findPointerIndex(this.mActivePointerId));
                                    float y2 = event.getY(event.findPointerIndex(this.mActivePointerId));
                                    long now = SystemClock.uptimeMillis();
                                    Point point = getFirstInjectPoint(this.mGestureMode, x2, y2);
                                    this.mLastInjectMotionEvent = MotionEvent.obtain(now, now, 0, point.x, point.y, 1.0f, 1.0f, event.getMetaState(), 1.0f, 1.0f, event.getDeviceId(), 0, event.getSource(), 0);
                                    this.mLastInjectMotionEvent.setFlagIsFromTouchpadForThreeFinger();
                                    injectMotionEvent(this.mLastInjectMotionEvent);
                                }
                                this.mLastMotionEvent = MotionEvent.obtainNoHistory(event);
                                break;
                            } else if (!this.mCheckForSlideUpPauseTrend) {
                                boolean tempY = true;
                                int[] fingerEndXs = new int[3];
                                int[] fingerEndYs = new int[3];
                                int i6 = 0;
                                for (int i7 = 3; i6 < i7; i7 = 3) {
                                    fingerEndXs[i6] = (int) event.getX(i6);
                                    fingerEndYs[i6] = (int) event.getY(i6);
                                    int delatY = fingerEndYs[i6] - this.mFingerStartYs[i6];
                                    tempY &= delatY * (-1) > this.mThreePointerTrend;
                                    i6++;
                                }
                                if (tempY) {
                                    this.mCheckForSlideUpPauseTrend = true;
                                    VLog.d(TAG, "slide up distance is enough");
                                }
                                if (this.mCheckForSlideUpPause && this.mCheckForSlideUpPauseTrend) {
                                    boolean isKeyguardLocked = this.mWindowManagerPolicy.isKeyguardLocked();
                                    VLog.d(TAG, "showRecent isKeyGuardLocked:" + isKeyguardLocked);
                                    if (!isKeyguardLocked) {
                                        this.mWindowManagerPolicy.showRecentApps();
                                        break;
                                    }
                                }
                            }
                        }
                    }
                }
                break;
            case 5:
                if (pointerCount >= 3 && !this.mHasCancelPreviousEvent) {
                    VLog.d(TAG, "cancel previous event");
                    cancelPreviousEvent(event);
                    this.mHasCancelPreviousEvent = true;
                }
                if (this.mGestureReady && pointerCount >= 3) {
                    if (pointerCount > 3) {
                        VLog.d(TAG, "pointcout more than three fingers");
                        this.mGestureReady = false;
                    }
                    if (pointerCount == 3) {
                        this.mStartRecord = true;
                        for (int i8 = 0; i8 < pointerCount; i8++) {
                            this.mFingerStartXs[i8] = (int) event.getX(i8);
                            this.mFingerStartYs[i8] = (int) event.getY(i8);
                        }
                        break;
                    }
                }
                break;
            case 6:
                log(" pointer_up mGestureReady:" + this.mGestureReady + " mStartRecord:" + this.mStartRecord + " mGestureMode:" + this.mGestureMode);
                if (this.mGestureReady && (this.mGestureMode == 2 || this.mGestureMode == 1)) {
                    this.mGestureReady = false;
                    if (this.mNavigationGestureOn) {
                        int lastPointIndex2 = this.mLastMotionEvent.findPointerIndex(this.mActivePointerId);
                        int currPointIndex2 = event.findPointerIndex(this.mActivePointerId);
                        float deltaX2 = event.getX(currPointIndex2) - this.mLastMotionEvent.getX(lastPointIndex2);
                        float deltaY2 = event.getY(currPointIndex2) - this.mLastMotionEvent.getY(lastPointIndex2);
                        float x3 = this.mLastInjectMotionEvent.getX();
                        float y3 = this.mLastInjectMotionEvent.getY();
                        float expectX2 = x3 + deltaX2;
                        float expectY2 = y3 + deltaY2;
                        if (this.mGestureMode == 2) {
                            expectX2 = x3;
                            if (expectY2 < 0.0f) {
                                expectY2 = 0.0f;
                            } else if (expectY2 > this.logicalHeight) {
                                expectY2 = this.logicalHeight;
                            }
                        } else if (this.mGestureMode == 1) {
                            expectY2 = y3;
                        }
                        this.mLastInjectMotionEvent = MotionEvent.obtain(this.mLastInjectMotionEvent.getDownTime(), SystemClock.uptimeMillis(), 1, expectX2, expectY2, 1.0f, 1.0f, this.mLastInjectMotionEvent.getMetaState(), 1.0f, 1.0f, this.mLastInjectMotionEvent.getDeviceId(), 0, this.mLastInjectMotionEvent.getSource(), 0);
                        this.mLastInjectMotionEvent.setFlagIsFromTouchpadForThreeFinger();
                        injectMotionEvent(this.mLastInjectMotionEvent);
                    } else {
                        this.mHandler.removeCallbacks(this.mUpSlidePauseRunnable);
                        if (!this.mCheckForSlideUpPause) {
                            boolean tempY2 = true;
                            int[] fingerEndXs2 = new int[3];
                            int[] fingerEndYs2 = new int[3];
                            for (int i9 = 0; i9 < 3; i9++) {
                                fingerEndXs2[i9] = (int) event.getX(i9);
                                fingerEndYs2[i9] = (int) event.getY(i9);
                                int delatY2 = fingerEndYs2[i9] - this.mFingerStartYs[i9];
                                boolean isFlinger = delatY2 * (-1) > this.mThreePointerTrend;
                                VLog.d(TAG, "startY:" + this.mFingerStartYs[i9] + " endY:" + fingerEndYs2[i9] + " isFlinger:" + isFlinger + " mThreePointerTrend:" + this.mThreePointerTrend);
                                tempY2 &= isFlinger;
                            }
                            boolean isKeyguardLocked2 = this.mWindowManagerPolicy.isKeyguardLocked();
                            VLog.d(TAG, "tempY: " + tempY2 + " isKeyguardLock:" + isKeyguardLocked2);
                            if (tempY2 && !isKeyguardLocked2) {
                                this.mWindowManagerPolicy.launchHomeFromHotKey(0, true, true);
                                VLog.d(TAG, "three finger up, gohome");
                            }
                        }
                    }
                } else if (this.mGestureReady && this.mGestureMode == 3 && this.mStartRecord) {
                    maybeTriggerThreeFingerSlide(event);
                }
                this.mStartRecord = false;
                break;
        }
        return this.mHasCancelPreviousEvent;
    }

    private void cancelPreviousEvent(MotionEvent event) {
        try {
            MotionEvent inject = event.copy();
            inject.cancel();
            if (shouldPrintEventLog(event)) {
                VLog.d(TAG, "inject cancel event:" + inject);
            }
            this.mIMI.injectInputEvent(inject, 0, 1048576);
        } catch (Exception e) {
            VLog.e(TAG, "inject event failed:", e);
        }
    }

    private void injectMotionEvent(MotionEvent event) {
        if (shouldPrintEventLog(event)) {
            VLog.d(TAG, "inject:" + event);
        }
        if (event.getAction() == 0) {
            this.mLastMoveTime = event.getEventTime();
        } else if (event.getAction() == 2) {
            long interval = event.getEventTime() - this.mLastMoveTime;
            if (interval < 10) {
                return;
            } else {
                this.mLastMoveTime = event.getEventTime();
            }
        }
        try {
            this.mIMI.injectInputEvent(event, 0, 1048576);
        } catch (Exception e) {
            VLog.e(TAG, "inject event failed:", e);
        }
    }

    private Point getFirstInjectPoint(int gestureMode, float x, float y) {
        DisplayManagerInternal dmi = (DisplayManagerInternal) LocalServices.getService(DisplayManagerInternal.class);
        DisplayInfo info = dmi.getDisplayInfo(0);
        this.logicalWidth = info.logicalWidth;
        this.logicalHeight = info.logicalHeight;
        VLog.d(TAG, "info: logicalWidth:" + this.logicalWidth + " logicalHeight:" + this.logicalHeight + " startX:" + x + " startY:" + y);
        if (gestureMode == 2) {
            return new Point((this.logicalWidth / 2) - 1, this.logicalHeight - 1);
        }
        if (gestureMode == 1) {
            float expectX = x;
            if (expectX <= this.mHorizontalLeftExclusionArea) {
                expectX = this.mHorizontalLeftExclusionArea;
            } else if (expectX >= this.logicalWidth) {
                expectX = this.logicalWidth - 1;
            }
            return new Point((int) expectX, this.logicalHeight - 1);
        }
        return null;
    }

    private boolean shouldPrintEventLog(MotionEvent motionEvent) {
        if (motionEvent.getAction() != 2 && motionEvent.getAction() != 7 && motionEvent.getAction() != 8 && motionEvent.getAction() != 4) {
            return true;
        }
        return false;
    }

    private int dip2px(Context context, float dp) {
        float density = context.getResources().getDisplayMetrics().density;
        return (int) ((dp * density) + 0.5f);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getTopApp() throws SecurityException {
        ActivityManager am = (ActivityManager) this.mContext.getSystemService(VivoFirewall.TYPE_ACTIVITY);
        List<ActivityManager.RunningTaskInfo> runningTasks = am.getRunningTasks(1);
        if (runningTasks == null || runningTasks.isEmpty()) {
            return "";
        }
        ActivityManager.RunningTaskInfo taskInfo = runningTasks.get(0);
        String topActivity = taskInfo.baseActivity.getPackageName();
        return topActivity;
    }

    private void maybeTriggerThreeFingerSlide(MotionEvent event) {
        int pointerCount = event.getPointerCount();
        boolean tmpY = true;
        for (int i = 0; i < pointerCount && i < 3; i++) {
            int endY = (int) event.getY(i);
            int deltaY = endY - this.mFingerStartYs[i];
            boolean z = false;
            boolean isFlinger = deltaY * 1 > 200;
            log(i + "~start:(" + this.mFingerStartXs[i] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + this.mFingerStartYs[i] + ") now:(" + event.getX(i) + VivoWmsFoldUiUtil.COMMA_SEPARATOR + endY + ")");
            log(i + "~startY:" + this.mFingerStartYs[i] + " ,endY:" + endY + " ,isFlinger=" + isFlinger + " deltaY:" + deltaY);
            if (tmpY && isFlinger) {
                z = true;
            }
            tmpY = z;
        }
        if (tmpY) {
            log("requestScreenShot.");
            this.mWindowManagerPolicy.takeScreenShotForTouchPad();
        }
    }

    private void log(String message) {
        if (VivoPolicyUtil.IS_LOG_OPEN) {
            VLog.d(TAG, message);
        }
    }
}
