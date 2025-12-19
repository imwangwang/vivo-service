package com.android.server.display.brightness.dc;

import android.content.Context;
import android.opengl.Matrix;
import android.os.Handler;
import android.provider.Settings;
import com.android.server.display.color.ColorDisplayService;
import com.android.server.display.color.TintController;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.vivo.services.rms.ProcessList;
import java.util.Vector;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class LcdLightColorMatrix extends TintController {
    private static final String LCM_LCDCONFIG_FILE = "LcdConfig.json";
    private static final int NOT_SET = -1;
    private static String TAG = "VivoLcdLightColorMatrix";
    private static volatile LcdLightColorMatrix mLcdLightColorMatrix = null;
    private ColorDisplayService mColorDisplayService;
    private String mLcmId;
    private int mLevel;
    private String mPanelName;
    private Vector<Double> mColorMatrixAlphaMap = new Vector<>(0);
    private Vector<Double> mColorMatrixAlphaMapManagedMode = new Vector<>(0);
    private Boolean mUseManagedModeMap = false;
    private Object mLock = new Object();
    private final float[] mMatrix = new float[16];
    private int mCurBrightness = -1;
    private int mCurrentUser = ProcessList.INVALID_ADJ;
    private boolean mInversionColor = false;
    public int VIVO_MARTRIX_BOUND_LIGHT = 0;
    private int mMinBrightness = 0;

    private LcdLightColorMatrix(int level, ColorDisplayService colorDisplayService) throws JSONException {
        this.mLevel = 0;
        this.mLcmId = "";
        this.mPanelName = "unknown";
        this.mLevel = level;
        this.mColorDisplayService = colorDisplayService;
        Matrix.setIdentityM(this.mMatrix, 0);
        String lcmid = VivoLcmUtils.readKernelNode(LcmContext.LCM_ID_PATH);
        if (lcmid != null) {
            this.mLcmId = lcmid.substring(0, 10 >= lcmid.length() ? lcmid.length() : 10);
        }
        String panelName = VivoLcmUtils.getLcmPanelName();
        if (panelName != null) {
            this.mPanelName = panelName;
        }
        if (VivoLcmUtils.isOdmSupport(LCM_LCDCONFIG_FILE)) {
            parseConfigAlphaJsonForLcdOdm(VivoLcmUtils.readJsonByLcmCtl("/odm/etc/LcmConfig/LcdConfig.json"));
        } else {
            parseConfigAlphaJsonForLcd(VivoLcmUtils.readJson(LcmContext.LCD_CONFIG_PATH));
        }
    }

    public static LcdLightColorMatrix getInstance(int level, ColorDisplayService colorDisplayService) {
        if (mLcdLightColorMatrix == null) {
            synchronized (LcdLightColorMatrix.class) {
                if (mLcdLightColorMatrix == null) {
                    mLcdLightColorMatrix = new LcdLightColorMatrix(level, colorDisplayService);
                }
            }
        }
        if (mLcdLightColorMatrix == null) {
            VSlog.e(TAG, "getInstance mLcdLightColorMatrix is null");
        }
        return mLcdLightColorMatrix;
    }

    public void onStartUser(int userHandle) {
        VSlog.d(TAG, "onStartUser: userHandle=" + userHandle);
        setUserHandle(userHandle);
    }

    public void onSetUser(int userHandle) {
        VSlog.d(TAG, "onSetUser: userHandle=" + userHandle);
        setUserHandle(userHandle);
    }

    public void setUp(Context context, boolean needsLinear) {
        boolean inversion = Settings.Secure.getIntForUser(context.getContentResolver(), "accessibility_display_inversion_enabled", 0, getUserHandle()) != 0;
        onInversionColorChanged(inversion);
    }

    public void tearDown() {
    }

    public void onBrightnessChanged(int display, int brightness) {
        boolean bAnimated = true;
        int lastBrightness = this.mCurBrightness;
        boolean preActivated = isActivated();
        if (this.mCurBrightness == brightness) {
            VSlog.d(TAG, "onBrightnessChangedForLcd ignore same brightness " + this.mCurBrightness);
            return;
        }
        this.mCurBrightness = brightness;
        if (brightness <= 0) {
            return;
        }
        synchronized (this.mLock) {
            if (this.mInversionColor) {
                return;
            }
            if (brightness == 0 || lastBrightness == 0) {
                bAnimated = false;
            }
            VSlog.d(TAG, "onBrightnessChangedForLcd brightness=" + brightness + "bAnimated=" + bAnimated);
            float factor = getFactorOfBrightness(brightness);
            if (brightness > this.VIVO_MARTRIX_BOUND_LIGHT || factor == 1.0d) {
                if (isActivated()) {
                    setActivated(false);
                    applyColorMatrix(bAnimated);
                    clearLightBound();
                }
            } else {
                if (!isActivated()) {
                    setActivated(true);
                    setLightBound();
                } else {
                    setMatrix(brightness);
                }
                applyColorMatrix(bAnimated);
            }
            if (LcmFeature.mLcdLmBsDelay > 0 || LcmFeature.mLmBsDelay > 0) {
                int delay = LcmFeature.mLcdLmBsDelay > LcmFeature.mLmBsDelay ? LcmFeature.mLcdLmBsDelay : LcmFeature.mLmBsDelay;
                if (!preActivated && isActivated() && !bAnimated) {
                    try {
                        VSlog.d(TAG, "onBrightnessChanged sleep " + delay);
                        Thread.sleep(delay);
                    } catch (InterruptedException e) {
                        VivoLcmUtils.printStackTrace(e);
                    }
                }
            }
        }
    }

    public float[] getMatrix() {
        float[] fArr;
        synchronized (this.mLock) {
            VSlog.d(TAG, "getMatrix isActivated=" + isActivated() + " brightnessMatrix R=" + this.mMatrix[0] + " G=" + this.mMatrix[5] + " B=" + this.mMatrix[10]);
            fArr = this.mMatrix;
        }
        return fArr;
    }

    public void setMatrix(int cct) {
        synchronized (this.mLock) {
            setMatrixNoLock(cct);
        }
    }

    public void setMatrixNoLock(int cct) {
        if (this.mMatrix.length != 16) {
            VSlog.d(TAG, "The display transformation matrix must be 4x4");
            return;
        }
        Matrix.setIdentityM(this.mMatrix, 0);
        double factor = getFactorOfBrightness(cct);
        this.mMatrix[0] = (float) factor;
        this.mMatrix[5] = (float) factor;
        this.mMatrix[10] = (float) factor;
        VSlog.d(TAG, "setMatrix brightnessMatrix R=" + this.mMatrix[0] + " G=" + this.mMatrix[5] + " B=" + this.mMatrix[10]);
    }

    public int getLevel() {
        return this.mLevel;
    }

    public boolean isAvailable(Context context) {
        return true;
    }

    public void setActivated(Boolean activated) {
        setActivated(activated, getBrightness());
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
                VSlog.d(TAG, activated.booleanValue() ? "Turning on light martrix " : "Turning off light martrix ");
                if (activated.booleanValue()) {
                    setMatrixNoLock(brightness);
                } else {
                    Matrix.setIdentityM(this.mMatrix, 0);
                }
                VSlog.d(TAG, "setActivated brightnessMatrix R=" + this.mMatrix[0] + " G=" + this.mMatrix[5] + " B=" + this.mMatrix[10]);
            }
        }
    }

    public void onInversionColorChanged(boolean inversion) {
        if (inversion) {
            synchronized (this.mLock) {
                this.mInversionColor = true;
            }
            if (isActivated()) {
                setActivated(false);
                applyColorMatrix(false);
                clearLightBound();
                return;
            }
            return;
        }
        synchronized (this.mLock) {
            this.mInversionColor = false;
        }
        if (!isActivated() && this.mCurBrightness < this.VIVO_MARTRIX_BOUND_LIGHT) {
            setActivated(true);
            applyColorMatrix(false);
            setLightBound();
        }
    }

    public void onColorModeChanged(int mode) {
        if (this.mUseManagedModeMap.booleanValue() && mode != 1) {
            this.mUseManagedModeMap = false;
            if (isActivated()) {
                setMatrix(this.mCurBrightness);
                applyColorMatrix(false);
                return;
            }
            return;
        }
        if (!this.mUseManagedModeMap.booleanValue() && mode == 1) {
            this.mUseManagedModeMap = true;
            if (isActivated()) {
                setMatrix(this.mCurBrightness);
                applyColorMatrix(false);
            }
        }
    }

    private boolean parseConfigAlphaJsonForLcdOdm(String JsonData) throws JSONException {
        String str;
        String str2 = "AlphaMap_ColorModeManaged";
        int i = 0;
        if (JsonData == null) {
            VSlog.e(TAG, "parseConf conf null, use default hard code conf.");
            return false;
        }
        try {
            JSONArray confList = new JSONArray(JsonData);
            Boolean.valueOf(false);
            for (int i2 = 0; i2 < confList.length(); i2++) {
                JSONObject obj = confList.getJSONObject(i2);
                if (obj == null) {
                    VSlog.e(TAG, "parseConf found empty object index=" + i2);
                } else {
                    JSONArray map = obj.getJSONArray("ColorMatrixMap");
                    int j = 0;
                    while (j < map.length()) {
                        JSONObject obj_cm = map.getJSONObject(j);
                        if (obj_cm == null) {
                            VSlog.e(TAG, "parseConf found empty object color matrix index=" + j);
                            str = str2;
                        } else if (!obj_cm.has(this.mPanelName)) {
                            VSlog.e(TAG, "parseConf missing PanelName");
                            str = str2;
                        } else {
                            JSONArray obj_lcm = obj_cm.getJSONArray(this.mPanelName);
                            if (obj_lcm == null || obj_lcm.length() < 1) {
                                str = str2;
                                VSlog.e(TAG, "parseConf found null/empty");
                            } else {
                                if (obj_lcm.length() == 1) {
                                    this.mMinBrightness = Integer.valueOf(obj_lcm.getString(i)).intValue();
                                } else {
                                    VSlog.e(TAG, "parse ColorMatrixMap lcm_id failed");
                                }
                                if (!obj_cm.has("AlphaMap")) {
                                    VSlog.e(TAG, "failed to get AlphaMap");
                                    str = str2;
                                } else {
                                    JSONArray obj_acm = obj_cm.getJSONArray("AlphaMap");
                                    JSONArray obj_acm_managed = null;
                                    if (obj_cm.has(str2)) {
                                        obj_acm_managed = obj_cm.getJSONArray(str2);
                                    }
                                    if (obj_acm_managed == null || obj_acm.length() != obj_acm_managed.length()) {
                                        str = str2;
                                        VSlog.e(TAG, "failed to get AlphaMap_ColorModeManaged");
                                        for (int k = 0; k < obj_acm.length(); k++) {
                                            this.mColorMatrixAlphaMap.add(Double.valueOf(obj_acm.getString(k)));
                                            this.mColorMatrixAlphaMapManagedMode.add(Double.valueOf(obj_acm.getString(k)));
                                        }
                                        int k2 = this.mMinBrightness;
                                        this.VIVO_MARTRIX_BOUND_LIGHT = (k2 + obj_acm.length()) - 1;
                                    } else {
                                        int k3 = 0;
                                        while (k3 < obj_acm.length()) {
                                            this.mColorMatrixAlphaMap.add(Double.valueOf(obj_acm.getString(k3)));
                                            this.mColorMatrixAlphaMapManagedMode.add(Double.valueOf(obj_acm_managed.getString(k3)));
                                            k3++;
                                            str2 = str2;
                                        }
                                        str = str2;
                                        int k22 = this.mMinBrightness;
                                        this.VIVO_MARTRIX_BOUND_LIGHT = (k22 + obj_acm.length()) - 1;
                                    }
                                }
                            }
                        }
                        j++;
                        str2 = str;
                        i = 0;
                    }
                    VSlog.d(TAG, "Use LcdConfig ,VIVO_MARTRIX_BOUND_LIGHT=" + this.VIVO_MARTRIX_BOUND_LIGHT);
                    return true;
                }
            }
        } catch (JSONException e) {
            VSlog.e(TAG, "Failed to parse conf file,got exception:" + e);
        }
        return false;
    }

    private boolean parseConfigAlphaJsonForLcd(String JsonData) throws JSONException {
        String str;
        String str2;
        String str3;
        String str4;
        String str5 = "AlphaMap_ColorModeManaged";
        String str6 = "AlphaMap";
        if (JsonData == null) {
            VSlog.e(TAG, "parseConf conf null, use default hard code conf.");
            return false;
        }
        try {
            JSONArray confList = new JSONArray(JsonData);
            Boolean getColorMatrix = false;
            String productModel = LcmProperty.getString("ro.vivo.product.model");
            String lowerProductModel = productModel.toLowerCase();
            int i = 0;
            while (i < confList.length()) {
                JSONObject obj = confList.getJSONObject(i);
                if (obj == null) {
                    VSlog.e(TAG, "parseConf found empty object index=" + i);
                    str = str5;
                    str2 = str6;
                } else if (!obj.has("project")) {
                    VSlog.e(TAG, "parseConf missing project");
                    str = str5;
                    str2 = str6;
                } else {
                    JSONArray objProjs = obj.getJSONArray("project");
                    if (objProjs == null || objProjs.length() < 1) {
                        str = str5;
                        str2 = str6;
                        VSlog.e(TAG, "parseConf found null/empty project");
                    } else {
                        for (int j = 0; j < objProjs.length(); j++) {
                            VSlog.d(TAG, "project " + objProjs.getString(j));
                            if (!productModel.equals(objProjs.getString(j)) && !lowerProductModel.startsWith(objProjs.getString(j))) {
                            }
                            getColorMatrix = true;
                        }
                        if (!getColorMatrix.booleanValue()) {
                            str = str5;
                            str2 = str6;
                        } else {
                            JSONArray map = obj.getJSONArray("ColorMatrixMap");
                            int j2 = 0;
                            while (j2 < map.length()) {
                                JSONObject obj_cm = map.getJSONObject(j2);
                                if (obj_cm == null) {
                                    VSlog.e(TAG, "parseConf found empty object color matrix index=" + j2);
                                    str3 = str5;
                                    str4 = str6;
                                } else if (!obj_cm.has(this.mLcmId)) {
                                    VSlog.e(TAG, "parseConf missing LcmId");
                                    str3 = str5;
                                    str4 = str6;
                                } else {
                                    JSONArray obj_lcm = obj_cm.getJSONArray(this.mLcmId);
                                    if (obj_lcm == null || obj_lcm.length() < 1) {
                                        str3 = str5;
                                        str4 = str6;
                                        VSlog.e(TAG, "parseConf found null/empty");
                                    } else {
                                        if (obj_lcm.length() == 1) {
                                            this.mMinBrightness = Integer.valueOf(obj_lcm.getString(0)).intValue();
                                        } else {
                                            VSlog.e(TAG, "parse ColorMatrixMap lcm_id failed");
                                        }
                                        if (!obj_cm.has(str6)) {
                                            VSlog.e(TAG, "failed to get AlphaMap");
                                            str3 = str5;
                                            str4 = str6;
                                        } else {
                                            JSONArray obj_acm = obj_cm.getJSONArray(str6);
                                            JSONArray obj_acm_managed = null;
                                            if (obj_cm.has(str5)) {
                                                obj_acm_managed = obj_cm.getJSONArray(str5);
                                            }
                                            if (obj_acm_managed != null) {
                                                str3 = str5;
                                                if (obj_acm.length() != obj_acm_managed.length()) {
                                                    str4 = str6;
                                                } else {
                                                    int k = 0;
                                                    while (k < obj_acm.length()) {
                                                        this.mColorMatrixAlphaMap.add(Double.valueOf(obj_acm.getString(k)));
                                                        this.mColorMatrixAlphaMapManagedMode.add(Double.valueOf(obj_acm_managed.getString(k)));
                                                        k++;
                                                        str6 = str6;
                                                    }
                                                    str4 = str6;
                                                    int k2 = this.mMinBrightness;
                                                    this.VIVO_MARTRIX_BOUND_LIGHT = (k2 + obj_acm.length()) - 1;
                                                }
                                            } else {
                                                str3 = str5;
                                                str4 = str6;
                                            }
                                            VSlog.e(TAG, "failed to get AlphaMap_ColorModeManaged");
                                            for (int k3 = 0; k3 < obj_acm.length(); k3++) {
                                                this.mColorMatrixAlphaMap.add(Double.valueOf(obj_acm.getString(k3)));
                                                this.mColorMatrixAlphaMapManagedMode.add(Double.valueOf(obj_acm.getString(k3)));
                                            }
                                            int k22 = this.mMinBrightness;
                                            this.VIVO_MARTRIX_BOUND_LIGHT = (k22 + obj_acm.length()) - 1;
                                        }
                                    }
                                }
                                j2++;
                                str5 = str3;
                                str6 = str4;
                            }
                            VSlog.d(TAG, "Use LcdConfig ,VIVO_MARTRIX_BOUND_LIGHT=" + this.VIVO_MARTRIX_BOUND_LIGHT);
                            return true;
                        }
                    }
                }
                i++;
                str5 = str;
                str6 = str2;
            }
        } catch (JSONException e) {
            VSlog.e(TAG, "Failed to parse conf file,got exception:" + e);
        }
        return false;
    }

    public float getFactorOfBrightness(int brightness) {
        double factor;
        if (brightness > this.VIVO_MARTRIX_BOUND_LIGHT || brightness < this.mMinBrightness || brightness == 0) {
            VSlog.d(TAG, "getFactorOfBrightness out of matrix range, brightness=" + brightness + " mMinBrightness=" + this.mMinBrightness);
            return 1.0f;
        }
        if (!this.mUseManagedModeMap.booleanValue()) {
            factor = this.mColorMatrixAlphaMap.get(brightness - this.mMinBrightness).doubleValue();
        } else {
            factor = this.mColorMatrixAlphaMapManagedMode.get(brightness - this.mMinBrightness).doubleValue();
        }
        VSlog.d(TAG, "getFactorOfBrightness brightness=" + brightness + " factor=" + factor);
        return (float) factor;
    }

    private void applyColorMatrix(boolean bAnimated) {
        int i;
        VSlog.d(TAG, "applyColorMatrix bAnimated=" + bAnimated);
        setData(getBrightness());
        Handler handler = this.mColorDisplayService.mHandler;
        if (bAnimated) {
            i = 21;
        } else {
            i = 20;
        }
        handler.sendEmptyMessage(i);
    }

    private void setLightBound() throws NumberFormatException {
        String dc_dimming_str = VivoLcmUtils.readKernelNode(LcmContext.DC_DIMMING_PATH);
        int iLen = 0;
        if (dc_dimming_str != null) {
            dc_dimming_str = dc_dimming_str.replace("\n", "");
            iLen = dc_dimming_str.length() <= 4 ? dc_dimming_str.length() : 4;
        }
        VSlog.d(TAG, "setLightBound: real brightness=" + getBrightness() + " dc_dimming_str=" + dc_dimming_str);
        int dc_diming = 0;
        if (dc_dimming_str != null) {
            try {
                dc_diming = Integer.parseInt(dc_dimming_str.substring(0, iLen), 16);
            } catch (NumberFormatException e) {
                VivoLcmUtils.printStackTrace(e);
                return;
            }
        }
        if (dc_diming != this.VIVO_MARTRIX_BOUND_LIGHT && getBrightness() <= this.VIVO_MARTRIX_BOUND_LIGHT) {
            VivoLcmUtils.writeKernelNode(LcmContext.DC_DIMMING_PATH, Integer.toString(this.VIVO_MARTRIX_BOUND_LIGHT));
            VSlog.d(TAG, "set dcdiming=" + this.VIVO_MARTRIX_BOUND_LIGHT);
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
        VSlog.d(TAG, "clearLightBound: dc_dimming_str=" + dc_dimming_str);
        if (dc_dimming_str != null) {
            try {
                dc_diming = Integer.parseInt(dc_dimming_str.substring(0, iLen), 16);
            } catch (NumberFormatException e) {
                VivoLcmUtils.printStackTrace(e);
                return;
            }
        } else {
            dc_diming = 0;
        }
        if (dc_diming != 0) {
            VivoLcmUtils.writeKernelNode(LcmContext.DC_DIMMING_PATH, Integer.toString(0));
            VSlog.d(TAG, "set dcdiming =0");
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
        VSlog.d(TAG, "hasLightBound: dc_dimming_str=" + dc_dimming_str);
        if (dc_dimming_str != null) {
            try {
                dc_diming = Integer.parseInt(dc_dimming_str.substring(0, iLen), 16);
            } catch (NumberFormatException e) {
                VivoLcmUtils.printStackTrace(e);
            }
        } else {
            dc_diming = 0;
        }
        if (dc_diming == 0) {
            return false;
        }
        return true;
    }

    public void setBrightness(int brightness) {
        synchronized (this.mLock) {
            this.mCurBrightness = brightness;
        }
    }

    public int getBrightness() {
        int i;
        synchronized (this.mLock) {
            i = this.mCurBrightness;
        }
        return i;
    }

    public void setUserHandle(int userHandle) {
        synchronized (this.mLock) {
            this.mCurrentUser = userHandle;
        }
    }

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
}
