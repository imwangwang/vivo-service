package com.android.server.display.brightness.dc;

import android.content.Context;
import android.os.Binder;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.dcdiming.DcDiming;
import com.vivo.services.rms.ProcessList;
import java.io.PrintWriter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class DcLayer implements IDcCallback {
    static final String TAG = "VivoLcmDcLayer";
    private final Context mContext;
    private boolean mDoubleScreen;
    private DcDiming mDimControl = DcDiming.getDcInstance();
    private Object mLock = new Object();
    private boolean mIsFeatureEnable = false;
    private boolean mPowerChange = false;
    private int mCurBrightness = -1;
    private int mCurrentUser = ProcessList.INVALID_ADJ;
    private final String VIVO_PRODUCT_MODEL = LcmProperty.getString("ro.vivo.product.model").toLowerCase();
    private final String VIVO_DEVICE_TYPE = LcmProperty.getString(LcmProperty.VIVO_DEVICE_TYPE).toLowerCase();
    private final int DC_ENABLE = 1;
    private final int DC_DISABLE = 0;
    private final int LM_INVALID = 0;
    private final int LM_DISABLE_FOR_INVERT = 3;
    private final int LM_ENABLE_FOR_INVERT = 4;

    public DcLayer(Context context) {
        this.mDoubleScreen = false;
        this.mContext = context;
        if (this.VIVO_PRODUCT_MODEL.startsWith("pd1821") || this.VIVO_DEVICE_TYPE.equals("foldable")) {
            this.mDoubleScreen = true;
        }
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void onStartUser(int userHandle) {
        VSlog.d(TAG, "onStartUser: userHandle=" + userHandle);
        setUserHandle(userHandle);
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void onSetUser(int userHandle) {
        VSlog.d(TAG, "onSetUser: userHandle=" + userHandle);
        setUserHandle(userHandle);
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void setUp(int userHandle) {
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void tearDown() {
        VSlog.d(TAG, "tearDown: currentUser=" + getUserHandle());
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void onScreenOn() {
        synchronized (this.mLock) {
            VSlog.d(TAG, "onScreenOn");
            this.mPowerChange = true;
        }
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void onScreenOff() {
        synchronized (this.mLock) {
            VSlog.d(TAG, "onScreenOff");
            this.mPowerChange = true;
        }
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void onBrightnessChanged(int display, int brightness) {
        this.mDimControl.setBrightness(display, brightness);
    }

    public void onEnableDcLayer(int brightness, float[] pLightMatrix) {
        synchronized (this.mLock) {
            this.mDimControl.setDcDimingStateForLm(0, 1, 0, brightness, pLightMatrix);
            if (this.mDoubleScreen) {
                this.mDimControl.setDcDimingStateForLm(1, 1, 0, brightness, pLightMatrix);
            }
        }
    }

    public void onDisableDcLayer(int brightness, float[] pLightMatrix) {
        synchronized (this.mLock) {
            this.mDimControl.setDcDimingStateForLm(0, 0, 0, brightness, pLightMatrix);
            if (this.mDoubleScreen) {
                this.mDimControl.setDcDimingStateForLm(1, 0, 0, brightness, pLightMatrix);
            }
        }
    }

    public void onEnableDcLayerForInvert(int brightness, float[] pLightMatrix) {
        synchronized (this.mLock) {
            this.mDimControl.setDcDimingStateForLm(0, 1, 4, brightness, pLightMatrix);
            if (this.mDoubleScreen) {
                this.mDimControl.setDcDimingStateForLm(1, 1, 4, brightness, pLightMatrix);
            }
        }
    }

    public void onDisableDcLayerForInvert(int brightness, float[] pLightMatrix) {
        synchronized (this.mLock) {
            this.mDimControl.setDcDimingStateForLm(0, 0, 3, brightness, pLightMatrix);
            if (this.mDoubleScreen) {
                this.mDimControl.setDcDimingStateForLm(1, 0, 3, brightness, pLightMatrix);
            }
        }
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void setFeatureEnable(boolean isFeatureEnable) {
        if (isFeatureEnable) {
            onEnable();
        } else {
            onDisable();
        }
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public boolean isFeatureEnable() {
        boolean z;
        synchronized (this.mLock) {
            z = 1 == this.mDimControl.getDcDimingState(0);
        }
        return z;
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void setBrightness(int brightness) {
        synchronized (this.mLock) {
            this.mCurBrightness = brightness;
        }
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public int getBrightness() {
        int i;
        synchronized (this.mLock) {
            i = this.mCurBrightness;
        }
        return i;
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void setUserHandle(int userHandle) {
        synchronized (this.mLock) {
            this.mCurrentUser = userHandle;
        }
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public int getUserHandle() {
        int i;
        synchronized (this.mLock) {
            if (this.mCurrentUser == -10000) {
                this.mCurrentUser = -2;
            }
            i = this.mCurrentUser;
        }
        return i;
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public int getLightBound() {
        return this.mDimControl.getLightBound(0);
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public int onCommand(String cmd, DcShellCommand shell) {
        if (shell == null) {
            VSlog.e(TAG, "shell is null");
            return -1;
        }
        return 0;
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void onHelp(PrintWriter pw) {
        pw.println("DC LAYER:");
        pw.println("  help");
        pw.println("    Print this help text.");
        pw.println();
        pw.println();
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void dump(PrintWriter pw) {
        long token = Binder.clearCallingIdentity();
        try {
            dumpInternal(pw);
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private void onEnable() {
        this.mDimControl.setDcDimingState(0, 1);
        if (this.mDoubleScreen) {
            this.mDimControl.setDcDimingState(1, 1);
        }
    }

    private void onDisable() {
        this.mDimControl.setDcDimingState(0, 0);
        if (this.mDoubleScreen) {
            this.mDimControl.setDcDimingState(1, 0);
        }
    }

    private void dumpInternal(PrintWriter pw) {
        pw.println("********************* DC Layer*********************");
        pw.println("    brightness: " + getBrightness());
        pw.println("    user id:" + getUserHandle());
        pw.println("    feature enabled: " + isFeatureEnable());
        pw.println("    light bound: " + getLightBound());
    }
}
