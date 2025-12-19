package com.android.server.policy.motion;

import android.app.ActivityManagerNative;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.graphics.RectF;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.os.Handler;
import android.os.PowerManager;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.os.Vibrator;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.MathUtils;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.WindowManager;
import android.view.WindowManagerPolicyConstants;
import com.android.server.policy.VivoWMPHook;
import com.vivo.common.utils.VLog;

/* loaded from: classes.dex */
public final class VivoMSPointerEventListener implements WindowManagerPolicyConstants.PointerEventListener {
    private Context mContext;
    private GestureDetector mGestureDetector = null;
    private Handler mHandler;

    public VivoMSPointerEventListener(Context context) {
        this.mContext = null;
        this.mHandler = null;
        this.mContext = context;
        this.mHandler = new Handler();
        new Thread(new Runnable() { // from class: com.android.server.policy.motion.VivoMSPointerEventListener.1
            @Override // java.lang.Runnable
            public void run() {
                while (!ActivityManagerNative.isSystemReady()) {
                    SystemClock.sleep(500L);
                }
                VivoMSPointerEventListener.this.printf("System is ready, createGestureDetector.");
                VivoMSPointerEventListener.this.createGestureDetector();
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void createGestureDetector() {
        this.mHandler.post(new Runnable() { // from class: com.android.server.policy.motion.VivoMSPointerEventListener.2
            @Override // java.lang.Runnable
            public void run() {
                VivoMSPointerEventListener.this.mGestureDetector = new GestureDetector(VivoMSPointerEventListener.this.mContext, VivoMSPointerEventListener.this.new MSGestureListener());
            }
        });
    }

    public void onPointerEvent(MotionEvent event) {
        if (this.mGestureDetector == null) {
            VLog.w(VivoWMPHook.TAG, "VMSGesture Warning: system isn't ready!");
        } else {
            this.mGestureDetector.onTouchEvent(event);
        }
    }

    class MSGestureListener implements GestureDetector.OnGestureListener {
        static final String TAG_MS = "VMSGesture";
        private final String ACTION_SCREEN_RESOLUTION_CHANGED;
        private final float BACK_LEFT_X;
        private final float BACK_RIGHT_X;
        public final boolean DEBUG_MS;
        private final float FLING_VELOCITY_LEFT;
        private final float FLING_VELOCITY_RIGHT;
        private final float INVALID_NUM;
        private final float MAX_FIRST_TO_RIGHT_Y_INTERVAL;
        private final float MOVE_LENGTH_FORTH;
        private final float START_MAX_X;
        private final float START_MAX_Y;
        private final float START_MIN_X;
        private final float START_MIN_Y;
        public final String STRING_SMART_SIDE_DOCK_OPEN;
        public final String STRING_SMART_SIDE_DOCK_RANGE;
        private final int VIBRATE_DURATION;
        private final float X_MOVE_MAX_LENGTH;
        private final float X_MOVE_MIN_LENGTH;
        private final float Y_MOVE_MAX_LENGTH;
        private boolean isBackLengthEnough;
        private boolean isChangeOrigentation;
        private boolean isFistMoveToRight;
        private boolean isForthLengthEnough;
        public final Uri isSmartSideDockOpenUri;
        private boolean isStarted;
        private float mBaceRightX;
        private float mBackLeftX;
        private int mChangeOrientationTimes;
        private float mChangeOrigentationX;
        private float mChangeOrigentationY;
        private final DisplayManager.DisplayListener mDisplayListener;
        DisplayManager mDisplayManager;
        private DisplayMetrics mDisplayMetrics;
        private float mFirstScrollX;
        private float mFirstScrollY;
        private float mFlingMinVelocityToLeft;
        private float mFlingMinVelocityToRight;
        private float mForthMoveEnouthLength;
        private boolean mIsSmartSideDockOpen;
        private float mLastScrollX;
        private float mLastScrollY;
        private float mMaxFirstToLastYInterval;
        private float mMaxY;
        private float mMinY;
        private ScreenResolutionReceiver mScreenResolutionReveiver;
        private RectF mSmartSideDockRange;
        private SmartSideDockSettingObserver mSmartSideDockSettingObserver;
        private float mStartScrollMaxX;
        private float mStartScrollMaxY;
        private float mStartScrollMinX;
        private float mStartScrollMinY;
        private Vibrator mVibrator;
        private float mXMoveLength;
        private float mXMoveMaxLength;
        private float mXMoveMinLength;
        private float mYMoveMaxLength;
        public final Uri smartSideDockRangeUri;

        private void resetFlag(float x, float y) {
            this.mFirstScrollX = x;
            this.mFirstScrollY = y;
            this.mLastScrollX = x;
            this.mLastScrollY = y;
            this.mChangeOrigentationX = -0.1f;
            this.mChangeOrigentationY = -0.1f;
            this.isStarted = false;
            this.isFistMoveToRight = false;
            this.isForthLengthEnough = false;
            this.isBackLengthEnough = false;
            this.isChangeOrigentation = false;
            this.mChangeOrientationTimes = 0;
            this.mMaxY = 0.0f;
            this.mMinY = 0.0f;
            this.mXMoveLength = 0.0f;
        }

        private void setMinScreenShow(boolean windowPosLeft) {
            int msWindowPos;
            boolean isSPS = SystemProperties.getBoolean("sys.super_power_save", false);
            if (isSPS) {
                VLog.v(TAG_MS, "setMinScreenShow enter but isSPS:" + isSPS + " and return");
                return;
            }
            boolean isGestureEnable = Settings.System.getIntForUser(VivoMSPointerEventListener.this.mContext.getContentResolver(), "vivo_mini_screen_gesture_enable", 0, -2) == 1;
            if (!isGestureEnable) {
                VLog.v(TAG_MS, "setMinScreenShow enter but isGestureEnable:" + isGestureEnable + " and return");
                return;
            }
            PowerManager powerManager = (PowerManager) VivoMSPointerEventListener.this.mContext.getSystemService("power");
            boolean screenOn = powerManager.isScreenOn();
            KeyguardManager keyguardManager = (KeyguardManager) VivoMSPointerEventListener.this.mContext.getSystemService("keyguard");
            boolean keyguardLocked = keyguardManager.isKeyguardLocked();
            VLog.v(TAG_MS, "setMinScreenShow enter start");
            if (screenOn && !keyguardLocked) {
                WindowManager windowManager = (WindowManager) VivoMSPointerEventListener.this.mContext.getSystemService("window");
                int rotation = windowManager.getDefaultDisplay().getRotation();
                if (rotation != 0) {
                    VLog.v(TAG_MS, "rotation = " + rotation + "just return and not start minscreen");
                    return;
                }
                this.mVibrator.vibrate(60L);
                if (windowPosLeft) {
                    msWindowPos = 0;
                } else {
                    msWindowPos = 1;
                }
                VLog.v(TAG_MS, "setMinScreenShow success msWindowPos:" + msWindowPos + " VIBRATE_DURATION:60");
                Intent msIntent = new Intent();
                msIntent.setAction("android.action.multifloatingtask.showsmallwindow");
                msIntent.putExtra("windowPosValue", msWindowPos);
                msIntent.addFlags(16777216);
                msIntent.addFlags(268435456);
                VivoMSPointerEventListener.this.mContext.sendBroadcastAsUser(msIntent, UserHandle.CURRENT);
            }
        }

        private boolean checkFirstMoveAngle() {
            float internalX = Math.abs(this.mFirstScrollX - this.mChangeOrigentationX);
            float internalY = Math.abs(this.mFirstScrollY - this.mChangeOrigentationY);
            if (internalX > internalY) {
                return true;
            }
            if (this.DEBUG_MS) {
                VLog.v(TAG_MS, "checkFirstMoveAngle mFirstScrollY:" + this.mFirstScrollY + " mChangeOrigentationX:" + this.mChangeOrigentationX + " mFirstScrollY:" + this.mFirstScrollY + " mChangeOrigentationY:" + this.mChangeOrigentationY);
                return false;
            }
            return false;
        }

        private boolean checkFirstToLastYInterval() {
            float interval = Math.abs(this.mFirstScrollY - this.mLastScrollY);
            if (interval <= this.mMaxFirstToLastYInterval) {
                return true;
            }
            if (this.DEBUG_MS) {
                VLog.v(TAG_MS, "checkFirstToLastYInterval mFirstScrollY:" + this.mFirstScrollY + " mLastScrollY:" + this.mLastScrollY + " mMaxFirstToLastYInterval:" + this.mMaxFirstToLastYInterval);
                return false;
            }
            return false;
        }

        private boolean checkMoveLengthEnough(float endFlingX, float endFlingY) {
            float forthLength = Math.abs(this.mChangeOrigentationX - this.mFirstScrollX);
            if (endFlingX > this.mBackLeftX && endFlingX < this.mBaceRightX) {
                if (this.DEBUG_MS) {
                    VLog.v(TAG_MS, "checkMoveLengthEnough end fling x = " + endFlingX + " not enough");
                }
                return false;
            }
            if (this.DEBUG_MS) {
                VLog.v(TAG_MS, "checkMoveLengthEnough mChangeOrigentationX:" + this.mChangeOrigentationX + " mFirstScrollX:" + this.mFirstScrollX + " endFlingX:" + endFlingX);
            }
            if (forthLength >= this.mForthMoveEnouthLength) {
                return true;
            }
            if (this.DEBUG_MS) {
                VLog.v(TAG_MS, " end forthLength = " + forthLength + " not enough");
                VLog.v(TAG_MS, "checkMoveLengthEnough false");
            }
            return false;
        }

        private boolean checkMoveYLengthToLarge() {
            if (this.DEBUG_MS) {
                VLog.v(TAG_MS, "checkMoveYLengthToLarge mMaxY=" + this.mMaxY + "mMinY=" + this.mMinY);
            }
            float Length = Math.abs(this.mMaxY - this.mMinY);
            if (Length < this.mYMoveMaxLength) {
                VLog.v(TAG_MS, "minscreen checkMoveYLengthToLarge true");
                return true;
            }
            if (this.DEBUG_MS) {
                VLog.v(TAG_MS, "checkMoveYLengthToLarge false: to large");
                return false;
            }
            return false;
        }

        private boolean checkMoveXLength() {
            if (this.DEBUG_MS) {
                VLog.v(TAG_MS, "checkMoveXLength mXMoveLength=" + this.mXMoveLength);
            }
            float Length = this.mXMoveLength;
            if (Length < this.mXMoveMaxLength && Length > this.mXMoveMinLength) {
                VLog.v(TAG_MS, "minscreen checkMoveXLength true");
                return true;
            }
            if (this.DEBUG_MS) {
                VLog.v(TAG_MS, "checkMoveXLength false: to large");
                return false;
            }
            return false;
        }

        private boolean checkFlingVelocity(float velocity) {
            if (this.isFistMoveToRight) {
                if (Math.abs(velocity) >= this.mFlingMinVelocityToRight) {
                    return true;
                }
            } else if (Math.abs(velocity) >= this.mFlingMinVelocityToLeft) {
                return true;
            }
            if (this.DEBUG_MS) {
                VLog.v(TAG_MS, "checkFlingVelocity velocity=" + velocity + " isFistMoveToRight:" + this.isFistMoveToRight + " mFlingMinVelocityToRight:" + this.mFlingMinVelocityToRight + " mFlingMinVelocityToLeft:" + this.mFlingMinVelocityToLeft);
                return false;
            }
            return false;
        }

        private boolean checkStartY() {
            if (this.mFirstScrollY < this.mStartScrollMinY || this.mFirstScrollY > this.mStartScrollMaxY) {
                if (this.DEBUG_MS) {
                    VLog.v(TAG_MS, "checkStartY mFirstScrollY=" + this.mFirstScrollY + " mStartScrollMinY:" + this.mStartScrollMinY + " mStartScrollMaxY:" + this.mStartScrollMaxY);
                    return false;
                }
                return false;
            }
            return true;
        }

        @Override // android.view.GestureDetector.OnGestureListener
        public boolean onDown(MotionEvent arg0) {
            return false;
        }

        @Override // android.view.GestureDetector.OnGestureListener
        public boolean onFling(MotionEvent arg0, MotionEvent arg1, float arg2, float arg3) {
            if (arg0 == null || arg1 == null) {
                VLog.w(TAG_MS, "onFling arg0=" + arg0 + " arg1=" + arg1);
                resetFlag(-0.1f, -0.1f);
                return false;
            }
            boolean windowPosLeft = this.isFistMoveToRight;
            if (this.DEBUG_MS) {
                VLog.v(TAG_MS, "onFling +arg0.getX:" + arg0.getX() + " arg0.getY:" + arg0.getY() + " " + arg2 + " " + arg3);
                VLog.v(TAG_MS, "onFling +arg1.getX:" + arg1.getX() + " arg1.getY:" + arg1.getY());
            }
            this.mLastScrollX = arg1.getX();
            this.mLastScrollY = arg1.getY();
            if (arg0.getX() != arg1.getX() || arg0.getY() != arg1.getY()) {
                if (this.DEBUG_MS) {
                    VLog.v(TAG_MS, "onFling mChangeOrientationTimes= " + this.mChangeOrientationTimes + " isChangeOrigentation=" + this.isChangeOrigentation);
                }
                if (this.isChangeOrigentation && checkMoveLengthEnough(arg1.getX(), arg1.getY()) && this.mChangeOrientationTimes <= 10 && checkFlingVelocity(arg2) && checkMoveYLengthToLarge() && checkStartY() && checkFirstToLastYInterval() && checkFirstMoveAngle() && checkMoveXLength()) {
                    if (this.DEBUG_MS) {
                        VLog.v(TAG_MS, "onFling enter 3");
                    }
                    resetFlag(-0.1f, -0.1f);
                    setMinScreenShow(windowPosLeft);
                } else {
                    resetFlag(-0.1f, -0.1f);
                }
            } else {
                resetFlag(-0.1f, -0.1f);
            }
            return false;
        }

        @Override // android.view.GestureDetector.OnGestureListener
        public void onLongPress(MotionEvent arg0) {
        }

        @Override // android.view.GestureDetector.OnGestureListener
        public boolean onScroll(MotionEvent arg0, MotionEvent arg1, float arg2, float arg3) {
            if (arg0 == null || arg1 == null) {
                VLog.w(TAG_MS, "onScroll arg0=" + arg0 + " arg1=" + arg1);
                resetFlag(-0.1f, -0.1f);
                return false;
            }
            if (this.DEBUG_MS) {
                VLog.v(TAG_MS, "scroll +arg0.getX:" + arg0.getX() + " arg0.getY:" + arg0.getY() + " " + arg2 + " " + arg3);
                VLog.v(TAG_MS, "scroll +arg1.getX:" + arg1.getX() + " arg1.getY:" + arg1.getY());
            }
            float arg0X = arg0.getX();
            float arg0Y = arg0.getY();
            float arg1X = arg1.getX();
            float arg1Y = arg1.getY();
            if (!this.isStarted) {
                if (arg2 > 0.0f && arg0X > this.mStartScrollMaxX) {
                    this.mMaxY = arg0Y;
                    this.mMinY = arg0Y;
                    this.mFirstScrollX = arg0X;
                    this.mFirstScrollY = arg0Y;
                    this.isFistMoveToRight = false;
                    this.isStarted = true;
                    if (this.DEBUG_MS) {
                        VLog.v(TAG_MS, "isStarted ture 1 to left");
                    }
                } else if (arg2 < 0.0f && arg0X < this.mStartScrollMinX) {
                    this.mMaxY = arg0Y;
                    this.mMinY = arg0Y;
                    this.mFirstScrollX = arg0X;
                    this.mFirstScrollY = arg0Y;
                    this.isFistMoveToRight = true;
                    this.isStarted = true;
                    if (this.DEBUG_MS) {
                        VLog.v(TAG_MS, "isStarted ture 2 to right");
                    }
                }
                return false;
            }
            if (this.mFirstScrollX != arg0X || this.mFirstScrollY != arg0Y) {
                resetFlag(-0.1f, -0.1f);
                if (arg2 > 0.0f && arg0X > this.mStartScrollMaxX) {
                    this.mMaxY = arg0Y;
                    this.mMinY = arg0Y;
                    this.mFirstScrollX = arg0X;
                    this.mFirstScrollY = arg0Y;
                    this.isFistMoveToRight = false;
                    this.isStarted = true;
                    if (this.DEBUG_MS) {
                        VLog.v(TAG_MS, "isStarted ture 3 to left");
                    }
                } else if (arg2 < 0.0f && arg0X < this.mStartScrollMinX) {
                    this.mMaxY = arg0Y;
                    this.mMinY = arg0Y;
                    this.mFirstScrollX = arg0X;
                    this.mFirstScrollY = arg0Y;
                    this.isFistMoveToRight = true;
                    this.isStarted = true;
                    if (this.DEBUG_MS) {
                        VLog.v(TAG_MS, "isStarted ture 4 to right");
                    }
                }
                return false;
            }
            if (this.mIsSmartSideDockOpen && this.mSmartSideDockRange.contains(this.mFirstScrollX, this.mFirstScrollY)) {
                if (this.DEBUG_MS) {
                    VLog.v(TAG_MS, "Gesture starts in smart side dock, return!");
                }
                return false;
            }
            if (arg1Y > this.mMaxY) {
                this.mMaxY = arg1Y;
            } else if (arg1Y < this.mMinY) {
                this.mMinY = arg1Y;
            }
            if (MathUtils.abs(arg1X - arg0X) >= this.mXMoveLength) {
                this.mXMoveLength = MathUtils.abs(arg1X - arg0X);
            }
            if (!this.isChangeOrigentation) {
                if (this.isFistMoveToRight) {
                    if (arg2 < 0.0f) {
                        return false;
                    }
                    this.isChangeOrigentation = true;
                    this.mChangeOrigentationX = arg1X;
                    this.mChangeOrigentationY = arg1Y;
                    if (this.DEBUG_MS) {
                        VLog.v(TAG_MS, "isChangeOrigentation1 x:" + this.mChangeOrigentationX + " Y:" + this.mChangeOrigentationY);
                    }
                    return false;
                }
                if (arg2 > 0.0f) {
                    return false;
                }
                this.isChangeOrigentation = true;
                this.mChangeOrigentationX = arg1X;
                this.mChangeOrigentationY = arg1Y;
                if (this.DEBUG_MS) {
                    VLog.v(TAG_MS, "isChangeOrigentation2 x:" + this.mChangeOrigentationX + " Y:" + this.mChangeOrigentationY);
                }
                return false;
            }
            if (this.DEBUG_MS) {
                VLog.v(TAG_MS, "enter isChangeOrigentation =" + this.isChangeOrigentation);
            }
            if (arg2 > 0.0f && !this.isFistMoveToRight) {
                this.mChangeOrientationTimes++;
            } else if (arg2 < 0.0f && this.isFistMoveToRight) {
                this.mChangeOrientationTimes++;
            }
            return false;
        }

        @Override // android.view.GestureDetector.OnGestureListener
        public void onShowPress(MotionEvent arg0) {
        }

        @Override // android.view.GestureDetector.OnGestureListener
        public boolean onSingleTapUp(MotionEvent arg0) {
            return false;
        }

        private class ScreenResolutionReceiver extends BroadcastReceiver {
            public ScreenResolutionReceiver() {
                IntentFilter filter = new IntentFilter();
                filter.addAction("com.vivo.pem.setres");
                VivoMSPointerEventListener.this.mContext.registerReceiver(this, filter, 2);
            }

            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                VLog.i(MSGestureListener.TAG_MS, "Receive " + intent);
                MSGestureListener.this.adjustParams();
            }
        }

        public MSGestureListener() {
            this.DEBUG_MS = SystemProperties.getInt("persist.vivo.ms.debug", 0) == 1;
            this.mDisplayMetrics = new DisplayMetrics();
            this.mStartScrollMinX = 54.0f;
            this.mStartScrollMaxX = 1026.0f;
            this.START_MIN_X = 0.2f;
            this.START_MAX_X = 0.8f;
            this.mStartScrollMinY = 0.0f;
            this.mStartScrollMaxY = 0.0f;
            this.START_MIN_Y = 0.07f;
            this.START_MAX_Y = 0.9f;
            this.mForthMoveEnouthLength = 250.0f;
            this.MOVE_LENGTH_FORTH = 0.185f;
            this.mYMoveMaxLength = 400.0f;
            this.Y_MOVE_MAX_LENGTH = 0.8f;
            this.mFlingMinVelocityToRight = 3000.0f;
            this.mFlingMinVelocityToLeft = 3000.0f;
            this.FLING_VELOCITY_RIGHT = 0.3f;
            this.FLING_VELOCITY_LEFT = 0.5f;
            this.INVALID_NUM = -0.1f;
            this.mFirstScrollX = -0.1f;
            this.mFirstScrollY = -0.1f;
            this.mLastScrollX = -0.1f;
            this.mLastScrollY = -0.1f;
            this.mChangeOrigentationX = -0.1f;
            this.mChangeOrigentationY = -0.1f;
            this.mMaxY = -0.1f;
            this.mMinY = -0.1f;
            this.isStarted = false;
            this.isFistMoveToRight = false;
            this.isForthLengthEnough = false;
            this.isBackLengthEnough = false;
            this.isChangeOrigentation = false;
            this.mChangeOrientationTimes = 0;
            this.VIBRATE_DURATION = 60;
            this.mBackLeftX = 0.0f;
            this.mBaceRightX = 0.0f;
            this.BACK_LEFT_X = 0.18f;
            this.BACK_RIGHT_X = 0.82f;
            this.mMaxFirstToLastYInterval = 0.0f;
            this.MAX_FIRST_TO_RIGHT_Y_INTERVAL = 0.22f;
            this.mXMoveLength = 0.0f;
            this.mXMoveMaxLength = 400.0f;
            this.mXMoveMinLength = 0.0f;
            this.X_MOVE_MAX_LENGTH = 0.8f;
            this.X_MOVE_MIN_LENGTH = 0.2f;
            this.ACTION_SCREEN_RESOLUTION_CHANGED = "com.vivo.pem.setres";
            this.mVibrator = (Vibrator) VivoMSPointerEventListener.this.mContext.getSystemService("vibrator");
            this.mDisplayMetrics = VivoMSPointerEventListener.this.mContext.getResources().getDisplayMetrics();
            this.mStartScrollMinX = this.mDisplayMetrics.widthPixels * 0.2f;
            this.mStartScrollMaxX = this.mDisplayMetrics.widthPixels * 0.8f;
            this.mStartScrollMinY = this.mDisplayMetrics.heightPixels * 0.07f;
            this.mStartScrollMaxY = this.mDisplayMetrics.heightPixels * 0.9f;
            this.mForthMoveEnouthLength = this.mDisplayMetrics.widthPixels * 0.185f;
            this.mYMoveMaxLength = this.mDisplayMetrics.heightPixels * 0.8f;
            this.mFlingMinVelocityToRight = this.mDisplayMetrics.widthPixels * 0.3f;
            this.mFlingMinVelocityToLeft = this.mDisplayMetrics.widthPixels * 0.5f;
            this.mBackLeftX = this.mDisplayMetrics.widthPixels * 0.18f;
            this.mBaceRightX = this.mDisplayMetrics.widthPixels * 0.82f;
            this.mMaxFirstToLastYInterval = this.mDisplayMetrics.heightPixels * 0.22f;
            this.mXMoveMaxLength = this.mDisplayMetrics.widthPixels * 0.8f;
            this.mXMoveMinLength = this.mDisplayMetrics.widthPixels * 0.2f;
            this.mDisplayListener = new DisplayManager.DisplayListener() { // from class: com.android.server.policy.motion.VivoMSPointerEventListener.MSGestureListener.1
                @Override // android.hardware.display.DisplayManager.DisplayListener
                public void onDisplayAdded(int displayId) {
                }

                @Override // android.hardware.display.DisplayManager.DisplayListener
                public void onDisplayChanged(int displayId) {
                    if (displayId == 0) {
                        MSGestureListener.this.adjustParams();
                    }
                }

                @Override // android.hardware.display.DisplayManager.DisplayListener
                public void onDisplayRemoved(int displayId) {
                }
            };
            this.STRING_SMART_SIDE_DOCK_OPEN = "upslide_open_quick_app_small_window";
            this.isSmartSideDockOpenUri = Settings.System.getUriFor("upslide_open_quick_app_small_window");
            this.mIsSmartSideDockOpen = false;
            this.STRING_SMART_SIDE_DOCK_RANGE = "side_dock_gesture_range";
            this.smartSideDockRangeUri = Settings.Secure.getUriFor("side_dock_gesture_range");
            this.mSmartSideDockRange = new RectF();
            this.mScreenResolutionReveiver = new ScreenResolutionReceiver();
            this.mDisplayManager = (DisplayManager) VivoMSPointerEventListener.this.mContext.getSystemService(DisplayManager.class);
            this.mDisplayManager.registerDisplayListener(this.mDisplayListener, VivoMSPointerEventListener.this.mHandler);
            this.mSmartSideDockSettingObserver = new SmartSideDockSettingObserver(VivoMSPointerEventListener.this.mHandler);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void adjustParams() {
            this.mDisplayMetrics = VivoMSPointerEventListener.this.mContext.getResources().getDisplayMetrics();
            this.mStartScrollMinX = this.mDisplayMetrics.widthPixels * 0.2f;
            this.mStartScrollMaxX = this.mDisplayMetrics.widthPixels * 0.8f;
            this.mStartScrollMinY = this.mDisplayMetrics.heightPixels * 0.07f;
            this.mStartScrollMaxY = this.mDisplayMetrics.heightPixels * 0.9f;
            this.mForthMoveEnouthLength = this.mDisplayMetrics.widthPixels * 0.185f;
            this.mYMoveMaxLength = this.mDisplayMetrics.heightPixels * 0.8f;
            this.mFlingMinVelocityToRight = this.mDisplayMetrics.widthPixels * 0.3f;
            this.mFlingMinVelocityToLeft = this.mDisplayMetrics.widthPixels * 0.5f;
            this.mBackLeftX = this.mDisplayMetrics.widthPixels * 0.18f;
            this.mBaceRightX = this.mDisplayMetrics.widthPixels * 0.82f;
            this.mMaxFirstToLastYInterval = this.mDisplayMetrics.heightPixels * 0.22f;
            this.mXMoveMaxLength = this.mDisplayMetrics.widthPixels * 0.8f;
            this.mXMoveMinLength = this.mDisplayMetrics.widthPixels * 0.2f;
            if (this.DEBUG_MS) {
                VLog.i(TAG_MS, "adjustParams mStartScrollMinX=" + this.mStartScrollMinX + " mStartScrollMaxX=" + this.mStartScrollMaxX + " mStartScrollMinY=" + this.mStartScrollMinY + " mStartScrollMaxY=" + this.mStartScrollMaxY + " mForthMoveEnouthLength=" + this.mForthMoveEnouthLength + " mYMoveMaxLength=" + this.mYMoveMaxLength + " mFlingMinVelocityToRight=" + this.mFlingMinVelocityToRight + " mFlingMinVelocityToLeft=" + this.mFlingMinVelocityToLeft + " mBackLeftX=" + this.mBackLeftX + " mBaceRightX=" + this.mBaceRightX + " mMaxFirstToLastYInterval=" + this.mMaxFirstToLastYInterval + " mXMoveMaxLength=" + this.mXMoveMaxLength + " mXMoveMinLength=" + this.mXMoveMinLength);
            }
        }

        private final class SmartSideDockSettingObserver extends ContentObserver {
            public SmartSideDockSettingObserver(Handler handler) {
                super(handler);
                ContentResolver resolver = VivoMSPointerEventListener.this.mContext.getContentResolver();
                resolver.registerContentObserver(MSGestureListener.this.isSmartSideDockOpenUri, false, this, -1);
                String openValue = Settings.System.getStringForUser(resolver, "upslide_open_quick_app_small_window", -2);
                MSGestureListener.this.mIsSmartSideDockOpen = "open".equals(openValue);
                if (MSGestureListener.this.DEBUG_MS) {
                    VLog.d(MSGestureListener.TAG_MS, "mIsSmartSideDockOpen:" + MSGestureListener.this.mIsSmartSideDockOpen);
                }
                resolver.registerContentObserver(MSGestureListener.this.smartSideDockRangeUri, false, this, -1);
                MSGestureListener.this.mSmartSideDockRange = MSGestureListener.this.parseSmartSideDockRange();
            }

            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange, Uri uri, int userId) {
                if (MSGestureListener.this.isSmartSideDockOpenUri.equals(uri)) {
                    String openValue = Settings.System.getStringForUser(VivoMSPointerEventListener.this.mContext.getContentResolver(), "upslide_open_quick_app_small_window", -2);
                    MSGestureListener.this.mIsSmartSideDockOpen = "open".equals(openValue);
                    if (MSGestureListener.this.DEBUG_MS) {
                        VLog.d(MSGestureListener.TAG_MS, "mIsSmartSideDockOpen:" + MSGestureListener.this.mIsSmartSideDockOpen);
                        return;
                    }
                    return;
                }
                if (MSGestureListener.this.smartSideDockRangeUri.equals(uri)) {
                    MSGestureListener.this.mSmartSideDockRange = MSGestureListener.this.parseSmartSideDockRange();
                }
            }
        }

        public RectF parseSmartSideDockRange() {
            RectF range = new RectF();
            String rangeValue = Settings.Secure.getStringForUser(VivoMSPointerEventListener.this.mContext.getContentResolver(), "side_dock_gesture_range", -2);
            if (!TextUtils.isEmpty(rangeValue)) {
                String[] values = rangeValue.split(";");
                if (values.length == 4) {
                    try {
                        range.set(Float.parseFloat(values[0]), Float.parseFloat(values[1]), Float.parseFloat(values[2]), Float.parseFloat(values[3]));
                    } catch (NumberFormatException e) {
                    }
                }
            }
            if (this.DEBUG_MS) {
                VLog.d(TAG_MS, "mSmartSideDockRange:" + range);
            }
            return range;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void printf(String msg) {
        VivoWMPHook.printf(msg);
    }
}
