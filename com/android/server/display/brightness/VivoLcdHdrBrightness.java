package com.android.server.display.brightness;

import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import com.android.server.LocalServices;
import com.android.server.display.brightness.sre.VivoLcmSre;
import com.android.server.display.common.callback.IBrightnessCallback;
import com.android.server.display.common.utils.LcmSensorManager;
import com.android.server.display.common.utils.VivoBrightness;
import com.android.server.lights.LightsManager;
import com.android.server.lights.LogicalLight;
import java.util.Map;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoLcdHdrBrightness extends VivoLcmBrightness implements IBrightnessCallback {
    private static final int BACK_DISPLAY = 1;
    private static final int MAIN_DISPLAY = 0;
    private static final int MSG_BRIGHTNESS_CHANGE = 2;
    private static final int MSG_HDR_CHANGE = 1;
    private static final String TAG = "VivoLcdHdrBrightness";
    private static volatile VivoLcdHdrBrightness mVivoLcdHdrBrightness = null;
    private LogicalLight mBacklight;
    private HdrHandler mHdrHandler;
    private HandlerThread mHdrThread;
    private int mMaxNormalBrightness;
    private int mCurLcmBrightness = 0;
    private boolean mCurHdrState = false;
    private boolean mHdrRemapStatus = false;
    private int mHdrElecSreLevel = 0;

    private VivoLcdHdrBrightness() {
        this.mHdrThread = null;
        this.mHdrHandler = null;
        this.mMaxNormalBrightness = -1;
        this.mBacklight = null;
        LightsManager lights = (LightsManager) LocalServices.getService(LightsManager.class);
        this.mBacklight = lights.getLight(0);
        this.mHdrThread = new HandlerThread(TAG);
        this.mHdrThread.start();
        this.mHdrHandler = new HdrHandler(this.mHdrThread.getLooper());
        this.mMaxNormalBrightness = LcmSensorManager.lcmFloat2LcmInt(1.0f);
        VivoBrightness.registerBrightnessListener(this);
    }

    public static VivoLcdHdrBrightness getInstance() {
        if (mVivoLcdHdrBrightness == null) {
            synchronized (VivoLcdHdrBrightness.class) {
                if (mVivoLcdHdrBrightness == null) {
                    mVivoLcdHdrBrightness = new VivoLcdHdrBrightness();
                }
            }
        }
        return mVivoLcdHdrBrightness;
    }

    public static VivoLcdHdrBrightness getExistInstance() {
        return mVivoLcdHdrBrightness;
    }

    @Override // com.android.server.display.brightness.VivoLcmBrightness
    public void onHdrChange(boolean bIsHdr) {
        if (this.mHdrHandler != null) {
            Message message = this.mHdrHandler.obtainMessage();
            message.what = 1;
            message.obj = Boolean.valueOf(bIsHdr);
            this.mHdrHandler.sendMessage(message);
        }
    }

    @Override // com.android.server.display.brightness.VivoLcmBrightness
    public boolean setBrightness(int brightness) {
        return false;
    }

    @Override // com.android.server.display.brightness.VivoLcmBrightness
    public boolean setHbmState(boolean bIsHbm, int hbmBrightness) {
        return false;
    }

    @Override // com.android.server.display.common.callback.IBrightnessCallback
    public void onBrightnessChanged(int display, int lcmBrightness) {
        if (this.mHdrHandler != null) {
            Message message = this.mHdrHandler.obtainMessage();
            message.what = 2;
            message.arg1 = display;
            message.arg2 = lcmBrightness;
            this.mHdrHandler.sendMessage(message);
        }
    }

    @Override // com.android.server.display.common.callback.IBrightnessCallback
    public void onBrightnessNitChanged(int display, double brightnessNit) {
    }

    private class HdrHandler extends Handler {
        public HdrHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    VivoLcdHdrBrightness.this.handleHdrStateChange(msg);
                    break;
                case 2:
                    VivoLcdHdrBrightness.this.handleBrightnessChange(msg);
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleHdrStateChange(Message msg) {
        boolean isHdr = ((Boolean) msg.obj).booleanValue();
        if (this.mCurHdrState != isHdr) {
            this.mCurHdrState = isHdr;
            setHdrBrightness();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleBrightnessChange(Message msg) {
        int display = msg.arg1;
        int lcmBrightness = msg.arg2;
        if (display == 0 && this.mCurLcmBrightness != lcmBrightness) {
            this.mCurLcmBrightness = lcmBrightness;
            setHdrBrightness();
        }
    }

    private void setHdrBrightness() {
        if (this.mCurHdrState && this.mHdr10PlusRemap != null) {
            Map<Boolean, Integer> hdrRemap = this.mHdr10PlusRemap.hdrMapBrightness(this.mCurLcmBrightness);
            if (hdrRemap != null && hdrRemap.keySet().iterator().hasNext()) {
                this.mHdrRemapStatus = true;
                boolean isHbmLevel = hdrRemap.keySet().iterator().next().booleanValue();
                int level = hdrRemap.get(Boolean.valueOf(isHbmLevel)).intValue();
                if (isHbmLevel) {
                    if (this.mHdrElecSreLevel != level) {
                        this.mHdrElecSreLevel = level;
                        VivoLcmSre sre = VivoLcmSre.getExistInstance();
                        if (sre != null) {
                            VSlog.d(TAG, "setHdrBrightness to sre, hbm_level " + level);
                            sre.notifyHdrRemapToHbmForLcd(0, level);
                            return;
                        }
                        return;
                    }
                    return;
                }
                if (this.mHdrElecSreLevel > 0) {
                    this.mHdrElecSreLevel = 0;
                    VivoLcmSre sre2 = VivoLcmSre.getExistInstance();
                    if (sre2 != null) {
                        VSlog.d(TAG, "setHdrBrightness to sre, hbm_level 0");
                        sre2.notifyHdrRemapToHbmForLcd(0, 0);
                    }
                }
                VSlog.d(TAG, "setHdrBrightness brightness=" + level + " mMaxNormalBrightness=" + this.mMaxNormalBrightness);
                float backlight = level / this.mMaxNormalBrightness;
                VSlog.d(TAG, "setHdrBrightness to light service, backlight " + backlight);
                this.mBacklight.setBrightness(backlight);
                return;
            }
            return;
        }
        if (this.mHdrRemapStatus) {
            this.mHdrRemapStatus = false;
            if (this.mHdrElecSreLevel > 0) {
                this.mHdrElecSreLevel = 0;
                VivoLcmSre sre3 = VivoLcmSre.getExistInstance();
                if (sre3 != null) {
                    VSlog.d(TAG, "setHdrBrightness to sre, hbm_level 0");
                    sre3.notifyHdrRemapToHbmForLcd(0, 0);
                }
            }
            float backlight2 = this.mCurLcmBrightness / this.mMaxNormalBrightness;
            VSlog.d(TAG, "setNormalBrightness to light service, backlight " + backlight2);
            this.mBacklight.setBrightness(backlight2);
        }
    }
}
