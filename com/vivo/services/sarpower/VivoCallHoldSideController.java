package com.vivo.services.sarpower;

import android.content.ContentResolver;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import com.vivo.framework.scenerecognize.SceneEvent;
import com.vivo.framework.scenerecognize.SceneEventListener;
import com.vivo.framework.scenerecognize.SceneParams;
import com.vivo.framework.scenerecognize.SceneRecognizeManager;
import com.vivo.sensor.common.SElog;
import com.vivo.sensor.sarpower.VivoSarPowerStateController;

/* loaded from: classes.dex */
public class VivoCallHoldSideController {
    protected static final int CALL_HOLD_SIDE = 18;
    protected static final int EARPIECE = 1;
    protected static final int MSG_REGISTER_CALL_HOLD_SIDE = 1;
    protected static final int MSG_SAR_POWER_CHANGE = 0;
    protected static final int SENSOR_HUB = 2;
    private static final String TAG = "VivoCallHoldSideController";
    protected static final int WHITE_CARD = 0;
    private static Context mContext;
    private CallHoldSideHandler mCallHoldSideHandler;
    private ContentResolver mResolver;
    private SceneParams mSceneParams;
    private SceneRecognizeManager mSceneRecognizeManager;
    private VivoSarPowerStateController mVivoSarPowerStateController;
    private int whiteCard = -1;
    private int earpiece = -1;
    private int mCallHoldSideEnabled = 0;
    private int mPendingState = 0;
    private SceneEventListener mSceneListener = new SceneEventListener() { // from class: com.vivo.services.sarpower.VivoCallHoldSideController.1
        public void onSceneStatusChanged(int sceneType, SceneEvent event) {
            int value = (int) event.values[0];
            SElog.d(VivoCallHoldSideController.TAG, "nonwakeup current data " + value);
            VivoCallHoldSideController.this.mVivoSarPowerStateController.notifyStateChange(value, 18);
            VivoCallHoldSideController.this.mVivoSarPowerStateController.handleSarMessage(0, 0);
        }

        public void onAccuracyChanged(int type, int accuracy) {
        }
    };

    public VivoCallHoldSideController(Context context, VivoSarPowerStateController vivoSarPowerStateController, Looper looper) {
        this.mVivoSarPowerStateController = null;
        this.mCallHoldSideHandler = null;
        this.mVivoSarPowerStateController = vivoSarPowerStateController;
        if (this.mVivoSarPowerStateController.useCallHoldSide()) {
            mContext = context;
            this.mResolver = mContext.getContentResolver();
            this.mCallHoldSideHandler = new CallHoldSideHandler(looper);
        }
    }

    public void init() {
        if (this.mVivoSarPowerStateController.useCallHoldSide()) {
            SElog.d(TAG, "initLeftRightHead");
            this.mSceneRecognizeManager = (SceneRecognizeManager) mContext.getSystemService("vivo_scene_recognize");
            this.mSceneParams = new SceneParams(17, 2, 0);
        }
    }

    public void updateInfo(int state, int index) {
        SElog.d(TAG, "updateInfo state " + state + " index " + index + ", pending " + this.mPendingState);
        if (this.mVivoSarPowerStateController.useCallHoldSide()) {
            int open = 0;
            int delay = 3000;
            if (index == 0) {
                if (this.whiteCard == state) {
                    return;
                } else {
                    this.whiteCard = state;
                }
            } else if (index == 1) {
                if (this.earpiece == state) {
                    return;
                } else {
                    this.earpiece = state;
                }
            } else if (index == 2) {
                this.mVivoSarPowerStateController.notifyStateChange(0, 18);
                this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                return;
            }
            if (this.earpiece == 1 && this.whiteCard == 0) {
                open = 1;
                delay = 0;
            }
            if (open == this.mPendingState) {
                return;
            }
            this.mPendingState = open;
            this.mCallHoldSideHandler.removeMessages(1);
            Message message = this.mCallHoldSideHandler.obtainMessage(1);
            message.obj = Integer.valueOf(open);
            this.mCallHoldSideHandler.sendMessageDelayed(message, delay);
        }
    }

    private class CallHoldSideHandler extends Handler {
        public CallHoldSideHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    int open = ((Integer) msg.obj).intValue();
                    VivoCallHoldSideController.this.registerCallHoldSide(open);
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerCallHoldSide(int enable) {
        SElog.d(TAG, "registerCallHoldSide enable " + enable + ", enabled " + this.mCallHoldSideEnabled);
        if (enable == this.mCallHoldSideEnabled) {
            return;
        }
        if (this.mSceneRecognizeManager != null && this.mSceneParams != null) {
            if (enable == 1) {
                this.mSceneRecognizeManager.registerSceneListener(this.mSceneListener, this.mSceneParams, false);
                this.mCallHoldSideEnabled = 1;
                return;
            } else {
                this.mSceneRecognizeManager.unregisterSceneListener(this.mSceneListener);
                this.mCallHoldSideEnabled = 0;
                this.mVivoSarPowerStateController.notifyStateChange(0, 18);
                this.mVivoSarPowerStateController.handleSarMessage(0, 0);
                return;
            }
        }
        if (this.mSceneRecognizeManager == null) {
            SElog.d(TAG, "mSceneRecognizeManager null");
        } else if (this.mSceneParams == null) {
            SElog.d(TAG, "mSceneParams null");
        }
    }
}
