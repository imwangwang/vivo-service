package com.vivo.services.sarpower;

import android.app.ActivityManager;
import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.hardware.SensorEvent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.provider.Settings;
import com.vivo.sensor.common.SElog;
import com.vivo.sensor.implement.VivoSensorImpl;
import com.vivo.sensor.sarpower.VivoSarPowerStateController;
import com.vivo.sensor.sensoroperate.SensorTestResult;
import com.vivo.sensor.sensoroperate.VivoSensorTest;
import com.vivo.services.touchscreen.TouchScreenService;

/* loaded from: classes.dex */
public class VivoSarPemModeMonitor {
    private static final String TAG = "SarPowerStateService";
    private static Context mContext;
    private PemModeHandler mPemModeHandler;
    private ContentResolver mResolver;
    private SettingsObserver mSettingObserver;
    private VivoSarPowerStateController mVivoSarPowerStateController;
    private VivoSensorTest mVivoSensorTest;
    private final String PEM_SLEEP_MODE = TouchScreenService.PEM_IN_SLEEPMODE;
    private final int SAR_A_FORCE_TO_NEAR = 1029;
    private int mPemSlpMode = 0;
    private int sarEventSum = 0;
    private final int MSG_MONITOR_PEM_MODE = 1;
    private final int MSG_PEM_SLEEP_MODE_CHANGE = 2;
    private final int MSG_FORBID_SAR_SENSOR_REPORT = 3;

    public VivoSarPemModeMonitor(Context context, VivoSarPowerStateController vivoSarPowerStateController, Looper looper) {
        this.mVivoSarPowerStateController = null;
        this.mPemModeHandler = null;
        this.mVivoSensorTest = null;
        mContext = context;
        this.mVivoSarPowerStateController = vivoSarPowerStateController;
        if (this.mVivoSarPowerStateController.fbdSarRptByPemSlpMode()) {
            this.mResolver = mContext.getContentResolver();
            this.mPemModeHandler = new PemModeHandler(looper);
            this.mVivoSensorTest = VivoSensorTest.getInstance();
            this.mPemModeHandler.sendEmptyMessage(1);
        }
    }

    private class PemModeHandler extends Handler {
        public PemModeHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    VivoSarPemModeMonitor.this.monitorPemSleepMode();
                    break;
                case 2:
                    VivoSarPemModeMonitor.this.mPemSlpMode = Settings.System.getIntForUser(VivoSarPemModeMonitor.this.mResolver, TouchScreenService.PEM_IN_SLEEPMODE, 0, ActivityManager.getCurrentUser());
                    if (VivoSarPemModeMonitor.this.mPemSlpMode == 1) {
                        VivoSarPemModeMonitor.this.sarEventSum = 0;
                        break;
                    } else {
                        Message message = VivoSarPemModeMonitor.this.mPemModeHandler.obtainMessage(3);
                        message.obj = Integer.valueOf(VivoSarPemModeMonitor.this.mPemSlpMode);
                        VivoSarPemModeMonitor.this.mPemModeHandler.sendMessage(message);
                        break;
                    }
                case 3:
                    int sleepMode = ((Integer) msg.obj).intValue();
                    VivoSarPemModeMonitor.this.forbidSarSenRpt(sleepMode);
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void monitorPemSleepMode() {
        if (this.mResolver == null) {
            this.mResolver = mContext.getContentResolver();
        }
        if (this.mSettingObserver == null) {
            this.mSettingObserver = new SettingsObserver(this.mPemModeHandler);
        }
        if (this.mResolver != null && this.mSettingObserver != null) {
            this.mResolver.registerContentObserver(Settings.System.getUriFor(TouchScreenService.PEM_IN_SLEEPMODE), true, this.mSettingObserver, -1);
            this.mPemSlpMode = Settings.System.getIntForUser(this.mResolver, TouchScreenService.PEM_IN_SLEEPMODE, 0, ActivityManager.getCurrentUser());
        }
        SElog.e(TAG, "mPemSlpMode = " + this.mPemSlpMode);
    }

    private final class SettingsObserver extends ContentObserver {
        public SettingsObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            try {
                if (Settings.System.getUriFor(TouchScreenService.PEM_IN_SLEEPMODE).equals(uri)) {
                    VivoSarPemModeMonitor.this.mPemModeHandler.sendEmptyMessage(2);
                }
            } catch (Exception e) {
                SElog.e(VivoSarPemModeMonitor.TAG, "SettingsObserver failed: " + e);
            }
        }
    }

    public void sensorHubReset() {
        if (this.mVivoSarPowerStateController.fbdSarRptByPemSlpMode()) {
            this.mPemSlpMode = 0;
            this.sarEventSum = 0;
            SElog.e(TAG, "sensorhub reset clear params");
        }
    }

    public void sarSenRpt(SensorEvent event) {
        if (this.mVivoSarPowerStateController.fbdSarRptByPemSlpMode() && this.mPemSlpMode == 1) {
            if (((int) event.values[0]) == 0 || ((int) event.values[0]) == 5) {
                this.sarEventSum++;
                SElog.e(TAG, "sarSenRpt sum: " + this.sarEventSum);
                if (this.sarEventSum > 10) {
                    this.sarEventSum = 0;
                    Message msg = this.mPemModeHandler.obtainMessage(3);
                    msg.obj = Integer.valueOf(this.mPemSlpMode);
                    this.mPemModeHandler.sendMessage(msg);
                    return;
                }
                return;
            }
            this.mPemSlpMode = 0;
            this.sarEventSum = 0;
            SElog.e(TAG, "sar sensor fails clear params");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void forbidSarSenRpt(int sleep) {
        VivoSensorImpl.getInstance(mContext).notifySarReportStatus(sleep == 1);
        SensorTestResult mTempRes = new SensorTestResult();
        int i = 3;
        int[] mTempTestArg = new int[3];
        if (sleep == 1) {
            i = 2;
        }
        mTempTestArg[0] = i;
        mTempTestArg[1] = mTempTestArg[0];
        mTempTestArg[2] = 1;
        if (this.mVivoSensorTest != null) {
            this.mVivoSensorTest.vivoSensorTest(1029, mTempRes, mTempTestArg, mTempTestArg.length);
            SElog.i(TAG, "send cmd 0x405 " + mTempTestArg[0] + " to sar sensor ");
        }
    }
}
