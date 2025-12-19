package com.android.server.display.fps.ltpo;

import com.android.server.am.firewall.VivoFirewall;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.VivoLcmUtils;
import java.util.HashMap;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class RrpConfigList {
    private static final String TAG = "RrpConfigList";
    private boolean mIsRrpConfigInitSuccess;
    private HashMap<Integer, RrpPanelInfo> mRrpConfigHashMap;
    private int mRrpConfigVersion = 0;
    private static volatile RrpConfigList sRrpConfigList = null;
    private static String mProjectModel = "unknown";

    private RrpConfigList() throws JSONException {
        this.mRrpConfigHashMap = null;
        this.mIsRrpConfigInitSuccess = false;
        this.mRrpConfigHashMap = new HashMap<>();
        mProjectModel = LcmProperty.getString("ro.vivo.product.model", "unkown").toLowerCase();
        parseRrpConfigInfo();
        if (this.mRrpConfigHashMap.size() > 0) {
            this.mIsRrpConfigInitSuccess = true;
            VSlog.i(TAG, "init successfully");
        }
    }

    public static RrpConfigList getInstance() {
        if (sRrpConfigList == null) {
            sRrpConfigList = new RrpConfigList();
        }
        return sRrpConfigList;
    }

    public RrpPanelInfo getPresentPanelInfo(int displayId) {
        if (this.mRrpConfigHashMap == null) {
            VSlog.e(TAG, "rrp config map is uninitialized");
            return null;
        }
        return this.mRrpConfigHashMap.get(Integer.valueOf(displayId));
    }

    public boolean isRrpConfigInitSuccess() {
        return this.mIsRrpConfigInitSuccess;
    }

    public int getRrpConfigVersion() {
        return this.mRrpConfigVersion;
    }

    public boolean isMatchProject(JSONArray projectList) {
        try {
            String model = mProjectModel.substring(0, 6);
            for (int i = 0; i < projectList.length(); i++) {
                if (model.equals(projectList.getString(i))) {
                    return true;
                }
            }
        } catch (Exception e) {
            VSlog.d(TAG, "Failed to match project, got exception:" + e);
            VivoLcmUtils.printStackTrace(e);
        }
        return false;
    }

    private void loadPackageList(boolean isNightModeOn, JSONArray bPackageList, RrpPanelInfo bRrpPanelInfo) throws JSONException {
        JSONObject bObj;
        String str;
        String str2;
        String str3;
        String str4;
        String str5;
        String str6;
        boolean z;
        int k;
        int k2;
        int k3;
        int grayBrightnessBottom;
        int bGrayLevelTop;
        int bGrayLevelBottom;
        int bLimitGrayPercent;
        int grayBrightnessBottom2;
        String[] packages;
        String[] activityList;
        String defaultBottomFps;
        String inputMethodBottomFps;
        String str7 = "inputMethodBottomFps";
        String str8 = "limitGrayPercent";
        String str9 = VivoFirewall.TYPE_ACTIVITY;
        String str10 = "grayLevelBottom";
        String str11 = "grayLevelTop";
        int grayBrightnessTop = -1;
        int grayBrightnessBottom3 = -1;
        int k4 = 0;
        while (k4 < bPackageList.length()) {
            try {
                bObj = bPackageList.getJSONObject(k4);
                str = str7;
            } catch (JSONException e) {
                e = e;
            }
            try {
                if (bObj == null) {
                    str2 = str9;
                    VSlog.e(TAG, "rrp config object miss in package_obj(" + k4 + ")");
                    k = k4;
                    str3 = str8;
                    str4 = str10;
                    str5 = str11;
                    str6 = str;
                    k2 = grayBrightnessBottom3;
                    z = isNightModeOn;
                } else {
                    str2 = str9;
                    int grayBrightnessBottom4 = grayBrightnessBottom3;
                    if (!bObj.has("isOtherPackages") || !bObj.has("lcmBrightnessInBetter") || !bObj.has("lcmBrightnessInLess") || !bObj.has("packages") || !bObj.has("bottomFps")) {
                        str3 = str8;
                        str4 = str10;
                        str5 = str11;
                        str6 = str;
                        z = isNightModeOn;
                        k = k4;
                        k2 = grayBrightnessBottom4;
                        VSlog.e(TAG, "rrp config file with errors in package_obj(" + k + ")");
                    } else {
                        boolean bIsOtherPackages = bObj.getBoolean("isOtherPackages");
                        int bLcmBrightnessInBetter = bObj.getInt("lcmBrightnessInBetter");
                        int bLcmBrightnessInLess = bObj.getInt("lcmBrightnessInLess");
                        int bRefreshRateMode = bObj.getInt("refreshRateMode");
                        int bAppType = -1;
                        if (bObj.has("appType")) {
                            bAppType = bObj.getInt("appType");
                        }
                        if (!bObj.has(str11) || !bObj.has(str10) || !bObj.has(str8)) {
                            k3 = k4;
                            grayBrightnessBottom = grayBrightnessBottom4;
                            bGrayLevelTop = -1;
                            bGrayLevelBottom = -1;
                            bLimitGrayPercent = -1;
                        } else {
                            int bGrayLevelTop2 = bObj.getInt(str11);
                            int bGrayLevelBottom2 = bObj.getInt(str10);
                            int bLimitGrayPercent2 = bObj.getInt(str8);
                            if (grayBrightnessTop < bLcmBrightnessInBetter) {
                                grayBrightnessTop = bLcmBrightnessInBetter;
                            }
                            k3 = k4;
                            grayBrightnessBottom = grayBrightnessBottom4;
                            if (grayBrightnessBottom > bLcmBrightnessInLess || grayBrightnessBottom < 0) {
                                grayBrightnessBottom = bLcmBrightnessInLess;
                                bGrayLevelTop = bGrayLevelTop2;
                                bGrayLevelBottom = bGrayLevelBottom2;
                                bLimitGrayPercent = bLimitGrayPercent2;
                            } else {
                                bGrayLevelTop = bGrayLevelTop2;
                                bGrayLevelBottom = bGrayLevelBottom2;
                                bLimitGrayPercent = bLimitGrayPercent2;
                            }
                        }
                        if (!bObj.has("packages")) {
                            grayBrightnessBottom2 = grayBrightnessBottom;
                            str3 = str8;
                            packages = null;
                        } else {
                            JSONArray bPackagesList = bObj.getJSONArray("packages");
                            grayBrightnessBottom2 = grayBrightnessBottom;
                            int grayBrightnessBottom5 = bPackagesList.length();
                            String[] packages2 = new String[grayBrightnessBottom5];
                            if (bPackagesList.length() <= 0) {
                                str3 = str8;
                            } else {
                                int n = 0;
                                while (true) {
                                    str3 = str8;
                                    if (n >= bPackagesList.length()) {
                                        break;
                                    }
                                    JSONArray bPackagesList2 = bPackagesList;
                                    packages2[n] = bPackagesList2.getString(n);
                                    n++;
                                    bPackagesList = bPackagesList2;
                                    str8 = str3;
                                }
                            }
                            packages = packages2;
                        }
                        if (!bObj.has(str2)) {
                            str2 = str2;
                            str4 = str10;
                            str5 = str11;
                            activityList = null;
                        } else {
                            JSONArray bActivityList = bObj.getJSONArray(str2);
                            str2 = str2;
                            activityList = new String[bActivityList.length()];
                            if (bActivityList.length() <= 0) {
                                str4 = str10;
                                str5 = str11;
                            } else {
                                str4 = str10;
                                int n2 = 0;
                                while (true) {
                                    str5 = str11;
                                    if (n2 >= bActivityList.length()) {
                                        break;
                                    }
                                    JSONArray bActivityList2 = bActivityList;
                                    activityList[n2] = bActivityList2.getString(n2);
                                    n2++;
                                    bActivityList = bActivityList2;
                                    str11 = str5;
                                }
                            }
                        }
                        Object bottomFps = bObj.get("bottomFps");
                        if (bottomFps instanceof Integer) {
                            defaultBottomFps = Integer.toString(bObj.getInt("bottomFps"));
                        } else if (!(bottomFps instanceof String)) {
                            str6 = str;
                            z = isNightModeOn;
                            k = k3;
                            VSlog.e(TAG, "bottomFps is of an illegal type");
                            grayBrightnessBottom3 = grayBrightnessBottom2;
                            k4 = k + 1;
                            str7 = str6;
                            str9 = str2;
                            str8 = str3;
                            str10 = str4;
                            str11 = str5;
                        } else {
                            defaultBottomFps = bObj.getString("bottomFps");
                        }
                        str6 = str;
                        if (!bObj.has(str6)) {
                            inputMethodBottomFps = null;
                        } else {
                            String inputMethodBottomFps2 = bObj.getString(str6);
                            inputMethodBottomFps = inputMethodBottomFps2;
                        }
                        int[] parameters = {bAppType, bLcmBrightnessInBetter, bLcmBrightnessInLess, bRefreshRateMode, bGrayLevelTop, bGrayLevelBottom, bLimitGrayPercent};
                        String[] bBottomFps = {defaultBottomFps, inputMethodBottomFps};
                        RrpPackageInfo bRrpPackageInfo = new RrpPackageInfo(packages, activityList, bIsOtherPackages, parameters, bBottomFps);
                        z = isNightModeOn;
                        if (z) {
                            k = k3;
                            bRrpPanelInfo.putRrpPackageWithNightModeOnList(bRrpPackageInfo);
                        } else {
                            k = k3;
                            bRrpPanelInfo.putRrpPackageWithNightModeOffList(bRrpPackageInfo);
                        }
                        grayBrightnessBottom3 = grayBrightnessBottom2;
                        k4 = k + 1;
                        str7 = str6;
                        str9 = str2;
                        str8 = str3;
                        str10 = str4;
                        str11 = str5;
                    }
                }
                k4 = k + 1;
                str7 = str6;
                str9 = str2;
                str8 = str3;
                str10 = str4;
                str11 = str5;
            } catch (JSONException e2) {
                e = e2;
                VSlog.d(TAG, "Failed to load PackageList,got exception:" + e);
                VivoLcmUtils.printStackTrace(e);
                return;
            }
            grayBrightnessBottom3 = k2;
        }
        int k5 = grayBrightnessBottom3;
        if (grayBrightnessTop >= 0 && k5 >= 0) {
            bRrpPanelInfo.setGrayBrightnessNitBound(isNightModeOn, grayBrightnessTop, k5);
        }
    }

    private void parseRrpConfigInfo() throws JSONException {
        VSlog.d(TAG, "parse rrp config info");
        if (this.mRrpConfigHashMap == null) {
            VSlog.d(TAG, "rrp config map is null");
            return;
        }
        if (this.mRrpConfigHashMap.size() > 0) {
            VSlog.d(TAG, "rrp config map has been loaded");
            return;
        }
        String JsonData = VivoLcmUtils.readJson(LcmContext.RRP_CONFIG_JSON_PATH);
        if (JsonData == null) {
            VSlog.e(TAG, "rrp config file is null");
            return;
        }
        try {
            JSONObject rrpFile = new JSONObject(JsonData);
            JSONArray RrpFileList = rrpFile.getJSONArray("rrp");
            VSlog.d(TAG, "rrp config list length: " + RrpFileList.length());
            for (int i = 0; i < RrpFileList.length(); i++) {
                JSONObject obj = RrpFileList.getJSONObject(i);
                if (obj == null) {
                    VSlog.d(TAG, "rrp config object miss in model_obj(" + i + ")");
                } else if (!obj.has("projects")) {
                    VSlog.d(TAG, "rrp config file with errors in projects in model_obj(" + i + ")");
                } else {
                    JSONArray RrpProjectList = obj.getJSONArray("projects");
                    if (RrpProjectList == null) {
                        VSlog.d(TAG, "fail to load rrp config with projects in model_obj(" + i + ")");
                    } else if (isMatchProject(RrpProjectList)) {
                        if (obj.has("version")) {
                            this.mRrpConfigVersion = obj.getInt("version");
                        } else {
                            this.mRrpConfigVersion = 1;
                        }
                        parsePanelInfo(obj, 0);
                        if (LcmContext.mIsFoldable) {
                            parsePanelInfo(obj, 1);
                        }
                    }
                }
            }
        } catch (JSONException e) {
            VSlog.d(TAG, "Failed to parse rrp config file, got exception:" + e);
            VivoLcmUtils.printStackTrace(e);
        }
    }

    private void parsePanelInfo(JSONObject obj, int displayId) throws JSONException {
        try {
            JSONObject panelObj = VivoLcmUtils.getJsonPanelObject(obj, displayId);
            if (!panelObj.has("withNightModeOn")) {
                VSlog.d(TAG, "rrp config file with errors in withNightModeOn in panelObj(" + displayId + ")");
                return;
            }
            if (!panelObj.has("withNightModeOff")) {
                VSlog.d(TAG, "rrp config file with errors in withNightModeOff in panelObj(" + displayId + ")");
                return;
            }
            JSONArray RrpWithNightModeOnList = panelObj.getJSONArray("withNightModeOn");
            JSONArray RrpWithNightModeOffList = panelObj.getJSONArray("withNightModeOff");
            RrpPanelInfo bRrpPanelInfo = new RrpPanelInfo(displayId);
            if (RrpWithNightModeOnList != null) {
                loadPackageList(true, RrpWithNightModeOnList, bRrpPanelInfo);
            } else {
                VSlog.d(TAG, "fail to load rrp config with RrpWithNightModeOnList in panelObj(" + displayId + ")");
            }
            if (RrpWithNightModeOffList != null) {
                loadPackageList(false, RrpWithNightModeOffList, bRrpPanelInfo);
            } else {
                VSlog.d(TAG, "fail to load rrp config with RrpWithNightModeOffList in panelObj(" + displayId + ")");
            }
            this.mRrpConfigHashMap.put(Integer.valueOf(displayId), bRrpPanelInfo);
        } catch (JSONException e) {
            VSlog.d(TAG, "Failed to parse panel info, got exception:" + e);
            VivoLcmUtils.printStackTrace(e);
        }
    }

    public void reloadRrpConfigInfo() throws JSONException {
        this.mRrpConfigHashMap.clear();
        parseRrpConfigInfo();
        if (this.mRrpConfigHashMap.size() > 0) {
            this.mIsRrpConfigInitSuccess = true;
            VSlog.i(TAG, "reload successfully");
        } else {
            this.mIsRrpConfigInitSuccess = false;
            VSlog.i(TAG, "reload failedly");
        }
    }
}
