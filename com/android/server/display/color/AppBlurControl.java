package com.android.server.display.color;

import android.content.Context;
import android.provider.Settings;
import java.util.BitSet;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AppBlurControl {
    public static final int DISPLAY_ENHANCE_SCENE = 0;
    public static final int HDR_SCENE = 1;
    private static final String SDR2HDR_SOFTWARE_ENABLE = "sdr2hdr_software_enable";
    private static final String TAG = "AppBlurControl";
    private static volatile AppBlurControl mAppBlurControl = null;
    private Context mContext;
    private boolean mIsVivoBlur = false;
    private BitSet mBitSet = new BitSet(8);

    private AppBlurControl(Context context) {
        this.mContext = context;
    }

    public static AppBlurControl getInstance(Context context) {
        if (mAppBlurControl == null) {
            synchronized (AppBlurControl.class) {
                if (mAppBlurControl == null) {
                    mAppBlurControl = new AppBlurControl(context);
                }
            }
        }
        return mAppBlurControl;
    }

    private String getSceneName(int index) {
        switch (index) {
            case 0:
                return "DISPLAY_ENHANCE_SCENE";
            case 1:
                return "HDR_SCENE";
            default:
                return "Unknown Scene";
        }
    }

    public boolean setBitValue(int index, boolean value) {
        synchronized (this.mBitSet) {
            if (index < this.mBitSet.size() && index >= 0) {
                VSlog.d(TAG, "setBitValue index=" + index + " scene=" + getSceneName(index) + " value=" + value);
                this.mBitSet.set(index, value);
                updateAppBlurStatus();
                return true;
            }
            VSlog.e(TAG, "setBitValue index is out of range[0," + (this.mBitSet.size() - 1) + "]");
            return false;
        }
    }

    public boolean getBitValue(int index) {
        synchronized (this.mBitSet) {
            if (index < this.mBitSet.size() && index >= 0) {
                boolean bitValue = this.mBitSet.get(index);
                VSlog.d(TAG, "getBitValue index=" + index + " scene=" + getSceneName(index) + " value=" + bitValue);
                return bitValue;
            }
            VSlog.e(TAG, "getBitValue index is out of range[0," + (this.mBitSet.size() - 1) + "]");
            return false;
        }
    }

    public boolean hasBitSet() {
        synchronized (this.mBitSet) {
            for (int i = 0; i < this.mBitSet.size(); i++) {
                if (this.mBitSet.get(i)) {
                    return true;
                }
            }
            return false;
        }
    }

    private void updateAppBlurStatus() {
        if (hasBitSet()) {
            if (!this.mIsVivoBlur) {
                VSlog.d(TAG, "updateAppBlurStatus enable v blur");
                this.mIsVivoBlur = true;
                Settings.Secure.putIntForUser(this.mContext.getContentResolver(), SDR2HDR_SOFTWARE_ENABLE, 1, -2);
                return;
            }
            return;
        }
        if (this.mIsVivoBlur) {
            VSlog.d(TAG, "updateAppBlurStatus restore origin blur");
            this.mIsVivoBlur = false;
            Settings.Secure.putIntForUser(this.mContext.getContentResolver(), SDR2HDR_SOFTWARE_ENABLE, 0, -2);
        }
    }
}
