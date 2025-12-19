package com.android.server.policy.key;

import android.content.Context;
import android.provider.Settings;
import android.telecom.TelecomManager;
import android.view.KeyEvent;
import com.android.server.policy.AVivoInterceptKeyCallback;
import com.android.server.policy.IVivoAdjustmentPolicy;
import com.android.server.policy.VivoPolicyConstant;
import com.android.server.policy.VivoWMPHook;

/* loaded from: classes.dex */
public final class VivoCustomKeyHandler extends AVivoInterceptKeyCallback {
    private Context mContext;
    private IVivoAdjustmentPolicy mVivoPolicy;

    public VivoCustomKeyHandler(Context context, IVivoAdjustmentPolicy vivoPolicy) {
        this.mContext = context;
        this.mVivoPolicy = vivoPolicy;
    }

    /* JADX WARN: Failed to find 'out' block for switch in B:3:0x0003. Please report as an issue. */
    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public boolean onCheckForward(int keyCode, KeyEvent event) {
        switch (this.mState) {
        }
        return false;
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public int onKeyDown(int keyCode, KeyEvent event) {
        switch (this.mState) {
            case 0:
                if (VivoPolicyConstant.KEYCODE_TS_LARGE_SUPPRESSION == keyCode) {
                    silenceRinger();
                    notifyProxCoverState(0);
                }
            case 1:
            default:
                return -100;
        }
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public int onKeyUp(int keyCode, KeyEvent event) {
        switch (this.mState) {
            case 0:
                if (VivoPolicyConstant.KEYCODE_TS_LARGE_SUPPRESSION == keyCode) {
                    notifyProxCoverState(5);
                }
            case 1:
            default:
                return -100;
        }
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public void onKeyLongPress(int keyCode, KeyEvent event) {
    }

    private void notifyProxCoverState(int state) {
        try {
            Settings.Global.putInt(this.mContext.getContentResolver(), "prox_cover_notice", state);
        } catch (Exception e) {
        }
    }

    private void silenceRinger() {
        boolean silenceRingerEnabled = Settings.System.getIntForUser(this.mContext.getContentResolver(), "bbk_cover_screen_mute_setting", 0, -2) == 1;
        if (silenceRingerEnabled) {
            printf("silenceRinger");
            TelecomManager telecomManager = (TelecomManager) this.mContext.getSystemService("telecom");
            if (telecomManager != null && telecomManager.isRinging()) {
                telecomManager.silenceRinger();
            }
        }
    }

    private void printf(String msg) {
        VivoWMPHook.printf(msg);
    }
}
