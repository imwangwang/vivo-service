package com.android.server.display.brightness;

import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.VivoLcmUtils;
import java.util.HashMap;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoHdr10PlusReMap {
    private static final String TAG = "VivoHdr10PlusReMap";
    private static final boolean DEBUG = LcmProperty.getBoolean(LcmProperty.HDR10PLUSREMAP_DEBUG, true);
    private static volatile VivoHdr10PlusReMap mHdr10PlusRemap = null;
    private static final String mProductModel = LcmProperty.getString("ro.vivo.product.model", "unkown");
    private int[] mHdrMaxLevel = {0, 0};
    private int mHdrMaxBrightness = -1;
    private double[][] mHdrCoeff = null;

    private VivoHdr10PlusReMap() throws JSONException {
        getHdrCoeef();
    }

    public static VivoHdr10PlusReMap getInstance() {
        if (mHdr10PlusRemap == null) {
            synchronized (VivoHdr10PlusReMap.class) {
                if (mHdr10PlusRemap == null) {
                    mHdr10PlusRemap = new VivoHdr10PlusReMap();
                }
            }
        }
        return mHdr10PlusRemap;
    }

    private boolean getHdrCoeef() throws JSONException {
        try {
            JSONObject configObject = VivoLcmUtils.getLcmConfigObject(LcmContext.LCM_SRE_CONFIG_PATH, true);
            if (configObject == null) {
                VSlog.e(TAG, "getLcmConfigObject found empty object");
                return false;
            }
            if (configObject.has("hdrBrightnessLimit")) {
                int hdrBrightnessLimit = configObject.getInt("hdrBrightnessLimit");
                this.mHdrMaxBrightness = hdrBrightnessLimit;
            }
            JSONArray hdrCoeffArray = configObject.getJSONArray("hdrCoeff");
            if (hdrCoeffArray != null && hdrCoeffArray.length() > 0) {
                this.mHdrMaxLevel[0] = hdrCoeffArray.length();
                this.mHdrCoeff = new double[hdrCoeffArray.length()][];
                for (int i = 0; i < hdrCoeffArray.length(); i++) {
                    JSONObject obj = hdrCoeffArray.getJSONObject(i);
                    this.mHdrCoeff[i] = new double[3];
                    if (obj != null) {
                        this.mHdrCoeff[i][0] = obj.getDouble("lowerLimit");
                        this.mHdrCoeff[i][1] = obj.getDouble("upperLimit");
                        this.mHdrCoeff[i][2] = obj.getDouble("coeffA");
                        VSlog.d(TAG, "hdrCoeff i=" + i + " lowerLimit=" + this.mHdrCoeff[i][0] + " upperLimit=" + this.mHdrCoeff[i][1] + " coeffA=" + this.mHdrCoeff[i][2]);
                    }
                }
            }
            return true;
        } catch (JSONException e) {
            VSlog.e(TAG, "Failed to parse config file, exception: " + e);
            return false;
        }
    }

    public Map<Boolean, Integer> hdrMapBrightness(int lcmBrightness) {
        double mapBrightness = lcmBrightness;
        Boolean bIsHbmBrightness = false;
        Map<Boolean, Integer> map = new HashMap<>();
        if (this.mHdrCoeff == null || this.mHdrCoeff.length < 3) {
            VSlog.e(TAG, "hdrMapBrightness fail map brightness");
            return null;
        }
        if (lcmBrightness > this.mHdrCoeff[0][0] && lcmBrightness <= this.mHdrCoeff[0][1]) {
            mapBrightness = lcmBrightness + this.mHdrCoeff[0][2];
            if (DEBUG) {
                VSlog.d(TAG, "formula1 mHdrCoeff=" + this.mHdrCoeff[0][2] + " mapBrightness=" + mapBrightness);
            }
        } else if (lcmBrightness >= this.mHdrCoeff[1][0] && lcmBrightness <= this.mHdrCoeff[1][1]) {
            mapBrightness = this.mHdrCoeff[1][2] * lcmBrightness;
            if (DEBUG) {
                VSlog.d(TAG, "formula2 mHdrCoeff=" + this.mHdrCoeff[1][2] + " mapBrightness=" + mapBrightness);
            }
        } else if (LcmProperty.mIsTft && !LcmFeature.mSupportHbmBlLvl) {
            int i = 2;
            while (true) {
                if (i >= this.mHdrCoeff.length) {
                    break;
                }
                if (lcmBrightness < this.mHdrCoeff[i][0] || lcmBrightness > this.mHdrCoeff[i][1]) {
                    i++;
                } else {
                    mapBrightness = this.mHdrCoeff[i][2];
                    if (DEBUG) {
                        VSlog.d(TAG, "formula3 mHdrCoeff=" + this.mHdrCoeff[2][2] + " map_hbm_level=" + mapBrightness);
                    }
                    bIsHbmBrightness = true;
                }
            }
        } else if (lcmBrightness >= this.mHdrCoeff[2][0] && lcmBrightness <= this.mHdrCoeff[2][1]) {
            if (this.mHdrMaxBrightness > 0) {
                double mapBrightness2 = lcmBrightness + this.mHdrCoeff[2][2];
                if (this.mHdrMaxBrightness > 0 && mapBrightness2 > this.mHdrMaxBrightness) {
                    mapBrightness = this.mHdrMaxBrightness;
                } else {
                    mapBrightness = mapBrightness2;
                }
            } else {
                double mapBrightness3 = this.mHdrCoeff[2][1] + 1.0d + (((lcmBrightness - this.mHdrCoeff[2][0]) * (this.mHdrCoeff[2][2] - this.mHdrCoeff[2][1])) / ((this.mHdrCoeff[2][1] - this.mHdrCoeff[2][0]) + 1.0d));
                if (LcmFeature.mSurpportVivoSmoothBrightness && mapBrightness3 > 16383.0d) {
                    mapBrightness3 /= 8.0d;
                }
                bIsHbmBrightness = true;
                mapBrightness = mapBrightness3;
            }
            if (DEBUG) {
                VSlog.d(TAG, "formula3 mHdrCoeff=" + this.mHdrCoeff[2][2] + " mapBrightness=" + mapBrightness);
            }
        } else {
            bIsHbmBrightness = bIsHbmBrightness;
        }
        Integer hdrBrightness = Integer.valueOf((int) mapBrightness);
        if (DEBUG) {
            if (bIsHbmBrightness.booleanValue() && LcmProperty.mIsTft && !LcmFeature.mSupportHbmBlLvl) {
                VSlog.d(TAG, "hdrMapBrightness mapHbmLevel=" + hdrBrightness + " bIsHbmBrightness=" + bIsHbmBrightness);
            } else {
                VSlog.d(TAG, "hdrMapBrightness mapBrightness=" + hdrBrightness + " bIsHbmBrightness=" + bIsHbmBrightness);
            }
        }
        map.put(bIsHbmBrightness, hdrBrightness);
        return map;
    }

    public static boolean getSupportHdrRemap() {
        return LcmFeature.mSupportHdrRemap;
    }
}
