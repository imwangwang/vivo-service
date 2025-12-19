package com.android.server.display.brightness.dc;

import android.content.Context;
import android.opengl.Matrix;
import android.os.Binder;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Parcel;
import android.os.ServiceManager;
import com.android.server.display.color.ColorDisplayService;
import com.android.server.display.color.TintController;
import com.android.server.display.color.colormanager.VivoColorManagerService;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.rms.ProcessList;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.Vector;
import org.json.JSONArray;
import org.json.JSONException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class LightColorMatrix extends TintController implements IDcCallback {
    private static final int LM_DISABLE_FOR_INVERT = 3;
    private static final int LM_ENABLE_FOR_INVERT = 4;
    private static final int LM_ENABLE_FOR_UD = 5;
    private static final int LM_INVALID = 0;
    private static final int LM_UPDATE = 1;
    private static final int NOT_SET = -1;
    private static final int UPDATE_LIGHT = 2;
    private String TAG;
    private ColorDisplayService mColorDisplayService;
    private int mLevel;
    private VivoColorManagerService mVivoColorManager;
    private final String mProductModel = LcmProperty.getString("ro.vivo.product.model");
    private final String mLowerProductModel = this.mProductModel.toLowerCase();
    private final float[] MATRIX_IDENTITY = new float[16];
    private Vector<Double> mColorMatrixAlphaMap = new Vector<>(0);
    private Object mLock = new Object();
    private boolean mIsFeatureEnable = false;
    private boolean mPowerChange = false;
    private final float[] mMatrix = new float[16];
    private int mCurBrightness = -1;
    private int mCurrentUser = ProcessList.INVALID_ADJ;
    private boolean mLmDebug = false;
    private boolean mDisableLmAgain = false;
    private int VIVO_MARTRIX_BOUND_LIGHT = 0;

    private interface IEndAniCallBack {
        void run(int i);
    }

    public LightColorMatrix(int level, VivoColorManagerService colorManager, ColorDisplayService colorDisplayService) throws JSONException {
        this.TAG = "VivoLcmLightColorMatrix";
        this.mLevel = 0;
        this.mVivoColorManager = null;
        this.mLevel = level;
        this.mColorDisplayService = colorDisplayService;
        this.mVivoColorManager = colorManager;
        if (this.mLevel == 401) {
            this.TAG = "VivoLcmLightColorMatrix_DC";
        } else {
            this.TAG = "VivoLcmLightColorMatrix_LM";
        }
        initConfigAlpha();
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void onStartUser(int userHandle) {
        VSlog.d(this.TAG, "onStartUser: userHandle=" + userHandle);
        setUserHandle(userHandle);
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void onSetUser(int userHandle) {
        VSlog.d(this.TAG, "onSetUser: userHandle=" + userHandle);
        setUserHandle(userHandle);
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void setUp(int userHandle) {
    }

    public void setUp(Context context, boolean needsLinear) {
        setActivated(null, 0);
        synchronized (this.mLock) {
            Matrix.setIdentityM(this.MATRIX_IDENTITY, 0);
            Matrix.setIdentityM(this.mMatrix, 0);
            this.mIsFeatureEnable = false;
            this.mPowerChange = false;
        }
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void tearDown() {
        VSlog.d(this.TAG, "tearDown: currentUser=" + getUserHandle());
        onDisable(true);
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void onScreenOn() {
        synchronized (this.mLock) {
            VSlog.d(this.TAG, "onScreenOn");
            this.mPowerChange = true;
        }
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void onScreenOff() {
        synchronized (this.mLock) {
            VSlog.d(this.TAG, "onScreenOff");
            this.mPowerChange = true;
        }
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void onBrightnessChanged(int i, int i2) {
        float[] fArr = new float[16];
        System.arraycopy(getRawMatrix(), 0, fArr, 0, 16);
        int brightness = getBrightness();
        if (brightness == i2) {
            VSlog.d(this.TAG, "onBrightnessChanged ignore same brightness " + brightness);
            return;
        }
        setBrightness(i2);
        VSlog.d(this.TAG, "onBrightnessChanged brightness=" + i2);
        if (i2 < 0 || !isFeatureEnable()) {
            return;
        }
        boolean zIsNeedDimming = isNeedDimming(brightness, i2);
        VSlog.d(this.TAG, "onBrightnessChanged bAnimated=" + zIsNeedDimming);
        float factorOfBrightness = getFactorOfBrightness(i2);
        boolean zIsActivatedLock = isActivatedLock();
        if (i2 >= this.VIVO_MARTRIX_BOUND_LIGHT || i2 == 0 || factorOfBrightness == 1.0d) {
            if (i2 == 0) {
                if (zIsActivatedLock) {
                    clearLightBound();
                    this.mDisableLmAgain = true;
                }
                endLmAnimator(new EndAniPowerOff(), i2);
                return;
            }
            if (zIsActivatedLock || (this.mDisableLmAgain && hasLightBound())) {
                setActivated(false);
                setColorMatrixInternal(0, i2, 2, fArr);
                applyColorMatrix(zIsNeedDimming);
                clearLightBound();
            }
            if (this.mDisableLmAgain) {
                this.mDisableLmAgain = false;
                return;
            }
            return;
        }
        if (brightness == 0 && i2 > 0) {
            endLmAnimator(new EndAniPowerOn(), i2);
            return;
        }
        if (!zIsActivatedLock) {
            setActivated(true);
            setLightBound();
        } else {
            updateColorMatrix(i2);
        }
        setColorMatrixInternal(1, i2, 2, fArr);
        applyColorMatrix(zIsNeedDimming);
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void setFeatureEnable(boolean isFeatureEnable) {
        synchronized (this.mLock) {
            this.mIsFeatureEnable = isFeatureEnable;
        }
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public boolean isFeatureEnable() {
        boolean z;
        synchronized (this.mLock) {
            z = this.mIsFeatureEnable;
        }
        return z;
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public int getLightBound() {
        return this.VIVO_MARTRIX_BOUND_LIGHT;
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public int onCommand(String cmd, DcShellCommand shell) {
        if (shell == null) {
            VSlog.e(this.TAG, "shell is null");
            return -1;
        }
        return 0;
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void onHelp(PrintWriter pw) {
        if (this.mLevel == 401) {
            pw.println("DC LIGHT MATRIX commands:");
        } else {
            pw.println("NORMAL LIGHT MATRIX commands:");
        }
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

    public int getLevel() {
        return this.mLevel;
    }

    public boolean isAvailable(Context context) {
        return true;
    }

    public float[] getMatrix() {
        float[] fArr;
        synchronized (this.mLock) {
            VSlog.d(this.TAG, "getMatrix isActivated=" + isActivated() + " brightnessMatrix R=" + this.mMatrix[0] + " G=" + this.mMatrix[5] + " B=" + this.mMatrix[10]);
            fArr = (isActivated() || this.mLmDebug) ? this.mMatrix : this.MATRIX_IDENTITY;
        }
        return fArr;
    }

    public void setMatrix(int cct) {
        synchronized (this.mLock) {
            setMatrixNoLock(cct);
        }
    }

    public void setMatrixNoLock(int cct) {
        if (this.mMatrix.length != 16 || cct > this.VIVO_MARTRIX_BOUND_LIGHT) {
            VSlog.d(this.TAG, "The display transformation matrix must be 4x4");
            return;
        }
        Matrix.setIdentityM(this.mMatrix, 0);
        double factor = 1.0d;
        if (cct != 0) {
            factor = this.mColorMatrixAlphaMap.get(cct).doubleValue();
        }
        this.mMatrix[0] = (float) factor;
        this.mMatrix[5] = (float) factor;
        this.mMatrix[10] = (float) factor;
        VSlog.d(this.TAG, "setMatrix brightnessMatrix R=" + this.mMatrix[0] + " G=" + this.mMatrix[5] + " B=" + this.mMatrix[10]);
    }

    public void setActivated(Boolean activated) {
        setActivated(activated, getBrightness());
    }

    public boolean isActivatedLock() {
        boolean zIsActivated;
        synchronized (this.mLock) {
            zIsActivated = isActivated();
        }
        return zIsActivated;
    }

    public void setFactorMatrix(int factor) {
        synchronized (this.mLock) {
            if (this.mMatrix.length == 16 && factor > 0 && factor <= 1000) {
                Matrix.setIdentityM(this.mMatrix, 0);
                double newFactor = factor / 1000.0d;
                this.mMatrix[0] = (float) newFactor;
                this.mMatrix[5] = (float) newFactor;
                this.mMatrix[10] = (float) newFactor;
                VSlog.d(this.TAG, "setFactorMatrix brightnessMatrix R=" + this.mMatrix[0] + " G=" + this.mMatrix[5] + " B=" + this.mMatrix[10]);
                return;
            }
            VSlog.d(this.TAG, "The display transformation matrix must be 4x4");
        }
    }

    public float[] getRawMatrix() {
        float[] fArr;
        synchronized (this.mLock) {
            fArr = this.mMatrix;
        }
        return fArr;
    }

    public void setActivated(Boolean activated, int brightness) {
        synchronized (this.mLock) {
            if (activated == null) {
                super.setActivated((Boolean) null);
                return;
            }
            boolean activationStateChanged = activated.booleanValue() != isActivated();
            if (isActivatedStateNotSet() || activationStateChanged) {
                super.setActivated(activated);
                VSlog.d(this.TAG, activated.booleanValue() ? "Turning on light martrix " : "Turning off light martrix ");
                if (activated.booleanValue()) {
                    setMatrixNoLock(brightness);
                } else {
                    Matrix.setIdentityM(this.mMatrix, 0);
                }
                VSlog.d(this.TAG, "setActivated brightnessMatrix R=" + this.mMatrix[0] + " G=" + this.mMatrix[5] + " B=" + this.mMatrix[10]);
            }
        }
    }

    public void onDisableInversionColor(float[] revertMatrix) {
        int curBrightness = getBrightness();
        float[] curMatrix = getRawMatrix();
        boolean activated = isActivatedLock();
        if (!activated && curBrightness > 0 && curBrightness <= this.VIVO_MARTRIX_BOUND_LIGHT) {
            VSlog.d(this.TAG, "lm enable curBrightness=" + curBrightness);
            endLmAnimator();
            setActivated(true);
            updateDtmColorMatrix();
            if (revertMatrix != null) {
                float[] invertMatrix = new float[16];
                Matrix.invertM(invertMatrix, 0, revertMatrix, 0);
                Matrix.multiplyMM(curMatrix, 0, invertMatrix, 0, curMatrix, 0);
            }
            VSlog.d(this.TAG, "onDisableInversionColor curMatrix R=" + curMatrix[0] + " G=" + curMatrix[5] + " B=" + curMatrix[10]);
            VSlog.d(this.TAG, "onDisableInversionColor tmpMatrix R=" + curMatrix[0] + " G=" + curMatrix[5] + " B=" + curMatrix[10]);
            setColorMatrixInternal(1, curBrightness, 4, curMatrix);
        }
        setFeatureEnable(true);
    }

    public float[] onEnableInversionColor() {
        float[] curMatrix = getRawMatrix();
        int curBrightness = getBrightness();
        boolean activated = isActivatedLock();
        if (activated) {
            VSlog.d(this.TAG, "lm disbale curBrightness=" + curBrightness);
            endLmAnimator();
            setColorMatrixInternal(0, curBrightness, 3, curMatrix);
            setActivated(false);
            updateDtmColorMatrix();
        }
        setFeatureEnable(false);
        return curMatrix;
    }

    public void onEnable(float[] revertMatrix) {
        float[] tmpMatrix = new float[16];
        float[] curMatrix = getRawMatrix();
        int curBrightness = getBrightness();
        boolean activated = isActivatedLock();
        if (!activated && curBrightness > 0 && curBrightness <= this.VIVO_MARTRIX_BOUND_LIGHT) {
            VSlog.d(this.TAG, "lm enable curBrightness=" + curBrightness);
            endLmAnimator();
            setActivated(true);
            updateDtmColorMatrix();
            System.arraycopy(this.mMatrix, 0, tmpMatrix, 0, 16);
            if (revertMatrix != null) {
                float[] invertMatrix = new float[16];
                Matrix.invertM(invertMatrix, 0, revertMatrix, 0);
                Matrix.multiplyMM(tmpMatrix, 0, invertMatrix, 0, curMatrix, 0);
            }
            VSlog.d(this.TAG, "onEnable curMatrix R=" + curMatrix[0] + " G=" + curMatrix[5] + " B=" + curMatrix[10]);
            VSlog.d(this.TAG, "onEnable mTempMatrix R=" + tmpMatrix[0] + " G=" + tmpMatrix[5] + " B=" + tmpMatrix[10]);
            setColorMatrixInternal(1, curBrightness, 5, curMatrix);
        }
        setFeatureEnable(true);
    }

    public float[] onDisable(boolean bUpdateSf) {
        int curBrightness = getBrightness();
        float[] curMatrix = getRawMatrix();
        boolean activated = isActivatedLock();
        if (activated) {
            VSlog.d(this.TAG, "lm disbale curBrightness=" + curBrightness);
            endLmAnimator();
            if (bUpdateSf) {
                synchronized (this.mLock) {
                    setColorMatrixInternal(0, curBrightness, 1, curMatrix);
                }
            }
            setActivated(false);
            updateDtmColorMatrix();
        }
        setFeatureEnable(false);
        VSlog.d(this.TAG, "onDisable curMatrix R=" + curMatrix[0] + " G=" + curMatrix[5] + " B=" + curMatrix[10]);
        return curMatrix;
    }

    public boolean isAvailableBrightness() {
        boolean z;
        synchronized (this.mLock) {
            z = this.mCurBrightness >= 0 && this.mCurBrightness <= this.VIVO_MARTRIX_BOUND_LIGHT;
        }
        return z;
    }

    public void updateDtmColorMatrix() {
        VSlog.d(this.TAG, "updateDtmColorMatrix");
        if (this.mVivoColorManager != null && this.mVivoColorManager.mDtm != null) {
            this.mVivoColorManager.mDtm.updateColorMatrix(this.mLevel, getMatrix());
        } else {
            if (this.mColorDisplayService == null) {
                return;
            }
            if (this.mLevel == 401) {
                this.mColorDisplayService.mHandler.sendEmptyMessage(25);
            } else {
                this.mColorDisplayService.mHandler.sendEmptyMessage(22);
            }
        }
    }

    public void endLmAnimator() {
        if (this.mColorDisplayService != null && Looper.myLooper() != this.mColorDisplayService.mHandler.getLooper()) {
            this.mColorDisplayService.mHandler.post(new Runnable() { // from class: com.android.server.display.brightness.dc.LightColorMatrix.1
                @Override // java.lang.Runnable
                public void run() {
                    VSlog.d(LightColorMatrix.this.TAG, "endAnimator in other thread");
                    LightColorMatrix.this.endAnimator();
                }
            });
        } else {
            VSlog.d(this.TAG, "endAnimator in display service thread");
            endAnimator();
        }
    }

    private void initConfigAlpha() throws JSONException {
        JSONArray acColorMatrix;
        String path = null;
        if (VivoLcmUtils.isFileExist(LcmContext.VENDOR_LCM_CONFIG_PATH)) {
            path = LcmContext.VENDOR_LCM_CONFIG_PATH;
        } else if (VivoLcmUtils.isFileExist(LcmContext.SYSTEM_LCM_CONFIG_PATH)) {
            path = LcmContext.SYSTEM_LCM_CONFIG_PATH;
        }
        if (path != null) {
            if (this.mLevel == 401) {
                acColorMatrix = VivoLcmUtils.getLcmConfigTable(path, "DCDimmingAlphaMap", true);
            } else {
                acColorMatrix = VivoLcmUtils.getLcmConfigTable(path, "ColorMatrixAlphaMap", true);
            }
            if (acColorMatrix != null && acColorMatrix.length() > 0) {
                for (int i = 0; i < acColorMatrix.length(); i++) {
                    try {
                        this.mColorMatrixAlphaMap.add(Double.valueOf(acColorMatrix.getString(i)));
                    } catch (JSONException e) {
                        VSlog.e(this.TAG, "Failed to parse conf file,got exception:" + e);
                    }
                }
                int i2 = acColorMatrix.length();
                this.VIVO_MARTRIX_BOUND_LIGHT = i2 - 1;
                if (this.mLevel == 401) {
                    VSlog.d(this.TAG, "Use LcmLightMatrix DCDimmingAlphaMap, VIVO_MARTRIX_BOUND_LIGHT=" + this.VIVO_MARTRIX_BOUND_LIGHT);
                } else {
                    VSlog.d(this.TAG, "Use LcmLightMatrix ColorMatrixAlphaMap, VIVO_MARTRIX_BOUND_LIGHT=" + this.VIVO_MARTRIX_BOUND_LIGHT);
                }
                setLightBoundForSf();
                return;
            }
        }
        useDefaultColorMatrixAlphaMap();
        setLightBoundForSf();
    }

    private void dumpInternal(PrintWriter pw) {
        if (this.mLevel == 401) {
            pw.println("********************* DC LIGHT MATRIX *********************");
        } else {
            pw.println("********************* NORMAL LIGHT MATRIX *********************");
        }
        pw.println("    level: " + this.mLevel);
        pw.println("    brightness: " + getBrightness());
        pw.println("    user id:" + getUserHandle());
        pw.println("    feature enabled: " + isFeatureEnable());
        pw.println("    light bound: " + getLightBound());
        pw.println("    debug mode: " + getLmDebug());
        float[] curMatrix = getRawMatrix();
        pw.println("    color matirx: " + curMatrix[0] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + curMatrix[5] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + curMatrix[10]);
    }

    private float getFactorOfBrightness(int brightness) {
        synchronized (this.mLock) {
            if (brightness <= this.VIVO_MARTRIX_BOUND_LIGHT && brightness > 0) {
                double factor = this.mColorMatrixAlphaMap.get(brightness).doubleValue();
                return (float) factor;
            }
            return 1.0f;
        }
    }

    private void updateColorMatrix(int brightness) {
        setMatrix(brightness);
    }

    private void applyColorMatrix(boolean bAnimated) {
        int i;
        int i2;
        VSlog.d(this.TAG, "applyColorMatrix bAnimated=" + bAnimated);
        setData(getBrightness());
        if (this.mColorDisplayService == null) {
            return;
        }
        if (this.mLevel == 401) {
            Handler handler = this.mColorDisplayService.mHandler;
            if (bAnimated) {
                i2 = 24;
            } else {
                i2 = 23;
            }
            handler.sendEmptyMessage(i2);
            return;
        }
        Handler handler2 = this.mColorDisplayService.mHandler;
        if (bAnimated) {
            i = 21;
        } else {
            i = 20;
        }
        handler2.sendEmptyMessage(i);
    }

    private boolean isNeedDimming(int lastBrightness, int brightness) throws NumberFormatException {
        if (lastBrightness == 0 && brightness > 0) {
            VSlog.d(this.TAG, "isNeedDimming from " + lastBrightness + " to " + brightness);
            return false;
        }
        if (lastBrightness > 0 && brightness == 0) {
            VSlog.d(this.TAG, "isNeedDimming from " + lastBrightness + " to " + brightness);
            return false;
        }
        if (brightness == lastBrightness) {
            VSlog.d(this.TAG, "isNeedDimming from " + lastBrightness + " to " + brightness);
            return false;
        }
        boolean bUdHbmStatus = getUdHbmStatus();
        boolean bHbmNode = getUdHbmNode();
        VSlog.d(this.TAG, "onBrightnessChanged bUdHbmStatus=" + bUdHbmStatus + " bHbmNode=" + bHbmNode);
        return (bUdHbmStatus || bHbmNode) ? false : true;
    }

    private boolean getUdHbmStatus() {
        IBinder flinger = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            Parcel reply = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            try {
                flinger.transact(LcmContext.SURFACE_FLINGER_TRANSACTION_GET_UD_HBM_STATUS, data, reply, 0);
                return reply.readBoolean();
            } catch (Exception e) {
                VSlog.e(this.TAG, "Failed to set eye color transform");
            } finally {
                data.recycle();
                reply.recycle();
            }
        }
        return false;
    }

    private boolean getUdHbmNode() throws NumberFormatException {
        int oled_hbm;
        String oled_hbm_str = VivoLcmUtils.readKernelNode(LcmContext.LCM_OLED_HBM_FRONT);
        int iLen = 0;
        if (oled_hbm_str != null) {
            oled_hbm_str = oled_hbm_str.replace("\n", "");
            iLen = oled_hbm_str.length() <= 4 ? oled_hbm_str.length() : 4;
        }
        if (oled_hbm_str != null) {
            try {
                oled_hbm = Integer.parseInt(oled_hbm_str.substring(0, iLen), 16);
            } catch (NumberFormatException e) {
                e.printStackTrace();
                return false;
            }
        } else {
            oled_hbm = 0;
        }
        if (oled_hbm == 0 || oled_hbm == 5 || oled_hbm == 7 || oled_hbm == 8) {
            return false;
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setColorMatrixInternal(int enable, int brightness, int flag, float[] m) {
        IBinder flinger = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            if (m != null) {
                data.writeInt(0);
                data.writeInt(this.mLevel);
                data.writeInt(-1);
                data.writeInt(enable);
                data.writeInt(brightness);
                data.writeInt(flag);
                for (int i = 0; i < 16; i++) {
                    data.writeFloat(m[i]);
                }
            } else {
                data.writeInt(0);
            }
            try {
                try {
                    flinger.transact(LcmContext.SURFACE_FLINGER_TRANSACTION_SET_LIGHT_COLOR_MATRIX, data, null, 0);
                } catch (Exception e) {
                    VSlog.e(this.TAG, "Failed to set eye color transform");
                }
            } finally {
                data.recycle();
            }
        }
    }

    private class EndAniPowerOff implements IEndAniCallBack {
        private EndAniPowerOff() {
        }

        @Override // com.android.server.display.brightness.dc.LightColorMatrix.IEndAniCallBack
        public void run(int brightness) {
            boolean activated = LightColorMatrix.this.isActivatedLock();
            if (activated) {
                VSlog.d(LightColorMatrix.this.TAG, "force disable lm");
                float[] curMatrix = new float[16];
                System.arraycopy(LightColorMatrix.this.getRawMatrix(), 0, curMatrix, 0, 16);
                LightColorMatrix.this.setColorMatrixInternal(0, brightness, 1, curMatrix);
                LightColorMatrix.this.setActivated(false, brightness);
                LightColorMatrix.this.updateDtmColorMatrix();
            }
        }
    }

    private class EndAniPowerOn implements IEndAniCallBack {
        private EndAniPowerOn() {
        }

        @Override // com.android.server.display.brightness.dc.LightColorMatrix.IEndAniCallBack
        public void run(int brightness) {
            if (brightness == 0) {
                VSlog.e(LightColorMatrix.this.TAG, "EndAniPowerOn: brightness 0 is error");
                return;
            }
            boolean activated = LightColorMatrix.this.isActivatedLock();
            if (!activated) {
                VSlog.d(LightColorMatrix.this.TAG, "force enable lm");
                LightColorMatrix.this.setActivated(true, brightness);
                LightColorMatrix.this.updateDtmColorMatrix();
                float[] curMatrix = new float[16];
                System.arraycopy(LightColorMatrix.this.getRawMatrix(), 0, curMatrix, 0, 16);
                LightColorMatrix.this.setColorMatrixInternal(1, brightness, 5, curMatrix);
            }
        }
    }

    private void endLmAnimator(final IEndAniCallBack endAniCallBack, final int brightness) {
        if (this.mColorDisplayService != null && Looper.myLooper() != this.mColorDisplayService.mHandler.getLooper()) {
            this.mColorDisplayService.mHandler.post(new Runnable() { // from class: com.android.server.display.brightness.dc.LightColorMatrix.2
                @Override // java.lang.Runnable
                public void run() {
                    VSlog.d(LightColorMatrix.this.TAG, "endAnimator in other thread brightness=" + brightness);
                    LightColorMatrix.this.endAnimator();
                    if (endAniCallBack != null) {
                        endAniCallBack.run(brightness);
                    }
                }
            });
            return;
        }
        VSlog.d(this.TAG, "endAnimator in display service thread brightness=" + brightness);
        endAnimator();
        if (endAniCallBack != null) {
            endAniCallBack.run(brightness);
        }
    }

    private void setLightBound() throws NumberFormatException {
        String dc_dimming_str = VivoLcmUtils.readKernelNode(LcmContext.DC_DIMMING_PATH);
        int iLen = 0;
        if (dc_dimming_str != null) {
            dc_dimming_str = dc_dimming_str.replace("\n", "");
            iLen = dc_dimming_str.length() <= 4 ? dc_dimming_str.length() : 4;
        }
        VSlog.d(this.TAG, "setLightBound: real brightness=" + getBrightness() + " dc_dimming_str=" + dc_dimming_str);
        int dc_diming = 0;
        if (dc_dimming_str != null) {
            try {
                dc_diming = Integer.parseInt(dc_dimming_str.substring(0, iLen), 16);
            } catch (NumberFormatException e) {
                e.printStackTrace();
                return;
            }
        }
        if (dc_diming != this.VIVO_MARTRIX_BOUND_LIGHT && getBrightness() <= this.VIVO_MARTRIX_BOUND_LIGHT) {
            VivoLcmUtils.writeKernelNode(LcmContext.DC_DIMMING_PATH, Integer.toString(this.VIVO_MARTRIX_BOUND_LIGHT));
            VSlog.d(this.TAG, "set dcdiming=" + this.VIVO_MARTRIX_BOUND_LIGHT);
        }
    }

    private void clearLightBound() throws NumberFormatException {
        int dc_diming;
        String dc_dimming_str = VivoLcmUtils.readKernelNode(LcmContext.DC_DIMMING_PATH);
        int iLen = 0;
        if (dc_dimming_str != null) {
            dc_dimming_str = dc_dimming_str.replace("\n", "");
            iLen = dc_dimming_str.length() <= 4 ? dc_dimming_str.length() : 4;
        }
        VSlog.d(this.TAG, "clearLightBound: dc_dimming_str=" + dc_dimming_str);
        if (dc_dimming_str != null) {
            try {
                dc_diming = Integer.parseInt(dc_dimming_str.substring(0, iLen), 16);
            } catch (NumberFormatException e) {
                e.printStackTrace();
                return;
            }
        } else {
            dc_diming = 0;
        }
        if (dc_diming != 0) {
            VivoLcmUtils.writeKernelNode(LcmContext.DC_DIMMING_PATH, Integer.toString(0));
            VSlog.d(this.TAG, "set dcdiming =0");
        }
    }

    private boolean hasLightBound() throws NumberFormatException {
        int dc_diming;
        String dc_dimming_str = VivoLcmUtils.readKernelNode(LcmContext.DC_DIMMING_PATH);
        int iLen = 0;
        if (dc_dimming_str != null) {
            dc_dimming_str = dc_dimming_str.replace("\n", "");
            iLen = dc_dimming_str.length() <= 4 ? dc_dimming_str.length() : 4;
        }
        VSlog.d(this.TAG, "hasLightBound: dc_dimming_str=" + dc_dimming_str);
        if (dc_dimming_str != null) {
            try {
                dc_diming = Integer.parseInt(dc_dimming_str.substring(0, iLen), 16);
            } catch (NumberFormatException e) {
                e.printStackTrace();
            }
        } else {
            dc_diming = 0;
        }
        if (dc_diming == 0) {
            return false;
        }
        return true;
    }

    private void setLightBoundForSf() {
        IBinder flinger = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            data.writeInt(this.mLevel);
            data.writeInt(this.VIVO_MARTRIX_BOUND_LIGHT);
            try {
                try {
                    flinger.transact(LcmContext.SURFACE_FLINGER_TRANSACTION_SET_LIGHT_BOUND, data, null, 0);
                } catch (Exception e) {
                    VSlog.e(this.TAG, "Failed to set setLightBoundForSf");
                }
            } finally {
                data.recycle();
            }
        }
    }

    private void useDefaultColorMatrixAlphaMap() {
        Double dValueOf = Double.valueOf(0.0d);
        Double dValueOf2 = Double.valueOf(0.35d);
        Double dValueOf3 = Double.valueOf(0.354d);
        Double dValueOf4 = Double.valueOf(0.359d);
        Double dValueOf5 = Double.valueOf(0.364d);
        Double dValueOf6 = Double.valueOf(0.369d);
        Double dValueOf7 = Double.valueOf(0.374d);
        Double dValueOf8 = Double.valueOf(0.378d);
        Double dValueOf9 = Double.valueOf(0.381d);
        Double dValueOf10 = Double.valueOf(0.385d);
        Double dValueOf11 = Double.valueOf(0.386d);
        Double dValueOf12 = Double.valueOf(0.387d);
        Double dValueOf13 = Double.valueOf(0.388d);
        Double dValueOf14 = Double.valueOf(0.389d);
        Double dValueOf15 = Double.valueOf(0.39d);
        Double dValueOf16 = Double.valueOf(0.391d);
        Double dValueOf17 = Double.valueOf(0.392d);
        Double dValueOf18 = Double.valueOf(0.393d);
        Double dValueOf19 = Double.valueOf(0.394d);
        Double dValueOf20 = Double.valueOf(0.395d);
        Double dValueOf21 = Double.valueOf(0.396d);
        Double dValueOf22 = Double.valueOf(0.397d);
        Double dValueOf23 = Double.valueOf(0.398d);
        Double dValueOf24 = Double.valueOf(0.399d);
        Double dValueOf25 = Double.valueOf(0.4d);
        Double dValueOf26 = Double.valueOf(0.401d);
        Double dValueOf27 = Double.valueOf(0.403d);
        Double dValueOf28 = Double.valueOf(0.405d);
        Double dValueOf29 = Double.valueOf(0.407d);
        Double dValueOf30 = Double.valueOf(0.409d);
        Double dValueOf31 = Double.valueOf(0.411d);
        Double dValueOf32 = Double.valueOf(0.413d);
        Double dValueOf33 = Double.valueOf(0.415d);
        Double dValueOf34 = Double.valueOf(0.417d);
        Double dValueOf35 = Double.valueOf(0.419d);
        Double dValueOf36 = Double.valueOf(0.421d);
        Double dValueOf37 = Double.valueOf(0.423d);
        Double dValueOf38 = Double.valueOf(0.425d);
        Double dValueOf39 = Double.valueOf(0.427d);
        Double dValueOf40 = Double.valueOf(0.429d);
        Double dValueOf41 = Double.valueOf(0.431d);
        Double dValueOf42 = Double.valueOf(0.433d);
        Double dValueOf43 = Double.valueOf(0.435d);
        Double dValueOf44 = Double.valueOf(0.437d);
        Double dValueOf45 = Double.valueOf(0.439d);
        Double dValueOf46 = Double.valueOf(0.441d);
        Double dValueOf47 = Double.valueOf(0.443d);
        Double dValueOf48 = Double.valueOf(0.445d);
        Double dValueOf49 = Double.valueOf(0.447d);
        Double dValueOf50 = Double.valueOf(0.449d);
        Double dValueOf51 = Double.valueOf(0.451d);
        Double dValueOf52 = Double.valueOf(0.453d);
        Double dValueOf53 = Double.valueOf(0.455d);
        Double dValueOf54 = Double.valueOf(0.457d);
        Double dValueOf55 = Double.valueOf(0.459d);
        Double dValueOf56 = Double.valueOf(0.461d);
        Double dValueOf57 = Double.valueOf(0.463d);
        Double dValueOf58 = Double.valueOf(0.465d);
        Double dValueOf59 = Double.valueOf(0.467d);
        Double dValueOf60 = Double.valueOf(0.469d);
        Double dValueOf61 = Double.valueOf(0.471d);
        Double dValueOf62 = Double.valueOf(0.473d);
        Double dValueOf63 = Double.valueOf(0.475d);
        Double dValueOf64 = Double.valueOf(0.477d);
        Double dValueOf65 = Double.valueOf(0.479d);
        Double dValueOf66 = Double.valueOf(0.481d);
        Double dValueOf67 = Double.valueOf(0.483d);
        Double dValueOf68 = Double.valueOf(0.485d);
        Double dValueOf69 = Double.valueOf(0.487d);
        Double dValueOf70 = Double.valueOf(0.489d);
        Double dValueOf71 = Double.valueOf(0.491d);
        Double dValueOf72 = Double.valueOf(0.493d);
        Double dValueOf73 = Double.valueOf(0.495d);
        Double dValueOf74 = Double.valueOf(0.497d);
        Double dValueOf75 = Double.valueOf(0.499d);
        Double dValueOf76 = Double.valueOf(0.501d);
        Double dValueOf77 = Double.valueOf(0.503d);
        Double dValueOf78 = Double.valueOf(0.505d);
        Double dValueOf79 = Double.valueOf(0.507d);
        Double dValueOf80 = Double.valueOf(0.509d);
        Double dValueOf81 = Double.valueOf(0.511d);
        Double dValueOf82 = Double.valueOf(0.513d);
        Double dValueOf83 = Double.valueOf(0.515d);
        Double dValueOf84 = Double.valueOf(0.517d);
        Double dValueOf85 = Double.valueOf(0.519d);
        Double dValueOf86 = Double.valueOf(0.521d);
        Double dValueOf87 = Double.valueOf(0.523d);
        Double dValueOf88 = Double.valueOf(0.525d);
        Double dValueOf89 = Double.valueOf(0.526d);
        Double dValueOf90 = Double.valueOf(0.527d);
        Double dValueOf91 = Double.valueOf(0.528d);
        Double dValueOf92 = Double.valueOf(0.529d);
        Double dValueOf93 = Double.valueOf(0.53d);
        Double dValueOf94 = Double.valueOf(0.532d);
        Double dValueOf95 = Double.valueOf(0.537d);
        Double dValueOf96 = Double.valueOf(0.542d);
        Double dValueOf97 = Double.valueOf(0.547d);
        Double dValueOf98 = Double.valueOf(0.552d);
        Double dValueOf99 = Double.valueOf(0.557d);
        Double dValueOf100 = Double.valueOf(0.562d);
        Double dValueOf101 = Double.valueOf(0.567d);
        Double dValueOf102 = Double.valueOf(0.572d);
        Double dValueOf103 = Double.valueOf(0.577d);
        Double dValueOf104 = Double.valueOf(0.582d);
        Double dValueOf105 = Double.valueOf(0.587d);
        Double dValueOf106 = Double.valueOf(0.592d);
        Double dValueOf107 = Double.valueOf(0.597d);
        Double dValueOf108 = Double.valueOf(0.602d);
        Double dValueOf109 = Double.valueOf(0.607d);
        Double dValueOf110 = Double.valueOf(0.612d);
        Double dValueOf111 = Double.valueOf(0.617d);
        Double dValueOf112 = Double.valueOf(0.622d);
        Double dValueOf113 = Double.valueOf(0.627d);
        Double dValueOf114 = Double.valueOf(0.632d);
        Double dValueOf115 = Double.valueOf(0.637d);
        Double dValueOf116 = Double.valueOf(0.641d);
        Double dValueOf117 = Double.valueOf(0.645d);
        Double dValueOf118 = Double.valueOf(0.649d);
        Double dValueOf119 = Double.valueOf(0.653d);
        Double dValueOf120 = Double.valueOf(0.657d);
        Double dValueOf121 = Double.valueOf(0.661d);
        Double dValueOf122 = Double.valueOf(0.665d);
        Double dValueOf123 = Double.valueOf(0.669d);
        Double dValueOf124 = Double.valueOf(0.673d);
        Double dValueOf125 = Double.valueOf(0.677d);
        Double dValueOf126 = Double.valueOf(0.681d);
        Double dValueOf127 = Double.valueOf(0.685d);
        Double dValueOf128 = Double.valueOf(0.689d);
        Double dValueOf129 = Double.valueOf(0.693d);
        Double dValueOf130 = Double.valueOf(0.697d);
        Double dValueOf131 = Double.valueOf(0.701d);
        Double dValueOf132 = Double.valueOf(0.703d);
        Double dValueOf133 = Double.valueOf(0.705d);
        Double dValueOf134 = Double.valueOf(0.707d);
        Double dValueOf135 = Double.valueOf(0.709d);
        Double dValueOf136 = Double.valueOf(0.711d);
        Double dValueOf137 = Double.valueOf(0.713d);
        Double dValueOf138 = Double.valueOf(0.718d);
        Double dValueOf139 = Double.valueOf(0.723d);
        Double dValueOf140 = Double.valueOf(0.728d);
        Double dValueOf141 = Double.valueOf(0.733d);
        Double dValueOf142 = Double.valueOf(0.738d);
        Double dValueOf143 = Double.valueOf(0.743d);
        Double dValueOf144 = Double.valueOf(0.748d);
        Double dValueOf145 = Double.valueOf(0.753d);
        Double dValueOf146 = Double.valueOf(0.758d);
        Double dValueOf147 = Double.valueOf(0.763d);
        Double dValueOf148 = Double.valueOf(0.768d);
        Double dValueOf149 = Double.valueOf(0.773d);
        Double dValueOf150 = Double.valueOf(0.778d);
        Double dValueOf151 = Double.valueOf(0.784d);
        Double dValueOf152 = Double.valueOf(0.79d);
        Double dValueOf153 = Double.valueOf(0.796d);
        Double dValueOf154 = Double.valueOf(0.802d);
        Double dValueOf155 = Double.valueOf(0.808d);
        Double dValueOf156 = Double.valueOf(0.814d);
        Double dValueOf157 = Double.valueOf(0.82d);
        Double dValueOf158 = Double.valueOf(0.826d);
        Double dValueOf159 = Double.valueOf(0.832d);
        Double dValueOf160 = Double.valueOf(0.838d);
        Double dValueOf161 = Double.valueOf(0.844d);
        Double dValueOf162 = Double.valueOf(0.85d);
        Double dValueOf163 = Double.valueOf(0.855d);
        Double dValueOf164 = Double.valueOf(0.86d);
        Double dValueOf165 = Double.valueOf(0.865d);
        Double dValueOf166 = Double.valueOf(0.87d);
        Double dValueOf167 = Double.valueOf(0.875d);
        Double dValueOf168 = Double.valueOf(0.88d);
        Double dValueOf169 = Double.valueOf(0.885d);
        Double dValueOf170 = Double.valueOf(0.89d);
        Double dValueOf171 = Double.valueOf(0.895d);
        Double dValueOf172 = Double.valueOf(0.9d);
        Double dValueOf173 = Double.valueOf(0.905d);
        Double dValueOf174 = Double.valueOf(0.91d);
        Double dValueOf175 = Double.valueOf(0.915d);
        Double dValueOf176 = Double.valueOf(0.92d);
        Double dValueOf177 = Double.valueOf(0.925d);
        Double dValueOf178 = Double.valueOf(0.93d);
        Double dValueOf179 = Double.valueOf(0.935d);
        Double dValueOf180 = Double.valueOf(0.94d);
        Double dValueOf181 = Double.valueOf(0.945d);
        Double dValueOf182 = Double.valueOf(0.95d);
        Double dValueOf183 = Double.valueOf(0.955d);
        Double dValueOf184 = Double.valueOf(0.96d);
        Double dValueOf185 = Double.valueOf(0.965d);
        Double dValueOf186 = Double.valueOf(0.97d);
        Double dValueOf187 = Double.valueOf(0.975d);
        Double dValueOf188 = Double.valueOf(0.98d);
        Double dValueOf189 = Double.valueOf(0.985d);
        Double dValueOf190 = Double.valueOf(0.99d);
        Double dValueOf191 = Double.valueOf(0.995d);
        Double dValueOf192 = Double.valueOf(1.0d);
        Double[] acColorMatrixAlphaMap = {dValueOf, dValueOf2, dValueOf2, dValueOf2, dValueOf2, dValueOf2, dValueOf2, dValueOf2, dValueOf2, dValueOf2, dValueOf2, dValueOf3, dValueOf4, dValueOf5, dValueOf6, dValueOf7, dValueOf8, dValueOf9, dValueOf10, dValueOf11, dValueOf12, dValueOf13, dValueOf14, dValueOf15, dValueOf16, dValueOf17, dValueOf18, dValueOf19, dValueOf20, dValueOf21, dValueOf22, dValueOf23, dValueOf24, dValueOf25, dValueOf26, dValueOf27, dValueOf28, dValueOf29, dValueOf30, dValueOf31, dValueOf32, dValueOf33, dValueOf34, dValueOf35, dValueOf36, dValueOf37, dValueOf38, dValueOf39, dValueOf40, dValueOf41, dValueOf42, dValueOf43, dValueOf44, dValueOf45, dValueOf46, dValueOf47, dValueOf48, dValueOf49, dValueOf50, dValueOf51, dValueOf52, dValueOf53, dValueOf54, dValueOf55, dValueOf56, dValueOf57, dValueOf58, dValueOf59, dValueOf60, dValueOf61, dValueOf62, dValueOf63, dValueOf64, dValueOf65, dValueOf66, dValueOf67, dValueOf68, dValueOf69, dValueOf70, dValueOf71, dValueOf72, dValueOf73, dValueOf74, dValueOf75, dValueOf76, dValueOf77, dValueOf78, dValueOf79, dValueOf80, dValueOf81, dValueOf82, dValueOf83, dValueOf84, dValueOf85, dValueOf86, dValueOf87, dValueOf88, dValueOf89, dValueOf90, dValueOf91, dValueOf92, dValueOf93, dValueOf94, dValueOf95, dValueOf96, dValueOf97, dValueOf98, dValueOf99, dValueOf100, dValueOf101, dValueOf102, dValueOf103, dValueOf104, dValueOf105, dValueOf106, dValueOf107, dValueOf108, dValueOf109, dValueOf110, dValueOf111, dValueOf112, dValueOf113, dValueOf114, dValueOf115, dValueOf116, dValueOf117, dValueOf118, dValueOf119, dValueOf120, dValueOf121, dValueOf122, dValueOf123, dValueOf124, dValueOf125, dValueOf126, dValueOf127, dValueOf128, dValueOf129, dValueOf130, dValueOf131, dValueOf132, dValueOf133, dValueOf134, dValueOf135, dValueOf136, dValueOf137, dValueOf138, dValueOf139, dValueOf140, dValueOf141, dValueOf142, dValueOf143, dValueOf144, dValueOf145, dValueOf146, dValueOf147, dValueOf148, dValueOf149, dValueOf150, dValueOf151, dValueOf152, dValueOf153, dValueOf154, dValueOf155, dValueOf156, dValueOf157, dValueOf158, dValueOf159, dValueOf160, dValueOf161, dValueOf162, dValueOf162, dValueOf163, dValueOf164, dValueOf165, dValueOf166, dValueOf167, dValueOf168, dValueOf169, dValueOf170, dValueOf171, dValueOf172, dValueOf173, dValueOf174, dValueOf175, dValueOf176, dValueOf177, dValueOf177, dValueOf178, dValueOf179, dValueOf180, dValueOf181, dValueOf182, dValueOf183, dValueOf184, dValueOf185, dValueOf186, dValueOf187, dValueOf188, dValueOf189, dValueOf190, dValueOf191, dValueOf192, dValueOf192, dValueOf192, dValueOf192, dValueOf192, dValueOf192, dValueOf192};
        this.mColorMatrixAlphaMap = new Vector<>(Arrays.asList(acColorMatrixAlphaMap));
        this.VIVO_MARTRIX_BOUND_LIGHT = 208;
        VSlog.d(this.TAG, "Use default ColorMatrixAlphaMap, VIVO_MARTRIX_BOUND_LIGHT=" + this.VIVO_MARTRIX_BOUND_LIGHT);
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

    public void setLmDebug(boolean bLmDebug) {
        synchronized (this.mLock) {
            VSlog.d(this.TAG, "set bLmDebug=" + bLmDebug);
            this.mLmDebug = bLmDebug;
        }
    }

    private boolean getLmDebug() {
        boolean z;
        synchronized (this.mLock) {
            z = this.mLmDebug;
        }
        return z;
    }
}
