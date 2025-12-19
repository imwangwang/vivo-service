package com.android.server.policy.key;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.UserHandle;
import android.view.KeyEvent;
import com.android.server.policy.AVivoInterceptKeyCallback;
import com.vivo.common.utils.VLog;

/* loaded from: classes.dex */
public class VivoFoldSmartKeyHandler extends AVivoInterceptKeyCallback {
    private static final String INTENT_DOUBLE_PRESS_ACTION = "vivo.intent.action.FOLD_SMART_KEY_DOUBLE_PRESS";
    private static final String INTENT_LONG_PRESS_ACTION = "vivo.intent.action.FOLD_SMART_KEY_LONG_PRESS";
    private static final String INTENT_SINGLE_PRESS_ACTION = "vivo.intent.action.FOLD_SMART_KEY_SINGLE_PRESS";
    private static final long SMARTKEY_DOUBLE_PRESS_DELAY = 300;
    private static final long SMARTKEY_LONG_PRESS_DELAY = 800;
    private static final String TAG = "VivoFoldSmartKeyHandler";
    private Context mContext;
    private int smartKeyPressCounter;
    private boolean mHandledByLongPressSmartKey = false;
    private boolean mHandledByVivoPolicy = false;
    private Handler mHandler = new Handler();
    private Runnable mSmartKeyLongPressRunnable = new Runnable() { // from class: com.android.server.policy.key.VivoFoldSmartKeyHandler.1
        @Override // java.lang.Runnable
        public void run() {
            VLog.d(VivoFoldSmartKeyHandler.TAG, "smart key LLLLLong press. will do something");
            Intent intent = new Intent(VivoFoldSmartKeyHandler.INTENT_LONG_PRESS_ACTION);
            intent.setPackage("com.iqoo.engineermode");
            VivoFoldSmartKeyHandler.this.mContext.sendBroadcastAsUser(intent, UserHandle.ALL);
            VivoFoldSmartKeyHandler.this.mHandledByVivoPolicy = true;
            VivoFoldSmartKeyHandler.this.mHandledByLongPressSmartKey = true;
            VivoFoldSmartKeyHandler.this.smartKeyPressCounter = 0;
            VivoFoldSmartKeyHandler.this.mHandler.removeCallbacks(VivoFoldSmartKeyHandler.this.mSmartKeyDoublePressRunnable);
        }
    };
    private Runnable mSmartKeyDoublePressRunnable = new Runnable() { // from class: com.android.server.policy.key.VivoFoldSmartKeyHandler.2
        @Override // java.lang.Runnable
        public void run() {
            if (VivoFoldSmartKeyHandler.this.smartKeyPressCounter == 2) {
                VLog.d(VivoFoldSmartKeyHandler.TAG, "smart key double press. will do something");
                Intent intent = new Intent(VivoFoldSmartKeyHandler.INTENT_DOUBLE_PRESS_ACTION);
                intent.setPackage("com.iqoo.engineermode");
                VivoFoldSmartKeyHandler.this.mContext.sendBroadcastAsUser(intent, UserHandle.ALL);
                VivoFoldSmartKeyHandler.this.mHandledByVivoPolicy = true;
                VivoFoldSmartKeyHandler.this.mHandler.removeCallbacks(VivoFoldSmartKeyHandler.this.mSendBroadcastEngineermode);
                VivoFoldSmartKeyHandler.this.mHandler.removeCallbacks(VivoFoldSmartKeyHandler.this.mSmartKeyLongPressRunnable);
            }
            VivoFoldSmartKeyHandler.this.smartKeyPressCounter = 0;
        }
    };
    private Runnable mSendBroadcastEngineermode = new Runnable() { // from class: com.android.server.policy.key.VivoFoldSmartKeyHandler.3
        @Override // java.lang.Runnable
        public void run() {
            if (!VivoFoldSmartKeyHandler.this.mHandledByVivoPolicy) {
                Intent intent = new Intent(VivoFoldSmartKeyHandler.INTENT_SINGLE_PRESS_ACTION);
                intent.setPackage("com.iqoo.engineermode");
                VivoFoldSmartKeyHandler.this.mContext.sendBroadcastAsUser(intent, UserHandle.ALL);
            }
        }
    };

    public VivoFoldSmartKeyHandler(Context context) {
        this.mContext = context;
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback
    public boolean onCheckNeedWakeLockWhenScreenOff(int keyCode, KeyEvent event) {
        if (keyCode == 541) {
            return true;
        }
        return super.onCheckNeedWakeLockWhenScreenOff(keyCode, event);
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public int onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode != 541) {
            return -100;
        }
        switch (this.mState) {
            case 0:
                this.mHandledByLongPressSmartKey = false;
                this.mHandledByVivoPolicy = false;
                this.mHandler.removeCallbacks(this.mSmartKeyLongPressRunnable);
                this.mHandler.postDelayed(this.mSmartKeyLongPressRunnable, SMARTKEY_LONG_PRESS_DELAY);
                this.smartKeyPressCounter++;
                if (this.smartKeyPressCounter == 2) {
                    this.mHandler.removeCallbacks(this.mSmartKeyDoublePressRunnable);
                    this.mHandler.post(this.mSmartKeyDoublePressRunnable);
                    this.mHandler.removeCallbacks(this.mSmartKeyLongPressRunnable);
                }
            case 1:
            default:
                return 0;
        }
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public int onKeyUp(int keyCode, KeyEvent event) {
        if (keyCode != 541) {
            return -100;
        }
        switch (this.mState) {
            case 0:
                this.mHandler.removeCallbacks(this.mSmartKeyLongPressRunnable);
                if (!this.mHandledByLongPressSmartKey) {
                    this.mHandler.removeCallbacks(this.mSmartKeyDoublePressRunnable);
                    this.mHandler.postDelayed(this.mSmartKeyDoublePressRunnable, 300L);
                }
                if (!this.mHandledByVivoPolicy) {
                    this.mHandler.postDelayed(this.mSendBroadcastEngineermode, 300L);
                    break;
                }
                break;
        }
        return -100;
    }
}
