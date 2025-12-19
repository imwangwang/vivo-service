package com.android.server.display.brightness;

import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.VivoLcmUtils;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public abstract class VivoLcmBrightness {
    public static final boolean DEBUG = LcmProperty.getBoolean(LcmProperty.LCM_BRIGHTNESS_DEBUG, true);
    private static int mMaxBrightness = -1;
    protected String TAG = "VivoLcmBrightness";
    protected VivoHdr10PlusReMap mHdr10PlusRemap;

    public abstract void onHdrChange(boolean z);

    public abstract boolean setBrightness(int i);

    public abstract boolean setHbmState(boolean z, int i);

    class BaseConfig {
        protected boolean mEnable = true;
        protected boolean mState = false;
        protected boolean mChangeState = false;
        protected int configBrightness = 0;
        protected int set16kBrightness = 0;
        protected int set2kBrightness = 0;

        BaseConfig() {
        }
    }

    class LightConfig extends BaseConfig {
        protected boolean mIsHbmOn;

        LightConfig() {
            super();
            this.mIsHbmOn = false;
        }
    }

    class ModeConfig extends BaseConfig {
        protected boolean mIsFingerUD;

        ModeConfig() {
            super();
            this.mIsFingerUD = false;
        }
    }

    class FinalConfig extends BaseConfig {
        protected boolean mChangeHbmState;
        protected boolean mChangeModeState;
        protected boolean mIsFingerUD;
        protected boolean mIsHbmOn;

        FinalConfig() {
            super();
            this.mChangeHbmState = false;
            this.mChangeModeState = false;
            this.mIsHbmOn = false;
            this.mIsFingerUD = false;
        }
    }

    public VivoLcmBrightness() {
        this.mHdr10PlusRemap = null;
        if (LcmFeature.mSupportHdrRemap) {
            this.mHdr10PlusRemap = VivoHdr10PlusReMap.getInstance();
        }
    }

    public int getMaxBrightness() {
        if (mMaxBrightness == -1) {
            String max_brightness_str = VivoLcmUtils.readKernelNode(LcmContext.QCOM_LCM_MAX_BRIGHTNESS_PATH);
            if (max_brightness_str != null) {
                try {
                    mMaxBrightness = Integer.parseInt(max_brightness_str.replace("\n", ""), 10);
                } catch (Exception e) {
                    VivoLcmUtils.printStackTrace(e);
                }
            } else {
                VSlog.e(this.TAG, "read sre enable failed");
            }
        }
        return mMaxBrightness;
    }

    public int setDimmingSpeed(int value) {
        return VivoLcmUtils.writeKernelNode(LcmContext.LCM_DIMMING_SPEED, Integer.toString(value));
    }

    public int setBl16kEnabled(int value) {
        return VivoLcmUtils.writeKernelNode(LcmContext.LCM_BL_16K_ENABLE, Integer.toString(value));
    }

    public boolean updateBlLevel(int brightness) {
        VSlog.d(this.TAG, "updateBlLevel brightness = " + brightness);
        int iRet = VivoLcmUtils.writeKernelNode("/sys/lcm/bl_level", Integer.toString(brightness));
        if (iRet == 0) {
            return true;
        }
        return false;
    }
}
