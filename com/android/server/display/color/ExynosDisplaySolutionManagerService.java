package com.android.server.display.color;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.provider.Settings;
import java.io.IOException;
import vivo.common.IExynosDisplaySolutionManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class ExynosDisplaySolutionManagerService extends IExynosDisplaySolutionManager.Stub {
    private static final String ATC_MODE_ENABLED = "atc_mode_enabled";
    private static final String TAG = "ExynosDisplaySolutionManagerService";
    public static final String serviceName = "exynos_display";
    private String mColorModeName;
    private final Context mContext;
    private ExynosDisplaySolution mExynosDisplay;
    private ExynosDisplayATC mExynosDisplayATC;
    private ExynosDisplayColor mExynosDisplayColor;
    private ExynosDisplayFactory mExynosDisplayFactory;
    private ExynosDisplayFactoryHDR mExynosDisplayFactoryHDR;
    private ExynosDisplayPanel mExynosDisplayPanel;
    private ExynosDisplayTune mExynosDisplayTune;
    private HandlerThread mHandlerThread;
    private SettingsObserver mSettingsObserver;
    private final boolean DEBUG = "eng".equals(Build.TYPE);
    private final Object mLock = new Object();
    private ExynosDisplayFactoryModeSet mExynosDisplayFactoryModeSet = null;
    private boolean mBootCompleted = false;
    private boolean mAtcEnableSetting = false;

    public ExynosDisplaySolutionManagerService(Context context) throws IOException {
        this.mExynosDisplay = null;
        this.mExynosDisplayTune = null;
        this.mExynosDisplayPanel = null;
        this.mExynosDisplayColor = null;
        this.mExynosDisplayATC = null;
        this.mExynosDisplayFactory = null;
        this.mExynosDisplayFactoryHDR = null;
        this.mContext = context;
        this.mExynosDisplay = new ExynosDisplaySolution(context);
        this.mExynosDisplayTune = new ExynosDisplayTune();
        this.mExynosDisplayPanel = new ExynosDisplayPanel();
        this.mExynosDisplayColor = new ExynosDisplayColor();
        this.mExynosDisplayFactory = new ExynosDisplayFactory(context, "factory-cgc");
        this.mExynosDisplayATC = ExynosDisplayATC.getInstance(context);
        this.mExynosDisplayFactoryHDR = new ExynosDisplayFactoryHDR(context);
        registerSettingsObserver();
        settingChanged();
    }

    private void registerSettingsObserver() {
        this.mSettingsObserver = new SettingsObserver(this.mContext.getMainThreadHandler());
        ContentResolver resolver = this.mContext.getContentResolver();
        if (resolver != null) {
            resolver.registerContentObserver(Settings.System.getUriFor(ATC_MODE_ENABLED), false, this.mSettingsObserver, -1);
        }
    }

    private void unregisterSettingsObserver() {
        ContentResolver resolver = this.mContext.getContentResolver();
        if (resolver != null && this.mSettingsObserver != null) {
            resolver.unregisterContentObserver(this.mSettingsObserver);
        }
    }

    public void setDisplayFeature(String arg0, int arg1, int arg2, String arg3) {
        synchronized (this.mLock) {
            VSlog.d(TAG, "setDisplayFeature(): " + arg0 + "  " + arg1 + "  " + arg2 + "  " + arg3);
            if ("setDisplayColorFeature".equals(arg0)) {
                int timer_count = this.mExynosDisplayFactory.getCountDownTimerCount();
                if (this.mBootCompleted && timer_count <= 0) {
                    this.mExynosDisplayColor.setDisplayColorFeature(arg1, arg2, arg3);
                    return;
                }
                VSlog.e(TAG, "setDisplayColorFeature is not ready: mBootCompleted=" + this.mBootCompleted + ", timer_count=" + timer_count);
                return;
            }
            boolean onoff = false;
            if ("dqe_tune".equals(arg0)) {
                if (arg1 == 0) {
                    if (arg2 != 0) {
                        onoff = true;
                    }
                    this.mExynosDisplayTune.enableTuneDQE(onoff);
                }
                return;
            }
            if ("factory_cgc_calib".equals(arg0)) {
                if (arg1 == 0) {
                    if (arg2 != 0) {
                        onoff = true;
                    }
                    boolean onoff2 = onoff;
                    VSlog.d(TAG, "ExynosDisplayFactory(): arg3:" + arg3);
                    if (onoff2) {
                        this.mExynosDisplayFactory.setFactoryCalibrationCGC(arg3);
                    }
                }
                return;
            }
            if ("atc_user".equals(arg0)) {
                if (arg1 == 0) {
                    if (arg2 != 0) {
                        onoff = true;
                    }
                    boolean onoff3 = onoff;
                    this.mExynosDisplayATC.enableATC(onoff3);
                    this.mExynosDisplayATC.enableLightSensor(onoff3);
                }
                return;
            }
            if ("atc_tune".equals(arg0)) {
                if (arg1 == 0) {
                    boolean onoff4 = arg2 != 0;
                    this.mExynosDisplayATC.enableATCTuneMode(onoff4);
                    this.mExynosDisplayATC.enableATC(onoff4);
                    this.mExynosDisplayATC.enableLightSensor(onoff4);
                }
                if (arg1 == 8) {
                    if (arg2 != 0) {
                        onoff = true;
                    }
                    this.mExynosDisplayATC.enableATCTuneMode(onoff);
                }
                if (arg1 == 9) {
                    this.mExynosDisplayATC.enableATCTuneMode(true);
                    this.mExynosDisplayATC.setLastLuminance(arg2);
                }
                return;
            }
            if ("atc_timer".equals(arg0)) {
                this.mExynosDisplayATC.enableATCTuneMode(true);
                this.mExynosDisplayATC.setCountDownTimer(arg1, arg2);
            } else if ("factory_timer".equals(arg0)) {
                this.mExynosDisplayFactory.startCountDownTimer(null, "mode1");
            }
        }
    }

    public void onScreenStatusChanged(Context context, Intent intent) throws IOException {
        String action = intent.getAction();
        if ("android.intent.action.BOOT_COMPLETED".equals(action)) {
            this.mBootCompleted = true;
            if (this.mAtcEnableSetting) {
                this.mExynosDisplayATC.enableATC(this.mAtcEnableSetting);
                this.mExynosDisplayATC.enableLightSensor(true);
            }
        } else if ("android.intent.action.SCREEN_ON".equals(action)) {
            this.mExynosDisplayATC.enableScreenAction(true);
        } else if ("android.intent.action.SCREEN_OFF".equals(action)) {
            this.mExynosDisplayATC.enableScreenAction(false);
        } else {
            "android.intent.action.USER_PRESENT".equals(action);
        }
        this.mExynosDisplay.onScreenStatusChanged(context, intent);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void settingChanged() throws IOException {
        ContentResolver resolver = this.mContext.getContentResolver();
        boolean atcEnableSetting = Settings.System.getIntForUser(resolver, ATC_MODE_ENABLED, 0, -2) != 0;
        if (this.mAtcEnableSetting != atcEnableSetting && this.mBootCompleted) {
            this.mExynosDisplayATC.enableATC(atcEnableSetting);
            this.mExynosDisplayATC.enableLightSensor(atcEnableSetting);
        }
        this.mAtcEnableSetting = atcEnableSetting;
    }

    private final class SettingsObserver extends ContentObserver {
        public SettingsObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) throws IOException {
            ExynosDisplaySolutionManagerService.this.settingChanged();
        }
    }
}
