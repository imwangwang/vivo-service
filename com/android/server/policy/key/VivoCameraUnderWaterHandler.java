package com.android.server.policy.key;

import android.app.KeyguardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.PowerManager;
import android.os.SystemClock;
import android.os.UserHandle;
import android.view.KeyEvent;
import com.android.server.policy.AVivoInterceptKeyCallback;
import com.vivo.common.utils.VLog;

/* loaded from: classes.dex */
public class VivoCameraUnderWaterHandler extends AVivoInterceptKeyCallback {
    private static final int DOUBLE_CLICK_DELAY = 300;
    private static final String INTENT_CAMERA_ACTIVITY_ACTION_SECURE = "android.media.action.VIVO_STILL_IMAGE_CAMERA_SECURE";
    private static final String INTENT_CAMERA_BROADCAST_ACTION = "com.vivo.agent.action.OPERATE_CAMERA";
    private static final String INTENT_KEY_NFD_CAMERA_MODULE = "NFD_cameraModule";
    private static final String TAG = "VivoCameraUnderWaterHandler";
    private static final String cameraMode = "underWaterModule";
    private Context mContext;
    private KeyguardManager mKeyguardManager;
    private PowerManager mPowerManager;
    private Handler mHandler = new Handler();
    private boolean mCheckDoubleClick = false;
    private boolean mKeyConsumeByDouble = false;
    private boolean mScreenState = false;
    private Runnable mRunnable = new Runnable() { // from class: com.android.server.policy.key.VivoCameraUnderWaterHandler.1
        @Override // java.lang.Runnable
        public void run() {
            VivoCameraUnderWaterHandler.this.mCheckDoubleClick = false;
            VivoCameraUnderWaterHandler.this.performCameraPowerClick();
        }
    };

    public VivoCameraUnderWaterHandler(Context context) {
        this.mContext = context;
        this.mPowerManager = (PowerManager) this.mContext.getSystemService("power");
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback
    public boolean onCheckNeedWakeLockWhenScreenOff(int keyCode, KeyEvent event) {
        if (keyCode == 532) {
            return true;
        }
        return super.onCheckNeedWakeLockWhenScreenOff(keyCode, event);
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public boolean onCheckForward(int keyCode, KeyEvent event) {
        if (keyCode == 532) {
            return false;
        }
        return super.onCheckForward(keyCode, event);
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public int onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode != 532) {
            return -100;
        }
        switch (this.mState) {
            case 0:
                this.mScreenState = this.mIsScreenOn;
                if (this.mCheckDoubleClick) {
                    this.mCheckDoubleClick = false;
                    this.mHandler.removeCallbacks(this.mRunnable);
                    this.mKeyConsumeByDouble = true;
                    performCameraPowerDoubleClick();
                    break;
                }
                break;
        }
        return -100;
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public int onKeyUp(int keyCode, KeyEvent event) {
        if (keyCode != 532) {
            return -100;
        }
        switch (this.mState) {
            case 0:
                if (!this.mKeyConsumeByDouble) {
                    this.mHandler.postDelayed(this.mRunnable, 300L);
                    this.mCheckDoubleClick = true;
                }
                this.mKeyConsumeByDouble = false;
                return 0;
            default:
                return -100;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void performCameraPowerClick() {
        VLog.d(TAG, "performCameraPowerClick mScreenState:" + this.mScreenState);
        if (this.mScreenState) {
            this.mPowerManager.goToSleep(SystemClock.uptimeMillis());
        } else {
            this.mPowerManager.wakeUp(SystemClock.uptimeMillis());
        }
    }

    private void performCameraPowerDoubleClick() {
        Intent intent;
        if (this.mKeyguardManager == null) {
            this.mKeyguardManager = (KeyguardManager) this.mContext.getSystemService("keyguard");
        }
        boolean isKeyguardSecure = this.mKeyguardManager.isKeyguardSecure();
        VLog.d(TAG, "performCameraPowerDoubleClick mScreenState:" + this.mScreenState + " isKeyguardSecure:" + isKeyguardSecure);
        try {
            if (isKeyguardSecure) {
                intent = new Intent("android.media.action.VIVO_STILL_IMAGE_CAMERA_SECURE");
                intent.addFlags(8388608);
            } else {
                intent = new Intent();
                intent.setComponent(new ComponentName("com.android.camera", "com.android.camera.CameraActivity"));
                intent.addCategory("android.intent.category.DEFAULT");
            }
            intent.putExtra("new_function_demonstrate", true);
            intent.putExtra(INTENT_KEY_NFD_CAMERA_MODULE, cameraMode);
            intent.addFlags(268484608);
            this.mContext.startActivityAsUser(intent, UserHandle.CURRENT);
            if (!this.mScreenState) {
                this.mPowerManager.wakeUp(SystemClock.uptimeMillis());
            }
        } catch (Exception e) {
            VLog.e(TAG, "send broadcast cause error:" + e);
        }
    }
}
