package com.android.server.policy.key;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.PowerManager;
import android.os.UserHandle;
import android.view.KeyEvent;
import com.android.server.policy.AVivoInterceptKeyCallback;
import com.android.server.policy.IVivoAdjustmentPolicy;
import com.vivo.common.utils.VLog;

/* loaded from: classes.dex */
public class VivoCameraHandleHandler extends AVivoInterceptKeyCallback {
    private static final String CAMERA_PARAMETER_KEY = "camera_handle_half_press_open";
    private static final String CAMERA_PARAMETER_VALUE = "1";
    private static int CHECK_DOUBLE_CLICK_KEY = 540;
    private static long DOUBLE_CLICK_TIMEOUT = 300;
    private static final String INTENT_CAMERA_ACTIVITY_ACTION_SECURE = "android.media.action.VIVO_STILL_IMAGE_CAMERA_SECURE";
    private static final String INTENT_CAMERA_BROADCAST_ACTION = "com.vivo.agent.action.OPERATE_CAMERA";
    private static final String TAG = "VivoCameraHandleHandler";
    private Context mContext;
    private PowerManager mPowerManager;
    private IVivoAdjustmentPolicy mVivoPolicy;
    private Handler mHandler = new Handler();
    private boolean mCheckDoubleClick = false;
    private Runnable mCheckDoubleClickTimeOut = new Runnable() { // from class: com.android.server.policy.key.VivoCameraHandleHandler.1
        @Override // java.lang.Runnable
        public void run() {
            VivoCameraHandleHandler.this.mCheckDoubleClick = false;
        }
    };

    public VivoCameraHandleHandler(Context context, IVivoAdjustmentPolicy vivoPolicy) {
        this.mContext = context;
        this.mPowerManager = (PowerManager) this.mContext.getSystemService("power");
        this.mVivoPolicy = vivoPolicy;
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public int onKeyDown(int keyCode, KeyEvent event) {
        switch (this.mState) {
            case 0:
                if (keyCode == CHECK_DOUBLE_CLICK_KEY) {
                    if (this.mCheckDoubleClick) {
                        this.mCheckDoubleClick = false;
                        this.mHandler.removeCallbacks(this.mCheckDoubleClickTimeOut);
                        performCameraPowerDoubleClick();
                        break;
                    } else if (!this.mIsScreenOn && !this.mCheckDoubleClick) {
                        this.mCheckDoubleClick = true;
                        this.mHandler.postDelayed(this.mCheckDoubleClickTimeOut, DOUBLE_CLICK_TIMEOUT);
                        VLog.d(TAG, "screen off try to check double click");
                        break;
                    }
                }
                break;
        }
        return -100;
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public int onKeyUp(int keyCode, KeyEvent event) {
        switch (this.mState) {
            case 1:
                if (keyCode == CHECK_DOUBLE_CLICK_KEY) {
                    boolean inCamera = this.mKeyInterceptionInfo != null && "com.android.camera".equals(this.mKeyInterceptionInfo.mOwningPackage);
                    if (!inCamera && !this.mCheckDoubleClick) {
                        this.mCheckDoubleClick = true;
                        this.mHandler.postDelayed(this.mCheckDoubleClickTimeOut, DOUBLE_CLICK_TIMEOUT);
                        VLog.d(TAG, "not in camera try to check double click");
                        break;
                    }
                }
                break;
        }
        return -100;
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public void onKeyDoubleClick(int keyCode, KeyEvent event) {
        super.onKeyDoubleClick(keyCode, event);
    }

    private void performCameraPowerDoubleClick() {
        Intent intent;
        boolean isKeyguardShowing = this.mVivoPolicy.isKeyguardShowing();
        VLog.d(TAG, "performCameraHandleDoubleClick isKeyguardShowing:" + isKeyguardShowing);
        try {
            if (isKeyguardShowing) {
                intent = new Intent("android.media.action.VIVO_STILL_IMAGE_CAMERA_SECURE");
                intent.addFlags(8388608);
            } else {
                intent = new Intent();
                intent.setComponent(new ComponentName("com.android.camera", "com.android.camera.CameraActivity"));
                intent.addCategory("android.intent.category.DEFAULT");
            }
            intent.putExtra(CAMERA_PARAMETER_KEY, "1");
            intent.addFlags(268484608);
            this.mContext.startActivityAsUser(intent, UserHandle.CURRENT);
        } catch (Exception e) {
            VLog.e(TAG, "send broadcast cause error:" + e);
        }
    }
}
