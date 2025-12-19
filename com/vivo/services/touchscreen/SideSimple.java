package com.vivo.services.touchscreen;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.provider.Settings;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import com.android.server.am.firewall.VivoJumpPromptController;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class SideSimple {
    private static final int BACK_MIN_SWIPE_DISTANCE_DP = 45;
    private static final int BACK_MIN_SWIPE_VELOCITY = 100;
    public static final String GESTURE_BOTTOM = "SideSlideGestureBar-Bottom";
    public static final String GESTURE_LEFT = "SideSlideGestureBar-Left";
    public static final String GESTURE_RIGHT = "SideSlideGestureBar-Right";
    private static final int HOVER_MAX_VELOCITY_DP_PER_S = 500;
    private static final int HOVER_MIN_SWIPE_DISTANCE_DP = 80;
    private static final int HOVER_MIN_TIMEOUT = 300;
    private static final int LONG_PRESS_TIMEOUT_MS = 150;
    private static final int LONG_PRESS_TIMEOUT_MS_GAP = 20;
    private static final int MSG_HOVER_GESTURE = 1000;
    public static final String NAVIGATION_GESTURE_SIDE_SLIDE_BAR_SIZE = "navigation_gesture_sideslide_bar_size";
    public static final int SCREEN_EDGE_BOTTOM = 4;
    public static final int SCREEN_EDGE_LEFT = 1;
    public static final int SCREEN_EDGE_RIGHT = 2;
    public static final int SCREEN_EDGE_TOP = 3;
    public static final int SCREEN_EDGE_UNKNOWN = 0;
    public static final String SIDE_VERSION = "V1.0.0";
    public static final int SWIPE_DIRECTION_DOWN = 2;
    public static final int SWIPE_DIRECTION_LEFT = 3;
    public static final int SWIPE_DIRECTION_NONE = 0;
    public static final int SWIPE_DIRECTION_RIGHT = 4;
    public static final int SWIPE_DIRECTION_UP = 1;
    private static final String TAG = "SideSimple";
    public static final Uri VIRTUAL_SIDESIMPLE_URI = Uri.parse("content://com.example.provider/SideSimple");
    private float mBackMinSwipeDistance;
    private float mBackMinSwipeVelocity;
    private Context mContext;
    private float mDensity;
    private float mDownRawX;
    private float mDownRawY;
    private float mDownX;
    private float mDownY;
    private boolean mHasAvailableSwipe;
    private boolean mHasHandledHover;
    private float mHoverMaxVelocity;
    private float mHoverMinDistance;
    private boolean mIsDownInBackArea;
    private boolean mIsLongPressEvent;
    private float mMoveRawX;
    private float mMoveRawY;
    private int mScreenEdge;
    private int mScreenWidth;
    private VelocityTracker mVelocityTracker;
    private int mAvailableSwipeDirection = 4;
    private int mHorizontalSwipeAngle = 70;
    private int mSwipeDirection = 0;
    private long mLongPressTimeout = 150;
    private int mSideBackSize = 24;
    private Runnable mLongPressRunnable = new Runnable() { // from class: com.vivo.services.touchscreen.SideSimple.1
        @Override // java.lang.Runnable
        public void run() {
            SideSimple.this.mIsLongPressEvent = true;
            VSlog.i(SideSimple.TAG, "PRESS PRESS PRESS");
        }
    };
    private Handler mUiHandler = new Handler(Looper.getMainLooper()) { // from class: com.vivo.services.touchscreen.SideSimple.3
        @Override // android.os.Handler
        public void handleMessage(Message msg) throws JSONException {
            VSlog.i(SideSimple.TAG, "----- msg.what :%d" + msg.what);
            if (msg.what == 1000) {
                SideSimple.this.handleHoverGesture();
            }
        }
    };
    private int mHoverMinTime = 300;

    public void setHorizontalSwipeAngle(int angle) {
        this.mHorizontalSwipeAngle = angle;
    }

    public boolean onTouchEvent(MotionEvent event) {
        int actionMasked = event.getActionMasked();
        float rawX = event.getRawX();
        float rawY = event.getRawY();
        switch (actionMasked) {
            case 0:
                handleDown(event, rawX, rawY);
                break;
            case 1:
                handleUp(event, rawX, rawY);
                break;
            case 2:
                handleMove(event, rawX, rawY);
                break;
            case 3:
                handleCancel(event, rawX, rawY);
                break;
        }
        return true;
    }

    private void handleDown(MotionEvent event, float touchX, float touchY) {
        this.mDownRawX = touchX;
        this.mDownRawY = touchY;
        this.mDownX = event.getX();
        this.mDownY = event.getY();
        this.mSwipeDirection = 0;
        this.mIsLongPressEvent = false;
        this.mLongPressTimeout = 150L;
        this.mHasAvailableSwipe = false;
        this.mHasHandledHover = false;
        this.mSideBackSize = getSideGestureBarSize(this.mContext, 24);
        if (touchX <= this.mSideBackSize * this.mDensity) {
            this.mIsDownInBackArea = true;
            this.mScreenEdge = 1;
        } else if (touchX >= this.mScreenWidth - (this.mSideBackSize * this.mDensity)) {
            this.mIsDownInBackArea = true;
            this.mScreenEdge = 2;
        } else {
            this.mIsDownInBackArea = false;
            this.mScreenEdge = 0;
        }
        if (!this.mIsDownInBackArea) {
            return;
        }
        this.mUiHandler.postDelayed(this.mLongPressRunnable, this.mLongPressTimeout);
    }

    private void handleMove(MotionEvent event, float touchX, float touchY) {
        float deltaX = touchX - this.mDownRawX;
        float deltaY = touchY - this.mDownRawY;
        float distanceX = Math.abs(deltaX);
        float distanceY = Math.abs(deltaY);
        if (!this.mIsDownInBackArea || this.mIsLongPressEvent) {
            return;
        }
        this.mIsLongPressEvent = false;
        this.mUiHandler.removeCallbacks(this.mLongPressRunnable);
        if (this.mSwipeDirection == 0) {
            double tan = distanceY / distanceX;
            double degrees = Math.toDegrees(Math.atan(tan));
            if (tan < Math.tan(Math.toRadians(this.mHorizontalSwipeAngle))) {
                this.mSwipeDirection = deltaX > 0.0f ? 4 : 3;
            } else {
                this.mSwipeDirection = deltaY > 0.0f ? 2 : 1;
            }
            VSlog.i(TAG, "handleMove: mSwipeDirection=" + this.mSwipeDirection + (degrees != 0.0d ? ", degrees=" + degrees : "") + ", mHorizontalSwipeAngle=" + this.mHorizontalSwipeAngle);
        }
        if (isAvailableSwipeDirection()) {
            onAvailableSwipe(this.mScreenEdge, event);
        }
    }

    private void handleUp(MotionEvent event, float touchX, float touchY) {
        if (!this.mIsDownInBackArea) {
            return;
        }
        this.mUiHandler.removeCallbacks(this.mLongPressRunnable);
        onMotionUpOrCancel(this.mScreenEdge, event);
    }

    private void handleCancel(MotionEvent event, float touchX, float touchY) {
        this.mUiHandler.removeCallbacks(this.mLongPressRunnable);
        onMotionUpOrCancel(this.mScreenEdge, event);
    }

    private boolean isAvailableSwipeDirection() {
        return this.mSwipeDirection == 3 || this.mSwipeDirection == 4;
    }

    public void onAvailableSwipe(int screenEdge, MotionEvent event) {
        if (!this.mHasAvailableSwipe) {
            initVelocityTrackerIfNotExists();
            this.mHasAvailableSwipe = true;
        }
        if (this.mVelocityTracker != null) {
            this.mVelocityTracker.addMovement(event);
        }
        if (screenEdge == 1 || screenEdge == 2) {
            if (this.mVelocityTracker != null) {
                this.mVelocityTracker.computeCurrentVelocity(1000);
                float velocityX = this.mVelocityTracker.getXVelocity();
                float velocityY = this.mVelocityTracker.getYVelocity();
                if (Math.abs(velocityX) < this.mHoverMaxVelocity && Math.abs(velocityY) < this.mHoverMaxVelocity && Math.abs(event.getRawX() - this.mDownX) > this.mHoverMinDistance) {
                    if (!this.mUiHandler.hasMessages(1000) && !this.mHasHandledHover) {
                        this.mMoveRawX = event.getRawX();
                        this.mMoveRawY = event.getRawY();
                        this.mUiHandler.sendEmptyMessageDelayed(1000, this.mHoverMinTime);
                        return;
                    }
                    return;
                }
                this.mUiHandler.removeMessages(1000);
                return;
            }
            VSlog.i(TAG, "mVelocityTracker is null");
        }
    }

    /* JADX WARN: Code restructure failed: missing block: B:16:0x0095, code lost:
    
        r6 = true;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void onMotionUpOrCancel(final int r18, android.view.MotionEvent r19) {
        /*
            Method dump skipped, instructions count: 278
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.touchscreen.SideSimple.onMotionUpOrCancel(int, android.view.MotionEvent):void");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleHoverGesture() throws JSONException {
        VSlog.i(TAG, "----- handleHoverGesture111:");
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("version", SIDE_VERSION);
            jsonObject.put(VivoJumpPromptController.DEEPLINK_PARAM_TIMESTAMP, System.currentTimeMillis());
            jsonObject.put("downX", this.mDownX);
            jsonObject.put("downY", this.mDownY);
            jsonObject.put("lastmoveX", this.mMoveRawX);
            jsonObject.put("lastmoveY", this.mMoveRawY);
            jsonObject.put("swipeDirection", this.mSwipeDirection);
            jsonObject.put("screenEdge", this.mScreenEdge);
            String jsonStr = jsonObject.toString();
            VSlog.i(TAG, "vivo_touchscreen_hover_gesture:" + jsonStr);
            Settings.System.putString(this.mContext.getContentResolver(), "vivo_touchscreen_hover_gesture", jsonStr);
        } catch (JSONException e) {
            e.printStackTrace();
        }
        this.mHasHandledHover = true;
        VSlog.i(TAG, "handleHoverGesture2");
    }

    private void initVelocityTrackerIfNotExists() {
        if (this.mVelocityTracker == null) {
            this.mVelocityTracker = VelocityTracker.obtain();
        }
    }

    private void recycleVelocityTracker() {
        if (this.mVelocityTracker != null) {
            this.mVelocityTracker.recycle();
            this.mVelocityTracker = null;
        }
    }

    public SideSimple(Context context) {
        this.mDensity = 0.0f;
        this.mScreenWidth = 0;
        this.mContext = context;
        this.mDensity = context.getResources().getDisplayMetrics().density;
        this.mScreenWidth = context.getResources().getDisplayMetrics().widthPixels;
        this.mBackMinSwipeDistance = this.mDensity * 45.0f;
        this.mBackMinSwipeVelocity = this.mDensity * 100.0f;
        this.mHoverMinDistance = this.mDensity * 80.0f;
        this.mHoverMaxVelocity = this.mDensity * 500.0f;
    }

    public static int getSideGestureBarSize(Context context, int defaultValue) {
        return Settings.Secure.getInt(context.getContentResolver(), NAVIGATION_GESTURE_SIDE_SLIDE_BAR_SIZE, defaultValue);
    }
}
