package com.android.server.policy.key;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.database.ContentObserver;
import android.database.SQLException;
import android.media.AudioManager;
import android.media.AudioSystem;
import android.net.Uri;
import android.os.Handler;
import android.os.UserHandle;
import android.provider.Settings;
import android.telephony.TelephonyManager;
import android.view.KeyEvent;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.policy.AVivoInterceptKeyCallback;
import com.android.server.policy.IVivoAdjustmentPolicy;
import com.android.server.policy.VivoWMPHook;
import com.vivo.common.utils.VLog;

/* loaded from: classes.dex */
public final class VivoVolumeUpKeyHandler extends AVivoInterceptKeyCallback {
    private static byte[] mLock = new byte[0];
    private Context mContext;
    private final ContentResolver mResolver;
    private IVivoAdjustmentPolicy mVivoPolicy;
    private boolean mVolumeUpKeyLongPressConsumed;
    private boolean mVolumeUpKeyTriggered;
    private Handler mHandler = new Handler();
    private boolean mSettingsSwitch = false;

    public VivoVolumeUpKeyHandler(Context context, IVivoAdjustmentPolicy vivoPolicy) {
        this.mContext = context;
        this.mVivoPolicy = vivoPolicy;
        this.mResolver = context.getContentResolver();
        registerSettingsObserver();
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public boolean onCheckForward(int keyCode, KeyEvent event) {
        if (this.mSettingsSwitch && !isMusicActive() && !this.mVivoPolicy.isProximitySwitchOn() && !isCallActive()) {
            if (event.getAction() == 1 && this.mIsScreenOn && this.mVolumeUpKeyLongPressConsumed) {
                printf("walkietalkie has triggered when screen is off, so this up event we need notify app");
                return false;
            }
            if (!this.mIsScreenOn) {
                printf("VivoVolumeUpKeyHandler will return because screen is off");
                return false;
            }
        }
        return true;
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback
    public boolean onCheckNeedWakeLockWhenScreenOff(int keyCode, KeyEvent event) {
        return true;
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public int onKeyDown(int keyCode, KeyEvent event) {
        int result = -100;
        synchronized (mLock) {
            switch (this.mState) {
                case 0:
                    if (keyCode == 24 && !this.mVolumeUpKeyTriggered) {
                        this.mVolumeUpKeyTriggered = true;
                        this.mVolumeUpKeyLongPressConsumed = false;
                        break;
                    }
                    break;
                case 1:
                    if (keyCode == 24) {
                        if (this.mVolumeUpKeyTriggered && !this.mVolumeUpKeyLongPressConsumed) {
                            result = 50;
                        }
                        if (this.mVolumeUpKeyLongPressConsumed) {
                            result = -1;
                            break;
                        }
                    }
                    break;
            }
        }
        return result;
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public int onKeyUp(int keyCode, KeyEvent event) {
        int result = -100;
        synchronized (mLock) {
            switch (this.mState) {
                case 0:
                    if (keyCode == 24) {
                        this.mVolumeUpKeyTriggered = false;
                        if (this.mVolumeUpKeyLongPressConsumed) {
                            result = 1073741824;
                            this.mVolumeUpKeyLongPressConsumed = false;
                            sendBroadcastToWalkietalkie(true);
                            break;
                        }
                    }
                    break;
                case 1:
                    if (keyCode == 24 && this.mVolumeUpKeyLongPressConsumed) {
                        sendBroadcastToWalkietalkie(true);
                        this.mVolumeUpKeyLongPressConsumed = false;
                        result = -1;
                        break;
                    }
                    break;
            }
        }
        return result;
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public void onKeyLongPress(int keyCode, KeyEvent event) {
        printf(" onKeyVolumeLongPress mVolumeUpKeyTriggered = " + this.mVolumeUpKeyTriggered);
        synchronized (mLock) {
            switch (keyCode) {
                case 24:
                    if (this.mVolumeUpKeyTriggered) {
                        sendBroadcastToWalkietalkie(false);
                        this.mVolumeUpKeyLongPressConsumed = true;
                    }
            }
        }
    }

    private boolean isMusicActive() {
        AudioManager am = (AudioManager) this.mContext.getSystemService("audio");
        if (am != null) {
            return am.isMusicActive() || am.isMusicActiveRemotely() || am.getMode() == 3 || AudioSystem.isStreamActive(4, 50);
        }
        VLog.w(VivoWMPHook.TAG, "isMusicActive: couldn't get AudioManager reference");
        return false;
    }

    private boolean isCallActive() {
        TelephonyManager tm = (TelephonyManager) this.mContext.getSystemService("phone");
        if (tm != null) {
            return tm.getCallState() != 0;
        }
        VLog.w(VivoWMPHook.TAG, "isCallActive: couldn't get TelephonyManager reference");
        return false;
    }

    private void printf(String msg) {
        VivoWMPHook.printf(msg);
    }

    private void sendBroadcastToWalkietalkie(boolean up) {
        Intent oneKeyIntent = new Intent();
        oneKeyIntent.setAction("vivo.app.action.VOLUME_UP_LONG_PRESS");
        oneKeyIntent.setPackage("com.vivo.walkietalkie");
        oneKeyIntent.putExtra(VivoMultiLandsConstants.ACTION, up ? "1" : "0");
        this.mContext.sendBroadcastAsUser(oneKeyIntent, UserHandle.ALL);
    }

    private void registerSettingsObserver() {
        try {
            boolean z = true;
            if (Settings.Global.getInt(this.mResolver, "button_screen_intercom", 1) != 1) {
                z = false;
            }
            this.mSettingsSwitch = z;
            VLog.d(VivoWMPHook.TAG, "registerSettingsObserver mSettingsSwitch = " + this.mSettingsSwitch);
            this.mResolver.registerContentObserver(Settings.Global.getUriFor("button_screen_intercom"), false, new IntercomSettingsObserver(this.mHandler));
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private final class IntercomSettingsObserver extends ContentObserver {
        public IntercomSettingsObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            try {
                VivoVolumeUpKeyHandler.this.mSettingsSwitch = Settings.Global.getInt(VivoVolumeUpKeyHandler.this.mResolver, "button_screen_intercom", 0) == 1;
                VLog.d(VivoWMPHook.TAG, "onChange mSettingsSwitch = " + VivoVolumeUpKeyHandler.this.mSettingsSwitch);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
}
